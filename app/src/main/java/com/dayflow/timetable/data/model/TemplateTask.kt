package com.dayflow.timetable.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a task in the user's Ideal Circadian Flow / All-Days Template.
 */
@Entity(tableName = "template_tasks")
data class TemplateTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val orderIndex: Int = 0,
    val durationMinutes: Int = 30,
    val circadianPhaseName: String = CircadianPhase.MORNING_PEAK.name,
    val categoryName: String = TaskCategory.CAREER.name,
    val reminderTypeName: String = ReminderType.NOTIFICATION.name
) {
    val category: TaskCategory
        get() = TaskCategory.fromName(categoryName)

    val circadianPhase: CircadianPhase
        get() = CircadianPhase.fromName(circadianPhaseName)

    val reminderType: ReminderType
        get() = ReminderType.fromName(reminderTypeName)

    fun formattedDuration(): String = ScheduleTask.formatDuration(durationMinutes)

    fun formattedFlowSummary(): String = "${circadianPhase.displayName} • ${formattedDuration()}"

    fun toScheduleTask(dateIso: String, targetOrderIndex: Int = orderIndex): ScheduleTask = ScheduleTask(
        id = 0L,
        dateIso = dateIso,
        title = title,
        notes = notes,
        orderIndex = targetOrderIndex,
        durationMinutes = durationMinutes,
        circadianPhaseName = circadianPhaseName,
        categoryName = categoryName,
        isCompleted = false,
        reminderEnabled = reminderType != ReminderType.NONE,
        reminderTypeName = reminderType.name
    )
}
