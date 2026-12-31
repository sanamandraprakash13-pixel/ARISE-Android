package com.dayflow.timetable.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dayflow.timetable.MainActivity
import com.dayflow.timetable.R
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask

object NotificationHelper {
    const val CHANNEL_ID = "dayflow_schedule_reminders"
    const val ALARM_CHANNEL_ID = "dayflow_alarm_clock"

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            enableVibration(true)
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            ALARM_CHANNEL_ID,
            "Alarm Clock Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen alarm clock alerts for critical Circadian flow tasks."
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 500)
            setSound(alarmSound, alarmAttributes)
            setBypassDnd(true)
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(alarmChannel)
    }

    fun showTaskReminder(
        context: Context,
        task: ScheduleTask,
        isSnoozed: Boolean = false,
        predecessorTitle: String? = null
    ) {
        createNotificationChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val isAlarmClock = task.reminderType == ReminderType.ALARM_CLOCK

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_HIGHLIGHT_TASK_ID, task.id)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            task.id.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_MARK_DONE
            putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            (task.id * 10 + 1).toInt(),
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE
            putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id)
            putExtra(NotificationActionReceiver.EXTRA_REMINDER_TYPE, task.reminderType.name)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            (task.id * 10 + 2).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titlePrefix = when {
            isAlarmClock -> "Alarm: "
            isSnoozed -> "Reminder: "
            else -> "Next in Flow: "
        }

        val flowSubtitle = "${task.formattedFlowSummary()} • ${task.category.displayName}"
        val detailText = buildString {
            append(flowSubtitle)
            if (!predecessorTitle.isNullOrBlank()) {
                append("\nAfter: $predecessorTitle")
            }
            if (task.notes.isNotBlank()) {
                append("\n")
                append(task.notes)
            }
        }

        val builder = NotificationCompat.Builder(
            context,
            if (isAlarmClock) ALARM_CHANNEL_ID else CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$titlePrefix${task.title}")
            .setContentText(flowSubtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detailText))
            .setPriority(if (isAlarmClock) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isAlarmClock) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(!isAlarmClock)
            .setOngoing(isAlarmClock)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Done → Next", donePendingIntent)
            .addAction(0, "Snooze 5m", snoozePendingIntent)

        if (isAlarmClock) {
            val fullScreenIntent = Intent(context, AlarmClockActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmClockActivity.EXTRA_TASK_ID, task.id)
                putExtra(AlarmClockActivity.EXTRA_TASK_TITLE, task.title)
                putExtra(AlarmClockActivity.EXTRA_TASK_TIME, flowSubtitle)
                putExtra(AlarmClockActivity.EXTRA_TASK_CATEGORY, task.category.name)
            }
            val fullScreenPending = PendingIntent.getActivity(
                context,
                (task.id * 10 + 3).toInt(),
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(fullScreenPending, true)
        }

        NotificationManagerCompat.from(context).notify(notificationId(task.id), builder.build())
    }

    fun cancelNotification(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationId(taskId))
    }

    private fun notificationId(taskId: Long): Int = (10000 + (taskId % Int.MAX_VALUE)).toInt()
}
