package com.example

import com.example.data.local.EventEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import com.example.domain.RadarAnalyzer
import com.example.domain.WorkloadLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class RadarAnalyzerTest {

    private val now = 1_763_769_600_000L // Fixed reference timestamp

    @Test
    fun emptyDataset_producesHonestClearSnapshot() {
        val snapshot = RadarAnalyzer.analyze(
            tasks = emptyList(),
            events = emptyList(),
            habits = emptyList(),
            categories = emptyList(),
            dailyCapacityMinutes = 360,
            nowMillis = now
        )

        assertNull(snapshot.spotlight)
        assertEquals(0, snapshot.activeTaskCount)
        assertEquals(0, snapshot.totalForgetRisks)
        assertEquals(0, snapshot.todayScheduledMinutes)
        assertEquals(WorkloadLevel.CLEAR, snapshot.workloadLevel)
        assertTrue(snapshot.radarBlips.isEmpty())
    }

    @Test
    fun detectsOverduePrepWindowAndUnscheduledHighPriority() {
        val overdueTask = TaskWithSubtasks(
            task = TaskEntity(
                id = 1,
                title = "Pay electricity bill",
                priorityLevel = TaskPriority.HIGH.level,
                dueAtMillis = now - TimeUnit.HOURS.toMillis(5),
                estimatedMinutes = 20
            ),
            subtasks = emptyList()
        )
        val prepTask = TaskWithSubtasks(
            task = TaskEntity(
                id = 2,
                title = "Quarterly presentation",
                priorityLevel = TaskPriority.MEDIUM.level,
                dueAtMillis = now + TimeUnit.DAYS.toMillis(2),
                estimatedMinutes = 90,
                needsAdvancePrep = true,
                prepLeadDays = 3
            ),
            subtasks = listOf(SubtaskEntity(id = 10, taskId = 2, title = "Draft slides"))
        )
        val unscheduledCritical = TaskWithSubtasks(
            task = TaskEntity(
                id = 3,
                title = "Renew medical insurance",
                priorityLevel = TaskPriority.CRITICAL.level,
                dueAtMillis = null,
                estimatedMinutes = 30
            ),
            subtasks = emptyList()
        )

        val snapshot = RadarAnalyzer.analyze(
            tasks = listOf(overdueTask, prepTask, unscheduledCritical),
            events = emptyList(),
            habits = emptyList(),
            categories = listOf(LifeCategoryEntity(id = 1, name = "Finance", iconKey = "account_balance", colorHex = 0xFF15803D, sortOrder = 0)),
            dailyCapacityMinutes = 360,
            nowMillis = now
        )

        assertEquals(1, snapshot.overdueTasks.size)
        assertEquals(1, snapshot.prepAlerts.size)
        assertEquals(1, snapshot.unscheduledHighPriority.size)
        assertEquals(3, snapshot.totalForgetRisks)
        assertNotNull(snapshot.spotlight)
        assertEquals(1L, snapshot.spotlight?.taskWithSubtasks?.task?.id)
        assertTrue(snapshot.spotlight!!.reason.contains("Overdue"))
    }

    @Test
    fun detectsScheduleOverloadAndRecommendsBreaks() {
        val heavyTasks = (1..5).map { idx ->
            TaskWithSubtasks(
                task = TaskEntity(
                    id = idx.toLong(),
                    title = "Deep work block $idx",
                    priorityLevel = TaskPriority.HIGH.level,
                    dueAtMillis = now + TimeUnit.MINUTES.toMillis(30L * idx),
                    estimatedMinutes = 90
                ),
                subtasks = emptyList()
            )
        }
        val todayEvent = EventEntity(
            id = 1,
            title = "Architecture review",
            startAtMillis = now + TimeUnit.HOURS.toMillis(1),
            endAtMillis = now + TimeUnit.HOURS.toMillis(2)
        )

        val snapshot = RadarAnalyzer.analyze(
            tasks = heavyTasks,
            events = listOf(todayEvent),
            habits = listOf(HabitEntity(id = 1, title = "Walk")),
            categories = emptyList(),
            dailyCapacityMinutes = 360,
            nowMillis = now
        )

        assertEquals(WorkloadLevel.OVERLOADED, snapshot.workloadLevel)
        assertTrue(snapshot.todayScheduledMinutes > 360)
        assertTrue(snapshot.recommendedBreakMinutes >= 60)
    }
}
