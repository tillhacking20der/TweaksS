package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.AppPreferencesState
import com.example.core.model.UpdateCheckResult
import com.example.ui.components.ActionRowCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LqsBrandLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalLqsColors

@Composable
fun MoreHubScreen(
    onNavigateRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("more_hub_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LqsBrandLogo(size = 42.dp)
                Column {
                    Text(s.settingsMoreHubTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(s.settingsMoreHubSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            ActionRowCard(
                icon = Icons.Outlined.Extension,
                title = s.extTitle,
                subtitle = s.extSubtitle,
                accent = extra.warning,
                onClick = { onNavigateRoute("extensions") },
                modifier = Modifier.testTag("more_extensions_card")
            )
        }
        item {
            ActionRowCard(
                icon = Icons.Outlined.Backup,
                title = s.backupTitle,
                subtitle = s.backupSubtitle,
                accent = extra.success,
                onClick = { onNavigateRoute("backup") },
                modifier = Modifier.testTag("more_backup_card")
            )
        }
        item {
            ActionRowCard(
                icon = Icons.Outlined.Settings,
                title = s.settingsTitle,
                subtitle = "${s.settingsLanguage} · ${s.settingsDarkMode} · ${s.settingsUpdateTitle}",
                accent = MaterialTheme.colorScheme.primary,
                onClick = { onNavigateRoute("settings") },
                modifier = Modifier.testTag("more_settings_card")
            )
        }
        item {
            GlassCard(glowAccent = extra.success) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = extra.success, modifier = Modifier.size(20.dp))
                    Text(s.settingsPrivacyBody, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: AppPreferencesState,
    updateResult: UpdateCheckResult?,
    isCheckingUpdates: Boolean,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onIntervalChange: (Long) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onUpdateEndpointChange: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenBackup: () -> Unit,
    onResetSettings: (() -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current
    val context = LocalContext.current

    var showResetDialog by remember { mutableStateOf(false) }
    var endpointDraft by remember(preferences.updateEndpointUrl) { mutableStateOf(preferences.updateEndpointUrl) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onNotificationsChange(true)
        } else {
            onNotificationsChange(false)
            Toast.makeText(context, s.settingsNotifDenied, Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                }
                Text(s.settingsTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
        }

        // Language selector
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.settingsLanguage, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = preferences.languageCode == "de",
                        onClick = { onLanguageChange("de") },
                        label = { Text("Deutsch") },
                        modifier = Modifier.testTag("lang_chip_de")
                    )
                    FilterChip(
                        selected = preferences.languageCode == "en",
                        onClick = { onLanguageChange("en") },
                        label = { Text("English") },
                        modifier = Modifier.testTag("lang_chip_en")
                    )
                }
            }
        }

        // Display & Performance Toggles
        item {
            GlassCard {
                ToggleRow(
                    icon = Icons.Outlined.DarkMode,
                    title = s.settingsDarkMode,
                    checked = preferences.darkMode,
                    onCheckedChange = onDarkModeChange,
                    testTag = "dark_mode_switch"
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    icon = Icons.Outlined.Animation,
                    title = s.settingsAnimations,
                    checked = preferences.animationsEnabled,
                    onCheckedChange = onAnimationsChange,
                    testTag = "animations_switch"
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    icon = Icons.Outlined.Notifications,
                    title = s.settingsNotifications,
                    checked = preferences.notificationsEnabled,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onNotificationsChange(true)
                            else notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onNotificationsChange(enable)
                        }
                    },
                    testTag = "notifications_switch"
                )
            }
        }

        // Monitoring Interval
        item {
            GlassCard {
                Text(s.settingsMonitorInterval, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1000L to "1s", 3000L to "3s", 5000L to "5s", 10000L to "10s").forEach { (ms, label) ->
                        FilterChip(
                            selected = preferences.monitorIntervalMs == ms,
                            onClick = { onIntervalChange(ms) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Update System (secure interface, clearly shows Not Connected if unconfigured)
        item {
            GlassCard(glowAccent = MaterialTheme.colorScheme.primary) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.settingsUpdateTitle, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.weight(1f))
                    StatusPill(text = "v1.0.0", color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = endpointDraft,
                    onValueChange = {
                        endpointDraft = it
                        onUpdateEndpointChange(it)
                    },
                    label = { Text(s.settingsUpdateEndpointHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onCheckUpdates,
                    enabled = !isCheckingUpdates,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("check_updates_button")
                ) {
                    if (isCheckingUpdates) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(s.settingsCheckUpdates)
                }
                when (updateResult) {
                    is UpdateCheckResult.NotConnected -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(s.settingsUpdateNotConnected, style = MaterialTheme.typography.bodySmall, color = extra.warning)
                    }
                    is UpdateCheckResult.Error -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(updateResult.reason, style = MaterialTheme.typography.bodySmall, color = extra.danger)
                    }
                    is UpdateCheckResult.UpToDate -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Up to date (v1.0.0)", style = MaterialTheme.typography.bodySmall, color = extra.success)
                    }
                    is UpdateCheckResult.UpdateAvailable -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${updateResult.versionName} (${if (updateResult.signatureVerified) "Verified" else "Unverified"})", style = MaterialTheme.typography.bodySmall)
                    }
                    null -> Unit
                }
            }
        }

        // Backup shortcut
        item {
            ActionRowCard(
                icon = Icons.Outlined.Backup,
                title = s.settingsBackupShortcut,
                subtitle = s.backupSubtitle,
                accent = extra.success,
                onClick = onOpenBackup
            )
        }

        // Privacy & App Info
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = extra.success)
                    Text(s.settingsPrivacy, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(s.settingsPrivacyBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.settingsAppInfo, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("${s.appName} · ${s.settingsVersion} 1.0.0", style = MaterialTheme.typography.labelMedium)
                Text("com.aistudio.lqstweaks.k4mxp9", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Reset Settings
        item {
            Button(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = extra.dangerContainer,
                    contentColor = extra.danger
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("reset_settings_button")
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.settingsResetAll)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(s.settingsResetConfirmTitle) },
            text = { Text(s.settingsResetConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetSettings {
                            Toast.makeText(context, s.settingsResetDone, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extra.danger)
                ) { Text(s.reset) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
