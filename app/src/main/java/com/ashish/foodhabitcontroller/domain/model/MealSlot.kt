package com.ashish.foodhabitcontroller.domain.model

/**
 * Daily PG mess meal slots already covered in the user's rent.
 */
enum class MealSlot(val displayName: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner")
}

/**
 * Configures start/end timing and 2-stage reminder behavior for a PG meal slot.
 */
data class MealWindow(
    val slot: MealSlot,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val remindersEnabled: Boolean = true
) {
    val startTotalMinutes: Int get() = startHour * 60 + startMinute
    val endTotalMinutes: Int get() = endHour * 60 + endMinute

    fun formatWindow(): String = "${formatTime(startHour, startMinute)} – ${formatTime(endHour, endMinute)}"

    companion object {
        val DEFAULT_WINDOWS: List<MealWindow> = listOf(
            MealWindow(MealSlot.BREAKFAST, 8, 0, 9, 30, remindersEnabled = true),
            MealWindow(MealSlot.LUNCH, 12, 30, 14, 0, remindersEnabled = true),
            MealWindow(MealSlot.DINNER, 20, 0, 21, 30, remindersEnabled = true)
        )

        fun formatTime(hour24: Int, minute: Int): String {
            val period = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val minStr = minute.toString().padStart(2, '0')
            return "$hour12:$minStr $period"
        }
    }
}
