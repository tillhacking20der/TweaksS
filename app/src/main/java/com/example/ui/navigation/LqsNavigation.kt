package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackupEntity
import com.example.data.local.ExtensionEntity
import com.example.data.local.ExtensionLogEntity
import com.example.data.local.GameEntity
import com.example.data.local.ImportedWallpaperEntity
import com.example.core.model.AppPreferencesState
import com.example.core.model.DeviceTelemetry
import com.example.core.model.GamingProfileType
import com.example.core.model.InstalledAppInfo
import com.example.core.model.TelemetrySample
import com.example.core.model.UpdateCheckResult
import com.example.core.model.WallpaperItem
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExtensionsScreen
import com.example.ui.screens.GamingScreen
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OptimizerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WallpaperScreen
import com.example.ui.theme.LocalLqsColors

data class NavTab(
    val route: String,
    val label: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val PrimaryTabs = listOf(
    NavTab("dashboard", { it.navDashboard }, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavTab("monitor", { it.navMonitor }, Icons.Rounded.MonitorHeart, Icons.Outlined.MonitorHeart),
    NavTab("optimize", { it.navOptimize }, Icons.Rounded.Bolt, Icons.Outlined.Bolt),
    NavTab("gaming", { it.navGaming }, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    NavTab("studio", { it.navStudio }, Icons.Rounded.Wallpaper, Icons.Outlined.Wallpaper),
    NavTab("more", { it.navMore }, Icons.Rounded.GridView, Icons.Outlined.GridView)
)

@Composable
fun LqsAppShell(
    telemetry: DeviceTelemetry,
    history: List<TelemetrySample>,
    preferences: AppPreferencesState,
    isMonitoringPaused: Boolean,
    isScanning: Boolean,
    installedApps: List<InstalledAppInfo>,
    games: List<GameEntity>,
    builtInWallpapers: List<WallpaperItem>,
    importedWallpapers: List<ImportedWallpaperEntity>,
    favoriteWallpaperIds: List<String>,
    extensions: List<ExtensionEntity>,
    extensionLogs: List<ExtensionLogEntity>,
    backups: List<BackupEntity>,
    auditLogs: List<AuditLogEntity>,
    updateResult: UpdateCheckResult?,
    isCheckingUpdates: Boolean,
    onRunScan: () -> Unit,
    onToggleMonitorPause: () -> Unit,
    onIntervalChange: (Long) -> Unit,
    onLoadInstalledApps: () -> Unit,
    onClearOwnCache: ((Boolean) -> Unit) -> Unit,
    onLogAction: (String, String) -> Unit,
    onSelectGamingProfile: (GamingProfileType) -> Unit,
    onSaveCustomNote: (String) -> Unit,
    onAddGame: (String, String, GamingProfileType) -> Unit,
    onUpdateGameProfile: (Long, GamingProfileType) -> Unit,
    onDeleteGame: (Long, String) -> Unit,
    onToggleWallpaperFavorite: (String) -> Unit,
    onAddImportedWallpaper: (String, String) -> Unit,
    onRemoveImportedWallpaper: (String) -> Unit,
    onToggleExtension: (String, Boolean) -> Unit,
    onRunExtensionsSelfCheck: () -> Unit,
    onClearExtensionLogs: () -> Unit,
    onCreateBackup: (String, (BackupEntity) -> Unit) -> Unit,
    onRestoreBackup: (String, (Boolean) -> Unit) -> Unit,
    onDeleteBackup: (Long) -> Unit,
    onLanguageChange: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onUpdateEndpointChange: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onResetSettings: (() -> Unit) -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "dashboard"
    val s = LocalAppStrings.current
    val extra = LocalLqsColors.current
    val bgColor = MaterialTheme.colorScheme.background
    val glowPrimary = MaterialTheme.colorScheme.primary
    val glowViolet = extra.violet

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateSub: (String) -> Unit = { route ->
        navController.navigate(route) { launchSingleTop = true }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                // Subtle ambient neon atmospheric gradients for obsidian depth
                if (extra.isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowPrimary.copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.08f),
                            radius = size.maxDimension * 0.55f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowViolet.copy(alpha = 0.07f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.72f),
                            radius = size.maxDimension * 0.5f
                        )
                    )
                }
            }
    ) {
        val useRail = maxWidth >= 600.dp

        val isRouteSelected: (String) -> Boolean = { tabRoute ->
            currentRoute == tabRoute ||
                (tabRoute == "more" && currentRoute in listOf("extensions", "backup", "settings"))
        }

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 0.dp
                    ) {
                        PrimaryTabs.forEach { tab ->
                            val selected = isRouteSelected(tab.route)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label(s)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label(s),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        PrimaryTabs.forEach { tab ->
                            val selected = isRouteSelected(tab.route)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label(s)
                                    )
                                },
                                label = { Text(tab.label(s), maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                telemetry = telemetry,
                                preferences = preferences,
                                isScanning = isScanning,
                                auditLogs = auditLogs,
                                onRunScan = onRunScan,
                                onNavigateRoute = { r ->
                                    if (r in listOf("monitor", "optimize", "gaming", "studio")) navigateTab(r)
                                    else navigateSub(r)
                                }
                            )
                        }
                        composable("monitor") {
                            MonitorScreen(
                                telemetry = telemetry,
                                history = history,
                                intervalMs = preferences.monitorIntervalMs,
                                isPaused = isMonitoringPaused,
                                onTogglePause = onToggleMonitorPause,
                                onChangeInterval = onIntervalChange
                            )
                        }
                        composable("optimize") {
                            OptimizerScreen(
                                telemetry = telemetry,
                                installedApps = installedApps,
                                onLoadInstalledApps = onLoadInstalledApps,
                                onClearOwnCache = onClearOwnCache,
                                onLogAction = onLogAction
                            )
                        }
                        composable("gaming") {
                            GamingScreen(
                                telemetry = telemetry,
                                preferences = preferences,
                                games = games,
                                installedApps = installedApps,
                                onLoadInstalledApps = onLoadInstalledApps,
                                onSelectProfile = onSelectGamingProfile,
                                onSaveCustomNote = onSaveCustomNote,
                                onAddGame = onAddGame,
                                onUpdateGameProfile = onUpdateGameProfile,
                                onDeleteGame = onDeleteGame
                            )
                        }
                        composable("studio") {
                            WallpaperScreen(
                                builtInWallpapers = builtInWallpapers,
                                importedWallpapers = importedWallpapers,
                                favoriteIds = favoriteWallpaperIds,
                                onToggleFavorite = onToggleWallpaperFavorite,
                                onAddImported = onAddImportedWallpaper,
                                onRemoveImported = onRemoveImportedWallpaper,
                                onLogAction = onLogAction
                            )
                        }
                        composable("more") {
                            MoreHubScreen(onNavigateRoute = navigateSub)
                        }
                        composable("extensions") {
                            ExtensionsScreen(
                                extensions = extensions,
                                logs = extensionLogs,
                                onToggleExtension = onToggleExtension,
                                onRunSelfCheck = onRunExtensionsSelfCheck,
                                onClearLogs = onClearExtensionLogs,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("backup") {
                            BackupScreen(
                                backups = backups,
                                onCreateBackup = onCreateBackup,
                                onRestoreBackup = onRestoreBackup,
                                onDeleteBackup = onDeleteBackup,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                preferences = preferences,
                                updateResult = updateResult,
                                isCheckingUpdates = isCheckingUpdates,
                                onLanguageChange = onLanguageChange,
                                onDarkModeChange = onDarkModeChange,
                                onAnimationsChange = onAnimationsChange,
                                onIntervalChange = onIntervalChange,
                                onNotificationsChange = onNotificationsChange,
                                onUpdateEndpointChange = onUpdateEndpointChange,
                                onCheckUpdates = onCheckUpdates,
                                onOpenBackup = { navigateSub("backup") },
                                onResetSettings = onResetSettings,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
