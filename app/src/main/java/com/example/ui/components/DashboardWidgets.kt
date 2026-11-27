package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DailyBriefingData
import com.example.domain.DashboardModel
import com.example.domain.DateTimeFormatters
import com.example.domain.DayTimelineItem
import com.example.domain.ProgressSummaryData
import com.example.domain.RadarAlertType
import com.example.domain.RadarSummaryAlert
import com.example.domain.RankedPriorityTask
import com.example.domain.TimelineItemStatus
import com.example.domain.TimelineItemType
import com.example.ui.ActiveFocusSession
import com.example.ui.theme.LocalLifeRadarColors
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

// ============================================================================
// 1. HEADER — Greeting (time + language), Date, Avatar, Notifications, AI
// ============================================================================

@Composable
fun DashboardHeader(
    displayName: String,
    profilePhotoPath: String,
    languageName: String,
    nowMillis: Long,
    notificationBadgeCount: Int,
    onOpenProfile: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember(nowMillis, languageName) {
        DateTimeFormatters.greetingForCurrentTime(nowMillis, languageName)
    }
    val subtitle = remember(nowMillis, languageName) {
        DateTimeFormatters.greetingSubtitle(nowMillis, languageName)
    }
    val headerDate = remember(nowMillis) { DateTimeFormatters.formatHeaderDate(nowMillis) }
    val photoFile = remember(profilePhotoPath) {
        profilePhotoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val initials = remember(displayName) {
        displayName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "LR" }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_header"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onOpenProfile,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
            modifier = Modifier
                .size(48.dp)
                .testTag("dashboard_avatar_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (photoFile != null) {
                    AsyncImage(
                        model = photoFile,
                        contentDescription = "Open Profile",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headerDate.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (displayName.isNotBlank()) "$greeting, $displayName" else greeting,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_search_button")
            ) {
                Icon(Icons.Outlined.Search, contentDescription = "Universal Search")
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dashboard_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (notificationBadgeCount > 0) {
                            Badge { Text(notificationBadgeCount.coerceAtMost(99).toString()) }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (notificationBadgeCount > 0) Icons.Outlined.NotificationsActive else Icons.Outlined.Notifications,
                        contentDescription = "Notifications and Alerts"
                    )
                }
            }
            LifeRadarAiEntryButton(onClick = onOpenAssistant)
        }
    }
}

// ============================================================================
// ACTIVE FOCUS TIMER BANNER ("Start task")
// ============================================================================

@Composable
fun ActiveFocusBannerCard(
    session: ActiveFocusSession,
    onTogglePause: () -> Unit,
    onComplete: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalLifeRadarColors.current
    val targetSeconds = (session.targetMinutes * 60).coerceAtLeast(60)
    val progress = (session.elapsedSeconds.toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
    val mins = session.elapsedSeconds / 60
    val secs = session.elapsedSeconds % 60
    val formatted = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_focus_banner"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (session.isRunning) "FOCUS SESSION ACTIVE" else "FOCUS SESSION PAUSED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = session.taskTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$formatted / ${session.targetMinutes}m",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            LifeRadarProgressIndicator(progress = progress, color = MaterialTheme.colorScheme.primary)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (session.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (session.isRunning) "Pause" else "Resume")
                }
                LifeRadarPrimaryButton(
                    text = "Done",
                    onClick = onComplete,
                    icon = Icons.Rounded.Check,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Rounded.Stop,
                        contentDescription = "Stop focus session",
                        tint = extended.overdue
                    )
                }
            }
        }
    }
}

// ============================================================================
// 2. DAILY BRIEFING CARD
// ============================================================================

