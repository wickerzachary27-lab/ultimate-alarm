package com.ultimatealarm.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour, minute")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour, minute")
    suspend fun all(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun byId(id: Long): AlarmEntity?

    @Insert
    suspend fun insert(alarm: AlarmEntity): Long

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM alarms")
    suspend fun deleteAll()
}

@Dao
interface StatsDao {
    @Insert
    suspend fun insertEvent(event: WakeEventEntity): Long

    @Update
    suspend fun updateEvent(event: WakeEventEntity)

    @Query("SELECT * FROM wake_events WHERE id = :id")
    suspend fun event(id: Long): WakeEventEntity?

    @Query("SELECT * FROM wake_events ORDER BY firedAtMillis DESC")
    fun observeEvents(): Flow<List<WakeEventEntity>>

    @Query("SELECT * FROM wake_events ORDER BY firedAtMillis DESC")
    suspend fun events(): List<WakeEventEntity>

    @Insert
    suspend fun insertColor(entry: ColorHistoryEntity)

    @Query("SELECT * FROM color_history ORDER BY atMillis DESC")
    fun observeColors(): Flow<List<ColorHistoryEntity>>

    @Query("SELECT * FROM color_history ORDER BY atMillis DESC")
    suspend fun colors(): List<ColorHistoryEntity>
}
