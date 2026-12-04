package com.ashish.foodhabitcontroller.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ashish.foodhabitcontroller.domain.model.ThemeMode
import com.ashish.foodhabitcontroller.domain.model.EmergencyUnlockRequest
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.domain.model.MealWindow
import com.ashish.foodhabitcontroller.domain.model.PassType
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import com.ashish.foodhabitcontroller.domain.model.UserConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

private val Context.craveGuardDataStore: DataStore<Preferences> by preferencesDataStore(name = "craveguard_prefs")

class UserConfigStore(private val context: Context) {

    private object Keys {
        val BASE_WEEKLY_BUDGET = intPreferencesKey("base_weekly_budget")
        val CARRY_OVER_DEFICIT = intPreferencesKey("carry_over_deficit")
        val AUTO_TAPER_ENABLED = booleanPreferencesKey("auto_taper_enabled")
        val CONSECUTIVE_CLEAN_WEEKS = intPreferencesKey("consecutive_clean_weeks")
        val WEEK_START_EPOCH_DAY = longPreferencesKey("week_start_epoch_day")
        val BUDGET_RAISED_THIS_WEEK = booleanPreferencesKey("budget_raised_this_week")
        val NIGHT_LOCK_ENABLED = booleanPreferencesKey("night_lock_enabled")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_START_MINUTE = intPreferencesKey("night_start_minute")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val NIGHT_END_MINUTE = intPreferencesKey("night_end_minute")
        val MEAL_WINDOWS = stringPreferencesKey("meal_windows_serialized")
        val LAST_EMERGENCY_USED_MS = longPreferencesKey("last_emergency_used_ms")
        val LAST_GROCERY_CHEAT_MS = longPreferencesKey("last_grocery_cheat_ms")
        val CHECKED_SAFE_STASH = stringSetPreferencesKey("checked_safe_stash")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val FIRST_LAUNCH_EPOCH_DAY = longPreferencesKey("first_launch_epoch_day")
        val THEME_MODE = stringPreferencesKey("theme_mode")

        // Active session pass
        val PASS_PKG = stringPreferencesKey("pass_pkg")
        val PASS_NAME = stringPreferencesKey("pass_name")
        val PASS_TYPE = stringPreferencesKey("pass_type")
        val PASS_ITEMS = stringPreferencesKey("pass_items")
        val PASS_CAP = intPreferencesKey("pass_cap")
        val PASS_START_MS = longPreferencesKey("pass_start_ms")
        val PASS_END_MS = longPreferencesKey("pass_end_ms")
        val LAST_SESSION_ACTIVITY_MS = longPreferencesKey("last_session_activity_ms")

        // Pending emergency unlock request
        val EMERG_REQ_MS = longPreferencesKey("emerg_req_ms")
        val EMERG_READY_MS = longPreferencesKey("emerg_ready_ms")
        val EMERG_EXP_MS = longPreferencesKey("emerg_exp_ms")
        val EMERG_REASON = stringPreferencesKey("emerg_reason")
    }

    val configFlow: Flow<UserConfig> = context.craveGuardDataStore.data.map { prefs ->
        mapPreferencesToConfig(prefs)
    }

    val activePassFlow: Flow<SessionPass?> = context.craveGuardDataStore.data.map { prefs ->
        mapPreferencesToSessionPass(prefs)
    }

    val pendingEmergencyFlow: Flow<EmergencyUnlockRequest?> = context.craveGuardDataStore.data.map { prefs ->
        mapPreferencesToEmergency(prefs)
    }

    val themeModeFlow: Flow<ThemeMode> = context.craveGuardDataStore.data
        .map { prefs -> parseThemeMode(prefs[Keys.THEME_MODE]) }
        .distinctUntilChanged()

    /**
     * Blocking read used only to seed the first frame, so a user who picked Light/Dark never sees
     * the wrong theme flash before the async DataStore flow delivers its first value.
     */
    fun readThemeModeBlocking(): ThemeMode = runBlocking { themeModeFlow.first() }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.craveGuardDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    private fun parseThemeMode(raw: String?): ThemeMode =
        raw?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM

    suspend fun getConfig(): UserConfig = configFlow.first()

