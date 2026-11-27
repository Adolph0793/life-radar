package com.example.ai

import com.example.data.local.EventEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.domain.RadarSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class TaskBreakdownProposal(
    val title: String,
    val priorityLabel: String,
    val estimatedMinutes: Int,
    val rationale: String,
    val suggestedSubtasks: List<String>,
    val recoveryNote: String
)

interface LifeAssistantGateway {
    fun streamLifeAdvice(
        userPrompt: String,
        contextSummary: String
    ): Flow<String>

    suspend fun generateTaskBreakdown(
        goalOrTask: String,
        contextSummary: String
    ): TaskBreakdownProposal
}

class FirebaseLifeAssistantService : LifeAssistantGateway {

    private val conversationalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    """
                    You are LifeRadar's calm, intelligent, privacy-respecting Personal Life Assistant.
                    Core rules you MUST follow:
                    1. Clearly distinguish FACTS (items actually listed in the user's current LifeRadar data) from SUGGESTIONS (your recommendations).
                    2. Explain WHY a task or adjustment matters (deadline proximity, priority, workload balance, or forget-risk).
                    3. NEVER invent tasks, appointments, financial records, or completed items that are not in the provided snapshot. If the snapshot is empty, acknowledge that honestly and offer a gentle starting suggestion.
                    4. Respect human limits: always protect breaks and recovery time, avoid unrealistic schedules, and flag overload honestly.
                    5. Never claim you modified the user's tasks or calendar automatically — remind them they stay in control and can confirm actions.
                    6. Keep responses clear, concise, structured with short bullets, and calm in tone.
                    """.trimIndent()
                )
            }
        )
    }

    private val breakdownSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Clear actionable task title"),
            "priorityLabel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH", "CRITICAL"),
                description = "Suggested priority level"
            ),
            "estimatedMinutes" to Schema.integer(description = "Realistic total duration in minutes between 15 and 360"),
            "rationale" to Schema.string(description = "Why this breakdown and priority helps the user"),
            "suggestedSubtasks" to Schema.array(
                items = Schema.string(description = "Concrete next step"),
                description = "3 to 6 concrete, ordered subtasks"
            ),
            "recoveryNote" to Schema.string(description = "Short realistic break or pacing reminder")
        )
    )

    private val structuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = breakdownSchema
            },
            systemInstruction = content {
                text(
                    "Break the user's goal or responsibility into realistic, concrete subtasks with honest time estimates and a pacing/break note. Do not duplicate existing tasks listed in context."
                )
            }
        )
    }

    override fun streamLifeAdvice(
        userPrompt: String,
        contextSummary: String
    ): Flow<String> {
        val fullPrompt = buildString {
            appendLine("=== CURRENT LIFERADAR FACTUAL SNAPSHOT ===")
            appendLine(contextSummary)
            appendLine("=== USER REQUEST ===")
            appendLine(userPrompt)
        }
        return conversationalModel.generateContentStream(fullPrompt)
            .map { chunk -> chunk.text.orEmpty() }
    }

    override suspend fun generateTaskBreakdown(
        goalOrTask: String,
        contextSummary: String
    ): TaskBreakdownProposal {
        val prompt = buildString {
            appendLine("User's current active tasks (avoid duplicates):")
            appendLine(contextSummary)
            appendLine()
            appendLine("Create a realistic actionable task breakdown for: $goalOrTask")
        }

        val response = withTimeout(60_000L) {
            structuredModel.generateContent(prompt)
        }
        val rawJson = response.text
            ?: throw IllegalStateException("The AI model returned an empty breakdown response.")

        val json = JSONObject(rawJson)
        val subtasksArray = json.getJSONArray("suggestedSubtasks")
        val subtasks = buildList {
            for (i in 0 until subtasksArray.length()) {
                val step = subtasksArray.optString(i).trim()
                if (step.isNotBlank()) add(step)
            }
        }

        return TaskBreakdownProposal(
            title = json.getString("title").trim(),
            priorityLabel = json.optString("priorityLabel", "MEDIUM"),
            estimatedMinutes = json.optInt("estimatedMinutes", 45).coerceIn(10, 480),
            rationale = json.optString("rationale", "Structured into manageable steps."),
            suggestedSubtasks = subtasks,
            recoveryNote = json.optString("recoveryNote", "Take a 5–10 minute break after completing half the steps.")
        )
    }

    companion object {
        fun buildFactualContextSummary(
            snapshot: RadarSnapshot,
            tasks: List<TaskWithSubtasks>,
            events: List<EventEntity>,
            habits: List<HabitEntity>,
            categories: List<LifeCategoryEntity>
        ): String {
            val categoryById = categories.associateBy { it.id }
            val activeTasks = tasks.filter { !it.task.isCompleted }

            return buildString {
                appendLine("Date: ${DateTimeFormatters.formatHeaderDate()}")
                appendLine("Daily capacity target: ${snapshot.dailyCapacityMinutes} min | Scheduled today: ${snapshot.todayScheduledMinutes} min (${snapshot.workloadLevel.label})")
                appendLine("Completed today: ${snapshot.completedTodayCount} | Active tasks total: ${activeTasks.size}")
                appendLine("Overdue tasks (${snapshot.overdueTasks.size}):")
                if (snapshot.overdueTasks.isEmpty()) {
                    appendLine("  - None")
                } else {
                    snapshot.overdueTasks.take(10).forEach { item ->
                        val cat = categoryById[item.task.categoryId]?.name ?: "General"
                        appendLine("  - [${item.task.priority.label}] ${item.task.title} ($cat, ${item.task.estimatedMinutes}m, ${DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis)})")
                    }
                }

                appendLine("Due today (${snapshot.dueTodayTasks.size}):")
                if (snapshot.dueTodayTasks.isEmpty()) {
                    appendLine("  - None")
                } else {
                    snapshot.dueTodayTasks.take(10).forEach { item ->
                        val cat = categoryById[item.task.categoryId]?.name ?: "General"
                        appendLine("  - [${item.task.priority.label}] ${item.task.title} ($cat, ${item.task.estimatedMinutes}m)")
                    }
                }

                appendLine("Approaching in next 72h (${snapshot.approachingTasks.size}):")
                snapshot.approachingTasks.take(8).forEach { item ->
                    appendLine("  - [${item.task.priority.label}] ${item.task.title} (${DateTimeFormatters.formatRelativeDue(item.task.dueAtMillis)})")
                }

                if (snapshot.prepAlerts.isNotEmpty()) {
                    appendLine("Advance preparation alerts (${snapshot.prepAlerts.size}):")
                    snapshot.prepAlerts.take(6).forEach { alert ->
                        appendLine("  - ${alert.taskWithSubtasks.task.title}: ${alert.reason}")
                    }
                }

                if (snapshot.unscheduledHighPriority.isNotEmpty()) {
                    appendLine("High-priority without due date (${snapshot.unscheduledHighPriority.size}):")
                    snapshot.unscheduledHighPriority.take(6).forEach { item ->
                        appendLine("  - [${item.task.priority.label}] ${item.task.title}")
                    }
                }

                appendLine("Upcoming appointments/events (${snapshot.upcomingEvents.size}):")
                if (snapshot.upcomingEvents.isEmpty()) {
                    appendLine("  - None")
                } else {
                    snapshot.upcomingEvents.take(8).forEach { ev ->
                        appendLine("  - ${ev.title} (${DateTimeFormatters.formatShortDate(ev.startAtMillis)} at ${DateTimeFormatters.formatTime(ev.startAtMillis)})")
                    }
                }

                if (habits.isNotEmpty()) {
                    appendLine("Active habits (${habits.size}, done today: ${snapshot.habitsDoneTodayCount}):")
                    habits.take(6).forEach { h ->
                        appendLine("  - ${h.title} (streak: ${h.currentStreak}d)")
                    }
                }
            }
        }
    }
}
