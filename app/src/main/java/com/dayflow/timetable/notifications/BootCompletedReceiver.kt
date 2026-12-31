package com.dayflow.timetable.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dayflow.timetable.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(context).scheduleTaskDao()
                val todayTasks = dao.getTasksForDate(LocalDate.now().toString())
                TaskAlarmScheduler.syncChainAlarms(context, todayTasks)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
