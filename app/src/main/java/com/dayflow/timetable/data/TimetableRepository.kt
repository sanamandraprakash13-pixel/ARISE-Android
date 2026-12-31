package com.dayflow.timetable.data

import com.dayflow.timetable.data.dao.ActivityLogDao
import com.dayflow.timetable.data.dao.ScheduleTaskDao
import com.dayflow.timetable.data.dao.SleepSessionDao
import com.dayflow.timetable.data.dao.TemplateTaskDao
import com.dayflow.timetable.data.model.ActivityLog
import com.dayflow.timetable.data.model.CircadianPhase
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.SleepSession
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.data.model.TemplateTask
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class TimetableRepository(
    private val scheduleTaskDao: ScheduleTaskDao,
    private val activityLogDao: ActivityLogDao,
    private val templateTaskDao: TemplateTaskDao,
    private val sleepSessionDao: SleepSessionDao
) {
    fun observeTasksForDate(dateIso: String): Flow<List<ScheduleTask>> =
        scheduleTaskDao.observeTasksForDate(dateIso)

    fun observeAllTasks(): Flow<List<ScheduleTask>> =
        scheduleTaskDao.observeAllTasks()

    suspend fun getTasksForDate(dateIso: String): List<ScheduleTask> =
        scheduleTaskDao.getTasksForDate(dateIso)

    suspend fun getTaskById(id: Long): ScheduleTask? =
        scheduleTaskDao.getTaskById(id)

    suspend fun getUpcomingTasksWithReminders(fromDateIso: String = LocalDate.now().toString()): List<ScheduleTask> =
        scheduleTaskDao.getUpcomingTasksWithReminders(fromDateIso)

    /**
     * Inserts or updates [task] and places it right after [afterTaskId] (or at index 0 right after
     * Wake Up when [afterTaskId] is null), then normalizes all orderIndex values for that day.
     */
    suspend fun saveTaskInChain(task: ScheduleTask, afterTaskId: Long?): ScheduleTask {
        val currentList = scheduleTaskDao.getTasksForDate(task.dateIso).toMutableList()
        val savedTask = if (task.id == 0L) {
            val newId = scheduleTaskDao.insert(task)
            task.copy(id = newId)
        } else {
            currentList.removeAll { it.id == task.id }
            task
        }

        val insertIndex = if (afterTaskId == null) {
            0
        } else {
            val predIdx = currentList.indexOfFirst { it.id == afterTaskId }
            if (predIdx >= 0) predIdx + 1 else currentList.size
        }

        currentList.add(insertIndex.coerceIn(0, currentList.size), savedTask)
        val reindexed = currentList.mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        scheduleTaskDao.updateAll(reindexed)
        return reindexed.first { it.id == savedTask.id }
    }

    suspend fun moveTaskInChain(dateIso: String, taskId: Long, delta: Int) {
        val list = scheduleTaskDao.getTasksForDate(dateIso).toMutableList()
        val idx = list.indexOfFirst { it.id == taskId }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return
        val item = list.removeAt(idx)
        list.add(target, item)
        val reindexed = list.mapIndexed { i, t -> t.copy(orderIndex = i) }
        scheduleTaskDao.updateAll(reindexed)
    }

    suspend fun deleteTask(task: ScheduleTask) {
        scheduleTaskDao.delete(task)
        val remaining = scheduleTaskDao.getTasksForDate(task.dateIso)
        if (remaining.isNotEmpty()) {
            scheduleTaskDao.updateAll(remaining.mapIndexed { i, t -> t.copy(orderIndex = i) })
        }
    }

    suspend fun setTaskCompleted(taskId: Long, completed: Boolean) {
        val completedAt = if (completed) System.currentTimeMillis() else null
        scheduleTaskDao.updateCompletion(taskId, completed, completedAt)
    }

    // --- Ideal Circadian Flow / All-Days Template ---

    fun observeTemplateTasks(): Flow<List<TemplateTask>> =
        templateTaskDao.observeTemplateTasks()

    suspend fun getTemplateTasks(): List<TemplateTask> =
        templateTaskDao.getTemplateTasks()

    suspend fun saveTemplateTaskInChain(task: TemplateTask, afterTaskId: Long?): TemplateTask {
        val currentList = templateTaskDao.getTemplateTasks().toMutableList()
        val savedTask = if (task.id == 0L) {
            val newId = templateTaskDao.insert(task)
            task.copy(id = newId)
        } else {
            currentList.removeAll { it.id == task.id }
            task
        }

        val insertIndex = if (afterTaskId == null) {
            0
        } else {
            val predIdx = currentList.indexOfFirst { it.id == afterTaskId }
            if (predIdx >= 0) predIdx + 1 else currentList.size
        }

        currentList.add(insertIndex.coerceIn(0, currentList.size), savedTask)
        val reindexed = currentList.mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        templateTaskDao.updateAll(reindexed)
        return reindexed.first { it.id == savedTask.id }
    }

    suspend fun moveTemplateTaskInChain(taskId: Long, delta: Int) {
        val list = templateTaskDao.getTemplateTasks().toMutableList()
        val idx = list.indexOfFirst { it.id == taskId }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return
        val item = list.removeAt(idx)
        list.add(target, item)
        templateTaskDao.updateAll(list.mapIndexed { i, t -> t.copy(orderIndex = i) })
    }

    suspend fun deleteTemplateTask(task: TemplateTask) {
        templateTaskDao.delete(task)
        val remaining = templateTaskDao.getTemplateTasks()
        if (remaining.isNotEmpty()) {
            templateTaskDao.updateAll(remaining.mapIndexed { i, t -> t.copy(orderIndex = i) })
        }
    }

    suspend fun saveDayAsIdealTemplate(dateIso: String): Int {
        val dayTasks = scheduleTaskDao.getTasksForDate(dateIso)
        if (dayTasks.isEmpty()) return 0
        templateTaskDao.clearAll()
        val templates = dayTasks.mapIndexed { index, task ->
            TemplateTask(
                title = task.title,
                notes = task.notes,
                orderIndex = index,
                durationMinutes = task.durationMinutes,
                circadianPhaseName = task.circadianPhaseName,
                categoryName = task.categoryName,
                reminderTypeName = task.reminderType.name
            )
        }
        templateTaskDao.insertAll(templates)
        return templates.size
    }

    suspend fun applyIdealTemplateToDate(dateIso: String): List<ScheduleTask> {
        val templates = templateTaskDao.getTemplateTasks()
        if (templates.isEmpty()) return emptyList()
        val existing = scheduleTaskDao.getTasksForDate(dateIso)
        val existingKeys = existing.map { it.normalizedKey() }.toSet()

        var nextIndex = existing.size
        val toInsert = templates
            .filter { it.title.trim().lowercase() !in existingKeys }
            .map { template -> template.toScheduleTask(dateIso, nextIndex++) }

        if (toInsert.isEmpty()) return emptyList()
        val ids = scheduleTaskDao.insertAll(toInsert)
        return toInsert.zip(ids) { task, id -> task.copy(id = id) }
    }

    suspend fun loadSampleIdealTemplate(): List<TemplateTask> {
        val samples = listOf(
            TemplateTask(
                title = "Morning Sunlight & Hydration",
                notes = "Step outside for natural light and drink 500ml water to anchor your circadian clock.",
                orderIndex = 0,
                durationMinutes = 15,
                circadianPhaseName = CircadianPhase.WAKE_UP.name,
                categoryName = TaskCategory.HEALTH.name,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            TemplateTask(
                title = "Mindful Breathing & Daily Intention",
                notes = "15 mins breathwork, stillness, and setting your top 3 priorities.",
                orderIndex = 1,
                durationMinutes = 15,
                circadianPhaseName = CircadianPhase.WAKE_UP.name,
                categoryName = TaskCategory.SPIRITUALITY.name,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            TemplateTask(
                title = "Deep Career Focus Block",
                notes = "Peak cortisol & alertness window — tackle your highest-leverage work.",
                orderIndex = 2,
                durationMinutes = 90,
                circadianPhaseName = CircadianPhase.MORNING_PEAK.name,
                categoryName = TaskCategory.CAREER.name,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            TemplateTask(
                title = "Skill & Reading Session",
                notes = "Study a core topic or read 15 pages while focus is sharp.",
                orderIndex = 3,
                durationMinutes = 30,
                circadianPhaseName = CircadianPhase.MORNING_PEAK.name,
                categoryName = TaskCategory.KNOWLEDGE.name,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            TemplateTask(
                title = "Midday Walk & Recharge",
                notes = "Step away from screens during the natural circadian dip.",
                orderIndex = 4,
                durationMinutes = 25,
                circadianPhaseName = CircadianPhase.MIDDAY_DIP.name,
                categoryName = TaskCategory.LIFESTYLE.name,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            TemplateTask(
                title = "Strength & Mobility Workout",
                notes = "Peak afternoon body temperature & physical coordination window.",
                orderIndex = 5,
                durationMinutes = 45,
                circadianPhaseName = CircadianPhase.AFTERNOON_WAVE.name,
                categoryName = TaskCategory.HEALTH.name,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            TemplateTask(
                title = "Family Check-In & Evening Wind-Down",
                notes = "Dim screens, connect with loved ones, and prepare for restful sleep.",
                orderIndex = 6,
                durationMinutes = 30,
                circadianPhaseName = CircadianPhase.WIND_DOWN.name,
                categoryName = TaskCategory.RELATIONSHIP.name,
                reminderTypeName = ReminderType.NOTIFICATION.name
            )
        )
        val ids = templateTaskDao.insertAll(samples)
        return samples.zip(ids) { t, id -> t.copy(id = id) }
    }

    suspend fun loadSampleDay(dateIso: String): List<ScheduleTask> {
        val templates = templateTaskDao.getTemplateTasks()
        if (templates.isNotEmpty()) {
            return applyIdealTemplateToDate(dateIso)
        }
        val samples = listOf(
            ScheduleTask(
                dateIso = dateIso,
                title = "Morning Sunlight & Hydration",
                notes = "Step outside for natural light and drink 500ml water to anchor your circadian clock.",
                orderIndex = 0,
                durationMinutes = 15,
                circadianPhaseName = CircadianPhase.WAKE_UP.name,
                categoryName = TaskCategory.HEALTH.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Mindful Breathing & Daily Intention",
                notes = "15 mins breathwork, stillness, and setting your top 3 priorities.",
                orderIndex = 1,
                durationMinutes = 15,
                circadianPhaseName = CircadianPhase.WAKE_UP.name,
                categoryName = TaskCategory.SPIRITUALITY.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Deep Career Focus Block",
                notes = "Peak cognitive window — tackle your single highest-leverage work.",
                orderIndex = 2,
                durationMinutes = 90,
                circadianPhaseName = CircadianPhase.MORNING_PEAK.name,
                categoryName = TaskCategory.CAREER.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Midday Walk & Screen-Free Reset",
                notes = "Recharge naturally during the midday circadian dip.",
                orderIndex = 3,
                durationMinutes = 25,
                circadianPhaseName = CircadianPhase.MIDDAY_DIP.name,
                categoryName = TaskCategory.LIFESTYLE.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Strength & Mobility Workout",
                notes = "Afternoon second-wind peak physical performance window.",
                orderIndex = 4,
                durationMinutes = 45,
                circadianPhaseName = CircadianPhase.AFTERNOON_WAVE.name,
                categoryName = TaskCategory.HEALTH.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Family Check-In & Evening Wind-Down",
                notes = "Dim lights, connect with loved ones, and transition smoothly toward sleep.",
                orderIndex = 5,
                durationMinutes = 30,
                circadianPhaseName = CircadianPhase.WIND_DOWN.name,
                categoryName = TaskCategory.RELATIONSHIP.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.NOTIFICATION.name
            )
        )
        val ids = scheduleTaskDao.insertAll(samples)
        return samples.zip(ids) { task, id -> task.copy(id = id) }
    }

    // --- Activity Logs ---

    fun observeLogsForDate(dateIso: String): Flow<List<ActivityLog>> =
        activityLogDao.observeLogsForDate(dateIso)

    suspend fun getLogsForDate(dateIso: String): List<ActivityLog> =
        activityLogDao.getLogsForDate(dateIso)

    suspend fun saveActivityLog(log: ActivityLog): ActivityLog {
        return if (log.id == 0L) {
            val newId = activityLogDao.insert(log)
            log.copy(id = newId)
        } else {
            activityLogDao.update(log)
            log
        }
    }

    suspend fun deleteActivityLog(log: ActivityLog) {
        activityLogDao.delete(log)
    }

    // --- Sleep Schedule & Live Sleep Tracking ---

    fun observeActiveSleepSession(): Flow<SleepSession?> =
        sleepSessionDao.observeActiveSession()

    fun observeRecentSleepSessions(limit: Int = 14): Flow<List<SleepSession>> =
        sleepSessionDao.observeCompletedSessions(limit)

    suspend fun startSleepSession(
        targetBedtimeMinutes: Int,
        targetWakeMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): SleepSession {
        val existing = sleepSessionDao.getActiveSession()
        if (existing != null) return existing
        val session = SleepSession(
            dateIso = LocalDate.now().toString(),
            targetBedtimeMinutes = targetBedtimeMinutes,
            targetWakeMinutes = targetWakeMinutes,
            sleepStartMillis = nowMillis,
            wakeEndMillis = null
        )
        val id = sleepSessionDao.insert(session)
        return session.copy(id = id)
    }

    suspend fun wakeUpFromActiveSleep(nowMillis: Long = System.currentTimeMillis()): SleepSession? {
        val active = sleepSessionDao.getActiveSession() ?: return null
        val completed = active.copy(wakeEndMillis = nowMillis)
        sleepSessionDao.update(completed)
        return completed
    }

    suspend fun deleteSleepSession(session: SleepSession) {
        sleepSessionDao.delete(session)
    }
}
