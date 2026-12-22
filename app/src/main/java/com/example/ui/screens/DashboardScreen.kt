package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AppPreferencesState
import com.example.core.model.DeviceTelemetry
import com.example.data.local.AuditLogEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.LqsBrandLogo
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.NeonRingGauge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalLqsColors
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    telemetry: DeviceTelemetry,
    preferences: AppPreferencesState,
    isScanning: Boolean,
    auditLogs: List<AuditLogEntity>,
    onRunScan: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current

    val ramPct = telemetry.ramUsageFraction?.times(100f)?.roundToInt()
    val storageFreeFormatted = formatBytes(telemetry.storageAvailableBytes) ?: s.unavailable
    val storageTotalFormatted = formatBytes(telemetry.storageTotalBytes)
    val ramUsedFormatted = formatBytes(telemetry.ramUsedBytes)
    val ramTotalFormatted = formatBytes(telemetry.ramTotalBytes)
    val ramDetail = if (ramUsedFormatted != null && ramTotalFormatted != null) {
        "$ramUsedFormatted / $ramTotalFormatted"
    } else null

    val batteryValue = telemetry.batteryLevelPct?.let { "$it%" } ?: s.unavailable
    val tempValue = telemetry.batteryTempC?.let { "%.1f °C".format(it) } ?: s.unavailable
    val cpuValue = telemetry.cpuHardware?.takeIf { it.isNotBlank() } ?: "${telemetry.cpuCores} ${s.dashCores}"
    val cpuDetail = buildString {
        append("${telemetry.cpuCores} ${s.dashCores}")
        telemetry.cpuFreqMhz?.let { append(" · $it MHz") }
    }

    val healthScore = computeOptimizationScore(telemetry)
    val (statusLabel, statusColor) = when {
        healthScore >= 0.8f -> s.dashStatusOptimal to extra.success
        healthScore >= 0.55f -> s.dashStatusGood to MaterialTheme.colorScheme.primary
        else -> s.dashStatusAttention to extra.warning
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LqsBrandLogo(size = 42.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = s.privacyNoticeShort,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(text = s.rootlessBadge, color = extra.success)
                IconButton(
                    onClick = { onNavigateRoute("settings") },
                    modifier = Modifier.testTag("dashboard_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = s.dashSettings,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Hero System Cockpit Card
        item {
            GlassCard(glowAccent = statusColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonRingGauge(
                        progress = healthScore,
                        centerLabel = "${(healthScore * 100).roundToInt()}%",
                        caption = s.dashOptimizationStatus,
                        accentColor = statusColor,
                        size = 118.dp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(text = statusLabel, color = statusColor)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = telemetry.deviceName.ifBlank { s.unavailable },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${s.dashAndroidVersion} ${telemetry.androidVersion.ifBlank { "—" }} · API ${telemetry.sdkInt}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${s.dashLastScan}: ${formatTimestamp(preferences.lastScanTimestampMs, s.dashNeverScanned)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onRunScan,
                            enabled = !isScanning,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("run_scan_button")
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.dashScanning, style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Radar,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.dashRunScan, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Device Hardware Summary Card
        item {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = s.dashDeviceOverview,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = s.dashDeviceOverview,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    InfoColumn(s.dashManufacturer, telemetry.manufacturer.ifBlank { s.unavailable }, Modifier.weight(1f))
                    InfoColumn(s.dashModel, telemetry.model.ifBlank { s.unavailable }, Modifier.weight(1f))
                    InfoColumn(s.dashAndroidVersion, telemetry.androidVersion.ifBlank { s.unavailable }, Modifier.weight(0.75f))
                }
            }
        }

        // Telemetry 2x2 Grid + Temperature
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricMiniTile(
                    icon = Icons.Outlined.Memory,
                    label = s.dashRamUsage,
                    value = ramPct?.let { "$it%" } ?: s.unavailable,
                    detail = ramDetail,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    icon = Icons.Outlined.Storage,
                    label = s.dashStorageFree,
                    value = storageFreeFormatted,
                    detail = storageTotalFormatted?.let { "/ $it" },
                    accent = extra.violet,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricMiniTile(
                    icon = if (telemetry.batteryCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                    label = s.dashBattery,
                    value = batteryValue,
                    detail = if (telemetry.batteryCharging) s.monitorCharging else s.monitorDischarging,
                    accent = extra.success,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    icon = Icons.Rounded.Thermostat,
                    label = s.dashTemperature,
                    value = tempValue,
                    detail = telemetry.batteryHealth ?: s.unavailable,
                    accent = if ((telemetry.batteryTempC ?: 0f) >= 40f) extra.danger else extra.warning,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            MetricMiniTile(
                icon = Icons.Rounded.Bolt,
                label = s.dashCpu,
                value = cpuValue,
                detail = cpuDetail,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick Access Tiles
        item {
            SectionHeader(title = s.dashQuickActions)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile(Icons.Rounded.MonitorHeart, s.navMonitor, MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                    onNavigateRoute("monitor")
                }
                QuickTile(Icons.Rounded.Bolt, s.navOptimize, extra.success, Modifier.weight(1f)) {
                    onNavigateRoute("optimize")
                }
                QuickTile(Icons.Rounded.SportsEsports, s.navGaming, extra.violet, Modifier.weight(1f)) {
                    onNavigateRoute("gaming")
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile(Icons.Rounded.Wallpaper, s.navStudio, MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                    onNavigateRoute("studio")
                }
                QuickTile(Icons.Rounded.Extension, s.dashExtensions, extra.warning, Modifier.weight(1f)) {
                    onNavigateRoute("extensions")
                }
                QuickTile(Icons.Rounded.Backup, s.dashBackup, extra.success, Modifier.weight(1f)) {
                    onNavigateRoute("backup")
                }
            }
        }

        // Recent Activity Audit Log
        item {
            SectionHeader(
                title = s.dashAuditTitle,
                trailing = {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
        if (auditLogs.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = s.dashNoAuditLogs,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            item {
                GlassCard {
                    auditLogs.take(5).forEachIndexed { idx, log ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatTimestamp(log.timestampMs, ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = log.action, color = MaterialTheme.colorScheme.primary)
                        }
                        if (idx < auditLogs.take(5).lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun InfoColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extra = LocalLqsColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("quick_tile_${label.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = extra.glassSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, extra.glassBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun computeOptimizationScore(t: DeviceTelemetry): Float {
    var score = 0.85f
    val ramFrac = t.ramUsageFraction
    if (ramFrac != null && ramFrac > 0.8f) score -= 0.22f
    else if (ramFrac != null && ramFrac > 0.65f) score -= 0.08f
    if (t.ramLowMemory) score -= 0.18f

    val storageFrac = t.storageUsedFraction
    if (storageFrac != null && storageFrac > 0.9f) score -= 0.22f
    else if (storageFrac != null && storageFrac > 0.8f) score -= 0.10f

    val temp = t.batteryTempC
    if (temp != null && temp >= 42f) score -= 0.18f
    else if (temp != null && temp >= 38f) score -= 0.08f

    return score.coerceIn(0.25f, 0.98f)
}
