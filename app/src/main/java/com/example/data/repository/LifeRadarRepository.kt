package com.example.data.repository

import com.example.data.local.DailyCheckInEntity
import com.example.data.local.EventEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.LifeRadarDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.DateTimeFormatters
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BackupImportSummary(
    val categoriesImported: Int,
    val tasksImported: Int,
    val subtasksImported: Int,
    val eventsImported: Int,
    val habitsImported: Int,
    val remindersImported: Int = 0,
    val notesImported: Int = 0,
    val goalsImported: Int = 0
)

class LifeRadarRepository(
    private val database: LifeRadarDatabase,
    private val notificationHelper: NotificationHelper? = null
) {
    private val categoryDao = database.categoryDao()
    private val taskDao = database.taskDao()
    private val eventDao = database.eventDao()
    private val habitDao = database.habitDao()
    private val reminderDao = database.reminderDao()
    private val noteDao = database.noteDao()
    private val goalDao = database.goalDao()
    private val dailyCheckInDao = database.dailyCheckInDao()

    val allCategories: Flow<List<LifeCategoryEntity>> = categoryDao.observeAllCategories()
    val visibleCategories: Flow<List<LifeCategoryEntity>> = categoryDao.observeVisibleCategories()
    val allTasks: Flow<List<TaskWithSubtasks>> = taskDao.observeAllTasksWithSubtasks()
    val allEvents: Flow<List<EventEntity>> = eventDao.observeAllEvents()
    val activeHabits: Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
    val allReminders: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
    val allNotes: Flow<List<NoteEntity>> = noteDao.observeAllNotes()
    val allGoals: Flow<List<GoalEntity>> = goalDao.observeAllGoals()
    val allDailyCheckIns: Flow<List<DailyCheckInEntity>> = dailyCheckInDao.observeAllCheckIns()

    suspend fun ensureDefaultCategoriesSeeded() {
        if (categoryDao.getCount() == 0) {
            categoryDao.insertAll(LifeRadarDatabase.defaultLifeCategories())
        }
    }

    suspend fun applySelectedOnboardingAreas(selectedAreaNames: Set<String>) {
        ensureDefaultCategoriesSeeded()
        if (selectedAreaNames.isEmpty()) return
        val existing = categoryDao.getAllCategoriesOnce()

        // Map onboarding friendly labels to seeded categories
        val aliasMap = mapOf(
            "Studies" to setOf("Education", "Learning"),
            "Career" to setOf("Career"),
            "Work" to setOf("Work"),
            "Personal projects" to setOf("Projects"),
            "Finances" to setOf("Finance"),
            "Health" to setOf("Health"),
            "Fitness" to setOf("Fitness"),
            "Family" to setOf("Family"),
            "Relationships" to setOf("Relationships"),
            "Home" to setOf("Home"),
            "Spirituality" to setOf("Spirituality"),
            "Personal development" to setOf("Personal Development"),
            "Social life" to setOf("Social Life"),
            "Travel" to setOf("Travel"),
            "Other" to setOf("Personal", "Administrative")
        )

        val visibleTargetNames = buildSet {
            add("Personal")
            selectedAreaNames.forEach { label ->
                add(label)
                aliasMap[label]?.let { addAll(it) }
            }
        }

        val updated = existing.map { cat ->
            val shouldShow = visibleTargetNames.any { it.equals(cat.name, ignoreCase = true) }
            cat.copy(isHidden = !shouldShow)
        }
        categoryDao.updateAll(updated)
    }

    // --- Categories ---
    suspend fun saveCategory(category: LifeCategoryEntity): Long {
        return if (category.id == 0L) {
            categoryDao.insert(category)
        } else {
            categoryDao.update(category)
            category.id
        }
    }

    suspend fun toggleCategoryHidden(category: LifeCategoryEntity) {
        categoryDao.update(category.copy(isHidden = !category.isHidden))
    }

    suspend fun moveCategoryOrder(categories: List<LifeCategoryEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in categories.indices || toIndex !in categories.indices || fromIndex == toIndex) return
        val mutable = categories.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val reordered = mutable.mapIndexed { idx, cat -> cat.copy(sortOrder = idx) }
        categoryDao.updateAll(reordered)
    }

    suspend fun deleteCategory(category: LifeCategoryEntity) {
        categoryDao.delete(category)
    }

    // --- Tasks & Subtasks ---
    suspend fun saveTask(
        task: TaskEntity,
        initialSubtaskTitles: List<String> = emptyList(),
        scheduleNotification: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        val taskId = if (task.id == 0L) {
            taskDao.insertTask(task.copy(createdAtMillis = now, updatedAtMillis = now))
        } else {
            taskDao.updateTask(task.copy(updatedAtMillis = now))
            task.id
        }

        if (initialSubtaskTitles.isNotEmpty()) {
            val subtasks = initialSubtaskTitles
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapIndexed { idx, title ->
                    SubtaskEntity(taskId = taskId, title = title, sortOrder = idx)
                }
            if (subtasks.isNotEmpty()) {
                taskDao.insertSubtasks(subtasks)
            }
        }

        val reminderCode = (10_000 + taskId.toInt())
        if (scheduleNotification && !task.isCompleted && task.reminderAtMillis != null) {
            notificationHelper?.scheduleReminder(
                requestCode = reminderCode,
                triggerAtMillis = task.reminderAtMillis,
                title = task.title,
                body = "LifeRadar task reminder • ${DateTimeFormatters.formatRelativeDue(task.dueAtMillis)}"
            )
        } else {
            notificationHelper?.cancelReminder(reminderCode)
        }

        return taskId
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val nextCompleted = !task.isCompleted
        taskDao.updateTask(
            task.copy(
                isCompleted = nextCompleted,
                completedAtMillis = if (nextCompleted) now else null,
                updatedAtMillis = now
            )
        )
        if (nextCompleted) {
            notificationHelper?.cancelReminder(10_000 + task.id.toInt())
        }
    }

    suspend fun rescheduleTask(task: TaskEntity, newDueAtMillis: Long) {
        taskDao.updateTask(
            task.copy(
                dueAtMillis = newDueAtMillis,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTask(taskId: Long) {
        notificationHelper?.cancelReminder(10_000 + taskId.toInt())
        taskDao.deleteTaskById(taskId)
    }

    suspend fun addSubtask(taskId: Long, title: String, sortOrder: Int) {
        val clean = title.trim()
        if (clean.isBlank()) return
        taskDao.insertSubtask(SubtaskEntity(taskId = taskId, title = clean, sortOrder = sortOrder))
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        taskDao.updateSubtask(subtask.copy(isCompleted = !subtask.isCompleted))
    }

    suspend fun deleteSubtask(subtaskId: Long) {
        taskDao.deleteSubtaskById(subtaskId)
    }

    // --- Events ---
    suspend fun saveEvent(event: EventEntity, scheduleNotification: Boolean = false): Long {
        val eventId = if (event.id == 0L) {
            eventDao.insertEvent(event)
        } else {
            eventDao.updateEvent(event)
            event.id
        }
        val reminderCode = 20_000 + eventId.toInt()
        val triggerAt = event.startAtMillis - TimeUnit.MINUTES.toMillis(event.reminderMinutesBefore.toLong())
        if (scheduleNotification && event.reminderMinutesBefore > 0 && triggerAt > System.currentTimeMillis()) {
            notificationHelper?.scheduleReminder(
                requestCode = reminderCode,
                triggerAtMillis = triggerAt,
                title = event.title,
                body = "Starts at ${DateTimeFormatters.formatTime(event.startAtMillis)}" +
                    if (event.location.isNotBlank()) " • ${event.location}" else ""
            )
        } else {
            notificationHelper?.cancelReminder(reminderCode)
        }
        return eventId
    }

    suspend fun deleteEvent(eventId: Long) {
        notificationHelper?.cancelReminder(20_000 + eventId.toInt())
        eventDao.deleteEventById(eventId)
    }

    // --- Habits ---
    suspend fun saveHabit(habit: HabitEntity): Long {
        return if (habit.id == 0L) {
            habitDao.insertHabit(habit)
        } else {
            habitDao.updateHabit(habit)
            habit.id
        }
    }

    suspend fun toggleHabitToday(habit: HabitEntity, nowMillis: Long = System.currentTimeMillis()) {
        val today = DateTimeFormatters.todayEpochDay(nowMillis)
        val alreadyDone = habit.lastCompletedEpochDay == today
        val updated = if (alreadyDone) {
            habit.copy(
                currentStreak = (habit.currentStreak - 1).coerceAtLeast(0),
                lastCompletedEpochDay = if (habit.currentStreak > 1) today - 1 else null,
                totalCompletions = (habit.totalCompletions - 1).coerceAtLeast(0)
            )
        } else {
            val isConsecutive = habit.lastCompletedEpochDay == today - 1
            val newStreak = if (isConsecutive) habit.currentStreak + 1 else 1
            habit.copy(
                currentStreak = newStreak,
                bestStreak = maxOf(habit.bestStreak, newStreak),
                lastCompletedEpochDay = today,
                totalCompletions = habit.totalCompletions + 1
            )
        }
        habitDao.updateHabit(updated)
    }

    suspend fun deleteHabit(habitId: Long) {
        habitDao.deleteHabitById(habitId)
    }

    // --- Reminders ---
    suspend fun saveReminder(reminder: ReminderEntity, scheduleNotification: Boolean = false): Long {
        val id = if (reminder.id == 0L) {
            reminderDao.insertReminder(reminder)
        } else {
            reminderDao.updateReminder(reminder)
            reminder.id
        }
        val code = 30_000 + id.toInt()
        if (scheduleNotification && !reminder.isDone && reminder.remindAtMillis > System.currentTimeMillis()) {
            notificationHelper?.scheduleReminder(
                requestCode = code,
                triggerAtMillis = reminder.remindAtMillis,
                title = reminder.title,
                body = reminder.notes.ifBlank { "LifeRadar reminder" }
            )
        } else {
            notificationHelper?.cancelReminder(code)
        }
        return id
    }

    suspend fun toggleReminderDone(reminder: ReminderEntity) {
        val nextDone = !reminder.isDone
        reminderDao.updateReminder(reminder.copy(isDone = nextDone))
        if (nextDone) notificationHelper?.cancelReminder(30_000 + reminder.id.toInt())
    }

    suspend fun deleteReminder(id: Long) {
        notificationHelper?.cancelReminder(30_000 + id.toInt())
        reminderDao.deleteReminderById(id)
    }

    // --- Notes ---
    suspend fun saveNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        return if (note.id == 0L) {
            noteDao.insertNote(note.copy(createdAtMillis = now, updatedAtMillis = now))
        } else {
            noteDao.updateNote(note.copy(updatedAtMillis = now))
            note.id
        }
    }

    suspend fun toggleNotePinned(note: NoteEntity) {
        noteDao.updateNote(note.copy(isPinned = !note.isPinned, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteNote(id: Long) {
        noteDao.deleteNoteById(id)
    }

    // --- Goals ---
    suspend fun saveGoal(goal: GoalEntity): Long {
        return if (goal.id == 0L) {
            goalDao.insertGoal(goal)
        } else {
            goalDao.updateGoal(goal)
            goal.id
        }
    }

    suspend fun updateGoalProgress(goal: GoalEntity, progressPercent: Int) {
        val clamped = progressPercent.coerceIn(0, 100)
        goalDao.updateGoal(goal.copy(progressPercent = clamped, isCompleted = clamped == 100))
    }

    suspend fun deleteGoal(id: Long) {
        goalDao.deleteGoalById(id)
    }

    // --- Daily Energy & Balance Check-Ins (Optional & Private) ---
    suspend fun saveDailyCheckIn(checkIn: DailyCheckInEntity) {
        dailyCheckInDao.upsertCheckIn(checkIn.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    // --- Backup & Restore (Local JSON v3) ---
    suspend fun exportBackupJson(): String {
        val categories = categoryDao.getAllCategoriesOnce()
        val tasks = taskDao.getAllTasksWithSubtasksOnce()
        val events = eventDao.getAllEventsOnce()
        val habits = habitDao.getAllHabitsOnce()
        val reminders = reminderDao.getAllRemindersOnce()
        val notes = noteDao.getAllNotesOnce()
        val goals = goalDao.getAllGoalsOnce()
        val checkIns = dailyCheckInDao.getAllCheckInsOnce()

        val root = JSONObject().apply {
            put("app", "LifeRadar")
            put("schemaVersion", 3)
            put("exportedAtMillis", System.currentTimeMillis())

            put("categories", JSONArray().apply {
                categories.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name)
                        put("iconKey", cat.iconKey)
                        put("colorHex", cat.colorHex)
                        put("sortOrder", cat.sortOrder)
                        put("isHidden", cat.isHidden)
                        put("isCustom", cat.isCustom)
                    })
                }
            })

            put("tasks", JSONArray().apply {
                tasks.forEach { item ->
                    val t = item.task
                    put(JSONObject().apply {
                        put("title", t.title)
                        put("notes", t.notes)
                        put("categoryId", t.categoryId ?: JSONObject.NULL)
                        put("priorityLevel", t.priorityLevel)
                        put("userImportance", t.userImportance)
                        put("dueAtMillis", t.dueAtMillis ?: JSONObject.NULL)
                        put("estimatedMinutes", t.estimatedMinutes)
                        put("isCompleted", t.isCompleted)
                        put("completedAtMillis", t.completedAtMillis ?: JSONObject.NULL)
                        put("needsAdvancePrep", t.needsAdvancePrep)
                        put("prepLeadDays", t.prepLeadDays)
                        put("reminderAtMillis", t.reminderAtMillis ?: JSONObject.NULL)
                        put("projectLabel", t.projectLabel)
                        put("createdAtMillis", t.createdAtMillis)
                        put("updatedAtMillis", t.updatedAtMillis)
                        put("subtasks", JSONArray().apply {
                            item.subtasks.forEach { st ->
                                put(JSONObject().apply {
                                    put("title", st.title)
                                    put("isCompleted", st.isCompleted)
                                    put("sortOrder", st.sortOrder)
                                })
                            }
                        })
                    })
                }
            })

            put("events", JSONArray().apply {
                events.forEach { ev ->
                    put(JSONObject().apply {
                        put("title", ev.title)
                        put("notes", ev.notes)
                        put("categoryId", ev.categoryId ?: JSONObject.NULL)
                        put("startAtMillis", ev.startAtMillis)
                        put("endAtMillis", ev.endAtMillis)
                        put("location", ev.location)
                        put("reminderMinutesBefore", ev.reminderMinutesBefore)
                        put("createdAtMillis", ev.createdAtMillis)
                    })
                }
            })

            put("habits", JSONArray().apply {
                habits.forEach { h ->
                    put(JSONObject().apply {
                        put("title", h.title)
                        put("categoryId", h.categoryId ?: JSONObject.NULL)
                        put("targetDaysPerWeek", h.targetDaysPerWeek)
                        put("currentStreak", h.currentStreak)
                        put("bestStreak", h.bestStreak)
                        put("lastCompletedEpochDay", h.lastCompletedEpochDay ?: JSONObject.NULL)
                        put("totalCompletions", h.totalCompletions)
                        put("isArchived", h.isArchived)
                        put("createdAtMillis", h.createdAtMillis)
                    })
                }
            })

            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("title", r.title)
                        put("notes", r.notes)
                        put("categoryId", r.categoryId ?: JSONObject.NULL)
                        put("remindAtMillis", r.remindAtMillis)
                        put("isDone", r.isDone)
                        put("createdAtMillis", r.createdAtMillis)
                    })
                }
            })

            put("notes", JSONArray().apply {
                notes.forEach { n ->
                    put(JSONObject().apply {
                        put("title", n.title)
                        put("content", n.content)
                        put("categoryId", n.categoryId ?: JSONObject.NULL)
                        put("isPinned", n.isPinned)
                        put("createdAtMillis", n.createdAtMillis)
                        put("updatedAtMillis", n.updatedAtMillis)
                    })
                }
            })

            put("goals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("title", g.title)
                        put("description", g.description)
                        put("categoryId", g.categoryId ?: JSONObject.NULL)
                        put("targetDateMillis", g.targetDateMillis ?: JSONObject.NULL)
                        put("progressPercent", g.progressPercent)
                        put("isCompleted", g.isCompleted)
                        put("createdAtMillis", g.createdAtMillis)
                    })
                }
            })

            put("dailyCheckIns", JSONArray().apply {
                checkIns.forEach { c ->
                    put(JSONObject().apply {
                        put("epochDay", c.epochDay)
                        put("energyLevel", c.energyLevel ?: JSONObject.NULL)
                        put("moodLevel", c.moodLevel ?: JSONObject.NULL)
                        put("stressLevel", c.stressLevel ?: JSONObject.NULL)
                        put("satisfactionLevel", c.satisfactionLevel ?: JSONObject.NULL)
                        put("note", c.note)
                        put("updatedAtMillis", c.updatedAtMillis)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): BackupImportSummary {
        val root = JSONObject(jsonString)
        if (root.optString("app") != "LifeRadar") {
            throw IllegalArgumentException("This file is not a valid LifeRadar backup.")
        }

        taskDao.deleteAllTasks()
        eventDao.deleteAllEvents()
        habitDao.deleteAllHabits()
        reminderDao.deleteAllReminders()
        noteDao.deleteAllNotes()
        goalDao.deleteAllGoals()
        dailyCheckInDao.deleteAllCheckIns()
        categoryDao.deleteAll()

        val oldToNewCategoryId = mutableMapOf<Long, Long>()
        val categoriesArray = root.optJSONArray("categories") ?: JSONArray()
        var catCount = 0
        for (i in 0 until categoriesArray.length()) {
            val obj = categoriesArray.getJSONObject(i)
            val oldId = obj.optLong("id", -1L)
            val newId = categoryDao.insert(
                LifeCategoryEntity(
                    name = obj.optString("name", "Category"),
                    iconKey = obj.optString("iconKey", "folder"),
                    colorHex = obj.optLong("colorHex", 0xFF4F7CFF),
                    sortOrder = obj.optInt("sortOrder", i),
                    isHidden = obj.optBoolean("isHidden", false),
                    isCustom = obj.optBoolean("isCustom", false)
                )
            )
            if (oldId != -1L) oldToNewCategoryId[oldId] = newId
            catCount++
        }
        if (catCount == 0) ensureDefaultCategoriesSeeded()

        val tasksArray = root.optJSONArray("tasks") ?: JSONArray()
        var taskCount = 0
        var subtaskCount = 0
        for (i in 0 until tasksArray.length()) {
            val obj = tasksArray.getJSONObject(i)
            val mappedCatId = if (obj.isNull("categoryId")) null else oldToNewCategoryId[obj.optLong("categoryId")]
            val taskId = taskDao.insertTask(
                TaskEntity(
                    title = obj.optString("title", "Untitled Task"),
                    notes = obj.optString("notes", ""),
                    categoryId = mappedCatId,
                    priorityLevel = obj.optInt("priorityLevel", 2),
                    userImportance = obj.optInt("userImportance", 3).coerceIn(1, 5),
                    dueAtMillis = if (obj.isNull("dueAtMillis")) null else obj.optLong("dueAtMillis"),
                    estimatedMinutes = obj.optInt("estimatedMinutes", 30),
                    isCompleted = obj.optBoolean("isCompleted", false),
                    completedAtMillis = if (obj.isNull("completedAtMillis")) null else obj.optLong("completedAtMillis"),
                    needsAdvancePrep = obj.optBoolean("needsAdvancePrep", false),
                    prepLeadDays = obj.optInt("prepLeadDays", 2),
                    reminderAtMillis = if (obj.isNull("reminderAtMillis")) null else obj.optLong("reminderAtMillis"),
                    projectLabel = obj.optString("projectLabel", ""),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
            taskCount++
            val subtasksArray = obj.optJSONArray("subtasks") ?: JSONArray()
            val subtasks = mutableListOf<SubtaskEntity>()
            for (j in 0 until subtasksArray.length()) {
                val stObj = subtasksArray.getJSONObject(j)
                subtasks.add(
                    SubtaskEntity(
                        taskId = taskId,
                        title = stObj.optString("title", ""),
                        isCompleted = stObj.optBoolean("isCompleted", false),
                        sortOrder = stObj.optInt("sortOrder", j)
                    )
                )
            }
            if (subtasks.isNotEmpty()) {
                taskDao.insertSubtasks(subtasks)
                subtaskCount += subtasks.size
            }
        }

        val eventsArray = root.optJSONArray("events") ?: JSONArray()
        var eventCount = 0
        for (i in 0 until eventsArray.length()) {
            val obj = eventsArray.getJSONObject(i)
            val mappedCatId = if (obj.isNull("categoryId")) null else oldToNewCategoryId[obj.optLong("categoryId")]
            eventDao.insertEvent(
                EventEntity(
                    title = obj.optString("title", "Event"),
                    notes = obj.optString("notes", ""),
                    categoryId = mappedCatId,
                    startAtMillis = obj.optLong("startAtMillis", System.currentTimeMillis()),
                    endAtMillis = obj.optLong("endAtMillis", System.currentTimeMillis() + 3600_000L),
                    location = obj.optString("location", ""),
                    reminderMinutesBefore = obj.optInt("reminderMinutesBefore", 30),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
            eventCount++
        }

        val habitsArray = root.optJSONArray("habits") ?: JSONArray()
        var habitCount = 0
        for (i in 0 until habitsArray.length()) {
            val obj = habitsArray.getJSONObject(i)
            val mappedCatId = if (obj.isNull("categoryId")) null else oldToNewCategoryId[obj.optLong("categoryId")]
            habitDao.insertHabit(
                HabitEntity(
                    title = obj.optString("title", "Habit"),
                    categoryId = mappedCatId,
                    targetDaysPerWeek = obj.optInt("targetDaysPerWeek", 5),
                    currentStreak = obj.optInt("currentStreak", 0),
                    bestStreak = obj.optInt("bestStreak", 0),
                    lastCompletedEpochDay = if (obj.isNull("lastCompletedEpochDay")) null else obj.optLong("lastCompletedEpochDay"),
                    totalCompletions = obj.optInt("totalCompletions", 0),
                    isArchived = obj.optBoolean("isArchived", false),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
            habitCount++
        }

        val remindersArray = root.optJSONArray("reminders") ?: JSONArray()
        var reminderCount = 0
        for (i in 0 until remindersArray.length()) {
            val obj = remindersArray.getJSONObject(i)
            val mappedCatId = if (obj.isNull("categoryId")) null else oldToNewCategoryId[obj.optLong("categoryId")]
            reminderDao.insertReminder(
                ReminderEntity(
                    title = obj.optString("title", "Reminder"),
                    notes = obj.optString("notes", ""),
                    categoryId = mappedCatId,
                    remindAtMillis = obj.optLong("remindAtMillis", System.currentTimeMillis()),
                    isDone = obj.optBoolean("isDone", false),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
            reminderCount++
        }

        val notesArray = root.optJSONArray("notes") ?: JSONArray()
        var noteCount = 0
        for (i in 0 until notesArray.length()) {
            val obj = notesArray.getJSONObject(i)
            val mappedCatId = if (obj.isNull("categoryId")) null else oldToNewCategoryId[obj.optLong("categoryId")]
            noteDao.insertNote(
                NoteEntity(
                    title = obj.optString("title", "Note"),
                    content = obj.optString("content", ""),
                    categoryId = mappedCatId,
                    isPinned = obj.optBoolean("isPinned", false),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
            noteCount++
        }

        val goalsArray = root.optJSONArray("goals") ?: JSONArray()
        var goalCount = 0
        for (i in 0 until goalsArray.length()) {
            val obj = goalsArray.getJSONObject(i)
            val mappedCatId = if (obj.isNull("categoryId")) null else oldToNewCategoryId[obj.optLong("categoryId")]
            goalDao.insertGoal(
                GoalEntity(
                    title = obj.optString("title", "Goal"),
                    description = obj.optString("description", ""),
                    categoryId = mappedCatId,
                    targetDateMillis = if (obj.isNull("targetDateMillis")) null else obj.optLong("targetDateMillis"),
                    progressPercent = obj.optInt("progressPercent", 0),
                    isCompleted = obj.optBoolean("isCompleted", false),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
            goalCount++
        }

        val checkInsArray = root.optJSONArray("dailyCheckIns") ?: JSONArray()
        for (i in 0 until checkInsArray.length()) {
            val obj = checkInsArray.getJSONObject(i)
            val epochDay = obj.optLong("epochDay", -1L)
            if (epochDay >= 0L) {
                dailyCheckInDao.upsertCheckIn(
                    DailyCheckInEntity(
                        epochDay = epochDay,
                        energyLevel = if (obj.isNull("energyLevel")) null else obj.optInt("energyLevel").coerceIn(1, 5),
                        moodLevel = if (obj.isNull("moodLevel")) null else obj.optInt("moodLevel").coerceIn(1, 5),
                        stressLevel = if (obj.isNull("stressLevel")) null else obj.optInt("stressLevel").coerceIn(1, 5),
                        satisfactionLevel = if (obj.isNull("satisfactionLevel")) null else obj.optInt("satisfactionLevel").coerceIn(1, 5),
                        note = obj.optString("note", ""),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        return BackupImportSummary(
            categoriesImported = catCount,
            tasksImported = taskCount,
            subtasksImported = subtaskCount,
            eventsImported = eventCount,
            habitsImported = habitCount,
            remindersImported = reminderCount,
            notesImported = noteCount,
            goalsImported = goalCount
        )
    }

    suspend fun deleteAllUserData() {
        taskDao.deleteAllTasks()
        eventDao.deleteAllEvents()
        habitDao.deleteAllHabits()
        reminderDao.deleteAllReminders()
        noteDao.deleteAllNotes()
        goalDao.deleteAllGoals()
        dailyCheckInDao.deleteAllCheckIns()
        categoryDao.deleteAll()
        ensureDefaultCategoriesSeeded()
    }
}
