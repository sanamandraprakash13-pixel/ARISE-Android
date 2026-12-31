package com.dayflow.timetable.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Locale

@Entity(tableName = "schedule_tasks")
data class ScheduleTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String, // YYYY-MM-DD
    val title: String,
    val notes: String = "",
    val orderIndex: Int = 0, // Position in the Wake -> Sleep predecessor/successor chain
    val durationMinutes: Int = 30,
    val circadianPhaseName: String = CircadianPhase.MORNING_PEAK.name,
    val categoryName: String = TaskCategory.CAREER.name,
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderTypeName: String = ReminderType.NOTIFICATION.name,
    val completedAtMillis: Long? = null
) {
    val category: TaskCategory
        get() = TaskCategory.fromName(categoryName)

    val circadianPhase: CircadianPhase
        get() = CircadianPhase.fromName(circadianPhaseName)

    val reminderType: ReminderType
        get() = if (!reminderEnabled) ReminderType.NONE else ReminderType.fromName(reminderTypeName)

    fun normalizedKey(): String = title.trim().lowercase(Locale.US)

    fun formattedDuration(): String = formatDuration(durationMinutes)

    fun formattedFlowSummary(): String = "${circadianPhase.displayName} • ${formattedDuration()}"

    companion object {
        fun formatDuration(minutes: Int): String {
            val safe = minutes.coerceAtLeast(1)
            val hrs = safe / 60
            val rem = safe % 60
            return when {
                hrs > 0 && rem > 0 -> "${hrs}h ${rem}m"
                hrs > 0 -> "${hrs}h"
                else -> "${rem}m"
            }
        }

        fun formatMinutes(totalMinutes: Int): String {
            val clamped = totalMinutes.coerceIn(0, 24 * 60)
            val hour24 = (clamped / 60) % 24
            val minute = clamped % 60
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
        }
    }
}
