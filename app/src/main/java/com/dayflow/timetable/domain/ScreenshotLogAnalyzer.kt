package com.dayflow.timetable.domain

import com.dayflow.timetable.data.model.EnergyImpact
import com.dayflow.timetable.data.model.TaskCategory
import java.time.LocalTime
import java.util.Locale

data class ExtractedScreenshotLog(
    val title: String,
    val category: TaskCategory,
    val durationMinutes: Int,
    val loggedAtMinutes: Int,
    val energyImpact: EnergyImpact,
    val notes: String,
    val summaryChip: String
)

/**
 * On-device AI heuristic analyzer that extracts structured activity log fields
 * (title, 7-aspect category, duration, timestamp, energy impact, and summary notes)
 * from OCR text recognized in a user's screenshot.
 */
object ScreenshotLogAnalyzer {

    private data class AspectRule(
        val category: TaskCategory,
        val keywords: List<String>,
        val defaultTitle: String,
        val defaultEnergy: EnergyImpact
    )

    private val aspectRules = listOf(
        AspectRule(
            category = TaskCategory.HEALTH,
            keywords = listOf(
                "strava", "workout", "run", "running", "walk", "steps", "kcal", "calories",
                "bpm", "heart rate", "cycling", "swim", "gym", "yoga", "fitbit", "garmin",
                "google fit", "apple health", "distance", "pace", "km", "miles", "sleep"
            ),
            defaultTitle = "Workout / Health Activity",
            defaultEnergy = EnergyImpact.ENERGIZING
        ),
        AspectRule(
            category = TaskCategory.KNOWLEDGE,
            keywords = listOf(
                "coursera", "udemy", "khan", "kindle", "audible", "duolingo", "wikipedia",
                "lecture", "course", "chapter", "lesson", "quiz", "book", "podcast",
                "youtube", "tutorial", "study", "article", "medium", "reading", "pages"
            ),
            defaultTitle = "Learning & Reading Session",
            defaultEnergy = EnergyImpact.ENERGIZING
        ),
        AspectRule(
            category = TaskCategory.CAREER,
            keywords = listOf(
                "zoom", "google meet", "teams", "slack", "jira", "github", "pull request",
                "commit", "sprint", "standup", "meeting", "interview", "linkedin", "notion",
                "docs", "slides", "spreadsheet", "client", "project", "deploy", "code"
            ),
            defaultTitle = "Work / Career Session",
            defaultEnergy = EnergyImpact.NEUTRAL
        ),
        AspectRule(
            category = TaskCategory.WEALTH,
            keywords = listOf(
                "upi", "paid", "payment", "rupees", "inr", "usd", "bank", "invoice",
                "portfolio", "stocks", "nifty", "sensex", "sip", "mutual fund", "zerodha",
                "groww", "budget", "expense", "savings", "transaction", "credited", "debited"
            ),
            defaultTitle = "Finance & Wealth Check",
            defaultEnergy = EnergyImpact.NEUTRAL
        ),
        AspectRule(
            category = TaskCategory.RELATIONSHIP,
            keywords = listOf(
                "whatsapp", "call duration", "voice call", "video call", "facetime",
                "incoming call", "outgoing call", "family", "mom", "dad", "dinner",
                "birthday", "lunch with", "coffee with", "chat", "messages"
            ),
            defaultTitle = "Catch-Up With Loved Ones",
            defaultEnergy = EnergyImpact.ENERGIZING
        ),
        AspectRule(
            category = TaskCategory.SPIRITUALITY,
            keywords = listOf(
                "headspace", "calm", "meditation", "meditate", "mindfulness", "breathing",
                "breathwork", "prayer", "gratitude", "journal", "mantra", "zen", "insight timer",
                "sadhguru", "bhagavad", "scripture", "reflection"
            ),
            defaultTitle = "Mindfulness & Reflection",
            defaultEnergy = EnergyImpact.ENERGIZING
        ),
        AspectRule(
            category = TaskCategory.LIFESTYLE,
            keywords = listOf(
                "spotify", "netflix", "recipe", "cooking", "travel", "flight", "hotel",
                "movie", "music", "shopping", "order delivered", "swiggy", "zomato",
                "uber", "cleaning", "declutter", "hobby", "art", "photography"
            ),
            defaultTitle = "Lifestyle Activity",
            defaultEnergy = EnergyImpact.ENERGIZING
        )
    )

    private val durationHoursMinsRegex = Regex("""(\d{1,2})\s*(?:h|hr|hrs|hour|hours)\s*(\d{1,2})?\s*(?:m|min|mins|minute|minutes)?""", RegexOption.IGNORE_CASE)
    private val durationMinsOnlyRegex = Regex("""(\d{1,3})\s*(?:m|min|mins|minute|minutes)\b""", RegexOption.IGNORE_CASE)
    private val timerHmsRegex = Regex("""\b(\d{1,2}):(\d{2}):(\d{2})\b""")
    private val time12HourRegex = Regex("""\b(1[0-2]|0?[1-9]):([0-5]\d)\s*(AM|PM)\b""", RegexOption.IGNORE_CASE)
    private val time24HourRegex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")

    fun analyze(
        rawText: String,
        fallbackNowMinutes: Int = LocalTime.now().let { it.hour * 60 + it.minute }
    ): ExtractedScreenshotLog {
        val cleanedLines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.length >= 2 }

