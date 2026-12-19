package com.example.data.model

enum class TransportType(val displayName: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Mobile Data"),
    ETHERNET("Ethernet"),
    NONE("Offline")
}

data class ActiveTransportState(
    val activeTransport: TransportType = TransportType.NONE,
    val isWifiConnected: Boolean = false,
    val isCellularConnected: Boolean = false,
    val isMetered: Boolean = false,
    val downstreamKbps: Int = 0,
    val upstreamKbps: Int = 0,
    val transportDetail: String = "Checking network…"
)
