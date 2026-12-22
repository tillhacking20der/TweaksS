package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameEntity::class,
        WallpaperFavoriteEntity::class,
        ImportedWallpaperEntity::class,
        ExtensionEntity::class,
        ExtensionLogEntity::class,
        BackupEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LqsDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun wallpaperDao(): WallpaperDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun backupDao(): BackupDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: LqsDatabase? = null

        fun getInstance(context: Context): LqsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LqsDatabase::class.java,
                    "lqs_tweaks.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        val DEFAULT_EXTENSIONS = listOf(
            ExtensionEntity(
                id = "mod_thermal_guard",
                nameEn = "Thermal Guard Readout",
                nameDe = "Thermal-Wächter",
                descEn = "Monitors PowerManager thermal states and battery temperature spikes during heavy usage.",
                descDe = "Überwacht den Android Thermal-Status und Akkutemperaturen bei hoher Last.",
                version = "1.2.0",
                permissionsSummaryEn = "None (local PowerManager & Battery intent)",
                permissionsSummaryDe = "Keine (lokaler PowerManager & Akku-Intent)",
                enabled = true,
                verifiedChecksum = "SHA256:9f2d…c14a"
            ),
            ExtensionEntity(
                id = "mod_ram_watchdog",
                nameEn = "Memory Pressure Advisor",
                nameDe = "Speicherdruck-Assistent",
                descEn = "Analyzes ActivityManager low-memory flags and recommends safe storage cleanup steps.",
                descDe = "Prüft ActivityManager-Speicherhinweise und gibt sichere Bereinigungstipps.",
                version = "1.0.4",
                permissionsSummaryEn = "None (read-only ActivityManager metrics)",
                permissionsSummaryDe = "Keine (schreibgeschützte ActivityManager-Daten)",
                enabled = true,
                verifiedChecksum = "SHA256:4b8e…7012"
            ),
            ExtensionEntity(
                id = "mod_gaming_dnd_helper",
                nameEn = "Session Focus Shortcut",
                nameDe = "Fokus-Schnellzugriff",
                descEn = "Surfaces quick links to Do Not Disturb and system notification preferences when gaming.",
                descDe = "Bietet Schnellzugriffe auf Bitte-nicht-stören und Benachrichtigungen beim Spielen.",
                version = "1.1.0",
                permissionsSummaryEn = "POST_NOTIFICATIONS (optional, user-initiated)",
                permissionsSummaryDe = "POST_NOTIFICATIONS (optional, nutzergesteuert)",
                enabled = true,
                verifiedChecksum = "SHA256:c7a1…83f9"
            ),
            ExtensionEntity(
                id = "mod_oled_wallpaper_engine",
                nameEn = "Pulse Grid Live Engine",
                nameDe = "Puls-Raster Live-Engine",
                descEn = "Built-in Canvas live wallpaper renderer that pauses automatically when screen turns off.",
                descDe = "Integrierte Canvas-Live-Wallpaper-Engine mit automatischer Pause im Standby.",
                version = "2.0.1",
                permissionsSummaryEn = "SET_WALLPAPER",
                permissionsSummaryDe = "SET_WALLPAPER",
                enabled = true,
                verifiedChecksum = "SHA256:e213…a96b"
            ),
            ExtensionEntity(
                id = "mod_audit_exporter",
                nameEn = "JSON Audit Exporter",
                nameDe = "JSON-Protokoll-Export",
                descEn = "Serializes app preferences and profile backups into human-readable local JSON snapshots.",
                descDe = "Exportiert App-Einstellungen und Profile in lesbare lokale JSON-Dateien.",
                version = "1.0.2",
                permissionsSummaryEn = "Storage Access Framework (zero broad storage permissions)",
                permissionsSummaryDe = "Storage Access Framework (keine breiten Speicherrechte)",
                enabled = false,
                verifiedChecksum = "SHA256:7d09…52ef"
            )
        )
    }
}
