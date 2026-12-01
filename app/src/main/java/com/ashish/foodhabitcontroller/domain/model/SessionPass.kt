package com.ashish.foodhabitcontroller.domain.model

/**
 * Type of temporary timed unlock granted after clearing friction or emergency rules.
 */
enum class PassType {
    FOOD_ALLOWED,
    GROCERY_PASS,
    EMERGENCY_UNLOCKED
}

/**
 * Time-boxed access pass permitting a single guarded app session.
 */
data class SessionPass(
    val packageName: String,
    val appName: String,
    val passType: PassType,
    val allowedGroceryItems: List<String> = emptyList(),
    val maxSpendCapRupees: Int? = null,
    val startedAtMs: Long,
    val expiresAtMs: Long
) {
    fun isActiveAt(nowMs: Long, targetPackage: String): Boolean {
        return packageName == targetPackage && nowMs in startedAtMs..expiresAtMs
    }
}

/**
 * Delayed emergency pass request enforcing a mandatory 10-minute wait before claiming.
 */
data class EmergencyUnlockRequest(
    val requestedAtMs: Long,
    val unlockReadyAtMs: Long,
    val windowExpiresAtMs: Long,
    val reason: String
) {
    fun isWaiting(nowMs: Long): Boolean = nowMs < unlockReadyAtMs

    fun isClaimable(nowMs: Long): Boolean = nowMs in unlockReadyAtMs..windowExpiresAtMs

    fun isExpired(nowMs: Long): Boolean = nowMs > windowExpiresAtMs
}
