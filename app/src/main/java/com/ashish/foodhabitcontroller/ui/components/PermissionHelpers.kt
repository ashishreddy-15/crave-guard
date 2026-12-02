package com.ashish.foodhabitcontroller.ui.components

import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.ashish.foodhabitcontroller.flavor.AutoLogFeature
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper

data class PermissionStatus(
    val usageStatsEnabled: Boolean = false,
    val overlayEnabled: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val exactAlarmsAllowed: Boolean = true,
    val fullScreenIntentAllowed: Boolean = true,
    val autoLogEnabled: Boolean = false,
    /** Installed from a browser/file manager, so Android 13+ locks "restricted settings". */
    val restrictedInstall: Boolean = false,
    /** The user opened the Usage Access screen before and came back without granting it. */
    val usageAccessAttempted: Boolean = false,
    /** The user opened the Appear on Top screen before and came back without granting it. */
    val overlayAttempted: Boolean = false
) {
    /** Usage Access + Appear on Top: the minimum the food-app shield needs to intercept launches. */
    val shieldActive: Boolean
        get() = usageStatsEnabled && overlayEnabled

    /** e.g. "Appear on Top is" / "Usage Access and Appear on Top are", for "...until X enabled". */
    val missingShieldPhrase: String
        get() = when {
            !usageStatsEnabled && !overlayEnabled -> "Usage Access and Appear on Top are"
            !usageStatsEnabled -> "Usage Access is"
            !overlayEnabled -> "Appear on Top is"
            else -> "all shield permissions are"
        }

    /** Shield permissions plus meal-alert notifications. */
    val allCoreGranted: Boolean
        get() = shieldActive && postNotificationsGranted

    val usageLikelyRestricted: Boolean
        get() = (restrictedInstall || usageAccessAttempted) && !usageStatsEnabled

    val overlayLikelyRestricted: Boolean
        get() = (restrictedInstall || overlayAttempted) && !overlayEnabled

    /** A shield permission is missing and Android's restricted-settings lock is the likely cause. */
    val likelyRestricted: Boolean
        get() = usageLikelyRestricted || overlayLikelyRestricted
}

object PermissionHelpers {

    /**
     * Flags for every intent that opens a Settings screen. CLEAR_TASK matters: the restricted-settings
     * flow hops Usage Access -> App info -> Usage Access, and with NEW_TASK alone Android just
     * resurfaces the existing Settings task (still on App info) instead of the requested screen.
     */
    const val SETTINGS_INTENT_FLAGS: Int = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

    private const val PREFS_NAME = "permission_attempts"
    private const val KEY_USAGE_ATTEMPTED = "usage_access_attempted"
    private const val KEY_OVERLAY_ATTEMPTED = "overlay_attempted"

    fun inspect(context: Context): PermissionStatus {
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactAlarms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmMgr.canScheduleExactAlarms()
        } else {
            true
        }
        // Restricted settings only exist on Android 13+, so earlier attempts are just "not granted yet".
        val restrictedSettingsPossible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return PermissionStatus(
            usageStatsEnabled = hasUsageStatsPermission(context),
            overlayEnabled = hasOverlayPermission(context),
            postNotificationsGranted = MealNotificationHelper.canPostNotifications(context),
            exactAlarmsAllowed = exactAlarms,
            fullScreenIntentAllowed = canUseFullScreenIntent(context),
            autoLogEnabled = AutoLogFeature.isEnabled(context),
            restrictedInstall = isRestrictedInstall(context),
            usageAccessAttempted = restrictedSettingsPossible && prefs.getBoolean(KEY_USAGE_ATTEMPTED, false),
            overlayAttempted = restrictedSettingsPossible && prefs.getBoolean(KEY_OVERLAY_ATTEMPTED, false)
        )
    }

    /**
     * True when the APK came from a browser download or a local file, which is what makes
     * Android 13+ mark Usage Access and Appear on Top as restricted settings.
     */
    fun isRestrictedInstall(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        // Note: an adb reinstall over an old browser install resets packageSource, but the lock
        // (ACCESS_RESTRICTED_SETTINGS app-op) survives and apps cannot read that op (verified on
        // Android 17). The "user attempted" flags cover that case; install-full.sh grants the op.
        return runCatching {
            val source = context.packageManager.getInstallSourceInfo(context.packageName).packageSource
            source == PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE ||
                source == PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE
        }.getOrDefault(false)
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return true
        return manager.canUseFullScreenIntent()
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun openUsageAccessSettings(context: Context) {
        markAttempted(context, KEY_USAGE_ATTEMPTED)
        val targeted = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(SETTINGS_INTENT_FLAGS)
        }
        runCatching { context.startActivity(targeted) }.onFailure {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(SETTINGS_INTENT_FLAGS)
            )
        }
    }

    fun openOverlaySettings(context: Context) {
        markAttempted(context, KEY_OVERLAY_ATTEMPTED)
        val pkgUri = Uri.parse("package:${context.packageName}")
        // Since Android 11 this lands on the all-apps list (the package Uri is ignored), and Settings
        // redirects its per-app MANAGE_APP_OVERLAY_PERMISSION page to the same list for non-system
        // callers (verified on Android 17). The UI tells the user to pick CraveGuard from the list.
        val targeted = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri).addFlags(SETTINGS_INTENT_FLAGS)
        runCatching { context.startActivity(targeted) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).addFlags(SETTINGS_INTENT_FLAGS)
                )
            }
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(SETTINGS_INTENT_FLAGS)
                }
            )
        }
    }

    /** App info page, where the ⋮ menu holds "Allow restricted settings" on Android 13+. */
    fun openAppDetailsSettings(context: Context) {
        val targeted = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(SETTINGS_INTENT_FLAGS)
        runCatching { context.startActivity(targeted) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS).addFlags(SETTINGS_INTENT_FLAGS)
                )
            }
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val targeted = Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.parse("package:${context.packageName}")
            ).addFlags(SETTINGS_INTENT_FLAGS)
            if (runCatching { context.startActivity(targeted) }.isSuccess) return
        }
        openAppDetailsSettings(context)
    }

    fun openNotificationSettings(context: Context) {
        val targeted = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(SETTINGS_INTENT_FLAGS)
        }
        runCatching { context.startActivity(targeted) }.onFailure { openAppDetailsSettings(context) }
    }

    private fun markAttempted(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, true)
            .apply()
    }

    fun navigateToHomeLauncher(context: Context) {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(home)
    }
}
