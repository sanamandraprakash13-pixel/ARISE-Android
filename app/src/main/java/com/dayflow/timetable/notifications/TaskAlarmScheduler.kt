package com.dayflow.timetable.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.dayflow.timetable.MainActivity
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask

/**
 * Chain-driven Circadian scheduler: instead of rigid wall-clock times, each task's reminder
 * is scheduled relative to when its predecessor finishes or after the active task's duration.
 */
object TaskAlarmScheduler {

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_IS_SNOOZED = "extra_is_snoozed"
    const val EXTRA_PREDECESSOR_TITLE = "extra_predecessor_title"

    /**
     * Schedules [successorTask] to trigger after [delayMinutes] (typically the active task's
     * durationMinutes), so ARISE alerts you when it's time to transition to the next task in flow.
     */
    fun scheduleSuccessorAfterDelay(
        context: Context,
        successorTask: ScheduleTask,
        delayMinutes: Int,
        predecessorTitle: String? = null
    ) {
        if (successorTask.reminderType == ReminderType.NONE || successorTask.isCompleted) {
            cancelTask(context, successorTask.id)
            return
        }
        val safeDelay = delayMinutes.coerceAtLeast(1).toLong()
        val triggerMillis = System.currentTimeMillis() + safeDelay * 60_000L
        scheduleByType(
            context = context,
            taskId = successorTask.id,
            triggerMillis = triggerMillis,
            reminderType = successorTask.reminderType,
            isSnoozed = false,
            predecessorTitle = predecessorTitle
        )
    }

    fun scheduleSnooze(
        context: Context,
        taskId: Long,
        reminderType: ReminderType = ReminderType.NOTIFICATION,
        delayMinutes: Long = 5L
    ) {
        val triggerMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        scheduleByType(
            context = context,
            taskId = taskId,
            triggerMillis = triggerMillis,
            reminderType = reminderType,
            isSnoozed = true,
            predecessorTitle = null
        )
    }

    fun cancelTask(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, taskId, isSnoozed = false, predecessorTitle = null)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /**
     * Syncs the active circadian chain for a day: schedules the next successor after the
     * currently active task's duration, and cancels stale alarms for other tasks.
     */
    fun syncChainAlarms(context: Context, orderedTasks: List<ScheduleTask>) {
        val incomplete = orderedTasks.filter { !it.isCompleted }
        val active = incomplete.firstOrNull()
        val successor = incomplete.getOrNull(1)

        orderedTasks.forEach { task ->
            if (task.id != successor?.id) {
                cancelTask(context, task.id)
            }
        }

        if (active != null && successor != null && successor.reminderType != ReminderType.NONE) {
            scheduleSuccessorAfterDelay(
                context = context,
                successorTask = successor,
                delayMinutes = active.durationMinutes,
                predecessorTitle = active.title
            )
        }
    }

    private fun scheduleByType(
        context: Context,
        taskId: Long,
        triggerMillis: Long,
        reminderType: ReminderType,
        isSnoozed: Boolean,
        predecessorTitle: String?
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, taskId, isSnoozed, predecessorTitle)

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (reminderType == ReminderType.ALARM_CLOCK && canUseExact) {
            val showIntent = PendingIntent.getActivity(
                context,
                (taskId + 50000).toInt(),
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerMillis, showIntent),
                pendingIntent
            )
        } else if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun buildPendingIntent(
        context: Context,
        taskId: Long,
        isSnoozed: Boolean,
        predecessorTitle: String?
    ): PendingIntent {
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_IS_SNOOZED, isSnoozed)
            if (predecessorTitle != null) {
                putExtra(EXTRA_PREDECESSOR_TITLE, predecessorTitle)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
