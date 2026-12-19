package com.example.data.model

enum class NetworkMode(
    val shortLabel: String,
    val title: String,
    val description: String
) {
    AUTO(
        shortLabel = "Auto",
        title = "Auto (Wi-Fi + Mobile)",
        description = "Follows the phone's active connection automatically."
    ),
    WIFI_ONLY(
        shortLabel = "Wi-Fi",
        title = "Wi-Fi Only",
        description = "Allowed on Wi-Fi. Blocked automatically on mobile data."
    ),
    MOBILE_ONLY(
        shortLabel = "Mobile",
        title = "Mobile Data Only",
        description = "Allowed on 5G/LTE. Blocked when connected to Wi-Fi."
    ),
    BLOCKED(
        shortLabel = "Block",
        title = "Block All Network",
        description = "Offline mode. Blocks both Wi-Fi and mobile data."
    );

    fun isAllowedOn(transport: TransportType): Boolean {
        return when (this) {
            AUTO -> transport != TransportType.NONE
            WIFI_ONLY -> transport == TransportType.WIFI || transport == TransportType.ETHERNET
            MOBILE_ONLY -> transport == TransportType.CELLULAR
            BLOCKED -> false
        }
    }
}
