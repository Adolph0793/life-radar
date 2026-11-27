package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.EventEntity
import com.example.data.local.GoalEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.domain.WorkloadLevel
import com.example.ui.theme.LocalLifeRadarColors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class CaptureType(val label: String, val icon: ImageVector) {
    TASK("Task", Icons.Outlined.CheckCircle),
    REMINDER("Reminder", Icons.Outlined.NotificationsActive),
    EVENT("Event", Icons.Outlined.Event),
    NOTE("Note", Icons.Outlined.StickyNote2),
    GOAL("Goal", Icons.Outlined.Flag),
    HABIT("Habit", Icons.Outlined.Repeat)
}

fun categoryIconFor(iconKey: String): ImageVector = when (iconKey) {
    "person" -> Icons.Outlined.Person
    "work" -> Icons.Outlined.WorkOutline
    "school" -> Icons.Outlined.School
    "trending_up" -> Icons.Outlined.TrendingUp
    "folder" -> Icons.Outlined.Folder
    "account_balance" -> Icons.Outlined.AccountBalance
    "favorite" -> Icons.Outlined.FavoriteBorder
    "fitness_center" -> Icons.Outlined.FitnessCenter
    "family_restroom" -> Icons.Outlined.FamilyRestroom
    "people" -> Icons.Outlined.People
    "home" -> Icons.Outlined.Home
    "menu_book" -> Icons.Outlined.MenuBook
    "self_improvement" -> Icons.Outlined.SelfImprovement
    "description" -> Icons.Outlined.Description
    "flight" -> Icons.Outlined.Flight
    "celebration" -> Icons.Outlined.Celebration
    "spa" -> Icons.Outlined.Spa
    else -> Icons.Outlined.Folder
}

val availableCategoryIcons: List<Pair<String, String>> = listOf(
    "person" to "Personal",
    "work" to "Work",
    "school" to "Study",
    "trending_up" to "Career",
    "folder" to "Project",
    "account_balance" to "Finance",
    "favorite" to "Health",
    "fitness_center" to "Fitness",
    "family_restroom" to "Family",
    "home" to "Home",
    "menu_book" to "Learning",
    "self_improvement" to "Growth",
    "flight" to "Travel",
    "spa" to "Mindfulness"
)

val availableCategoryColors: List<Long> = listOf(
    0xFF4F7CFF,
    0xFF31C8F5,
    0xFF9A7BFF,
    0xFF22C55E,
    0xFFEF5350,
    0xFFF5B942,
    0xFFEC4899,
    0xFF14B8A6,
    0xFF6366F1,
    0xFF8793A8
)

