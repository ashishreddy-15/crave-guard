package com.ashish.foodhabitcontroller.domain.model

/**
 * Represents an application monitored by the CraveGuard usage-stats shield (AppUsageGuardService).
 */
data class GuardedAppInfo(
    val packageName: String,
    val appName: String,
    val category: AppCategory,
    val isEnabled: Boolean = true
)

/**
 * Default Indian food delivery and quick-commerce apps guarded out of the box.
 */
object DefaultGuardedApps {
    val list: List<GuardedAppInfo> = listOf(
        GuardedAppInfo("com.application.zomato", "Zomato", AppCategory.PURE_FOOD),
        GuardedAppInfo("in.swiggy.android", "Swiggy", AppCategory.HYBRID_GROCERY),
        GuardedAppInfo("com.grofers.customerapp", "Blinkit", AppCategory.HYBRID_GROCERY),
        GuardedAppInfo("com.zeptoconsumerapp", "Zepto", AppCategory.HYBRID_GROCERY),
        GuardedAppInfo("com.zeptoconsumerapp.cafe", "Zepto Cafe", AppCategory.PURE_FOOD),
        GuardedAppInfo("com.Dominos", "Domino's Pizza", AppCategory.PURE_FOOD),
        GuardedAppInfo("com.done.faasos", "EatSure", AppCategory.PURE_FOOD),
        GuardedAppInfo("com.mcdonalds.app", "McDonald's", AppCategory.PURE_FOOD),
        GuardedAppInfo("com.yum.kfc", "KFC", AppCategory.PURE_FOOD),
        GuardedAppInfo("in.burgerking", "Burger King", AppCategory.PURE_FOOD),
        GuardedAppInfo("com.magicpin.local", "Magicpin", AppCategory.PURE_FOOD),
        GuardedAppInfo("com.pizzahut.phd", "Pizza Hut", AppCategory.PURE_FOOD),
        GuardedAppInfo("com.bigbasket.mobileapp", "BigBasket", AppCategory.HYBRID_GROCERY)
    )
}
