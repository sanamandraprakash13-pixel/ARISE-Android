package com.dayflow.timetable.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Entity(tableName = "sleep_sessions")
data class SleepSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String,
    val targetBedtimeMinutes: Int = 22 * 60 + 30,
    val targetWakeMinutes: Int = 6 * 60 + 30,
    val sleepStartMillis: Long,
    val wakeEndMillis: Long? = null
) {
    val isActive: Boolean get() = wakeEndMillis == null

    fun durationMinutes(nowMillis: Long = System.currentTimeMillis()): Int {
        val end = wakeEndMillis ?: nowMillis
        return ((end - sleepStartMillis) / 60_000L).toInt().coerceAtLeast(0)
    }

    fun formattedStartTime(): String = formatEpochMillis(sleepStartMillis)

    fun formattedWakeTime(): String? = wakeEndMillis?.let { formatEpochMillis(it) }

    fun formattedDuration(nowMillis: Long = System.currentTimeMillis()): String {
        val mins = durationMinutes(nowMillis)
        val hrs = mins / 60
        val rem = mins % 60
        return if (hrs > 0) "${hrs}h ${rem}m" else "${rem}m"
    }

    companion object {
        private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

        fun formatEpochMillis(millis: Long): String {
            return Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
                .format(timeFormatter)
        }

        fun targetSleepDurationMinutes(bedtimeMinutes: Int, wakeMinutes: Int): Int {
            val diff = wakeMinutes - bedtimeMinutes
            return if (diff > 0) diff else (24 * 60 + diff)
        }
    }
}
