package com.ashish.foodhabitcontroller.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.GuardedAppInfo
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.domain.rules.CartAndOrderParser

enum class AttemptOutcome {
    DEFLECTED_URGE_SURFED,
    DEFLECTED_BACK_HOME,
    SOFT_UNLOCKED_FOOD,
    UNLOCKED_GROCERY,
    UNLOCKED_EMERGENCY,
    CHEAT_BLOCKED
}

enum class DetectionSource {
    AUTO_SCREEN,
    AUTO_NOTIFICATION,
    MANUAL
}

@Entity(tableName = "guarded_apps")
data class GuardedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val category: AppCategory,
    val isEnabled: Boolean = true
) {
    fun toDomain(): GuardedAppInfo = GuardedAppInfo(packageName, appName, category, isEnabled)

    companion object {
        fun fromDomain(app: GuardedAppInfo): GuardedAppEntity =
            GuardedAppEntity(app.packageName, app.appName, app.category, app.isEnabled)
    }
}

@Entity(tableName = "blocked_attempts")
data class BlockedAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val packageName: String,
    val appName: String,
    val blockReason: String,
    val outcome: AttemptOutcome,
    val estimatedSavedRupees: Int,
    val urgeActionChosen: String? = null
)

@Entity(tableName = "food_orders")
data class FoodOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val packageName: String,
    val appName: String,
    val itemsSummary: String,
    val amountRupees: Int,
    val orderType: CartAndOrderParser.OrderType,
    val detectionSource: DetectionSource,
    val hadMissedPgMealBeforeOrder: Boolean = false
)

@Entity(
    tableName = "meal_attendance",
    primaryKeys = ["epochDay", "mealSlot"]
)
data class MealAttendanceEntity(
    val epochDay: Long,
    val mealSlot: MealSlot,
    val attendedAtMs: Long
)
