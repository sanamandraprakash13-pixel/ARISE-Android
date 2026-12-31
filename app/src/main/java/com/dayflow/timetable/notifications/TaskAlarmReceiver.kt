package com.dayflow.timetable.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dayflow.timetable.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(TaskAlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return
        val isSnoozed = intent.getBooleanExtra(TaskAlarmScheduler.EXTRA_IS_SNOOZED, false)
        val predecessorTitle = intent.getStringExtra(TaskAlarmScheduler.EXTRA_PREDECESSOR_TITLE)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(context).scheduleTaskDao()
                val task = dao.getTaskById(taskId)
                if (task != null && !task.isCompleted && (task.reminderEnabled || isSnoozed)) {
                    NotificationHelper.showTaskReminder(
                        context = context,
                        task = task,
                        isSnoozed = isSnoozed,
                        predecessorTitle = predecessorTitle
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
