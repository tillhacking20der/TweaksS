package com.example.viewmodel

import android.content.Context
import com.example.core.system.AndroidSystemTelemetryProvider
import com.example.core.system.SecureUpdateSource
import com.example.core.system.TelemetryProvider
import com.example.core.system.UpdateSource
import com.example.data.local.LqsDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.AuditRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.ExtensionsRepository
import com.example.data.repository.GamesRepository
import com.example.data.repository.WallpapersRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: LqsDatabase = LqsDatabase.getInstance(appContext)
    val preferencesStore: PreferencesStore = PreferencesStore(appContext)
    val telemetryProvider: TelemetryProvider = AndroidSystemTelemetryProvider(appContext)
    val updateSource: UpdateSource = SecureUpdateSource()

    val auditRepository: AuditRepository = AuditRepository(database.auditLogDao())
    val gamesRepository: GamesRepository = GamesRepository(database.gameDao())
    val wallpapersRepository: WallpapersRepository = WallpapersRepository(database.wallpaperDao())
    val extensionsRepository: ExtensionsRepository = ExtensionsRepository(database.extensionDao())
    val backupRepository: BackupRepository = BackupRepository(
        backupDao = database.backupDao(),
        gameDao = database.gameDao(),
        wallpaperDao = database.wallpaperDao(),
        extensionDao = database.extensionDao(),
        preferencesStore = preferencesStore
    )
}
