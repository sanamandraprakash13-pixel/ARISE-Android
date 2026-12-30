package com.dayflow.timetable

import android.app.Application
import com.dayflow.timetable.data.AppDatabase
import com.dayflow.timetable.data.SleepPreferences
import com.dayflow.timetable.data.TimetableRepository
import com.dayflow.timetable.notifications.NotificationHelper

class DayFlowApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val sleepPreferences: SleepPreferences by lazy { SleepPreferences(this) }
    val repository: TimetableRepository by lazy {
        TimetableRepository(
            scheduleTaskDao = database.scheduleTaskDao(),
            activityLogDao = database.activityLogDao(),
            templateTaskDao = database.templateTaskDao(),
            sleepSessionDao = database.sleepSessionDao()
        )
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
    }
}
