package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.ui.LifeRadarUiState
import com.example.ui.TaskFilter
import com.example.ui.TaskSort
import com.example.ui.components.CaptureType
import com.example.ui.components.CategoryPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LifeRadarAiEntryButton
import com.example.ui.components.LifeRadarSwipeActionBox
import com.example.ui.components.NoteCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.TaskListItemCard
import com.example.ui.theme.LocalLifeRadarColors

@Composable
fun TasksScreen(
    uiState: LifeRadarUiState,
    selectedFilter: TaskFilter,
    selectedSort: TaskSort,
    selectedCategoryId: Long?,
    onOpenAssistant: () -> Unit,
    onSelectFilter: (TaskFilter) -> Unit,
    onSelectSort: (TaskSort) -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onQuickCapture: (CaptureType) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSelectTask: (TaskWithSubtasks) -> Unit,
    onToggleNotePinned: (NoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryById = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var sectionIndex by remember { mutableIntStateOf(0) }
    val use24Hour = uiState.preferences.use24HourFormat

    val now = System.currentTimeMillis()
    val endToday = DateTimeFormatters.endOfDayMillis(now)

    val filteredTasks = remember(uiState.tasks, selectedFilter, selectedSort, selectedCategoryId) {
        val byFilter = uiState.tasks.filter { item ->
            val t = item.task
            val matchesCategory = selectedCategoryId == null || t.categoryId == selectedCategoryId
            val matchesFilter = when (selectedFilter) {
                TaskFilter.ACTIVE -> !t.isCompleted
                TaskFilter.TODAY -> !t.isCompleted && t.dueAtMillis != null && t.dueAtMillis <= endToday
                TaskFilter.OVERDUE -> !t.isCompleted && t.dueAtMillis != null && t.dueAtMillis < now
                TaskFilter.HIGH_PRIORITY -> !t.isCompleted && (t.priority == TaskPriority.HIGH || t.priority == TaskPriority.CRITICAL)
                TaskFilter.COMPLETED -> t.isCompleted
                TaskFilter.ALL -> true
            }
            matchesCategory && matchesFilter
        }
        when (selectedSort) {
            TaskSort.SMART -> byFilter.sortedWith(
                compareBy<TaskWithSubtasks> { it.task.isCompleted }
                    .thenByDescending { it.task.priorityLevel }
                    .thenBy { it.task.dueAtMillis ?: Long.MAX_VALUE }
            )
            TaskSort.DUE_DATE -> byFilter.sortedWith(
                compareBy<TaskWithSubtasks> { it.task.isCompleted }
                    .thenBy { it.task.dueAtMillis ?: Long.MAX_VALUE }
            )
            TaskSort.RECENT -> byFilter.sortedByDescending { it.task.createdAtMillis }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("tasks_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tasks & Notes", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${uiState.snapshot.activeTaskCount} active tasks • ${uiState.notes.size} notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LifeRadarAiEntryButton(onClick = onOpenAssistant)
                }
            }

            item {
                val tabs = listOf("Tasks (${filteredTasks.size})", "Notes (${uiState.notes.size})")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = sectionIndex == idx,
                            onClick = { sectionIndex = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size)
                        ) { Text(label) }
                    }
                }
            }

            if (sectionIndex == 0) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Swipe right to complete • left to delete", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Box {
                            OutlinedButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(selectedSort.label)
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                TaskSort.entries.forEach { sort ->
                                    DropdownMenuItem(
                                        text = { Text(sort.label) },
                                        onClick = {
                                            onSelectSort(sort)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TaskFilter.entries) { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { onSelectFilter(filter) },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                if (uiState.visibleCategories.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { onSelectCategory(null) },
                                    label = { Text("All Areas") }
                                )
                            }
                            items(uiState.visibleCategories, key = { "cat_filter_${it.id}" }) { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = { onSelectCategory(cat.id) },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.CheckCircle,
                            title = "No tasks match this filter",
                            subtitle = if (selectedFilter == TaskFilter.COMPLETED) {
                                "Completed tasks will appear here as you finish them."
                            } else {
                                "Create a task with priorities, deadlines, subtasks, and advance preparation alerts."
                            },
                            actionLabel = "Add Task",
                            onAction = { onQuickCapture(CaptureType.TASK) }
                        )
                    }
                } else {
                    items(filteredTasks, key = { "task_row_${it.task.id}" }) { item ->
                        LifeRadarSwipeActionBox(
                            onSwipeComplete = { onToggleTask(item.task) },
                            onSwipeDelete = { onDeleteTask(item.task.id) }
                        ) {
                            TaskListItemCard(
                                item = item,
                                category = categoryById[item.task.categoryId],
                                use24Hour = use24Hour,
                                onToggleComplete = { onToggleTask(item.task) },
                                onClick = { onSelectTask(item) }
                            )
                        }
                    }
                }
            } else {
                if (uiState.notes.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.StickyNote2,
                            title = "No personal notes yet",
                            subtitle = "Capture meeting takeaways, study notes, ideas, or reference lists locally on your device.",
                            actionLabel = "Add Note",
                            onAction = { onQuickCapture(CaptureType.NOTE) }
                        )
                    }
                } else {
                    items(uiState.notes, key = { "note_row_${it.id}" }) { note ->
                        NoteCard(
                            note = note,
                            category = categoryById[note.categoryId],
                            onTogglePin = { onToggleNotePinned(note) },
                            onDelete = { onDeleteNote(note.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailBottomSheet(
    item: TaskWithSubtasks,
    category: LifeCategoryEntity?,
    use24Hour: Boolean = true,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onToggleComplete: () -> Unit,
    onRescheduleToday: () -> Unit,
    onRescheduleTomorrow: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit,
    onDeleteTask: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val task = item.task
    var newSubtaskTitle by remember { mutableStateOf("") }
    val radarColors = LocalLifeRadarColors.current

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriorityBadge(priority = task.priority)
                if (category != null) CategoryPill(category = category)
                Text(
                    text = DateTimeFormatters.formatDuration(task.estimatedMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Due: ${DateTimeFormatters.formatRelativeDue(task.dueAtMillis, use24Hour = use24Hour)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (task.projectLabel.isNotBlank()) {
                Text(
                    text = "Project: ${task.projectLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (task.notes.isNotBlank()) {
                Text(
                    text = task.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(if (task.isCompleted) "Reopen" else "Mark Done")
                }
                OutlinedButton(
                    onClick = onRescheduleToday,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Today") }
                OutlinedButton(
                    onClick = onRescheduleTomorrow,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Tomorrow") }
            }

            HorizontalDivider()

            Text(
                text = "Subtasks (${item.completedSubtaskCount}/${item.subtasks.size})",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    placeholder = { Text("Add a concrete step...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_subtask_input")
                )
                Button(
                    onClick = {
                        if (newSubtaskTitle.trim().isNotBlank()) {
                            onAddSubtask(newSubtaskTitle.trim())
                            newSubtaskTitle = ""
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_subtask_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add step")
                }
            }

            if (item.subtasks.isEmpty()) {
                Text(
                    text = "No subtasks yet. Break larger tasks into concrete steps to reduce friction.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                item.subtasks.sortedBy { it.sortOrder }.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleSubtask(sub) }) {
                            Icon(
                                imageVector = if (sub.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (sub.isCompleted) "Mark step incomplete" else "Complete step",
                                tint = if (sub.isCompleted) radarColors.calmSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteSubtask(sub.id) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete step",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        onDeleteTask()
                        onDismiss()
                    }
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Task", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
