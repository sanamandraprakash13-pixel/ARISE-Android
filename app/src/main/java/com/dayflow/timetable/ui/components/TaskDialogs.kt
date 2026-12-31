package com.dayflow.timetable.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dayflow.timetable.data.model.ActivityLog
import com.dayflow.timetable.data.model.CircadianPhase
import com.dayflow.timetable.data.model.EnergyImpact
import com.dayflow.timetable.data.model.ReminderType
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.domain.ScreenshotOcrService
import kotlinx.coroutines.launch
import java.time.LocalTime

data class PredecessorOption(
    val id: Long?, // null means "Right after Wake Up"
    val label: String,
    val phaseLabel: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorScreen(
    screenTitle: String,
    confirmLabel: String,
    predecessorOptions: List<PredecessorOption>,
    initialTitle: String = "",
    initialNotes: String = "",
    initialCircadianPhase: CircadianPhase = CircadianPhase.MORNING_PEAK,
    initialDurationMinutes: Int = 30,
    initialAfterTaskId: Long? = null,
    initialCategory: TaskCategory = TaskCategory.CAREER,
    initialReminderType: ReminderType = ReminderType.NOTIFICATION,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        notes: String,
        circadianPhase: CircadianPhase,
        durationMinutes: Int,
        afterTaskId: Long?,
        category: TaskCategory,
        reminderType: ReminderType
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)

    var title by remember { mutableStateOf(initialTitle) }
    var notes by remember { mutableStateOf(initialNotes) }
    var circadianPhase by remember { mutableStateOf(initialCircadianPhase) }
    var durationMinutes by remember { mutableIntStateOf(initialDurationMinutes) }
    var selectedAfterTaskId by remember { mutableStateOf(initialAfterTaskId) }
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var reminderType by remember { mutableStateOf(initialReminderType) }

    val accent = selectedCategory.color

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = screenTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${circadianPhase.displayName} • ${formatDuration(durationMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            onSave(
                                title,
                                notes,
                                circadianPhase,
                                durationMinutes,
                                selectedAfterTaskId,
                                selectedCategory,
                                reminderType
                            )
                        },
                        enabled = title.isNotBlank()
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            onSave(
                                title,
                                notes,
                                circadianPhase,
                                durationMinutes,
                                selectedAfterTaskId,
                                selectedCategory,
                                reminderType
                            )
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Clean Hero Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What's the task?") },
                placeholder = { Text("e.g., Morning Sunlight, Deep Focus") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    focusedLabelColor = accent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    focusedContainerColor = accent.copy(alpha = 0.05f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 2. All 7 Life Aspects Visible at Once (Zero Scrolling!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Life Aspect", "All 7 aspects at a glance")
                SevenAspectsGrid(
                    selectedCategory = selectedCategory,
                    onSelect = { selectedCategory = it }
                )
            }

            // 3. Circadian Rhythm Phase Grid (All 5 phases visible at once!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Circadian Phase", "Align with your biological rhythm")
                CircadianPhaseGrid(
                    selectedPhase = circadianPhase,
                    onSelect = { circadianPhase = it }
                )
            }

            // 4. Predecessor Selector ("Comes After")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Comes After (Predecessor)", "Chain from Wake Up → Sleep")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            predecessorOptions.forEach { option ->
                                val isSelected = selectedAfterTaskId == option.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.clickable { selectedAfterTaskId = option.id }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (option.id == null) Icons.Default.WbSunny else Icons.Default.Link,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Column {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = option.phaseLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Effortless Duration Picker (No wall-clock times!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Duration", "Triggers next task when done")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDuration(durationMinutes),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable { durationMinutes = (durationMinutes - 5).coerceAtLeast(5) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Remove, contentDescription = "-5m", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = "±5m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable { durationMinutes = (durationMinutes + 5).coerceAtMost(360) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Add, contentDescription = "+5m", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        // 2 compact rows of 4 presets (zero scrolling)
                        listOf(listOf(10, 15, 20, 30), listOf(45, 60, 90, 120)).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { mins ->
                                    val isSelected = durationMinutes == mins
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { durationMinutes = mins },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                    ) {
                                        Text(
                                            text = formatDurationShort(mins),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Reminder Mode Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Transition Alert", "How to alert when predecessor finishes")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChoiceTileCard(
                        title = "Off",
                        subtitle = "Silent",
                        icon = Icons.Default.NotificationsOff,
                        accent = Color(0xFF64748B),
                        selected = reminderType == ReminderType.NONE,
                        onClick = { reminderType = ReminderType.NONE },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceTileCard(
                        title = "Notify",
                        subtitle = "Push alert",
                        icon = Icons.Default.NotificationsActive,
                        accent = MaterialTheme.colorScheme.primary,
                        selected = reminderType == ReminderType.NOTIFICATION,
                        onClick = { reminderType = ReminderType.NOTIFICATION },
                        modifier = Modifier.weight(1f)
                    )
                    ChoiceTileCard(
                        title = "Alarm",
                        subtitle = "Full clock",
                        icon = Icons.Default.Alarm,
                        accent = Color(0xFFEA580C),
                        selected = reminderType == ReminderType.ALARM_CLOCK,
                        onClick = { reminderType = ReminderType.ALARM_CLOCK },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7. Optional Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes or Checklist (optional)") },
                placeholder = { Text("Add key steps or intention...") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CircadianPhaseGrid(
    selectedPhase: CircadianPhase,
    onSelect: (CircadianPhase) -> Unit
) {
    val all = CircadianPhase.entries
    val row1 = all.take(3)
    val row2 = all.drop(3)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            row1.forEach { phase ->
                CircadianPhaseTile(
                    phase = phase,
                    selected = selectedPhase == phase,
                    onClick = { onSelect(phase) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            row2.forEach { phase ->
                CircadianPhaseTile(
                    phase = phase,
                    selected = selectedPhase == phase,
                    onClick = { onSelect(phase) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CircadianPhaseTile(
    phase: CircadianPhase,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) phase.color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) phase.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = phase.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) phase.color else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = phase.windowHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityLogEditorScreen(
    existingLog: ActivityLog? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: TaskCategory,
        durationMinutes: Int,
        loggedAtMinutes: Int,
        energyImpact: EnergyImpact,
        notes: String
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val defaultNow = remember {
        LocalTime.now().let { it.hour * 60 + it.minute }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(existingLog?.title ?: "") }
    var category by remember { mutableStateOf(existingLog?.category ?: TaskCategory.LIFESTYLE) }
    var durationMinutes by remember { mutableIntStateOf(existingLog?.durationMinutes ?: 20) }
    var loggedAtMinutes by remember { mutableIntStateOf(existingLog?.loggedAtMinutes ?: defaultNow) }
    var energyImpact by remember { mutableStateOf(existingLog?.energyImpact ?: EnergyImpact.ENERGIZING) }
    var notes by remember { mutableStateOf(existingLog?.notes ?: "") }
    var showTimePicker by remember { mutableStateOf(false) }

    var isAnalyzingScreenshot by remember { mutableStateOf(false) }
    var aiStatusMessage by remember { mutableStateOf<String?>(null) }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isAnalyzingScreenshot = true
            aiStatusMessage = null
            scope.launch {
                try {
                    val extracted = ScreenshotOcrService.analyzeScreenshot(context, uri)
                    title = extracted.title
                    category = extracted.category
                    durationMinutes = extracted.durationMinutes
                    loggedAtMinutes = extracted.loggedAtMinutes
                    energyImpact = extracted.energyImpact
                    notes = extracted.notes
                    aiStatusMessage = "AI extracted: ${extracted.summaryChip} — review & save!"
                } catch (_: Exception) {
                    aiStatusMessage = "Could not read text from that image. Try a clearer screenshot."
                } finally {
                    isAnalyzingScreenshot = false
                }
            }
        }
    }

    val accent = category.color

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (existingLog == null) "Log Extra Activity" else "Edit Activity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${category.displayName} • ${formatDuration(durationMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            onSave(title, category, durationMinutes, loggedAtMinutes, energyImpact, notes)
                        },
                        enabled = title.isNotBlank()
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            onSave(title, category, durationMinutes, loggedAtMinutes, energyImpact, notes)
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (existingLog == null) "Save to Activity Log" else "Update Activity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 0. AI Screenshot Analyzer Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "AI Screenshot Extractor",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Pick any workout, call, or app screenshot to auto-fill",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                screenshotPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isAnalyzingScreenshot,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (isAnalyzingScreenshot) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (isAnalyzingScreenshot) "Scanning..." else "Scan", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (aiStatusMessage != null) {
                        Text(
                            text = aiStatusMessage!!,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // 1. Hero Activity Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What did you do?") },
                placeholder = { Text("e.g., Sunset walk, Helped a friend") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    focusedLabelColor = accent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    focusedContainerColor = accent.copy(alpha = 0.05f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 2. All 7 Life Aspects Grid (No scrolling!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Life Aspect", "All 7 aspects at a glance")
                SevenAspectsGrid(
                    selectedCategory = category,
                    onSelect = { category = it }
                )
            }

            // 3. Time & Duration Card
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("When & Duration", "Tap time to adjust")
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimePillCard(
                                label = "TIME DONE",
                                timeText = ScheduleTask.formatMinutes(loggedAtMinutes),
                                selected = showTimePicker,
                                accent = accent,
                                onClick = { showTimePicker = !showTimePicker },
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.clickable {
                                    loggedAtMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
                                    showTimePicker = false
                                }
                            ) {
                                Text(
                                    text = "Now",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showTimePicker,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            InlineFastTimePicker(
                                label = "Pick Activity Time",
                                minutes = loggedAtMinutes,
                                accent = accent,
                                onMinutesChange = { loggedAtMinutes = it.coerceIn(0, 23 * 60 + 59) },
                                onDone = { showTimePicker = false }
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Duration",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(10, 15, 20, 30, 45, 60).forEach { mins ->
                                    val selected = durationMinutes == mins
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { durationMinutes = mins },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) accent else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                    ) {
                                        Text(
                                            text = formatDurationShort(mins),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Energy Impact Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Energy Impact", "How did it make you feel?")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EnergyImpact.entries.forEach { impact ->
                        ChoiceTileCard(
                            title = impact.displayName,
                            subtitle = when (impact) {
                                EnergyImpact.ENERGIZING -> "Recharged"
                                EnergyImpact.NEUTRAL -> "Balanced"
                                EnergyImpact.DRAINING -> "Tiring"
                            },
                            icon = impact.impactIcon(),
                            accent = impact.color,
                            selected = energyImpact == impact,
                            onClick = { energyImpact = impact },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5. Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Quick reflection or outcome...") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SevenAspectsGrid(
    selectedCategory: TaskCategory,
    onSelect: (TaskCategory) -> Unit
) {
    val all = TaskCategory.entries
    val row1 = all.take(4)
    val row2 = all.drop(4)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            row1.forEach { category ->
                AspectTile(
                    category = category,
                    selected = selectedCategory == category,
                    onClick = { onSelect(category) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            row2.forEach { category ->
                AspectTile(
                    category = category,
                    selected = selectedCategory == category,
                    onClick = { onSelect(category) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AspectTile(
    category: TaskCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) category.color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) category.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (selected) category.color else category.color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.aspectIcon(),
                    contentDescription = category.displayName,
                    tint = if (selected) Color.White else category.color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = category.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) category.color else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TimePillCard(
    label: String,
    timeText: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun InlineFastTimePicker(
    label: String,
    minutes: Int,
    accent: Color,
    onMinutesChange: (Int) -> Unit,
    onDone: () -> Unit
) {
    val clamped = minutes.coerceIn(0, 23 * 60 + 59)
    val hour24 = clamped / 60
    val minute = clamped % 60
    val isPm = hour24 >= 12
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }

    fun update(newHour12: Int = hour12, newMinute: Int = minute, newIsPm: Boolean = isPm) {
        val h24 = when {
            newHour12 == 12 && !newIsPm -> 0
            newHour12 == 12 && newIsPm -> 12
            newIsPm -> newHour12 + 12
            else -> newHour12
        }
        onMinutesChange(h24 * 60 + newMinute.coerceIn(0, 59))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AmPmChip("AM", selected = !isPm, accent = accent) { update(newIsPm = false) }
                    AmPmChip("PM", selected = isPm, accent = accent) { update(newIsPm = true) }
                    TextButton(
                        onClick = onDone,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(
                text = "Hour",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(listOf(1, 2, 3, 4, 5, 6), listOf(7, 8, 9, 10, 11, 12)).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { h ->
                            val selected = h == hour12
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { update(newHour12 = h) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "$h",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Minute",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { onMinutesChange((clamped - 1).coerceAtLeast(0)) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Remove, contentDescription = "-1 min", modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = ":${minute.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { onMinutesChange((clamped + 1).coerceAtMost(23 * 60 + 59)) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "+1 min", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(listOf(0, 5, 10, 15, 20, 25), listOf(30, 35, 40, 45, 50, 55)).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { m ->
                            val selected = m == minute
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { update(newMinute = m) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = ":${m.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmPmChip(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ChoiceTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatDuration(minutes: Int): String = ScheduleTask.formatDuration(minutes)

private fun formatDurationShort(minutes: Int): String = when (minutes) {
    60 -> "1h"
    90 -> "1.5h"
    120 -> "2h"
    else -> "${minutes}m"
}
