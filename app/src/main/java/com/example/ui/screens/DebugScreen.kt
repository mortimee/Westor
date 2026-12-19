package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.debug.DebugLevel
import com.example.debug.DebugLogEntry
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import com.example.ui.theme.LocalNetRouteColors
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DebugLogFilter(val label: String) {
    ALL("All"),
    VPN("VPN"),
    NETWORK("Network"),
    SCAN("Scanner"),
    RULES("Rules"),
    ERRORS("Errors")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebugScreen(
    uiState: MainUiState,
    onSetDebugLoggingEnabled: (Boolean) -> Unit,
    onForceRefreshNetwork: () -> Unit,
    onRescanApps: () -> Unit,
    onReconfigureTunnel: () -> Unit,
    onClearDebugLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalNetRouteColors.current
    var selectedFilter by remember { mutableStateOf(DebugLogFilter.ALL) }

    val hasVpnPermission = remember(uiState.vpnStatus.isRunning, uiState.vpnStatus.lastReconfiguredAt) {
        VpnService.prepare(context) == null
    }
    val hasNotificationPermission = remember(uiState.vpnStatus.lastReconfiguredAt) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    val filteredLogs = remember(uiState.debugLogs, selectedFilter) {
        uiState.debugLogs.filter { entry ->
            when (selectedFilter) {
                DebugLogFilter.ALL -> true
                DebugLogFilter.VPN -> entry.tag == DebugTag.VPN || entry.tag == DebugTag.TILE
                DebugLogFilter.NETWORK -> entry.tag == DebugTag.NET
                DebugLogFilter.SCAN -> entry.tag == DebugTag.SCAN
                DebugLogFilter.RULES -> entry.tag == DebugTag.RULE
                DebugLogFilter.ERRORS -> entry.level == DebugLevel.ERROR || entry.level == DebugLevel.WARN
            }
        }
    }

    val totalRules = uiState.wifiOnlyCount + uiState.mobileOnlyCount + uiState.blockedCount

    val buildReport: () -> String = {
        DebugLogger.buildDiagnosticsReport(
            vpnStatus = uiState.vpnStatus,
            transportState = uiState.transportState,
            scanDiagnostics = uiState.vpnStatus.scanDiagnostics,
            hasVpnPermission = hasVpnPermission,
            hasNotificationPermission = hasNotificationPermission,
            totalRuleCount = totalRules,
            entries = uiState.debugLogs
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "debug_controls") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Verbose Debug Logging",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Capture detailed TUN & scanner events for troubleshooting",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.preferences.debugLoggingEnabled,
                                onCheckedChange = onSetDebugLoggingEnabled,
                                modifier = Modifier.testTag("debug_verbose_switch")
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onForceRefreshNetwork,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("debug_refresh_network_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh Net")
                            }
                            FilledTonalButton(
                                onClick = onRescanApps,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("debug_rescan_apps_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rescan Apps")
                            }
                            if (uiState.vpnStatus.isRunning) {
                                FilledTonalButton(
                                    onClick = onReconfigureTunnel,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("debug_reconfigure_vpn_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reconfigure TUN")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val report = buildReport()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("NetRoute Debug Report", report))
                                    Toast.makeText(context, "Debug report copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("debug_copy_report_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                            OutlinedButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "NetRoute Debug Report")
                                        putExtra(Intent.EXTRA_TEXT, buildReport())
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(sendIntent, "Share Debug Report"))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("debug_share_report_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                            OutlinedButton(
                                onClick = onClearDebugLogs,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("debug_clear_logs_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear")
                            }
                        }
                    }
                }
            }

            item(key = "build_device_info") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Build & Device Diagnostics",
                            style = MaterialTheme.typography.titleMedium
                        )
                        DebugKeyValueRow("Application ID", BuildConfig.APPLICATION_ID)
                        DebugKeyValueRow("Version", "${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                        DebugKeyValueRow(
                            "Build Type",
                            "${BuildConfig.BUILD_TYPE} (debug=${BuildConfig.DEBUG})",
                            highlightColor = if (BuildConfig.DEBUG) semantic.warningAccent else semantic.mobileAccent
                        )
                        DebugKeyValueRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
                        DebugKeyValueRow("Android OS", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                        DebugKeyValueRow(
                            "VPN Permission",
                            if (hasVpnPermission) "Granted" else "Not granted",
                            highlightColor = if (hasVpnPermission) semantic.mobileAccent else semantic.blockAccent
                        )
                        DebugKeyValueRow(
                            "Notifications",
                            if (hasNotificationPermission) "Granted" else "Denied",
                            highlightColor = if (hasNotificationPermission) semantic.mobileAccent else semantic.warningAccent
                        )
                    }
                }
            }

            item(key = "tunnel_snapshot") {
                val scan = uiState.vpnStatus.scanDiagnostics
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Tunnel & Scanner Snapshot",
                            style = MaterialTheme.typography.titleMedium
                        )
                        DebugKeyValueRow(
                            "Engine State",
                            if (uiState.vpnStatus.isRunning) "RUNNING" else "STOPPED",
                            highlightColor = if (uiState.vpnStatus.isRunning) semantic.mobileAccent else null
                        )
                        DebugKeyValueRow("TUN Establish Count", uiState.vpnStatus.tunEstablishedCount.toString())
                        DebugKeyValueRow("Active Transport", uiState.transportState.activeTransport.displayName)
                        DebugKeyValueRow("Custom Rules Saved", totalRules.toString())
                        DebugKeyValueRow("Launcher Apps", scan.launcherAppCount.toString())
                        DebugKeyValueRow("Device Services Found", scan.deviceServiceCount.toString())
                        DebugKeyValueRow("Last Scan Time", "${scan.lastScanDurationMs} ms")

                        if (!uiState.vpnStatus.lastError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.blockContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Last Error: ${uiState.vpnStatus.lastError}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.onBlockContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (uiState.vpnStatus.capturedPackages.isNotEmpty()) {
                            Text(
                                text = "Captured Packages in TUN (${uiState.vpnStatus.capturedPackages.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = uiState.vpnStatus.capturedPackages.joinToString("\n"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(10.dp)
                            )
                        }

                        if (scan.deviceServicePackages.isNotEmpty()) {
                            Text(
                                text = "Detected Device Service Packages:",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = scan.deviceServicePackages.joinToString("\n"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }

            item(key = "logs_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Live Engine Log (${filteredLogs.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DebugLogFilter.entries, key = { it.name }) { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("debug_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item(key = "empty_debug_logs") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.empty_debug_logs_title),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(id = R.string.empty_debug_logs_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredLogs, key = { it.id }) { entry ->
                    DebugLogRow(entry = entry)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DebugKeyValueRow(
    label: String,
    value: String,
    highlightColor: androidx.compose.ui.graphics.Color? = null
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
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DebugLogRow(entry: DebugLogEntry) {
    val semantic = LocalNetRouteColors.current
    val timeText = remember(entry.timestamp) {
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(entry.timestamp))
    }

    val (badgeBg, badgeFg) = when (entry.level) {
        DebugLevel.DEBUG -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        DebugLevel.INFO -> semantic.wifiContainer to semantic.onWifiContainer
        DebugLevel.WARN -> semantic.autoContainer to semantic.onAutoContainer
        DebugLevel.ERROR -> semantic.blockContainer to semantic.onBlockContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeBg
            ) {
                Text(
                    text = entry.level.shortTag,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = entry.tag.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = entry.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
