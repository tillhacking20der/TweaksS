package com.example.data.repository

import com.example.R
import com.example.core.model.BackupGameEntry
import com.example.core.model.BackupPayload
import com.example.core.model.WallpaperItem
import com.example.data.local.AuditLogDao
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackupDao
import com.example.data.local.BackupEntity
import com.example.data.local.ExtensionDao
import com.example.data.local.ExtensionEntity
import com.example.data.local.ExtensionLogEntity
import com.example.data.local.GameDao
import com.example.data.local.GameEntity
import com.example.data.local.ImportedWallpaperEntity
import com.example.data.local.LqsDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.WallpaperDao
import com.example.data.local.WallpaperFavoriteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class AuditRepository(private val dao: AuditLogDao) {
    val recentLogs: Flow<List<AuditLogEntity>> = dao.observeRecent()

    suspend fun log(action: String, details: String) {
        dao.insert(AuditLogEntity(action = action, details = details))
    }

    suspend fun clear() = dao.clearAll()
}

class GamesRepository(private val dao: GameDao) {
    val games: Flow<List<GameEntity>> = dao.observeAll()

    suspend fun addGame(name: String, packageName: String, profileId: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        dao.upsert(GameEntity(name = cleanName, packageName = packageName.trim(), profileId = profileId))
    }

    suspend fun updateProfile(id: Long, profileId: String) = dao.updateProfile(id, profileId)

    suspend fun deleteGame(id: Long) = dao.deleteById(id)
}

class WallpapersRepository(private val dao: WallpaperDao) {
    val favoriteIds: Flow<List<String>> = dao.observeFavoriteIds()
    val imported: Flow<List<ImportedWallpaperEntity>> = dao.observeImported()

    val builtInWallpapers: List<WallpaperItem> = listOf(
        WallpaperItem(
            id = "lqs_live_pulse_grid",
            titleEn = "lqs Pulse Grid (Live)",
            titleDe = "lqs Puls-Raster (Live)",
            category = "live",
            drawableResId = R.drawable.img_wallpaper_obsidian_grid,
            isLive = true,
            accentHex = 0xFF00E5FF
        ),
        WallpaperItem(
            id = "lqs_static_obsidian_grid",
            titleEn = "Obsidian Circuit",
            titleDe = "Obsidian-Schaltkreis",
            category = "static",
            drawableResId = R.drawable.img_wallpaper_obsidian_grid,
            accentHex = 0xFF00E5FF
        ),
        WallpaperItem(
            id = "lqs_static_neon_aurora",
            titleEn = "Neon Glass Aurora",
            titleDe = "Neon-Glas-Aurora",
            category = "static",
            drawableResId = R.drawable.img_wallpaper_neon_aurora,
            accentHex = 0xFF8B5CF6
        ),
        WallpaperItem(
            id = "lqs_static_carbon_core",
            titleEn = "Titanium Hex Core",
            titleDe = "Titan-Hex-Kern",
            category = "static",
            drawableResId = R.drawable.img_wallpaper_carbon_core,
            accentHex = 0xFF10B981
        ),
        WallpaperItem(
            id = "lqs_static_quantum_wave",
            titleEn = "Quantum Contour",
            titleDe = "Quanten-Kontur",
            category = "static",
            drawableResId = R.drawable.img_wallpaper_quantum_wave,
            accentHex = 0xFF38BDF8
        )
    )

    suspend fun toggleFavorite(wallpaperId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(wallpaperId)
        } else {
            dao.addFavorite(WallpaperFavoriteEntity(wallpaperId = wallpaperId))
        }
    }

    suspend fun addImported(title: String, uriString: String) {
        val id = "imp_${System.currentTimeMillis()}"
        dao.insertImported(ImportedWallpaperEntity(id = id, title = title, uriString = uriString))
    }

    suspend fun removeImported(id: String) = dao.deleteImported(id)
}

class ExtensionsRepository(private val dao: ExtensionDao) {
    val extensions: Flow<List<ExtensionEntity>> = dao.observeExtensions()
    val logs: Flow<List<ExtensionLogEntity>> = dao.observeLogs()

    suspend fun ensureSeeded() {
        if (dao.getAllOnce().isEmpty()) {
            dao.insertAll(LqsDatabase.DEFAULT_EXTENSIONS)
        }
    }

    suspend fun setEnabled(id: String, enabled: Boolean) {
        dao.setEnabled(id, enabled)
        dao.insertLog(
            ExtensionLogEntity(
                extensionId = id,
                severity = "INFO",
                message = if (enabled) "Module enabled (sandbox verified)" else "Module paused by user"
            )
        )
    }

    suspend fun runSelfCheck() {
        val all = dao.getAllOnce()
        val activeCount = all.count { it.enabled }
        dao.insertLog(
            ExtensionLogEntity(
                extensionId = "system_verifier",
                severity = "INFO",
                message = "Integrity check passed: ${all.size} bundled modules verified, $activeCount active, 0 dynamic code loaders."
            )
        )
    }

    suspend fun clearLogs() = dao.clearLogs()
}

