package com.dayflow.timetable.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a task in the user's Ideal Schedule / All-Days Template.
 */
@Entity(tableName = "template_tasks")
data class TemplateTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val startMinutes: Int,
    val endMinutes: Int,
    val categoryName: String = TaskCategory.CAREER.name,
    val reminderTypeName: String = ReminderType.NOTIFICATION.name
) {
    val category: TaskCategory
        get() = TaskCategory.fromName(categoryName)

    val reminderType: ReminderType
        get() = ReminderType.fromName(reminderTypeName)

    val durationMinutes: Int
        get() = (endMinutes - startMinutes).coerceAtLeast(1)

    fun formattedTimeRange(): String =
        "${ScheduleTask.formatMinutes(startMinutes)} – ${ScheduleTask.formatMinutes(endMinutes)}"

    fun toScheduleTask(dateIso: String): ScheduleTask = ScheduleTask(
        id = 0L,
        dateIso = dateIso,
        title = title,
        notes = notes,
        startMinutes = startMinutes,
        endMinutes = endMinutes,
        categoryName = categoryName,
        isCompleted = false,
        reminderEnabled = reminderType != ReminderType.NONE,
        reminderTypeName = reminderType.name
    )
}
