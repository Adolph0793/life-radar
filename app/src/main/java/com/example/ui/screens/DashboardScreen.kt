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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.local.PriorityRankingWeights
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.RadarAlertType
import com.example.domain.RadarSummaryAlert
import com.example.domain.TimelineItemType
import com.example.ui.ActiveFocusSession
import com.example.ui.LifeRadarUiState
import com.example.ui.components.ActiveFocusBannerCard
import com.example.ui.components.AiSuggestionCard
import com.example.ui.components.CaptureType
import com.example.ui.components.DailyBalanceCheckInCard
import com.example.ui.components.DailyBriefingCard
import com.example.ui.components.DailyPlanningSheet
import com.example.ui.components.DashboardHeader
import com.example.ui.components.DayTimelineCard
import com.example.ui.components.FullDailyBriefingSheet
import com.example.ui.components.LifeRadarLoadingState
import com.example.ui.components.LifeRadarPrimaryButton
import com.example.ui.components.LifeRadarSwipeActionBox
import com.example.ui.components.NotificationsCenterSheet
import com.example.ui.components.PostponeTaskSheet
import com.example.ui.components.PriorityRankingConfigSheet
import com.example.ui.components.PriorityTaskCard
import com.example.ui.components.ProgressSummaryCard
import com.example.ui.components.QuickActionsStrip
import com.example.ui.components.RadarSummaryWidget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: LifeRadarUiState,
    focusSession: ActiveFocusSession?,
    onRefresh: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenRadar: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenAssistant: () -> Unit,
    onQuickCapture: (CaptureType) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSelectTask: (TaskWithSubtasks) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onStartFocusTask: (TaskEntity) -> Unit,
    onToggleFocusPause: () -> Unit,
    onStopFocusSession: () -> Unit,
    onCompleteFocusedTask: () -> Unit,
    onMoveToToday: (TaskEntity) -> Unit,
    onPostponeLaterToday: (TaskEntity) -> Unit,
    onRescheduleTomorrow: (TaskEntity) -> Unit,
    onPostponeNextWeek: (TaskEntity) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onSaveRankingWeights: (PriorityRankingWeights) -> Unit,
    onSaveDailyCheckIn: (energy: Int?, mood: Int?, stress: Int?, satisfaction: Int?) -> Unit,
    onSetShowDailyBalanceCard: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LifeRadarLoadingState()
        }
        return
    }

    val dashboard = uiState.dashboard
    val prefs = uiState.preferences
    val categoryById = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val taskById = remember(uiState.tasks) { uiState.tasks.associateBy { it.task.id } }
    val habitById = remember(uiState.habits) { uiState.habits.associateBy { it.id } }

    var showFullBriefing by remember { mutableStateOf(false) }
    var showRankingConfig by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showDailyPlanningSheet by remember { mutableStateOf(false) }
    var postponingTask by remember { mutableStateOf<TaskEntity?>(null) }

    fun handleRadarAlertClick(alert: RadarSummaryAlert) {
        when {
            alert.taskId != null -> {
                val found = taskById[alert.taskId]
                if (found != null) onSelectTask(found) else onOpenTasks()
            }
            alert.type == RadarAlertType.CONFLICT || alert.eventId != null -> onOpenCalendar()
            else -> onOpenRadar()
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("dashboard_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. HEADER — Personalized time/language greeting, date, avatar, notifications, AI
                item(key = "header") {
                    DashboardHeader(
                        displayName = prefs.userDisplayName,
                        profilePhotoPath = prefs.profilePhotoPath,
                        languageName = prefs.languageName,
                        nowMillis = dashboard.nowMillis,
                        notificationBadgeCount = dashboard.totalNotificationBadgeCount,
                        onOpenProfile = onOpenProfile,
                        onOpenSearch = onOpenSearch,
                        onOpenNotifications = { showNotificationsSheet = true },
                        onOpenAssistant = onOpenAssistant
                    )
                }

                // Active Focus Session Banner (when user starts a priority task)
                if (focusSession != null) {
                    item(key = "active_focus") {
                        ActiveFocusBannerCard(
                            session = focusSession,
                            onTogglePause = onToggleFocusPause,
                            onComplete = onCompleteFocusedTask,
                            onStop = onStopFocusSession
                        )
                    }
                }

                // 2. DAILY BRIEFING CARD
                item(key = "daily_briefing") {
                    DailyBriefingCard(
                        briefing = dashboard.briefing,
                        use24Hour = prefs.use24HourFormat,
                        onViewFullBriefing = { showFullBriefing = true },
                        onRefresh = onRefresh,
                        onOpenCalendar = onOpenCalendar,
                        onOpenTasks = onOpenTasks,
                        onOpenRadar = onOpenRadar
                    )
                }

                // 7. QUICK ACTIONS STRIP (All 7 actions)
                item(key = "quick_actions") {
                    QuickActionsStrip(
                        onAddTask = { onQuickCapture(CaptureType.TASK) },
                        onAddReminder = { onQuickCapture(CaptureType.REMINDER) },
                        onAddEvent = { onQuickCapture(CaptureType.EVENT) },
                        onAddNote = { onQuickCapture(CaptureType.NOTE) },
                        onAddHabit = { onQuickCapture(CaptureType.HABIT) },
                        onAskAi = onOpenAssistant,
                        onStartPlanning = { showDailyPlanningSheet = true }
                    )
                }

                // 3. TODAY'S PRIORITIES (Top 3–5 ranked tasks, or exact Prompt 03 empty state)
                item(key = "priorities_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Today's Priorities", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Ranked by urgency, priority, importance, project & schedule fit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { showRankingConfig = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("customize_ranking_button")
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Rank", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (dashboard.topPriorities.isEmpty()) {
                    item(key = "priorities_empty") {
                        OpenDayEmptyStateCard(
                            onCreateTask = { onQuickCapture(CaptureType.TASK) },
                            onPlanDay = { showDailyPlanningSheet = true },
                            onSetGoal = { onQuickCapture(CaptureType.GOAL) }
                        )
                    }
                } else {
                    itemsIndexed(
                        items = dashboard.topPriorities,
                        key = { _, ranked -> "prio_${ranked.taskWithSubtasks.task.id}" }
                    ) { idx, ranked ->
                        val task = ranked.taskWithSubtasks.task
                        LifeRadarSwipeActionBox(
                            onSwipeComplete = { onToggleTask(task) },
                            onSwipeDelete = { onRescheduleTomorrow(task) },
                            endIcon = Icons.Outlined.Schedule,
                            endLabel = "Postpone to Tomorrow",
                            endColor = MaterialTheme.colorScheme.secondary,
                            dismissOnEndSwipe = false
                        ) {
                            PriorityTaskCard(
                                rankIndex = idx,
                                ranked = ranked,
                                category = categoryById[task.categoryId],
                                use24Hour = prefs.use24HourFormat,
                                isCurrentlyFocused = focusSession?.taskId == task.id,
                                onToggleComplete = { onToggleTask(task) },
                                onEdit = { onEditTask(task) },
                                onPostpone = { postponingTask = task },
                                onStartTask = { onStartFocusTask(task) },
                                onViewDetails = { onSelectTask(ranked.taskWithSubtasks) }
                            )
                        }
                    }
                }

                // 4. DAY TIMELINE (Events, Scheduled Tasks, Breaks, Deadlines, Habits + NOW marker)
                item(key = "day_timeline") {
                    DayTimelineCard(
                        timeline = dashboard.timeline,
                        hasEventsToday = dashboard.hasEventsToday,
                        nowMillis = dashboard.nowMillis,
                        use24Hour = prefs.use24HourFormat,
                        onOpenCalendar = onOpenCalendar,
                        onAddEvent = { onQuickCapture(CaptureType.EVENT) },
                        onClickTimelineItem = { item ->
                            when {
                                item.taskId != null -> taskById[item.taskId]?.let(onSelectTask) ?: onOpenTasks()
                                item.eventId != null -> onOpenCalendar()
                                item.habitId != null -> habitById[item.habitId]?.let(onToggleHabitToday) ?: onOpenRadar()
                                item.type == TimelineItemType.DEADLINE -> onOpenRadar()
                                else -> onOpenCalendar()
                            }
                        }
                    )
                }

                // 5. RADAR SUMMARY WIDGET (All 6 alert categories, clickable to exact items)
                item(key = "radar_summary") {
                    RadarSummaryWidget(
                        dashboard = dashboard,
                        onOpenRadar = onOpenRadar,
                        onAlertClick = ::handleRadarAlertClick
                    )
                }

                // 6. PROGRESS SUMMARY CARD (Accurate persisted metrics)
                item(key = "progress_summary") {
                    ProgressSummaryCard(
                        progress = dashboard.progress,
                        onOpenTasks = onOpenTasks,
                        onOpenRadar = onOpenRadar
                    )
                }

                // 8. DAILY ENERGY AND BALANCE (Optional, private, non-medical)
                item(key = "daily_balance") {
                    if (prefs.showDailyBalanceCard) {
                        DailyBalanceCheckInCard(
                            todayCheckIn = dashboard.todayCheckIn,
                            onSaveCheckIn = onSaveDailyCheckIn,
                            onHideCard = { onSetShowDailyBalanceCard(false) }
                        )
                    } else {
                        Surface(
                            onClick = { onSetShowDailyBalanceCard(true) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.SelfImprovement,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Show optional Daily Energy & Balance check-in",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // AI Assistant Invitation Card
                item(key = "ai_invitation") {
                    AiSuggestionCard(
                        title = "Ask LifeRadar AI Assistant",
                        subtitle = "Review today's load, resolve conflicts, or break goals into calm steps.",
                        onClick = onOpenAssistant
                    )
                }
            }
        }
    }

    // Modals & Interactive Sheets
    if (showFullBriefing) {
        FullDailyBriefingSheet(
            uiState = uiState,
            onDismiss = { showFullBriefing = false },
            onOpenTask = onSelectTask,
            onOpenCalendar = onOpenCalendar,
            onOpenAssistant = onOpenAssistant
        )
    }

    if (showRankingConfig) {
        PriorityRankingConfigSheet(
            currentWeights = prefs.rankingWeights,
            onSave = onSaveRankingWeights,
            onDismiss = { showRankingConfig = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsCenterSheet(
            alerts = dashboard.radarAlerts,
            notificationsEnabled = prefs.notificationsEnabled,
            onAlertClick = ::handleRadarAlertClick,
            onOpenNotificationSettings = onOpenProfile,
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showDailyPlanningSheet) {
        DailyPlanningSheet(
            uiState = uiState,
            onMoveToToday = onMoveToToday,
            onMoveToTomorrow = onRescheduleTomorrow,
            onQuickCapture = onQuickCapture,
            onOpenAssistant = onOpenAssistant,
            onDismiss = { showDailyPlanningSheet = false }
        )
    }

    val taskToPostpone = postponingTask
    if (taskToPostpone != null) {
        PostponeTaskSheet(
            task = taskToPostpone,
            onLaterToday = { onPostponeLaterToday(taskToPostpone) },
            onTomorrow = { onRescheduleTomorrow(taskToPostpone) },
            onNextWeek = { onPostponeNextWeek(taskToPostpone) },
            onDismiss = { postponingTask = null }
        )
    }
}

@Composable
private fun OpenDayEmptyStateCard(
    onCreateTask: () -> Unit,
    onPlanDay: () -> Unit,
    onSetGoal: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_day_empty_state"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Radar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Your day is open. What would you like to accomplish?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Add a meaningful task, organize your schedule, or set a personal goal to activate LifeRadar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LifeRadarPrimaryButton(
                text = "Create a task",
                onClick = onCreateTask,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_create_task_button")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPlanDay,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("empty_plan_day_button")
                ) {
                    Text("Plan your day")
                }
                OutlinedButton(
                    onClick = onSetGoal,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("empty_set_goal_button")
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Set a goal")
                }
            }
        }
    }
}
