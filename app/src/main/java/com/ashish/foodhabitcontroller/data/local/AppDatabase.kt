package com.ashish.foodhabitcontroller.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        GuardedAppEntity::class,
        BlockedAttemptEntity::class,
        FoodOrderEntity::class,
        MealAttendanceEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun guardedAppDao(): GuardedAppDao
    abstract fun blockedAttemptDao(): BlockedAttemptDao
    abstract fun foodOrderDao(): FoodOrderDao
    abstract fun mealAttendanceDao(): MealAttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "craveguard_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
