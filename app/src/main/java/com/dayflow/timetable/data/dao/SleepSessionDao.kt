package com.dayflow.timetable.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayflow.timetable.data.model.SleepSession
import kotlinx.coroutines.flow.Flow

@Dao
interface SleepSessionDao {

    @Query("SELECT * FROM sleep_sessions WHERE wakeEndMillis IS NULL ORDER BY sleepStartMillis DESC LIMIT 1")
    fun observeActiveSession(): Flow<SleepSession?>

    @Query("SELECT * FROM sleep_sessions WHERE wakeEndMillis IS NULL ORDER BY sleepStartMillis DESC LIMIT 1")
    suspend fun getActiveSession(): SleepSession?

    @Query("SELECT * FROM sleep_sessions WHERE wakeEndMillis IS NOT NULL ORDER BY sleepStartMillis DESC LIMIT :limit")
    fun observeCompletedSessions(limit: Int = 14): Flow<List<SleepSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SleepSession): Long

    @Update
    suspend fun update(session: SleepSession)

    @Delete
    suspend fun delete(session: SleepSession)
}
