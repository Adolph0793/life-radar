package com.example.domain

import com.example.data.local.EventEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import java.util.concurrent.TimeUnit

enum class RadarRing {
    OVERDUE,
    TODAY,
    APPROACHING,
    UPCOMING
}

enum class WorkloadLevel(val label: String, val guidance: String) {
    CLEAR("Open Schedule", "No time-blocked tasks yet for today. Pick 1–3 meaningful commitments."),
    LIGHT("Light Load", "Plenty of breathing room. Ideal for deep focus or advance preparation."),
    BALANCED("Balanced", "Healthy daily cadence. Keep short recovery breaks between blocks."),
    HEAVY("Heavy Load", "Approaching your daily capacity. Protect focus time and avoid extra commitments."),
    OVERLOADED("Overloaded", "Scheduled work exceeds your healthy daily limit. Consider rescheduling lower-priority items.")
}

data class RadarBlip(
    val id: String,
    val title: String,
    val ring: RadarRing,
    val angleDegrees: Float,
    val radiusFraction: Float,
    val isEvent: Boolean
)

data class SpotlightRecommendation(
    val taskWithSubtasks: TaskWithSubtasks,
    val reason: String,
    val score: Int
)

data class PrepAlert(
    val taskWithSubtasks: TaskWithSubtasks,
    val reason: String
)

data class CategoryLoad(
    val category: LifeCategoryEntity,
    val activeTaskCount: Int,
    val completedTaskCount: Int
)

data class RadarSnapshot(
    val overdueTasks: List<TaskWithSubtasks>,
    val dueTodayTasks: List<TaskWithSubtasks>,
    val approachingTasks: List<TaskWithSubtasks>,
    val prepAlerts: List<PrepAlert>,
    val unscheduledHighPriority: List<TaskWithSubtasks>,
    val upcomingEvents: List<EventEntity>,
    val todayEvents: List<EventEntity>,
    val spotlight: SpotlightRecommendation?,
    val todayScheduledMinutes: Int,
    val dailyCapacityMinutes: Int,
    val workloadLevel: WorkloadLevel,
    val recommendedBreakMinutes: Int,
    val completedTodayCount: Int,
    val activeTaskCount: Int,
    val habitsDueTodayCount: Int,
    val habitsDoneTodayCount: Int,
    val radarBlips: List<RadarBlip>,
    val categoryLoads: List<CategoryLoad>
) {
    val totalForgetRisks: Int
        get() = overdueTasks.size + prepAlerts.size + unscheduledHighPriority.size
}

object RadarAnalyzer {