@Composable
fun PriorityBadge(
    priority: TaskPriority,
    modifier: Modifier = Modifier
) {
    val radarColors = LocalLifeRadarColors.current
    val (bg, fg) = when (priority) {
        TaskPriority.CRITICAL -> radarColors.overdue.copy(alpha = 0.16f) to radarColors.overdue
        TaskPriority.HIGH -> radarColors.dueToday.copy(alpha = 0.16f) to radarColors.dueToday
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) to MaterialTheme.colorScheme.primary
        TaskPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Flag,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = priority.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun CategoryPill(
    category: LifeCategoryEntity,
    modifier: Modifier = Modifier
) {
    val accent = Color(category.colorHex)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = categoryIconFor(category.iconKey),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                LifeRadarPrimaryButton(
                    text = actionLabel,
                    icon = Icons.Rounded.Add,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun TaskListItemCard(
    item: TaskWithSubtasks,
    category: LifeCategoryEntity?,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    use24Hour: Boolean = true,
    modifier: Modifier = Modifier
) {
    val task = item.task
    val radarColors = LocalLifeRadarColors.current
    val isOverdue = !task.isCompleted && task.dueAtMillis != null && task.dueAtMillis < System.currentTimeMillis()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_item_${task.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverdue) radarColors.overdue.copy(alpha = 0.48f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_toggle_${task.id}")
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (task.isCompleted) "Mark task incomplete" else "Complete task",
                    tint = if (task.isCompleted) radarColors.calmSuccess
                    else if (isOverdue) radarColors.overdue
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (task.projectLabel.isNotBlank()) {
                    Text(
                        text = "Project • ${task.projectLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PriorityBadge(priority = task.priority)
                    if (category != null) CategoryPill(category = category)
                    if (task.needsAdvancePrep && !task.isCompleted) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Prep ${task.prepLeadDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = DateTimeFormatters.formatRelativeDue(task.dueAtMillis, use24Hour = use24Hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverdue) radarColors.overdue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = DateTimeFormatters.formatDuration(task.estimatedMinutes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (task.reminderAtMillis != null && !task.isCompleted) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = "Reminder set",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (item.subtasks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifeRadarProgressIndicator(
                            progress = item.subtaskProgress,
                            color = radarColors.calmSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${item.completedSubtaskCount}/${item.subtasks.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EventCard(
    event: EventEntity,
    category: LifeCategoryEntity?,
    use24Hour: Boolean = true,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = DateTimeFormatters.formatShortDate(event.startAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = DateTimeFormatters.formatTime(event.startAtMillis, use24Hour),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(event.title, style = MaterialTheme.typography.titleSmall)
                val range = "${DateTimeFormatters.formatTime(event.startAtMillis, use24Hour)} – ${DateTimeFormatters.formatTime(event.endAtMillis, use24Hour)}"
                Text(
                    text = if (event.location.isNotBlank()) "$range • ${event.location}" else range,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (category != null) CategoryPill(category = category)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete event",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ReminderCard(
    reminder: ReminderEntity,
    category: LifeCategoryEntity?,
    use24Hour: Boolean = true,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val radarColors = LocalLifeRadarColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (reminder.isDone) Icons.Rounded.CheckCircle else Icons.Outlined.NotificationsActive,
                    contentDescription = "Toggle reminder",
                    tint = if (reminder.isDone) radarColors.calmSuccess else MaterialTheme.colorScheme.secondary
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (reminder.isDone) TextDecoration.LineThrough else TextDecoration.None
                    )
                )
                Text(
                    text = DateTimeFormatters.formatRelativeDue(reminder.remindAtMillis, use24Hour = use24Hour),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (category != null) CategoryPill(category = category)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun GoalCard(
    goal: GoalEntity,
    category: LifeCategoryEntity?,
    onStepProgress: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalLifeRadarColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LifeRadarProgressRing(
                progress = goal.progressPercent / 100f,
                centerLabel = "${goal.progressPercent}%",
                color = if (goal.isCompleted) extended.calmSuccess else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(goal.title, style = MaterialTheme.typography.titleSmall)
                if (goal.description.isNotBlank()) {
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (category != null) CategoryPill(category = category)
                    goal.targetDateMillis?.let {
                        Text(
                            text = "Target ${DateTimeFormatters.formatShortDate(it)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onStepProgress((goal.progressPercent + 10).coerceAtMost(100)) },
                        enabled = goal.progressPercent < 100
                    ) {
                        Text("+10%")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun NoteCard(
    note: NoteEntity,
    category: LifeCategoryEntity?,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (note.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(note.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onTogglePin) {
                    Icon(
                        Icons.Outlined.PushPin,
                        contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                        tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (category != null) CategoryPill(category = category)
        }
    }
}

@Composable
fun WorkloadMeterCard(
    scheduledMinutes: Int,
    capacityMinutes: Int,
    workloadLevel: WorkloadLevel,
    recommendedBreakMinutes: Int,
    modifier: Modifier = Modifier
) {
    val radarColors = LocalLifeRadarColors.current
    val progress = (scheduledMinutes.toFloat() / capacityMinutes.coerceAtLeast(60).toFloat()).coerceIn(0f, 1f)
    val accent = when (workloadLevel) {
        WorkloadLevel.CLEAR, WorkloadLevel.LIGHT -> MaterialTheme.colorScheme.secondary
        WorkloadLevel.BALANCED -> radarColors.calmSuccess
        WorkloadLevel.HEAVY -> radarColors.dueToday
        WorkloadLevel.OVERLOADED -> radarColors.overdue
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Icon(
                        imageVector = if (workloadLevel == WorkloadLevel.OVERLOADED) Icons.Rounded.WarningAmber else Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Daily Load • ${workloadLevel.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${DateTimeFormatters.formatDuration(scheduledMinutes)} / ${DateTimeFormatters.formatDuration(capacityMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            LifeRadarProgressIndicator(progress = progress, color = accent)

            Text(
                text = workloadLevel.guidance + if (recommendedBreakMinutes > 0) {
                    " Plan at least ${DateTimeFormatters.formatDuration(recommendedBreakMinutes)} of recovery breaks."
                } else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureBottomSheet(
    categories: List<LifeCategoryEntity>,
    initialType: CaptureType = CaptureType.TASK,
    use24Hour: Boolean = true,
    editingTask: TaskEntity? = null,
    onDismiss: () -> Unit,
    onSaveTask: (
        existing: TaskEntity?,
        title: String,
        notes: String,
        categoryId: Long?,
        priority: TaskPriority,
        dueAtMillis: Long?,
        estimatedMinutes: Int,
        needsAdvancePrep: Boolean,
        prepLeadDays: Int,
        reminderAtMillis: Long?,
        projectLabel: String,
        initialSubtasks: List<String>,
        userImportance: Int
    ) -> Unit,
    onSaveReminder: (title: String, notes: String, categoryId: Long?, remindAtMillis: Long) -> Unit,
    onSaveEvent: (
        title: String,
        notes: String,
        categoryId: Long?,
        startAtMillis: Long,
        endAtMillis: Long,
        location: String,
        reminderMinutesBefore: Int
    ) -> Unit,
    onSaveNote: (title: String, content: String, categoryId: Long?, isPinned: Boolean) -> Unit,
    onSaveGoal: (title: String, description: String, categoryId: Long?, targetDateMillis: Long?, progressPercent: Int) -> Unit,
    onSaveHabit: (title: String, categoryId: Long?, targetDaysPerWeek: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember {
        mutableStateOf(if (editingTask != null) CaptureType.TASK else initialType)
    }

    var selectedCategoryId by remember {
        mutableStateOf(editingTask?.categoryId ?: categories.firstOrNull()?.id)
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Task fields
    var taskTitle by remember { mutableStateOf(editingTask?.title ?: "") }
    var taskNotes by remember { mutableStateOf(editingTask?.notes ?: "") }
    var projectLabel by remember { mutableStateOf(editingTask?.projectLabel ?: "") }
    var selectedPriority by remember { mutableStateOf(editingTask?.priority ?: TaskPriority.MEDIUM) }
    var userImportance by remember { mutableIntStateOf(editingTask?.userImportance ?: 3) }
    var taskDueDateMillis by remember { mutableStateOf<Long?>(editingTask?.dueAtMillis ?: DateTimeFormatters.addDaysAtHour(0, 18, 0)) }
    var taskDueTimeMinutes by remember { mutableIntStateOf(18 * 60) }
    var estimatedMinutesText by remember { mutableStateOf((editingTask?.estimatedMinutes ?: 30).toString()) }
    var needsAdvancePrep by remember { mutableStateOf(editingTask?.needsAdvancePrep ?: false) }
    var prepLeadDays by remember { mutableIntStateOf(editingTask?.prepLeadDays ?: 2) }
    var enableReminder by remember { mutableStateOf(editingTask?.reminderAtMillis != null) }
    var subtaskDraft by remember { mutableStateOf("") }
    val draftSubtasks = remember { mutableStateListOf<String>() }

    // Reminder fields
    var reminderTitle by remember { mutableStateOf("") }
    var reminderNotes by remember { mutableStateOf("") }
    var reminderDateMillis by remember { mutableStateOf<Long?>(DateTimeFormatters.addDaysAtHour(0, 17, 0)) }
    var reminderTimeMinutes by remember { mutableIntStateOf(17 * 60) }

    // Event fields
    var eventTitle by remember { mutableStateOf("") }
    var eventLocation by remember { mutableStateOf("") }
    var eventNotes by remember { mutableStateOf("") }
    var eventDateMillis by remember { mutableStateOf<Long?>(DateTimeFormatters.addDaysAtHour(0, 14, 0)) }
    var eventStartMinutes by remember { mutableIntStateOf(14 * 60) }
    var eventDurationHours by remember { mutableIntStateOf(1) }
    var eventReminderMins by remember { mutableIntStateOf(30) }

    // Note fields
    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf("") }
    var notePinned by remember { mutableStateOf(false) }

    // Goal fields
    var goalTitle by remember { mutableStateOf("") }
    var goalDesc by remember { mutableStateOf("") }
    var goalTargetDateMillis by remember { mutableStateOf<Long?>(DateTimeFormatters.addDaysAtHour(30, 18, 0)) }
    var goalInitialProgress by remember { mutableIntStateOf(0) }

    // Habit fields
    var habitTitle by remember { mutableStateOf("") }
    var habitTargetDays by remember { mutableIntStateOf(5) }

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
                Text(
                    text = if (editingTask != null) "Edit Task" else "Quick Capture",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            if (editingTask == null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CaptureType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                errorText = null
                            },
                            leadingIcon = {
                                Icon(type.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(type.label) },
                            modifier = Modifier.testTag("capture_type_${type.name.lowercase()}")
                        )
                    }
                }
            }

            if (errorText != null) {
                LifeRadarErrorState(message = errorText!!)
            }

            when (selectedType) {
                CaptureType.TASK -> {
                    LifeRadarFormInput(
                        value = taskTitle,
                        onValueChange = { taskTitle = it; errorText = null },
                        label = "What needs to get done?",
                        placeholder = "e.g., Renew passport, Submit lab report",
                        modifier = Modifier.testTag("task_title_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = projectLabel,
                            onValueChange = { projectLabel = it },
                            label = { Text("Project (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = estimatedMinutesText,
                            onValueChange = { estimatedMinutesText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Est. min") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Text("Priority", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { priority ->
                            FilterChip(
                                selected = selectedPriority == priority,
                                onClick = { selectedPriority = priority },
                                label = { Text(priority.label) }
                            )
                        }
                    }

                    Text("Personal Importance (1–5)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { level ->
                            FilterChip(
                                selected = userImportance == level,
                                onClick = { userImportance = level },
                                label = { Text("$level") }
                            )
                        }
                    }

                    Text("Due Date & Time", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifeRadarDatePickerField(
                            label = "Pick Date",
                            selectedDateMillis = taskDueDateMillis,
                            onDateSelected = { taskDueDateMillis = it },
                            modifier = Modifier.weight(1f)
                        )
                        if (taskDueDateMillis != null) {
                            LifeRadarTimePickerField(
                                label = "Time",
                                minutesOfDay = taskDueTimeMinutes,
                                use24Hour = use24Hour,
                                onTimeSelected = { taskDueTimeMinutes = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    CategoryPickerFlow(
                        categories = categories,
                        selectedId = selectedCategoryId,
                        onSelect = { selectedCategoryId = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Needs advance preparation", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Surface on Radar $prepLeadDays days before due date",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = needsAdvancePrep, onCheckedChange = { needsAdvancePrep = it })
                    }

                    if (needsAdvancePrep) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3, 5, 7).forEach { days ->
                                FilterChip(
                                    selected = prepLeadDays == days,
                                    onClick = { prepLeadDays = days },
                                    label = { Text("${days}d ahead") }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Schedule reminder alert", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Notify 1 hour before due time",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = enableReminder, onCheckedChange = { enableReminder = it })
                    }

                    LifeRadarFormInput(
                        value = taskNotes,
                        onValueChange = { taskNotes = it },
                        label = "Notes (optional)",
                        singleLine = false,
                        minLines = 2
                    )

                    if (editingTask == null) {
                        Text("Subtasks / Steps (optional)", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = subtaskDraft,
                                onValueChange = { subtaskDraft = it },
                                placeholder = { Text("Add a step...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    if (subtaskDraft.trim().isNotBlank()) {
                                        draftSubtasks.add(subtaskDraft.trim())
                                        subtaskDraft = ""
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("Add") }
                        }
                        draftSubtasks.forEachIndexed { idx, step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("• $step", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { draftSubtasks.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove step", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    LifeRadarPrimaryButton(
                        text = if (editingTask != null) "Save Changes" else "Save Task",
                        onClick = {
                            val est = estimatedMinutesText.toIntOrNull()
                            if (taskTitle.trim().isBlank()) {
                                errorText = "Please enter a task title."
                                return@LifeRadarPrimaryButton
                            }
                            if (est == null || est !in 5..720) {
                                errorText = "Estimated duration must be between 5 and 720 minutes."
                                return@LifeRadarPrimaryButton
                            }
                            val resolvedDue = taskDueDateMillis?.let {
                                DateTimeFormatters.combineDateAndTime(it, taskDueTimeMinutes / 60, taskDueTimeMinutes % 60)
                            }
                            val reminderAt = if (enableReminder && resolvedDue != null) {
                                (resolvedDue - TimeUnit.HOURS.toMillis(1)).coerceAtLeast(System.currentTimeMillis() + 60_000L)
                            } else null

                            onSaveTask(
                                editingTask,
                                taskTitle.trim(),
                                taskNotes,
                                selectedCategoryId,
                                selectedPriority,
                                resolvedDue,
                                est,
                                needsAdvancePrep,
                                prepLeadDays,
                                reminderAt,
                                projectLabel,
                                draftSubtasks.toList(),
                                userImportance
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_task_button")
                    )
                }

                CaptureType.REMINDER -> {
                    LifeRadarFormInput(
                        value = reminderTitle,
                        onValueChange = { reminderTitle = it; errorText = null },
                        label = "What should LifeRadar remind you about?",
                        placeholder = "e.g., Call Mom, Take medication, Submit rent",
                        modifier = Modifier.testTag("reminder_title_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifeRadarDatePickerField(
                            label = "Date",
                            selectedDateMillis = reminderDateMillis,
                            onDateSelected = { reminderDateMillis = it ?: System.currentTimeMillis() },
                            allowClear = false,
                            modifier = Modifier.weight(1f)
                        )
                        LifeRadarTimePickerField(
                            label = "Time",
                            minutesOfDay = reminderTimeMinutes,
                            use24Hour = use24Hour,
                            onTimeSelected = { reminderTimeMinutes = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    CategoryPickerFlow(categories, selectedCategoryId) { selectedCategoryId = it }
                    LifeRadarFormInput(
                        value = reminderNotes,
                        onValueChange = { reminderNotes = it },
                        label = "Notes (optional)",
                        singleLine = false,
                        minLines = 2
                    )
                    LifeRadarPrimaryButton(
                        text = "Save Reminder",
                        onClick = {
                            if (reminderTitle.trim().isBlank()) {
                                errorText = "Please enter a reminder title."
                                return@LifeRadarPrimaryButton
                            }
                            val remindAt = DateTimeFormatters.combineDateAndTime(
                                reminderDateMillis ?: System.currentTimeMillis(),
                                reminderTimeMinutes / 60,
                                reminderTimeMinutes % 60
                            )
                            onSaveReminder(reminderTitle.trim(), reminderNotes, selectedCategoryId, remindAt)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_reminder_button")
                    )
                }

                CaptureType.EVENT -> {
                    LifeRadarFormInput(
                        value = eventTitle,
                        onValueChange = { eventTitle = it; errorText = null },
                        label = "Appointment or Event title",
                        placeholder = "e.g., Dentist appointment, Study group",
                        modifier = Modifier.testTag("event_title_input")
                    )
                    LifeRadarFormInput(
                        value = eventLocation,
                        onValueChange = { eventLocation = it },
                        label = "Location or Link (optional)"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LifeRadarDatePickerField(
                            label = "Event Date",
                            selectedDateMillis = eventDateMillis,
                            onDateSelected = { eventDateMillis = it ?: System.currentTimeMillis() },
                            allowClear = false,
                            modifier = Modifier.weight(1f)
                        )
                        LifeRadarTimePickerField(
                            label = "Start",
                            minutesOfDay = eventStartMinutes,
                            use24Hour = use24Hour,
                            onTimeSelected = { eventStartMinutes = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Duration & Alert", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { hrs ->
                            FilterChip(
                                selected = eventDurationHours == hrs,
                                onClick = { eventDurationHours = hrs },
                                label = { Text("${hrs}h") }
                            )
                        }
                        listOf(15, 30, 60).forEach { rem ->
                            FilterChip(
                                selected = eventReminderMins == rem,
                                onClick = { eventReminderMins = rem },
                                label = { Text("-${rem}m alert") }
                            )
                        }
                    }
                    CategoryPickerFlow(categories, selectedCategoryId) { selectedCategoryId = it }
                    LifeRadarFormInput(
                        value = eventNotes,
                        onValueChange = { eventNotes = it },
                        label = "Preparation notes (optional)",
                        singleLine = false,
                        minLines = 2
                    )
                    LifeRadarPrimaryButton(
                        text = "Save Event",
                        onClick = {
                            if (eventTitle.trim().isBlank()) {
                                errorText = "Please enter an event title."
                                return@LifeRadarPrimaryButton
                            }
                            val start = DateTimeFormatters.combineDateAndTime(
                                eventDateMillis ?: System.currentTimeMillis(),
                                eventStartMinutes / 60,
                                eventStartMinutes % 60
                            )
                            val end = start + TimeUnit.HOURS.toMillis(eventDurationHours.toLong())
                            onSaveEvent(
                                eventTitle.trim(),
                                eventNotes,
                                selectedCategoryId,
                                start,
                                end,
                                eventLocation,
                                eventReminderMins
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_event_button")
                    )
                }

                CaptureType.NOTE -> {
                    LifeRadarFormInput(
                        value = noteTitle,
                        onValueChange = { noteTitle = it; errorText = null },
                        label = "Note title",
                        placeholder = "e.g., Reading reflections, Doctor questions",
                        modifier = Modifier.testTag("note_title_input")
                    )
                    LifeRadarFormInput(
                        value = noteContent,
                        onValueChange = { noteContent = it },
                        label = "Details",
                        singleLine = false,
                        minLines = 3
                    )
                    CategoryPickerFlow(categories, selectedCategoryId) { selectedCategoryId = it }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pin note to top", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = notePinned, onCheckedChange = { notePinned = it })
                    }
                    LifeRadarPrimaryButton(
                        text = "Save Note",
                        onClick = {
                            if (noteTitle.trim().isBlank()) {
                                errorText = "Please enter a note title."
                                return@LifeRadarPrimaryButton
                            }
                            onSaveNote(noteTitle.trim(), noteContent, selectedCategoryId, notePinned)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_note_button")
                    )
                }

                CaptureType.GOAL -> {
                    LifeRadarFormInput(
                        value = goalTitle,
                        onValueChange = { goalTitle = it; errorText = null },
                        label = "Goal title",
                        placeholder = "e.g., Run a 10K, Save emergency fund, Finish thesis",
                        modifier = Modifier.testTag("goal_title_input")
                    )
                    LifeRadarFormInput(
                        value = goalDesc,
                        onValueChange = { goalDesc = it },
                        label = "Why this goal matters (optional)",
                        singleLine = false,
                        minLines = 2
                    )
                    LifeRadarDatePickerField(
                        label = "Target Date (optional)",
                        selectedDateMillis = goalTargetDateMillis,
                        onDateSelected = { goalTargetDateMillis = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current Progress", style = MaterialTheme.typography.labelLarge)
                        Text("$goalInitialProgress%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = goalInitialProgress.toFloat(),
                        onValueChange = { goalInitialProgress = (it / 5f).roundToInt() * 5 },
                        valueRange = 0f..100f
                    )
                    CategoryPickerFlow(categories, selectedCategoryId) { selectedCategoryId = it }
                    LifeRadarPrimaryButton(
                        text = "Save Goal",
                        onClick = {
                            if (goalTitle.trim().isBlank()) {
                                errorText = "Please enter a goal title."
                                return@LifeRadarPrimaryButton
                            }
                            onSaveGoal(goalTitle.trim(), goalDesc, selectedCategoryId, goalTargetDateMillis, goalInitialProgress)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_goal_button")
                    )
                }

                CaptureType.HABIT -> {
                    LifeRadarFormInput(
                        value = habitTitle,
                        onValueChange = { habitTitle = it; errorText = null },
                        label = "Daily or Weekly Habit",
                        placeholder = "e.g., 20 min reading, Evening walk, Hydrate",
                        modifier = Modifier.testTag("habit_title_input")
                    )
                    Text("Weekly Frequency Target", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5, 6, 7).forEach { days ->
                            FilterChip(
                                selected = habitTargetDays == days,
                                onClick = { habitTargetDays = days },
                                label = { Text(if (days == 7) "Every day" else "${days}x / week") }
                            )
                        }
                    }
                    CategoryPickerFlow(categories, selectedCategoryId) { selectedCategoryId = it }
                    LifeRadarPrimaryButton(
                        text = "Save Habit",
                        onClick = {
                            if (habitTitle.trim().isBlank()) {
                                errorText = "Please enter a habit name."
                                return@LifeRadarPrimaryButton
                            }
                            onSaveHabit(habitTitle.trim(), selectedCategoryId, habitTargetDays)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_habit_button")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPickerFlow(
    categories: List<LifeCategoryEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    Text("Life Category", style = MaterialTheme.typography.labelLarge)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        categories.take(12).forEach { cat ->
            FilterChip(
                selected = selectedId == cat.id,
                onClick = { onSelect(cat.id) },
                leadingIcon = {
                    Icon(
                        categoryIconFor(cat.iconKey),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(cat.name) }
            )
        }
    }
}
