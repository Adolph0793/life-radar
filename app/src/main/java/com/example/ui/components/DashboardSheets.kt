package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.PriorityRankingWeights
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.domain.RadarSummaryAlert
import com.example.ui.LifeRadarUiState
import com.example.ui.theme.LocalLifeRadarColors

// ============================================================================
// FULL DAILY BRIEFING BOTTOM SHEET
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullDailyBriefingSheet(
    uiState: LifeRadarUiState,
    onDismiss: () -> Unit,
    onOpenTask: (TaskWithSubtasks) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAssistant: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val briefing = uiState.dashboard.briefing
    val snapshot = uiState.snapshot
    val use24 = uiState.preferences.use24HourFormat
    val extended = LocalLifeRadarColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FULL DAILY BRIEFING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = DateTimeFormatters.formatHeaderDate(uiState.dashboard.nowMillis),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close briefing")
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(briefing.headline, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = briefing.summaryLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Overdue tasks section
            if (snapshot.overdueTasks.isNotEmpty()) {
                Text(
                    text = "Overdue (${snapshot.overdueTasks.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = extended.overdue
                )
                snapshot.overdueTasks.take(5).forEach { item ->
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenTask(item)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.task.title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Text(
                                text = DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis, use24Hour = use24),
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.overdue
                            )
                        }
                    }
                }
            }

            // Today's Events
            Text(
                text = "Today's Scheduled Events (${snapshot.todayEvents.size})",
                style = MaterialTheme.typography.titleSmall
            )
            if (snapshot.todayEvents.isEmpty()) {
                Text(
                    text = "No events scheduled for today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                snapshot.todayEvents.forEach { ev ->
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenCalendar()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(ev.title, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${DateTimeFormatters.formatTime(ev.startAtMillis, use24)} – ${DateTimeFormatters.formatTime(ev.endAtMillis, use24)}" +
                                    if (ev.location.isNotBlank()) " • ${ev.location}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Upcoming Deadlines
            Text(
                text = "Upcoming Deadlines (${snapshot.approachingTasks.size})",
                style = MaterialTheme.typography.titleSmall
            )
            if (snapshot.approachingTasks.isEmpty()) {
                Text(
                    text = "No deadlines within the next 72 hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                snapshot.approachingTasks.take(5).forEach { item ->
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenTask(item)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.task.title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Text(
                                text = DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis, use24Hour = use24),
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.dueToday
                            )
                        }
                    }
                }
            }

            LifeRadarPrimaryButton(
                text = "Ask AI to Organize Today",
                icon = Icons.Outlined.AutoAwesome,
                onClick = {
                    onDismiss()
                    onOpenAssistant()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// CUSTOMIZE PRIORITY RANKING SHEET
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PriorityRankingConfigSheet(
    currentWeights: PriorityRankingWeights,
    onSave: (PriorityRankingWeights) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var presetKey by remember { mutableStateOf(currentWeights.presetKey) }
    var priorityW by remember { mutableIntStateOf(currentWeights.priorityWeight) }
    var dueW by remember { mutableIntStateOf(currentWeights.dueDateWeight) }
    var importanceW by remember { mutableIntStateOf(currentWeights.userImportanceWeight) }
    var projectW by remember { mutableIntStateOf(currentWeights.projectWeight) }
    var effortW by remember { mutableIntStateOf(currentWeights.effortFitWeight) }
    var scheduleW by remember { mutableIntStateOf(currentWeights.scheduleFitWeight) }

    fun applyPreset(w: PriorityRankingWeights) {
        presetKey = w.presetKey
        priorityW = w.priorityWeight
        dueW = w.dueDateWeight
        importanceW = w.userImportanceWeight
        projectW = w.projectWeight
        effortW = w.effortFitWeight
        scheduleW = w.scheduleFitWeight
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Customize Priority Ranking", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Choose how LifeRadar orders Today's Priorities.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = presetKey == "balanced",
                    onClick = { applyPreset(PriorityRankingWeights.BALANCED) },
                    label = { Text("Balanced") }
                )
                FilterChip(
                    selected = presetKey == "deadline_first",
                    onClick = { applyPreset(PriorityRankingWeights.DEADLINE_FIRST) },
                    label = { Text("Deadline First") }
                )
                FilterChip(
                    selected = presetKey == "high_impact",
                    onClick = { applyPreset(PriorityRankingWeights.HIGH_IMPACT) },
                    label = { Text("High Impact") }
                )
                FilterChip(
                    selected = presetKey == "quick_wins",
                    onClick = { applyPreset(PriorityRankingWeights.QUICK_WINS) },
                    label = { Text("Quick Wins") }
                )
            }

            WeightSliderRow("Due Date Urgency", dueW) { dueW = it; presetKey = "custom" }
            WeightSliderRow("Priority Level", priorityW) { priorityW = it; presetKey = "custom" }
            WeightSliderRow("User Importance", importanceW) { importanceW = it; presetKey = "custom" }
            WeightSliderRow("Project Importance", projectW) { projectW = it; presetKey = "custom" }
            WeightSliderRow("Estimated Effort (Quick Wins)", effortW) { effortW = it; presetKey = "custom" }
            WeightSliderRow("Schedule Availability Fit", scheduleW) { scheduleW = it; presetKey = "custom" }

            LifeRadarPrimaryButton(
                text = "Save Ranking Preferences",
                onClick = {
                    onSave(
                        PriorityRankingWeights(
                            presetKey = presetKey,
                            priorityWeight = priorityW,
                            dueDateWeight = dueW,
                            userImportanceWeight = importanceW,
                            projectWeight = projectW,
                            effortFitWeight = effortW,
                            scheduleFitWeight = scheduleW
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_ranking_weights_button")
            )
        }
    }
}

@Composable
private fun WeightSliderRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("$value%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..100f
        )
    }
}

