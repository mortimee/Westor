package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NetRouteApp
import com.example.data.local.EnginePreferences
import com.example.data.local.NetworkProfileEntity
import com.example.data.local.TrafficEventEntity
import com.example.data.model.ActiveTransportState
import com.example.data.model.InstalledAppInfo
import com.example.data.model.NetworkMode
import com.example.debug.DebugLogEntry
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import com.example.vpn.VpnRuntimeState
import com.example.vpn.VpnRuntimeStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilter(val label: String) {
    ALL("All"),
    USER_APPS("Downloaded"),
    DEVICE_SERVICES("Services"),
    WIFI_ONLY("Wi-Fi Only"),
    MOBILE_ONLY("Mobile Only"),
    BLOCKED("Blocked"),
    SYSTEM_APPS("System")
}

data class MainUiState(
    val isLoadingApps: Boolean = true,
    val filteredApps: List<InstalledAppInfo> = emptyList(),
    val totalScannedCount: Int = 0,
    val wifiOnlyCount: Int = 0,
    val mobileOnlyCount: Int = 0,
    val blockedCount: Int = 0,
    val searchQuery: String = "",
    val selectedFilter: AppFilter = AppFilter.ALL,
    val transportState: ActiveTransportState = ActiveTransportState(),
    val vpnStatus: VpnRuntimeStatus = VpnRuntimeStatus(),
    val preferences: EnginePreferences = EnginePreferences(),
    val trafficEvents: List<TrafficEventEntity> = emptyList(),
    val savedProfiles: List<NetworkProfileEntity> = emptyList(),
    val debugLogs: List<DebugLogEntry> = emptyList(),
    val selectedAppForSheet: InstalledAppInfo? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NetRouteApp
    private val appScanner = app.appScanner
    private val repository = app.repository
    private val prefs = app.preferences
    private val networkMonitor = app.networkMonitor

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(AppFilter.ALL)
    private val _isLoadingApps = MutableStateFlow(true)
    private val _selectedAppPackage = MutableStateFlow<String?>(null)

    private val appsWithRulesFlow = combine(
        appScanner.installedApps,
        repository.rulesMapFlow,
        prefs.preferencesFlow
    ) { rawApps, rulesMap, enginePrefs ->
        rawApps
            .filter { appInfo ->
                val showSystem = enginePrefs.showSystemApps ||
                    appInfo.isDeviceService ||
                    (rulesMap[appInfo.packageName] != null)
                val internetMatch = !enginePrefs.onlyInternetApps ||
                    appInfo.requestsInternet ||
                    appInfo.isDeviceService
                (!appInfo.isSystemApp || showSystem) && internetMatch
            }
            .map { appInfo ->
                appInfo.copy(mode = rulesMap[appInfo.packageName] ?: NetworkMode.AUTO)
            }
    }

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            _isLoadingApps,
            appsWithRulesFlow,
            _searchQuery,
            _selectedFilter,
            _selectedAppPackage
        ) { loading, apps, query, filter, selectedPkg ->
            Tuple5(loading, apps, query, filter, selectedPkg)
        },
        combine(
            networkMonitor.transportState,
            VpnRuntimeState.status,
            prefs.preferencesFlow,
            repository.recentTrafficEvents,
            repository.savedProfiles
        ) { transport, vpnStatus, enginePrefs, events, profiles ->
            DebugLogger.verboseEnabled = enginePrefs.debugLoggingEnabled
            Tuple5(transport, vpnStatus, enginePrefs, events, profiles)
        },
        DebugLogger.logs
    ) { left, right, debugLogs ->
        val (loading, allVisibleApps, query, filter, selectedPkg) = left
        val (transport, vpnStatus, enginePrefs, events, profiles) = right

        val q = query.trim().lowercase()
        val filtered = allVisibleApps.filter { appInfo ->
            val matchesQuery = q.isEmpty() ||
                appInfo.appName.lowercase().contains(q) ||
                appInfo.packageName.lowercase().contains(q)
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.USER_APPS -> !appInfo.isSystemApp && !appInfo.isDeviceService
                AppFilter.DEVICE_SERVICES -> appInfo.isDeviceService
                AppFilter.WIFI_ONLY -> appInfo.mode == NetworkMode.WIFI_ONLY
                AppFilter.MOBILE_ONLY -> appInfo.mode == NetworkMode.MOBILE_ONLY
                AppFilter.BLOCKED -> appInfo.mode == NetworkMode.BLOCKED
                AppFilter.SYSTEM_APPS -> appInfo.isSystemApp
            }
            matchesQuery && matchesFilter
        }

        MainUiState(
            isLoadingApps = loading,
            filteredApps = filtered,
            totalScannedCount = allVisibleApps.size,
            wifiOnlyCount = allVisibleApps.count { it.mode == NetworkMode.WIFI_ONLY },
            mobileOnlyCount = allVisibleApps.count { it.mode == NetworkMode.MOBILE_ONLY },
            blockedCount = allVisibleApps.count { it.mode == NetworkMode.BLOCKED },
            searchQuery = query,
            selectedFilter = filter,
            transportState = transport,
            vpnStatus = vpnStatus,
            preferences = enginePrefs,
            trafficEvents = events,
            savedProfiles = profiles,
            debugLogs = debugLogs,
            selectedAppForSheet = selectedPkg?.let { pkg ->
                allVisibleApps.firstOrNull { it.packageName == pkg }
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            appScanner.refreshInstalledApps()
            _isLoadingApps.value = false
        }
    }

    fun forceRefreshNetwork() {
        DebugLogger.i(DebugTag.NET, "Manual network state refresh requested")
        networkMonitor.recomputeState()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: AppFilter) {
        _selectedFilter.value = filter
    }

    fun openAppDetail(packageName: String?) {
        _selectedAppPackage.value = packageName
    }

    fun setAppMode(packageName: String, mode: NetworkMode) {
        viewModelScope.launch {
            repository.setAppMode(packageName, mode)
            DebugLogger.i(DebugTag.RULE, "Rule updated: $packageName -> ${mode.name}")
        }
    }

    fun applyBatchModeToUserApps(mode: NetworkMode) {
        viewModelScope.launch {
            val updates = appScanner.installedApps.value
                .filter { !it.isSystemApp }
                .associate { it.packageName to mode }
            repository.setBatchModes(updates)
            DebugLogger.i(DebugTag.RULE, "Batch preset applied: ${updates.size} user apps -> ${mode.name}")
        }
    }

    fun resetAllRules() {
        viewModelScope.launch {
            repository.resetAllRules()
            DebugLogger.i(DebugTag.RULE, "All per-app rules reset to AUTO")
        }
    }

    fun saveProfile(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveCurrentRulesAsProfile(name, description)
            DebugLogger.i(DebugTag.RULE, "Saved profile snapshot: \"$name\"")
        }
    }

    fun applyProfile(profile: NetworkProfileEntity) {
        viewModelScope.launch {
            repository.applyProfile(profile)
            DebugLogger.i(DebugTag.RULE, "Applied profile snapshot: \"${profile.name}\" (${profile.ruleCount} rules)")
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            DebugLogger.d(DebugTag.RULE, "Deleted profile id=$profileId")
        }
    }

    fun clearTrafficLogs() {
        viewModelScope.launch {
            repository.clearTrafficEvents()
            VpnRuntimeState.resetSessionCounters()
            DebugLogger.i(DebugTag.SYS, "Traffic activity logs & session counters cleared")
        }
    }

    fun clearDebugLogs() {
        DebugLogger.clear()
        DebugLogger.i(DebugTag.SYS, "Debug log buffer cleared")
    }

    fun setShowSystemApps(show: Boolean) {
        viewModelScope.launch {
            prefs.setShowSystemApps(show)
            DebugLogger.d(DebugTag.SYS, "Preference showSystemApps=$show")
        }
    }

    fun setOnlyInternetApps(onlyInternet: Boolean) {
        viewModelScope.launch {
            prefs.setOnlyInternetApps(onlyInternet)
            DebugLogger.d(DebugTag.SYS, "Preference onlyInternetApps=$onlyInternet")
        }
    }

    fun setLogBlockedConnections(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setLogBlockedConnections(enabled)
            DebugLogger.d(DebugTag.SYS, "Preference logBlockedConnections=$enabled")
        }
    }

    fun setAutoReconfigureOnSwitch(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setAutoReconfigureOnSwitch(enabled)
            DebugLogger.d(DebugTag.SYS, "Preference autoReconfigureOnSwitch=$enabled")
        }
    }

    fun setDebugLoggingEnabled(enabled: Boolean) {
        DebugLogger.verboseEnabled = enabled
        viewModelScope.launch {
            prefs.setDebugLoggingEnabled(enabled)
            DebugLogger.i(DebugTag.SYS, "Verbose debug logging set to $enabled")
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? {
        return appScanner.getAppIcon(packageName)
    }

    private data class Tuple5<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
