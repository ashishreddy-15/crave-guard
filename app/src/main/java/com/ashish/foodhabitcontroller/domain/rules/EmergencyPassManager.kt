package com.ashish.foodhabitcontroller.domain.rules

import com.ashish.foodhabitcontroller.domain.model.EmergencyUnlockRequest
import com.ashish.foodhabitcontroller.domain.model.PassType
import com.ashish.foodhabitcontroller.domain.model.SessionPass

/**
 * Enforces the 4 anti-abuse Emergency Pass rules:
 * 1. Rolling 30-day cooldown (max 1 pass per 30 days)
 * 2. Mandatory 10-minute delayed unlock wait timer
 * 3. ₹220 max spend cap + plain recovery meal only (blocks junk/binge orders)
 * 4. Spend still deducts from weekly budget (handled by order logging)
 */
object EmergencyPassManager {

    const val COOLDOWN_DAYS: Long = 30L
    const val COOLDOWN_MS: Long = COOLDOWN_DAYS * 24L * 60L * 60L * 1000L
    const val DELAY_WAIT_MS: Long = 10L * 60L * 1000L
    const val CLAIM_WINDOW_MS: Long = 15L * 60L * 1000L
    const val EMERGENCY_SESSION_MS: Long = 10L * 60L * 1000L
    const val MAX_EMERGENCY_SPEND_RUPEES: Int = 220

    val REQUIRED_HONESTY_PHRASE = "I am sick or my PG mess is closed"

    private val BLOCKED_EMERGENCY_JUNK = listOf(
        "pizza", "burger", "fries", "biryani", "cake", "pastry", "ice cream", "icecream",
        "coke", "pepsi", "thums up", "sprite", "fanta", "chocolate", "brownie", "waffle",
        "momos", "momo", "shawarma", "fried chicken", "cold drink", "milkshake", "boba",
        "nachos", "chips", "lays", "kurkure", "pasta", "manchurian", "fried rice",
        "gulab jamun", "donut", "doughnut", "cold coffee", "maggi"
    )

    private val blockedPatterns = BLOCKED_EMERGENCY_JUNK.map { term ->
        term to Regex("\\b${Regex.escape(term)}\\b", RegexOption.IGNORE_CASE)
    }

    data class EmergencyEligibility(
        val isEligible: Boolean,
        val daysRemaining: Int
    )

    data class EmergencyCartCheck(
        val isAllowed: Boolean,
        val violationReason: String? = null
    )

    fun canRequestEmergencyPass(lastUsedAtMs: Long?, nowMs: Long): EmergencyEligibility {
        if (lastUsedAtMs == null) {
            return EmergencyEligibility(isEligible = true, daysRemaining = 0)
        }
        val elapsedMs = nowMs - lastUsedAtMs
        if (elapsedMs >= COOLDOWN_MS) {
            return EmergencyEligibility(isEligible = true, daysRemaining = 0)
        }
        val remainingMs = COOLDOWN_MS - elapsedMs
        val daysRemaining = ((remainingMs + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
        return EmergencyEligibility(isEligible = false, daysRemaining = daysRemaining)
    }

    fun createDelayedRequest(nowMs: Long, reason: String): EmergencyUnlockRequest {
        val unlockReadyAtMs = nowMs + DELAY_WAIT_MS
        val windowExpiresAtMs = unlockReadyAtMs + CLAIM_WINDOW_MS
        return EmergencyUnlockRequest(
            requestedAtMs = nowMs,
            unlockReadyAtMs = unlockReadyAtMs,
            windowExpiresAtMs = windowExpiresAtMs,
            reason = reason.trim()
        )
    }

    fun claimSessionPass(
        request: EmergencyUnlockRequest,
        packageName: String,
        appName: String,
        nowMs: Long
    ): SessionPass? {
        if (!request.isClaimable(nowMs)) {
            return null
        }
        return SessionPass(
            packageName = packageName,
            appName = appName,
            passType = PassType.EMERGENCY_UNLOCKED,
            maxSpendCapRupees = MAX_EMERGENCY_SPEND_RUPEES,
            startedAtMs = nowMs,
            expiresAtMs = nowMs + EMERGENCY_SESSION_MS
        )
    }

    fun validateEmergencyCart(
        detectedItems: List<String>,
        detectedTotalRupees: Int?
    ): EmergencyCartCheck {
        if (detectedTotalRupees != null && detectedTotalRupees > MAX_EMERGENCY_SPEND_RUPEES) {
            return EmergencyCartCheck(
                isAllowed = false,
                violationReason = "Emergency Pass cap is ₹$MAX_EMERGENCY_SPEND_RUPEES (cart total: ₹$detectedTotalRupees)."
            )
        }

        val combinedItems = detectedItems.joinToString(" , ")
        val matchedJunk = blockedPatterns
            .filter { (_, regex) -> regex.containsMatchIn(combinedItems) }
            .map { (term, _) -> term }
            .distinct()

        if (matchedJunk.isNotEmpty()) {
            return EmergencyCartCheck(
                isAllowed = false,
                violationReason = "Emergency Pass is for plain recovery/PG-replacement meals only (blocked: ${matchedJunk.joinToString(", ")})."
            )
        }

        return EmergencyCartCheck(isAllowed = true)
    }
}
