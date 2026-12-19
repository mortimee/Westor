package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.model.ActiveTransportState
import com.example.data.model.TransportType
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class NetworkMonitor(context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _transportState = MutableStateFlow(ActiveTransportState())
    val transportState: StateFlow<ActiveTransportState> = _transportState.asStateFlow()

    private val availableWifiNetworks = ConcurrentHashMap.newKeySet<Network>()
    private val availableCellularNetworks = ConcurrentHashMap.newKeySet<Network>()

    private var defaultNetwork: Network? = null
    private var registered = false

    private val defaultCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            defaultNetwork = network
            DebugLogger.d(DebugTag.NET, "Default network available: $network")
            recomputeState()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            defaultNetwork = network
            recomputeState()
        }

        override fun onLost(network: Network) {
            if (defaultNetwork == network) {
                defaultNetwork = null
            }
            DebugLogger.d(DebugTag.NET, "Default network lost: $network")
            recomputeState()
        }
    }

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            availableWifiNetworks.add(network)
            DebugLogger.i(DebugTag.NET, "Wi-Fi interface available (count=${availableWifiNetworks.size})")
            recomputeState()
        }

        override fun onLost(network: Network) {
            availableWifiNetworks.remove(network)
            DebugLogger.i(DebugTag.NET, "Wi-Fi interface lost (count=${availableWifiNetworks.size})")
            recomputeState()
        }
    }

    private val cellularCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            availableCellularNetworks.add(network)
            DebugLogger.i(DebugTag.NET, "Cellular interface available (count=${availableCellularNetworks.size})")
            recomputeState()
        }

        override fun onLost(network: Network) {
            availableCellularNetworks.remove(network)
            DebugLogger.i(DebugTag.NET, "Cellular interface lost (count=${availableCellularNetworks.size})")
            recomputeState()
        }
    }

    fun startMonitoring() {
        if (registered) return
        registered = true
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(defaultCallback)
            val wifiRequest = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(wifiRequest, wifiCallback)

            val cellularRequest = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(cellularRequest, cellularCallback)
            DebugLogger.i(DebugTag.NET, "Network callbacks registered")
        }.onFailure {
            DebugLogger.e(DebugTag.NET, "Failed to register network callbacks", it)
        }
        recomputeState()
    }

    fun stopMonitoring() {
        if (!registered) return
        registered = false
        runCatching {
            connectivityManager.unregisterNetworkCallback(defaultCallback)
            connectivityManager.unregisterNetworkCallback(wifiCallback)
            connectivityManager.unregisterNetworkCallback(cellularCallback)
            DebugLogger.i(DebugTag.NET, "Network callbacks unregistered")
        }.onFailure {
            DebugLogger.e(DebugTag.NET, "Failed to unregister network callbacks", it)
        }
    }

    fun recomputeState() {
        val previous = _transportState.value
        val activeNet = connectivityManager.activeNetwork ?: defaultNetwork
        val caps = activeNet?.let { runCatching { connectivityManager.getNetworkCapabilities(it) }.getOrNull() }

        val transport = when {
            caps == null -> TransportType.NONE
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> TransportType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> TransportType.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> TransportType.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> {
                when {
                    availableWifiNetworks.isNotEmpty() -> TransportType.WIFI
                    availableCellularNetworks.isNotEmpty() -> TransportType.CELLULAR
                    else -> TransportType.NONE
                }
            }
            else -> TransportType.NONE
        }

        val wifiConnected = availableWifiNetworks.isNotEmpty() || transport == TransportType.WIFI
        val cellularConnected = availableCellularNetworks.isNotEmpty() || transport == TransportType.CELLULAR
        val isMetered = connectivityManager.isActiveNetworkMetered
        val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
        val upKbps = caps?.linkUpstreamBandwidthKbps ?: 0

        val detail = when (transport) {
            TransportType.WIFI -> {
                val mbps = if (downKbps >= 1000) "${downKbps / 1000} Mbps" else "Connected"
                if (cellularConnected) "Wi-Fi ($mbps) • Mobile standby" else "Wi-Fi ($mbps)"
            }
            TransportType.CELLULAR -> {
                val mbps = if (downKbps >= 1000) "${downKbps / 1000} Mbps" else "Active"
                if (isMetered) "Mobile Data ($mbps • Metered)" else "Mobile Data ($mbps)"
            }
            TransportType.ETHERNET -> "Ethernet Connected"
            TransportType.NONE -> "No Active Internet"
        }

        if (previous.activeTransport != transport || previous.isMetered != isMetered) {
            DebugLogger.i(
                DebugTag.NET,
                "Transport changed: ${previous.activeTransport.name} -> ${transport.name} (metered=$isMetered, down=${downKbps}kbps)"
            )
        }

        _transportState.value = ActiveTransportState(
            activeTransport = transport,
            isWifiConnected = wifiConnected,
            isCellularConnected = cellularConnected,
            isMetered = isMetered,
            downstreamKbps = downKbps,
            upstreamKbps = upKbps,
            transportDetail = detail
        )
    }
}
