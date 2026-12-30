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
    val startMinutes: Int, // 0..1439 (minutes from midnight)
    val endMinutes: Int,   // 0..1440
    val categoryName: String = TaskCategory.CAREER.name,
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderTypeName: String = ReminderType.NOTIFICATION.name,
    val completedAtMillis: Long? = null
) {
    val category: TaskCategory
        get() = TaskCategory.fromName(categoryName)

    val reminderType: ReminderType
        get() = if (!reminderEnabled) ReminderType.NONE else ReminderType.fromName(reminderTypeName)

    val durationMinutes: Int
        get() = (endMinutes - startMinutes).coerceAtLeast(1)

    fun normalizedKey(): String = title.trim().lowercase(Locale.US)

    fun formattedTimeRange(): String = "${formatMinutes(startMinutes)} – ${formatMinutes(endMinutes)}"

    fun formattedStartTime(): String = formatMinutes(startMinutes)

    companion object {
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
