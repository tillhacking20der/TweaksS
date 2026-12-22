package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.DeviceTelemetry
import com.example.core.model.InstalledAppInfo
import com.example.core.system.SystemSettingsLauncher
import com.example.ui.components.ActionRowCard
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBytes
import com.example.ui.theme.LocalLqsColors

@Composable
fun OptimizerScreen(
    telemetry: DeviceTelemetry,
    installedApps: List<InstalledAppInfo>,
    onLoadInstalledApps: () -> Unit,
    onClearOwnCache: ((Boolean) -> Unit) -> Unit,
    onLogAction: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf("system") }
    var appQuery by remember { mutableStateOf("") }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory == "background" && installedApps.isEmpty()) {
            onLoadInstalledApps()
        }
    }

    val filteredApps = remember(installedApps, appQuery) {
        if (appQuery.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(appQuery, ignoreCase = true) ||
                it.packageName.contains(appQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("optimizer_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = s.optTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = s.optSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Honest rootless banner
        item {
            GlassCard(glowAccent = MaterialTheme.colorScheme.primary) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = s.optSafeNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Category Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val cats = listOf(
                    "system" to s.optCatSystem,
                    "storage" to s.optCatStorage,
                    "battery" to s.optCatBattery,
                    "background" to s.optCatBackground
                )
                items(cats) { (id, label) ->
                    FilterChip(
                        selected = selectedCategory == id,
                        onClick = { selectedCategory = id },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("opt_cat_$id")
                    )
                }
            }
        }

        when (selectedCategory) {
            "system" -> {
                item {
                    ActionRowCard(
                        icon = Icons.Outlined.Animation,
                        title = s.optAnimTitle,
                        subtitle = s.optAnimDesc,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = {
                            if (SystemSettingsLauncher.openDeveloperOptions(context)) {
                                onLogAction("OPTIMIZE", "Opened Developer Options")
                                Toast.makeText(context, s.optSystemSettingsLaunched, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
                item {
                    ActionRowCard(
                        icon = Icons.Outlined.DisplaySettings,
                        title = s.optDisplayTitle,
                        subtitle = s.optDisplayDesc,
                        accent = extra.violet,
                        onClick = {
                            if (SystemSettingsLauncher.openDisplaySettings(context)) {
                                onLogAction("OPTIMIZE", "Opened Display Settings")
                            }
                        }
                    )
                }
                item {
                    ActionRowCard(
                        icon = Icons.Outlined.Brightness6,
                        title = s.optBrightnessTitle,
                        subtitle = s.optBrightnessDesc,
                        accent = extra.warning,
                        onClick = {
                            if (SystemSettingsLauncher.openDisplaySettings(context)) {
                                onLogAction("OPTIMIZE", "Opened Brightness Settings")
                            }
                        }
                    )
                }
                item {
                    ActionRowCard(
                        icon = Icons.Outlined.BatterySaver,
                        title = s.optPowerSaveTitle,
                        subtitle = s.optPowerSaveDesc,
                        accent = extra.success,
                        badgeText = if (telemetry.powerSaveMode) s.enabled else null,
                        onClick = {
                            if (SystemSettingsLauncher.openBatterySaverSettings(context)) {
                                onLogAction("OPTIMIZE", "Opened Battery Saver Settings")
                            }
                        }
                    )
                }
            }

            "storage" -> {
                item {
                    GlassCard(glowAccent = extra.violet) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.optAppCacheTitle, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = s.optAppCacheDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = formatBytes(telemetry.ownCacheBytes) ?: "0 KB",
                                color = extra.violet
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onClearOwnCache { ok ->
                                    if (ok) Toast.makeText(context, s.optOwnCacheCleared, Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("clear_own_cache_button")
                        ) {
                            Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.optClearOwnCache)
                        }
                    }
                }
                item {
                    ActionRowCard(
                        icon = Icons.Outlined.Storage,
                        title = s.optStorageManagerTitle,
                        subtitle = s.optStorageManagerDesc,
                        accent = MaterialTheme.colorScheme.primary,
                        badgeText = formatBytes(telemetry.storageAvailableBytes),
                        onClick = {
                            if (SystemSettingsLauncher.openStorageSettings(context)) {
                                onLogAction("STORAGE", "Opened Android Storage Manager")
                            }
                        }
                    )
                }
                item {
                    GlassCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = extra.warning, modifier = Modifier.size(20.dp))
                            Text(
                                text = s.optLargeFilesHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            "battery" -> {
                item {
                    ActionRowCard(
                        icon = Icons.Rounded.BatteryAlert,
                        title = s.optBatteryUsageTitle,
                        subtitle = s.optBatteryUsageDesc,
                        accent = extra.success,
                        badgeText = telemetry.batteryLevelPct?.let { "$it%" },
                        onClick = {
                            if (SystemSettingsLauncher.openBatteryUsageSettings(context)) {
                                onLogAction("BATTERY", "Opened Battery Usage")
                            }
                        }
                    )
                }
                item {
                    ActionRowCard(
                        icon = Icons.Outlined.BatterySaver,
                        title = s.optPowerSaveTitle,
                        subtitle = s.optPowerSaveDesc,
                        accent = extra.warning,
                        onClick = {
                            SystemSettingsLauncher.openBatterySaverSettings(context)
                        }
                    )
                }
                item {
                    GlassCard {
                        Text(s.optBatteryTipsTitle, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        val tips = if (s.languageCode == "de") listOf(
                            "Dunkles Theme (OLED) spart spürbar Energie auf AMOLED-Displays.",
                            "Nutze 60 Hz oder adaptive Bildwiederholrate außerhalb von Spielen.",
                            "Prüfe in den Android-Akkueinstellungen Apps mit hoher Hintergrundaktivität.",
                            "Deaktiviere GPS, Bluetooth oder Hotspot, wenn sie nicht benötigt werden."
                        ) else listOf(
                            "Dark mode saves noticeable power on OLED/AMOLED displays.",
                            "Use adaptive or 60 Hz refresh rate when high fluidity isn't needed.",
                            "Inspect background battery drain directly inside Android Battery settings.",
                            "Turn off hotspot, Bluetooth, or location when idle."
                        )
                        tips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            "background" -> {
                item {
                    GlassCard(glowAccent = extra.warning) {
                        Text(
                            text = s.optNoSystemKillNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                item {
                    ActionRowCard(
                        icon = Icons.Outlined.Apps,
                        title = s.optAppsTitle,
                        subtitle = s.optAppsDesc,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { SystemSettingsLauncher.openManageAppsSettings(context) }
                    )
                }
                item {
                    OutlinedTextField(
                        value = appQuery,
                        onValueChange = { appQuery = it },
                        placeholder = { Text(s.search) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("optimizer_app_search")
                    )
                }
                if (filteredApps.isEmpty()) {
                    item {
                        GlassCard {
                            Text(
                                text = s.noResults,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredApps, key = { it.packageName }) { app ->
                        GlassCard(
                            onClick = {
                                SystemSettingsLauncher.openAppDetails(context, app.packageName)
                                onLogAction("APP_INFO", "Opened App Info: ${app.appName}")
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${app.packageName} · v${app.versionName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(
                                    text = "${app.grantedPermissions.size} ${s.optPermissionsTitle}",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
