package com.dayflow.timetable.data.model

import androidx.compose.ui.graphics.Color

/**
 * 7 Life Aspects for categorizing scheduled tasks, templates, activity logs, and suggestions.
 */
enum class TaskCategory(
    val displayName: String,
    val colorHex: Long
) {
    HEALTH("Health", 0xFF10B981),
    KNOWLEDGE("Knowledge", 0xFF6366F1),
    CAREER("Career", 0xFF3B82F6),
    WEALTH("Wealth", 0xFFF59E0B),
    RELATIONSHIP("Relationship", 0xFFEC4899),
    SPIRITUALITY("Spirituality", 0xFF8B5CF6),
    LIFESTYLE("Lifestyle", 0xFF14B8A6);

    val color: Color
        get() = Color(colorHex)

    companion object {
        fun fromName(name: String): TaskCategory {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: LIFESTYLE
        }
    }
}

enum class ReminderType(val displayName: String) {
    NONE("Off"),
    NOTIFICATION("Notification"),
    ALARM_CLOCK("Alarm Clock");

    companion object {
        fun fromName(name: String): ReminderType {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NOTIFICATION
        }
    }
}

enum class EnergyImpact(val displayName: String, val colorHex: Long) {
    ENERGIZING("Energizing", 0xFF10B981),
    NEUTRAL("Neutral", 0xFF64748B),
    DRAINING("Draining", 0xFFEF4444);

    val color: Color
        get() = Color(colorHex)

    companion object {
        fun fromName(name: String): EnergyImpact {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NEUTRAL
        }
    }
}