// ============================================================================
// POSTPONE TASK SHEET
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostponeTaskSheet(
    task: TaskEntity,
    onLaterToday: () -> Unit,
    onTomorrow: () -> Unit,
    onNextWeek: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Postpone Task", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PostponeOptionCard("Later Today (+3 hours)", "Keep on today's focus list") {
                onLaterToday(); onDismiss()
            }
            PostponeOptionCard("Tomorrow Morning", "Move to tomorrow at 10:00") {
                onTomorrow(); onDismiss()
            }
            PostponeOptionCard("Next Week", "Reschedule 7 days ahead") {
                onNextWeek(); onDismiss()
            }
        }
    }
}

@Composable
private fun PostponeOptionCard(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ============================================================================
// NOTIFICATIONS & ALERTS CENTER SHEET
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsCenterSheet(
    alerts: List<RadarSummaryAlert>,
    notificationsEnabled: Boolean,
    onAlertClick: (RadarSummaryAlert) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Notifications & Alerts", style = MaterialTheme.typography.headlineSmall)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (!notificationsEnabled) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Device reminders are currently paused.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onDismiss(); onOpenNotificationSettings() }) {
                            Text("Settings")
                        }
                    }
                }
            }

            if (alerts.isEmpty()) {
                Text(
                    text = "No urgent alerts or pending reminders right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                alerts.forEach { alert ->
                    Surface(
                        onClick = {
                            onDismiss()
                            onAlertClick(alert)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${alert.type.label} • ${alert.detail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            LifeRadarSecondaryButton(
                text = "Manage Notification Preferences",
                onClick = {
                    onDismiss()
                    onOpenNotificationSettings()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// INTERACTIVE DAILY PLANNING SHEET ("Start planning" / "Plan your day")
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyPlanningSheet(
    uiState: LifeRadarUiState,
    onMoveToToday: (TaskEntity) -> Unit,
    onMoveToTomorrow: (TaskEntity) -> Unit,
    onQuickCapture: (CaptureType) -> Unit,
    onOpenAssistant: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snapshot = uiState.snapshot
    val unscheduled = uiState.tasks.filter { !it.task.isCompleted && it.task.dueAtMillis == null }
    val extended = LocalLifeRadarColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Plan Your Day", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Load: ${DateTimeFormatters.formatDuration(snapshot.todayScheduledMinutes)} / ${DateTimeFormatters.formatDuration(snapshot.dailyCapacityMinutes)} (${snapshot.workloadLevel.label})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (snapshot.overdueTasks.isNotEmpty()) {
                Text("1. Triage Overdue Tasks", style = MaterialTheme.typography.titleSmall, color = extended.overdue)
                snapshot.overdueTasks.take(4).forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(item.task.title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onMoveToToday(item.task) }) { Text("Today") }
                            TextButton(onClick = { onMoveToTomorrow(item.task) }) { Text("Tomorrow") }
                        }
                    }
                }
            }

            if (unscheduled.isNotEmpty()) {
                Text("2. Pick Unscheduled Tasks for Today", style = MaterialTheme.typography.titleSmall)
                unscheduled.take(4).forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.task.title, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${item.task.priority.label} • ${DateTimeFormatters.formatDuration(item.task.estimatedMinutes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onMoveToToday(item.task) }) { Text("Schedule Today") }
                        }
                    }
                }
            }

            if (snapshot.overdueTasks.isEmpty() && unscheduled.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Clean slate ready to plan", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Add 1–3 meaningful commitments for today or ask LifeRadar AI to structure your day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LifeRadarSecondaryButton(
                    text = "Add Task",
                    onClick = { onDismiss(); onQuickCapture(CaptureType.TASK) },
                    modifier = Modifier.weight(1f)
                )
                LifeRadarPrimaryButton(
                    text = "Plan with AI",
                    icon = Icons.Outlined.AutoAwesome,
                    onClick = { onDismiss(); onOpenAssistant() },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
