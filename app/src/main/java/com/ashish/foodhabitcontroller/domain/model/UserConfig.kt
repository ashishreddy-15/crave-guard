package com.ashish.foodhabitcontroller.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Persistent user configuration driving budget limits, PG meal locks, night lock,
 * auto-taper behavior, and anti-abuse cooldowns.
 */
data class UserConfig(
    val baseWeeklyBudgetRupees: Int = 300,
    val carryOverDeficitRupees: Int = 0,
    val autoTaperEnabled: Boolean = true,
    val taperStepRupees: Int = 50,
    val consecutiveCleanWeeks: Int = 0,
    val currentWeekStartEpochDay: Long = currentMondayEpochDay(),
    val budgetRaisedThisWeek: Boolean = false,
    val nightLockEnabled: Boolean = true,
    val nightLockStartHour: Int = 21,
    val nightLockStartMinute: Int = 30,
    val nightLockEndHour: Int = 7,
    val nightLockEndMinute: Int = 30,
    val fullStomachShieldMinutes: Int = 180,
    val postMealWindowShieldMinutes: Int = 120,
    val preMealBlockMinutes: Int = 60,
    val mealWindows: List<MealWindow> = MealWindow.DEFAULT_WINDOWS,
    val lastEmergencyPassUsedAtMs: Long? = null,
    val lastGroceryCheatAtMs: Long? = null,
    val safeStashItems: List<String> = DEFAULT_SAFE_STASH,
    val checkedSafeStashItems: Set<String> = emptySet(),
    val onboardingCompleted: Boolean = false
) {
    companion object {
        val DEFAULT_SAFE_STASH: List<String> = listOf(
            "Bananas / Apples",
            "Roasted Chana",
            "Peanuts / Almonds",
            "Buttermilk / ORS"
        )

        fun currentMondayEpochDay(today: LocalDate = LocalDate.now()): Long {
            return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
        }
    }
}
