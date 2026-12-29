package com.smartalarm.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartalarm.app.data.model.AlarmEntity
import com.smartalarm.app.data.model.CategoryEntity
import com.smartalarm.app.data.model.MissedAlarmEntity
import com.smartalarm.app.data.model.TaskEntity
import com.smartalarm.app.data.model.WaterLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartAlarmDao {

    // Categories
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Query("UPDATE categories SET defaultVolumePercent = :volume WHERE id = :categoryId")
    suspend fun updateCategoryVolume(categoryId: String, volume: Int)

    @Query("UPDATE categories SET showInEvents = :show WHERE id = :categoryId")
    suspend fun updateCategoryEventVisibility(categoryId: String, show: Boolean)

    // Alarms
    @Query("SELECT * FROM alarms ORDER BY isEnabled DESC, nextTriggerMillis ASC, hour ASC, minute ASC")
    fun observeAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    suspend fun getAllAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarms(alarms: List<AlarmEntity>)

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Delete
    suspend fun deleteAlarm(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: Long)

    @Query("DELETE FROM alarms")
    suspend fun clearAllAlarms()

    // Missed Alarms
    @Query("SELECT * FROM missed_alarms ORDER BY loggedAtMillis DESC")
    fun observeMissedAlarms(): Flow<List<MissedAlarmEntity>>

    @Query("SELECT * FROM missed_alarms ORDER BY loggedAtMillis DESC")
    suspend fun getAllMissedAlarms(): List<MissedAlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMissedAlarm(missed: MissedAlarmEntity)

    @Query("UPDATE missed_alarms SET acknowledged = 1")
    suspend fun acknowledgeAllMissedAlarms()

    @Query("DELETE FROM missed_alarms")
    suspend fun clearMissedAlarms()

    // Water Logs
    @Query("SELECT * FROM water_logs WHERE dateEpochDay = :epochDay ORDER BY timestampMillis DESC")
    fun observeWaterLogsForDay(epochDay: Long): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY timestampMillis DESC")
    suspend fun getAllWaterLogs(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLogEntity)

    @Delete
    suspend fun deleteWaterLog(log: WaterLogEntity)

    @Query("DELETE FROM water_logs")
    suspend fun clearWaterLogs()

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, createdAtMillis DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()
}