    suspend fun updateConfig(transform: (UserConfig) -> UserConfig) {
        context.craveGuardDataStore.edit { prefs ->
            val current = mapPreferencesToConfig(prefs)
            val updated = transform(current)
            prefs[Keys.BASE_WEEKLY_BUDGET] = updated.baseWeeklyBudgetRupees
            prefs[Keys.CARRY_OVER_DEFICIT] = updated.carryOverDeficitRupees
            prefs[Keys.AUTO_TAPER_ENABLED] = updated.autoTaperEnabled
            prefs[Keys.CONSECUTIVE_CLEAN_WEEKS] = updated.consecutiveCleanWeeks
            prefs[Keys.WEEK_START_EPOCH_DAY] = updated.currentWeekStartEpochDay
            prefs[Keys.BUDGET_RAISED_THIS_WEEK] = updated.budgetRaisedThisWeek
            prefs[Keys.NIGHT_LOCK_ENABLED] = updated.nightLockEnabled
            prefs[Keys.NIGHT_START_HOUR] = updated.nightLockStartHour
            prefs[Keys.NIGHT_START_MINUTE] = updated.nightLockStartMinute
            prefs[Keys.NIGHT_END_HOUR] = updated.nightLockEndHour
            prefs[Keys.NIGHT_END_MINUTE] = updated.nightLockEndMinute
            prefs[Keys.MEAL_WINDOWS] = serializeMealWindows(updated.mealWindows)
            if (updated.lastEmergencyPassUsedAtMs != null) {
                prefs[Keys.LAST_EMERGENCY_USED_MS] = updated.lastEmergencyPassUsedAtMs
            } else {
                prefs.remove(Keys.LAST_EMERGENCY_USED_MS)
            }
            if (updated.lastGroceryCheatAtMs != null) {
                prefs[Keys.LAST_GROCERY_CHEAT_MS] = updated.lastGroceryCheatAtMs
            } else {
                prefs.remove(Keys.LAST_GROCERY_CHEAT_MS)
            }
            prefs[Keys.CHECKED_SAFE_STASH] = updated.checkedSafeStashItems
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
            if (!prefs.contains(Keys.FIRST_LAUNCH_EPOCH_DAY)) {
                prefs[Keys.FIRST_LAUNCH_EPOCH_DAY] = LocalDate.now().toEpochDay()
            }
        }
    }

    suspend fun getFirstLaunchEpochDay(): Long {
        val prefs = context.craveGuardDataStore.data.first()
        val existing = prefs[Keys.FIRST_LAUNCH_EPOCH_DAY]
        if (existing != null) return existing
        val today = LocalDate.now().toEpochDay()
        context.craveGuardDataStore.edit { it[Keys.FIRST_LAUNCH_EPOCH_DAY] = today }
        return today
    }

    suspend fun getActivePass(): SessionPass? = activePassFlow.first()

    suspend fun setActivePass(pass: SessionPass?) {
        context.craveGuardDataStore.edit { prefs ->
            if (pass == null) {
                prefs.remove(Keys.PASS_PKG)
                prefs.remove(Keys.PASS_NAME)
                prefs.remove(Keys.PASS_TYPE)
                prefs.remove(Keys.PASS_ITEMS)
                prefs.remove(Keys.PASS_CAP)
                prefs.remove(Keys.PASS_START_MS)
                prefs.remove(Keys.PASS_END_MS)
            } else {
                prefs[Keys.PASS_PKG] = pass.packageName
                prefs[Keys.PASS_NAME] = pass.appName
                prefs[Keys.PASS_TYPE] = pass.passType.name
                prefs[Keys.PASS_ITEMS] = pass.allowedGroceryItems.joinToString("||")
                if (pass.maxSpendCapRupees != null) {
                    prefs[Keys.PASS_CAP] = pass.maxSpendCapRupees
                } else {
                    prefs.remove(Keys.PASS_CAP)
                }
                prefs[Keys.PASS_START_MS] = pass.startedAtMs
                prefs[Keys.PASS_END_MS] = pass.expiresAtMs
                prefs[Keys.LAST_SESSION_ACTIVITY_MS] = pass.expiresAtMs
            }
        }
    }

    suspend fun getLastSessionActivityMs(): Long? {
        return context.craveGuardDataStore.data.first()[Keys.LAST_SESSION_ACTIVITY_MS]
    }

    suspend fun getPendingEmergency(): EmergencyUnlockRequest? = pendingEmergencyFlow.first()

    suspend fun setPendingEmergency(req: EmergencyUnlockRequest?) {
        context.craveGuardDataStore.edit { prefs ->
            if (req == null) {
                prefs.remove(Keys.EMERG_REQ_MS)
                prefs.remove(Keys.EMERG_READY_MS)
                prefs.remove(Keys.EMERG_EXP_MS)
                prefs.remove(Keys.EMERG_REASON)
            } else {
                prefs[Keys.EMERG_REQ_MS] = req.requestedAtMs
                prefs[Keys.EMERG_READY_MS] = req.unlockReadyAtMs
                prefs[Keys.EMERG_EXP_MS] = req.windowExpiresAtMs
                prefs[Keys.EMERG_REASON] = req.reason
            }
        }
    }

