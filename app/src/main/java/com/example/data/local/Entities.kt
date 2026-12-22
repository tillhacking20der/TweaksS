package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val packageName: String,
    val profileId: String = "balanced",
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallpaper_favorites")
data class WallpaperFavoriteEntity(
    @PrimaryKey val wallpaperId: String,
    val savedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "imported_wallpapers")
data class ImportedWallpaperEntity(
    @PrimaryKey val id: String,
    val title: String,
    val uriString: String,
    val importedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "extensions")
data class ExtensionEntity(
    @PrimaryKey val id: String,
    val nameEn: String,
    val nameDe: String,
    val descEn: String,
    val descDe: String,
    val version: String,
    val permissionsSummaryEn: String,
    val permissionsSummaryDe: String,
    val enabled: Boolean,
    val verifiedChecksum: String
)

@Entity(tableName = "extension_logs")
data class ExtensionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val extensionId: String,
    val severity: String, // INFO, WARN, ERROR
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "backups")
data class BackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val jsonContent: String,
    val entryCount: Int,
    val sizeBytes: Int,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val action: String,
    val details: String,
    val timestampMs: Long = System.currentTimeMillis()
)
