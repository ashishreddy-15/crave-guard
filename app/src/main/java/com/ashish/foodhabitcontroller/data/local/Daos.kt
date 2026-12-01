package com.ashish.foodhabitcontroller.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ashish.foodhabitcontroller.domain.model.MealSlot
import kotlinx.coroutines.flow.Flow

@Dao
interface GuardedAppDao {
    @Query("SELECT * FROM guarded_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<GuardedAppEntity>>

    @Query("SELECT * FROM guarded_apps WHERE isEnabled = 1")
    suspend fun getEnabledApps(): List<GuardedAppEntity>

    @Query("SELECT * FROM guarded_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): GuardedAppEntity?

    @Query("SELECT COUNT(*) FROM guarded_apps")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<GuardedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(apps: List<GuardedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: GuardedAppEntity)

    @Query("UPDATE guarded_apps SET isEnabled = :enabled WHERE packageName = :packageName")
    suspend fun setEnabled(packageName: String, enabled: Boolean)

    @Query("DELETE FROM guarded_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface BlockedAttemptDao {
    @Query("SELECT * FROM blocked_attempts ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<BlockedAttemptEntity>>

    @Insert
    suspend fun insert(attempt: BlockedAttemptEntity): Long
}

@Dao
interface FoodOrderDao {
    @Query("SELECT * FROM food_orders ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<FoodOrderEntity>>

    @Query("SELECT * FROM food_orders WHERE timestampMs >= :sinceMs ORDER BY timestampMs DESC")
    suspend fun getOrdersSince(sinceMs: Long): List<FoodOrderEntity>

    @Query("SELECT * FROM food_orders WHERE timestampMs >= :startMs AND timestampMs < :endMs ORDER BY timestampMs DESC")
    suspend fun getOrdersBetween(startMs: Long, endMs: Long): List<FoodOrderEntity>

    @Query("SELECT * FROM food_orders WHERE timestampMs >= :sinceMs ORDER BY timestampMs DESC LIMIT 5")
    suspend fun findRecentOrdersSince(sinceMs: Long): List<FoodOrderEntity>

    @Insert
    suspend fun insert(order: FoodOrderEntity): Long

    @Update
    suspend fun update(order: FoodOrderEntity)

    @Query("DELETE FROM food_orders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MealAttendanceDao {
    @Query("SELECT * FROM meal_attendance WHERE epochDay = :epochDay")
    fun observeForDay(epochDay: Long): Flow<List<MealAttendanceEntity>>

    @Query("SELECT * FROM meal_attendance ORDER BY epochDay DESC, attendedAtMs DESC")
    fun observeAll(): Flow<List<MealAttendanceEntity>>

    @Query("SELECT * FROM meal_attendance WHERE epochDay = :epochDay")
    suspend fun getForDay(epochDay: Long): List<MealAttendanceEntity>

    @Query("SELECT * FROM meal_attendance WHERE epochDay = :epochDay AND mealSlot = :slot LIMIT 1")
    suspend fun getForSlot(epochDay: Long, slot: MealSlot): MealAttendanceEntity?

    @Query("SELECT MAX(attendedAtMs) FROM meal_attendance")
    suspend fun getLatestAttendanceMs(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(attendance: MealAttendanceEntity)
}
