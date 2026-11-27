package com.example.domain

import com.example.data.local.DailyCheckInEntity
import com.example.data.local.EventEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.PriorityRankingWeights
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import com.example.data.local.UserPreferences
import java.util.concurrent.TimeUnit

data class RankedPriorityTask(
    val taskWithSubtasks: TaskWithSubtasks,
    val score: Int,
    val reasons: List<String>,
    val fitsRemainingSchedule: Boolean
)

enum class TimelineItemType(val label: String) {
    EVENT("Event"),
    TASK("Task"),
    BREAK("Break"),
    DEADLINE("Deadline"),
    HABIT("Habit")
}

enum class TimelineItemStatus(val label: String) {
    COMPLETED("Completed"),
    ACTIVE("Active"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue")
}

data class DayTimelineItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val timeMillis: Long,
    val endTimeMillis: Long? = null,
    val type: TimelineItemType,
    val status: TimelineItemStatus,
    val taskId: Long? = null,
    val eventId: Long? = null,
    val habitId: Long? = null,
    val goalId: Long? = null
)

data class EventConflict(
    val firstEvent: EventEntity,
    val secondEvent: EventEntity,
    val overlapMinutes: Int
)

enum class RadarAlertType(val label: String) {
    OVERDUE("Overdue"),
    DEADLINE("Upcoming Deadline"),
    CONFLICT("Schedule Conflict"),
    MISSING_PREP("Missing Preparation"),
    REMINDER("Important Reminder"),
    HIGH_PRIORITY("High Priority")
}

data class RadarSummaryAlert(
    val id: String,
    val type: RadarAlertType,
    val title: String,
    val detail: String,
    val taskId: Long? = null,
    val eventId: Long? = null,
    val reminderId: Long? = null
)

data class DailyBriefingData(
    val headline: String,
    val summaryLine: String,
    val scheduledEventsCount: Int,
    val importantTasksCount: Int,
    val overdueTasksCount: Int,
    val upcomingDeadlinesCount: Int,
    val remainingFreeMinutes: Int?,
    val scheduleWindowMinutes: Int,
    val scheduledBusyMinutes: Int,
    val lastRefreshedMillis: Long
)

data class ProgressSummaryData(
    val completedTodayCount: Int,
    val remainingTodayCount: Int,
    val totalActiveTasksCount: Int,
    val habitsDoneToday: Int,
    val habitsTotal: Int,
    val averageGoalProgressPercent: Int,
    val activeGoalsCount: Int,
    val weeklyCompletedCount: Int,
    val weeklyTotalCount: Int
) {
    val todayTaskFraction: Float
        get() {
            val denom = completedTodayCount + remainingTodayCount
            return if (denom <= 0) 0f else (completedTodayCount.toFloat() / denom).coerceIn(0f, 1f)
        }

    val habitFraction: Float
        get() = if (habitsTotal <= 0) 0f else (habitsDoneToday.toFloat() / habitsTotal).coerceIn(0f, 1f)

    val goalFraction: Float
        get() = (averageGoalProgressPercent / 100f).coerceIn(0f, 1f)

    val weeklyFraction: Float
        get() = if (weeklyTotalCount <= 0) 0f else (weeklyCompletedCount.toFloat() / weeklyTotalCount).coerceIn(0f, 1f)
}

data class DashboardModel(
    val briefing: DailyBriefingData,
    val topPriorities: List<RankedPriorityTask>,
    val timeline: List<DayTimelineItem>,
    val hasEventsToday: Boolean,
    val conflicts: List<EventConflict>,
    val radarAlerts: List<RadarSummaryAlert>,
    val overdueAlertCount: Int,
    val deadlineAlertCount: Int,
    val conflictAlertCount: Int,
    val prepAlertCount: Int,
    val reminderAlertCount: Int,
    val highPriorityAlertCount: Int,
    val progress: ProgressSummaryData,
    val todayCheckIn: DailyCheckInEntity?,
    val nowMillis: Long
) {
    val totalNotificationBadgeCount: Int
        get() = overdueAlertCount + conflictAlertCount + reminderAlertCount + prepAlertCount
}

object DashboardAnalyticsEngine {

