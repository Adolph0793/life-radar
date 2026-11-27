package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.ui.LifeRadarUiState
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LifeRadarSearchBar
import com.example.ui.components.TaskListItemCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    uiState: LifeRadarUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSelectTask: (TaskWithSubtasks) -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryById = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val trimmed = query.trim()
    val use24Hour = uiState.preferences.use24HourFormat

    val matchingTasks = remember(uiState.tasks, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else uiState.tasks.filter { item ->
            item.task.title.contains(trimmed, ignoreCase = true) ||
                item.task.notes.contains(trimmed, ignoreCase = true) ||
                item.task.projectLabel.contains(trimmed, ignoreCase = true) ||
                item.subtasks.any { it.title.contains(trimmed, ignoreCase = true) }
        }
    }
    val matchingEvents = remember(uiState.events, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else uiState.events.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.location.contains(trimmed, ignoreCase = true) ||
                it.notes.contains(trimmed, ignoreCase = true)
        }
    }
    val matchingReminders = remember(uiState.reminders, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else uiState.reminders.filter {
            it.title.contains(trimmed, ignoreCase = true) || it.notes.contains(trimmed, ignoreCase = true)
        }
    }
    val matchingGoals = remember(uiState.goals, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else uiState.goals.filter {
            it.title.contains(trimmed, ignoreCase = true) || it.description.contains(trimmed, ignoreCase = true)
        }
    }
    val matchingNotes = remember(uiState.notes, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else uiState.notes.filter {
            it.title.contains(trimmed, ignoreCase = true) || it.content.contains(trimmed, ignoreCase = true)
        }
    }
    val matchingHabits = remember(uiState.habits, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else uiState.habits.filter { it.title.contains(trimmed, ignoreCase = true) }
    }
    val matchingCategories = remember(uiState.categories, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else uiState.categories.filter { it.name.contains(trimmed, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Universal Search") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LifeRadarSearchBar(
                        query = query,
                        onQueryChange = onQueryChange,
                        placeholder = "Search tasks, reminders, events, notes, goals, habits...",
                        modifier = Modifier.testTag("universal_search_input")
                    )
                }

                if (trimmed.isBlank()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Search,
                            title = "Search everything in LifeRadar",
                            subtitle = "Instant offline search across tasks, subtasks, reminders, events, notes, goals, habits, and life categories."
                        )
                    }
                } else {
                    val total = matchingTasks.size + matchingEvents.size + matchingReminders.size +
                        matchingGoals.size + matchingNotes.size + matchingHabits.size + matchingCategories.size
                    if (total == 0) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Search,
                                title = "No matches for \"$trimmed\"",
                                subtitle = "Try a shorter keyword, project label, or category name."
                            )
                        }
                    } else {
                        if (matchingTasks.isNotEmpty()) {
                            item { Text("Tasks (${matchingTasks.size})", style = MaterialTheme.typography.titleSmall) }
                            items(matchingTasks, key = { "sr_task_${it.task.id}" }) { item ->
                                TaskListItemCard(
                                    item = item,
                                    category = categoryById[item.task.categoryId],
                                    use24Hour = use24Hour,
                                    onToggleComplete = { onToggleTask(item.task) },
                                    onClick = { onSelectTask(item) }
                                )
                            }
                        }

                        if (matchingReminders.isNotEmpty()) {
                            item { Text("Reminders (${matchingReminders.size})", style = MaterialTheme.typography.titleSmall) }
                            items(matchingReminders, key = { "sr_rem_${it.id}" }) { r ->
                                SimpleSearchResultRow(
                                    icon = Icons.Outlined.NotificationsActive,
                                    title = r.title,
                                    subtitle = DateTimeFormatters.formatRelativeDue(r.remindAtMillis, use24Hour = use24Hour)
                                )
                            }
                        }

                        if (matchingEvents.isNotEmpty()) {
                            item { Text("Events (${matchingEvents.size})", style = MaterialTheme.typography.titleSmall) }
                            items(matchingEvents, key = { "sr_ev_${it.id}" }) { ev ->
                                SimpleSearchResultRow(
                                    icon = Icons.Outlined.Event,
                                    title = ev.title,
                                    subtitle = "${DateTimeFormatters.formatShortDate(ev.startAtMillis)} • ${DateTimeFormatters.formatTime(ev.startAtMillis, use24Hour)}"
                                )
                            }
                        }

                        if (matchingGoals.isNotEmpty()) {
                            item { Text("Goals (${matchingGoals.size})", style = MaterialTheme.typography.titleSmall) }
                            items(matchingGoals, key = { "sr_goal_${it.id}" }) { g ->
                                SimpleSearchResultRow(
                                    icon = Icons.Outlined.Flag,
                                    title = g.title,
                                    subtitle = "${g.progressPercent}% progress"
                                )
                            }
                        }

                        if (matchingNotes.isNotEmpty()) {
                            item { Text("Notes (${matchingNotes.size})", style = MaterialTheme.typography.titleSmall) }
                            items(matchingNotes, key = { "sr_note_${it.id}" }) { n ->
                                SimpleSearchResultRow(
                                    icon = Icons.Outlined.StickyNote2,
                                    title = n.title,
                                    subtitle = n.content.take(80)
                                )
                            }
                        }

                        if (matchingHabits.isNotEmpty()) {
                            item { Text("Habits (${matchingHabits.size})", style = MaterialTheme.typography.titleSmall) }
                            items(matchingHabits, key = { "sr_hab_${it.id}" }) { h ->
                                SimpleSearchResultRow(
                                    icon = Icons.Outlined.LocalFireDepartment,
                                    title = h.title,
                                    subtitle = "Streak: ${h.currentStreak}d • Target: ${h.targetDaysPerWeek}x/week"
                                )
                            }
                        }

                        if (matchingCategories.isNotEmpty()) {
                            item { Text("Categories (${matchingCategories.size})", style = MaterialTheme.typography.titleSmall) }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    matchingCategories.take(6).forEach { cat -> CategoryPill(category = cat) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleSearchResultRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
