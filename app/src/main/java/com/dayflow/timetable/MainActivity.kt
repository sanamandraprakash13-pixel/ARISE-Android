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
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.data.model.TemplateTask
import com.dayflow.timetable.ui.TimetableViewModel
import com.dayflow.timetable.ui.components.ActivityLogEditorScreen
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
        "Ideal Schedule"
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
        TaskEditorScreen(
            screenTitle = if (editingTask == null) "New Scheduled Task" else "Edit Scheduled Task",
            confirmLabel = if (editingTask == null) "Add Task" else "Save Changes",
            initialTitle = editingTask?.title ?: "",
            initialNotes = editingTask?.notes ?: "",
            initialStartMinutes = editingTask?.startMinutes,
            initialEndMinutes = editingTask?.endMinutes,
            initialCategory = editingTask?.category ?: TaskCategory.CAREER,
            initialReminderType = editingTask?.reminderType ?: ReminderType.NOTIFICATION,
            onDismiss = { showTaskDialog = false },
            onSave = { title, notes, startMin, endMin, category, reminderType ->
                viewModel.saveTask(
                    existingId = editingTask?.id ?: 0L,
                    title = title,
                    notes = notes,
                    startMinutes = startMin,
                    endMinutes = endMin,
                    category = category,
                    reminderType = reminderType,
                    isCompleted = editingTask?.isCompleted ?: false
                )
                showTaskDialog = false
            }
        )
        return
    }

    if (showTemplateDialog) {
        TaskEditorScreen(
            screenTitle = if (editingTemplateTask == null) "New Ideal Block" else "Edit Ideal Block",
            confirmLabel = if (editingTemplateTask == null) "Add to Ideal Schedule" else "Save Block",
            initialTitle = editingTemplateTask?.title ?: "",
            initialNotes = editingTemplateTask?.notes ?: "",
            initialStartMinutes = editingTemplateTask?.startMinutes,
            initialEndMinutes = editingTemplateTask?.endMinutes,
            initialCategory = editingTemplateTask?.category ?: TaskCategory.HEALTH,
            initialReminderType = editingTemplateTask?.reminderType ?: ReminderType.NOTIFICATION,
            onDismiss = { showTemplateDialog = false },
            onSave = { title, notes, startMin, endMin, category, reminderType ->
                viewModel.saveTemplateTask(
                    existingId = editingTemplateTask?.id ?: 0L,
                    title = title,
                    notes = notes,
                    startMinutes = startMin,
                    endMinutes = endMin,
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
                        // Live Day Streak Counter Pill on Home Bar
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
                                contentDescription = "Ideal Schedule Template",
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
                    Icon(Icons.Default.Add, contentDescription = "Add ideal template block")
                }

                selectedTab == 0 -> FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showTaskDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add scheduled task")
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
                        icon = { Icon(Icons.Default.CalendarToday, contentDescription = "Schedule") },
                        label = { Text("Schedule") }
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
                        scope.launch { snackbarHostState.showSnackbar("Removed \"${template.title}\" from template") }
                    },
                    onApplyToSelectedDay = {
                        viewModel.applyIdealTemplateToSelectedDay { count ->
                            scope.launch {
                                val msg = if (count > 0) {
                                    "Applied $count ideal schedule block(s) to selected day"
                                } else {
                                    "All template blocks are already in this day's schedule"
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
                                snackbarHostState.showSnackbar("Saved $count task(s) as your Ideal Schedule")
                            }
                        }
                    },
                    onLoadSampleTemplate = {
                        viewModel.loadSampleIdealTemplate()
                        scope.launch { snackbarHostState.showSnackbar("Loaded 7-aspect starter Ideal Schedule") }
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
                        onPreviewReminder = { task ->
                            viewModel.previewReminder(task)
                            if (task.reminderType == ReminderType.NOTIFICATION) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Sent notification preview for \"${task.title}\"")
                                }
                            }
                        },
                        onAddTaskClick = {
                            editingTask = null
                            showTaskDialog = true
                        },
                        onLoadSampleDay = {
                            viewModel.loadSampleDay()
                            scope.launch { snackbarHostState.showSnackbar("Sample timetable loaded with reminders!") }
                        },
                        onApplyIdealSchedule = {
                            viewModel.applyIdealTemplateToSelectedDay { count ->
                                scope.launch {
                                    snackbarHostState.showSnackbar("Applied $count block(s) from your Ideal Schedule")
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
                                            "Good morning! Logged ${completed.formattedDuration()} sleep (${completed.formattedStartTime()} – ${completed.formattedWakeTime()})"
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
                                    "Added \"${suggestion.title}\" at ${suggestion.formattedSuggestedSlot()}"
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
