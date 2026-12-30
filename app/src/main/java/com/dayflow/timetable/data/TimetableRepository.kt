package com.dayflow.timetable.data

import com.dayflow.timetable.data.dao.ActivityLogDao
import com.dayflow.timetable.data.dao.ScheduleTaskDao
import com.dayflow.timetable.data.dao.SleepSessionDao
import com.dayflow.timetable.data.dao.TemplateTaskDao
import com.dayflow.timetable.data.model.ActivityLog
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

    suspend fun saveTask(task: ScheduleTask): ScheduleTask {
        return if (task.id == 0L) {
            val newId = scheduleTaskDao.insert(task)
            task.copy(id = newId)
        } else {
            scheduleTaskDao.update(task)
            task
        }
    }

    suspend fun deleteTask(task: ScheduleTask) {
        scheduleTaskDao.delete(task)
    }

    suspend fun setTaskCompleted(taskId: Long, completed: Boolean) {
        val completedAt = if (completed) System.currentTimeMillis() else null
        scheduleTaskDao.updateCompletion(taskId, completed, completedAt)
    }

    // --- Ideal Schedule / All-Days Template ---

    fun observeTemplateTasks(): Flow<List<TemplateTask>> =
        templateTaskDao.observeTemplateTasks()

    suspend fun getTemplateTasks(): List<TemplateTask> =
        templateTaskDao.getTemplateTasks()

    suspend fun saveTemplateTask(task: TemplateTask): TemplateTask {
        return if (task.id == 0L) {
            val newId = templateTaskDao.insert(task)
            task.copy(id = newId)
        } else {
            templateTaskDao.update(task)
            task
        }
    }

    suspend fun deleteTemplateTask(task: TemplateTask) {
        templateTaskDao.delete(task)
    }

    suspend fun saveDayAsIdealTemplate(dateIso: String): Int {
        val dayTasks = scheduleTaskDao.getTasksForDate(dateIso)
        if (dayTasks.isEmpty()) return 0
        templateTaskDao.clearAll()
        val templates = dayTasks.map { task ->
            TemplateTask(
                title = task.title,
                notes = task.notes,
                startMinutes = task.startMinutes,
                endMinutes = task.endMinutes,
                categoryName = task.categoryName,
                reminderTypeName = task.reminderType.name
            )
        }
        templateTaskDao.insertAll(templates)
        return templates.size
    }

    /**
     * Applies Ideal Schedule template tasks to [dateIso], skipping tasks that already exist
     * on that date with the same title and start time.
     */
    suspend fun applyIdealTemplateToDate(dateIso: String): List<ScheduleTask> {
        val templates = templateTaskDao.getTemplateTasks()
        if (templates.isEmpty()) return emptyList()
        val existing = scheduleTaskDao.getTasksForDate(dateIso)
        val existingKeys = existing.map { "${it.normalizedKey()}|${it.startMinutes}" }.toSet()

        val toInsert = templates
            .map { it.toScheduleTask(dateIso) }
            .filter { "${it.normalizedKey()}|${it.startMinutes}" !in existingKeys }

        if (toInsert.isEmpty()) return emptyList()
        val ids = scheduleTaskDao.insertAll(toInsert)
        return toInsert.zip(ids) { task, id -> task.copy(id = id) }
    }

    suspend fun loadSampleIdealTemplate(): List<TemplateTask> {
        val samples = listOf(
            TemplateTask(
                title = "Morning Meditation & Gratitude",
                notes = "15 mins breathwork and setting daily intention.",
                startMinutes = 6 * 60 + 30,
                endMinutes = 6 * 60 + 50,
                categoryName = TaskCategory.SPIRITUALITY.name,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            TemplateTask(
                title = "Workout & Mobility",
                notes = "Strength or brisk cardio to energize the body.",
                startMinutes = 7 * 60,
                endMinutes = 7 * 60 + 45,
                categoryName = TaskCategory.HEALTH.name,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            TemplateTask(
                title = "Deep Career Focus Block",
                notes = "Tackle the single highest-leverage work deliverable.",
                startMinutes = 9 * 60,
                endMinutes = 11 * 60,
                categoryName = TaskCategory.CAREER.name,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            TemplateTask(
                title = "Skill & Reading Session",
                notes = "Study a core topic or read 15 pages.",
                startMinutes = 13 * 60 + 30,
                endMinutes = 14 * 60,
                categoryName = TaskCategory.KNOWLEDGE.name,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            TemplateTask(
                title = "Evening Family / Friend Check-In",
                notes = "Quality screen-free time with loved ones.",
                startMinutes = 19 * 60,
                endMinutes = 19 * 60 + 45,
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
                title = "Morning Meditation & Gratitude",
                notes = "15 mins breathwork and setting daily intention.",
                startMinutes = 6 * 60 + 30,
                endMinutes = 6 * 60 + 50,
                categoryName = TaskCategory.SPIRITUALITY.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Workout & Mobility",
                notes = "Strength or brisk cardio to energize the body.",
                startMinutes = 7 * 60,
                endMinutes = 7 * 60 + 45,
                categoryName = TaskCategory.HEALTH.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.ALARM_CLOCK.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Deep Career Focus Block",
                notes = "Tackle the single highest-leverage work deliverable.",
                startMinutes = 9 * 60,
                endMinutes = 11 * 60,
                categoryName = TaskCategory.CAREER.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Skill & Reading Session",
                notes = "Study a core topic or read 15 pages.",
                startMinutes = 13 * 60 + 30,
                endMinutes = 14 * 60,
                categoryName = TaskCategory.KNOWLEDGE.name,
                reminderEnabled = true,
                reminderTypeName = ReminderType.NOTIFICATION.name
            ),
            ScheduleTask(
                dateIso = dateIso,
                title = "Evening Family / Friend Check-In",
                notes = "Quality screen-free time with loved ones.",
                startMinutes = 19 * 60,
                endMinutes = 19 * 60 + 45,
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
