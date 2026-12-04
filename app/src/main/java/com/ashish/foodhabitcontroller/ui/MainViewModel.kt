package com.ashish.foodhabitcontroller.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ashish.foodhabitcontroller.CraveGuardApp
import com.ashish.foodhabitcontroller.data.local.AttemptOutcome
import com.ashish.foodhabitcontroller.data.local.BlockedAttemptEntity
import com.ashish.foodhabitcontroller.data.local.FoodOrderEntity
import com.ashish.foodhabitcontroller.data.local.MealAttendanceEntity
import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.EmergencyUnlockRequest
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.domain.model.MealWindow
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import com.ashish.foodhabitcontroller.domain.model.ThemeMode
import com.ashish.foodhabitcontroller.domain.model.UserConfig
import com.ashish.foodhabitcontroller.domain.rules.BudgetManager
import com.ashish.foodhabitcontroller.domain.rules.CartAndOrderParser.OrderType
import com.ashish.foodhabitcontroller.service.AppUsageGuardService
import com.ashish.foodhabitcontroller.service.reminder.MealNotificationHelper
import com.ashish.foodhabitcontroller.service.reminder.MealReminderScheduler
import com.ashish.foodhabitcontroller.ui.components.PermissionHelpers
import com.ashish.foodhabitcontroller.ui.components.PermissionStatus
import com.ashish.foodhabitcontroller.ui.interceptor.InterceptorActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class InstalledAppItem(
    val packageName: String,
    val appName: String
)

data class HourBucketCount(
    val label: String,
    val count: Int
)