@Composable
fun DailyBriefingCard(
    briefing: DailyBriefingData,
    use24Hour: Boolean,
    onViewFullBriefing: () -> Unit,
    onRefresh: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenRadar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalLifeRadarColors.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_briefing_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Outlined.Radar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "DAILY BRIEFING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Updated ${DateTimeFormatters.formatTime(briefing.lastRefreshedMillis, use24Hour)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("briefing_refresh_button")
                ) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Refresh Daily Briefing",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Text(
                text = briefing.headline,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = briefing.summaryLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Accurate telemetry tiles (no fabricated figures)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BriefingStatTile(
                    label = "Events",
                    value = briefing.scheduledEventsCount.toString(),
                    accent = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenCalendar,
                    modifier = Modifier.weight(1f)
                )
                BriefingStatTile(
                    label = "Important",
                    value = briefing.importantTasksCount.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onOpenTasks,
                    modifier = Modifier.weight(1f)
                )
                BriefingStatTile(
                    label = "Overdue",
                    value = briefing.overdueTasksCount.toString(),
                    accent = if (briefing.overdueTasksCount > 0) extended.overdue else extended.calmSuccess,
                    onClick = onOpenRadar,
                    modifier = Modifier.weight(1f)
                )
                BriefingStatTile(
                    label = "Deadlines",
                    value = briefing.upcomingDeadlinesCount.toString(),
                    accent = if (briefing.upcomingDeadlinesCount > 0) extended.dueToday else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onOpenRadar,
                    modifier = Modifier.weight(1f)
                )
            }

            if (briefing.remainingFreeMinutes != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Remaining free time today",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = DateTimeFormatters.formatDuration(briefing.remainingFreeMinutes),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LifeRadarPrimaryButton(
                    text = "View Full Briefing",
                    onClick = onViewFullBriefing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("view_full_briefing_button")
                )
                LifeRadarSecondaryButton(
                    text = "Refresh",
                    onClick = onRefresh,
                    icon = Icons.Outlined.Refresh
                )
            }
        }
    }
}

