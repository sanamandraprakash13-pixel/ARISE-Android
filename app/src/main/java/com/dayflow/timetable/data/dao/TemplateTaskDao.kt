package com.dayflow.timetable.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayflow.timetable.data.model.TemplateTask
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateTaskDao {

    @Query("SELECT * FROM template_tasks ORDER BY orderIndex ASC, id ASC")
    fun observeTemplateTasks(): Flow<List<TemplateTask>>

    @Query("SELECT * FROM template_tasks ORDER BY orderIndex ASC, id ASC")
    suspend fun getTemplateTasks(): List<TemplateTask>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TemplateTask): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TemplateTask>): List<Long>

    @Update
    suspend fun update(task: TemplateTask)

    @Update
    suspend fun updateAll(tasks: List<TemplateTask>)

    @Delete
    suspend fun delete(task: TemplateTask)

    @Query("DELETE FROM template_tasks")
    suspend fun clearAll()
}
