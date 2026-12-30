package com.dayflow.timetable.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayflow.timetable.data.model.ActivityLog
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityLogDao {

    @Query("SELECT * FROM activity_logs WHERE dateIso = :dateIso ORDER BY loggedAtMinutes DESC, createdAtMillis DESC")
    fun observeLogsForDate(dateIso: String): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs WHERE dateIso = :dateIso ORDER BY loggedAtMinutes DESC, createdAtMillis DESC")
    suspend fun getLogsForDate(dateIso: String): List<ActivityLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ActivityLog): Long

    @Update
    suspend fun update(log: ActivityLog)

    @Delete
    suspend fun delete(log: ActivityLog)
}