    private fun mapPreferencesToConfig(prefs: Preferences): UserConfig {
        val default = UserConfig()
        val mealSerialized = prefs[Keys.MEAL_WINDOWS]
        return UserConfig(
            baseWeeklyBudgetRupees = prefs[Keys.BASE_WEEKLY_BUDGET] ?: default.baseWeeklyBudgetRupees,
            carryOverDeficitRupees = prefs[Keys.CARRY_OVER_DEFICIT] ?: default.carryOverDeficitRupees,
            autoTaperEnabled = prefs[Keys.AUTO_TAPER_ENABLED] ?: default.autoTaperEnabled,
            consecutiveCleanWeeks = prefs[Keys.CONSECUTIVE_CLEAN_WEEKS] ?: default.consecutiveCleanWeeks,
            currentWeekStartEpochDay = prefs[Keys.WEEK_START_EPOCH_DAY] ?: default.currentWeekStartEpochDay,
            budgetRaisedThisWeek = prefs[Keys.BUDGET_RAISED_THIS_WEEK] ?: default.budgetRaisedThisWeek,
            nightLockEnabled = prefs[Keys.NIGHT_LOCK_ENABLED] ?: default.nightLockEnabled,
            nightLockStartHour = prefs[Keys.NIGHT_START_HOUR] ?: default.nightLockStartHour,
            nightLockStartMinute = prefs[Keys.NIGHT_START_MINUTE] ?: default.nightLockStartMinute,
            nightLockEndHour = prefs[Keys.NIGHT_END_HOUR] ?: default.nightLockEndHour,
            nightLockEndMinute = prefs[Keys.NIGHT_END_MINUTE] ?: default.nightLockEndMinute,
            mealWindows = if (mealSerialized != null) deserializeMealWindows(mealSerialized) else default.mealWindows,
            lastEmergencyPassUsedAtMs = prefs[Keys.LAST_EMERGENCY_USED_MS],
            lastGroceryCheatAtMs = prefs[Keys.LAST_GROCERY_CHEAT_MS],
            checkedSafeStashItems = prefs[Keys.CHECKED_SAFE_STASH] ?: emptySet(),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    private fun mapPreferencesToSessionPass(prefs: Preferences): SessionPass? {
        val pkg = prefs[Keys.PASS_PKG] ?: return null
        val name = prefs[Keys.PASS_NAME] ?: return null
        val typeName = prefs[Keys.PASS_TYPE] ?: return null
        val start = prefs[Keys.PASS_START_MS] ?: return null
        val end = prefs[Keys.PASS_END_MS] ?: return null
        val items = prefs[Keys.PASS_ITEMS]
            ?.split("||")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        return SessionPass(
            packageName = pkg,
            appName = name,
            passType = runCatching { PassType.valueOf(typeName) }.getOrDefault(PassType.FOOD_ALLOWED),
            allowedGroceryItems = items,
            maxSpendCapRupees = prefs[Keys.PASS_CAP],
            startedAtMs = start,
            expiresAtMs = end
        )
    }

    private fun mapPreferencesToEmergency(prefs: Preferences): EmergencyUnlockRequest? {
        val reqMs = prefs[Keys.EMERG_REQ_MS] ?: return null
        val readyMs = prefs[Keys.EMERG_READY_MS] ?: return null
        val expMs = prefs[Keys.EMERG_EXP_MS] ?: return null
        val reason = prefs[Keys.EMERG_REASON] ?: ""
        return EmergencyUnlockRequest(reqMs, readyMs, expMs, reason)
    }

    private fun serializeMealWindows(windows: List<MealWindow>): String {
        return windows.joinToString("|") {
            "${it.slot.name}:${it.startHour}:${it.startMinute}:${it.endHour}:${it.endMinute}:${it.remindersEnabled}"
        }
    }

    private fun deserializeMealWindows(raw: String): List<MealWindow> {
        val parsed = raw.split("|").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 6) return@mapNotNull null
            runCatching {
                MealWindow(
                    slot = MealSlot.valueOf(parts[0]),
                    startHour = parts[1].toInt(),
                    startMinute = parts[2].toInt(),
                    endHour = parts[3].toInt(),
                    endMinute = parts[4].toInt(),
                    remindersEnabled = parts[5].toBoolean()
                )
            }.getOrNull()
        }
        return parsed.ifEmpty { MealWindow.DEFAULT_WINDOWS }
    }
}