    fun build(
        tasks: List<TaskWithSubtasks>,
        events: List<EventEntity>,
        habits: List<HabitEntity>,
        reminders: List<ReminderEntity>,
        goals: List<GoalEntity>,
        checkIns: List<DailyCheckInEntity>,
        snapshot: RadarSnapshot,
        preferences: UserPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardModel {
        val startToday = DateTimeFormatters.startOfDayMillis(nowMillis)
        val endToday = DateTimeFormatters.endOfDayMillis(nowMillis)
        val todayEpoch = DateTimeFormatters.todayEpochDay(nowMillis)
        val nowMinutes = DateTimeFormatters.minutesOfDayAt(nowMillis)

        val todayAllEvents = events
            .filter { it.endAtMillis >= startToday && it.startAtMillis <= endToday }
            .sortedBy { it.startAtMillis }

        val conflicts = detectConflicts(todayAllEvents)

        // Compute remaining free time accurately from user's configured work/active window
        val scheduleWindowStart = preferences.workStartMinutes
        val scheduleWindowEnd = preferences.workEndMinutes
        val scheduleWindowMinutes = (scheduleWindowEnd - scheduleWindowStart).coerceAtLeast(0)
        val hasValidScheduleWindow = scheduleWindowMinutes >= 60

        val remainingWindowEnd = maxOf(scheduleWindowEnd, preferences.bedTimeMinutes.coerceAtMost(23 * 60))
        val effectiveRemainingStart = maxOf(nowMinutes, scheduleWindowStart)
        val rawRemainingMinutes = (remainingWindowEnd - effectiveRemainingStart).coerceAtLeast(0)

        val remainingEventMinutes = todayAllEvents
            .filter { it.endAtMillis > nowMillis }
            .sumOf { ev ->
                val effectiveStart = maxOf(ev.startAtMillis, nowMillis)
                TimeUnit.MILLISECONDS.toMinutes((ev.endAtMillis - effectiveStart).coerceAtLeast(0L)).toInt()
            }
        val remainingTaskMinutes = (snapshot.overdueTasks + snapshot.dueTodayTasks)
            .sumOf { it.task.estimatedMinutes.coerceAtLeast(5) }
        val scheduledBusyMinutes = remainingEventMinutes + remainingTaskMinutes
        val remainingFreeMinutes: Int? = if (hasValidScheduleWindow) {
            (rawRemainingMinutes - scheduledBusyMinutes).coerceAtLeast(0)
        } else {
            null
        }

        // Top 3–5 Ranked Priorities using customizable PriorityRankingWeights
        val topPriorities = rankTopPriorities(
            activeTasks = tasks.filter { !it.task.isCompleted },
            weights = preferences.rankingWeights,
            remainingFreeMinutes = remainingFreeMinutes ?: preferences.dailyCapacityMinutes,
            nowMillis = nowMillis,
            endToday = endToday
        ).take(5)

        // Daily Briefing
        val importantTasksCount = tasks.count {
            !it.task.isCompleted &&
                (it.task.priority == TaskPriority.HIGH || it.task.priority == TaskPriority.CRITICAL || it.task.userImportance >= 4)
        }
        val upcomingDeadlinesCount = snapshot.approachingTasks.size + goals.count {
            !it.isCompleted && it.targetDateMillis != null &&
                it.targetDateMillis > endToday &&
                it.targetDateMillis <= endToday + TimeUnit.DAYS.toMillis(7)
        }

        val briefingHeadline = when {
            snapshot.overdueTasks.isNotEmpty() ->
                "${snapshot.overdueTasks.size} overdue ${if (snapshot.overdueTasks.size == 1) "item needs" else "items need"} attention first"
            todayAllEvents.isEmpty() && snapshot.dueTodayTasks.isEmpty() ->
                "A calm, open day ahead"
            conflicts.isNotEmpty() ->
                "${conflicts.size} schedule ${if (conflicts.size == 1) "conflict" else "conflicts"} spotted today"
            snapshot.workloadLevel == WorkloadLevel.OVERLOADED ->
                "Your schedule is heavier than your daily target"
            else ->
                "${snapshot.dueTodayTasks.size} focus ${if (snapshot.dueTodayTasks.size == 1) "task" else "tasks"} and ${todayAllEvents.size} ${if (todayAllEvents.size == 1) "event" else "events"} today"
        }

        val briefingSummary = buildString {
            if (todayAllEvents.isEmpty() && snapshot.dueTodayTasks.isEmpty() && snapshot.overdueTasks.isEmpty()) {
                append("No overdue items or time conflicts. Use this space to plan deliberately or advance a goal.")
            } else {
                append("Scheduled load: ${DateTimeFormatters.formatDuration(snapshot.todayScheduledMinutes)} against your ${DateTimeFormatters.formatDuration(preferences.dailyCapacityMinutes)} target.")
                if (remainingFreeMinutes != null) {
                    append(" Estimated free time remaining: ${DateTimeFormatters.formatDuration(remainingFreeMinutes)}.")
                }
            }
        }

        val briefing = DailyBriefingData(
            headline = briefingHeadline,
            summaryLine = briefingSummary,
            scheduledEventsCount = todayAllEvents.size,
            importantTasksCount = importantTasksCount,
            overdueTasksCount = snapshot.overdueTasks.size,
            upcomingDeadlinesCount = upcomingDeadlinesCount,
            remainingFreeMinutes = remainingFreeMinutes,
            scheduleWindowMinutes = scheduleWindowMinutes,
            scheduledBusyMinutes = scheduledBusyMinutes,
            lastRefreshedMillis = nowMillis
        )

        // Day Timeline
        val timeline = buildDayTimeline(
            tasks = tasks,
            todayEvents = todayAllEvents,
            habits = habits,
            goals = goals,
            preferences = preferences,
            startToday = startToday,
            endToday = endToday,
            todayEpoch = todayEpoch,
            nowMillis = nowMillis
        )

        // Radar Summary Alerts (every alert carries a concrete target ID)
        val activeImportantReminders = reminders
            .filter { !it.isDone && it.remindAtMillis <= endToday + TimeUnit.DAYS.toMillis(1) }
            .sortedBy { it.remindAtMillis }

        val alerts = buildRadarAlerts(
            snapshot = snapshot,
            conflicts = conflicts,
            reminders = activeImportantReminders,
            use24Hour = preferences.use24HourFormat,
            nowMillis = nowMillis
        )

        // Progress Summary (strictly from persisted records)
        val startWeek = startToday - TimeUnit.DAYS.toMillis(6)
        val endWeek = endToday + TimeUnit.DAYS.toMillis(1)
        val weeklyCompletedCount = tasks.count {
            it.task.isCompleted && (it.task.completedAtMillis ?: 0L) in startWeek..endToday
        }
        val weeklyRemainingCount = tasks.count {
            !it.task.isCompleted && it.task.dueAtMillis != null && it.task.dueAtMillis <= endWeek
        }
        val activeGoals = goals.filter { !it.isCompleted }
        val avgGoalProgress = if (goals.isEmpty()) {
            0
        } else {
            goals.map { it.progressPercent.coerceIn(0, 100) }.average().toInt()
        }

        val progress = ProgressSummaryData(
            completedTodayCount = snapshot.completedTodayCount,
            remainingTodayCount = snapshot.overdueTasks.size + snapshot.dueTodayTasks.size,
            totalActiveTasksCount = snapshot.activeTaskCount,
            habitsDoneToday = snapshot.habitsDoneTodayCount,
            habitsTotal = snapshot.habitsDueTodayCount,
            averageGoalProgressPercent = avgGoalProgress,
            activeGoalsCount = activeGoals.size,
            weeklyCompletedCount = weeklyCompletedCount,
            weeklyTotalCount = weeklyCompletedCount + weeklyRemainingCount
        )

        val todayCheckIn = checkIns.firstOrNull { it.epochDay == todayEpoch }

        return DashboardModel(
            briefing = briefing,
            topPriorities = topPriorities,
            timeline = timeline,
            hasEventsToday = todayAllEvents.isNotEmpty(),
            conflicts = conflicts,
            radarAlerts = alerts,
            overdueAlertCount = snapshot.overdueTasks.size,
            deadlineAlertCount = snapshot.approachingTasks.size,
            conflictAlertCount = conflicts.size,
            prepAlertCount = snapshot.prepAlerts.size,
            reminderAlertCount = activeImportantReminders.size,
            highPriorityAlertCount = snapshot.unscheduledHighPriority.size,
            progress = progress,
            todayCheckIn = todayCheckIn,
            nowMillis = nowMillis
        )
    }

    fun rankTopPriorities(
        activeTasks: List<TaskWithSubtasks>,
        weights: PriorityRankingWeights,
        remainingFreeMinutes: Int,
        nowMillis: Long,
        endToday: Long
    ): List<RankedPriorityTask> {
        if (activeTasks.isEmpty()) return emptyList()
        val end72h = endToday + TimeUnit.DAYS.toMillis(3)
        val end7d = endToday + TimeUnit.DAYS.toMillis(7)

        return activeTasks.map { item ->
            val t = item.task
            val reasons = mutableListOf<String>()

            // 1. Priority component (0..100)
            val priorityBase = when (t.priority) {
                TaskPriority.CRITICAL -> 100
                TaskPriority.HIGH -> 76
                TaskPriority.MEDIUM -> 46
                TaskPriority.LOW -> 20
            }
            if (t.priority == TaskPriority.CRITICAL) reasons.add("Critical")
            else if (t.priority == TaskPriority.HIGH) reasons.add("High priority")

            // 2. Due date urgency component (0..100)
            val due = t.dueAtMillis
            val dueBase = when {
                due != null && due < nowMillis -> {
                    reasons.add("Overdue")
                    100
                }
                due != null && due <= endToday -> {
                    reasons.add("Due today")
                    85
                }
                due != null && due <= end72h -> {
                    reasons.add("Due soon")
                    58
                }
                due != null && due <= end7d -> 35
                else -> 15
            }

            // 3. User importance component (1..5 -> 20..100)
            val importanceBase = (t.userImportance.coerceIn(1, 5) * 20)
            if (t.userImportance >= 4) reasons.add("Key focus")

            // 4. Project importance component (0..100)
            val projectBase = if (t.projectLabel.isNotBlank()) {
                reasons.add(t.projectLabel)
                85
            } else {
                20
            }

            // 5. Estimated effort component (shorter tasks score higher when Quick Wins / effortFitWeight is boosted)
            val effortBase = when {
                t.estimatedMinutes <= 15 -> 100
                t.estimatedMinutes <= 30 -> 80
                t.estimatedMinutes <= 60 -> 55
                else -> 30
            }

            // 6. Schedule availability fit
            val fitsRemaining = remainingFreeMinutes >= t.estimatedMinutes
            val scheduleBase = if (fitsRemaining) 90 else 25
            if (fitsRemaining && weights.scheduleFitWeight >= 60 && t.estimatedMinutes <= 45) {
                reasons.add("Fits free slot")
            }

            val weightedSum =
                (priorityBase * weights.priorityWeight) +
                    (dueBase * weights.dueDateWeight) +
                    (importanceBase * weights.userImportanceWeight) +
                    (projectBase * weights.projectWeight) +
                    (effortBase * weights.effortFitWeight) +
                    (scheduleBase * weights.scheduleFitWeight)

            val totalWeight = (
                weights.priorityWeight +
                    weights.dueDateWeight +
                    weights.userImportanceWeight +
                    weights.projectWeight +
                    weights.effortFitWeight +
                    weights.scheduleFitWeight
                ).coerceAtLeast(1)

            val normalizedScore = (weightedSum / totalWeight).coerceIn(1, 100)

            RankedPriorityTask(
                taskWithSubtasks = item,
                score = normalizedScore,
                reasons = reasons.distinct().take(3),
                fitsRemainingSchedule = fitsRemaining
            )
        }.sortedWith(
            compareByDescending<RankedPriorityTask> { it.score }
                .thenBy { it.taskWithSubtasks.task.dueAtMillis ?: Long.MAX_VALUE }
        )
    }

    fun detectConflicts(events: List<EventEntity>): List<EventConflict> {
        if (events.size < 2) return emptyList()
        val sorted = events.sortedBy { it.startAtMillis }
        val conflicts = mutableListOf<EventConflict>()
        for (i in 0 until sorted.lastIndex) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (b.startAtMillis < a.endAtMillis) {
                val overlapEnd = minOf(a.endAtMillis, b.endAtMillis)
                val overlapMinutes = TimeUnit.MILLISECONDS
                    .toMinutes((overlapEnd - b.startAtMillis).coerceAtLeast(0L))
                    .toInt()
                    .coerceAtLeast(1)
                conflicts.add(EventConflict(firstEvent = a, secondEvent = b, overlapMinutes = overlapMinutes))
            }
        }
        return conflicts
    }

