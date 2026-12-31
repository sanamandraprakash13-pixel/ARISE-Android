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

/**
 * 5 biological Circadian Rhythm phases flowing sequentially from Wake Up to Sleep.
 */
enum class CircadianPhase(
    val displayName: String,
    val shortName: String,
    val windowHint: String,
    val colorHex: Long
) {
    WAKE_UP("Wake & Rise", "Wake", "0–2h after wake", 0xFFF59E0B),
    MORNING_PEAK("Peak Focus", "Peak", "2–6h after wake", 0xFF3B82F6),
    MIDDAY_DIP("Midday Reset", "Midday", "6–9h after wake", 0xFF10B981),
    AFTERNOON_WAVE("Second Wind", "Wave", "9–13h after wake", 0xFFEC4899),
    WIND_DOWN("Wind Down", "Wind Down", "Before sleep", 0xFF6366F1);

    val color: Color
        get() = Color(colorHex)

    companion object {
        fun fromName(name: String): CircadianPhase {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MORNING_PEAK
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
