package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.AppPreferencesState
import com.example.core.model.DeviceTelemetry
import com.example.core.model.GamingProfileType
import com.example.core.model.InstalledAppInfo
import com.example.core.model.TelemetrySample
import com.example.core.model.UpdateCheckResult
import com.example.core.model.WallpaperItem
import com.example.core.system.SystemSettingsLauncher
import com.example.core.system.TelemetryProvider
import com.example.core.system.UpdateSource
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackupEntity
import com.example.data.local.ExtensionEntity
import com.example.data.local.ExtensionLogEntity
import com.example.data.local.GameEntity
import com.example.data.local.ImportedWallpaperEntity
import com.example.data.local.PreferencesStore
import com.example.data.repository.AuditRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.ExtensionsRepository
import com.example.data.repository.GamesRepository
import com.example.data.repository.WallpapersRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LqsMainViewModel(
    private val preferencesStore: PreferencesStore,
    private val telemetryProvider: TelemetryProvider,
    private val updateSource: UpdateSource,
    private val auditRepository: AuditRepository,
    private val gamesRepository: GamesRepository,
    private val wallpapersRepository: WallpapersRepository,
    private val extensionsRepository: ExtensionsRepository,
    private val backupRepository: BackupRepository,
    private val appVersionName: String = "1.0.0"
) : ViewModel() {

    val preferences: StateFlow<AppPreferencesState> = preferencesStore.stateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferencesState())

    val games: StateFlow<List<GameEntity>> = gamesRepository.games
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteWallpaperIds: StateFlow<List<String>> = wallpapersRepository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importedWallpapers: StateFlow<List<ImportedWallpaperEntity>> = wallpapersRepository.imported
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val builtInWallpapers: List<WallpaperItem> = wallpapersRepository.builtInWallpapers

    val extensions: StateFlow<List<ExtensionEntity>> = extensionsRepository.extensions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val extensionLogs: StateFlow<List<ExtensionLogEntity>> = extensionsRepository.logs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backups: StateFlow<List<BackupEntity>> = backupRepository.backups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = auditRepository.recentLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _history = MutableStateFlow<List<TelemetrySample>>(emptyList())
    val history: StateFlow<List<TelemetrySample>> = _history.asStateFlow()

    private val _isMonitoringPaused = MutableStateFlow(false)
    val isMonitoringPaused: StateFlow<Boolean> = _isMonitoringPaused.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _updateResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateResult: StateFlow<UpdateCheckResult?> = _updateResult.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private var monitorJob: Job? = null

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                extensionsRepository.ensureSeeded()
            }
            refreshTelemetryOnce()
        }
        startMonitoringLoop()
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            while (isActive) {
                if (!_isMonitoringPaused.value) {
                    refreshTelemetryOnce()
                }
                val interval = preferences.value.monitorIntervalMs.coerceIn(1000L, 15000L)
                delay(interval)
            }
        }
    }

    suspend fun refreshTelemetryOnce() {
        val snapshot = withContext(Dispatchers.IO) { telemetryProvider.readTelemetry() }
        _telemetry.value = snapshot
        _history.update { current ->
            val next = current + TelemetrySample(
                timestampMs = snapshot.timestampMs,
                ramPct = snapshot.ramUsageFraction?.times(100f),
                batteryTempC = snapshot.batteryTempC
            )
            next.takeLast(24)
        }
    }

    fun toggleMonitoringPaused() {
        _isMonitoringPaused.update { !it }
    }

    fun runSystemScan() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            delay(650L)
            refreshTelemetryOnce()
            val now = System.currentTimeMillis()
            preferencesStore.setLastScanTimestamp(now)
            auditRepository.log("SCAN", "System telemetry scan completed")
            _isScanning.value = false
        }
    }

    fun clearOwnCache(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { telemetryProvider.clearOwnCache() }
            refreshTelemetryOnce()
            if (ok) {
                auditRepository.log("CACHE", "Cleared lqs local cache")
            }
            onDone(ok)
        }
    }

    fun logAction(action: String, details: String) {
        viewModelScope.launch { auditRepository.log(action, details) }
    }

    fun loadInstalledApps(context: android.content.Context) {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                SystemSettingsLauncher.queryLaunchableApps(context)
            }
            _installedApps.value = list
        }
    }

    // Gaming
    fun setActiveGamingProfile(profile: GamingProfileType) {
        viewModelScope.launch {
            preferencesStore.setActiveGamingProfile(profile)
            auditRepository.log("GAMING", "Profile set to ${profile.id}")
        }
    }

    fun saveCustomProfileNote(note: String) {
        viewModelScope.launch {
            preferencesStore.setCustomProfileNote(note)
        }
    }

    fun addGame(name: String, packageName: String, profile: GamingProfileType) {
        viewModelScope.launch {
            gamesRepository.addGame(name, packageName, profile.id)
            auditRepository.log("GAMING", "Added game: $name")
        }
    }

    fun updateGameProfile(id: Long, profile: GamingProfileType) {
        viewModelScope.launch {
            gamesRepository.updateProfile(id, profile.id)
        }
    }

    fun deleteGame(id: Long, name: String) {
        viewModelScope.launch {
            gamesRepository.deleteGame(id)
            auditRepository.log("GAMING", "Removed game: $name")
        }
    }

    // Wallpapers
    fun toggleWallpaperFavorite(wallpaperId: String) {
        val isFav = favoriteWallpaperIds.value.contains(wallpaperId)
        viewModelScope.launch {
            wallpapersRepository.toggleFavorite(wallpaperId, isFav)
        }
    }

    fun addImportedWallpaper(title: String, uriString: String) {
        viewModelScope.launch {
            wallpapersRepository.addImported(title, uriString)
            auditRepository.log("WALLPAPER", "Imported image: $title")
        }
    }

    fun removeImportedWallpaper(id: String) {
        viewModelScope.launch {
            wallpapersRepository.removeImported(id)
        }
    }

    // Extensions
    fun setExtensionEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch {
            extensionsRepository.setEnabled(id, enabled)
            auditRepository.log("EXTENSION", "$id -> ${if (enabled) "enabled" else "disabled"}")
        }
    }

    fun runExtensionsSelfCheck() {
        viewModelScope.launch {
            extensionsRepository.runSelfCheck()
            auditRepository.log("EXTENSION", "Module integrity self-check executed")
        }
    }

    fun clearExtensionLogs() {
        viewModelScope.launch { extensionsRepository.clearLogs() }
    }

    // Backup & Restore
    fun createBackup(label: String, onCreated: (BackupEntity) -> Unit = {}) {
        viewModelScope.launch {
            val entity = backupRepository.createSnapshot(label, appVersionName)
            auditRepository.log("BACKUP", "Created backup: ${entity.label}")
            onCreated(entity)
        }
    }

    fun restoreBackup(json: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = backupRepository.restoreFromJson(json)
            if (ok) {
                auditRepository.log("RESTORE", "Restored configuration snapshot")
            }
            onResult(ok)
        }
    }

    fun deleteBackup(id: Long) {
        viewModelScope.launch {
            backupRepository.deleteBackup(id)
        }
    }

    // Settings
    fun setLanguage(code: String) {
        viewModelScope.launch {
            preferencesStore.setLanguage(code)
            auditRepository.log("SETTINGS", "Language changed to $code")
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setDarkMode(enabled)
        }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAnimationsEnabled(enabled)
        }
    }

    fun setMonitorInterval(intervalMs: Long) {
        viewModelScope.launch {
            preferencesStore.setMonitorInterval(intervalMs)
            startMonitoringLoop()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setNotificationsEnabled(enabled)
        }
    }

    fun setUpdateEndpointUrl(url: String) {
        viewModelScope.launch {
            preferencesStore.setUpdateEndpointUrl(url)
            _updateResult.value = null
        }
    }

    fun checkForUpdates() {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            val result = withContext(Dispatchers.IO) {
                updateSource.checkForUpdate(appVersionName, preferences.value.updateEndpointUrl)
            }
            _updateResult.value = result
            auditRepository.log("UPDATE", "Checked update source (${result::class.simpleName})")
            _isCheckingUpdates.value = false
        }
    }

    fun resetAllSettings(onDone: () -> Unit) {
        viewModelScope.launch {
            preferencesStore.resetDefaults()
            auditRepository.log("SETTINGS", "Reset preferences to defaults")
            onDone()
        }
    }

    override fun onCleared() {
        super.onCleared()
        monitorJob?.cancel()
    }
}

class LqsViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LqsMainViewModel::class.java)) {
            return LqsMainViewModel(
                preferencesStore = container.preferencesStore,
                telemetryProvider = container.telemetryProvider,
                updateSource = container.updateSource,
                auditRepository = container.auditRepository,
                gamesRepository = container.gamesRepository,
                wallpapersRepository = container.wallpapersRepository,
                extensionsRepository = container.extensionsRepository,
                backupRepository = container.backupRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