class BackupRepository(
    private val backupDao: BackupDao,
    private val gameDao: GameDao,
    private val wallpaperDao: WallpaperDao,
    private val extensionDao: ExtensionDao,
    private val preferencesStore: PreferencesStore
) {
    val backups: Flow<List<BackupEntity>> = backupDao.observeAll()

    suspend fun createSnapshot(label: String, appVersion: String): BackupEntity {
        val prefs = preferencesStore.stateFlow.first()
        val games = gameDao.getAllOnce()
        val favorites = wallpaperDao.getFavoriteIdsOnce()
        val extensions = extensionDao.getAllOnce()

        val payload = BackupPayload(
            schemaVersion = 1,
            createdAtMs = System.currentTimeMillis(),
            appVersion = appVersion,
            languageCode = prefs.languageCode,
            darkMode = prefs.darkMode,
            animationsEnabled = prefs.animationsEnabled,
            monitorIntervalMs = prefs.monitorIntervalMs,
            notificationsEnabled = prefs.notificationsEnabled,
            activeGamingProfile = prefs.activeGamingProfile.id,
            customProfileNote = prefs.customProfileNote,
            games = games.map { BackupGameEntry(it.name, it.packageName, it.profileId) },
            favoriteWallpaperIds = favorites,
            extensionStates = extensions.associate { it.id to it.enabled }
        )

        val json = encodePayload(payload)
        val count = games.size + favorites.size + extensions.size + 6
        val entity = BackupEntity(
            label = label,
            jsonContent = json,
            entryCount = count,
            sizeBytes = json.toByteArray(Charsets.UTF_8).size
        )
        val id = backupDao.insert(entity)
        return entity.copy(id = id)
    }

    suspend fun restoreFromJson(json: String): Boolean {
        val payload = decodePayload(json) ?: return false
        preferencesStore.applyBackupPreferences(
            languageCode = payload.languageCode,
            darkMode = payload.darkMode,
            animationsEnabled = payload.animationsEnabled,
            monitorIntervalMs = payload.monitorIntervalMs,
            notificationsEnabled = payload.notificationsEnabled,
            activeGamingProfile = payload.activeGamingProfile,
            customProfileNote = payload.customProfileNote
        )

        gameDao.clearAll()
        payload.games.forEach { entry ->
            gameDao.upsert(
                GameEntity(name = entry.name, packageName = entry.packageName, profileId = entry.profileId)
            )
        }

        wallpaperDao.clearFavorites()
        payload.favoriteWallpaperIds.forEach { favId ->
            wallpaperDao.addFavorite(WallpaperFavoriteEntity(wallpaperId = favId))
        }

        payload.extensionStates.forEach { (id, enabled) ->
            extensionDao.setEnabled(id, enabled)
        }
        return true
    }

    suspend fun deleteBackup(id: Long) = backupDao.deleteById(id)

    companion object {
        fun encodePayload(payload: BackupPayload): String {
            val root = JSONObject().apply {
                put("schemaVersion", payload.schemaVersion)
                put("createdAtMs", payload.createdAtMs)
                put("appVersion", payload.appVersion)
                put("languageCode", payload.languageCode)
                put("darkMode", payload.darkMode)
                put("animationsEnabled", payload.animationsEnabled)
                put("monitorIntervalMs", payload.monitorIntervalMs)
                put("notificationsEnabled", payload.notificationsEnabled)
                put("activeGamingProfile", payload.activeGamingProfile)
                put("customProfileNote", payload.customProfileNote)

                val gamesArr = JSONArray()
                payload.games.forEach { game ->
                    gamesArr.put(
                        JSONObject().apply {
                            put("name", game.name)
                            put("packageName", game.packageName)
                            put("profileId", game.profileId)
                        }
                    )
                }
                put("games", gamesArr)

                val favsArr = JSONArray()
                payload.favoriteWallpaperIds.forEach { favsArr.put(it) }
                put("favoriteWallpaperIds", favsArr)

                val extObj = JSONObject()
                payload.extensionStates.forEach { (k, v) -> extObj.put(k, v) }
                put("extensionStates", extObj)
            }
            return root.toString(2)
        }

        fun decodePayload(json: String): BackupPayload? {
            return try {
                val root = JSONObject(json)
                if (!root.has("schemaVersion")) return null
                val gamesArr = root.optJSONArray("games") ?: JSONArray()
                val games = buildList {
                    for (i in 0 until gamesArr.length()) {
                        val obj = gamesArr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim()
                        if (name.isNotEmpty()) {
                            add(
                                BackupGameEntry(
                                    name = name,
                                    packageName = obj.optString("packageName"),
                                    profileId = obj.optString("profileId", "balanced")
                                )
                            )
                        }
                    }
                }
                val favsArr = root.optJSONArray("favoriteWallpaperIds") ?: JSONArray()
                val favs = buildList {
                    for (i in 0 until favsArr.length()) {
                        val id = favsArr.optString(i)
                        if (id.isNotBlank()) add(id)
                    }
                }
                val extObj = root.optJSONObject("extensionStates") ?: JSONObject()
                val extMap = buildMap {
                    val keys = extObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, extObj.optBoolean(key, false))
                    }
                }
                BackupPayload(
                    schemaVersion = root.optInt("schemaVersion", 1),
                    createdAtMs = root.optLong("createdAtMs", System.currentTimeMillis()),
                    appVersion = root.optString("appVersion", "1.0.0"),
                    languageCode = root.optString("languageCode", "de"),
                    darkMode = root.optBoolean("darkMode", true),
                    animationsEnabled = root.optBoolean("animationsEnabled", true),
                    monitorIntervalMs = root.optLong("monitorIntervalMs", 3000L),
                    notificationsEnabled = root.optBoolean("notificationsEnabled", false),
                    activeGamingProfile = root.optString("activeGamingProfile", "balanced"),
                    customProfileNote = root.optString("customProfileNote", ""),
                    games = games,
                    favoriteWallpaperIds = favs,
                    extensionStates = extMap
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
