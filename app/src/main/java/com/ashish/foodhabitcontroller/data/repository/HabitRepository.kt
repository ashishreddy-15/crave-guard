package com.ashish.foodhabitcontroller.data.repository

import android.content.Context
import android.content.Intent
import com.ashish.foodhabitcontroller.data.local.AppDatabase
import com.ashish.foodhabitcontroller.data.local.AttemptOutcome
import com.ashish.foodhabitcontroller.data.local.BlockedAttemptEntity
import com.ashish.foodhabitcontroller.data.local.DetectionSource
import com.ashish.foodhabitcontroller.data.local.FoodOrderEntity
import com.ashish.foodhabitcontroller.data.local.GuardedAppEntity
import com.ashish.foodhabitcontroller.data.local.MealAttendanceEntity
import com.ashish.foodhabitcontroller.data.preferences.UserConfigStore
import com.ashish.foodhabitcontroller.domain.model.DefaultGuardedApps
import com.ashish.foodhabitcontroller.domain.model.EmergencyUnlockRequest
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.InterceptionState
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.domain.model.PassType
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import com.ashish.foodhabitcontroller.domain.model.UserConfig
import com.ashish.foodhabitcontroller.domain.rules.BlockDecisionEngine
import com.ashish.foodhabitcontroller.domain.rules.BudgetManager
import com.ashish.foodhabitcontroller.domain.rules.CartAndOrderParser.OrderType
import com.ashish.foodhabitcontroller.domain.rules.EmergencyPassManager
import com.ashish.foodhabitcontroller.domain.rules.GroceryItemValidator
import com.ashish.foodhabitcontroller.domain.rules.KnownFoodAppMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Central repository coordinating Room storage, DataStore settings,
 * domain rule engines, order deduplication, and PG meal streaks.
 */
class HabitRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    val configStore = UserConfigStore(appContext)

    @Volatile
    private var initialized = false

    private val guardedAppDao = db.guardedAppDao()
    private val blockedAttemptDao = db.blockedAttemptDao()
    private val foodOrderDao = db.foodOrderDao()
    private val mealAttendanceDao = db.mealAttendanceDao()

    val configFlow: Flow<UserConfig> = configStore.configFlow
    val activePassFlow: Flow<SessionPass?> = configStore.activePassFlow
    val pendingEmergencyFlow: Flow<EmergencyUnlockRequest?> = configStore.pendingEmergencyFlow
    val guardedAppsFlow: Flow<List<GuardedAppInfo>> = guardedAppDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }
    val allOrdersFlow: Flow<List<FoodOrderEntity>> = foodOrderDao.observeAll()
    val allAttemptsFlow: Flow<List<BlockedAttemptEntity>> = blockedAttemptDao.observeAll()
    val allMealAttendanceFlow: Flow<List<MealAttendanceEntity>> = mealAttendanceDao.observeAll()

    fun observeTodayAttendance(): Flow<List<MealAttendanceEntity>> {
        return mealAttendanceDao.observeForDay(LocalDate.now().toEpochDay())
    }

    suspend fun ensureInitialized() {
        if (!initialized) {
            listOf("com.zeptocart", "com.rebelfoods.eatsure").forEach { legacyPkg ->
                if (!isPackageInstalled(legacyPkg)) {
                    guardedAppDao.deleteByPackage(legacyPkg)
                }
            }
            guardedAppDao.insertIgnoreAll(DefaultGuardedApps.list.map { GuardedAppEntity.fromDomain(it) })
            syncInstalledFoodApps()
            initialized = true
        }
        configStore.getFirstLaunchEpochDay()
        performWeekRolloverIfNeeded()
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            appContext.packageManager.getPackageInfo(packageName, 0)
        }.isSuccess
    }

    private suspend fun syncInstalledFoodApps() {
        val pm = appContext.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
        val matched = activities
            .mapNotNull { it.activityInfo }
            .distinctBy { it.packageName }
            .mapNotNull { info ->
                val label = runCatching { info.loadLabel(pm).toString() }.getOrNull()
                KnownFoodAppMatcher.matchFoodApp(info.packageName, label)?.let {
                    GuardedAppEntity.fromDomain(it)
                }
            }
        if (matched.isNotEmpty()) {
            guardedAppDao.insertIgnoreAll(matched)
        }
    }

    suspend fun performWeekRolloverIfNeeded(): UserConfig {
        val cfg = configStore.getConfig()
        val today = LocalDate.now()
        val currentMonday = LocalDate.ofEpochDay(cfg.currentWeekStartEpochDay)
        val todayMondayEpoch = UserConfig.currentMondayEpochDay(today)
        if (todayMondayEpoch <= cfg.currentWeekStartEpochDay) {
            return cfg
        }
        val zone = ZoneId.systemDefault()
        val prevWeekStartMs = currentMonday.atStartOfDay(zone).toInstant().toEpochMilli()
        val prevWeekEndMs = currentMonday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val prevOrders = foodOrderDao.getOrdersBetween(prevWeekStartMs, prevWeekEndMs)
        val prevFoodSpend = prevOrders
            .filter { it.orderType != OrderType.ESSENTIAL_GROCERY }
            .sumOf { it.amountRupees }

        val rolledOver = BudgetManager.processWeekRolloverIfNeeded(cfg, prevFoodSpend, today)
        configStore.updateConfig { rolledOver }
        return rolledOver
    }

    suspend fun getGuardedApp(packageName: String): GuardedAppInfo? {
        ensureInitialized()
        val existing = guardedAppDao.getByPackage(packageName)
        if (existing != null) {
            return existing.takeIf { it.isEnabled }?.toDomain()
        }
        val label = runCatching {
            val info = appContext.packageManager.getApplicationInfo(packageName, 0)
            appContext.packageManager.getApplicationLabel(info).toString()
        }.getOrNull()
        val matched = KnownFoodAppMatcher.matchFoodApp(packageName, label) ?: return null
        guardedAppDao.upsert(GuardedAppEntity.fromDomain(matched))
        return matched
    }

    suspend fun setAppEnabled(packageName: String, enabled: Boolean) {
        guardedAppDao.setEnabled(packageName, enabled)
    }

    suspend fun addOrUpdateGuardedApp(app: GuardedAppInfo) {
        guardedAppDao.upsert(GuardedAppEntity.fromDomain(app))
    }

    suspend fun evaluateLaunch(packageName: String): InterceptionState? {
        val app = getGuardedApp(packageName) ?: return null
        val config = performWeekRolloverIfNeeded()
        val now = LocalDateTime.now()
        val nowMs = System.currentTimeMillis()
        val weeklySpent = getCurrentWeekFoodSpendRupees(config)
        val lastAttendedMs = mealAttendanceDao.getLatestAttendanceMs()
        val activePass = configStore.getActivePass()
        val pendingEmerg = configStore.getPendingEmergency()

        return BlockDecisionEngine.evaluate(
            app = app,
            now = now,
            nowMs = nowMs,
            config = config,
            weeklyFoodSpentRupees = weeklySpent,
            lastAttendedMealAtMs = lastAttendedMs,
            activePass = activePass,
            pendingEmergency = pendingEmerg
        )
    }

    suspend fun evaluateFoodIntent(app: GuardedAppInfo): InterceptionState {
        val config = performWeekRolloverIfNeeded()
        val now = LocalDateTime.now()
        val nowMs = System.currentTimeMillis()
        val weeklySpent = getCurrentWeekFoodSpendRupees(config)
        val lastAttendedMs = mealAttendanceDao.getLatestAttendanceMs()
        val pendingEmerg = configStore.getPendingEmergency()

        return BlockDecisionEngine.evaluateFoodIntent(
            app = app,
            now = now,
            nowMs = nowMs,
            config = config,
            weeklyFoodSpentRupees = weeklySpent,
            lastAttendedMealAtMs = lastAttendedMs,
            pendingEmergency = pendingEmerg
        )
    }

    suspend fun getCurrentWeekFoodSpendRupees(config: UserConfig? = null): Int {
        val cfg = config ?: configStore.getConfig()
        val weekStartMs = LocalDate.ofEpochDay(cfg.currentWeekStartEpochDay)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return foodOrderDao.getOrdersSince(weekStartMs)
            .filter { it.orderType != OrderType.ESSENTIAL_GROCERY }
            .sumOf { it.amountRupees }
    }

    suspend fun getCurrentWeekOrdersCount(config: UserConfig? = null): Int {
        val cfg = config ?: configStore.getConfig()
        val weekStartMs = LocalDate.ofEpochDay(cfg.currentWeekStartEpochDay)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return foodOrderDao.getOrdersSince(weekStartMs)
            .count { it.orderType != OrderType.ESSENTIAL_GROCERY }
    }

    suspend fun grantSessionPass(pass: SessionPass, reasonLabel: String) {
        configStore.setActivePass(pass)
        val outcome = when (pass.passType) {
            PassType.FOOD_ALLOWED -> AttemptOutcome.SOFT_UNLOCKED_FOOD
            PassType.GROCERY_PASS -> AttemptOutcome.UNLOCKED_GROCERY
            PassType.EMERGENCY_UNLOCKED -> AttemptOutcome.UNLOCKED_EMERGENCY
        }
        if (pass.passType == PassType.EMERGENCY_UNLOCKED) {
            configStore.updateConfig { it.copy(lastEmergencyPassUsedAtMs = pass.startedAtMs) }
            configStore.setPendingEmergency(null)
        }
        blockedAttemptDao.insert(
            BlockedAttemptEntity(
                timestampMs = pass.startedAtMs,
                packageName = pass.packageName,
                appName = pass.appName,
                blockReason = reasonLabel,
                outcome = outcome,
                estimatedSavedRupees = 0
            )
        )
    }

    suspend fun revokePassForCheat(packageName: String, appName: String, cheatReason: String, estimatedAmount: Int?) {
        val nowMs = System.currentTimeMillis()
        configStore.setActivePass(null)
        configStore.updateConfig { it.copy(lastGroceryCheatAtMs = nowMs) }
        blockedAttemptDao.insert(
            BlockedAttemptEntity(
                timestampMs = nowMs,
                packageName = packageName,
                appName = appName,
                blockReason = cheatReason,
                outcome = AttemptOutcome.CHEAT_BLOCKED,
                estimatedSavedRupees = estimatedAmount ?: 250
            )
        )
    }

    suspend fun recordDeflection(
        packageName: String,
        appName: String,
        blockReason: String,
        urgeSurfed: Boolean,
        urgeActionChosen: String?
    ) {
        blockedAttemptDao.insert(
            BlockedAttemptEntity(
                timestampMs = System.currentTimeMillis(),
                packageName = packageName,
                appName = appName,
                blockReason = blockReason,
                outcome = if (urgeSurfed) AttemptOutcome.DEFLECTED_URGE_SURFED else AttemptOutcome.DEFLECTED_BACK_HOME,
                estimatedSavedRupees = 300,
                urgeActionChosen = urgeActionChosen
            )
        )
    }

    suspend fun startEmergencyDelayRequest(reason: String): EmergencyUnlockRequest {
        val req = EmergencyPassManager.createDelayedRequest(System.currentTimeMillis(), reason)
        configStore.setPendingEmergency(req)
        return req
    }

    suspend fun markMealAttended(slot: MealSlot, atMs: Long = System.currentTimeMillis()) {
        val today = Instant.ofEpochMilli(atMs).atZone(ZoneId.systemDefault()).toLocalDate()
        mealAttendanceDao.upsert(
            MealAttendanceEntity(
                epochDay = today.toEpochDay(),
                mealSlot = slot,
                attendedAtMs = atMs
            )
        )
    }

    suspend fun isMealAttendedToday(slot: MealSlot): Boolean {
        val todayEpoch = LocalDate.now().toEpochDay()
        return mealAttendanceDao.getForSlot(todayEpoch, slot) != null
    }

    suspend fun hasOrderSince(sinceMs: Long): Boolean {
        return foodOrderDao.getOrdersSince(sinceMs).isNotEmpty()
    }

    suspend fun hasRecentFoodSession(nowMs: Long = System.currentTimeMillis()): Boolean {
        val active = configStore.getActivePass()
        if (active != null && nowMs <= active.expiresAtMs + 15 * 60_000L) {
            return true
        }
        val lastEnd = configStore.getLastSessionActivityMs() ?: return false
        return (nowMs - lastEnd) in 0..(15 * 60_000L)
    }

    /**
     * Records an auto-detected order while deduplicating closely timed Screen + UPI events.
     */
    suspend fun recordAutoOrder(
        packageName: String,
        appName: String,
        itemsSummary: String?,
        amountRupees: Int,
        source: DetectionSource
    ) {
        val nowMs = System.currentTimeMillis()
        val activePass = configStore.getActivePass()
        val hasJunkInGroceryPass = activePass?.passType == PassType.GROCERY_PASS &&
            GroceryItemValidator.findBlockedTerms(itemsSummary.orEmpty()).isNotEmpty()
        val orderType = when {
            hasJunkInGroceryPass -> {
                configStore.updateConfig { it.copy(lastGroceryCheatAtMs = nowMs) }
                OrderType.GROCERY_CHEAT
            }
            activePass?.passType == PassType.GROCERY_PASS -> OrderType.ESSENTIAL_GROCERY
            activePass?.passType == PassType.EMERGENCY_UNLOCKED -> OrderType.EMERGENCY_MEAL
            else -> OrderType.FOOD_DELIVERY
        }

        val recent = foodOrderDao.findRecentOrdersSince(nowMs - 180_000L)
        val duplicate = recent.firstOrNull {
            it.appName.equals(appName, ignoreCase = true) ||
                it.packageName == packageName ||
                source == DetectionSource.AUTO_NOTIFICATION
        }

        if (duplicate != null) {
            val mergedItems = when {
                !itemsSummary.isNullOrBlank() && duplicate.itemsSummary.startsWith("Auto-detected") -> itemsSummary
                else -> duplicate.itemsSummary
            }
            val mergedAmount = if (amountRupees > 0) amountRupees else duplicate.amountRupees
            foodOrderDao.update(
                duplicate.copy(
                    itemsSummary = mergedItems,
                    amountRupees = mergedAmount
                )
            )
            return
        }

        val todayEpoch = LocalDate.now().toEpochDay()
        val attendedTodayCount = mealAttendanceDao.getForDay(todayEpoch).size
        val hadMissedMeal = attendedTodayCount == 0 && LocalDateTime.now().hour >= 10

        foodOrderDao.insert(
            FoodOrderEntity(
                timestampMs = nowMs,
                packageName = packageName,
                appName = appName,
                itemsSummary = itemsSummary?.takeIf { it.isNotBlank() } ?: "Auto-detected $appName order",
                amountRupees = amountRupees,
                orderType = orderType,
                detectionSource = source,
                hadMissedPgMealBeforeOrder = hadMissedMeal
            )
        )
    }

    suspend fun recordManualOrder(
        appName: String,
        itemsSummary: String,
        amountRupees: Int,
        orderType: OrderType
    ) {
        val todayEpoch = LocalDate.now().toEpochDay()
        val attendedTodayCount = mealAttendanceDao.getForDay(todayEpoch).size
        val hadMissedMeal = attendedTodayCount == 0 && LocalDateTime.now().hour >= 10

        foodOrderDao.insert(
            FoodOrderEntity(
                timestampMs = System.currentTimeMillis(),
                packageName = "manual",
                appName = appName.ifBlank { "Manual Entry" },
                itemsSummary = itemsSummary.ifBlank { "Food order" },
                amountRupees = amountRupees.coerceAtLeast(0),
                orderType = orderType,
                detectionSource = DetectionSource.MANUAL,
                hadMissedPgMealBeforeOrder = hadMissedMeal
            )
        )
    }

    suspend fun updateOrderAmount(order: FoodOrderEntity, newAmount: Int, newItems: String) {
        foodOrderDao.update(order.copy(amountRupees = newAmount.coerceAtLeast(0), itemsSummary = newItems))
    }

    suspend fun deleteOrder(id: Long) {
        foodOrderDao.deleteById(id)
    }

    suspend fun updateBudget(newBudgetRupees: Int): Result<UserConfig> {
        val cfg = performWeekRolloverIfNeeded()
        val ordersCount = getCurrentWeekOrdersCount(cfg)
        val result = BudgetManager.validateBudgetChange(cfg, newBudgetRupees, LocalDate.now(), ordersCount)
        if (result.isSuccess) {
            val updated = result.getOrThrow()
            configStore.updateConfig { updated }
        }
        return result
    }

    fun computeNoOrderDaysStreak(orders: List<FoodOrderEntity>, firstLaunchEpochDay: Long): Int {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val lastFoodOrderDate = orders
            .filter { it.orderType != OrderType.ESSENTIAL_GROCERY }
            .maxOfOrNull { Instant.ofEpochMilli(it.timestampMs).atZone(zone).toLocalDate() }

        return if (lastFoodOrderDate == null) {
            (today.toEpochDay() - firstLaunchEpochDay).toInt().coerceAtLeast(1)
        } else {
            (today.toEpochDay() - lastFoodOrderDate.toEpochDay()).toInt().coerceAtLeast(0)
        }
    }
}
