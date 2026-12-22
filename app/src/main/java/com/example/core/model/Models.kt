package com.example.core.model

import androidx.compose.runtime.Immutable

enum class GamingProfileType(val id: String) {
    PERFORMANCE("performance"),
    BALANCED("balanced"),
    BATTERY_SAVER("battery_saver"),
    CUSTOM("custom");

    companion object {
        fun fromId(id: String): GamingProfileType = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class NetworkKind {
    WIFI, CELLULAR, ETHERNET, VPN, OFFLINE, UNAVAILABLE
}

enum class ThermalLevel {
    NONE, LIGHT, MODERATE, SEVERE, CRITICAL, EMERGENCY, SHUTDOWN, UNAVAILABLE
}

@Immutable
data class DeviceTelemetry(
    val deviceName: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val securityPatch: String? = null,
    val ramTotalBytes: Long? = null,
    val ramAvailableBytes: Long? = null,
    val ramLowMemory: Boolean = false,
    val storageTotalBytes: Long? = null,
    val storageAvailableBytes: Long? = null,
    val cpuHardware: String? = null,
    val cpuCores: Int = 1,
    val cpuAbi: String = "",
    val cpuFreqMhz: Long? = null,
    val batteryLevelPct: Int? = null,
    val batteryTempC: Float? = null,
    val batteryVoltageMv: Int? = null,
    val batteryCharging: Boolean = false,
    val batteryFull: Boolean = false,
    val batteryHealth: String? = null,
    val powerSaveMode: Boolean = false,
    val networkKind: NetworkKind = NetworkKind.UNAVAILABLE,
    val thermalLevel: ThermalLevel = ThermalLevel.UNAVAILABLE,
    val ownCacheBytes: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val ramUsedBytes: Long?
        get() = if (ramTotalBytes != null && ramAvailableBytes != null) {
            (ramTotalBytes - ramAvailableBytes).coerceAtLeast(0L)
        } else null

    val ramUsageFraction: Float?
        get() {
            val total = ramTotalBytes ?: return null
            val used = ramUsedBytes ?: return null
            if (total <= 0L) return null
            return (used.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    val storageUsedFraction: Float?
        get() {
            val total = storageTotalBytes ?: return null
            val free = storageAvailableBytes ?: return null
            if (total <= 0L) return null
            return ((total - free).coerceAtLeast(0L).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

@Immutable
data class TelemetrySample(
    val timestampMs: Long,
    val ramPct: Float?,
    val batteryTempC: Float?
)

@Immutable
data class InstalledAppInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val declaredPermissionsCount: Int,
    val grantedPermissions: List<String>
)

@Immutable
data class WallpaperItem(
    val id: String,
    val titleEn: String,
    val titleDe: String,
    val category: String, // "live", "static", "imported"
    val drawableResId: Int? = null,
    val uriString: String? = null,
    val isLive: Boolean = false,
    val accentHex: Long = 0xFF00E5FF
)

@Immutable
data class AppPreferencesState(
    val languageCode: String = "de",
    val darkMode: Boolean = true,
    val animationsEnabled: Boolean = true,
    val monitorIntervalMs: Long = 3000L,
    val notificationsEnabled: Boolean = false,
    val activeGamingProfile: GamingProfileType = GamingProfileType.BALANCED,
    val customProfileNote: String = "",
    val lastScanTimestampMs: Long = 0L,
    val updateEndpointUrl: String = ""
)

sealed interface UpdateCheckResult {
    data object NotConnected : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(
        val versionName: String,
        val changelog: String,
        val sha256Checksum: String,
        val downloadUrl: String,
        val signatureVerified: Boolean
    ) : UpdateCheckResult
    data class Error(val reason: String) : UpdateCheckResult
}

@Immutable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val createdAtMs: Long,
    val appVersion: String,
    val languageCode: String,
    val darkMode: Boolean,
    val animationsEnabled: Boolean,
    val monitorIntervalMs: Long,
    val notificationsEnabled: Boolean,
    val activeGamingProfile: String,
    val customProfileNote: String,
    val games: List<BackupGameEntry>,
    val favoriteWallpaperIds: List<String>,
    val extensionStates: Map<String, Boolean>
)

@Immutable
data class BackupGameEntry(
    val name: String,
    val packageName: String,
    val profileId: String
)
