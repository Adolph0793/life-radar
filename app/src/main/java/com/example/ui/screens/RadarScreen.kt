package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.ui.LifeRadarUiState
import com.example.ui.components.CaptureType
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoalCard
import com.example.ui.components.LifeRadarAiEntryButton
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ReminderCard
import com.example.ui.theme.LocalLifeRadarColors

@Composable
fun RadarScreen(
    uiState: LifeRadarUiState,
    onOpenAssistant: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onRescheduleToday: (TaskEntity) -> Unit,
    onRescheduleTomorrow: (TaskEntity) -> Unit,
    onSelectTask: (TaskWithSubtasks) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onStepGoalProgress: (GoalEntity, Int) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onQuickCapture: (CaptureType) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val snapshot = uiState.snapshot
    val categoryById = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val radarColors = LocalLifeRadarColors.current
    val todayEpoch = remember { DateTimeFormatters.todayEpochDay() }
    val use24Hour = uiState.preferences.use24HourFormat

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("radar_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Forget-Prevention Radar", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Anticipate deadlines, manage reminders, goals, and daily habits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LifeRadarAiEntryButton(onClick = onOpenAssistant)
                }
            }

            item {
                val tabs = listOf(
                    "Alerts",
                    "Reminders",
                    "Goals",
                    "Habits"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedSection == idx,
                            onClick = { selectedSection = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("radar_tab_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            when (selectedSection) {
                0 -> {
                    val hasAnyAlert = snapshot.overdueTasks.isNotEmpty() ||
                        snapshot.prepAlerts.isNotEmpty() ||
                        snapshot.unscheduledHighPriority.isNotEmpty() ||
                        snapshot.approachingTasks.isNotEmpty()

                    if (!hasAnyAlert) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Shield,
                                title = "Nothing slipping through the cracks",
                                subtitle = "No overdue tasks, open advance-prep windows, or unscheduled urgent items right now.",
                                actionLabel = "Add Task or Deadline",
                                onAction = { onQuickCapture(CaptureType.TASK) }
                            )
                        }
                    }

                    if (snapshot.overdueTasks.isNotEmpty()) {
                        item {
                            RadarAlertSectionHeader(
                                title = "Overdue Rescue (${snapshot.overdueTasks.size})",
                                subtitle = "Complete now or intentionally reschedule so they stay visible.",
                                accent = radarColors.overdue
                            )
                        }
                        items(snapshot.overdueTasks, key = { "ov_${it.task.id}" }) { item ->
                            RadarActionTaskCard(
                                item = item,
                                badgeText = DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis, use24Hour = use24Hour),
                                accent = radarColors.overdue,
                                onComplete = { onToggleTask(item.task) },
                                onMoveToday = { onRescheduleToday(item.task) },
                                onMoveTomorrow = { onRescheduleTomorrow(item.task) },
                                onOpen = { onSelectTask(item) }
                            )
                        }
                    }

                    if (snapshot.prepAlerts.isNotEmpty()) {
                        item {
                            RadarAlertSectionHeader(
                                title = "Start Preparing Early (${snapshot.prepAlerts.size})",
                                subtitle = "Tasks flagged for advance preparation whose prep window is open.",
                                accent = radarColors.dueToday
                            )
                        }
                        items(snapshot.prepAlerts, key = { "prep_${it.taskWithSubtasks.task.id}" }) { alert ->
                            RadarActionTaskCard(
                                item = alert.taskWithSubtasks,
                                badgeText = alert.reason,
                                accent = radarColors.dueToday,
                                onComplete = { onToggleTask(alert.taskWithSubtasks.task) },
                                onMoveToday = { onRescheduleToday(alert.taskWithSubtasks.task) },
                                onMoveTomorrow = { onRescheduleTomorrow(alert.taskWithSubtasks.task) },
                                onOpen = { onSelectTask(alert.taskWithSubtasks) }
                            )
                        }
                    }

                    if (snapshot.unscheduledHighPriority.isNotEmpty()) {
                        item {
                            RadarAlertSectionHeader(
                                title = "High Priority Without a Date (${snapshot.unscheduledHighPriority.size})",
                                subtitle = "Important tasks without deadlines are the easiest to forget.",
                                accent = MaterialTheme.colorScheme.secondary
                            )
                        }
                        items(snapshot.unscheduledHighPriority, key = { "unsched_${it.task.id}" }) { item ->
                            RadarActionTaskCard(
                                item = item,
                                badgeText = "No due date set — high forget risk",
                                accent = MaterialTheme.colorScheme.secondary,
                                onComplete = { onToggleTask(item.task) },
                                onMoveToday = { onRescheduleToday(item.task) },
                                onMoveTomorrow = { onRescheduleTomorrow(item.task) },
                                onOpen = { onSelectTask(item) }
                            )
                        }
                    }

                    if (snapshot.approachingTasks.isNotEmpty()) {
                        item {
                            RadarAlertSectionHeader(
                                title = "Approaching Next 72 Hours (${snapshot.approachingTasks.size})",
                                subtitle = "Deadlines entering your near-term horizon.",
                                accent = radarColors.upcoming
                            )
                        }
                        items(snapshot.approachingTasks, key = { "app_${it.task.id}" }) { item ->
                            RadarActionTaskCard(
                                item = item,
                                badgeText = DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis, use24Hour = use24Hour),
                                accent = radarColors.upcoming,
                                onComplete = { onToggleTask(item.task) },
                                onMoveToday = { onRescheduleToday(item.task) },
                                onMoveTomorrow = { onRescheduleTomorrow(item.task) },
                                onOpen = { onSelectTask(item) }
                            )
                        }
                    }
                }

                1 -> {
                    if (uiState.reminders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.NotificationsActive,
                                title = "No standalone reminders",
                                subtitle = "Create lightweight time-based reminders for calls, bills, medications, or errands.",
                                actionLabel = "Add Reminder",
                                onAction = { onQuickCapture(CaptureType.REMINDER) }
                            )
                        }
                    } else {
                        items(uiState.reminders, key = { "rad_rem_${it.id}" }) { rem ->
                            ReminderCard(
                                reminder = rem,
                                category = categoryById[rem.categoryId],
                                use24Hour = use24Hour,
                                onToggleDone = { onToggleReminder(rem) },
                                onDelete = { onDeleteReminder(rem.id) }
                            )
                        }
                    }
                }

                2 -> {
                    if (uiState.goals.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Flag,
                                title = "No goals tracked yet",
                                subtitle = "Define meaningful personal, academic, career, or wellness goals and track progress over time.",
                                actionLabel = "Create First Goal",
                                onAction = { onQuickCapture(CaptureType.GOAL) }
                            )
                        }
                    } else {
                        items(uiState.goals, key = { "rad_goal_${it.id}" }) { goal ->
                            GoalCard(
                                goal = goal,
                                category = categoryById[goal.categoryId],
                                onStepProgress = { onStepGoalProgress(goal, it) },
                                onDelete = { onDeleteGoal(goal.id) }
                            )
                        }
                    }
                }

                3 -> {
                    if (uiState.habits.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.LocalFireDepartment,
                                title = "No active routines yet",
                                subtitle = "Small daily habits protect your energy, health, and long-term goals.",
                                actionLabel = "Create First Habit",
                                onAction = { onQuickCapture(CaptureType.HABIT) }
                            )
                        }
                    } else {
                        items(uiState.habits, key = { "rad_habit_${it.id}" }) { habit ->
                            val doneToday = habit.lastCompletedEpochDay == todayEpoch
                            HabitManagementCard(
                                habit = habit,
                                category = categoryById[habit.categoryId],
                                doneToday = doneToday,
                                onToggleToday = { onToggleHabitToday(habit) },
                                onDelete = { onDeleteHabit(habit.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarAlertSectionHeader(
    title: String,
    subtitle: String,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
        }
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RadarActionTaskCard(
    item: TaskWithSubtasks,
    badgeText: String,
    accent: Color,
    onComplete: () -> Unit,
    onMoveToday: () -> Unit,
    onMoveTomorrow: () -> Unit,
    onOpen: () -> Unit
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.task.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                PriorityBadge(priority = item.task.priority)
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onComplete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Done")
                }
                OutlinedButton(onClick = onMoveToday, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text("Today")
                }
                OutlinedButton(onClick = onMoveTomorrow, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tomorrow")
                }
            }
        }
    }
}

@Composable
private fun HabitManagementCard(
    habit: HabitEntity,
    category: LifeCategoryEntity?,
    doneToday: Boolean,
    onToggleToday: () -> Unit,
    onDelete: () -> Unit
) {
    val radarColors = LocalLifeRadarColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (doneToday) radarColors.calmSuccess else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(habit.title, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (category != null) CategoryPill(category = category)
                    Text(
                        text = "Streak ${habit.currentStreak}d • Best ${habit.bestStreak}d • ${habit.targetDaysPerWeek}x/wk",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(onClick = onToggleToday, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    imageVector = if (doneToday) Icons.Outlined.TaskAlt else Icons.Outlined.EventAvailable,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (doneToday) "Done" else "Check In")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
