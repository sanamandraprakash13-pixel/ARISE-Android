package com.dayflow.timetable.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dayflow.timetable.DayFlowApplication
import com.dayflow.timetable.data.SleepScheduleConfig
import com.dayflow.timetable.data.model.ActivityLog
import com.dayflow.timetable.data.model.EnergyImpact
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.SleepSession
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.data.model.TemplateTask
import com.dayflow.timetable.domain.ActivitySuggestion
import com.dayflow.timetable.domain.StreakEngine
import com.dayflow.timetable.domain.StreakSummary
import com.dayflow.timetable.domain.SuggestionEngine
import com.dayflow.timetable.notifications.AlarmClockActivity
import com.dayflow.timetable.notifications.NotificationHelper
import com.dayflow.timetable.notifications.TaskAlarmScheduler
import com.dayflow.timetable.widget.TimetableWidgetProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class TimetableUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val nowMinutes: Int = LocalTime.now().let { it.hour * 60 + it.minute },
    val nowMillis: Long = System.currentTimeMillis(),
    val tasks: List<ScheduleTask> = emptyList(),
    val templateTasks: List<TemplateTask> = emptyList(),
    val activityLogs: List<ActivityLog> = emptyList(),
    val suggestions: List<ActivitySuggestion> = emptyList(),
    val selectedSuggestionCategories: Set<TaskCategory> = emptySet(),
    val streakSummary: StreakSummary = StreakSummary(),
    val sleepConfig: SleepScheduleConfig = SleepScheduleConfig(),
    val activeSleepSession: SleepSession? = null,
    val recentSleepSessions: List<SleepSession> = emptyList()
) {
    val isToday: Boolean get() = selectedDate == LocalDate.now()
    val completedCount: Int get() = tasks.count { it.isCompleted }
    val totalCount: Int get() = tasks.size
    val progressFraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    val currentTask: ScheduleTask?
        get() = if (!isToday) null else tasks.firstOrNull {
            !it.isCompleted && nowMinutes in it.startMinutes until it.endMinutes
        }

    val nextTask: ScheduleTask?
        get() = if (!isToday) {
            tasks.firstOrNull { !it.isCompleted }
        } else {
            tasks.firstOrNull { !it.isCompleted && it.startMinutes > nowMinutes }
        }

    val totalLoggedMinutes: Int get() = activityLogs.sumOf { it.durationMinutes }
}

private data class CoreScheduleInputs(
    val date: LocalDate,
    val nowMin: Int,
    val tasks: List<ScheduleTask>,
    val logs: List<ActivityLog>,
    val seed: Int
)

