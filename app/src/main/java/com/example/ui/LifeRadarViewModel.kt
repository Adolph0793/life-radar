package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.FirebaseLifeAssistantService
import com.example.ai.LifeAssistantGateway
import com.example.ai.TaskBreakdownProposal
import com.example.data.local.DailyCheckInEntity
import com.example.data.local.EventEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeCategoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.PriorityRankingWeights
import com.example.data.local.ReminderEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.LifeRadarRepository
import com.example.domain.DashboardAnalyticsEngine
import com.example.domain.DashboardModel
import com.example.domain.DateTimeFormatters
import com.example.domain.RadarAnalyzer
import com.example.domain.RadarSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "LifeRadarViewModel"

enum class TaskFilter(val label: String) {
    ACTIVE("Active"),
    TODAY("Today"),
    OVERDUE("Overdue"),
    HIGH_PRIORITY("High Priority"),
    COMPLETED("Completed"),
    ALL("All")
}

enum class TaskSort(val label: String) {
    SMART("Smart Priority"),
    DUE_DATE("Due Date"),
    RECENT("Recently Added")
}

data class AssistantMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Loading : AssistantUiState
    data class Streaming(val partialText: String) : AssistantUiState
    data class Error(val message: String) : AssistantUiState
}

sealed interface BreakdownUiState {
    data object Idle : BreakdownUiState
    data object Loading : BreakdownUiState
    data class Ready(val proposal: TaskBreakdownProposal) : BreakdownUiState
    data class Error(val message: String) : BreakdownUiState
}

data class ActiveFocusSession(
    val taskId: Long,
    val taskTitle: String,
    val targetMinutes: Int,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = true
)

data class LifeRadarUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val categories: List<LifeCategoryEntity> = emptyList(),
    val visibleCategories: List<LifeCategoryEntity> = emptyList(),
    val tasks: List<TaskWithSubtasks> = emptyList(),
    val events: List<EventEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val dailyCheckIns: List<DailyCheckInEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val snapshot: RadarSnapshot = RadarAnalyzer.analyze(
        tasks = emptyList(),
        events = emptyList(),
        habits = emptyList(),
        categories = emptyList(),
        dailyCapacityMinutes = 360
    ),
    val dashboard: DashboardModel = DashboardAnalyticsEngine.build(
        tasks = emptyList(),
        events = emptyList(),
        habits = emptyList(),
        reminders = emptyList(),
        goals = emptyList(),
        checkIns = emptyList(),
        snapshot = RadarAnalyzer.analyze(
            tasks = emptyList(),
            events = emptyList(),
            habits = emptyList(),
            categories = emptyList(),
            dailyCapacityMinutes = 360
        ),
        preferences = UserPreferences()
    )
)

private data class SecondaryRecords(
    val reminders: List<ReminderEntity>,
    val notes: List<NoteEntity>,
    val goals: List<GoalEntity>,
    val checkIns: List<DailyCheckInEntity>
)

private data class RefreshContext(
    val preferences: UserPreferences,
    val nowMillis: Long,
    val isRefreshing: Boolean
)

