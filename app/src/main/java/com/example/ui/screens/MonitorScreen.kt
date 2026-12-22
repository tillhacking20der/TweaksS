package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.DeviceTelemetry
import com.example.core.model.NetworkKind
import com.example.core.model.TelemetrySample
import com.example.core.model.ThermalLevel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBytes
import com.example.ui.theme.LocalLqsColors
import kotlin.math.roundToInt

@Composable
fun MonitorScreen(
    telemetry: DeviceTelemetry,
    history: List<TelemetrySample>,
    intervalMs: Long,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onChangeInterval: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current

    val ramSeries = history.mapNotNull { it.ramPct }
    val tempSeries = history.mapNotNull { it.batteryTempC }

    val networkLabel = when (telemetry.networkKind) {
        NetworkKind.WIFI -> s.monitorWifi
        NetworkKind.CELLULAR -> s.monitorCellular
        NetworkKind.ETHERNET -> s.monitorEthernet
        NetworkKind.VPN -> s.monitorVpn
        NetworkKind.OFFLINE -> s.monitorOffline
        NetworkKind.UNAVAILABLE -> s.unavailable
    }

    val thermalLabel = when (telemetry.thermalLevel) {
        ThermalLevel.NONE -> "Nominal"
        ThermalLevel.LIGHT -> "Light"
        ThermalLevel.MODERATE -> "Moderate"
        ThermalLevel.SEVERE -> "Severe"
        ThermalLevel.CRITICAL -> "Critical"
        ThermalLevel.EMERGENCY -> "Emergency"
        ThermalLevel.SHUTDOWN -> "Shutdown"
        ThermalLevel.UNAVAILABLE -> s.unavailable
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("monitor_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = s.monitorTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = if (isPaused) s.monitorPaused else s.monitorLive,
                            color = if (isPaused) extra.warning else extra.success
                        )
                    }
                    Text(
                        text = s.monitorSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("monitor_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPaused) s.monitorResume else s.monitorPause)
                }
            }
        }

        // Refresh interval selector
        item {
            GlassCard {
                Text(
                    text = s.monitorInterval,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1000L to "1s", 3000L to "3s", 5000L to "5s", 10000L to "10s").forEach { (ms, label) ->
                        FilterChip(
                            selected = intervalMs == ms,
                            onClick = { onChangeInterval(ms) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("interval_chip_$label")
                        )
                    }
                }
            }
        }

        // RAM History Sparkline
        item {
            GlassCard(glowAccent = MaterialTheme.colorScheme.primary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(s.monitorRamHistory, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = telemetry.ramUsageFraction?.let { "${(it * 100).roundToInt()}%" } ?: s.unavailable,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (ramSeries.isNotEmpty()) {
                    SparklineChart(
                        values = ramSeries,
                        accentColor = MaterialTheme.colorScheme.primary,
                        minValue = 0f,
                        maxValue = 100f
                    )
                } else {
                    Text(s.unavailable, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(6.dp))
                val usedStr = formatBytes(telemetry.ramUsedBytes) ?: s.unavailable
                val totalStr = formatBytes(telemetry.ramTotalBytes) ?: s.unavailable
                Text(
                    text = "$usedStr / $totalStr",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Battery Temperature History Sparkline
        item {
            GlassCard(glowAccent = extra.warning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = null,
                            tint = extra.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(s.monitorBatteryTempHistory, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = telemetry.batteryTempC?.let { "%.1f °C".format(it) } ?: s.unavailable,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = extra.warning
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (tempSeries.isNotEmpty()) {
                    SparklineChart(
                        values = tempSeries,
                        accentColor = extra.warning,
                        minValue = 15f,
                        maxValue = 55f
                    )
                } else {
                    Text(
                        text = s.unavailable,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Storage Progress Bar
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = extra.violet,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(s.monitorStorageDetails, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                val frac = telemetry.storageUsedFraction
                if (frac != null) {
                    LinearProgressIndicator(
                        progress = { frac },
                        color = extra.violet,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val free = formatBytes(telemetry.storageAvailableBytes) ?: s.unavailable
                    val total = formatBytes(telemetry.storageTotalBytes) ?: s.unavailable
                    Text(
                        text = "${s.dashStorageFree}: $free · Total: $total (${(frac * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(s.unavailable, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Network & Thermal
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.NetworkCheck, contentDescription = null, tint = extra.success, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(s.monitorNetwork, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(networkLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                GlassCard(modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(s.monitorThermalStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(thermalLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Battery & CPU Details
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.BatteryStd, contentDescription = null, tint = extra.success, modifier = Modifier.size(20.dp))
                    Text(s.dashBattery, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                DetailRow(s.dashBattery, telemetry.batteryLevelPct?.let { "$it%" } ?: s.unavailable)
                DetailRow(s.monitorHealth, telemetry.batteryHealth ?: s.unavailable)
                DetailRow(s.monitorVoltage, telemetry.batteryVoltageMv?.let { "$it mV" } ?: s.unavailable)
                DetailRow(s.monitorPowerSave, if (telemetry.powerSaveMode) s.enabled else s.disabled)
            }
        }

        item {
            GlassCard {
                SectionHeader(title = s.monitorCpuDetails)
                Spacer(modifier = Modifier.height(10.dp))
                DetailRow("SoC / Hardware", telemetry.cpuHardware ?: s.unavailable)
                DetailRow(s.dashCores, telemetry.cpuCores.toString())
                DetailRow(s.monitorAbi, telemetry.cpuAbi.ifBlank { s.unavailable })
                DetailRow(s.monitorAvailableFreq, telemetry.cpuFreqMhz?.let { "$it MHz" } ?: s.unavailable)
                DetailRow("Security Patch", telemetry.securityPatch ?: s.unavailable)
            }
        }

        item {
            Text(
                text = s.monitorNoteUnavailable,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