    private fun buildDayTimeline(
        tasks: List<TaskWithSubtasks>,
        todayEvents: List<EventEntity>,
        habits: List<HabitEntity>,
        goals: List<GoalEntity>,
        preferences: UserPreferences,
        startToday: Long,
        endToday: Long,
        todayEpoch: Long,
        nowMillis: Long
    ): List<DayTimelineItem> {
        val items = mutableListOf<DayTimelineItem>()
        val use24 = preferences.use24HourFormat

        // 1. Today's events
        todayEvents.forEach { ev ->
            val status = when {
                ev.endAtMillis < nowMillis -> TimelineItemStatus.COMPLETED
                nowMillis in ev.startAtMillis..ev.endAtMillis -> TimelineItemStatus.ACTIVE
                else -> TimelineItemStatus.UPCOMING
            }
            val range = "${DateTimeFormatters.formatTime(ev.startAtMillis, use24)} – ${DateTimeFormatters.formatTime(ev.endAtMillis, use24)}"
            items.add(
                DayTimelineItem(
                    id = "tl_ev_${ev.id}",
                    title = ev.title,
                    subtitle = if (ev.location.isNotBlank()) "$range • ${ev.location}" else range,
                    timeMillis = ev.startAtMillis,
                    endTimeMillis = ev.endAtMillis,
                    type = TimelineItemType.EVENT,
                    status = status,
                    eventId = ev.id
                )
            )
        }

        // 2. Tasks due today or overdue or completed today
        val todayTasks = tasks.filter { item ->
            val due = item.task.dueAtMillis
            val completedToday = item.task.isCompleted && (item.task.completedAtMillis ?: 0L) >= startToday
            val dueToday = due != null && due in startToday..endToday
            val overdue = !item.task.isCompleted && due != null && due < startToday
            dueToday || overdue || completedToday
        }

        todayTasks.forEach { item ->
            val t = item.task
            val due = t.dueAtMillis
            val isDeadline = t.priority == TaskPriority.CRITICAL || t.needsAdvancePrep
            val itemType = if (isDeadline) TimelineItemType.DEADLINE else TimelineItemType.TASK
            val status = when {
                t.isCompleted -> TimelineItemStatus.COMPLETED
                due != null && due < nowMillis -> TimelineItemStatus.OVERDUE
                due != null && (due - nowMillis) <= TimeUnit.MINUTES.toMillis(60) -> TimelineItemStatus.ACTIVE
                else -> TimelineItemStatus.UPCOMING
            }
            val timeMillis = when {
                due != null && due in startToday..endToday -> due
                due != null && due < startToday -> startToday + TimeUnit.MINUTES.toMillis(preferences.workStartMinutes.toLong())
                else -> t.completedAtMillis ?: nowMillis
            }
            val subtitle = buildString {
                if (due != null && due < startToday && !t.isCompleted) {
                    append(DateTimeFormatters.formatRelativeDue(due, nowMillis, use24))
                } else {
                    append(DateTimeFormatters.formatTime(timeMillis, use24))
                }
                append(" • ${DateTimeFormatters.formatDuration(t.estimatedMinutes)}")
                if (item.subtasks.isNotEmpty()) {
                    append(" • ${item.completedSubtaskCount}/${item.subtasks.size} steps")
                }
            }
            items.add(
                DayTimelineItem(
                    id = "tl_task_${t.id}",
                    title = t.title,
                    subtitle = subtitle,
                    timeMillis = timeMillis,
                    type = itemType,
                    status = status,
                    taskId = t.id
                )
            )
        }

        // 3. Goal deadlines falling today
        goals.filter { it.targetDateMillis != null && it.targetDateMillis in startToday..endToday }
            .forEach { g ->
                val target = g.targetDateMillis ?: endToday
                val status = when {
                    g.isCompleted -> TimelineItemStatus.COMPLETED
                    target < nowMillis -> TimelineItemStatus.OVERDUE
                    else -> TimelineItemStatus.UPCOMING
                }
                items.add(
                    DayTimelineItem(
                        id = "tl_goal_${g.id}",
                        title = "Goal target: ${g.title}",
                        subtitle = "${g.progressPercent}% complete • Due today",
                        timeMillis = target,
                        type = TimelineItemType.DEADLINE,
                        status = status,
                        goalId = g.id
                    )
                )
            }

        // 4. Habits anchored around morning/evening cadence (or planning time)
        val habitAnchorMillis = DateTimeFormatters.combineDateAndTime(
            startToday,
            preferences.preferredPlanningMinutes / 60,
            preferences.preferredPlanningMinutes % 60
        )
        habits.take(4).forEachIndexed { idx, habit ->
            val doneToday = habit.lastCompletedEpochDay == todayEpoch
            val anchorTime = habitAnchorMillis + TimeUnit.MINUTES.toMillis((idx * 10).toLong())
            val status = when {
                doneToday -> TimelineItemStatus.COMPLETED
                anchorTime <= nowMillis -> TimelineItemStatus.ACTIVE
                else -> TimelineItemStatus.UPCOMING
            }
            items.add(
                DayTimelineItem(
                    id = "tl_habit_${habit.id}",
                    title = habit.title,
                    subtitle = if (doneToday) "Checked in today • ${habit.currentStreak}d streak" else "Daily routine • ${habit.currentStreak}d streak",
                    timeMillis = anchorTime,
                    type = TimelineItemType.HABIT,
                    status = status,
                    habitId = habit.id
                )
            )
        }

        // 5. Suggested Recovery Break if user has >= 2 busy scheduled items today
        if (todayEvents.size + todayTasks.count { !it.task.isCompleted } >= 2 && preferences.preferredBreakMinutes > 0) {
            val midWorkMinutes = (preferences.workStartMinutes + preferences.workEndMinutes) / 2
            val breakStart = DateTimeFormatters.combineDateAndTime(startToday, midWorkMinutes / 60, midWorkMinutes % 60)
            val breakEnd = breakStart + TimeUnit.MINUTES.toMillis(preferences.preferredBreakMinutes.toLong())
            val breakStatus = when {
                breakEnd < nowMillis -> TimelineItemStatus.COMPLETED
                nowMillis in breakStart..breakEnd -> TimelineItemStatus.ACTIVE
                else -> TimelineItemStatus.UPCOMING
            }
            items.add(
                DayTimelineItem(
                    id = "tl_break_midday",
                    title = "Recovery Break",
                    subtitle = "${DateTimeFormatters.formatTime(breakStart, use24)} • ${preferences.preferredBreakMinutes}m recharge buffer",
                    timeMillis = breakStart,
                    endTimeMillis = breakEnd,
                    type = TimelineItemType.BREAK,
                    status = breakStatus
                )
            )
        }

        return items.sortedBy { it.timeMillis }
    }