        val lowerAll = rawText.lowercase(Locale.US)

        // 1. Detect best matching Life Aspect
        val scoredRules = aspectRules.map { rule ->
            val hits = rule.keywords.count { kw -> lowerAll.contains(kw) }
            rule to hits
        }.sortedByDescending { it.second }

        val topRule = scoredRules.firstOrNull { it.second > 0 }?.first
        val category = topRule?.category ?: TaskCategory.LIFESTYLE

        // 2. Extract Duration
        val durationMinutes = extractDurationMinutes(rawText) ?: 20

        // 3. Extract Timestamp (12h AM/PM preferred, fallback 24h, fallback now)
        val loggedAtMinutes = extractTimeMinutes(rawText) ?: fallbackNowMinutes

        // 4. Infer Smart Title
        val title = inferTitle(cleanedLines, lowerAll, topRule)

        // 5. Infer Energy Impact
        val energyImpact = inferEnergyImpact(lowerAll, topRule)

        // 6. Build concise AI-extracted Notes
        val metrics = extractHighlights(cleanedLines)
        val notes = buildString {
            append("AI extracted from screenshot")
            if (metrics.isNotEmpty()) {
                append(": ")
                append(metrics.joinToString(" • "))
            }
        }

        val summaryChip = "${category.displayName} • ${durationMinutes}m"

        return ExtractedScreenshotLog(
            title = title,
            category = category,
            durationMinutes = durationMinutes,
            loggedAtMinutes = loggedAtMinutes,
            energyImpact = energyImpact,
            notes = notes,
            summaryChip = summaryChip
        )
    }

    internal fun extractDurationMinutes(text: String): Int? {
        // Check HH:MM:SS timer first (e.g., 00:42:18 on Strava/Zoom)
        timerHmsRegex.find(text)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: 0
            val min = m.groupValues[2].toIntOrNull() ?: 0
            val total = h * 60 + min
            if (total in 1..720) return total
        }

        // Check "1h 25m" or "2 hrs"
        durationHoursMinsRegex.find(text)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: 0
            val min = m.groupValues[2].toIntOrNull() ?: 0
            val total = h * 60 + min
            if (total in 5..720) return total
        }

        // Check "45 min" / "30m"
        durationMinsOnlyRegex.find(text)?.let { m ->
            val min = m.groupValues[1].toIntOrNull() ?: 0
            if (min in 1..720) return min
        }

        return null
    }

    internal fun extractTimeMinutes(text: String): Int? {
        time12HourRegex.find(text)?.let { m ->
            val hour12 = m.groupValues[1].toIntOrNull() ?: return@let
            val minute = m.groupValues[2].toIntOrNull() ?: return@let
            val isPm = m.groupValues[3].equals("PM", ignoreCase = true)
            val hour24 = when {
                hour12 == 12 && !isPm -> 0
                hour12 == 12 && isPm -> 12
                isPm -> hour12 + 12
                else -> hour12
            }
            return (hour24 * 60 + minute).coerceIn(0, 23 * 60 + 59)
        }

        // Avoid matching HH:MM:SS timer substrings as clock time
        val withoutTimers = timerHmsRegex.replace(text, " ")
        time24HourRegex.find(withoutTimers)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: return@let
            val min = m.groupValues[2].toIntOrNull() ?: return@let
            return (h * 60 + min).coerceIn(0, 23 * 60 + 59)
        }

        return null
    }

    private fun inferTitle(
        lines: List<String>,
        lowerAll: String,
        topRule: AspectRule?
    ): String {
        // Look for a clean, descriptive heading line (not just a clock time, battery %, or tiny token)
        val candidateLine = lines.firstOrNull { line ->
            val trimmed = line.trim()
            trimmed.length in 5..52 &&
                !trimmed.matches(Regex("""^[\d:.\s%APMapm/\-+₹$]+$""")) &&
                !trimmed.equals("back", ignoreCase = true) &&
                !trimmed.equals("share", ignoreCase = true) &&
                !trimmed.equals("done", ignoreCase = true)
        }

        if (candidateLine != null) {
            return candidateLine
        }

        return when {
            lowerAll.contains("run") || lowerAll.contains("strava") -> "Outdoor Run"
            lowerAll.contains("walk") || lowerAll.contains("steps") -> "Brisk Walk"
            lowerAll.contains("meditat") -> "Guided Meditation"
            lowerAll.contains("zoom") || lowerAll.contains("meet") -> "Video Call / Meeting"
            topRule != null -> topRule.defaultTitle
            else -> "Logged Activity From Screenshot"
        }
    }

    private fun inferEnergyImpact(lowerAll: String, topRule: AspectRule?): EnergyImpact {
        val drainingCues = listOf("overtime", "stress", "urgent", "bug", "error", "overdue", "bill due", "traffic", "delayed")
        if (drainingCues.any { lowerAll.contains(it) }) {
            return EnergyImpact.DRAINING
        }
        return topRule?.defaultEnergy ?: EnergyImpact.NEUTRAL
    }

    private fun extractHighlights(lines: List<String>): List<String> {
        return lines
            .filter { line ->
                line.length in 4..60 && !line.matches(Regex("""^\d{1,2}:\d{2}$"""))
            }
            .distinct()
            .take(3)
    }
}
