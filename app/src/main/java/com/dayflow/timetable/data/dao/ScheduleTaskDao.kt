package com.dayflow.timetable.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayflow.timetable.data.model.ScheduleTask
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleTaskDao {

    @Query("SELECT * FROM schedule_tasks WHERE dateIso = :dateIso ORDER BY orderIndex ASC, id ASC")
    fun observeTasksForDate(dateIso: String): Flow<List<ScheduleTask>>

    @Query("SELECT * FROM schedule_tasks ORDER BY dateIso ASC, orderIndex ASC, id ASC")
    fun observeAllTasks(): Flow<List<ScheduleTask>>

    @Query("SELECT * FROM schedule_tasks WHERE dateIso = :dateIso ORDER BY orderIndex ASC, id ASC")
    suspend fun getTasksForDate(dateIso: String): List<ScheduleTask>

    @Query("SELECT * FROM schedule_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): ScheduleTask?

    @Query("SELECT * FROM schedule_tasks WHERE dateIso >= :fromDateIso AND reminderEnabled = 1 AND isCompleted = 0 ORDER BY dateIso ASC, orderIndex ASC")
    suspend fun getUpcomingTasksWithReminders(fromDateIso: String): List<ScheduleTask>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ScheduleTask): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<ScheduleTask>): List<Long>

    @Update
    suspend fun update(task: ScheduleTask)

    @Update
    suspend fun updateAll(tasks: List<ScheduleTask>)

    @Delete
    suspend fun delete(task: ScheduleTask)

    @Query("UPDATE schedule_tasks SET isCompleted = :completed, completedAtMillis = :completedAtMillis WHERE id = :taskId")
    suspend fun updateCompletion(taskId: Long, completed: Boolean, completedAtMillis: Long?)
}
