package com.ashish.foodhabitcontroller.data.local

import androidx.room.TypeConverter
import com.ashish.foodhabitcontroller.domain.model.AppCategory
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import com.ashish.foodhabitcontroller.domain.rules.CartAndOrderParser

class Converters {
    @TypeConverter
    fun fromAppCategory(value: AppCategory): String = value.name

    @TypeConverter
    fun toAppCategory(value: String): AppCategory = AppCategory.valueOf(value)

    @TypeConverter
    fun fromMealSlot(value: MealSlot): String = value.name

    @TypeConverter
    fun toMealSlot(value: String): MealSlot = MealSlot.valueOf(value)

    @TypeConverter
    fun fromAttemptOutcome(value: AttemptOutcome): String = value.name

    @TypeConverter
    fun toAttemptOutcome(value: String): AttemptOutcome = AttemptOutcome.valueOf(value)

    @TypeConverter
    fun fromOrderType(value: CartAndOrderParser.OrderType): String = value.name

    @TypeConverter
    fun toOrderType(value: String): CartAndOrderParser.OrderType =
        CartAndOrderParser.OrderType.valueOf(value)

    @TypeConverter
    fun fromDetectionSource(value: DetectionSource): String = value.name

    @TypeConverter
    fun toDetectionSource(value: String): DetectionSource = DetectionSource.valueOf(value)
}
