package com.example.core.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.core.model.InstalledAppInfo

object SystemSettingsLauncher {

    fun openDisplaySettings(context: Context): Boolean = launch(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))

    fun openBatterySaverSettings(context: Context): Boolean =
        launch(context, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))

    fun openBatteryUsageSettings(context: Context): Boolean {
        val powerUsage = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
        return launch(context, powerUsage) || launch(context, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
    }

    fun openStorageSettings(context: Context): Boolean =
        launch(context, Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))

    fun openDeveloperOptions(context: Context): Boolean =
        launch(context, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) ||
            launch(context, Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))

    fun openManageAppsSettings(context: Context): Boolean =
        launch(context, Intent(Settings.ACTION_APPLICATION_SETTINGS))

    fun openAppDetails(context: Context, packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        return launch(context, intent)
    }

    fun openDndSettings(context: Context): Boolean =
        launch(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) ||
            openNotificationSettings(context)

    fun openNotificationSettings(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        return launch(context, intent)
    }

    fun openGameDashboardOrApps(context: Context): Boolean {
        // Android does not expose a guaranteed public Intent for Game Dashboard on all OEMs;
        // fallback cleanly to Apps or Settings.
        return launch(context, Intent("android.settings.GAME_SETTINGS")) ||
            launch(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun launchInstalledApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return launch(context, launchIntent)
    }

    fun queryLaunchableApps(context: Context): List<InstalledAppInfo> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }

            resolved
                .mapNotNull { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = ri.loadLabel(pm).toString().ifBlank { pkg }
                    val pkgInfo = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageInfo(
                                pkg,
                                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
                        }
                    } catch (_: Exception) {
                        null
                    }
                    val requestedPerms = pkgInfo?.requestedPermissions?.toList().orEmpty()
                    val granted = requestedPerms.filterIndexed { index, _ ->
                        val flags = pkgInfo?.requestedPermissionsFlags?.getOrNull(index) ?: 0
                        (flags and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                    }
                    InstalledAppInfo(
                        appName = label,
                        packageName = pkg,
                        versionName = pkgInfo?.versionName ?: "—",
                        declaredPermissionsCount = requestedPerms.size,
                        grantedPermissions = granted.map { it.substringAfterLast('.') }.distinct().take(12)
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.appName.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun launch(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
