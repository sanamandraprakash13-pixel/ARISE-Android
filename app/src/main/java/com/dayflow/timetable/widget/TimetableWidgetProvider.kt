package com.dayflow.timetable.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import com.dayflow.timetable.MainActivity
import com.dayflow.timetable.R
import com.dayflow.timetable.data.AppDatabase
import com.dayflow.timetable.data.SleepPreferences
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.SleepSession
import com.dayflow.timetable.domain.StreakEngine
import com.dayflow.timetable.notifications.NotificationHelper
import com.dayflow.timetable.notifications.TaskAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class TimetableWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = AppDatabase.getInstance(context).scheduleTaskDao()
                        val task = dao.getTaskById(taskId)
                        if (task != null) {
                            val nowDone = !task.isCompleted
                            dao.updateCompletion(
                                taskId = taskId,
                                completed = nowDone,
                                completedAtMillis = if (nowDone) System.currentTimeMillis() else null
                            )
                            if (nowDone) {
                                TaskAlarmScheduler.cancelTask(context, taskId)
                                NotificationHelper.cancelNotification(context, taskId)
                            } else {
                                TaskAlarmScheduler.scheduleTask(context, task.copy(isCompleted = false))
                            }
                        }
                        refreshAllWidgetInstances(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_TOGGLE_SLEEP -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val sleepDao = AppDatabase.getInstance(context).sleepSessionDao()
                        val active = sleepDao.getActiveSession()
                        val nowMillis = System.currentTimeMillis()
                        if (active == null) {
                            val cfg = SleepPreferences(context).config.value
                            sleepDao.insert(
                                SleepSession(
                                    dateIso = LocalDate.now().toString(),
                                    targetBedtimeMinutes = cfg.bedtimeMinutes,
                                    targetWakeMinutes = cfg.wakeMinutes,
                                    sleepStartMillis = nowMillis,
                                    wakeEndMillis = null
                                )
                            )
                        } else {
                            sleepDao.update(active.copy(wakeEndMillis = nowMillis))
                        }
                        refreshAllWidgetInstances(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_REFRESH -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        refreshAllWidgetInstances(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private suspend fun refreshAllWidgetInstances(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, TimetableWidgetProvider::class.java)
        )
        updateAllWidgets(context, manager, ids)
    }

    private suspend fun updateAllWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return

        val today = LocalDate.now()
        val todayIso = today.toString()
        val db = AppDatabase.getInstance(context)
        val dao = db.scheduleTaskDao()
        val tasks = dao.getTasksForDate(todayIso)
        val allTasks = dao.observeAllTasks().first()
        val dayStreak = StreakEngine.computeStreaks(allTasks, today).dayStreak.currentStreak

        val activeSleep = db.sleepSessionDao().getActiveSession()
        val sleepConfig = SleepPreferences(context).config.value
        val nowMillis = System.currentTimeMillis()

        val total = tasks.size
        val completed = tasks.count { it.isCompleted }
        val pct = if (total == 0) 0 else (completed * 100) / total

        val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
        val currentTask = tasks.firstOrNull { !it.isCompleted && nowMinutes in it.startMinutes until it.endMinutes }
        val nextTask = tasks.firstOrNull { !it.isCompleted && it.startMinutes > nowMinutes }
            ?: tasks.firstOrNull { !it.isCompleted }

        val subtitle = when {
            total == 0 -> "No tasks planned yet"
            completed == total -> "All $total tasks complete!"
            currentTask != null -> "Now: ${currentTask.title}"
            nextTask != null -> "$completed/$total • Next ${nextTask.formattedStartTime()}"
            else -> "$completed/$total done"
        }

        val sleepStatusText = if (activeSleep != null) {
            "Sleeping since ${activeSleep.formattedStartTime()} • ${activeSleep.formattedDuration(nowMillis)}"
        } else {
            "Sleep • ${ScheduleTask.formatMinutes(sleepConfig.bedtimeMinutes)} – ${ScheduleTask.formatMinutes(sleepConfig.wakeMinutes)}"
        }

        for (appWidgetId in appWidgetIds) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val category = options.getInt(
                AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            )
            val isLockScreen = category == AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
            val layoutId = if (isLockScreen) {
                R.layout.widget_timetable_lockscreen
            } else {
                R.layout.widget_timetable
            }

            val views = RemoteViews(context.packageName, layoutId)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setTextViewText(R.id.widget_streak_badge, "\uD83D\uDD25 ${dayStreak}d")
            views.setTextViewText(R.id.widget_progress_badge, "$pct%")
            views.setProgressBar(R.id.widget_progress_bar, 100, pct, false)

            // Bind Sleep / Wake Up quick action bar
            views.setTextViewText(R.id.widget_sleep_status, sleepStatusText)
            if (activeSleep != null) {
                views.setTextViewText(R.id.widget_sleep_button, "\u2600 Wake Up")
                views.setInt(R.id.widget_sleep_button, "setBackgroundResource", R.drawable.widget_wake_btn_bg)
                views.setTextColor(R.id.widget_sleep_button, Color.parseColor("#0F172A"))
            } else {
                views.setTextViewText(R.id.widget_sleep_button, "\uD83C\uDF19 Sleep")
                views.setInt(R.id.widget_sleep_button, "setBackgroundResource", R.drawable.widget_sleep_btn_bg)
                views.setTextColor(R.id.widget_sleep_button, Color.WHITE)
            }

            val sleepToggleIntent = Intent(context, TimetableWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_SLEEP
            }
            val sleepTogglePending = PendingIntent.getBroadcast(
                context,
                appWidgetId + 3000,
                sleepToggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_sleep_button, sleepTogglePending)
            views.setOnClickPendingIntent(R.id.widget_sleep_row, sleepTogglePending)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header_container, openAppPending)

            val addTaskIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_ADD_TASK, true)
            }
            val addTaskPending = PendingIntent.getActivity(
                context,
                appWidgetId + 1000,
                addTaskIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_add_button, addTaskPending)

            val serviceIntent = Intent(context, TimetableWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_task_list, serviceIntent)
            views.setEmptyView(R.id.widget_task_list, R.id.widget_empty_view)

            val toggleTemplateIntent = Intent(context, TimetableWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_TASK
            }
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            val togglePendingTemplate = PendingIntent.getBroadcast(
                context,
                appWidgetId + 2000,
                toggleTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
            )
            views.setPendingIntentTemplate(R.id.widget_task_list, togglePendingTemplate)

            appWidgetManager.updateAppWidget(appWidgetId, views)
            @Suppress("DEPRECATION")
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_task_list)
        }
    }

    companion object {
        const val ACTION_TOGGLE_TASK = "com.dayflow.timetable.widget.ACTION_TOGGLE_TASK"
        const val ACTION_TOGGLE_SLEEP = "com.dayflow.timetable.widget.ACTION_TOGGLE_SLEEP"
        const val ACTION_REFRESH = "com.dayflow.timetable.widget.ACTION_REFRESH"
        const val EXTRA_TASK_ID = "extra_widget_task_id"

        fun requestWidgetUpdate(context: Context) {
            val intent = Intent(context, TimetableWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            context.sendBroadcast(intent)
        }
    }
}
