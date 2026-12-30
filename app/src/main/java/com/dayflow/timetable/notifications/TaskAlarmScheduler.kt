package com.dayflow.timetable.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.dayflow.timetable.MainActivity
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object TaskAlarmScheduler {

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_IS_SNOOZED = "extra_is_snoozed"

    fun scheduleTask(context: Context, task: ScheduleTask) {
        if (task.reminderType == ReminderType.NONE || task.isCompleted) {
            cancelTask(context, task.id)
            return
        }
        val triggerMillis = computeTriggerTimeMillis(task) ?: return
        if (triggerMillis <= System.currentTimeMillis()) {
            return
        }
        scheduleByType(context, task.id, triggerMillis, task.reminderType, isSnoozed = false)
    }

    fun scheduleSnooze(
        context: Context,
        taskId: Long,
        reminderType: ReminderType = ReminderType.NOTIFICATION,
        delayMinutes: Long = 5L
    ) {
        val triggerMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        scheduleByType(context, taskId, triggerMillis, reminderType, isSnoozed = true)
    }

    fun cancelTask(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, taskId, isSnoozed = false)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun computeTriggerTimeMillis(task: ScheduleTask): Long? {
        return try {
            val date = LocalDate.parse(task.dateIso)
            val clampedMinutes = task.startMinutes.coerceIn(0, 23 * 60 + 59)
            val time = LocalTime.of(clampedMinutes / 60, clampedMinutes % 60)
            ZonedDateTime.of(date, time, ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (_: Exception) {
            null
        }
    }

    private fun scheduleByType(
        context: Context,
        taskId: Long,
        triggerMillis: Long,
        reminderType: ReminderType,
        isSnoozed: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, taskId, isSnoozed)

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
        isSnoozed: Boolean
    ): PendingIntent {
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_IS_SNOOZED, isSnoozed)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
