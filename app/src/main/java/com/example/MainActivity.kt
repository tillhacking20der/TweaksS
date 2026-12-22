package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.stringsForCode
import com.example.ui.navigation.LqsAppShell
import com.example.ui.theme.LqsAndroidTweaksTheme
import com.example.viewmodel.AppContainer
import com.example.viewmodel.LqsMainViewModel
import com.example.viewmodel.LqsViewModelFactory

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContainer = AppContainer(applicationContext)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val vm: LqsMainViewModel = viewModel(factory = LqsViewModelFactory(appContainer))

            val preferences by vm.preferences.collectAsStateWithLifecycle()
            val telemetry by vm.telemetry.collectAsStateWithLifecycle()
            val history by vm.history.collectAsStateWithLifecycle()
            val isPaused by vm.isMonitoringPaused.collectAsStateWithLifecycle()
            val isScanning by vm.isScanning.collectAsStateWithLifecycle()
            val installedApps by vm.installedApps.collectAsStateWithLifecycle()
            val games by vm.games.collectAsStateWithLifecycle()
            val importedWallpapers by vm.importedWallpapers.collectAsStateWithLifecycle()
            val favoriteWallpaperIds by vm.favoriteWallpaperIds.collectAsStateWithLifecycle()
            val extensions by vm.extensions.collectAsStateWithLifecycle()
            val extensionLogs by vm.extensionLogs.collectAsStateWithLifecycle()
            val backups by vm.backups.collectAsStateWithLifecycle()
            val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
            val updateResult by vm.updateResult.collectAsStateWithLifecycle()
            val isCheckingUpdates by vm.isCheckingUpdates.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = if (preferences.darkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (preferences.darkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            LqsAndroidTweaksTheme(
                darkTheme = preferences.darkMode,
                strings = stringsForCode(preferences.languageCode),
                animationsEnabled = preferences.animationsEnabled
            ) {
                LqsAppShell(
                    telemetry = telemetry,
                    history = history,
                    preferences = preferences,
                    isMonitoringPaused = isPaused,
                    isScanning = isScanning,
                    installedApps = installedApps,
                    games = games,
                    builtInWallpapers = vm.builtInWallpapers,
                    importedWallpapers = importedWallpapers,
                    favoriteWallpaperIds = favoriteWallpaperIds,
                    extensions = extensions,
                    extensionLogs = extensionLogs,
                    backups = backups,
                    auditLogs = auditLogs,
                    updateResult = updateResult,
                    isCheckingUpdates = isCheckingUpdates,
                    onRunScan = vm::runSystemScan,
                    onToggleMonitorPause = vm::toggleMonitoringPaused,
                    onIntervalChange = vm::setMonitorInterval,
                    onLoadInstalledApps = { vm.loadInstalledApps(this@MainActivity) },
                    onClearOwnCache = vm::clearOwnCache,
                    onLogAction = vm::logAction,
                    onSelectGamingProfile = vm::setActiveGamingProfile,
                    onSaveCustomNote = vm::saveCustomProfileNote,
                    onAddGame = vm::addGame,
                    onUpdateGameProfile = vm::updateGameProfile,
                    onDeleteGame = vm::deleteGame,
                    onToggleWallpaperFavorite = vm::toggleWallpaperFavorite,
                    onAddImportedWallpaper = vm::addImportedWallpaper,
                    onRemoveImportedWallpaper = vm::removeImportedWallpaper,
                    onToggleExtension = vm::setExtensionEnabled,
                    onRunExtensionsSelfCheck = vm::runExtensionsSelfCheck,
                    onClearExtensionLogs = vm::clearExtensionLogs,
                    onCreateBackup = vm::createBackup,
                    onRestoreBackup = vm::restoreBackup,
                    onDeleteBackup = vm::deleteBackup,
                    onLanguageChange = vm::setLanguage,
                    onDarkModeChange = vm::setDarkMode,
                    onAnimationsChange = vm::setAnimationsEnabled,
                    onNotificationsChange = vm::setNotificationsEnabled,
                    onUpdateEndpointChange = vm::setUpdateEndpointUrl,
                    onCheckUpdates = vm::checkForUpdates,
                    onResetSettings = vm::resetAllSettings
                )
            }
        }
    }
}