class LifeRadarViewModel(
    private val repository: LifeRadarRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val assistantService: LifeAssistantGateway
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _taskFilter = MutableStateFlow(TaskFilter.ACTIVE)
    val taskFilter: StateFlow<TaskFilter> = _taskFilter.asStateFlow()

    private val _taskSort = MutableStateFlow(TaskSort.SMART)
    val taskSort: StateFlow<TaskSort> = _taskSort.asStateFlow()

    private val _selectedCategoryFilterId = MutableStateFlow<Long?>(null)
    val selectedCategoryFilterId: StateFlow<Long?> = _selectedCategoryFilterId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _assistantMessages = MutableStateFlow<List<AssistantMessage>>(emptyList())
    val assistantMessages: StateFlow<List<AssistantMessage>> = _assistantMessages.asStateFlow()

    private val _assistantState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val assistantState: StateFlow<AssistantUiState> = _assistantState.asStateFlow()

    private val _breakdownState = MutableStateFlow<BreakdownUiState>(BreakdownUiState.Idle)
    val breakdownState: StateFlow<BreakdownUiState> = _breakdownState.asStateFlow()

    private val _dashboardNowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _isRefreshing = MutableStateFlow(false)

    private val _focusSession = MutableStateFlow<ActiveFocusSession?>(null)
    val focusSession: StateFlow<ActiveFocusSession?> = _focusSession.asStateFlow()
    private var focusTickerJob: Job? = null

    private var nextMessageId = 1L

    private val secondaryRecordsFlow = combine(
        repository.allReminders,
        repository.allNotes,
        repository.allGoals,
        repository.allDailyCheckIns
    ) { reminders, notes, goals, checkIns ->
        SecondaryRecords(reminders, notes, goals, checkIns)
    }

    private val refreshContextFlow = combine(
        preferencesRepository.preferencesFlow,
        _dashboardNowMillis,
        _isRefreshing
    ) { prefs, nowMillis, isRefreshing ->
        RefreshContext(prefs, nowMillis, isRefreshing)
    }

    val uiState: StateFlow<LifeRadarUiState> = combine(
        repository.allCategories,
        repository.allTasks,
        repository.allEvents,
        repository.activeHabits,
        combine(secondaryRecordsFlow, refreshContextFlow) { sec, ctx -> sec to ctx }
    ) { categories, tasks, events, habits, (sec, ctx) ->
        val prefs = ctx.preferences
        val nowMillis = ctx.nowMillis
        val snapshot = RadarAnalyzer.analyze(
            tasks = tasks,
            events = events,
            habits = habits,
            categories = categories,
            dailyCapacityMinutes = prefs.dailyCapacityMinutes,
            nowMillis = nowMillis
        )
        val dashboard = DashboardAnalyticsEngine.build(
            tasks = tasks,
            events = events,
            habits = habits,
            reminders = sec.reminders,
            goals = sec.goals,
            checkIns = sec.checkIns,
            snapshot = snapshot,
            preferences = prefs,
            nowMillis = nowMillis
        )
        LifeRadarUiState(
            isLoading = false,
            isRefreshing = ctx.isRefreshing,
            categories = categories,
            visibleCategories = categories.filter { !it.isHidden },
            tasks = tasks,
            events = events,
            habits = habits,
            reminders = sec.reminders,
            notes = sec.notes,
            goals = sec.goals,
            dailyCheckIns = sec.checkIns,
            preferences = prefs,
            snapshot = snapshot,
            dashboard = dashboard
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LifeRadarUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            try {
                repository.ensureDefaultCategoriesSeeded()
            } catch (e: Exception) {
                Log.e(TAG, "Failed seeding default life categories", e)
            }
        }
    }

    fun setTaskFilter(filter: TaskFilter) {
        _taskFilter.value = filter
    }

    fun setTaskSort(sort: TaskSort) {
        _taskSort.value = sort
    }

    fun setSelectedCategoryFilter(categoryId: Long?) {
        _selectedCategoryFilterId.value = if (_selectedCategoryFilterId.value == categoryId) null else categoryId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Onboarding & Profile Personalization ---
    fun setOnboardingStep(step: Int) {
        viewModelScope.launch { preferencesRepository.setOnboardingStep(step) }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            _snackbarEvents.tryEmit("Welcome to your personalized LifeRadar")
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingStep(0)
            preferencesRepository.setOnboardingCompleted(false)
        }
    }

    fun savePersonalProfile(
        displayName: String,
        languageName: String,
        countryName: String,
        timeZoneId: String,
        weekStartDay: String,
        use24HourFormat: Boolean
    ) {
        viewModelScope.launch {
            preferencesRepository.updatePersonalProfile(
                displayName = displayName,
                languageName = languageName,
                countryName = countryName,
                timeZoneId = timeZoneId,
                weekStartDay = weekStartDay,
                use24HourFormat = use24HourFormat
            )
        }
    }

    fun saveProfilePhotoPath(path: String) {
        viewModelScope.launch {
            preferencesRepository.setProfilePhotoPath(path)
            _snackbarEvents.tryEmit(if (path.isNotBlank()) "Profile photo updated" else "Profile photo removed")
        }
    }

    fun saveSelectedLifeAreas(areas: Set<String>) {
        viewModelScope.launch {
            preferencesRepository.setSelectedLifeAreas(areas)
            if (areas.isNotEmpty()) {
                repository.applySelectedOnboardingAreas(areas)
            }
        }
    }

    fun saveDailySchedule(
        wakeUpMinutes: Int,
        bedTimeMinutes: Int,
        workStartMinutes: Int,
        workEndMinutes: Int,
        preferredPlanningMinutes: Int,
        preferredBreakMinutes: Int
    ) {
        viewModelScope.launch {
            preferencesRepository.updateDailySchedule(
                wakeUpMinutes = wakeUpMinutes,
                bedTimeMinutes = bedTimeMinutes,
                workStartMinutes = workStartMinutes,
                workEndMinutes = workEndMinutes,
                preferredPlanningMinutes = preferredPlanningMinutes,
                preferredBreakMinutes = preferredBreakMinutes
            )
        }
    }

    fun savePriorityPreferences(planningStyle: String, reminderIntensity: String) {
        viewModelScope.launch {
            preferencesRepository.updatePriorityPreferences(planningStyle, reminderIntensity)
        }
    }

    fun saveNotificationChannels(
        dailyBriefing: Boolean,
        taskReminders: Boolean,
        eventReminders: Boolean,
        deadlineAlerts: Boolean,
        habitReminders: Boolean,
        eveningReview: Boolean,
        weeklyPlanning: Boolean
    ) {
        viewModelScope.launch {
            preferencesRepository.updateNotificationChannels(
                dailyBriefing = dailyBriefing,
                taskReminders = taskReminders,
                eventReminders = eventReminders,
                deadlineAlerts = deadlineAlerts,
                habitReminders = habitReminders,
                eveningReview = eveningReview,
                weeklyPlanning = weeklyPlanning
            )
        }
    }

    // --- Task CRUD ---
    fun saveTask(
        existingTask: TaskEntity? = null,
        title: String,
        notes: String = "",
        categoryId: Long? = null,
        priority: TaskPriority = TaskPriority.MEDIUM,
        dueAtMillis: Long? = null,
        estimatedMinutes: Int = 30,
        needsAdvancePrep: Boolean = false,
        prepLeadDays: Int = 2,
        reminderAtMillis: Long? = null,
        projectLabel: String = "",
        initialSubtasks: List<String> = emptyList(),
        userImportance: Int = 3
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            _snackbarEvents.tryEmit("Task title cannot be empty.")
            return
        }
        viewModelScope.launch {
            try {
                val base = existingTask?.copy(
                    title = cleanTitle,
                    notes = notes.trim(),
                    categoryId = categoryId,
                    priorityLevel = priority.level,
                    userImportance = userImportance.coerceIn(1, 5),
                    dueAtMillis = dueAtMillis,
                    estimatedMinutes = estimatedMinutes.coerceIn(5, 720),
                    needsAdvancePrep = needsAdvancePrep,
                    prepLeadDays = prepLeadDays.coerceIn(1, 30),
                    reminderAtMillis = reminderAtMillis,
                    projectLabel = projectLabel.trim()
                ) ?: TaskEntity(
                    title = cleanTitle,
                    notes = notes.trim(),
                    categoryId = categoryId,
                    priorityLevel = priority.level,
                    userImportance = userImportance.coerceIn(1, 5),
                    dueAtMillis = dueAtMillis,
                    estimatedMinutes = estimatedMinutes.coerceIn(5, 720),
                    needsAdvancePrep = needsAdvancePrep,
                    prepLeadDays = prepLeadDays.coerceIn(1, 30),
                    reminderAtMillis = reminderAtMillis,
                    projectLabel = projectLabel.trim()
                )
                val notificationsAllowed = uiState.value.preferences.notificationsEnabled &&
                    uiState.value.preferences.notifyTaskReminders
                repository.saveTask(
                    task = base,
                    initialSubtaskTitles = initialSubtasks,
                    scheduleNotification = notificationsAllowed && reminderAtMillis != null
                )
                _snackbarEvents.tryEmit(if (existingTask == null) "Task saved" else "Task updated")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving task", e)
                _snackbarEvents.tryEmit("Unable to save task: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            try {
                repository.toggleTaskCompleted(task)
                _snackbarEvents.tryEmit(
                    if (!task.isCompleted) "Completed: ${task.title}" else "Reopened: ${task.title}"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed toggling task", e)
                _snackbarEvents.tryEmit("Failed to update task.")
            }
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _dashboardNowMillis.value = System.currentTimeMillis()
            delay(320)
            _isRefreshing.value = false
        }
    }

    // --- Active Focus Timer ("Start task") ---
    fun startFocusTask(task: TaskEntity) {
        focusTickerJob?.cancel()
        _focusSession.value = ActiveFocusSession(
            taskId = task.id,
            taskTitle = task.title,
            targetMinutes = task.estimatedMinutes.coerceIn(5, 240),
            elapsedSeconds = 0,
            isRunning = true
        )
        startFocusTicker()
        _snackbarEvents.tryEmit("Focus session started: ${task.title}")
    }

    fun toggleFocusPause() {
        val current = _focusSession.value ?: return
        val nextRunning = !current.isRunning
        _focusSession.value = current.copy(isRunning = nextRunning)
        if (nextRunning) {
            startFocusTicker()
        } else {
            focusTickerJob?.cancel()
        }
    }

    fun stopFocusSession() {
        focusTickerJob?.cancel()
        _focusSession.value = null
    }

    fun completeFocusedTask() {
        val session = _focusSession.value ?: return
        val matching = uiState.value.tasks.firstOrNull { it.task.id == session.taskId }?.task
        stopFocusSession()
        if (matching != null && !matching.isCompleted) {
            toggleTaskCompleted(matching)
        }
    }

    private fun startFocusTicker() {
        focusTickerJob?.cancel()
        focusTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _focusSession.update { current ->
                    if (current != null && current.isRunning) {
                        current.copy(elapsedSeconds = current.elapsedSeconds + 1)
                    } else {
                        current
                    }
                }
            }
        }
    }

    // --- Dashboard Personalization & Daily Energy/Balance ---
    fun savePriorityRankingWeights(weights: PriorityRankingWeights) {
        viewModelScope.launch {
            preferencesRepository.updatePriorityRankingWeights(weights)
            _snackbarEvents.tryEmit("Priority ranking updated")
        }
    }

    fun setShowDailyBalanceCard(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowDailyBalanceCard(show)
        }
    }

    fun saveTodayCheckIn(
        energyLevel: Int?,
        moodLevel: Int?,
        stressLevel: Int?,
        satisfactionLevel: Int?,
        note: String = ""
    ) {
        viewModelScope.launch {
            try {
                val todayEpoch = DateTimeFormatters.todayEpochDay()
                repository.saveDailyCheckIn(
                    DailyCheckInEntity(
                        epochDay = todayEpoch,
                        energyLevel = energyLevel?.coerceIn(1, 5),
                        moodLevel = moodLevel?.coerceIn(1, 5),
                        stressLevel = stressLevel?.coerceIn(1, 5),
                        satisfactionLevel = satisfactionLevel?.coerceIn(1, 5),
                        note = note.trim()
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving daily check-in", e)
                _snackbarEvents.tryEmit("Unable to save check-in.")
            }
        }
    }

    fun rescheduleTaskToToday(task: TaskEntity) {
        viewModelScope.launch {
            try {
                repository.rescheduleTask(task, DateTimeFormatters.addDaysAtHour(0, 18, 0))
                _snackbarEvents.tryEmit("Moved \"${task.title}\" to Today")
            } catch (e: Exception) {
                Log.e(TAG, "Failed rescheduling task", e)
                _snackbarEvents.tryEmit("Could not reschedule task.")
            }
        }
    }

    fun postponeTaskLaterToday(task: TaskEntity) {
        viewModelScope.launch {
            try {
                val target = minOf(
                    DateTimeFormatters.addHoursFromNow(3),
                    DateTimeFormatters.endOfDayMillis() - 30 * 60_000L
                )
                repository.rescheduleTask(task, target)
                _snackbarEvents.tryEmit("Postponed \"${task.title}\" to later today")
            } catch (e: Exception) {
                Log.e(TAG, "Failed postponing task", e)
                _snackbarEvents.tryEmit("Could not postpone task.")
            }
        }
    }

    fun rescheduleTaskToTomorrow(task: TaskEntity) {
        viewModelScope.launch {
            try {
                repository.rescheduleTask(task, DateTimeFormatters.addDaysAtHour(1, 10, 0))
                _snackbarEvents.tryEmit("Moved \"${task.title}\" to Tomorrow")
            } catch (e: Exception) {
                Log.e(TAG, "Failed rescheduling task", e)
                _snackbarEvents.tryEmit("Could not reschedule task.")
            }
        }
    }

    fun postponeTaskNextWeek(task: TaskEntity) {
        viewModelScope.launch {
            try {
                repository.rescheduleTask(task, DateTimeFormatters.addDaysAtHour(7, 10, 0))
                _snackbarEvents.tryEmit("Moved \"${task.title}\" to next week")
            } catch (e: Exception) {
                Log.e(TAG, "Failed postponing task to next week", e)
                _snackbarEvents.tryEmit("Could not postpone task.")
            }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteTask(taskId)
                _snackbarEvents.tryEmit("Task deleted")
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting task", e)
                _snackbarEvents.tryEmit("Failed to delete task.")
            }
        }
    }

    fun addSubtask(taskId: Long, title: String, currentCount: Int) {
        if (title.trim().isBlank()) return
        viewModelScope.launch {
            try {
                repository.addSubtask(taskId, title, currentCount)
            } catch (e: Exception) {
                Log.e(TAG, "Failed adding subtask", e)
                _snackbarEvents.tryEmit("Failed to add step.")
            }
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            try {
                repository.toggleSubtask(subtask)
            } catch (e: Exception) {
                Log.e(TAG, "Failed toggling subtask", e)
            }
        }
    }

    fun deleteSubtask(subtaskId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteSubtask(subtaskId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting subtask", e)
            }
        }
    }

    // --- Event CRUD ---
    fun saveEvent(
        existingEvent: EventEntity? = null,
        title: String,
        notes: String = "",
        categoryId: Long? = null,
        startAtMillis: Long,
        endAtMillis: Long,
        location: String = "",
        reminderMinutesBefore: Int = 30
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            _snackbarEvents.tryEmit("Event title cannot be empty.")
            return
        }
        viewModelScope.launch {
            try {
                val safeEnd = if (endAtMillis <= startAtMillis) startAtMillis + 3600_000L else endAtMillis
                val event = existingEvent?.copy(
                    title = cleanTitle,
                    notes = notes.trim(),
                    categoryId = categoryId,
                    startAtMillis = startAtMillis,
                    endAtMillis = safeEnd,
                    location = location.trim(),
                    reminderMinutesBefore = reminderMinutesBefore
                ) ?: EventEntity(
                    title = cleanTitle,
                    notes = notes.trim(),
                    categoryId = categoryId,
                    startAtMillis = startAtMillis,
                    endAtMillis = safeEnd,
                    location = location.trim(),
                    reminderMinutesBefore = reminderMinutesBefore
                )
                repository.saveEvent(
                    event = event,
                    scheduleNotification = uiState.value.preferences.notificationsEnabled &&
                        uiState.value.preferences.notifyEventReminders
                )
                _snackbarEvents.tryEmit(if (existingEvent == null) "Event saved" else "Event updated")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving event", e)
                _snackbarEvents.tryEmit("Failed to save event.")
            }
        }
    }

    fun deleteEvent(eventId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteEvent(eventId)
                _snackbarEvents.tryEmit("Event deleted")
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting event", e)
            }
        }
    }

    // --- Habit CRUD ---
    fun saveHabit(title: String, categoryId: Long?, targetDaysPerWeek: Int) {
        val clean = title.trim()
        if (clean.isBlank()) {
            _snackbarEvents.tryEmit("Habit name cannot be empty.")
            return
        }
        viewModelScope.launch {
            try {
                repository.saveHabit(
                    HabitEntity(
                        title = clean,
                        categoryId = categoryId,
                        targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7)
                    )
                )
                _snackbarEvents.tryEmit("Habit saved")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving habit", e)
                _snackbarEvents.tryEmit("Failed to save habit.")
            }
        }
    }

    fun toggleHabitToday(habit: HabitEntity) {
        viewModelScope.launch {
            try {
                repository.toggleHabitToday(habit)
            } catch (e: Exception) {
                Log.e(TAG, "Failed toggling habit", e)
            }
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteHabit(habitId)
                _snackbarEvents.tryEmit("Habit removed")
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting habit", e)
            }
        }
    }

    // --- Reminder CRUD ---
    fun saveReminder(title: String, notes: String, categoryId: Long?, remindAtMillis: Long) {
        val clean = title.trim()
        if (clean.isBlank()) {
            _snackbarEvents.tryEmit("Reminder title cannot be empty.")
            return
        }
        viewModelScope.launch {
            try {
                repository.saveReminder(
                    reminder = ReminderEntity(
                        title = clean,
                        notes = notes.trim(),
                        categoryId = categoryId,
                        remindAtMillis = remindAtMillis
                    ),
                    scheduleNotification = uiState.value.preferences.notificationsEnabled
                )
                _snackbarEvents.tryEmit("Reminder saved")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving reminder", e)
                _snackbarEvents.tryEmit("Failed to save reminder.")
            }
        }
    }

    fun toggleReminderDone(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.toggleReminderDone(reminder)
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            _snackbarEvents.tryEmit("Reminder deleted")
        }
    }

    // --- Note CRUD ---
    fun saveNote(title: String, content: String, categoryId: Long?, isPinned: Boolean = false) {
        val clean = title.trim()
        if (clean.isBlank()) {
            _snackbarEvents.tryEmit("Note title cannot be empty.")
            return
        }
        viewModelScope.launch {
            try {
                repository.saveNote(
                    NoteEntity(
                        title = clean,
                        content = content.trim(),
                        categoryId = categoryId,
                        isPinned = isPinned
                    )
                )
                _snackbarEvents.tryEmit("Note saved")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving note", e)
                _snackbarEvents.tryEmit("Failed to save note.")
            }
        }
    }

    fun toggleNotePinned(note: NoteEntity) {
        viewModelScope.launch { repository.toggleNotePinned(note) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repository.deleteNote(id)
            _snackbarEvents.tryEmit("Note deleted")
        }
    }

    // --- Goal CRUD ---
    fun saveGoal(
        title: String,
        description: String,
        categoryId: Long?,
        targetDateMillis: Long?,
        progressPercent: Int = 0
    ) {
        val clean = title.trim()
        if (clean.isBlank()) {
            _snackbarEvents.tryEmit("Goal title cannot be empty.")
            return
        }
        viewModelScope.launch {
            try {
                repository.saveGoal(
                    GoalEntity(
                        title = clean,
                        description = description.trim(),
                        categoryId = categoryId,
                        targetDateMillis = targetDateMillis,
                        progressPercent = progressPercent.coerceIn(0, 100),
                        isCompleted = progressPercent >= 100
                    )
                )
                _snackbarEvents.tryEmit("Goal saved")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving goal", e)
                _snackbarEvents.tryEmit("Failed to save goal.")
            }
        }
    }

    fun updateGoalProgress(goal: GoalEntity, progressPercent: Int) {
        viewModelScope.launch {
            repository.updateGoalProgress(goal, progressPercent)
        }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteGoal(id)
            _snackbarEvents.tryEmit("Goal deleted")
        }
    }

    // --- Categories CRUD ---
    fun saveCategory(
        existing: LifeCategoryEntity?,
        name: String,
        iconKey: String,
        colorHex: Long
    ) {
        val clean = name.trim()
        if (clean.isBlank()) {
            _snackbarEvents.tryEmit("Category name cannot be empty.")
            return
        }
        viewModelScope.launch {
            try {
                val entity = existing?.copy(
                    name = clean,
                    iconKey = iconKey,
                    colorHex = colorHex
                ) ?: LifeCategoryEntity(
                    name = clean,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    sortOrder = uiState.value.categories.size,
                    isCustom = true
                )
                repository.saveCategory(entity)
                _snackbarEvents.tryEmit(if (existing == null) "Category added" else "Category updated")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving category", e)
                _snackbarEvents.tryEmit("Failed to save category.")
            }
        }
    }

    fun toggleCategoryHidden(category: LifeCategoryEntity) {
        viewModelScope.launch { repository.toggleCategoryHidden(category) }
    }

    fun moveCategory(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.moveCategoryOrder(uiState.value.categories, fromIndex, toIndex)
        }
    }

    fun deleteCategory(category: LifeCategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            _snackbarEvents.tryEmit("Removed category \"${category.name}\"")
        }
    }

    // --- Preferences & Privacy ---
    fun setThemeMode(mode: String) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDailyCapacityMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDailyCapacityMinutes(minutes) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setAiConsent(consented: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAiContextSharingConsented(consented)
            _snackbarEvents.tryEmit(
                if (consented) "AI Life Assistant enabled" else "AI context sharing paused"
            )
        }
    }

    fun setUserDisplayName(name: String) {
        viewModelScope.launch { preferencesRepository.setUserDisplayName(name) }
    }

    // --- Backup & Restore ---
    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun restoreFromBackupJson(json: String, completeOnboardingAfter: Boolean = false) {
        viewModelScope.launch {
            try {
                val summary = repository.importBackupJson(json)
                if (completeOnboardingAfter) {
                    preferencesRepository.setOnboardingCompleted(true)
                }
                _snackbarEvents.tryEmit(
                    "Restored ${summary.tasksImported} tasks, ${summary.eventsImported} events, ${summary.goalsImported} goals"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed restoring backup", e)
                _snackbarEvents.tryEmit("Restore failed: ${e.localizedMessage ?: "Invalid backup file"}")
            }
        }
    }

    fun deleteAllLocalData() {
        viewModelScope.launch {
            try {
                repository.deleteAllUserData()
                _assistantMessages.value = emptyList()
                _breakdownState.value = BreakdownUiState.Idle
                _snackbarEvents.tryEmit("All local user data cleared")
            } catch (e: Exception) {
                Log.e(TAG, "Failed wiping data", e)
                _snackbarEvents.tryEmit("Failed to clear local data.")
            }
        }
    }

    // --- AI Life Assistant (Firebase AI Logic) ---
    fun sendAssistantPrompt(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) return
        val current = uiState.value
        if (!current.preferences.aiContextSharingConsented) {
            _assistantState.value = AssistantUiState.Error(
                "Please review and accept the Privacy Disclosure before sending requests to the AI Life Assistant."
            )
            return
        }

        val userMsg = AssistantMessage(id = nextMessageId++, isUser = true, text = cleanPrompt)
        val assistantMsgId = nextMessageId++
        _assistantMessages.update { it + userMsg }
        _assistantState.value = AssistantUiState.Loading

        val contextSummary = FirebaseLifeAssistantService.buildFactualContextSummary(
            snapshot = current.snapshot,
            tasks = current.tasks,
            events = current.events,
            habits = current.habits,
            categories = current.categories
        )

        viewModelScope.launch {
            val accumulated = StringBuilder()
            try {
                withTimeout(60_000L) {
                    assistantService.streamLifeAdvice(cleanPrompt, contextSummary).collect { chunk ->
                        accumulated.append(chunk)
                        val textNow = accumulated.toString()
                        _assistantState.value = AssistantUiState.Streaming(textNow)
                        _assistantMessages.update { list ->
                            val existingIndex = list.indexOfFirst { it.id == assistantMsgId }
                            if (existingIndex >= 0) {
                                list.toMutableList().apply {
                                    this[existingIndex] = AssistantMessage(
                                        id = assistantMsgId,
                                        isUser = false,
                                        text = textNow,
                                        isStreaming = true
                                    )
                                }
                            } else {
                                list + AssistantMessage(
                                    id = assistantMsgId,
                                    isUser = false,
                                    text = textNow,
                                    isStreaming = true
                                )
                            }
                        }
                    }
                }
                if (accumulated.isNotBlank()) {
                    val finalText = accumulated.toString()
                    _assistantMessages.update { list ->
                        list.map {
                            if (it.id == assistantMsgId) it.copy(text = finalText, isStreaming = false) else it
                        }
                    }
                    _assistantState.value = AssistantUiState.Idle
                } else {
                    _assistantState.value = AssistantUiState.Error("The AI assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI assistant streaming timed out", e)
                _assistantState.value = AssistantUiState.Error("Request timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI Logic request failed", e)
                _assistantState.value = AssistantUiState.Error(
                    e.localizedMessage ?: "AI assistant request failed. Check your connection and try again."
                )
            }
        }
    }

    fun requestTaskBreakdown(goalOrTask: String) {
        val clean = goalOrTask.trim()
        if (clean.isBlank()) {
            _snackbarEvents.tryEmit("Enter a goal or task to break down.")
            return
        }
        val current = uiState.value
        if (!current.preferences.aiContextSharingConsented) {
            _breakdownState.value = BreakdownUiState.Error(
                "Please accept the Privacy Disclosure first to use AI task breakdowns."
            )
            return
        }

        _breakdownState.value = BreakdownUiState.Loading
        val contextSummary = FirebaseLifeAssistantService.buildFactualContextSummary(
            snapshot = current.snapshot,
            tasks = current.tasks,
            events = current.events,
            habits = current.habits,
            categories = current.categories
        )

        viewModelScope.launch {
            try {
                val proposal = assistantService.generateTaskBreakdown(clean, contextSummary)
                _breakdownState.value = BreakdownUiState.Ready(proposal)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Breakdown timed out", e)
                _breakdownState.value = BreakdownUiState.Error("Breakdown timed out after 60 seconds. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Breakdown generation failed", e)
                _breakdownState.value = BreakdownUiState.Error(
                    e.localizedMessage ?: "Failed to generate structured breakdown."
                )
            }
        }
    }

    fun confirmAndSaveBreakdown(proposal: TaskBreakdownProposal, categoryId: Long?) {
        val duplicateExists = uiState.value.tasks.any {
            !it.task.isCompleted && it.task.title.equals(proposal.title, ignoreCase = true)
        }
        if (duplicateExists) {
            _snackbarEvents.tryEmit("A matching active task already exists — skipped duplicate.")
            _breakdownState.value = BreakdownUiState.Idle
            return
        }

        val priority = when (proposal.priorityLabel.uppercase()) {
            "CRITICAL" -> TaskPriority.CRITICAL
            "HIGH" -> TaskPriority.HIGH
            "LOW" -> TaskPriority.LOW
            else -> TaskPriority.MEDIUM
        }
        saveTask(
            title = proposal.title,
            notes = "${proposal.rationale}\n\nPacing note: ${proposal.recoveryNote}",
            categoryId = categoryId,
            priority = priority,
            dueAtMillis = DateTimeFormatters.addDaysAtHour(1, 18, 0),
            estimatedMinutes = proposal.estimatedMinutes,
            initialSubtasks = proposal.suggestedSubtasks
        )
        _breakdownState.value = BreakdownUiState.Idle
    }

    fun dismissBreakdownProposal() {
        _breakdownState.value = BreakdownUiState.Idle
    }

    fun clearAssistantConversation() {
        _assistantMessages.value = emptyList()
        _assistantState.value = AssistantUiState.Idle
    }

    class Factory(
        private val repository: LifeRadarRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val assistantService: LifeAssistantGateway
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LifeRadarViewModel(repository, preferencesRepository, assistantService) as T
        }
    }
}
