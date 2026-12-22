package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games ORDER BY addedAtMs DESC")
    suspend fun getAllOnce(): List<GameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(game: GameEntity)

    @Query("UPDATE games SET profileId = :profileId WHERE id = :id")
    suspend fun updateProfile(id: Long, profileId: String)

    @Query("DELETE FROM games WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM games")
    suspend fun clearAll()
}

@Dao
interface WallpaperDao {
    @Query("SELECT wallpaperId FROM wallpaper_favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT wallpaperId FROM wallpaper_favorites")
    suspend fun getFavoriteIdsOnce(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: WallpaperFavoriteEntity)

    @Query("DELETE FROM wallpaper_favorites WHERE wallpaperId = :wallpaperId")
    suspend fun removeFavorite(wallpaperId: String)

    @Query("DELETE FROM wallpaper_favorites")
    suspend fun clearFavorites()

    @Query("SELECT * FROM imported_wallpapers ORDER BY importedAtMs DESC")
    fun observeImported(): Flow<List<ImportedWallpaperEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImported(entity: ImportedWallpaperEntity)

    @Query("DELETE FROM imported_wallpapers WHERE id = :id")
    suspend fun deleteImported(id: String)
}

@Dao
interface ExtensionDao {
    @Query("SELECT * FROM extensions ORDER BY nameEn ASC")
    fun observeExtensions(): Flow<List<ExtensionEntity>>

    @Query("SELECT * FROM extensions")
    suspend fun getAllOnce(): List<ExtensionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExtensionEntity>)

    @Query("UPDATE extensions SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("SELECT * FROM extension_logs ORDER BY timestampMs DESC LIMIT 60")
    fun observeLogs(): Flow<List<ExtensionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ExtensionLogEntity)

    @Query("DELETE FROM extension_logs")
    suspend fun clearLogs()
}

@Dao
interface BackupDao {
    @Query("SELECT * FROM backups ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<BackupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(backup: BackupEntity): Long

    @Query("DELETE FROM backups WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestampMs DESC LIMIT 40")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
}
