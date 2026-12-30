package com.dayflow.timetable.domain

import androidx.compose.ui.graphics.Color
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.TaskCategory
import java.time.LocalDate

data class FibonacciBadge(
    val milestone: Int,
    val title: String,
    val tier: String,
    val colorHex: Long
) {
    val color: Color get() = Color(colorHex)
}

data class DayStreakInfo(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalCompletedDays: Int = 0,
    val currentBadge: FibonacciBadge? = null,
    val bestBadge: FibonacciBadge? = null,
    val nextBadge: FibonacciBadge = StreakEngine.FIBONACCI_BADGES.first(),
    val unlockedBadges: List<FibonacciBadge> = emptyList()
)

data class TaskStreakInfo(
    val taskKey: String,
    val displayTitle: String,
    val category: TaskCategory,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletions: Int,
    val currentBadge: FibonacciBadge?,
    val bestBadge: FibonacciBadge?,
    val nextBadge: FibonacciBadge,
    val unlockedBadges: List<FibonacciBadge>
)

data class StreakSummary(
    val dayStreak: DayStreakInfo = DayStreakInfo(),
    val taskStreaks: List<TaskStreakInfo> = emptyList()
) {
    fun streakForTask(task: ScheduleTask): TaskStreakInfo? {
        val key = task.normalizedKey()
        return taskStreaks.firstOrNull { it.taskKey == key }
    }
}

object StreakEngine {

    val FIBONACCI_BADGES: List<FibonacciBadge> = listOf(
        FibonacciBadge(1, "Spark", "Fib 1", 0xFFCD7F32),
        FibonacciBadge(2, "Momentum", "Fib 2", 0xFFD97706),
        FibonacciBadge(3, "Triad", "Fib 3", 0xFF94A3B8),
        FibonacciBadge(5, "High Five", "Fib 5", 0xFF10B981),
        FibonacciBadge(8, "Infinity Flow", "Fib 8", 0xFF14B8A6),
        FibonacciBadge(13, "Resilient", "Fib 13", 0xFF3B82F6),
        FibonacciBadge(21, "Habit Forged", "Fib 21", 0xFF6366F1),
        FibonacciBadge(34, "Unstoppable", "Fib 34", 0xFF8B5CF6),
        FibonacciBadge(55, "Mastery", "Fib 55", 0xFFEAB308),
        FibonacciBadge(89, "Luminary", "Fib 89", 0xFFF59E0B),
        FibonacciBadge(144, "Grandmaster", "Fib 144", 0xFFEC4899),
        FibonacciBadge(233, "Legend", "Fib 233", 0xFFEF4444),
        FibonacciBadge(377, "Transcendent", "Fib 377", 0xFF06B6D4)
    )

    fun badgeForStreak(streak: Int): FibonacciBadge? =
        FIBONACCI_BADGES.lastOrNull { streak >= it.milestone }

    fun nextBadgeForStreak(streak: Int): FibonacciBadge =
        FIBONACCI_BADGES.firstOrNull { it.milestone > streak } ?: FIBONACCI_BADGES.last()

    fun unlockedBadgesForStreak(streak: Int): List<FibonacciBadge> =
        FIBONACCI_BADGES.filter { streak >= it.milestone }

    /**
     * Computes both:
     * 1) Overall Day Streak (consecutive calendar days where all scheduled tasks were completed)
     * 2) Individual Task Streaks (for every unique task title separately, across consecutive days)
     */
    fun computeStreaks(
        allTasks: List<ScheduleTask>,
        today: LocalDate = LocalDate.now()
    ): StreakSummary {
        val dayStreak = computeDayStreak(allTasks, today)
        val taskStreaks = computePerTaskStreaks(allTasks, today)
        return StreakSummary(dayStreak = dayStreak, taskStreaks = taskStreaks)
    }

    private fun computeDayStreak(
        allTasks: List<ScheduleTask>,
        today: LocalDate
    ): DayStreakInfo {
        val tasksByDate = allTasks.groupBy { parseDateOrNull(it.dateIso) }
            .filterKeys { it != null }
            .mapKeys { it.key!! }

        // A day counts as completed if it has at least 1 scheduled task and ALL tasks on that day are completed
        val completedDates = tasksByDate
            .filterValues { list -> list.isNotEmpty() && list.all { it.isCompleted } }
            .keys
            .sorted()

        if (completedDates.isEmpty()) {
            return DayStreakInfo()
        }

        val currentStreak = computeConsecutiveStreakEndingNear(completedDates.toSet(), today)
        val bestStreak = computeLongestConsecutiveRun(completedDates)

        return DayStreakInfo(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalCompletedDays = completedDates.size,
            currentBadge = badgeForStreak(currentStreak),
            bestBadge = badgeForStreak(bestStreak),
            nextBadge = nextBadgeForStreak(currentStreak),
            unlockedBadges = unlockedBadgesForStreak(bestStreak)
        )
    }

    private fun computePerTaskStreaks(
        allTasks: List<ScheduleTask>,
        today: LocalDate
    ): List<TaskStreakInfo> {
        val groupedByTask = allTasks.groupBy { it.normalizedKey() }
            .filterKeys { it.isNotBlank() }

        return groupedByTask.map { (key, instances) ->
            val latest = instances.maxByOrNull { it.dateIso } ?: instances.first()
            val completedDates = instances
                .filter { it.isCompleted }
                .mapNotNull { parseDateOrNull(it.dateIso) }
                .distinct()
                .sorted()

            val current = computeConsecutiveStreakEndingNear(completedDates.toSet(), today)
            val best = computeLongestConsecutiveRun(completedDates)

            TaskStreakInfo(
                taskKey = key,
                displayTitle = latest.title.trim(),
                category = latest.category,
                currentStreak = current,
                bestStreak = best,
                totalCompletions = completedDates.size,
                currentBadge = badgeForStreak(current),
                bestBadge = badgeForStreak(best),
                nextBadge = nextBadgeForStreak(current),
                unlockedBadges = unlockedBadgesForStreak(best)
            )
        }.sortedWith(
            compareByDescending<TaskStreakInfo> { it.currentStreak }
                .thenByDescending { it.bestStreak }
                .thenByDescending { it.totalCompletions }
                .thenBy { it.displayTitle.lowercase() }
        )
    }

    private fun computeConsecutiveStreakEndingNear(
        completedDates: Set<LocalDate>,
        today: LocalDate
    ): Int {
        val anchor = when {
            today in completedDates -> today
            today.minusDays(1) in completedDates -> today.minusDays(1)
            else -> return 0
        }
        var count = 0
        var cursor = anchor
        while (cursor in completedDates) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    private fun computeLongestConsecutiveRun(sortedDistinctDates: List<LocalDate>): Int {
        if (sortedDistinctDates.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until sortedDistinctDates.size) {
            if (sortedDistinctDates[i] == sortedDistinctDates[i - 1].plusDays(1)) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }

    private fun parseDateOrNull(dateIso: String): LocalDate? = try {
        LocalDate.parse(dateIso)
    } catch (_: Exception) {
        null
    }
}
