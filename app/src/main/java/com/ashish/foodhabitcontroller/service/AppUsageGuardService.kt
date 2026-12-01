package com.ashish.foodhabitcontroller.service

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.ashish.foodhabitcontroller.CraveGuardApp
import com.ashish.foodhabitcontroller.domain.model.InterceptionState
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper
import com.ashish.foodhabitcontroller.ui.components.PermissionHelpers
import com.ashish.foodhabitcontroller.ui.interceptor.InterceptorActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * UPI-safe foreground app guard backed by UsageStatsManager (no AccessibilityService).
 * Polls UsageEvents only while the screen is interactive so battery overhead is minimal,
 * and launches InterceptorActivity whenever a guarded food/quick-commerce app resumes.
 */
class AppUsageGuardService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    private var cachedHomePackage: String? = null
    private var lastPollMs: Long = 0L
    private var lastProcessedEventTimeMs: Long = 0L
    private var currentForegroundPkg: String? = null
    private var lastObservedActivePass: SessionPass? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> startPollingIfInteractive()
                Intent.ACTION_SCREEN_OFF -> stopPolling()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        cachedHomePackage = resolveHomePackage()
        startShieldForeground()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        startPollingIfInteractive()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startShieldForeground()
        startPollingIfInteractive()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(screenReceiver) }
        stopPolling()
        serviceScope.cancel()
    }

    private fun startShieldForeground() {
        val notification = MealNotificationHelper.buildShieldMonitorNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startPollingIfInteractive() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm != null && !pm.isInteractive) return
        if (monitorJob?.isActive == true) return

        monitorJob = serviceScope.launch {
            while (isActive) {
                if (!PermissionHelpers.hasUsageStatsPermission(this@AppUsageGuardService)) {
                    stopSelf()
                    return@launch
                }
                pollForegroundApp()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopPolling() {
        monitorJob?.cancel()
        monitorJob = null
    }

    private suspend fun pollForegroundApp() {
        val nowMs = System.currentTimeMillis()
        val app = applicationContext as CraveGuardApp

        // Check if an active timed pass just expired and prompt a quick spend check-in if unlogged.
        val trackedPass = lastObservedActivePass
        if (trackedPass != null && nowMs > trackedPass.expiresAtMs) {
            lastObservedActivePass = null
            app.repository.configStore.setActivePass(null)
            if (!app.repository.hasOrderSince(trackedPass.startedAtMs)) {
                MealNotificationHelper.showSessionEndedCheckInNotification(
                    this@AppUsageGuardService,
                    trackedPass.appName
                )
            }
        }

        val usageMgr = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return
        val beginMs = if (lastPollMs == 0L) nowMs - 10_000L else (lastPollMs - 600L).coerceAtLeast(0L)
        lastPollMs = nowMs

        val events = runCatching { usageMgr.queryEvents(beginMs, nowMs) }.getOrNull() ?: return
        val event = UsageEvents.Event()
        val resumedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_FOREGROUND
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == resumedType && event.timeStamp > lastProcessedEventTimeMs) {
                lastProcessedEventTimeMs = event.timeStamp
                val pkg = event.packageName
                if (!pkg.isNullOrBlank()) {
                    currentForegroundPkg = pkg
                }
            }
        }

        val pkg = currentForegroundPkg ?: return
        if (pkg == cachedHomePackage) {
            SessionRuntimeCoordinator.clearLastInterceptedPackage()
            return
        }
        if (shouldIgnorePackage(pkg)) return

        val state = app.repository.evaluateLaunch(pkg) ?: return
        when (state) {
            is InterceptionState.AllowedByActivePass -> {
                lastObservedActivePass = state.pass
            }

            is InterceptionState.HybridTriageRequired -> {
                triggerInterception(pkg, state.app.appName, nowMs)
            }

            is InterceptionState.FoodHardBlocked -> {
                triggerInterception(pkg, state.app.appName, nowMs)
            }

            is InterceptionState.FoodSoftFrictionRequired -> {
                triggerInterception(pkg, state.app.appName, nowMs)
            }
        }
    }

    private fun triggerInterception(packageName: String, appName: String, nowMs: Long) {
        if (!SessionRuntimeCoordinator.shouldLaunchInterceptor(packageName, nowMs)) {
            return
        }
        if (Settings.canDrawOverlays(this)) {
            val intent = Intent(this, InterceptorActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(InterceptorActivity.EXTRA_PACKAGE_NAME, packageName)
                putExtra(InterceptorActivity.EXTRA_APP_NAME, appName)
            }
            startActivity(intent)
        } else {
            MealNotificationHelper.showFallbackInterceptionNotification(this, packageName, appName)
        }
    }

    private fun shouldIgnorePackage(pkg: String): Boolean {
        if (pkg == applicationContext.packageName) return true
        if (pkg == "com.android.systemui" || pkg == "android" || pkg == "com.android.settings") return true
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        return imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
    }

    private fun resolveHomePackage(): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return info?.activityInfo?.packageName
    }

    companion object {
        private const val NOTIFICATION_ID = 8001
        private const val POLL_INTERVAL_MS = 450L

        fun startIfPermitted(context: Context) {
            if (!PermissionHelpers.hasUsageStatsPermission(context)) return
            val intent = Intent(context, AppUsageGuardService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
