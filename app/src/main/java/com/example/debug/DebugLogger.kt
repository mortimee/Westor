package com.example.debug

import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.ActiveTransportState
import com.example.vpn.ScanDiagnostics
import com.example.vpn.VpnRuntimeStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class DebugLevel(val shortTag: String) {
    DEBUG("D"),
    INFO("I"),
    WARN("W"),
    ERROR("E")
}

enum class DebugTag(val label: String) {
    VPN("VPN"),
    NET("Network"),
    SCAN("Scanner"),
    RULE("Rules"),
    TILE("Quick Tile"),
    SYS("System")
}

data class DebugLogEntry(
    val id: Long,
    val timestamp: Long,
    val level: DebugLevel,
    val tag: DebugTag,
    val message: String
)

object DebugLogger {

    private const val MAX_ENTRIES = 250
    private val nextId = AtomicLong(1L)

    @Volatile
    var verboseEnabled: Boolean = BuildConfig.DEBUG

    private val _logs = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    val logs: StateFlow<List<DebugLogEntry>> = _logs.asStateFlow()

    fun d(tag: DebugTag, message: String) {
        if (!verboseEnabled) return
        append(DebugLevel.DEBUG, tag, message)
    }

    fun i(tag: DebugTag, message: String) = append(DebugLevel.INFO, tag, message)

    fun w(tag: DebugTag, message: String) = append(DebugLevel.WARN, tag, message)

    fun e(tag: DebugTag, message: String, throwable: Throwable? = null) {
        val fullMessage = if (throwable != null) {
            "$message (${throwable.javaClass.simpleName}: ${throwable.message})"
        } else {
            message
        }
        append(DebugLevel.ERROR, tag, fullMessage)
    }

    fun clear() {
        _logs.value = emptyList()
    }

    private fun append(level: DebugLevel, tag: DebugTag, message: String) {
        val logcatTag = "NetRoute-${tag.name}"
        when (level) {
            DebugLevel.DEBUG -> Log.d(logcatTag, message)
            DebugLevel.INFO -> Log.i(logcatTag, message)
            DebugLevel.WARN -> Log.w(logcatTag, message)
            DebugLevel.ERROR -> Log.e(logcatTag, message)
        }

        val entry = DebugLogEntry(
            id = nextId.getAndIncrement(),
            timestamp = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = message
        )
        _logs.update { current ->
            val updated = ArrayList<DebugLogEntry>(minOf(current.size + 1, MAX_ENTRIES))
            updated.add(entry)
            val remaining = MAX_ENTRIES - 1
            if (current.size <= remaining) {
                updated.addAll(current)
            } else {
                updated.addAll(current.subList(0, remaining))
            }
            updated
        }
    }

    fun buildDiagnosticsReport(
        vpnStatus: VpnRuntimeStatus,
        transportState: ActiveTransportState,
        scanDiagnostics: ScanDiagnostics,
        hasVpnPermission: Boolean,
        hasNotificationPermission: Boolean,
        totalRuleCount: Int,
        entries: List<DebugLogEntry>
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        return buildString {
            appendLine("=== NetRoute Debug Report ===")
            appendLine("Generated: ${dateFormat.format(Date())}")
            appendLine("App ID: ${BuildConfig.APPLICATION_ID}")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Build Type: ${BuildConfig.BUILD_TYPE} (debug=${BuildConfig.DEBUG})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Verbose Logging: $verboseEnabled")
            appendLine()
            appendLine("--- Permissions ---")
            appendLine("VPN Consent Granted: $hasVpnPermission")
            appendLine("Notification Permission: $hasNotificationPermission")
            appendLine()
            appendLine("--- Network State ---")
            appendLine("Active Transport: ${transportState.activeTransport.displayName}")
            appendLine("Detail: ${transportState.transportDetail}")
            appendLine("Wi-Fi Connected: ${transportState.isWifiConnected}")
            appendLine("Cellular Connected: ${transportState.isCellularConnected}")
            appendLine("Metered: ${transportState.isMetered}")
            appendLine("Link Down/Up (kbps): ${transportState.downstreamKbps} / ${transportState.upstreamKbps}")
            appendLine()
            appendLine("--- VPN Engine ---")
            appendLine("Running: ${vpnStatus.isRunning}")
            appendLine("Enforced Transport: ${vpnStatus.activeEnforcedTransport.displayName}")
            appendLine("TUN Establish Count: ${vpnStatus.tunEstablishedCount}")
            appendLine("Total Custom Rules: $totalRuleCount")
            appendLine("Captured Apps (${vpnStatus.capturedAppCount}): ${vpnStatus.capturedPackages.joinToString(", ").ifEmpty { "none (standby)" }}")
            appendLine("Blocked Packets: ${vpnStatus.blockedPacketCount} (${vpnStatus.blockedBytes} B)")
            if (!vpnStatus.lastError.isNullOrBlank()) {
                appendLine("Last Error: ${vpnStatus.lastError}")
            }
            appendLine()
            appendLine("--- App Scanner ---")
            appendLine("Launcher Apps: ${scanDiagnostics.launcherAppCount}")
            appendLine("Device Service Apps Found: ${scanDiagnostics.deviceServiceCount}")
            appendLine("Device Services: ${scanDiagnostics.deviceServicePackages.joinToString(", ").ifEmpty { "none detected" }}")
            appendLine("Last Scan Duration: ${scanDiagnostics.lastScanDurationMs} ms")
            appendLine()
            appendLine("--- Recent Logs (${entries.size}) ---")
            entries.forEach { entry ->
                appendLine("[${dateFormat.format(Date(entry.timestamp))}] ${entry.level.shortTag}/${entry.tag.name}: ${entry.message}")
            }
        }
    }
}
