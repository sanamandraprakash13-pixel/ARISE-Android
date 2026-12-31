package com.dayflow.timetable.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dayflow.timetable.data.AppDatabase
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.widget.TimetableWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        when (intent.action) {
            ACTION_MARK_DONE -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = AppDatabase.getInstance(context).scheduleTaskDao()
                        val completedTask = dao.getTaskById(taskId)
                        dao.updateCompletion(taskId, completed = true, completedAtMillis = System.currentTimeMillis())
                        TaskAlarmScheduler.cancelTask(context, taskId)
                        NotificationHelper.cancelNotification(context, taskId)

                        if (completedTask != null) {
                            val dayTasks = dao.getTasksForDate(completedTask.dateIso)
                            val nextTask = dayTasks.firstOrNull { !it.isCompleted }
                            if (nextTask != null && nextTask.reminderType != ReminderType.NONE) {
                                NotificationHelper.showTaskReminder(
                                    context = context,
                                    task = nextTask,
                                    isSnoozed = false,
                                    predecessorTitle = completedTask.title
                                )
                            }
                            TaskAlarmScheduler.syncChainAlarms(context, dayTasks)
                        }

                        TimetableWidgetProvider.requestWidgetUpdate(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SNOOZE -> {
                val typeName = intent.getStringExtra(EXTRA_REMINDER_TYPE) ?: ReminderType.NOTIFICATION.name
                val reminderType = ReminderType.fromName(typeName)
                NotificationHelper.cancelNotification(context, taskId)
                TaskAlarmScheduler.scheduleSnooze(
                    context = context,
                    taskId = taskId,
                    reminderType = reminderType,
                    delayMinutes = 5L
                )
            }
        }
    }

    companion object {
        const val ACTION_MARK_DONE = "com.dayflow.timetable.ACTION_MARK_DONE"
        const val ACTION_SNOOZE = "com.dayflow.timetable.ACTION_SNOOZE"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    }
}