    private fun buildRadarAlerts(
        snapshot: RadarSnapshot,
        conflicts: List<EventConflict>,
        reminders: List<ReminderEntity>,
        use24Hour: Boolean,
        nowMillis: Long
    ): List<RadarSummaryAlert> {
        val alerts = mutableListOf<RadarSummaryAlert>()

        snapshot.overdueTasks.take(3).forEach { item ->
            alerts.add(
                RadarSummaryAlert(
                    id = "alert_overdue_${item.task.id}",
                    type = RadarAlertType.OVERDUE,
                    title = item.task.title,
                    detail = DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis, nowMillis, use24Hour),
                    taskId = item.task.id
                )
            )
        }

        conflicts.take(2).forEach { conflict ->
            alerts.add(
                RadarSummaryAlert(
                    id = "alert_conflict_${conflict.firstEvent.id}_${conflict.secondEvent.id}",
                    type = RadarAlertType.CONFLICT,
                    title = "${conflict.firstEvent.title} overlaps ${conflict.secondEvent.title}",
                    detail = "${conflict.overlapMinutes}m overlap • ${DateTimeFormatters.formatTime(conflict.secondEvent.startAtMillis, use24Hour)}",
                    eventId = conflict.firstEvent.id
                )
            )
        }

        snapshot.prepAlerts.take(2).forEach { prep ->
            alerts.add(
                RadarSummaryAlert(
                    id = "alert_prep_${prep.taskWithSubtasks.task.id}",
                    type = RadarAlertType.MISSING_PREP,
                    title = prep.taskWithSubtasks.task.title,
                    detail = prep.reason,
                    taskId = prep.taskWithSubtasks.task.id
                )
            )
        }

        reminders.take(2).forEach { rem ->
            alerts.add(
                RadarSummaryAlert(
                    id = "alert_rem_${rem.id}",
                    type = RadarAlertType.REMINDER,
                    title = rem.title,
                    detail = DateTimeFormatters.formatRelativeDue(rem.remindAtMillis, nowMillis, use24Hour),
                    reminderId = rem.id
                )
            )
        }

        snapshot.approachingTasks.take(2).forEach { item ->
            alerts.add(
                RadarSummaryAlert(
                    id = "alert_deadline_${item.task.id}",
                    type = RadarAlertType.DEADLINE,
                    title = item.task.title,
                    detail = DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis, nowMillis, use24Hour),
                    taskId = item.task.id
                )
            )
        }

        snapshot.unscheduledHighPriority.take(2).forEach { item ->
            alerts.add(
                RadarSummaryAlert(
                    id = "alert_hp_${item.task.id}",
                    type = RadarAlertType.HIGH_PRIORITY,
                    title = item.task.title,
                    detail = "${item.task.priority.label} priority without a scheduled date",
                    taskId = item.task.id
                )
            )
        }

        return alerts
    }
}