    fun analyze(
        tasks: List<TaskWithSubtasks>,
        events: List<EventEntity>,
        habits: List<HabitEntity>,
        categories: List<LifeCategoryEntity>,
        dailyCapacityMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): RadarSnapshot {
        val startToday = DateTimeFormatters.startOfDayMillis(nowMillis)
        val endToday = DateTimeFormatters.endOfDayMillis(nowMillis)
        val end72Hours = endToday + TimeUnit.DAYS.toMillis(3)
        val end7Days = endToday + TimeUnit.DAYS.toMillis(7)
        val todayEpoch = DateTimeFormatters.todayEpochDay(nowMillis)

        val activeTasks = tasks.filter { !it.task.isCompleted }
        val completedTodayCount = tasks.count {
            it.task.isCompleted && (it.task.completedAtMillis ?: 0L) >= startToday
        }

        val overdue = activeTasks
            .filter { it.task.dueAtMillis != null && it.task.dueAtMillis < nowMillis }
            .sortedWith(compareBy<TaskWithSubtasks> { it.task.dueAtMillis }.thenByDescending { it.task.priorityLevel })

        val dueToday = activeTasks
            .filter {
                val due = it.task.dueAtMillis
                due != null && due >= nowMillis && due <= endToday
            }
            .sortedWith(compareByDescending<TaskWithSubtasks> { it.task.priorityLevel }.thenBy { it.task.dueAtMillis })

        val approaching = activeTasks
            .filter {
                val due = it.task.dueAtMillis
                due != null && due > endToday && due <= end72Hours
            }
            .sortedWith(compareBy<TaskWithSubtasks> { it.task.dueAtMillis }.thenByDescending { it.task.priorityLevel })

        val prepAlerts = activeTasks.mapNotNull { item ->
            val due = item.task.dueAtMillis ?: return@mapNotNull null
            if (!item.task.needsAdvancePrep || due <= endToday) return@mapNotNull null
            val leadMillis = TimeUnit.DAYS.toMillis(item.task.prepLeadDays.coerceIn(1, 30).toLong())
            val prepStart = due - leadMillis
            if (nowMillis >= prepStart) {
                val daysLeft = ((DateTimeFormatters.startOfDayMillis(due) - startToday) / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(1)
                PrepAlert(
                    taskWithSubtasks = item,
                    reason = "Advance prep window active — due in ${daysLeft}d (${item.task.prepLeadDays}d lead time)"
                )
            } else {
                null
            }
        }.sortedBy { it.taskWithSubtasks.task.dueAtMillis }

        val unscheduledHighPriority = activeTasks
            .filter {
                it.task.dueAtMillis == null &&
                    (it.task.priority == TaskPriority.HIGH || it.task.priority == TaskPriority.CRITICAL)
            }
            .sortedByDescending { it.task.priorityLevel }

        val todayEvents = events
            .filter { it.endAtMillis >= nowMillis && it.startAtMillis <= endToday }
            .sortedBy { it.startAtMillis }

        val upcomingEvents = events
            .filter { it.endAtMillis >= nowMillis && it.startAtMillis <= end7Days }
            .sortedBy { it.startAtMillis }

        val spotlight = computeSpotlight(activeTasks, nowMillis, endToday, end72Hours)

        val taskMinutesToday = (overdue + dueToday).sumOf { it.task.estimatedMinutes.coerceAtLeast(5) }
        val eventMinutesToday = todayEvents.sumOf {
            TimeUnit.MILLISECONDS.toMinutes((it.endAtMillis - it.startAtMillis).coerceAtLeast(0L)).toInt()
        }
        val todayScheduledMinutes = taskMinutesToday + eventMinutesToday
        val safeCapacity = dailyCapacityMinutes.coerceAtLeast(60)
        val loadRatio = todayScheduledMinutes.toFloat() / safeCapacity.toFloat()

        val workloadLevel = when {
            todayScheduledMinutes == 0 -> WorkloadLevel.CLEAR
            loadRatio < 0.45f -> WorkloadLevel.LIGHT
            loadRatio <= 0.85f -> WorkloadLevel.BALANCED
            loadRatio <= 1.05f -> WorkloadLevel.HEAVY
            else -> WorkloadLevel.OVERLOADED
        }
        val recommendedBreakMinutes = if (todayScheduledMinutes == 0) 0 else ((todayScheduledMinutes / 50) * 10).coerceAtLeast(10)

        val habitsDoneToday = habits.count { it.lastCompletedEpochDay == todayEpoch }

        val blips = buildRadarBlips(
            overdue = overdue,
            dueToday = dueToday,
            approaching = approaching,
            upcomingEvents = upcomingEvents,
            endToday = endToday
        )

        val categoryLoads = categories
            .filter { !it.isHidden }
            .map { cat ->
                CategoryLoad(
                    category = cat,
                    activeTaskCount = activeTasks.count { it.task.categoryId == cat.id },
                    completedTaskCount = tasks.count { it.task.isCompleted && it.task.categoryId == cat.id }
                )
            }
            .filter { it.activeTaskCount > 0 || it.completedTaskCount > 0 }
            .sortedByDescending { it.activeTaskCount }

        return RadarSnapshot(
            overdueTasks = overdue,
            dueTodayTasks = dueToday,
            approachingTasks = approaching,
            prepAlerts = prepAlerts,
            unscheduledHighPriority = unscheduledHighPriority,
            upcomingEvents = upcomingEvents,
            todayEvents = todayEvents,
            spotlight = spotlight,
            todayScheduledMinutes = todayScheduledMinutes,
            dailyCapacityMinutes = safeCapacity,
            workloadLevel = workloadLevel,
            recommendedBreakMinutes = recommendedBreakMinutes,
            completedTodayCount = completedTodayCount,
            activeTaskCount = activeTasks.size,
            habitsDueTodayCount = habits.size,
            habitsDoneTodayCount = habitsDoneToday,
            radarBlips = blips,
            categoryLoads = categoryLoads
        )
    }

    private fun computeSpotlight(
        activeTasks: List<TaskWithSubtasks>,
        nowMillis: Long,
        endToday: Long,
        end72Hours: Long
    ): SpotlightRecommendation? {
        if (activeTasks.isEmpty()) return null

        return activeTasks.map { item ->
            val task = item.task
            var score = task.priorityLevel * 20
            val reasons = mutableListOf<String>()

            val due = task.dueAtMillis
            when {
                due != null && due < nowMillis -> {
                    score += 65
                    reasons.add("Overdue")
                }
                due != null && due <= endToday -> {
                    score += 45
                    reasons.add("Due today")
                }
                due != null && due <= end72Hours -> {
                    score += 22
                    reasons.add("Due within 72h")
                }
            }

            if (task.priority == TaskPriority.CRITICAL) {
                reasons.add("Critical priority")
            } else if (task.priority == TaskPriority.HIGH) {
                reasons.add("High priority")
            }

            if (task.needsAdvancePrep && due != null) {
                val leadMillis = TimeUnit.DAYS.toMillis(task.prepLeadDays.coerceIn(1, 30).toLong())
                if (nowMillis >= due - leadMillis) {
                    score += 18
                    reasons.add("Prep window open")
                }
            }

            if (item.subtasks.isNotEmpty() && item.completedSubtaskCount > 0 && item.completedSubtaskCount < item.subtasks.size) {
                score += 10
                reasons.add("In progress (${item.completedSubtaskCount}/${item.subtasks.size} steps)")
            }

            val explanation = if (reasons.isEmpty()) {
                "Next active task in your queue (${DateTimeFormatters.formatDuration(task.estimatedMinutes)})"
            } else {
                reasons.joinToString(" • ")
            }

            SpotlightRecommendation(
                taskWithSubtasks = item,
                reason = explanation,
                score = score
            )
        }.maxByOrNull { it.score }
    }

    private fun buildRadarBlips(
        overdue: List<TaskWithSubtasks>,
        dueToday: List<TaskWithSubtasks>,
        approaching: List<TaskWithSubtasks>,
        upcomingEvents: List<EventEntity>,
        endToday: Long
    ): List<RadarBlip> {
        val blips = mutableListOf<RadarBlip>()

        overdue.take(6).forEachIndexed { index, item ->
            blips.add(
                RadarBlip(
                    id = "task_${item.task.id}",
                    title = item.task.title,
                    ring = RadarRing.OVERDUE,
                    angleDegrees = (30f + index * 60f) % 360f,
                    radiusFraction = 0.24f,
                    isEvent = false
                )
            )
        }

        val todayCombinedCount = (dueToday.size + upcomingEvents.count { it.startAtMillis <= endToday }).coerceAtLeast(1)
        var todayIdx = 0
        dueToday.take(6).forEach { item ->
            blips.add(
                RadarBlip(
                    id = "task_${item.task.id}",
                    title = item.task.title,
                    ring = RadarRing.TODAY,
                    angleDegrees = (15f + todayIdx * (360f / todayCombinedCount.coerceAtMost(8))) % 360f,
                    radiusFraction = 0.50f,
                    isEvent = false
                )
            )
            todayIdx++
        }

        upcomingEvents.filter { it.startAtMillis <= endToday }.take(4).forEach { event ->
            blips.add(
                RadarBlip(
                    id = "event_${event.id}",
                    title = event.title,
                    ring = RadarRing.TODAY,
                    angleDegrees = (15f + todayIdx * (360f / todayCombinedCount.coerceAtMost(8))) % 360f,
                    radiusFraction = 0.54f,
                    isEvent = true
                )
            )
            todayIdx++
        }

        approaching.take(6).forEachIndexed { index, item ->
            blips.add(
                RadarBlip(
                    id = "task_${item.task.id}",
                    title = item.task.title,
                    ring = RadarRing.APPROACHING,
                    angleDegrees = (45f + index * 58f) % 360f,
                    radiusFraction = 0.78f,
                    isEvent = false
                )
            )
        }

        upcomingEvents.filter { it.startAtMillis > endToday }.take(4).forEachIndexed { index, event ->
            blips.add(
                RadarBlip(
                    id = "event_${event.id}",
                    title = event.title,
                    ring = RadarRing.UPCOMING,
                    angleDegrees = (72f + index * 85f) % 360f,
                    radiusFraction = 0.90f,
                    isEvent = true
                )
            )
        }

        return blips
    }
}
