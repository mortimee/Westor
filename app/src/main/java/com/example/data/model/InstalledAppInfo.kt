package com.example.data.model

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val uid: Int,
    val isSystemApp: Boolean,
    val requestsInternet: Boolean,
    val versionName: String,
    val mode: NetworkMode = NetworkMode.AUTO,
    val isDeviceService: Boolean = false
)
