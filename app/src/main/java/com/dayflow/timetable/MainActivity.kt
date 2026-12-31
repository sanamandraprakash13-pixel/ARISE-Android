package com.dayflow.timetable

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayflow.timetable.data.model.ActivityLog
import com.dayflow.timetable.data.model.CircadianPhase
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.data.model.TemplateTask
import com.dayflow.timetable.ui.TimetableViewModel
import com.dayflow.timetable.ui.components.ActivityLogEditorScreen
import com.dayflow.timetable.ui.components.PredecessorOption
import com.dayflow.timetable.ui.components.TaskEditorScreen
import com.dayflow.timetable.ui.screens.ActivityLogScreen
import com.dayflow.timetable.ui.screens.IdealScheduleScreen
import com.dayflow.timetable.ui.screens.ScheduleScreen
import com.dayflow.timetable.ui.screens.SleepScheduleScreen
import com.dayflow.timetable.ui.screens.StreaksScreen
import com.dayflow.timetable.ui.screens.SuggestionsScreen
import com.dayflow.timetable.ui.theme.DayFlowTheme
import kotlinx.coroutines.launch
import java.time.LocalTime

class MainActivity : ComponentActivity() {

    private val viewModel: TimetableViewModel by viewModels()
    private val openAddTaskFromWidget = mutableStateOf(false)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleLaunchIntent(intent)

