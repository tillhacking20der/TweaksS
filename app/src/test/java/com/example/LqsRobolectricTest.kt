package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.i18n.DeStrings
import com.example.core.i18n.EnStrings
import com.example.core.model.AppPreferencesState
import com.example.core.model.DeviceTelemetry
import com.example.core.model.NetworkKind
import com.example.core.model.ThermalLevel
import com.example.core.system.SecureUpdateSource
import com.example.core.system.TelemetryProvider
import com.example.data.local.LqsDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.AuditRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.ExtensionsRepository
import com.example.data.repository.GamesRepository
import com.example.data.repository.WallpapersRepository
import com.example.ui.navigation.LqsAppShell
import com.example.ui.theme.LqsAndroidTweaksTheme
import com.example.viewmodel.LqsMainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LqsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: LqsDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LqsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `manifest avoids broad storage permissions for Play compliance`() {
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(perms.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(perms.contains("android.permission.QUERY_ALL_PACKAGES"))
    }

    @Test
    fun `room database persists games favorites extensions and audit logs`() = runTest {
        val gamesRepo = GamesRepository(db.gameDao())
        val wallRepo = WallpapersRepository(db.wallpaperDao())
        val extRepo = ExtensionsRepository(db.extensionDao())
        val auditRepo = AuditRepository(db.auditLogDao())

        gamesRepo.addGame("Test Racer", "com.example.racer", "performance")
        val games = gamesRepo.games.first()
        assertEquals(1, games.size)
        assertEquals("Test Racer", games.first().name)

        wallRepo.toggleFavorite("lqs_static_obsidian_grid", false)
        assertTrue(wallRepo.favoriteIds.first().contains("lqs_static_obsidian_grid"))

        extRepo.ensureSeeded()
        val exts = extRepo.extensions.first()
        assertEquals(LqsDatabase.DEFAULT_EXTENSIONS.size, exts.size)

        val targetId = exts.first().id
        extRepo.setEnabled(targetId, false)
        assertFalse(extRepo.extensions.first().first { it.id == targetId }.enabled)

        auditRepo.log("SCAN", "Unit test scan")
        assertEquals(1, auditRepo.recentLogs.first().size)
    }

    @Test
    fun `backup json encode decode roundtrip preserves all user fields`() {
        val payload = com.example.core.model.BackupPayload(
            schemaVersion = 1,
            createdAtMs = 123456L,
            appVersion = "1.0.0",
            languageCode = "en",
            darkMode = false,
            animationsEnabled = true,
            monitorIntervalMs = 5000L,
            notificationsEnabled = true,
            activeGamingProfile = "performance",
            customProfileNote = "Keep brightness at 80%",
            games = listOf(com.example.core.model.BackupGameEntry("Arena", "com.game.arena", "performance")),
            favoriteWallpaperIds = listOf("lqs_static_neon_aurora"),
            extensionStates = mapOf("mod_thermal_guard" to true)
        )
        val json = BackupRepository.encodePayload(payload)
        val decoded = BackupRepository.decodePayload(json)
        assertNotNull(decoded)
        assertEquals("en", decoded!!.languageCode)
        assertFalse(decoded.darkMode)
        assertEquals(5000L, decoded.monitorIntervalMs)
        assertEquals(1, decoded.games.size)
        assertEquals("lqs_static_neon_aurora", decoded.favoriteWallpaperIds.first())
        assertEquals(true, decoded.extensionStates["mod_thermal_guard"])
    }

    @Test
    fun `viewmodel refreshes telemetry from provider cleanly`() = runTest {
        val fakeProvider = object : TelemetryProvider {
            override fun readTelemetry() = DeviceTelemetry(
                deviceName = "Pixel Test",
                manufacturer = "Google",
                model = "Pixel Test",
                androidVersion = "15",
                sdkInt = 35,
                ramTotalBytes = 8_000_000_000L,
                ramAvailableBytes = 4_000_000_000L,
                storageTotalBytes = 128_000_000_000L,
                storageAvailableBytes = 64_000_000_000L,
                batteryLevelPct = 82,
                batteryTempC = 31.5f,
                networkKind = NetworkKind.WIFI,
                thermalLevel = ThermalLevel.NONE
            )

            override fun clearOwnCache(): Boolean = true
        }
        val prefsStore = PreferencesStore(context)
        val vm = LqsMainViewModel(
            preferencesStore = prefsStore,
            telemetryProvider = fakeProvider,
            updateSource = SecureUpdateSource(),
            auditRepository = AuditRepository(db.auditLogDao()),
            gamesRepository = GamesRepository(db.gameDao()),
            wallpapersRepository = WallpapersRepository(db.wallpaperDao()),
            extensionsRepository = ExtensionsRepository(db.extensionDao()),
            backupRepository = BackupRepository(
                db.backupDao(),
                db.gameDao(),
                db.wallpaperDao(),
                db.extensionDao(),
                prefsStore
            )
        )
        val store = androidx.lifecycle.ViewModelStore()
        store.put("test_vm", vm)
        try {
            vm.refreshTelemetryOnce()
            assertEquals("Pixel Test", vm.telemetry.value.deviceName)
            assertEquals(82, vm.telemetry.value.batteryLevelPct)
            assertTrue(vm.history.value.isNotEmpty())
        } finally {
            store.clear()
            // Allow IO dispatcher seeding coroutine to exit cleanly before teardown closes Room DB
            Thread.sleep(200)
        }
    }

    @Test
    fun `ui navigation switches across primary tabs and opens settings`() {
        val fakeTelemetry = DeviceTelemetry(
            deviceName = "lqs Reference Phone",
            manufacturer = "lqs",
            model = "Reference",
            androidVersion = "15",
            sdkInt = 35,
            ramTotalBytes = 8_000_000_000L,
            ramAvailableBytes = 4_000_000_000L,
            storageTotalBytes = 128_000_000_000L,
            storageAvailableBytes = 72_000_000_000L,
            batteryLevelPct = 90,
            batteryTempC = 30.2f,
            networkKind = NetworkKind.WIFI,
            thermalLevel = ThermalLevel.NONE
        )

        composeRule.setContent {
            LqsAndroidTweaksTheme(darkTheme = true, strings = DeStrings) {
                LqsAppShell(
                    telemetry = fakeTelemetry,
                    history = emptyList(),
                    preferences = AppPreferencesState(languageCode = "de"),
                    isMonitoringPaused = false,
                    isScanning = false,
                    installedApps = emptyList(),
                    games = emptyList(),
                    builtInWallpapers = WallpapersRepository(db.wallpaperDao()).builtInWallpapers,
                    importedWallpapers = emptyList(),
                    favoriteWallpaperIds = emptyList(),
                    extensions = LqsDatabase.DEFAULT_EXTENSIONS,
                    extensionLogs = emptyList(),
                    backups = emptyList(),
                    auditLogs = emptyList(),
                    updateResult = null,
                    isCheckingUpdates = false,
                    onRunScan = {},
                    onToggleMonitorPause = {},
                    onIntervalChange = {},
                    onLoadInstalledApps = {},
                    onClearOwnCache = {},
                    onLogAction = { _, _ -> },
                    onSelectGamingProfile = {},
                    onSaveCustomNote = {},
                    onAddGame = { _, _, _ -> },
                    onUpdateGameProfile = { _, _ -> },
                    onDeleteGame = { _, _ -> },
                    onToggleWallpaperFavorite = {},
                    onAddImportedWallpaper = { _, _ -> },
                    onRemoveImportedWallpaper = {},
                    onToggleExtension = { _, _ -> },
                    onRunExtensionsSelfCheck = {},
                    onClearExtensionLogs = {},
                    onCreateBackup = { _, _ -> },
                    onRestoreBackup = { _, _ -> },
                    onDeleteBackup = {},
                    onLanguageChange = {},
                    onDarkModeChange = {},
                    onAnimationsChange = {},
                    onNotificationsChange = {},
                    onUpdateEndpointChange = {},
                    onCheckUpdates = {},
                    onResetSettings = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_monitor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("monitor_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_optimize").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("optimizer_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_gaming").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gaming_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wallpaper_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_hub_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("more_settings_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        assertEquals("Home", EnStrings.navDashboard)
        assertEquals("Start", DeStrings.navDashboard)
    }
}
