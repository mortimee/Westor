package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.system.OsConstants
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.NetRouteApp
import com.example.R
import com.example.data.local.TrafficEventEntity
import com.example.data.model.NetworkMode
import com.example.data.model.TransportType
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import com.example.service.NetRouteTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap

class NetRouteVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var packetLoopJob: Job? = null
    private var observerJob: Job? = null
    private var isEngineActive = false

    private val lastLoggedTimestamp = ConcurrentHashMap<String, Long>()
    private var currentCapturedPackages: List<String> = emptyList()
    @Volatile
    private var logBlockedEnabled: Boolean = true

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_STOP -> {
                DebugLogger.i(DebugTag.VPN, "Received ACTION_STOP")
                stopEngine()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                DebugLogger.i(DebugTag.VPN, "Received ACTION_START")
                startOrReconfigureEngine()
            }
            ACTION_RECONFIGURE -> {
                DebugLogger.i(DebugTag.VPN, "Received ACTION_RECONFIGURE")
                startOrReconfigureEngine()
            }
        }
        return START_STICKY
    }

    override fun onRevoke() {
        DebugLogger.w(DebugTag.VPN, "VPN permission revoked by system")
        VpnRuntimeState.recordError("VPN permission was revoked by Android")
        stopEngine()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopEngine()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startOrReconfigureEngine() {
        val app = applicationContext as NetRouteApp
        isEngineActive = true
        app.networkMonitor.startMonitoring()

        val initialNotification = buildNotification(capturedCount = currentCapturedPackages.size)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        serviceScope.launch {
            app.preferences.setRouterEnabled(true)
        }

        if (observerJob == null) {
            observerJob = serviceScope.launch {
                combine(
                    app.repository.rulesMapFlow,
                    app.networkMonitor.transportState,
                    app.preferences.preferencesFlow
                ) { rulesMap, transportState, prefs ->
                    logBlockedEnabled = prefs.logBlockedConnections
                    Triple(rulesMap, transportState.activeTransport, prefs.autoReconfigureOnSwitch)
                }.collectLatest { (rulesMap, activeTransport, _) ->
                    if (isEngineActive) {
                        rebuildTunnel(rulesMap, activeTransport)
                    }
                }
            }
        } else {
            serviceScope.launch {
                val rulesMap = app.repository.getRulesMapOnce()
                val transport = app.networkMonitor.transportState.value.activeTransport
                rebuildTunnel(rulesMap, transport)
            }
        }
    }

    @Synchronized
    private fun rebuildTunnel(rulesMap: Map<String, NetworkMode>, activeTransport: TransportType) {
        if (!isEngineActive) return

        val captured = rulesMap.filterValues { mode ->
            mode != NetworkMode.AUTO && !mode.isAllowedOn(activeTransport)
        }.keys.toList()

        currentCapturedPackages = captured

        packetLoopJob?.cancel()
        runCatching { tunInterface?.close() }
        tunInterface = null

        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .setMtu(1500)
            .addAddress("10.215.173.1", 32)
            .addAddress("fd00:1:fd00:1::1", 128)
            .addRoute("0.0.0.0", 0)
            .addRoute("::", 0)
            .addDnsServer("10.215.173.2")

        if (captured.isEmpty()) {
            // Standby mode: route only self so all other apps & system services stay on native network
            runCatching { builder.addAllowedApplication(packageName) }
            DebugLogger.d(DebugTag.VPN, "TUN configured in standby mode (transport=${activeTransport.name}, captured=0)")
        } else {
            var addedAny = false
            for (pkg in captured) {
                try {
                    packageManager.getPackageInfo(pkg, 0)
                    builder.addAllowedApplication(pkg)
                    addedAny = true
                } catch (_: PackageManager.NameNotFoundException) {
                    DebugLogger.w(DebugTag.VPN, "Skipped uninstalled package in rule: $pkg")
                }
            }
            if (!addedAny) {
                runCatching { builder.addAllowedApplication(packageName) }
            }
            DebugLogger.d(DebugTag.VPN, "TUN allowedApplications=${captured.joinToString(", ")}")
        }

        val pfd = runCatching { builder.establish() }
            .onFailure {
                DebugLogger.e(DebugTag.VPN, "Builder.establish() threw exception", it)
                VpnRuntimeState.recordError("TUN establish failed: ${it.message}")
            }
            .getOrNull()
        tunInterface = pfd

        if (pfd != null) {
            VpnRuntimeState.setRunning(
                running = true,
                capturedCount = captured.size,
                transport = activeTransport,
                capturedPackages = captured
            )
            DebugLogger.i(
                DebugTag.VPN,
                "TUN established on ${activeTransport.displayName} (captured=${captured.size}, mtu=1500)"
            )
            updateNotification(captured.size, activeTransport)
            NetRouteTileService.requestTileRefresh(this)
            startPacketDrainLoop(pfd, captured, activeTransport)
        } else {
            DebugLogger.e(DebugTag.VPN, "Builder.establish() returned null — stopping engine")
            VpnRuntimeState.recordError("VPN interface establish() returned null")
            stopEngine()
        }
    }

    private fun startPacketDrainLoop(
        pfd: ParcelFileDescriptor,
        capturedPackages: List<String>,
        activeTransport: TransportType
    ) {
        val app = applicationContext as NetRouteApp
        val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        packetLoopJob = serviceScope.launch(Dispatchers.IO) {
            val input = FileInputStream(pfd.fileDescriptor)
            val buffer = ByteArray(32767)

            while (isEngineActive) {
                val readBytes = runCatching { input.read(buffer) }.getOrElse { -1 }
                if (readBytes <= 0) break

                VpnRuntimeState.recordBlockedPacket(readBytes)
                val parsed = PacketParser.parse(buffer, readBytes) ?: continue

                if (logBlockedEnabled) {
                    val (pkg, appName) = resolveOwner(
                        connectivityManager = connectivityManager,
                        app = app,
                        parsed = parsed,
                        capturedPackages = capturedPackages
                    )
                    val throttleKey = "$pkg:${parsed.destinationIp}:${parsed.destinationPort}"
                    val now = System.currentTimeMillis()
                    val prev = lastLoggedTimestamp[throttleKey] ?: 0L
                    if (now - prev >= 3000L) {
                        lastLoggedTimestamp[throttleKey] = now
                        val rules = app.repository.getRulesMapOnce()
                        val mode = rules[pkg] ?: NetworkMode.BLOCKED
                        val actionLabel = when (mode) {
                            NetworkMode.WIFI_ONLY -> "Blocked on ${activeTransport.displayName} (Wi-Fi Only)"
                            NetworkMode.MOBILE_ONLY -> "Blocked on ${activeTransport.displayName} (Mobile Only)"
                            NetworkMode.BLOCKED -> "Blocked (Offline Rule)"
                            NetworkMode.AUTO -> "Intercepted"
                        }
                        app.repository.logTrafficEvent(
                            TrafficEventEntity(
                                timestamp = now,
                                packageName = pkg,
                                appName = appName,
                                protocol = parsed.protocolName,
                                destinationIp = parsed.destinationIp,
                                destinationPort = parsed.destinationPort,
                                action = actionLabel,
                                bytesCount = readBytes
                            )
                        )
                    }
                }
            }
        }
    }

    private fun resolveOwner(
        connectivityManager: ConnectivityManager,
        app: NetRouteApp,
        parsed: ParsedPacket,
        capturedPackages: List<String>
    ): Pair<String, String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            (parsed.protocolNumber == PacketParser.PROTO_TCP ||
                parsed.protocolNumber == PacketParser.PROTO_UDP)
        ) {
            val osProto = if (parsed.protocolNumber == PacketParser.PROTO_TCP) {
                OsConstants.IPPROTO_TCP
            } else {
                OsConstants.IPPROTO_UDP
            }
            val uid = runCatching {
                connectivityManager.getConnectionOwnerUid(
                    osProto,
                    InetSocketAddress(parsed.sourceIp, parsed.sourcePort),
                    InetSocketAddress(parsed.destinationIp, parsed.destinationPort)
                )
            }.getOrDefault(Process.INVALID_UID)

            if (uid != Process.INVALID_UID && uid > 0) {
                app.appScanner.resolveAppByUid(uid)?.let { return it }
            }
        }
        if (capturedPackages.size == 1) {
            val singlePkg = capturedPackages.first()
            val label = app.appScanner.installedApps.value
                .firstOrNull { it.packageName == singlePkg }?.appName ?: singlePkg
            return singlePkg to label
        }
        return "restricted.app" to "Restricted App"
    }

    private fun stopEngine() {
        isEngineActive = false
        observerJob?.cancel()
        observerJob = null
        packetLoopJob?.cancel()
        packetLoopJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
        currentCapturedPackages = emptyList()

        val app = applicationContext as NetRouteApp
        serviceScope.launch {
            app.preferences.setRouterEnabled(false)
        }
        VpnRuntimeState.setRunning(
            running = false,
            capturedCount = 0,
            transport = app.networkMonitor.transportState.value.activeTransport,
            capturedPackages = emptyList()
        )
        DebugLogger.i(DebugTag.VPN, "NetRoute VPN engine stopped")
        NetRouteTileService.requestTileRefresh(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.vpn_notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(capturedCount: Int, transport: TransportType) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(capturedCount, transport))
    }

    private fun buildNotification(
        capturedCount: Int,
        transport: TransportType = TransportType.NONE
    ): Notification {
        val launchIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, NetRouteVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val bodyText = if (capturedCount == 0) {
            "Active on ${transport.displayName} • All configured apps permitted"
        } else {
            "Active on ${transport.displayName} • Enforcing $capturedCount restricted app(s)"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_netroute)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText(bodyText)
            .setContentIntent(launchIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.vpn_action_pause), stopIntent)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.vpn.ACTION_START"
        const val ACTION_STOP = "com.example.vpn.ACTION_STOP"
        const val ACTION_RECONFIGURE = "com.example.vpn.ACTION_RECONFIGURE"
        private const val CHANNEL_ID = "netroute_vpn_channel"
        private const val NOTIFICATION_ID = 4102

        fun start(context: Context) {
            val intent = Intent(context, NetRouteVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, NetRouteVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun reconfigure(context: Context) {
            val intent = Intent(context, NetRouteVpnService::class.java).apply {
                action = ACTION_RECONFIGURE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
