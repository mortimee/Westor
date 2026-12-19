package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActiveTransportState
import com.example.data.model.InstalledAppInfo
import com.example.data.model.NetworkMode
import com.example.data.model.TransportType
import com.example.ui.theme.LocalNetRouteColors
import com.example.vpn.VpnRuntimeStatus

@Composable
fun RouterStatusHeroCard(
    vpnStatus: VpnRuntimeStatus,
    transportState: ActiveTransportState,
    wifiOnlyCount: Int,
    mobileOnlyCount: Int,
    blockedCount: Int,
    onToggleRouter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNetRouteColors.current
    val active = vpnStatus.isRunning

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("router_hero_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) semantic.mobileAccent.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_network_hero_1795940439420),
                contentDescription = stringResource(id = R.string.hero_banner_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize(),
                alpha = if (active) 0.34f else 0.16f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) semantic.mobileAccent
                                        else MaterialTheme.colorScheme.outline
                                    )
                            )
                            Text(
                                text = if (active) "NETROUTE ACTIVE" else "ROUTER STANDBY",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) semantic.mobileAccent
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = transportState.transportDetail,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = onToggleRouter,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("master_router_toggle"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) semantic.mobileAccent else MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = if (active) "Pause router" else "Enable router",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (active) "Active" else "Enable",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleStatPill(
                        label = "Wi-Fi Only",
                        count = wifiOnlyCount,
                        icon = Icons.Rounded.Wifi,
                        accent = semantic.wifiAccent,
                        container = semantic.wifiContainer,
                        onContainer = semantic.onWifiContainer,
                        modifier = Modifier.weight(1f)
                    )
                    RuleStatPill(
                        label = "Mobile Only",
                        count = mobileOnlyCount,
                        icon = Icons.Rounded.CellTower,
                        accent = semantic.mobileAccent,
                        container = semantic.mobileContainer,
                        onContainer = semantic.onMobileContainer,
                        modifier = Modifier.weight(1f)
                    )
                    RuleStatPill(
                        label = "Blocked",
                        count = blockedCount,
                        icon = Icons.Rounded.Block,
                        accent = semantic.blockAccent,
                        container = semantic.blockContainer,
                        onContainer = semantic.onBlockContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleStatPill(
    label: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onContainer: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = container.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = onContainer
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = onContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AppRuleCard(
    app: InstalledAppInfo,
    activeTransport: TransportType,
    isRouterActive: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onSelectMode: (NetworkMode) -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNetRouteColors.current
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = loadIcon(app.packageName)
    }

    val isCurrentlyRestricted = isRouterActive &&
        app.mode != NetworkMode.AUTO &&
        !app.mode.isAllowedOn(activeTransport)

    val borderColor by animateColorAsState(
        targetValue = when (app.mode) {
            NetworkMode.WIFI_ONLY -> semantic.wifiAccent.copy(alpha = 0.45f)
            NetworkMode.MOBILE_ONLY -> semantic.mobileAccent.copy(alpha = 0.45f)
            NetworkMode.BLOCKED -> semantic.blockAccent.copy(alpha = 0.45f)
            NetworkMode.AUTO -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_border"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_card_${app.packageName}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetails),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap!!,
                            contentDescription = "${app.appName} icon",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Android,
                            contentDescription = "${app.appName} icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (app.isDeviceService) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = semantic.autoContainer
                            ) {
                                Text(
                                    text = stringResource(id = R.string.badge_service),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onAutoContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        } else if (app.isSystemApp) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "SYS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (isCurrentlyRestricted) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Held offline on ${activeTransport.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.warningAccent
                        )
                    }
                }

                IconButton(
                    onClick = onOpenDetails,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Details for ${app.appName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            NetworkModeSelectorRow(
                selectedMode = app.mode,
                packageName = app.packageName,
                onSelectMode = onSelectMode
            )
        }
    }
}

@Composable
fun NetworkModeSelectorRow(
    selectedMode: NetworkMode,
    packageName: String,
    onSelectMode: (NetworkMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalNetRouteColors.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NetworkMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val (bgColor, fgColor, icon) = when (mode) {
                    NetworkMode.AUTO -> Triple(
                        if (isSelected) semantic.autoContainer else Color.Transparent,
                        if (isSelected) semantic.onAutoContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        Icons.Rounded.AutoAwesome
                    )
                    NetworkMode.WIFI_ONLY -> Triple(
                        if (isSelected) semantic.wifiContainer else Color.Transparent,
                        if (isSelected) semantic.onWifiContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        Icons.Rounded.Wifi
                    )
                    NetworkMode.MOBILE_ONLY -> Triple(
                        if (isSelected) semantic.mobileContainer else Color.Transparent,
                        if (isSelected) semantic.onMobileContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        Icons.Rounded.CellTower
                    )
                    NetworkMode.BLOCKED -> Triple(
                        if (isSelected) semantic.blockContainer else Color.Transparent,
                        if (isSelected) semantic.onBlockContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        Icons.Rounded.Block
                    )
                }

                val animatedBg by animateColorAsState(bgColor, label = "mode_bg")
                val scaleAlpha by animateFloatAsState(if (isSelected) 1f else 0.78f, label = "mode_alpha")

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(animatedBg)
                        .clickable { onSelectMode(mode) }
                        .testTag("mode_${mode.name.lowercase()}_$packageName")
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.title,
                            tint = fgColor.copy(alpha = scaleAlpha),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = mode.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = fgColor.copy(alpha = scaleAlpha),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailBottomSheet(
    app: InstalledAppInfo,
    transportState: ActiveTransportState,
    isRouterActive: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onSelectMode: (NetworkMode) -> Unit,
    onOpenSystemAppInfo: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalNetRouteColors.current
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = loadIcon(app.packageName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap!!,
                            contentDescription = "${app.appName} icon",
                            modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Android,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${app.packageName} • v${app.versionName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Linux UID ${app.uid} • ${if (app.isSystemApp) "System App" else "User App"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            val allowedNow = app.mode.isAllowedOn(transportState.activeTransport)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (!isRouterActive) {
                    MaterialTheme.colorScheme.surfaceContainer
                } else if (allowedNow) {
                    semantic.mobileContainer.copy(alpha = 0.5f)
                } else {
                    semantic.blockContainer.copy(alpha = 0.5f)
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (!isRouterActive || allowedNow) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.SignalWifiOff
                        },
                        contentDescription = null,
                        tint = if (!isRouterActive) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else if (allowedNow) {
                            semantic.mobileAccent
                        } else {
                            semantic.blockAccent
                        }
                    )
                    Column {
                        Text(
                            text = when {
                                !isRouterActive -> "Router is paused — app uses system default"
                                allowedNow -> "Allowed right now on ${transportState.activeTransport.displayName}"
                                else -> "Blocked right now on ${transportState.activeTransport.displayName}"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = app.mode.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "Network Preference",
                style = MaterialTheme.typography.titleSmall
            )
            NetworkModeSelectorRow(
                selectedMode = app.mode,
                packageName = "${app.packageName}_sheet",
                onSelectMode = onSelectMode
            )

            OutlinedButton(
                onClick = { onOpenSystemAppInfo(app.packageName) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_system_app_info_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Inspect Android App Info")
            }
        }
    }
}
