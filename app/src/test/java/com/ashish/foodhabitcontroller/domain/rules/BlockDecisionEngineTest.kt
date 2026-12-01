package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.HardBlockReason
import com.ashish.foodhabitcontroller.domain.model.InterceptionState
import com.ashish.foodhabitcontroller.domain.model.PassType
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import com.ashish.foodhabitcontroller.domain.model.UserConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class BlockDecisionEngineTest {

    private val zomato = GuardedAppInfo("com.application.zomato", "Zomato", AppCategory.PURE_FOOD)
    private val blinkit = GuardedAppInfo("com.grofers.customerapp", "Blinkit", AppCategory.HYBRID_GROCERY)

    private fun toMs(dt: LocalDateTime): Long = dt.toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun `active session pass allows target app immediately`() {
        val now = LocalDateTime.of(2026, 12, 1, 22, 0)
        val nowMs = toMs(now)
        val pass = SessionPass(
            packageName = zomato.packageName,
            appName = zomato.appName,
            passType = PassType.EMERGENCY_UNLOCKED,
            startedAtMs = nowMs - 60_000L,
            expiresAtMs = nowMs + 120_000L
        )
        val result = BlockDecisionEngine.evaluate(
            app = zomato,
            now = now,
            nowMs = nowMs,
            config = UserConfig(),
            weeklyFoodSpentRupees = 300,
            lastAttendedMealAtMs = nowMs - 10_000L,
            activePass = pass,
            pendingEmergency = null
        )
        assertTrue(result is InterceptionState.AllowedByActivePass)
    }

    @Test
    fun `cross midnight night hard lock blocks 2130 through 0729 and clears at 0731`() {
        val config = UserConfig()
        val blockedTimes = listOf(
            LocalDateTime.of(2026, 12, 1, 21, 30),
            LocalDateTime.of(2026, 12, 1, 23, 59),
            LocalDateTime.of(2026, 12, 2, 2, 15),
            LocalDateTime.of(2026, 12, 2, 7, 29)
        )
        for (dt in blockedTimes) {
            val res = BlockDecisionEngine.evaluate(
                app = zomato,
                now = dt,
                nowMs = toMs(dt),
                config = config,
                weeklyFoodSpentRupees = 0,
                lastAttendedMealAtMs = null,
                activePass = null,
                pendingEmergency = null
            )
            assertTrue("Expected block at $dt", res is InterceptionState.FoodHardBlocked)
            assertEquals(HardBlockReason.NIGHT_LOCK, (res as InterceptionState.FoodHardBlocked).primaryReason)
        }

        // 07:31 is starting soon for Breakfast (08:00-09:30), so NOT NIGHT_LOCK
        val morning = LocalDateTime.of(2026, 12, 2, 7, 31)
        val morningRes = BlockDecisionEngine.evaluate(
            app = zomato,
            now = morning,
            nowMs = toMs(morning),
            config = config,
            weeklyFoodSpentRupees = 0,
            lastAttendedMealAtMs = null,
            activePass = null,
            pendingEmergency = null
        ) as InterceptionState.FoodHardBlocked
        assertEquals(HardBlockReason.PG_MEAL_STARTING_SOON, morningRes.primaryReason)
    }

    @Test
    fun `pg meal open and starting soon trigger hard block`() {
        val config = UserConfig()
        val duringDinner = LocalDateTime.of(2026, 12, 1, 20, 15)
        val openRes = BlockDecisionEngine.evaluate(
            app = zomato,
            now = duringDinner,
            nowMs = toMs(duringDinner),
            config = config,
            weeklyFoodSpentRupees = 0,
            lastAttendedMealAtMs = null,
            activePass = null,
            pendingEmergency = null
        ) as InterceptionState.FoodHardBlocked
        assertEquals(HardBlockReason.PG_MEAL_OPEN_NOW, openRes.primaryReason)

        val beforeDinner = LocalDateTime.of(2026, 12, 1, 19, 15)
        val soonRes = BlockDecisionEngine.evaluate(
            app = zomato,
            now = beforeDinner,
            nowMs = toMs(beforeDinner),
            config = config,
            weeklyFoodSpentRupees = 0,
            lastAttendedMealAtMs = null,
            activePass = null,
            pendingEmergency = null
        ) as InterceptionState.FoodHardBlocked
        assertEquals(HardBlockReason.PG_MEAL_STARTING_SOON, soonRes.primaryReason)
    }

    @Test
    fun `full stomach shield blocks within 180 mins and clears after 190 mins outside meal windows`() {
        val config = UserConfig()
        val now = LocalDateTime.of(2026, 12, 1, 17, 15) // Outside breakfast/lunch/dinner windows
        val nowMs = toMs(now)

        val ninetyMinsAgo = nowMs - 90L * 60_000L
        val blocked = BlockDecisionEngine.evaluate(
            app = zomato,
            now = now,
            nowMs = nowMs,
            config = config,
            weeklyFoodSpentRupees = 0,
            lastAttendedMealAtMs = ninetyMinsAgo,
            activePass = null,
            pendingEmergency = null
        )
        assertTrue(blocked is InterceptionState.FoodHardBlocked)
        assertEquals(HardBlockReason.FULL_STOMACH_SHIELD, (blocked as InterceptionState.FoodHardBlocked).primaryReason)

        val twoHundredMinsAgo = nowMs - 200L * 60_000L
        val soft = BlockDecisionEngine.evaluate(
            app = zomato,
            now = now,
            nowMs = nowMs,
            config = config,
            weeklyFoodSpentRupees = 0,
            lastAttendedMealAtMs = twoHundredMinsAgo,
            activePass = null,
            pendingEmergency = null
        )
        assertTrue(soft is InterceptionState.FoodSoftFrictionRequired)
        assertEquals(300, (soft as InterceptionState.FoodSoftFrictionRequired).effectiveBudgetRemaining)
    }

    @Test
    fun `budget exhausted including carry over deficit hard blocks food`() {
        val config = UserConfig(baseWeeklyBudgetRupees = 300, carryOverDeficitRupees = 50)
        val now = LocalDateTime.of(2026, 12, 1, 17, 15)
        val res = BlockDecisionEngine.evaluate(
            app = zomato,
            now = now,
            nowMs = toMs(now),
            config = config,
            weeklyFoodSpentRupees = 250,
            lastAttendedMealAtMs = null,
            activePass = null,
            pendingEmergency = null
        )
        assertTrue(res is InterceptionState.FoodHardBlocked)
        assertEquals(HardBlockReason.BUDGET_EXHAUSTED, (res as InterceptionState.FoodHardBlocked).primaryReason)
    }

    @Test
    fun `hybrid app prompts triage and applies grocery cheat penalty wait if cheated recently`() {
        val now = LocalDateTime.of(2026, 12, 1, 22, 0)
        val nowMs = toMs(now)
        val config = UserConfig(lastGroceryCheatAtMs = nowMs - 3600_000L) // 1 hour ago
        val res = BlockDecisionEngine.evaluate(
            app = blinkit,
            now = now,
            nowMs = nowMs,
            config = config,
            weeklyFoodSpentRupees = 0,
            lastAttendedMealAtMs = null,
            activePass = null,
            pendingEmergency = null
        )
        assertTrue(res is InterceptionState.HybridTriageRequired)
        val triage = res as InterceptionState.HybridTriageRequired
        assertEquals(HardBlockReason.NIGHT_LOCK, triage.foodBlockReason)
        assertEquals(180, triage.groceryPenaltyWaitSeconds)
    }
}