@Composable
private fun BriefingStatTile(
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ============================================================================
// 7. QUICK ACTIONS STRIP (7 actions)
// ============================================================================

private data class QuickActionItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun QuickActionsStrip(
    onAddTask: () -> Unit,
    onAddReminder: () -> Unit,
    onAddEvent: () -> Unit,
    onAddNote: () -> Unit,
    onAddHabit: () -> Unit,
    onAskAi: () -> Unit,
    onStartPlanning: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalLifeRadarColors.current
    val actions = listOf(
        QuickActionItem("qa_task", "Add task", Icons.Outlined.CheckCircle, MaterialTheme.colorScheme.primary, onAddTask),
        QuickActionItem("qa_plan", "Start planning", Icons.Outlined.Tune, MaterialTheme.colorScheme.secondary, onStartPlanning),
        QuickActionItem("qa_ai", "Ask AI", Icons.Outlined.AutoAwesome, extended.aiAccent, onAskAi),
        QuickActionItem("qa_reminder", "Add reminder", Icons.Outlined.NotificationsActive, extended.dueToday, onAddReminder),
        QuickActionItem("qa_event", "Add event", Icons.Outlined.CalendarMonth, MaterialTheme.colorScheme.secondary, onAddEvent),
        QuickActionItem("qa_note", "Add note", Icons.Outlined.StickyNote2, extended.calmSuccess, onAddNote),
        QuickActionItem("qa_habit", "Add habit", Icons.Outlined.LocalFireDepartment, extended.dueToday, onAddHabit)
    )

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_actions_strip"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(actions, key = { it.id }) { action ->
            Surface(
                onClick = action.onClick,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(action.id)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = action.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

// ============================================================================
// 3. TODAY'S PRIORITIES CARD (Rank + Complete/Start/Edit/Postpone/Details)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PriorityTaskCard(
    rankIndex: Int,
    ranked: RankedPriorityTask,
    category: LifeCategoryEntity?,
    use24Hour: Boolean,
    isCurrentlyFocused: Boolean,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onPostpone: () -> Unit,
    onStartTask: () -> Unit,
    onViewDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val task = ranked.taskWithSubtasks.task
    val extended = LocalLifeRadarColors.current
    val reducedMotion = LocalReducedMotion.current
    var completingFeedback by remember(task.id, task.isCompleted) { mutableStateOf(false) }

    LaunchedEffect(completingFeedback) {
        if (completingFeedback) {
            delay(if (reducedMotion) 0L else 240L)
            onToggleComplete()
            completingFeedback = false
        }
    }

    val isVisualCompleted = task.isCompleted || completingFeedback
    val scale by animateFloatAsState(
        targetValue = if (completingFeedback && !reducedMotion) 0.97f else 1f,
        animationSpec = tween(180),
        label = "taskCompleteScale"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isVisualCompleted -> extended.calmSuccess
            isCurrentlyFocused -> MaterialTheme.colorScheme.primary
            rankIndex == 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(220),
        label = "taskBorderColor"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(onClick = onViewDetails)
            .testTag("priority_task_card_${task.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (rankIndex == 0 || isCurrentlyFocused) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    onClick = { completingFeedback = true },
                    shape = CircleShape,
                    color = if (isVisualCompleted) extended.calmSuccess else Color.Transparent,
                    border = BorderStroke(
                        width = 2.dp,
                        color = if (isVisualCompleted) extended.calmSuccess else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("priority_complete_${task.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isVisualCompleted) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Mark complete",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "${rankIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isVisualCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (isVisualCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PriorityBadge(priority = task.priority)
                        if (category != null) CategoryPill(category = category)
                        Text(
                            text = DateTimeFormatters.formatRelativeDue(task.dueAtMillis, use24Hour = use24Hour),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• ${DateTimeFormatters.formatDuration(task.estimatedMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (ranked.reasons.isNotEmpty()) {
                        Text(
                            text = "Ranked #${rankIndex + 1} (${ranked.score}) • ${ranked.reasons.joinToString(" • ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Action row: Start task, Postpone, Edit, Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onStartTask,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("priority_start_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Start task",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isCurrentlyFocused) "Active" else "Start",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                TextButton(
                    onClick = onPostpone,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Postpone", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onViewDetails,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Details", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

// ============================================================================
// 4. DAY TIMELINE CARD (with Current Time Marker + Calm Empty Calendar State)
// ============================================================================

@Composable
fun DayTimelineCard(
    timeline: List<DayTimelineItem>,
    hasEventsToday: Boolean,
    nowMillis: Long,
    use24Hour: Boolean,
    onOpenCalendar: () -> Unit,
    onAddEvent: () -> Unit,
    onClickTimelineItem: (DayTimelineItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalLifeRadarColors.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("day_timeline_card"),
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
                Column {
                    Text("Day Timeline", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Events, scheduled tasks, breaks, deadlines & habits",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenCalendar) {
                    Text("Calendar")
                }
            }

            if (!hasEventsToday) {
                Surface(
                    onClick = onAddEvent,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Calm calendar today",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "No scheduled meetings or appointments. Tap to add an event if needed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Add event",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (timeline.isEmpty()) {
                CurrentTimeMarkerRow(nowMillis = nowMillis, use24Hour = use24Hour)
            } else {
                var nowMarkerRendered = false
                timeline.take(8).forEach { item ->
                    if (!nowMarkerRendered && item.timeMillis > nowMillis) {
                        CurrentTimeMarkerRow(nowMillis = nowMillis, use24Hour = use24Hour)
                        nowMarkerRendered = true
                    }
                    TimelineEntryRow(
                        item = item,
                        use24Hour = use24Hour,
                        extendedOverdue = extended.overdue,
                        extendedSuccess = extended.calmSuccess,
                        extendedWarning = extended.dueToday,
                        onClick = { onClickTimelineItem(item) }
                    )
                }
                if (!nowMarkerRendered) {
                    CurrentTimeMarkerRow(nowMillis = nowMillis, use24Hour = use24Hour)
                }
            }
        }
    }
}

@Composable
private fun CurrentTimeMarkerRow(nowMillis: Long, use24Hour: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.secondary
        ) {
            Text(
                text = "NOW • ${DateTimeFormatters.formatTime(nowMillis, use24Hour)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.5.dp,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun TimelineEntryRow(
    item: DayTimelineItem,
    use24Hour: Boolean,
    extendedOverdue: Color,
    extendedSuccess: Color,
    extendedWarning: Color,
    onClick: () -> Unit
) {
    val statusColor = when (item.status) {
        TimelineItemStatus.COMPLETED -> extendedSuccess
        TimelineItemStatus.ACTIVE -> MaterialTheme.colorScheme.primary
        TimelineItemStatus.UPCOMING -> MaterialTheme.colorScheme.secondary
        TimelineItemStatus.OVERDUE -> extendedOverdue
    }
    val typeIcon = when (item.type) {
        TimelineItemType.EVENT -> Icons.Outlined.CalendarMonth
        TimelineItemType.TASK -> Icons.Outlined.TaskAlt
        TimelineItemType.BREAK -> Icons.Rounded.Coffee
        TimelineItemType.DEADLINE -> Icons.Outlined.Flag
        TimelineItemType.HABIT -> Icons.Outlined.LocalFireDepartment
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (item.status == TimelineItemStatus.ACTIVE) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = DateTimeFormatters.formatTime(item.timeMillis, use24Hour),
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
                modifier = Modifier.width(56.dp)
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(statusColor, CircleShape)
            )
            Icon(
                imageVector = typeIcon,
                contentDescription = null,
                tint = if (item.type == TimelineItemType.DEADLINE) extendedWarning else statusColor,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (item.status == TimelineItemStatus.COMPLETED) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (item.status == TimelineItemStatus.COMPLETED) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusColor.copy(alpha = 0.15f)
            ) {
                Text(
                    text = item.status.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

// ============================================================================
// 5. RADAR SUMMARY WIDGET (Each alert opens the relevant item)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadarSummaryWidget(
    dashboard: DashboardModel,
    onOpenRadar: () -> Unit,
    onAlertClick: (RadarSummaryAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalLifeRadarColors.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("radar_summary_widget"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (dashboard.radarAlerts.isNotEmpty()) extended.dueToday.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                    Icon(
                        Icons.Outlined.Radar,
                        contentDescription = null,
                        tint = if (dashboard.radarAlerts.isNotEmpty()) extended.dueToday else extended.calmSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("LifeRadar Summary", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = onOpenRadar) { Text("Full Radar") }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RadarCountPill("Overdue", dashboard.overdueAlertCount, extended.overdue)
                RadarCountPill("Deadlines", dashboard.deadlineAlertCount, extended.dueToday)
                RadarCountPill("Conflicts", dashboard.conflictAlertCount, extended.overdue)
                RadarCountPill("Prep", dashboard.prepAlertCount, extended.aiAccent)
                RadarCountPill("Reminders", dashboard.reminderAlertCount, MaterialTheme.colorScheme.secondary)
                RadarCountPill("High Priority", dashboard.highPriorityAlertCount, MaterialTheme.colorScheme.primary)
            }

            if (dashboard.radarAlerts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.calmSuccess.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = extended.calmSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "All clear — no overdue items, schedule conflicts, or missing prep detected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                dashboard.radarAlerts.take(5).forEach { alert ->
                    val accent = when (alert.type) {
                        RadarAlertType.OVERDUE, RadarAlertType.CONFLICT -> extended.overdue
                        RadarAlertType.DEADLINE -> extended.dueToday
                        RadarAlertType.MISSING_PREP -> extended.aiAccent
                        RadarAlertType.REMINDER -> MaterialTheme.colorScheme.secondary
                        RadarAlertType.HIGH_PRIORITY -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        onClick = { onAlertClick(alert) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("radar_alert_${alert.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = alert.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${alert.type.label} • ${alert.detail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun RadarCountPill(label: String, count: Int, accent: Color) {
    val active = count > 0
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

// ============================================================================
// 6. PROGRESS SUMMARY CARD (Accurate persisted metrics with animation)
// ============================================================================

@Composable
fun ProgressSummaryCard(
    progress: ProgressSummaryData,
    onOpenTasks: () -> Unit,
    onOpenRadar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalLifeRadarColors.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("progress_summary_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Progress Summary", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenTasks) { Text("View Tasks") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LifeRadarProgressRing(
                    progress = progress.todayTaskFraction,
                    centerLabel = "${(progress.todayTaskFraction * 100).toInt()}%",
                    color = extended.calmSuccess,
                    size = 76.dp,
                    strokeWidth = 7.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProgressMetricBar(
                        label = "Today's Tasks",
                        valueText = "${progress.completedTodayCount} done • ${progress.remainingTodayCount} left",
                        fraction = progress.todayTaskFraction,
                        color = extended.calmSuccess,
                        onClick = onOpenTasks
                    )
                    ProgressMetricBar(
                        label = "Habits Today",
                        valueText = if (progress.habitsTotal == 0) "No habits yet" else "${progress.habitsDoneToday}/${progress.habitsTotal}",
                        fraction = progress.habitFraction,
                        color = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenRadar
                    )
                }
            }

            ProgressMetricBar(
                label = "Goal Progress",
                valueText = if (progress.activeGoalsCount == 0 && progress.averageGoalProgressPercent == 0) {
                    "No active goals"
                } else {
                    "${progress.averageGoalProgressPercent}% avg across goals"
                },
                fraction = progress.goalFraction,
                color = extended.aiAccent,
                onClick = onOpenRadar
            )

            ProgressMetricBar(
                label = "Weekly Progress (7d)",
                valueText = if (progress.weeklyTotalCount == 0) {
                    "0 tasks tracked this week"
                } else {
                    "${progress.weeklyCompletedCount} / ${progress.weeklyTotalCount} completed"
                },
                fraction = progress.weeklyFraction,
                color = MaterialTheme.colorScheme.primary,
                onClick = onOpenTasks
            )
        }
    }
}

@Composable
private fun ProgressMetricBar(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LifeRadarProgressIndicator(progress = fraction, color = color)
    }
}

// ============================================================================
// 8. DAILY ENERGY AND BALANCE CARD (Optional, Private, Non-Medical)
// ============================================================================

@Composable
fun DailyBalanceCheckInCard(
    todayCheckIn: DailyCheckInEntity?,
    onSaveCheckIn: (energy: Int?, mood: Int?, stress: Int?, satisfaction: Int?) -> Unit,
    onHideCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(todayCheckIn == null) }
    val energy = todayCheckIn?.energyLevel
    val mood = todayCheckIn?.moodLevel
    val stress = todayCheckIn?.stressLevel
    val satisfaction = todayCheckIn?.satisfactionLevel
    val extended = LocalLifeRadarColors.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_balance_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Outlined.SelfImprovement,
                        contentDescription = null,
                        tint = extended.calmSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text("Daily Energy & Balance", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (todayCheckIn != null) {
                                "Energy ${energy ?: "–"}/5 • Mood ${mood ?: "–"}/5 • Stress ${stress ?: "–"}/5"
                            } else {
                                "Optional private check-in"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onHideCard) {
                    Icon(
                        Icons.Outlined.VisibilityOff,
                        contentDescription = "Hide Daily Balance card",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BalanceScaleRow(
                        label = "Energy",
                        selected = energy,
                        accent = MaterialTheme.colorScheme.secondary,
                        onSelect = { onSaveCheckIn(it, mood, stress, satisfaction) }
                    )
                    BalanceScaleRow(
                        label = "Mood",
                        selected = mood,
                        accent = extended.calmSuccess,
                        onSelect = { onSaveCheckIn(energy, it, stress, satisfaction) }
                    )
                    BalanceScaleRow(
                        label = "Stress",
                        selected = stress,
                        accent = extended.dueToday,
                        onSelect = { onSaveCheckIn(energy, mood, it, satisfaction) }
                    )
                    BalanceScaleRow(
                        label = "Day Satisfaction",
                        selected = satisfaction,
                        accent = MaterialTheme.colorScheme.primary,
                        onSelect = { onSaveCheckIn(energy, mood, stress, it) }
                    )
                    Text(
                        text = "Private & stored locally on your device for personal reflection only — not a medical assessment or diagnosis.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceScaleRow(
    label: String,
    selected: Int?,
    accent: Color,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(116.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..5).forEach { level ->
                val isSelected = selected == level
                Surface(
                    onClick = { onSelect(level) },
                    shape = CircleShape,
                    color = if (isSelected) accent else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = level.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
