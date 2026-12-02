package com.ashish.foodhabitcontroller.service

/**
 * In-memory runtime coordinator shared between AppUsageGuardService and InterceptorActivity
 * for interceptor debouncing, plus cart-snapshot and order-deduplication helpers.
 * (The app has no AccessibilityService; launches are detected via UsageStatsManager.)
 */
object SessionRuntimeCoordinator {

    data class CartSnapshot(
        val packageName: String,
        val appName: String,
        val items: List<String>,
        val totalRupees: Int?,
        val updatedAtMs: Long
    )

    @Volatile
    var latestCartSnapshot: CartSnapshot? = null
        private set

    @Volatile
    private var lastInterceptLaunchMs: Long = 0L

    @Volatile
    private var lastInterceptPkg: String? = null

    @Volatile
    private var lastScreenOrderCommittedAtMs: Long = 0L

    @Volatile
    private var lastScreenOrderPkg: String? = null

    fun updateCartSnapshot(
        packageName: String,
        appName: String,
        items: List<String>,
        totalRupees: Int?
    ) {
        if (items.isEmpty() && totalRupees == null) return
        val existing = latestCartSnapshot
        val mergedItems = if (items.isNotEmpty()) items else existing?.takeIf { it.packageName == packageName }?.items.orEmpty()
        val mergedTotal = totalRupees ?: existing?.takeIf { it.packageName == packageName }?.totalRupees
        latestCartSnapshot = CartSnapshot(
            packageName = packageName,
            appName = appName,
            items = mergedItems,
            totalRupees = mergedTotal,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun shouldLaunchInterceptor(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val elapsed = nowMs - lastInterceptLaunchMs
        if (packageName == lastInterceptPkg && elapsed < 450L) {
            return false
        }
        lastInterceptPkg = packageName
        lastInterceptLaunchMs = nowMs
        return true
    }

    fun clearLastInterceptedPackage() {
        lastInterceptPkg = null
        lastInterceptLaunchMs = 0L
    }

    fun shouldCommitScreenOrder(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val elapsed = nowMs - lastScreenOrderCommittedAtMs
        if (packageName == lastScreenOrderPkg && elapsed < 180_000L) {
            return false
        }
        lastScreenOrderPkg = packageName
        lastScreenOrderCommittedAtMs = nowMs
        return true
    }

    fun recentItemsForApp(appName: String, nowMs: Long = System.currentTimeMillis()): String? {
        val snap = latestCartSnapshot ?: return null
        if (nowMs - snap.updatedAtMs > 10 * 60_000L) return null
        if (!snap.appName.equals(appName, ignoreCase = true) && snap.items.isEmpty()) return null
        return snap.items.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
}
