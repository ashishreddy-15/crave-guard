package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.UserConfig
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.max

/**
 * Enforces the ₹300/week starting budget, carry-over overflow deficit,
 * automatic bi-weekly ₹50 step-down taper, and Monday-only upward edit lock.
 */
object BudgetManager {

    fun effectiveWeeklyBudget(config: UserConfig): Int {
        return (config.baseWeeklyBudgetRupees - config.carryOverDeficitRupees).coerceAtLeast(0)
    }

    fun remainingWeeklyBudget(config: UserConfig, weeklyFoodSpentRupees: Int): Int {
        return (effectiveWeeklyBudget(config) - weeklyFoodSpentRupees).coerceAtLeast(0)
    }

    /**
     * Rolls over the week when the calendar advances to a new Monday.
     * Applies carry-over deficits from any overspend and tapers base budget down by ₹50
     * after every 2 consecutive clean weeks.
     */
    fun processWeekRolloverIfNeeded(
        config: UserConfig,
        previousWeekFoodSpentRupees: Int,
        today: LocalDate
    ): UserConfig {
        val currentMondayEpoch = today
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()

        if (currentMondayEpoch <= config.currentWeekStartEpochDay) {
            return config
        }

        val previousEffectiveBudget = effectiveWeeklyBudget(config)
        val overflowDeficit = max(0, previousWeekFoodSpentRupees - previousEffectiveBudget)
        val cleanWeek = previousWeekFoodSpentRupees <= previousEffectiveBudget

        var updatedCleanStreak = if (cleanWeek) config.consecutiveCleanWeeks + 1 else 0
        var updatedBaseBudget = config.baseWeeklyBudgetRupees

        if (config.autoTaperEnabled && updatedCleanStreak >= 2 && updatedBaseBudget > 0) {
            updatedBaseBudget = (updatedBaseBudget - config.taperStepRupees).coerceAtLeast(0)
            updatedCleanStreak = 0
        }

        return config.copy(
            baseWeeklyBudgetRupees = updatedBaseBudget,
            carryOverDeficitRupees = overflowDeficit,
            consecutiveCleanWeeks = updatedCleanStreak,
            currentWeekStartEpochDay = currentMondayEpoch,
            budgetRaisedThisWeek = false
        )
    }

    /**
     * Decreasing the weekly budget is always permitted immediately.
     * Increasing the weekly budget is restricted to Monday before any orders are placed,
     * preventing impulse mid-week limit raises.
     */
    fun validateBudgetChange(
        config: UserConfig,
        newBudgetRupees: Int,
        today: LocalDate,
        weeklyOrdersCount: Int
    ): Result<UserConfig> {
        if (newBudgetRupees < 0) {
            return Result.failure(IllegalArgumentException("Budget cannot be negative."))
        }

        if (newBudgetRupees <= config.baseWeeklyBudgetRupees) {
            return Result.success(config.copy(baseWeeklyBudgetRupees = newBudgetRupees))
        }

        if (today.dayOfWeek != DayOfWeek.MONDAY) {
            return Result.failure(
                IllegalStateException("Mid-week upward budget edits are locked until Monday morning.")
            )
        }

        if (weeklyOrdersCount > 0) {
            return Result.failure(
                IllegalStateException("Cannot raise weekly budget after orders have already been placed this week.")
            )
        }

        if (config.budgetRaisedThisWeek) {
            return Result.failure(
                IllegalStateException("Weekly budget can only be raised once on Monday.")
            )
        }

        return Result.success(
            config.copy(
                baseWeeklyBudgetRupees = newBudgetRupees,
                budgetRaisedThisWeek = true
            )
        )
    }
}
