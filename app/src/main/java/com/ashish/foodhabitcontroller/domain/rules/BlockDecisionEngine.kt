package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.EmergencyUnlockRequest
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.HardBlockReason
import com.ashish.foodhabitcontroller.domain.model.InterceptionState
import com.ashish.foodhabitcontroller.domain.model.SessionPass
import com.ashish.foodhabitcontroller.domain.model.UserConfig
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

/**
 * Pure Kotlin decision engine that determines whether a guarded app launch should
 * pass through an active timed session, prompt Food-vs-Grocery triage, hard-block,
 * or trigger soft impulse friction.
 */
object BlockDecisionEngine {

    private const val GROCERY_CHEAT_PENALTY_WINDOW_MS = 72L * 3600L * 1000L
    private const val GROCERY_CHEAT_PENALTY_WAIT_SECONDS = 180

    private val COMMITMENT_TEMPLATES = listOf(
        "I already pay for PG meals and choose to spend up to ₹%d",
        "I am skipping PG food intentionally with ₹%d weekly budget left",
        "This is a real meal not boredom and I accept ₹%d budget impact"
    )

    fun evaluate(
        app: GuardedAppInfo,
        now: LocalDateTime,
        nowMs: Long,
        config: UserConfig,
        weeklyFoodSpentRupees: Int,
        lastAttendedMealAtMs: Long?,
        activePass: SessionPass?,
        pendingEmergency: EmergencyUnlockRequest?
    ): InterceptionState {
        if (activePass != null && activePass.isActiveAt(nowMs, app.packageName)) {
            return InterceptionState.AllowedByActivePass(activePass)
        }

        val remainingBudget = BudgetManager.remainingWeeklyBudget(config, weeklyFoodSpentRupees)
        val foodReasons = computeFoodHardBlockReasons(
            now = now,
            nowMs = nowMs,
            config = config,
            remainingBudget = remainingBudget,
            lastAttendedMealAtMs = lastAttendedMealAtMs
        )

        if (app.category == AppCategory.HYBRID_GROCERY) {
            val penaltyWait = computeGroceryPenaltyWaitSeconds(config.lastGroceryCheatAtMs, nowMs)
            val primaryReason = foodReasons.firstOrNull()
            val detail = primaryReason?.let { buildReasonMessage(it, remainingBudget, config, lastAttendedMealAtMs, nowMs) }
            return InterceptionState.HybridTriageRequired(
                app = app,
                foodBlockReason = primaryReason,
                foodBlockDetail = detail,
                effectiveBudgetRemaining = remainingBudget,
                groceryPenaltyWaitSeconds = penaltyWait
            )
        }

        return evaluateFoodIntent(
            app = app,
            now = now,
            nowMs = nowMs,
            config = config,
            weeklyFoodSpentRupees = weeklyFoodSpentRupees,
            lastAttendedMealAtMs = lastAttendedMealAtMs,
            pendingEmergency = pendingEmergency
        )
    }

    /**
     * Evaluates food-ordering intent directly (used for pure food apps and when the user
     * chooses "Ordering Food / Snacks" inside a hybrid quick-commerce app).
     */
    fun evaluateFoodIntent(
        app: GuardedAppInfo,
        now: LocalDateTime,
        nowMs: Long,
        config: UserConfig,
        weeklyFoodSpentRupees: Int,
        lastAttendedMealAtMs: Long?,
        pendingEmergency: EmergencyUnlockRequest?
    ): InterceptionState {
        val remainingBudget = BudgetManager.remainingWeeklyBudget(config, weeklyFoodSpentRupees)
        val reasons = computeFoodHardBlockReasons(
            now = now,
            nowMs = nowMs,
            config = config,
            remainingBudget = remainingBudget,
            lastAttendedMealAtMs = lastAttendedMealAtMs
        )

        if (reasons.isNotEmpty()) {
            val primary = reasons.first()
            val eligibility = EmergencyPassManager.canRequestEmergencyPass(config.lastEmergencyPassUsedAtMs, nowMs)
            val activePending = pendingEmergency?.takeUnless { it.isExpired(nowMs) }
            return InterceptionState.FoodHardBlocked(
                app = app,
                primaryReason = primary,
                allReasons = reasons,
                detailMessage = buildReasonMessage(primary, remainingBudget, config, lastAttendedMealAtMs, nowMs),
                emergencyEligible = eligibility.isEligible,
                daysUntilEmergencyEligible = eligibility.daysRemaining,
                pendingEmergencyRequest = activePending
            )
        }

        val capSuggestion = remainingBudget.coerceAtMost(250).coerceAtLeast(1)
        val templateIdx = abs(now.hour * 31 + now.minute) % COMMITMENT_TEMPLATES.size
        val phrase = COMMITMENT_TEMPLATES[templateIdx].format(capSuggestion)

        return InterceptionState.FoodSoftFrictionRequired(
            app = app,
            effectiveBudgetRemaining = remainingBudget,
            cooldownSeconds = 60,
            commitmentPhrase = phrase
        )
    }