        setContent {
            DayFlowTheme {
                DayFlowApp(
                    viewModel = viewModel,
                    openAddTaskTrigger = openAddTaskFromWidget.value,
                    onConsumeAddTaskTrigger = { openAddTaskFromWidget.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_ADD_TASK, false) == true) {
            openAddTaskFromWidget.value = true
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_ADD_TASK = "extra_open_add_task"
        const val EXTRA_HIGHLIGHT_TASK_ID = "extra_highlight_task_id"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayFlowApp(
    viewModel: TimetableViewModel,
    openAddTaskTrigger: Boolean,
    onConsumeAddTaskTrigger: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showIdealSchedule by remember { mutableStateOf(false) }
    var showSleepScreen by remember { mutableStateOf(false) }

    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<ScheduleTask?>(null) }

    var showTemplateDialog by remember { mutableStateOf(false) }
    var editingTemplateTask by remember { mutableStateOf<TemplateTask?>(null) }

    var showLogDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<ActivityLog?>(null) }

    if (openAddTaskTrigger) {
        showIdealSchedule = false
        showSleepScreen = false
        selectedTab = 0
        editingTask = null
        showTaskDialog = true
        onConsumeAddTaskTrigger()
    }

    val dayStreakCount = uiState.streakSummary.dayStreak.currentStreak

    val topBarTitle = if (showIdealSchedule) {
        "Ideal Flow"
    } else {
        when (selectedTab) {
            0 -> "ARISE"
            1 -> "Activity Logger"
            2 -> "Streaks & Badges"
            else -> "Enhance (+3)"
        }
    }

    if (showSleepScreen) {
        SleepScheduleScreen(
            uiState = uiState,
            onBack = { showSleepScreen = false },
            onUpdateSchedule = viewModel::updateSleepSchedule,
            onStartSleep = {
                viewModel.startSleep { session ->
                    scope.launch {
                        snackbarHostState.showSnackbar("Sleep started at ${session.formattedStartTime()}")
                    }
                }
            },
            onWakeUp = {
                viewModel.wakeUp { completed ->
                    if (completed != null) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Good morning! Logged ${completed.formattedDuration()} sleep"
                            )
                        }
                    }
                }
            },
            onDeleteSession = viewModel::deleteSleepSession
        )
        return
    }

    if (showTaskDialog) {
        val currentTasks = uiState.tasks
        val editing = editingTask
        val predecessorOptions = buildList {
            add(PredecessorOption(id = null, label = "Wake Up", phaseLabel = "Start of chain"))
            currentTasks
                .filter { it.id != editing?.id }
                .forEachIndexed { idx, t ->
                    add(
                        PredecessorOption(
                            id = t.id,
                            label = "#${idx + 1} ${t.title}",
                            phaseLabel = t.circadianPhase.displayName
                        )
                    )
                }
        }
        val initialAfterId = if (editing != null) {
            val idx = currentTasks.indexOfFirst { it.id == editing.id }
            if (idx > 0) currentTasks[idx - 1].id else null
        } else {
            currentTasks.lastOrNull()?.id
        }

        TaskEditorScreen(
            screenTitle = if (editing == null) "New Circadian Step" else "Edit Circadian Step",
            confirmLabel = if (editing == null) "Add to Flow" else "Save Changes",
            predecessorOptions = predecessorOptions,
            initialTitle = editing?.title ?: "",
            initialNotes = editing?.notes ?: "",
            initialCircadianPhase = editing?.circadianPhase ?: CircadianPhase.MORNING_PEAK,
            initialDurationMinutes = editing?.durationMinutes ?: 30,
            initialAfterTaskId = initialAfterId,
            initialCategory = editing?.category ?: TaskCategory.CAREER,
            initialReminderType = editing?.reminderType ?: ReminderType.NOTIFICATION,
            onDismiss = { showTaskDialog = false },
            onSave = { title, notes, phase, duration, afterId, category, reminderType ->
                viewModel.saveTask(
                    existingId = editing?.id ?: 0L,
                    title = title,
                    notes = notes,
                    circadianPhase = phase,
                    durationMinutes = duration,
                    afterTaskId = afterId,
                    category = category,
                    reminderType = reminderType,
                    isCompleted = editing?.isCompleted ?: false
                )
                showTaskDialog = false
            }
        )
        return
    }

    if (showTemplateDialog) {
        val currentTemplates = uiState.templateTasks
        val editing = editingTemplateTask
        val predecessorOptions = buildList {
            add(PredecessorOption(id = null, label = "Wake Up", phaseLabel = "Start of chain"))
            currentTemplates
                .filter { it.id != editing?.id }
                .forEachIndexed { idx, t ->
                    add(
                        PredecessorOption(
                            id = t.id,
                            label = "#${idx + 1} ${t.title}",
                            phaseLabel = t.circadianPhase.displayName
                        )
                    )
                }
        }
        val initialAfterId = if (editing != null) {
            val idx = currentTemplates.indexOfFirst { it.id == editing.id }
            if (idx > 0) currentTemplates[idx - 1].id else null
        } else {
            currentTemplates.lastOrNull()?.id
        }

        TaskEditorScreen(
            screenTitle = if (editing == null) "New Ideal Step" else "Edit Ideal Step",
            confirmLabel = if (editing == null) "Add to Ideal Flow" else "Save Step",
            predecessorOptions = predecessorOptions,
            initialTitle = editing?.title ?: "",
            initialNotes = editing?.notes ?: "",
            initialCircadianPhase = editing?.circadianPhase ?: CircadianPhase.WAKE_UP,
            initialDurationMinutes = editing?.durationMinutes ?: 30,
            initialAfterTaskId = initialAfterId,
            initialCategory = editing?.category ?: TaskCategory.HEALTH,
            initialReminderType = editing?.reminderType ?: ReminderType.NOTIFICATION,
            onDismiss = { showTemplateDialog = false },
            onSave = { title, notes, phase, duration, afterId, category, reminderType ->
                viewModel.saveTemplateTask(
                    existingId = editing?.id ?: 0L,
                    title = title,
                    notes = notes,
                    circadianPhase = phase,
                    durationMinutes = duration,
                    afterTaskId = afterId,
                    category = category,
                    reminderType = reminderType
                )
                showTemplateDialog = false
            }
        )
        return
    }

    if (showLogDialog) {
        ActivityLogEditorScreen(
            existingLog = editingLog,
            onDismiss = { showLogDialog = false },
            onSave = { title, category, duration, loggedAt, impact, notes ->
                viewModel.saveActivityLog(
                    existingId = editingLog?.id ?: 0L,
                    title = title,
                    category = category,
                    durationMinutes = duration,
                    loggedAtMinutes = loggedAt,
                    energyImpact = impact,
                    notes = notes
                )
                showLogDialog = false
            }
        )
        return
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    if (showIdealSchedule) {
                        IconButton(onClick = { showIdealSchedule = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFFF7ED),
                            border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .clickable { selectedTab = 2 }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = "Day Streak",
                                    tint = Color(0xFFEA580C),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${dayStreakCount}d",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF9A3412)
                                )
                            }
                        }
                    }
                },
                title = {
                    Text(
                        text = topBarTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (!showIdealSchedule) {
                        FilledTonalButton(
                            onClick = { showIdealSchedule = true },
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.EventRepeat,
                                contentDescription = "Ideal Flow Template",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Ideal", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            when {
                showIdealSchedule -> FloatingActionButton(
                    onClick = {
                        editingTemplateTask = null
                        showTemplateDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add ideal flow step")
                }

                selectedTab == 0 -> FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showTaskDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add circadian step")
                }

                selectedTab == 1 -> FloatingActionButton(
                    onClick = {
                        editingLog = null
                        showLogDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Log activity")
                }
            }
        },
        bottomBar = {
            if (!showIdealSchedule) {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.CalendarToday, contentDescription = "Flow") },
                        label = { Text("Flow") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.HistoryEdu, contentDescription = "Activity Log") },
                        label = { Text("Log") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = Color(0xFFEA580C),
                                        contentColor = Color.White
                                    ) {
                                        Text("$dayStreakCount")
                                    }
                                }
                            ) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = "Streaks")
                            }
                        },
                        label = { Text("Streaks") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Enhance") },
                        label = { Text("Enhance") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (showIdealSchedule) {
                IdealScheduleScreen(
                    uiState = uiState,
                    onAddTemplateTask = {
                        editingTemplateTask = null
                        showTemplateDialog = true
                    },
                    onEditTemplateTask = { template ->
                        editingTemplateTask = template
                        showTemplateDialog = true
                    },
                    onDeleteTemplateTask = { template ->
                        viewModel.deleteTemplateTask(template)
                        scope.launch { snackbarHostState.showSnackbar("Removed \"${template.title}\" from ideal flow") }
                    },
                    onMoveTemplateTask = viewModel::moveTemplateTask,
                    onApplyToSelectedDay = {
                        viewModel.applyIdealTemplateToSelectedDay { count ->
                            scope.launch {
                                val msg = if (count > 0) {
                                    "Applied $count Circadian step(s) to selected day"
                                } else {
                                    "All ideal steps are already in this day's flow"
                                }
                                snackbarHostState.showSnackbar(msg)
                            }
                            showIdealSchedule = false
                            selectedTab = 0
                        }
                    },
                    onCopyFromSelectedDay = {
                        viewModel.saveSelectedDayAsIdealTemplate { count ->
                            scope.launch {
                                snackbarHostState.showSnackbar("Saved $count step(s) as your Ideal Flow")
                            }
                        }
                    },
                    onLoadSampleTemplate = {
                        viewModel.loadSampleIdealTemplate()
                        scope.launch { snackbarHostState.showSnackbar("Loaded 7-aspect starter Circadian Flow") }
                    }
                )
            } else {
                when (selectedTab) {
                    0 -> ScheduleScreen(
                        uiState = uiState,
                        onPreviousDay = viewModel::selectPreviousDay,
                        onNextDay = viewModel::selectNextDay,
                        onToday = viewModel::selectToday,
                        onToggleTask = viewModel::toggleTaskCompleted,
                        onEditTask = { task ->
                            editingTask = task
                            showTaskDialog = true
                        },
                        onDeleteTask = { task ->
                            viewModel.deleteTask(task)
                            scope.launch { snackbarHostState.showSnackbar("Deleted \"${task.title}\"") }
                        },
                        onMoveTask = viewModel::moveTaskInChain,
                        onPreviewReminder = { task, predecessorLabel ->
                            viewModel.previewReminder(task, predecessorLabel)
                            if (task.reminderType == ReminderType.NOTIFICATION) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Sent flow alert preview for \"${task.title}\"")
                                }
                            }
                        },
                        onAddTaskClick = {
                            editingTask = null
                            showTaskDialog = true
                        },
                        onLoadSampleDay = {
                            viewModel.loadSampleDay()
                            scope.launch { snackbarHostState.showSnackbar("Circadian Wake → Sleep flow loaded!") }
                        },
                        onApplyIdealSchedule = {
                            viewModel.applyIdealTemplateToSelectedDay { count ->
                                scope.launch {
                                    snackbarHostState.showSnackbar("Applied $count step(s) from your Ideal Flow")
                                }
                            }
                        },
                        onOpenSuggestions = { selectedTab = 3 },
                        onOpenStreaks = { selectedTab = 2 },
                        onStartSleep = {
                            viewModel.startSleep { session ->
                                scope.launch {
                                    snackbarHostState.showSnackbar("Sleep started at ${session.formattedStartTime()}")
                                }
                            }
                        },
                        onWakeUp = {
                            viewModel.wakeUp { completed ->
                                if (completed != null) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Good morning! Logged ${completed.formattedDuration()} sleep — Flow active!"
                                        )
                                    }
                                }
                            }
                        },
                        onOpenSleepScreen = { showSleepScreen = true }
                    )

                    1 -> ActivityLogScreen(
                        uiState = uiState,
                        onAddLogClick = {
                            editingLog = null
                            showLogDialog = true
                        },
                        onQuickLog = { title, category, duration, impact ->
                            val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
                            viewModel.saveActivityLog(
                                title = title,
                                category = category,
                                durationMinutes = duration,
                                loggedAtMinutes = nowMin,
                                energyImpact = impact,
                                notes = ""
                            )
                            scope.launch { snackbarHostState.showSnackbar("Logged \"$title\"") }
                        },
                        onEditLog = { log ->
                            editingLog = log
                            showLogDialog = true
                        },
                        onDeleteLog = { log ->
                            viewModel.deleteActivityLog(log)
                            scope.launch { snackbarHostState.showSnackbar("Removed \"${log.title}\"") }
                        }
                    )

                    2 -> StreaksScreen(uiState = uiState)

                    else -> SuggestionsScreen(
                        uiState = uiState,
                        onRefreshSuggestions = viewModel::refreshSuggestions,
                        onToggleCategory = viewModel::toggleSuggestionCategory,
                        onSelectAllCategories = viewModel::selectAllSuggestionCategories,
                        onAddToSchedule = { suggestion ->
                            viewModel.addSuggestionToSchedule(suggestion)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Added \"${suggestion.title}\" (${suggestion.suggestedAfterLabel})"
                                )
                            }
                        },
                        onLogAsDone = { suggestion ->
                            viewModel.logSuggestionAsDone(suggestion)
                            scope.launch {
                                snackbarHostState.showSnackbar("Logged \"${suggestion.title}\" to Activity Log")
                            }
                        }
                    )
                }
            }
        }
    }
}
