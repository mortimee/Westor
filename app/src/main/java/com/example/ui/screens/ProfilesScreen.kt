package com.example.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NetworkProfileEntity
import com.example.data.model.NetworkMode
import com.example.service.NetRouteTileService
import com.example.ui.theme.LocalNetRouteColors
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfilesScreen(
    uiState: MainUiState,
    onApplyBatchUserApps: (NetworkMode) -> Unit,
    onResetAllRules: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onApplyProfile: (NetworkProfileEntity) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalNetRouteColors.current
    var showCreateDialog by remember { mutableStateOf(false) }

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
            item(key = "quick_panel_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Samsung One UI Quick Panel Tile",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Toggle per-app Wi-Fi and Mobile Data rules right from your swipe-down Quick Settings panel without opening NetRoute or System Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            FilledTonalButton(
                                onClick = {
                                    val sbm = context.getSystemService(StatusBarManager::class.java)
                                    sbm?.requestAddTileService(
                                        ComponentName(context, NetRouteTileService::class.java),
                                        context.getString(R.string.tile_label),
                                        Icon.createWithResource(context, R.drawable.ic_tile_netroute),
                                        context.mainExecutor
                                    ) { result ->
                                        val msg = if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                                            "NetRoute tile added to Quick Panel"
                                        } else {
                                            "You can add NetRoute from Quick Panel edit (+)"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_quick_tile_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add to Quick Panel")
                            }
                        } else {
                            Text(
                                text = "Swipe down twice -> Tap (+) Edit -> Drag NetRoute into your Quick Settings.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item(key = "presets_header") {
                Text(
                    text = "Instant Batch Presets",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item(key = "preset_wifi_saver") {
                PresetActionCard(
                    title = "Zero Cellular Burn (Wi-Fi Only)",
                    subtitle = "Lock all downloaded apps to Wi-Fi Only. System apps stay Auto.",
                    icon = Icons.Rounded.Wifi,
                    accent = semantic.wifiAccent,
                    container = semantic.wifiContainer,
                    buttonLabel = "Apply",
                    testTag = "preset_wifi_only_user_apps",
                    onApply = { onApplyBatchUserApps(NetworkMode.WIFI_ONLY) }
                )
            }

            item(key = "preset_mobile_only") {
                PresetActionCard(
                    title = "Force Mobile Data (5G/LTE)",
                    subtitle = "Route all downloaded apps exclusively through Mobile Data when off Wi-Fi restrictions.",
                    icon = Icons.Rounded.CellTower,
                    accent = semantic.mobileAccent,
                    container = semantic.mobileContainer,
                    buttonLabel = "Apply",
                    testTag = "preset_mobile_only_user_apps",
                    onApply = { onApplyBatchUserApps(NetworkMode.MOBILE_ONLY) }
                )
            }

            item(key = "preset_reset") {
                PresetActionCard(
                    title = "Reset All Apps to Auto",
                    subtitle = "Clear every custom rule so all apps follow Android's default network.",
                    icon = Icons.Rounded.RestartAlt,
                    accent = semantic.autoAccent,
                    container = semantic.autoContainer,
                    buttonLabel = "Reset",
                    testTag = "preset_reset_auto",
                    onApply = onResetAllRules
                )
            }

            item(key = "saved_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saved Snapshots",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_profile_snapshot_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdded,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Current")
                    }
                }
            }

            if (uiState.savedProfiles.isEmpty()) {
                item(key = "empty_profiles") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No saved snapshots yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Customize a few apps in the Apps tab, then tap Save Current to switch setups in one tap (e.g., Travel, Office, Home).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.savedProfiles, key = { it.id }) { profile ->
                    SavedProfileCard(
                        profile = profile,
                        onApply = { onApplyProfile(profile) },
                        onDelete = { onDeleteProfile(profile.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showCreateDialog) {
        SaveProfileDialog(
            activeRuleCount = uiState.wifiOnlyCount + uiState.mobileOnlyCount + uiState.blockedCount,
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc ->
                onSaveProfile(name, desc)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun PresetActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    buttonLabel: String,
    testTag: String,
    onApply: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = container.copy(alpha = 0.8f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onApply,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(testTag),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun SavedProfileCard(
    profile: NetworkProfileEntity,
    onApply: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedDate = remember(profile.createdAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(profile.createdAt))
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = profile.name, style = MaterialTheme.typography.titleMedium)
                if (profile.description.isNotBlank()) {
                    Text(
                        text = profile.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${profile.ruleCount} custom rules • Saved $formattedDate",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FilledTonalButton(
                onClick = onApply,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("apply_profile_${profile.id}"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Apply ${profile.name}",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Load")
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete ${profile.name}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SaveProfileDialog(
    activeRuleCount: Int,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Network Snapshot") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Captures your $activeRuleCount custom per-app rule(s) so you can restore them anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Snapshot name") },
                    placeholder = { Text("e.g. Roaming Mode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. Only messaging on mobile data") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