private data class SleepInputs(
    val config: SleepScheduleConfig,
    val active: SleepSession?,
    val recent: List<SleepSession>,
    val nowMillis: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
class TimetableViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val app = application as DayFlowApplication
    private val repository = app.repository
    private val sleepPreferences = app.sleepPreferences

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val nowMinutesFlow = MutableStateFlow(currentMinutesOfDay())
    private val nowMillisFlow = MutableStateFlow(System.currentTimeMillis())
    private val suggestionSeedFlow = MutableStateFlow(0)
    private val selectedSuggestionCategoriesFlow = MutableStateFlow<Set<TaskCategory>>(emptySet())

    private val tasksFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeTasksForDate(date.toString())
    }

    private val logsFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeLogsForDate(date.toString())
    }

    private val allTasksFlow = repository.observeAllTasks()
    private val templateTasksFlow = repository.observeTemplateTasks()

    private val sleepInputsFlow = combine(
        sleepPreferences.config,
        repository.observeActiveSleepSession(),
        repository.observeRecentSleepSessions(),
        nowMillisFlow
    ) { config, active, recent, nowMs ->
        SleepInputs(config, active, recent, nowMs)
    }

    private val coreInputsFlow = combine(
        selectedDateFlow,
        nowMinutesFlow,
        tasksFlow,
        logsFlow,
        suggestionSeedFlow
    ) { date, nowMin, tasks, logs, seed ->
        CoreScheduleInputs(date, nowMin, tasks, logs, seed)
    }

    val uiState: StateFlow<TimetableUiState> = combine(
        coreInputsFlow,
        templateTasksFlow,
        allTasksFlow,
        selectedSuggestionCategoriesFlow,
        sleepInputsFlow
    ) { core, templates, allTasks, selectedCategories, sleep ->
        val suggestions = SuggestionEngine.suggestActivities(
            scheduledTasks = core.tasks,
            activityLogs = core.logs,
            nowMinutes = if (core.date == LocalDate.now()) core.nowMin else 9 * 60,
            refreshSeed = core.seed,
            selectedCategories = selectedCategories,
            count = 3
        )
        val streakSummary = StreakEngine.computeStreaks(
            allTasks = allTasks,
            today = LocalDate.now()
        )
        TimetableUiState(
            selectedDate = core.date,
            nowMinutes = core.nowMin,
            nowMillis = sleep.nowMillis,
            tasks = core.tasks,
            templateTasks = templates,
            activityLogs = core.logs,
            suggestions = suggestions,
            selectedSuggestionCategories = selectedCategories,
            streakSummary = streakSummary,
            sleepConfig = sleep.config,
            activeSleepSession = sleep.active,
            recentSleepSessions = sleep.recent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TimetableUiState()
    )

    init {
        viewModelScope.launch {
            while (true) {
                nowMinutesFlow.value = currentMinutesOfDay()
                nowMillisFlow.value = System.currentTimeMillis()
                delay(30_000L)
            }
        }
    }

    fun selectPreviousDay() {
        selectedDateFlow.value = selectedDateFlow.value.minusDays(1)
    }

    fun selectNextDay() {
        selectedDateFlow.value = selectedDateFlow.value.plusDays(1)
    }

    fun selectToday() {
        selectedDateFlow.value = LocalDate.now()
    }

    fun refreshSuggestions() {
        suggestionSeedFlow.value += 1
    }

    fun toggleSuggestionCategory(category: TaskCategory) {
        val current = selectedSuggestionCategoriesFlow.value
        selectedSuggestionCategoriesFlow.value = if (category in current) {
            current - category
        } else {
            current + category
        }
    }

    fun selectAllSuggestionCategories() {
        selectedSuggestionCategoriesFlow.value = emptySet()
    }

    // --- Sleep Schedule & Tracker ---

    fun updateSleepSchedule(bedtimeMinutes: Int, wakeMinutes: Int) {
        sleepPreferences.updateSchedule(bedtimeMinutes, wakeMinutes)
        TimetableWidgetProvider.requestWidgetUpdate(appContext)
    }

    fun startSleep(onStarted: (SleepSession) -> Unit = {}) {
        viewModelScope.launch {
            val cfg = sleepPreferences.config.value
            val session = repository.startSleepSession(
                targetBedtimeMinutes = cfg.bedtimeMinutes,
                targetWakeMinutes = cfg.wakeMinutes
            )
            nowMillisFlow.value = System.currentTimeMillis()
            TimetableWidgetProvider.requestWidgetUpdate(appContext)
            onStarted(session)
        }
    }

    fun wakeUp(onCompleted: (SleepSession?) -> Unit = {}) {
        viewModelScope.launch {
            val completed = repository.wakeUpFromActiveSleep()
            nowMillisFlow.value = System.currentTimeMillis()
            TimetableWidgetProvider.requestWidgetUpdate(appContext)
            onCompleted(completed)
        }
    }

    fun deleteSleepSession(session: SleepSession) {
        viewModelScope.launch {
            repository.deleteSleepSession(session)
        }
    }

    // --- Schedule Tasks ---

    fun saveTask(
        existingId: Long = 0L,
        title: String,
        notes: String,
        startMinutes: Int,
        endMinutes: Int,
        category: TaskCategory,
        reminderType: ReminderType,
        isCompleted: Boolean = false
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safeStart = startMinutes.coerceIn(0, 23 * 60 + 45)
        val safeEnd = endMinutes.coerceAtLeast(safeStart + 5).coerceAtMost(24 * 60)

        viewModelScope.launch {
            val saved = repository.saveTask(
                ScheduleTask(
                    id = existingId,
                    dateIso = selectedDateFlow.value.toString(),
                    title = cleanTitle,
                    notes = notes.trim(),
                    startMinutes = safeStart,
                    endMinutes = safeEnd,
                    categoryName = category.name,
                    isCompleted = isCompleted,
                    reminderEnabled = reminderType != ReminderType.NONE,
                    reminderTypeName = reminderType.name
                )
            )
            if (saved.reminderType != ReminderType.NONE && !saved.isCompleted) {
                TaskAlarmScheduler.scheduleTask(appContext, saved)
            } else {
                TaskAlarmScheduler.cancelTask(appContext, saved.id)
            }
            TimetableWidgetProvider.requestWidgetUpdate(appContext)
        }
    }

    fun toggleTaskCompleted(task: ScheduleTask) {
        viewModelScope.launch {
            val nowDone = !task.isCompleted
            repository.setTaskCompleted(task.id, nowDone)
            if (nowDone) {
                TaskAlarmScheduler.cancelTask(appContext, task.id)
                NotificationHelper.cancelNotification(appContext, task.id)
            } else if (task.reminderType != ReminderType.NONE) {
                TaskAlarmScheduler.scheduleTask(appContext, task.copy(isCompleted = false))
            }
            TimetableWidgetProvider.requestWidgetUpdate(appContext)
        }
    }

    fun deleteTask(task: ScheduleTask) {
        viewModelScope.launch {
            repository.deleteTask(task)
            TaskAlarmScheduler.cancelTask(appContext, task.id)
            NotificationHelper.cancelNotification(appContext, task.id)
            TimetableWidgetProvider.requestWidgetUpdate(appContext)
        }
    }

    fun loadSampleDay() {
        viewModelScope.launch {
            val inserted = repository.loadSampleDay(selectedDateFlow.value.toString())
            inserted.forEach { task ->
                TaskAlarmScheduler.scheduleTask(appContext, task)
            }
            TimetableWidgetProvider.requestWidgetUpdate(appContext)
        }
    }

    // --- Ideal Schedule / All-Days Template ---

    fun saveTemplateTask(
        existingId: Long = 0L,
        title: String,
        notes: String,
        startMinutes: Int,
        endMinutes: Int,
        category: TaskCategory,
        reminderType: ReminderType
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safeStart = startMinutes.coerceIn(0, 23 * 60 + 45)
        val safeEnd = endMinutes.coerceAtLeast(safeStart + 5).coerceAtMost(24 * 60)

        viewModelScope.launch {
            repository.saveTemplateTask(
                TemplateTask(
                    id = existingId,
                    title = cleanTitle,
                    notes = notes.trim(),
                    startMinutes = safeStart,
                    endMinutes = safeEnd,
                    categoryName = category.name,
                    reminderTypeName = reminderType.name
                )
            )
        }
    }

    fun deleteTemplateTask(task: TemplateTask) {
        viewModelScope.launch {
            repository.deleteTemplateTask(task)
        }
    }

    fun saveSelectedDayAsIdealTemplate(onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.saveDayAsIdealTemplate(selectedDateFlow.value.toString())
            onComplete(count)
        }
    }

    fun applyIdealTemplateToSelectedDay(onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val added = repository.applyIdealTemplateToDate(selectedDateFlow.value.toString())
            added.forEach { task ->
                TaskAlarmScheduler.scheduleTask(appContext, task)
            }
            TimetableWidgetProvider.requestWidgetUpdate(appContext)
            onComplete(added.size)
        }
    }

    fun loadSampleIdealTemplate() {
        viewModelScope.launch {
            repository.loadSampleIdealTemplate()
        }
    }

    fun previewReminder(task: ScheduleTask) {
        if (task.reminderType == ReminderType.ALARM_CLOCK) {
            val intent = Intent(appContext, AlarmClockActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(AlarmClockActivity.EXTRA_TASK_ID, task.id)
                putExtra(AlarmClockActivity.EXTRA_TASK_TITLE, task.title)
                putExtra(AlarmClockActivity.EXTRA_TASK_TIME, task.formattedTimeRange())
                putExtra(AlarmClockActivity.EXTRA_TASK_CATEGORY, task.category.name)
            }
            appContext.startActivity(intent)
        } else {
            NotificationHelper.showTaskReminder(appContext, task, isSnoozed = false)
        }
    }

    // --- Activity Logs ---

    fun saveActivityLog(
        existingId: Long = 0L,
        title: String,
        category: TaskCategory,
        durationMinutes: Int,
        loggedAtMinutes: Int,
        energyImpact: EnergyImpact,
        notes: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            repository.saveActivityLog(
                ActivityLog(
                    id = existingId,
                    dateIso = selectedDateFlow.value.toString(),
                    title = cleanTitle,
                    categoryName = category.name,
                    durationMinutes = durationMinutes.coerceIn(1, 720),
                    loggedAtMinutes = loggedAtMinutes.coerceIn(0, 23 * 60 + 59),
                    energyImpactName = energyImpact.name,
                    notes = notes.trim()
                )
            )
        }
    }

    fun deleteActivityLog(log: ActivityLog) {
        viewModelScope.launch {
            repository.deleteActivityLog(log)
        }
    }

    fun addSuggestionToSchedule(suggestion: ActivitySuggestion) {
        saveTask(
            title = suggestion.title,
            notes = suggestion.description,
            startMinutes = suggestion.suggestedStartMinutes,
            endMinutes = suggestion.suggestedEndMinutes,
            category = suggestion.category,
            reminderType = ReminderType.NOTIFICATION
        )
    }

    fun logSuggestionAsDone(suggestion: ActivitySuggestion) {
        saveActivityLog(
            title = suggestion.title,
            category = suggestion.category,
            durationMinutes = suggestion.durationMinutes,
            loggedAtMinutes = currentMinutesOfDay(),
            energyImpact = EnergyImpact.ENERGIZING,
            notes = suggestion.description
        )
    }

    private fun currentMinutesOfDay(): Int {
        val now = LocalTime.now()
        return now.hour * 60 + now.minute
    }
}
