package com.dayflow.timetable.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.dayflow.timetable.data.dao.ActivityLogDao
import com.dayflow.timetable.data.dao.ScheduleTaskDao
import com.dayflow.timetable.data.dao.SleepSessionDao
import com.dayflow.timetable.data.dao.TemplateTaskDao
import com.dayflow.timetable.data.model.ActivityLog
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.SleepSession
import com.dayflow.timetable.data.model.TemplateTask

@Database(
    entities = [ScheduleTask::class, ActivityLog::class, TemplateTask::class, SleepSession::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scheduleTaskDao(): ScheduleTaskDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun templateTaskDao(): TemplateTaskDao
    abstract fun sleepSessionDao(): SleepSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dayflow_timetable.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
