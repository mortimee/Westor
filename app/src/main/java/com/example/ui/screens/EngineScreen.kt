package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.res.stringResource
import com.example.BuildConfig
import com.example.R
import com.example.debug.DebugLevel
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNetRouteColors
import com.example.ui.viewmodel.MainUiState

@Composable
fun EngineScreen(
    uiState: MainUiState,
    onToggleRouter: () -> Unit,
    onSetShowSystemApps: (Boolean) -> Unit,
    onSetOnlyInternetApps: (Boolean) -> Unit,
    onSetLogBlockedConnections: (Boolean) -> Unit,
    onSetAutoReconfigure: (Boolean) -> Unit,
    onSetDebugLoggingEnabled: (Boolean) -> Unit,
    onOpenDebugConsole: () -> Unit,
    onResetAllRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNetRouteColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "live_transport_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Router,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Live Network Diagnostics",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        DiagnosticRow(
                            label = "Primary Transport",
                            value = uiState.transportState.activeTransport.displayName
                        )
                        DiagnosticRow(
                            label = "Wi-Fi Interface",
                            value = if (uiState.transportState.isWifiConnected) "Connected" else "Disconnected",
                            valueColor = if (uiState.transportState.isWifiConnected) semantic.wifiAccent else null
                        )
                        DiagnosticRow(
                            label = "Mobile Data Interface",
                            value = if (uiState.transportState.isCellularConnected) "Connected" else "Standby / Off",
                            valueColor = if (uiState.transportState.isCellularConnected) semantic.mobileAccent else null
                        )
                        DiagnosticRow(
                            label = "Metered Connection",
                            value = if (uiState.transportState.isMetered) "Yes (Cellular / Hotspot)" else "No (Unmetered)"
                        )
                        DiagnosticRow(
                            label = "Enforced Restricted Apps",
                            value = "${uiState.vpnStatus.capturedAppCount} active in local tunnel"
                        )
                    }
                }
            }

            item(key = "preferences_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        PreferenceSwitchRow(
                            title = "Per-App Network Engine",
                            subtitle = "Enable local on-device VPN routing without root",
                            checked = uiState.vpnStatus.isRunning,
                            onCheckedChange = { onToggleRouter() },
                            testTag = "engine_master_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PreferenceSwitchRow(
                            title = "Show System & Samsung Apps",
                            subtitle = "Include preinstalled One UI and Android system packages",
                            checked = uiState.preferences.showSystemApps,
                            onCheckedChange = onSetShowSystemApps,
                            testTag = "toggle_system_apps"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PreferenceSwitchRow(
                            title = "Only Internet-Capable Apps",
                            subtitle = "Hide offline utilities that do not request INTERNET permission",
                            checked = uiState.preferences.onlyInternetApps,
                            onCheckedChange = onSetOnlyInternetApps,
                            testTag = "toggle_internet_apps"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PreferenceSwitchRow(
                            title = "Log Blocked Connections",
                            subtitle = "Record packet destination IPs & ports in the Activity tab",
                            checked = uiState.preferences.logBlockedConnections,
                            onCheckedChange = onSetLogBlockedConnections,
                            testTag = "toggle_log_blocked"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PreferenceSwitchRow(
                            title = "Auto-Switch on Wi-Fi / 5G Handoff",
                            subtitle = "Re-evaluate rules instantly when leaving or joining Wi-Fi",
                            checked = uiState.preferences.autoReconfigureOnSwitch,
                            onCheckedChange = onSetAutoReconfigure,
                            testTag = "toggle_auto_reconfigure"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PreferenceSwitchRow(
                            title = "Verbose Debug Logging",
                            subtitle = "Record detailed TUN, network, and package scan events",
                            checked = uiState.preferences.debugLoggingEnabled,
                            onCheckedChange = onSetDebugLoggingEnabled,
                            testTag = "toggle_debug_logging"
                        )
                    }
                }
            }

            item(key = "debug_console_card") {
                val errorCount = uiState.debugLogs.count {
                    it.level == DebugLevel.ERROR || it.level == DebugLevel.WARN
                }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.debug_console_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Build ${BuildConfig.BUILD_TYPE} • ${uiState.debugLogs.size} logs" +
                                    if (errorCount > 0) " • $errorCount warn/err" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (errorCount > 0) semantic.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenDebugConsole,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_debug_console_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item(key = "how_it_works_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "100% On-Device Routing",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "NetRoute uses Android's local VpnService interface purely on your device—no external VPN servers, no root required, and zero traffic leaves your phone through third parties.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = semantic.wifiAccent, modifier = Modifier.size(16.dp))
                                Text("Native Wi-Fi speed", style = MaterialTheme.typography.labelMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.CellTower, contentDescription = null, tint = semantic.mobileAccent, modifier = Modifier.size(16.dp))
                                Text("Native 5G/LTE speed", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            item(key = "reset_rules_button") {
                OutlinedButton(
                    onClick = onResetAllRules,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("engine_reset_rules_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reset All Per-App Rules to Auto",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
