package com.example.core.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import com.example.core.model.DeviceTelemetry
import com.example.core.model.NetworkKind
import com.example.core.model.ThermalLevel
import java.io.File

interface TelemetryProvider {
    fun readTelemetry(): DeviceTelemetry
    fun clearOwnCache(): Boolean
}

class AndroidSystemTelemetryProvider(private val context: Context) : TelemetryProvider {

    override fun readTelemetry(): DeviceTelemetry {
        val memoryInfo = readMemoryInfo()
        val (storageTotal, storageFree) = readStorageBytes()
        val battery = readBatteryInfo()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val cpuHardware = readCpuHardware()
        val cpuFreqMhz = readMaxCpuFreqMhz()
        val networkKind = readNetworkKind()
        val thermalLevel = readThermalLevel(powerManager)
        val cacheBytes = calculateDirSize(context.cacheDir)

        val friendlyManufacturer = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        val model = Build.MODEL.orEmpty()
        val deviceName = if (model.startsWith(friendlyManufacturer, ignoreCase = true)) {
            model
        } else {
            "$friendlyManufacturer $model".trim()
        }

        return DeviceTelemetry(
            deviceName = deviceName.ifBlank { Build.DEVICE.orEmpty() },
            manufacturer = friendlyManufacturer,
            model = model,
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH
            } else null,
            ramTotalBytes = memoryInfo?.totalMem?.takeIf { it > 0L },
            ramAvailableBytes = memoryInfo?.availMem?.takeIf { it >= 0L },
            ramLowMemory = memoryInfo?.lowMemory ?: false,
            storageTotalBytes = storageTotal,
            storageAvailableBytes = storageFree,
            cpuHardware = cpuHardware,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            cpuFreqMhz = cpuFreqMhz,
            batteryLevelPct = battery.levelPct,
            batteryTempC = battery.tempC,
            batteryVoltageMv = battery.voltageMv,
            batteryCharging = battery.isCharging,
            batteryFull = battery.isFull,
            batteryHealth = battery.healthLabel,
            powerSaveMode = powerManager?.isPowerSaveMode ?: false,
            networkKind = networkKind,
            thermalLevel = thermalLevel,
            ownCacheBytes = cacheBytes,
            timestampMs = System.currentTimeMillis()
        )
    }

    override fun clearOwnCache(): Boolean {
        return try {
            val cacheDir = context.cacheDir ?: return false
            cacheDir.listFiles()?.forEach { child ->
                child.deleteRecursively()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun readMemoryInfo(): ActivityManager.MemoryInfo? {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return null
            ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun readStorageBytes(): Pair<Long?, Long?> {
        return try {
            val dataDir = Environment.getDataDirectory()
            val stat = StatFs(dataDir.path)
            val total = stat.totalBytes
            val avail = stat.availableBytes
            total.takeIf { it > 0L } to avail.takeIf { it >= 0L }
        } catch (_: Exception) {
            null to null
        }
    }

    private data class BatterySnapshot(
        val levelPct: Int? = null,
        val tempC: Float? = null,
        val voltageMv: Int? = null,
        val isCharging: Boolean = false,
        val isFull: Boolean = false,
        val healthLabel: String? = null
    )

    private fun readBatteryInfo(): BatterySnapshot {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return BatterySnapshot()
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null

            val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            val tempC = if (rawTemp != Int.MIN_VALUE && rawTemp > 0) rawTemp / 10f else null

            val rawVoltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
            val voltageMv = rawVoltage.takeIf { it > 0 }

            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val isFull = status == BatteryManager.BATTERY_STATUS_FULL

            val healthLabel = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> null
            }
            BatterySnapshot(pct, tempC, voltageMv, isCharging, isFull, healthLabel)
        } catch (_: Exception) {
            BatterySnapshot()
        }
    }

    private fun readNetworkKind(): NetworkKind {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkKind.UNAVAILABLE
            val network = cm.activeNetwork ?: return NetworkKind.OFFLINE
            val caps = cm.getNetworkCapabilities(network) ?: return NetworkKind.OFFLINE
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkKind.VPN
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.ETHERNET
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.CELLULAR
                else -> NetworkKind.OFFLINE
            }
        } catch (_: Exception) {
            NetworkKind.UNAVAILABLE
        }
    }

    private fun readThermalLevel(pm: PowerManager?): ThermalLevel {
        if (pm == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return ThermalLevel.UNAVAILABLE
        }
        return try {
            when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> ThermalLevel.NONE
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.LIGHT
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.MODERATE
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalLevel.SEVERE
                PowerManager.THERMAL_STATUS_CRITICAL -> ThermalLevel.CRITICAL
                PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalLevel.EMERGENCY
                PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalLevel.SHUTDOWN
                else -> ThermalLevel.UNAVAILABLE
            }
        } catch (_: Exception) {
            ThermalLevel.UNAVAILABLE
        }
    }

    private fun readCpuHardware(): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = Build.SOC_MODEL
            if (!soc.isNullOrBlank() && !soc.equals("unknown", ignoreCase = true)) {
                return soc
            }
        }
        return try {
            val hardwareLine = File("/proc/cpuinfo").useLines { lines ->
                lines.firstOrNull {
                    it.startsWith("Hardware", ignoreCase = true) ||
                        it.startsWith("model name", ignoreCase = true)
                }
            }
            hardwareLine?.substringAfter(':')?.trim()?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } ?: Build.HARDWARE?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
    }

    private fun readMaxCpuFreqMhz(): Long? {
        return try {
            val freqFile = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
            val altFile = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
            val raw = when {
                freqFile.canRead() -> freqFile.readText().trim()
                altFile.canRead() -> altFile.readText().trim()
                else -> return null
            }
            val khz = raw.toLongOrNull() ?: return null
            if (khz > 0L) khz / 1000L else null
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return try {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Exception) {
            0L
        }
    }
}
