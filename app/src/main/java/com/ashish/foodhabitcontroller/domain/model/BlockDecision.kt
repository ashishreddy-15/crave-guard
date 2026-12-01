package com.ashish.foodhabitcontroller.domain.model

/**
 * Reasons a food ordering attempt is hard-blocked without soft-unlock option.
 */
enum class HardBlockReason(val title: String) {
    NIGHT_LOCK("Night Hard-Lock Active"),
    FULL_STOMACH_SHIELD("Full Stomach Shield Active"),
    PG_MEAL_OPEN_NOW("PG Meal Being Served Now"),
    PG_MEAL_STARTING_SOON("PG Meal Starting Soon"),
    POST_MEAL_BOREDOM_SHIELD("Post-Meal Boredom Shield"),
    BUDGET_EXHAUSTED("Weekly Budget Exhausted"),
    GROCERY_CHEAT_CAUGHT("Grocery Pass Violation Caught")
}

/**
 * Result of evaluating whether launching a guarded app should be intercepted,
 * triaged (Food vs. Grocery), hard-blocked, or challenged with soft friction.
 */
sealed class InterceptionState {
    data class AllowedByActivePass(val pass: SessionPass) : InterceptionState()

    data class HybridTriageRequired(
        val app: GuardedAppInfo,
        val foodBlockReason: HardBlockReason?,
        val foodBlockDetail: String?,
        val effectiveBudgetRemaining: Int,
        val groceryPenaltyWaitSeconds: Int
    ) : InterceptionState()

    data class FoodHardBlocked(
        val app: GuardedAppInfo,
        val primaryReason: HardBlockReason,
        val allReasons: List<HardBlockReason>,
        val detailMessage: String,
        val emergencyEligible: Boolean,
        val daysUntilEmergencyEligible: Int,
        val pendingEmergencyRequest: EmergencyUnlockRequest?
    ) : InterceptionState()

    data class FoodSoftFrictionRequired(
        val app: GuardedAppInfo,
        val effectiveBudgetRemaining: Int,
        val cooldownSeconds: Int = 60,
        val commitmentPhrase: String
    ) : InterceptionState()
}