data class MainUiState(
    val isLoading: Boolean = true,
    val config: UserConfig = UserConfig(),
    val effectiveWeeklyBudget: Int = 300,
    val weeklyFoodSpent: Int = 0,
    val remainingBudget: Int = 300,
    val totalSavedRupees: Int = 0,
    val totalUrgesDefeated: Int = 0,
    val noOrderDaysStreak: Int = 1,
    val todayAttendance: Map<MealSlot, MealAttendanceEntity> = emptyMap(),
    val fullStomachShieldRemainingMinutes: Int = 0,
    val guardedApps: List<GuardedAppInfo> = emptyList(),
    val orders: List<FoodOrderEntity> = emptyList(),
    val attempts: List<BlockedAttemptEntity> = emptyList(),
    val activePass: SessionPass? = null,
    val pendingEmergency: EmergencyUnlockRequest? = null,
    val permissions: PermissionStatus = PermissionStatus(),
    val peakHourBuckets: List<HourBucketCount> = emptyList(),
    val ordersWithMissedPgMeal: Int = 0,
    val totalMealAttendanceCount: Int = 0,
    val feedbackMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CraveGuardApp
    private val repo = app.repository

    private val permissionsFlow = MutableStateFlow(PermissionHelpers.inspect(app))
    private val feedbackFlow = MutableStateFlow<String?>(null)
    private val firstLaunchDayFlow = MutableStateFlow(LocalDate.now().toEpochDay())

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps

    init {
        viewModelScope.launch {
            repo.ensureInitialized()
            firstLaunchDayFlow.value = repo.configStore.getFirstLaunchEpochDay()
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        repo.configFlow,
        repo.guardedAppsFlow,
        repo.allOrdersFlow,
        repo.allAttemptsFlow,
        repo.observeTodayAttendance(),
        repo.allMealAttendanceFlow,
        repo.activePassFlow,
        repo.pendingEmergencyFlow,
        permissionsFlow,
        feedbackFlow
    ) { values ->
        val config = values[0] as UserConfig
        @Suppress("UNCHECKED_CAST")
        val apps = values[1] as List<GuardedAppInfo>
        @Suppress("UNCHECKED_CAST")
        val orders = values[2] as List<FoodOrderEntity>
        @Suppress("UNCHECKED_CAST")
        val attempts = values[3] as List<BlockedAttemptEntity>
        @Suppress("UNCHECKED_CAST")
        val todayMeals = values[4] as List<MealAttendanceEntity>
        @Suppress("UNCHECKED_CAST")
        val allMeals = values[5] as List<MealAttendanceEntity>
        val activePass = values[6] as SessionPass?
        val pendingEmergency = values[7] as EmergencyUnlockRequest?
        val permissions = values[8] as PermissionStatus
        val feedback = values[9] as String?

        val zone = ZoneId.systemDefault()
        val weekStartMs = LocalDate.ofEpochDay(config.currentWeekStartEpochDay)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        val weeklyFoodSpent = orders
            .filter { it.timestampMs >= weekStartMs && it.orderType != OrderType.ESSENTIAL_GROCERY }
            .sumOf { it.amountRupees }

        val effectiveBudget = BudgetManager.effectiveWeeklyBudget(config)
        val remaining = BudgetManager.remainingWeeklyBudget(config, weeklyFoodSpent)

        val deflectedOutcomes = setOf(
            AttemptOutcome.DEFLECTED_URGE_SURFED,
            AttemptOutcome.DEFLECTED_BACK_HOME,
            AttemptOutcome.CHEAT_BLOCKED
        )
        val urgesDefeated = attempts.count { it.outcome in deflectedOutcomes }
        val totalSaved = attempts.filter { it.outcome in deflectedOutcomes }.sumOf { it.estimatedSavedRupees }
        val streak = repo.computeNoOrderDaysStreak(orders, firstLaunchDayFlow.value)

        val nowMs = System.currentTimeMillis()
        val latestMealMs = allMeals.maxOfOrNull { it.attendedAtMs }
        val shieldMinsLeft = if (latestMealMs != null && nowMs >= latestMealMs) {
            val elapsedMins = ((nowMs - latestMealMs) / 60_000L).toInt()
            (config.fullStomachShieldMinutes - elapsedMins).coerceAtLeast(0)
        } else {
            0
        }

        val buckets = computePeakHourBuckets(attempts, orders, zone)
        val missedMealOrders = orders.count {
            it.hadMissedPgMealBeforeOrder && it.orderType != OrderType.ESSENTIAL_GROCERY
        }

        MainUiState(
            isLoading = false,
            config = config,
            effectiveWeeklyBudget = effectiveBudget,
            weeklyFoodSpent = weeklyFoodSpent,
            remainingBudget = remaining,
            totalSavedRupees = totalSaved,
            totalUrgesDefeated = urgesDefeated,
            noOrderDaysStreak = streak,
            todayAttendance = todayMeals.associateBy { it.mealSlot },
            fullStomachShieldRemainingMinutes = shieldMinsLeft,
            guardedApps = apps,
            orders = orders,
            attempts = attempts,
            activePass = activePass?.takeIf { it.expiresAtMs >= nowMs },
            pendingEmergency = pendingEmergency?.takeUnless { it.isExpired(nowMs) },
            permissions = permissions,
            peakHourBuckets = buckets,
            ordersWithMissedPgMeal = missedMealOrders,
            totalMealAttendanceCount = allMeals.size,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    val themeMode: StateFlow<ThemeMode> = repo.configStore.themeModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = repo.configStore.readThemeModeBlocking()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.configStore.setThemeMode(mode) }
    }

    fun refreshPermissions() {
        permissionsFlow.value = PermissionHelpers.inspect(app)
        AppUsageGuardService.startIfPermitted(app)
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    fun completeOnboarding(
        weeklyBudget: Int,
        autoTaper: Boolean,
        mealWindows: List<MealWindow>,
        nightLockEnabled: Boolean,
        nightStartH: Int,
        nightStartM: Int,
        nightEndH: Int,
        nightEndM: Int
    ) {
        viewModelScope.launch {
            repo.configStore.updateConfig { current ->
                current.copy(
                    baseWeeklyBudgetRupees = weeklyBudget.coerceAtLeast(0),
                    autoTaperEnabled = autoTaper,
                    mealWindows = mealWindows,
                    nightLockEnabled = nightLockEnabled,
                    nightLockStartHour = nightStartH,
                    nightLockStartMinute = nightStartM,
                    nightLockEndHour = nightEndH,
                    nightLockEndMinute = nightEndM,
                    onboardingCompleted = true
                )
            }
            MealReminderScheduler.scheduleAllMealReminders(app, mealWindows)
            AppUsageGuardService.startIfPermitted(app)
        }
    }

    fun markMealAttended(slot: MealSlot) {
        viewModelScope.launch {
            repo.markMealAttended(slot)
            feedbackFlow.value = "PG ${slot.displayName} marked attended! 3-hour Full Stomach Shield is active."
        }
    }

    fun toggleSafeStashItem(item: String) {
        viewModelScope.launch {
            repo.configStore.updateConfig { cfg ->
                val next = cfg.checkedSafeStashItems.toMutableSet()
                if (!next.add(item)) next.remove(item)
                cfg.copy(checkedSafeStashItems = next)
            }
        }
    }

    fun updateBudget(newBudgetRupees: Int) {
        viewModelScope.launch {
            val res = repo.updateBudget(newBudgetRupees)
            feedbackFlow.value = res.fold(
                onSuccess = { "Weekly budget updated to ₹$newBudgetRupees." },
                onFailure = { it.message ?: "Budget update rejected." }
            )
        }
    }

    fun updateAutoTaper(enabled: Boolean) {
        viewModelScope.launch {
            repo.configStore.updateConfig { it.copy(autoTaperEnabled = enabled) }
        }
    }

    fun updateMealWindow(updatedWindow: MealWindow) {
        viewModelScope.launch {
            var updatedList: List<MealWindow> = emptyList()
            repo.configStore.updateConfig { cfg ->
                updatedList = cfg.mealWindows.map {
                    if (it.slot == updatedWindow.slot) updatedWindow else it
                }
                cfg.copy(mealWindows = updatedList)
            }
            MealReminderScheduler.scheduleAllMealReminders(app, updatedList)
            feedbackFlow.value = "${updatedWindow.slot.displayName} schedule saved & reminders updated."
        }
    }

    fun updateNightLock(enabled: Boolean, startH: Int, startM: Int, endH: Int, endM: Int) {
        viewModelScope.launch {
            repo.configStore.updateConfig {
                it.copy(
                    nightLockEnabled = enabled,
                    nightLockStartHour = startH,
                    nightLockStartMinute = startM,
                    nightLockEndHour = endH,
                    nightLockEndMinute = endM
                )
            }
            feedbackFlow.value = if (enabled) "Night Hard-Lock updated." else "Night Hard-Lock disabled."
        }
    }

    fun setAppEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            repo.setAppEnabled(packageName, enabled)
        }
    }

    fun addCustomGuardedApp(packageName: String, appName: String, category: AppCategory) {
        viewModelScope.launch {
            repo.addOrUpdateGuardedApp(GuardedAppInfo(packageName, appName, category, isEnabled = true))
            feedbackFlow.value = "$appName added to guarded apps."
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = app.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val packages = pm.queryIntentActivities(launcherIntent, 0)
                .mapNotNull { it.activityInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != app.packageName }
                .map {
                    InstalledAppItem(
                        packageName = it.packageName,
                        appName = it.loadLabel(pm).toString()
                    )
                }
                .sortedBy { it.appName.lowercase() }
            _installedApps.value = packages
        }
    }

    fun recordManualOrder(appName: String, items: String, amountRupees: Int, orderType: OrderType) {
        viewModelScope.launch {
            repo.recordManualOrder(appName, items, amountRupees, orderType)
            feedbackFlow.value = "Logged ₹$amountRupees ($appName)."
        }
    }

    fun updateOrder(order: FoodOrderEntity, newAmount: Int, newItems: String) {
        viewModelScope.launch {
            repo.updateOrderAmount(order, newAmount, newItems)
            feedbackFlow.value = "Order updated."
        }
    }

    fun deleteOrder(id: Long) {
        viewModelScope.launch {
            repo.deleteOrder(id)
            feedbackFlow.value = "Order deleted."
        }
    }

    fun launchShieldPreview(packageName: String, appName: String) {
        val intent = Intent(app, InterceptorActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(InterceptorActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(InterceptorActivity.EXTRA_APP_NAME, appName)
            putExtra(InterceptorActivity.EXTRA_PREVIEW_MODE, true)
        }
        app.startActivity(intent)
    }

    fun sendTestMealReminder(slot: MealSlot, stage: MealNotificationHelper.ReminderStage) {
        val window = uiState.value.config.mealWindows.firstOrNull { it.slot == slot }
        MealNotificationHelper.showMealReminder(
            context = app,
            slot = slot,
            stage = stage,
            windowLabel = window?.formatWindow() ?: "8:00 PM – 9:30 PM"
        )
        feedbackFlow.value = "Sent test ${slot.displayName} reminder notification."
    }

    private fun computePeakHourBuckets(
        attempts: List<BlockedAttemptEntity>,
        orders: List<FoodOrderEntity>,
        zone: ZoneId
    ): List<HourBucketCount> {
        val timestamps = attempts.map { it.timestampMs } +
            orders.filter { it.orderType != OrderType.ESSENTIAL_GROCERY }.map { it.timestampMs }

        var morning = 0
        var afternoon = 0
        var evening = 0
        var night = 0
        var lateNight = 0

        for (ts in timestamps) {
            val hour = Instant.ofEpochMilli(ts).atZone(zone).hour
            when (hour) {
                in 6..11 -> morning++
                in 12..15 -> afternoon++
                in 16..19 -> evening++
                in 20..23 -> night++
                else -> lateNight++
            }
        }
        return listOf(
            HourBucketCount("6a–12p", morning),
            HourBucketCount("12p–4p", afternoon),
            HourBucketCount("4p–8p", evening),
            HourBucketCount("8p–12a", night),
            HourBucketCount("12a–6a", lateNight)
        )
    }
}
