package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AppPreferencesState
import com.example.core.model.DeviceTelemetry
import com.example.core.model.GamingProfileType
import com.example.core.model.InstalledAppInfo
import com.example.core.system.SystemSettingsLauncher
import com.example.data.local.GameEntity
import com.example.ui.components.ActionRowCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLqsColors
import kotlin.math.roundToInt

@Composable
fun GamingScreen(
    telemetry: DeviceTelemetry,
    preferences: AppPreferencesState,
    games: List<GameEntity>,
    installedApps: List<InstalledAppInfo>,
    onLoadInstalledApps: () -> Unit,
    onSelectProfile: (GamingProfileType) -> Unit,
    onSaveCustomNote: (String) -> Unit,
    onAddGame: (String, String, GamingProfileType) -> Unit,
    onUpdateGameProfile: (Long, GamingProfileType) -> Unit,
    onDeleteGame: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current
    val context = LocalContext.current

    var showAddDialog by remember { mutableStateOf(false) }
    var customNoteDraft by remember(preferences.customProfileNote) { mutableStateOf(preferences.customProfileNote) }

    val profileLabel: (GamingProfileType) -> String = { p ->
        when (p) {
            GamingProfileType.PERFORMANCE -> s.gameProfilePerformance
            GamingProfileType.BALANCED -> s.gameProfileBalanced
            GamingProfileType.BATTERY_SAVER -> s.gameProfileBatterySaver
            GamingProfileType.CUSTOM -> s.gameProfileCustom
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val profileColor: (GamingProfileType) -> Color = { p ->
        when (p) {
            GamingProfileType.PERFORMANCE -> extra.danger
            GamingProfileType.BALANCED -> primaryColor
            GamingProfileType.BATTERY_SAVER -> extra.success
            GamingProfileType.CUSTOM -> extra.violet
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("gaming_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.gameTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = s.gameSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        onLoadInstalledApps()
                        showAddDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_game_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.add)
                }
            }
        }

        // Honest disclaimer
        item {
            GlassCard(glowAccent = extra.violet) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = extra.violet, modifier = Modifier.size(20.dp))
                    Text(s.gameHonestNotice, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Live Session Telemetry bar
        item {
            GlassCard {
                Text(s.gameLiveTelemetry, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TelemetryBadge(s.dashBattery, telemetry.batteryLevelPct?.let { "$it%" } ?: s.unavailable, extra.success)
                    TelemetryBadge(s.dashTemperature, telemetry.batteryTempC?.let { "%.1f °C".format(it) } ?: s.unavailable, extra.warning)
                    TelemetryBadge(s.dashRamUsage, telemetry.ramUsageFraction?.let { "${(it * 100).roundToInt()}%" } ?: s.unavailable, MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Profiles Grid
        item { SectionHeader(title = s.gameProfilesTitle) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileCard(
                        title = s.gameProfilePerformance,
                        icon = Icons.Rounded.Bolt,
                        accent = extra.danger,
                        selected = preferences.activeGamingProfile == GamingProfileType.PERFORMANCE,
                        modifier = Modifier.weight(1f).testTag("profile_performance")
                    ) {
                        onSelectProfile(GamingProfileType.PERFORMANCE)
                        Toast.makeText(context, "${s.gameProfilePerformance}: ${s.gameProfileApplied}", Toast.LENGTH_SHORT).show()
                    }
                    ProfileCard(
                        title = s.gameProfileBalanced,
                        icon = Icons.Rounded.SportsEsports,
                        accent = MaterialTheme.colorScheme.primary,
                        selected = preferences.activeGamingProfile == GamingProfileType.BALANCED,
                        modifier = Modifier.weight(1f).testTag("profile_balanced")
                    ) {
                        onSelectProfile(GamingProfileType.BALANCED)
                        Toast.makeText(context, "${s.gameProfileBalanced}: ${s.gameProfileApplied}", Toast.LENGTH_SHORT).show()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileCard(
                        title = s.gameProfileBatterySaver,
                        icon = Icons.Rounded.BatterySaver,
                        accent = extra.success,
                        selected = preferences.activeGamingProfile == GamingProfileType.BATTERY_SAVER,
                        modifier = Modifier.weight(1f).testTag("profile_battery_saver")
                    ) {
                        onSelectProfile(GamingProfileType.BATTERY_SAVER)
                        Toast.makeText(context, "${s.gameProfileBatterySaver}: ${s.gameProfileApplied}", Toast.LENGTH_SHORT).show()
                    }
                    ProfileCard(
                        title = s.gameProfileCustom,
                        icon = Icons.Rounded.Tune,
                        accent = extra.violet,
                        selected = preferences.activeGamingProfile == GamingProfileType.CUSTOM,
                        modifier = Modifier.weight(1f).testTag("profile_custom")
                    ) {
                        onSelectProfile(GamingProfileType.CUSTOM)
                    }
                }
            }
        }

        if (preferences.activeGamingProfile == GamingProfileType.CUSTOM) {
            item {
                GlassCard(glowAccent = extra.violet) {
                    OutlinedTextField(
                        value = customNoteDraft,
                        onValueChange = { customNoteDraft = it },
                        label = { Text(s.gameCustomNotes) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onSaveCustomNote(customNoteDraft) },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(s.save) }
                }
            }
        }

        // My Games List
        item { SectionHeader(title = s.gameMyGames) }
        if (games.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = s.gameEmptyState,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(games, key = { it.id }) { game ->
                val gProfile = GamingProfileType.fromId(game.profileId)
                GlassCard(glowAccent = profileColor(gProfile)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (game.packageName.isNotBlank()) {
                                Text(
                                    text = game.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (game.packageName.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    if (!SystemSettingsLauncher.launchInstalledApp(context, game.packageName)) {
                                        Toast.makeText(context, s.unavailable, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = s.gameLaunch, tint = extra.success)
                            }
                        }
                        IconButton(onClick = { onDeleteGame(game.id, game.name) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = s.gameRemove, tint = extra.danger)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GamingProfileType.entries.forEach { option ->
                            FilterChip(
                                selected = gProfile == option,
                                onClick = { onUpdateGameProfile(game.id, option) },
                                label = { Text(profileLabel(option), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // System gaming shortcuts
        item {
            ActionRowCard(
                icon = Icons.Outlined.DoNotDisturbOn,
                title = s.gameManageNotifications,
                subtitle = "Android DND",
                accent = extra.warning,
                onClick = { SystemSettingsLauncher.openDndSettings(context) }
            )
        }
        item {
            ActionRowCard(
                icon = Icons.Outlined.Notifications,
                title = s.gameDndSettings,
                subtitle = s.optAppsDesc,
                accent = MaterialTheme.colorScheme.primary,
                onClick = { SystemSettingsLauncher.openNotificationSettings(context) }
            )
        }
        item {
            ActionRowCard(
                icon = Icons.Outlined.Settings,
                title = s.gameSystemGameSettings,
                subtitle = s.optDisplayDesc,
                accent = extra.violet,
                onClick = { SystemSettingsLauncher.openGameDashboardOrApps(context) }
            )
        }

        // Tips
        item {
            GlassCard {
                Text(s.gameTipsTitle, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                val tips = if (s.languageCode == "de") listOf(
                    "Aktiviere „Bitte nicht stören“ gegen störende Pop-ups.",
                    "Vermeide Gaming beim Schnellladen, um die Akkutemperatur niedrig zu halten.",
                    "Stelle eine konstante Helligkeit statt adaptiver Automatik ein."
                ) else listOf(
                    "Enable Do Not Disturb to block heads-up notifications while playing.",
                    "Avoid heavy gaming during fast charging to limit heat buildup.",
                    "Lock display brightness if auto-brightness flickers during gameplay."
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

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddDialog) {
        AddGameDialog(
            installedApps = installedApps,
            defaultProfile = preferences.activeGamingProfile,
            onDismiss = { showAddDialog = false },
            onAdd = { name, pkg, profile ->
                onAddGame(name, pkg, profile)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun TelemetryBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ProfileCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        glowAccent = if (selected) accent else null,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            if (selected) StatusPill(text = "ON", color = accent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddGameDialog(
    installedApps: List<InstalledAppInfo>,
    defaultProfile: GamingProfileType,
    onDismiss: () -> Unit,
    onAdd: (String, String, GamingProfileType) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var pkg by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.gameAddDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.gameManualName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("game_name_input")
                )
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it },
                    label = { Text(s.gameManualPackage) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (installedApps.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showPicker = !showPicker },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.gamePickFromApps)
                    }
                    if (showPicker) {
                        LazyColumn(modifier = Modifier.height(160.dp)) {
                            items(installedApps.take(25)) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            name = app.appName
                                            pkg = app.packageName
                                            showPicker = false
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(app.appName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onAdd(name, pkg, defaultProfile) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_game_button")
            ) {
                Text(s.add)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
