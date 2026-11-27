package com.example

import com.example.data.local.DailyCheckInEntity
import com.example.data.local.EventEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.PriorityRankingWeights
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import com.example.data.local.UserPreferences
import com.example.domain.DashboardAnalyticsEngine
import com.example.domain.DateTimeFormatters
import com.example.domain.RadarAlertType
import com.example.domain.RadarAnalyzer
import com.example.domain.TimelineItemStatus
import com.example.domain.TimelineItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DashboardAnalyticsEngineTest {

    private fun fixedTimeMillis(hour: Int, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 24, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun greetingsAdaptToLocalTimeAndLanguage() {
        val morning = fixedTimeMillis(9, 0)
        val evening = fixedTimeMillis(19, 30)

        assertEquals("Good morning", DateTimeFormatters.greetingForCurrentTime(morning, "English"))
        assertEquals("Bonjour", DateTimeFormatters.greetingForCurrentTime(morning, "French"))
        assertEquals("Buenos días", DateTimeFormatters.greetingForCurrentTime(morning, "Spanish"))
        assertEquals("Guten Morgen", DateTimeFormatters.greetingForCurrentTime(morning, "German"))

        assertEquals("Good evening", DateTimeFormatters.greetingForCurrentTime(evening, "English"))
        assertEquals("Bonsoir", DateTimeFormatters.greetingForCurrentTime(evening, "French"))
    }

    @Test
    fun emptyWorkspaceProducesHonestZeroMetricsAndCalmCalendarFlag() {
        val now = fixedTimeMillis(10, 0)
        val prefs = UserPreferences(dailyCapacityMinutes = 360, workStartMinutes = 540, workEndMinutes = 1020)
        val snapshot = RadarAnalyzer.analyze(
            tasks = emptyList(),
            events = emptyList(),
            habits = emptyList(),
            categories = emptyList(),
            dailyCapacityMinutes = prefs.dailyCapacityMinutes,
            nowMillis = now
        )
        val model = DashboardAnalyticsEngine.build(
            tasks = emptyList(),
            events = emptyList(),
            habits = emptyList(),
            reminders = emptyList(),
            goals = emptyList(),
            checkIns = emptyList(),
            snapshot = snapshot,
            preferences = prefs,
            nowMillis = now
        )

        assertTrue(model.topPriorities.isEmpty())
        assertFalse(model.hasEventsToday)
        assertEquals(0, model.briefing.scheduledEventsCount)
        assertEquals(0, model.briefing.overdueTasksCount)
        assertEquals(0, model.progress.completedTodayCount)
        assertEquals(0, model.progress.averageGoalProgressPercent)
        assertEquals(0, model.radarAlerts.size)
        assertNotNull(model.briefing.remainingFreeMinutes)
    }

    @Test
    fun customizablePriorityRankingRespondsToWeightChanges() {
        val now = fixedTimeMillis(10, 0)
        val endToday = DateTimeFormatters.endOfDayMillis(now)

        val quickWinTask = TaskWithSubtasks(
            task = TaskEntity(
                id = 1,
                title = "Send quick reply",
                priorityLevel = TaskPriority.MEDIUM.level,
                userImportance = 2,
                dueAtMillis = endToday,
                estimatedMinutes = 10
            ),
            subtasks = emptyList()
        )
        val deepStrategicTask = TaskWithSubtasks(
            task = TaskEntity(
                id = 2,
                title = "Write quarterly product architecture",
                priorityLevel = TaskPriority.CRITICAL.level,
                userImportance = 5,
                projectLabel = "Core Platform",
                dueAtMillis = endToday + TimeUnit.DAYS.toMillis(2),
                estimatedMinutes = 180
            ),
            subtasks = emptyList()
        )

        val highImpactRanking = DashboardAnalyticsEngine.rankTopPriorities(
            activeTasks = listOf(quickWinTask, deepStrategicTask),
            weights = PriorityRankingWeights.HIGH_IMPACT,
            remainingFreeMinutes = 90,
            nowMillis = now,
            endToday = endToday
        )
        assertEquals(2L, highImpactRanking.first().taskWithSubtasks.task.id)

        val quickWinsRanking = DashboardAnalyticsEngine.rankTopPriorities(
            activeTasks = listOf(quickWinTask, deepStrategicTask),
            weights = PriorityRankingWeights.QUICK_WINS,
            remainingFreeMinutes = 30,
            nowMillis = now,
            endToday = endToday
        )
        assertEquals(1L, quickWinsRanking.first().taskWithSubtasks.task.id)
        assertTrue(quickWinsRanking.first().fitsRemainingSchedule)
        assertFalse(quickWinsRanking.last().fitsRemainingSchedule)
    }

    @Test
    fun buildsTimelineConflictsRadarAlertsAndProgressAccurately() {
        val now = fixedTimeMillis(11, 0)
        val todayEpoch = DateTimeFormatters.todayEpochDay(now)
        val prefs = UserPreferences(
            dailyCapacityMinutes = 360,
            workStartMinutes = 540,
            workEndMinutes = 1020,
            preferredBreakMinutes = 15
        )
        val cat = LifeCategoryEntity(id = 1, name = "Work", iconKey = "work", colorHex = 0xFF4F7CFF, sortOrder = 0)

        val overdueTask = TaskWithSubtasks(
            task = TaskEntity(
                id = 10,
                title = "Submit tax receipt",
                categoryId = 1,
                priorityLevel = TaskPriority.HIGH.level,
                dueAtMillis = fixedTimeMillis(9, 0),
                estimatedMinutes = 30
            ),
            subtasks = emptyList()
        )
        val doneTask = TaskWithSubtasks(
            task = TaskEntity(
                id = 11,
                title = "Morning review",
                categoryId = 1,
                isCompleted = true,
                completedAtMillis = fixedTimeMillis(8, 30),
                dueAtMillis = fixedTimeMillis(9, 0),
                estimatedMinutes = 20
            ),
            subtasks = emptyList()
        )
        val upcomingTask = TaskWithSubtasks(
            task = TaskEntity(
                id = 12,
                title = "Prepare client deck",
                categoryId = 1,
                priorityLevel = TaskPriority.CRITICAL.level,
                dueAtMillis = fixedTimeMillis(15, 0),
                estimatedMinutes = 60
            ),
            subtasks = emptyList()
        )

        // Overlapping events -> conflict
        val event1 = EventEntity(
            id = 20,
            title = "Team Sync",
            startAtMillis = fixedTimeMillis(10, 30),
            endAtMillis = fixedTimeMillis(11, 30)
        )
        val event2 = EventEntity(
            id = 21,
            title = "Design Review",
            startAtMillis = fixedTimeMillis(11, 0),
            endAtMillis = fixedTimeMillis(12, 0)
        )

        val habit = HabitEntity(id = 30, title = "Hydrate", lastCompletedEpochDay = todayEpoch, currentStreak = 4)
        val reminder = ReminderEntity(id = 40, title = "Call pharmacy", remindAtMillis = fixedTimeMillis(14, 0))
        val goal = GoalEntity(id = 50, title = "Ship v1", progressPercent = 60)
        val checkIn = DailyCheckInEntity(epochDay = todayEpoch, energyLevel = 4, moodLevel = 4, stressLevel = 2, satisfactionLevel = 4)

        val tasks = listOf(overdueTask, doneTask, upcomingTask)
        val events = listOf(event1, event2)
        val habits = listOf(habit)

        val snapshot = RadarAnalyzer.analyze(
            tasks = tasks,
            events = events,
            habits = habits,
            categories = listOf(cat),
            dailyCapacityMinutes = prefs.dailyCapacityMinutes,
            nowMillis = now
        )
        val model = DashboardAnalyticsEngine.build(
            tasks = tasks,
            events = events,
            habits = habits,
            reminders = listOf(reminder),
            goals = listOf(goal),
            checkIns = listOf(checkIn),
            snapshot = snapshot,
            preferences = prefs,
            nowMillis = now
        )

        assertTrue(model.hasEventsToday)
        assertEquals(1, model.conflicts.size)
        assertEquals(30, model.conflicts.first().overlapMinutes)
        assertEquals(1, model.overdueAlertCount)
        assertEquals(1, model.conflictAlertCount)
        assertEquals(1, model.reminderAlertCount)

        // Verify radar alerts carry real target IDs
        assertTrue(model.radarAlerts.any { it.type == RadarAlertType.OVERDUE && it.taskId == 10L })
        assertTrue(model.radarAlerts.any { it.type == RadarAlertType.CONFLICT && it.eventId == 20L })
        assertTrue(model.radarAlerts.any { it.type == RadarAlertType.REMINDER && it.reminderId == 40L })

        // Verify timeline includes events, tasks/deadlines, habits, and suggested recovery break
        assertTrue(model.timeline.any { it.type == TimelineItemType.EVENT && it.status == TimelineItemStatus.ACTIVE })
        assertTrue(model.timeline.any { it.type == TimelineItemType.BREAK })
        assertTrue(model.timeline.any { it.type == TimelineItemType.HABIT && it.status == TimelineItemStatus.COMPLETED })
        assertTrue(model.timeline.any { it.taskId == 10L && it.status == TimelineItemStatus.OVERDUE })

        // Progress summary accuracy
        assertEquals(1, model.progress.completedTodayCount)
        assertEquals(2, model.progress.remainingTodayCount)
        assertEquals(1, model.progress.habitsDoneToday)
        assertEquals(60, model.progress.averageGoalProgressPercent)
        assertEquals(4, model.todayCheckIn?.energyLevel)
    }
}
