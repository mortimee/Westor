package com.example

import android.app.Application
import com.example.data.local.NetRouteDatabase
import com.example.data.local.SettingsPreferences
import com.example.data.repository.AppScannerRepository
import com.example.data.repository.NetRouteRepository
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import com.example.network.NetworkMonitor

class NetRouteApp : Application() {

    lateinit var database: NetRouteDatabase
        private set

    lateinit var preferences: SettingsPreferences
        private set

    lateinit var appScanner: AppScannerRepository
        private set

    lateinit var repository: NetRouteRepository
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        DebugLogger.i(
            DebugTag.SYS,
            "NetRoute started (v${BuildConfig.VERSION_NAME}, buildType=${BuildConfig.BUILD_TYPE})"
        )
        database = NetRouteDatabase.getInstance(this)
        preferences = SettingsPreferences(this)
        appScanner = AppScannerRepository(this)
        repository = NetRouteRepository(
            appRuleDao = database.appRuleDao(),
            trafficEventDao = database.trafficEventDao(),
            networkProfileDao = database.networkProfileDao()
        )
        networkMonitor = NetworkMonitor(this)
        networkMonitor.startMonitoring()
    }
}
