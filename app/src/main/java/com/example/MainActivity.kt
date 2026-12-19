package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.service.NetRouteTileService
import com.example.ui.components.AppDetailBottomSheet
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.DebugScreen
import com.example.ui.screens.EngineScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.theme.NetRouteTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.vpn.NetRouteVpnService
import kotlinx.coroutines.launch

const val ROUTE_APPS = "apps"
const val ROUTE_PROFILES = "profiles"
const val ROUTE_ACTIVITY = "activity"
const val ROUTE_ENGINE = "engine"
const val ROUTE_DEBUG = "debug"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    NavDestination(
        route = ROUTE_APPS,
        labelRes = R.string.nav_apps,
        selectedIcon = Icons.Rounded.Apps,
        unselectedIcon = Icons.Outlined.Apps
    ),
    NavDestination(
        route = ROUTE_PROFILES,
        labelRes = R.string.nav_profiles,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks
    ),
    NavDestination(
        route = ROUTE_ACTIVITY,
        labelRes = R.string.nav_activity,
        selectedIcon = Icons.Rounded.MonitorHeart,
        unselectedIcon = Icons.Outlined.MonitorHeart
    ),
    NavDestination(
        route = ROUTE_ENGINE,
        labelRes = R.string.nav_engine,
        selectedIcon = Icons.Rounded.SettingsEthernet,
        unselectedIcon = Icons.Outlined.SettingsEthernet
    )
)

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val requestVpnOnLaunch = intent?.getBooleanExtra(NetRouteTileService.EXTRA_REQUEST_VPN, false) == true

        setContent {
            NetRouteTheme {
                NetRouteRootApp(
                    viewModel = mainViewModel,
                    requestVpnOnLaunch = requestVpnOnLaunch
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetRouteRootApp(
    viewModel: MainViewModel,
    requestVpnOnLaunch: Boolean
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_APPS
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            NetRouteVpnService.start(context)
            coroutineScope.launch {
                snackbarHostState.showSnackbar("NetRoute engine active — per-app rules enforced")
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("VPN permission is required to enforce per-app rules locally")
            }
        }
    }

    val startVpnWithConsent: () -> Unit = {
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            NetRouteVpnService.start(context)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        startVpnWithConsent()
    }

    val toggleRouter: () -> Unit = {
        if (uiState.vpnStatus.isRunning) {
            NetRouteVpnService.stop(context)
            coroutineScope.launch {
                snackbarHostState.showSnackbar("NetRoute engine paused")
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startVpnWithConsent()
            }
        }
    }

    LaunchedEffect(requestVpnOnLaunch) {
        if (requestVpnOnLaunch && !uiState.vpnStatus.isRunning) {
            startVpnWithConsent()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        if (currentRoute == ROUTE_DEBUG) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("debug_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = when (currentRoute) {
                                ROUTE_PROFILES -> "Profiles & Presets"
                                ROUTE_ACTIVITY -> "Live Activity"
                                ROUTE_ENGINE -> "Routing Engine"
                                ROUTE_DEBUG -> stringResource(id = R.string.debug_console_title)
                                else -> stringResource(id = R.string.app_name)
                            },
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(id = dest.labelRes),
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(id = dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(id = dest.labelRes)) },
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_APPS
                    ) {
                        composable(ROUTE_APPS) {
                            AppsScreen(
                                uiState = uiState,
                                onToggleRouter = toggleRouter,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onSetAppMode = viewModel::setAppMode,
                                onOpenAppDetail = { pkg -> viewModel.openAppDetail(pkg) },
                                onRefreshApps = viewModel::refreshInstalledApps,
                                loadAppIcon = viewModel::loadAppIcon
                            )
                        }
                        composable(ROUTE_PROFILES) {
                            ProfilesScreen(
                                uiState = uiState,
                                onApplyBatchUserApps = { mode ->
                                    viewModel.applyBatchModeToUserApps(mode)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Updated downloaded apps to ${mode.title}")
                                    }
                                },
                                onResetAllRules = {
                                    viewModel.resetAllRules()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("All app rules reset to Auto")
                                    }
                                },
                                onSaveProfile = { name, desc ->
                                    viewModel.saveProfile(name, desc)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Saved snapshot \"$name\"")
                                    }
                                },
                                onApplyProfile = { profile ->
                                    viewModel.applyProfile(profile)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Loaded \"${profile.name}\"")
                                    }
                                },
                                onDeleteProfile = viewModel::deleteProfile
                            )
                        }
                        composable(ROUTE_ACTIVITY) {
                            ActivityScreen(
                                uiState = uiState,
                                onClearLogs = viewModel::clearTrafficLogs
                            )
                        }
                        composable(ROUTE_ENGINE) {
                            EngineScreen(
                                uiState = uiState,
                                onToggleRouter = toggleRouter,
                                onSetShowSystemApps = viewModel::setShowSystemApps,
                                onSetOnlyInternetApps = viewModel::setOnlyInternetApps,
                                onSetLogBlockedConnections = viewModel::setLogBlockedConnections,
                                onSetAutoReconfigure = viewModel::setAutoReconfigureOnSwitch,
                                onSetDebugLoggingEnabled = viewModel::setDebugLoggingEnabled,
                                onOpenDebugConsole = {
                                    navController.navigate(ROUTE_DEBUG)
                                },
                                onResetAllRules = {
                                    viewModel.resetAllRules()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("All per-app rules reset to Auto")
                                    }
                                }
                            )
                        }
                        composable(ROUTE_DEBUG) {
                            DebugScreen(
                                uiState = uiState,
                                onSetDebugLoggingEnabled = viewModel::setDebugLoggingEnabled,
                                onForceRefreshNetwork = viewModel::forceRefreshNetwork,
                                onRescanApps = viewModel::refreshInstalledApps,
                                onReconfigureTunnel = {
                                    if (uiState.vpnStatus.isRunning) {
                                        NetRouteVpnService.reconfigure(context)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Requested TUN reconfigure")
                                        }
                                    }
                                },
                                onClearDebugLogs = viewModel::clearDebugLogs
                            )
                        }
                    }
                }
            }
        }
    }

    val selectedApp = uiState.selectedAppForSheet
    if (selectedApp != null) {
        AppDetailBottomSheet(
            app = selectedApp,
            transportState = uiState.transportState,
            isRouterActive = uiState.vpnStatus.isRunning,
            loadIcon = viewModel::loadAppIcon,
            onSelectMode = { mode ->
                viewModel.setAppMode(selectedApp.packageName, mode)
            },
            onOpenSystemAppInfo = { pkg ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", pkg, null)
                }
                runCatching { context.startActivity(intent) }
            },
            onDismiss = { viewModel.openAppDetail(null) }
        )
    }
}
