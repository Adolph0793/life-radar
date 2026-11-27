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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.ui.LifeRadarUiState
import com.example.ui.components.CaptureType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EventCard
import com.example.ui.components.LifeRadarAiEntryButton
import com.example.ui.components.LifeRadarSecondaryButton
import com.example.ui.components.LifeRadarSectionHeader
import com.example.ui.components.ReminderCard
import com.example.ui.components.TaskListItemCard
import com.example.ui.theme.LocalLifeRadarColors
import java.util.concurrent.TimeUnit

@Composable
fun CalendarScreen(
    uiState: LifeRadarUiState,
    onOpenAssistant: () -> Unit,
    onQuickCapture: (CaptureType) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSelectTask: (TaskWithSubtasks) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val use24Hour = uiState.preferences.use24HourFormat
    val categoryById = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    val todayStart = remember { DateTimeFormatters.startOfDayMillis() }

    val dayOffsets = remember { (-2..13).toList() }
    val selectedDayStart = todayStart + TimeUnit.DAYS.toMillis(selectedDayOffset.toLong())
    val selectedDayEnd = DateTimeFormatters.endOfDayMillis(selectedDayStart)

    val dayEvents = remember(uiState.events, selectedDayStart) {
        uiState.events
            .filter { it.startAtMillis in selectedDayStart..selectedDayEnd }
            .sortedBy { it.startAtMillis }
    }

    val hasOverlapConflict = remember(dayEvents) {
        dayEvents.zipWithNext().any { (first, second) -> first.endAtMillis > second.startAtMillis }
    }

    val dayTasks = remember(uiState.tasks, selectedDayStart) {
        uiState.tasks
            .filter { item ->
                val due = item.task.dueAtMillis
                due != null && due in selectedDayStart..selectedDayEnd
            }
            .sortedBy { it.task.dueAtMillis }
    }

    val dayReminders = remember(uiState.reminders, selectedDayStart) {
        uiState.reminders
            .filter { it.remindAtMillis in selectedDayStart..selectedDayEnd }
            .sortedBy { it.remindAtMillis }
    }

    val totalItemsForDay = dayEvents.size + dayTasks.size + dayReminders.size
    val extended = LocalLifeRadarColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("calendar_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Calendar & Agenda", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${DateTimeFormatters.formatHeaderDate(selectedDayStart)} • Week starts ${uiState.preferences.weekStartDay}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LifeRadarAiEntryButton(onClick = onOpenAssistant)
                }
            }

            // Scrollable Day Strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dayOffsets) { offset ->
                        val dayMillis = todayStart + TimeUnit.DAYS.toMillis(offset.toLong())
                        val dayEnd = DateTimeFormatters.endOfDayMillis(dayMillis)
                        val count = uiState.events.count { it.startAtMillis in dayMillis..dayEnd } +
                            uiState.tasks.count { !it.task.isCompleted && (it.task.dueAtMillis ?: -1L) in dayMillis..dayEnd } +
                            uiState.reminders.count { !it.isDone && it.remindAtMillis in dayMillis..dayEnd }
                        val selected = offset == selectedDayOffset

                        Surface(
                            onClick = { selectedDayOffset = offset },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else if (offset == 0) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("calendar_day_$offset")
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (offset == 0) "TODAY" else DateTimeFormatters.formatDayOfWeekShort(dayMillis).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateTimeFormatters.formatDayNumber(dayMillis),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (count > 0) "$count" else "·",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    else if (count > 0) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LifeRadarSecondaryButton(
                        text = "Add Event",
                        icon = Icons.Outlined.Event,
                        onClick = { onQuickCapture(CaptureType.EVENT) },
                        modifier = Modifier.weight(1f)
                    )
                    LifeRadarSecondaryButton(
                        text = "Add Reminder",
                        icon = Icons.Outlined.NotificationsActive,
                        onClick = { onQuickCapture(CaptureType.REMINDER) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (hasOverlapConflict) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = extended.dueToday.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, extended.dueToday.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = extended.dueToday)
                            Text(
                                text = "Schedule conflict detected: two or more events overlap on this day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (totalItemsForDay == 0) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CalendarMonth,
                        title = "Open day on your agenda",
                        subtitle = "No events, dated tasks, or reminders scheduled for ${DateTimeFormatters.formatShortDate(selectedDayStart)}.",
                        actionLabel = "Schedule Event",
                        onAction = { onQuickCapture(CaptureType.EVENT) }
                    )
                }
            } else {
                if (dayEvents.isNotEmpty()) {
                    item {
                        LifeRadarSectionHeader(title = "Events & Appointments (${dayEvents.size})")
                    }
                    items(dayEvents, key = { "cal_ev_${it.id}" }) { ev ->
                        EventCard(
                            event = ev,
                            category = categoryById[ev.categoryId],
                            use24Hour = use24Hour,
                            onDelete = { onDeleteEvent(ev.id) }
                        )
                    }
                }

                if (dayReminders.isNotEmpty()) {
                    item {
                        LifeRadarSectionHeader(title = "Reminders (${dayReminders.size})")
                    }
                    items(dayReminders, key = { "cal_rem_${it.id}" }) { rem ->
                        ReminderCard(
                            reminder = rem,
                            category = categoryById[rem.categoryId],
                            use24Hour = use24Hour,
                            onToggleDone = { onToggleReminder(rem) },
                            onDelete = { onDeleteReminder(rem.id) }
                        )
                    }
                }

                if (dayTasks.isNotEmpty()) {
                    item {
                        LifeRadarSectionHeader(title = "Tasks Due (${dayTasks.size})")
                    }
                    items(dayTasks, key = { "cal_task_${it.task.id}" }) { task ->
                        TaskListItemCard(
                            item = task,
                            category = categoryById[task.task.categoryId],
                            use24Hour = use24Hour,
                            onToggleComplete = { onToggleTask(task.task) },
                            onClick = { onSelectTask(task) }
                        )
                    }
                }
            }
        }
    }
}
