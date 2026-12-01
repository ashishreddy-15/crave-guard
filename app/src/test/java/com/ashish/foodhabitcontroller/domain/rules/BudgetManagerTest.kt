package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.UserConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BudgetManagerTest {

    @Test
    fun `allows decreasing budget any day but rejects mid-week increase`() {
        val monday = LocalDate.of(2026, 11, 30) // Monday
        val wednesday = LocalDate.of(2026, 12, 2) // Wednesday
        val config = UserConfig(baseWeeklyBudgetRupees = 300, currentWeekStartEpochDay = monday.toEpochDay())

        val decrease = BudgetManager.validateBudgetChange(config, 250, wednesday, weeklyOrdersCount = 1)
        assertTrue(decrease.isSuccess)
        assertEquals(250, decrease.getOrThrow().baseWeeklyBudgetRupees)

        val midweekIncrease = BudgetManager.validateBudgetChange(config, 400, wednesday, weeklyOrdersCount = 0)
        assertTrue(midweekIncrease.isFailure)

        val mondayAfterOrder = BudgetManager.validateBudgetChange(config, 400, monday, weeklyOrdersCount = 1)
        assertTrue(mondayAfterOrder.isFailure)

        val mondayClean = BudgetManager.validateBudgetChange(config, 350, monday, weeklyOrdersCount = 0)
        assertTrue(mondayClean.isSuccess)
        assertTrue(mondayClean.getOrThrow().budgetRaisedThisWeek)
    }

    @Test
    fun `rollover carries overspend deficit and tapers base budget after 2 clean weeks`() {
        val week1Monday = LocalDate.of(2026, 11, 16)
        val week2Monday = LocalDate.of(2026, 11, 23)
        val week3Monday = LocalDate.of(2026, 11, 30)
        val week4Monday = LocalDate.of(2026, 12, 7)

        var cfg = UserConfig(baseWeeklyBudgetRupees = 300, currentWeekStartEpochDay = week1Monday.toEpochDay())

        // Week 1 overspent ₹350 -> carryOver ₹50, clean streak = 0
        cfg = BudgetManager.processWeekRolloverIfNeeded(cfg, previousWeekFoodSpentRupees = 350, today = week2Monday)
        assertEquals(50, cfg.carryOverDeficitRupees)
        assertEquals(250, BudgetManager.effectiveWeeklyBudget(cfg))
        assertEquals(0, cfg.consecutiveCleanWeeks)

        // Week 2 spent ₹200 (within ₹250 effective) -> clean streak = 1
        cfg = BudgetManager.processWeekRolloverIfNeeded(cfg, previousWeekFoodSpentRupees = 200, today = week3Monday)
        assertEquals(0, cfg.carryOverDeficitRupees)
        assertEquals(1, cfg.consecutiveCleanWeeks)
        assertEquals(300, cfg.baseWeeklyBudgetRupees)

        // Week 3 spent ₹150 (clean!) -> clean streak reaches 2 -> tapers 300 -> 250
        cfg = BudgetManager.processWeekRolloverIfNeeded(cfg, previousWeekFoodSpentRupees = 150, today = week4Monday)
        assertEquals(250, cfg.baseWeeklyBudgetRupees)
        assertEquals(0, cfg.consecutiveCleanWeeks)
    }
}