    fun computeFoodHardBlockReasons(
        now: LocalDateTime,
        nowMs: Long,
        config: UserConfig,
        remainingBudget: Int,
        lastAttendedMealAtMs: Long?
    ): List<HardBlockReason> {
        val reasons = mutableListOf<HardBlockReason>()

        if (config.nightLockEnabled && isWithinNightLock(now.toLocalTime(), config)) {
            reasons.add(HardBlockReason.NIGHT_LOCK)
        }

        if (lastAttendedMealAtMs != null && nowMs >= lastAttendedMealAtMs) {
            val shieldDurationMs = config.fullStomachShieldMinutes * 60_000L
            if ((nowMs - lastAttendedMealAtMs) < shieldDurationMs) {
                reasons.add(HardBlockReason.FULL_STOMACH_SHIELD)
            }
        }

        val nowMinutes = now.hour * 60 + now.minute
        var mealOpen = false
        var mealStartingSoon = false
        var postMealShield = false

        for (window in config.mealWindows) {
            if (isMinuteInCyclicRange(nowMinutes, window.startTotalMinutes, window.endTotalMinutes)) {
                mealOpen = true
            } else {
                val preStart = (window.startTotalMinutes - config.preMealBlockMinutes + 1440) % 1440
                val preEnd = (window.startTotalMinutes - 1 + 1440) % 1440
                if (config.preMealBlockMinutes > 0 && isMinuteInCyclicRange(nowMinutes, preStart, preEnd)) {
                    mealStartingSoon = true
                }

                val postStart = (window.endTotalMinutes + 1) % 1440
                val postEnd = (window.endTotalMinutes + config.postMealWindowShieldMinutes) % 1440
                if (config.postMealWindowShieldMinutes > 0 && isMinuteInCyclicRange(nowMinutes, postStart, postEnd)) {
                    postMealShield = true
                }
            }
        }

        if (mealOpen) reasons.add(HardBlockReason.PG_MEAL_OPEN_NOW)
        if (mealStartingSoon) reasons.add(HardBlockReason.PG_MEAL_STARTING_SOON)
        if (postMealShield) reasons.add(HardBlockReason.POST_MEAL_BOREDOM_SHIELD)

        if (remainingBudget <= 0) {
            reasons.add(HardBlockReason.BUDGET_EXHAUSTED)
        }

        return reasons
    }

    fun isWithinNightLock(time: LocalTime, config: UserConfig): Boolean {
        val start = LocalTime.of(config.nightLockStartHour, config.nightLockStartMinute)
        val end = LocalTime.of(config.nightLockEndHour, config.nightLockEndMinute)
        return if (start > end) {
            // Crosses midnight, e.g. 21:30 .. 07:30
            !time.isBefore(start) || time.isBefore(end)
        } else if (start < end) {
            !time.isBefore(start) && time.isBefore(end)
        } else {
            false
        }
    }

    private fun isMinuteInCyclicRange(minute: Int, startInclusive: Int, endInclusive: Int): Boolean {
        return if (startInclusive <= endInclusive) {
            minute in startInclusive..endInclusive
        } else {
            minute >= startInclusive || minute <= endInclusive
        }
    }

    private fun computeGroceryPenaltyWaitSeconds(lastGroceryCheatAtMs: Long?, nowMs: Long): Int {
        if (lastGroceryCheatAtMs == null) return 0
        return if ((nowMs - lastGroceryCheatAtMs) in 0 until GROCERY_CHEAT_PENALTY_WINDOW_MS) {
            GROCERY_CHEAT_PENALTY_WAIT_SECONDS
        } else {
            0
        }
    }

    private fun buildReasonMessage(
        reason: HardBlockReason,
        remainingBudget: Int,
        config: UserConfig,
        lastAttendedMealAtMs: Long?,
        nowMs: Long
    ): String {
        return when (reason) {
            HardBlockReason.NIGHT_LOCK ->
                "Night Hard-Lock is active (${formatHm(config.nightLockStartHour, config.nightLockStartMinute)} – ${formatHm(config.nightLockEndHour, config.nightLockEndMinute)}). Late-night urges are boredom, not hunger."
            HardBlockReason.FULL_STOMACH_SHIELD -> {
                val minsLeft = if (lastAttendedMealAtMs != null) {
                    val elapsedMins = ((nowMs - lastAttendedMealAtMs) / 60_000L).toInt()
                    (config.fullStomachShieldMinutes - elapsedMins).coerceAtLeast(1)
                } else {
                    config.fullStomachShieldMinutes
                }
                "You marked your PG meal attended recently. Full Stomach Shield stays locked for ~$minsLeft more mins."
            }
            HardBlockReason.PG_MEAL_OPEN_NOW ->
                "Your PG mess is serving right now—and you already paid for it in your rent!"
            HardBlockReason.PG_MEAL_STARTING_SOON ->
                "A PG meal starts within ${config.preMealBlockMinutes} minutes. Don't spoil your appetite or pay twice."
            HardBlockReason.POST_MEAL_BOREDOM_SHIELD ->
                "Your PG meal window just closed. Any urge right now is habit/boredom, not true hunger."
            HardBlockReason.BUDGET_EXHAUSTED ->
                "Your weekly food delivery limit is exhausted (₹$remainingBudget remaining). Wait until Monday reset."
            HardBlockReason.GROCERY_CHEAT_CAUGHT ->
                "Restaurant or junk items were detected during a Grocery Pass. Food access locked."
        }
    }

    private fun formatHm(h: Int, m: Int): String =
        "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}
