package com.dayflow.timetable.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SleepScheduleConfig(
    val bedtimeMinutes: Int = 22 * 60 + 30, // 10:30 PM
    val wakeMinutes: Int = 6 * 60 + 30      // 6:30 AM
)

class SleepPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("arise_sleep_prefs", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<SleepScheduleConfig> = _config.asStateFlow()

    fun updateSchedule(bedtimeMinutes: Int, wakeMinutes: Int) {
        val safeBed = bedtimeMinutes.coerceIn(0, 23 * 60 + 59)
        val safeWake = wakeMinutes.coerceIn(0, 23 * 60 + 59)
        prefs.edit()
            .putInt(KEY_BEDTIME, safeBed)
            .putInt(KEY_WAKE, safeWake)
            .apply()
        _config.value = SleepScheduleConfig(safeBed, safeWake)
    }

    private fun loadConfig(): SleepScheduleConfig {
        return SleepScheduleConfig(
            bedtimeMinutes = prefs.getInt(KEY_BEDTIME, 22 * 60 + 30),
            wakeMinutes = prefs.getInt(KEY_WAKE, 6 * 60 + 30)
        )
    }

    companion object {
        private const val KEY_BEDTIME = "sleep_target_bedtime_minutes"
        private const val KEY_WAKE = "sleep_target_wake_minutes"
    }
}
