package com.dayflow.timetable.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "activity_logs")
data class ActivityLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String, // YYYY-MM-DD
    val title: String,
    val categoryName: String = TaskCategory.LIFESTYLE.name,
    val durationMinutes: Int = 15,
    val loggedAtMinutes: Int, // Minutes from midnight when activity occurred
    val notes: String = "",
    val energyImpactName: String = EnergyImpact.NEUTRAL.name,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val category: TaskCategory
        get() = TaskCategory.fromName(categoryName)

    val energyImpact: EnergyImpact
        get() = EnergyImpact.fromName(energyImpactName)

    fun formattedTime(): String = ScheduleTask.formatMinutes(loggedAtMinutes)
}
