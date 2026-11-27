package com.example.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.domain.DateTimeFormatters
import com.example.ui.LifeRadarViewModel
import com.example.ui.components.CaptureType
import com.example.ui.components.LifeRadarFab
import com.example.ui.components.LifeRadarLoadingState
import com.example.ui.components.QuickCaptureBottomSheet
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TaskDetailBottomSheet
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object Routes {
    const val HOME = "home"
    const val TASKS = "tasks"
    const val CALENDAR = "calendar"
    const val RADAR = "radar"
    const val PROFILE = "profile"
    const val ASSISTANT = "assistant"
    const val SEARCH = "search"
    const val CATEGORIES = "categories"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelDestination(Routes.TASKS, "Tasks", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    TopLevelDestination(Routes.CALENDAR, "Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    TopLevelDestination(Routes.RADAR, "Radar", Icons.Filled.Radar, Icons.Outlined.Radar),
    TopLevelDestination(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun LifeRadarApp(
    viewModel: LifeRadarViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (uiState.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LifeRadarLoadingState()
        }
        return
    }

    // Prompt 02: Gate new or mid-onboarding users into the persistent resumable Onboarding flow
    if (!uiState.preferences.onboardingCompleted) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { _ ->
            OnboardingScreen(
                uiState = uiState,
                onSetStep = viewModel::setOnboardingStep,
                onSaveProfile = viewModel::savePersonalProfile,
                onSaveProfilePhotoPath = viewModel::saveProfilePhotoPath,
                onSaveLifeAreas = viewModel::saveSelectedLifeAreas,
                onSaveDailySchedule = viewModel::saveDailySchedule,
                onSavePriorityPreferences = viewModel::savePriorityPreferences,
                onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                onSaveNotificationChannels = viewModel::saveNotificationChannels,
                onCreateStarterTask = { title ->
                    viewModel.saveTask(
                        title = title,
                        categoryId = uiState.visibleCategories.firstOrNull()?.id,
                        priority = TaskPriority.MEDIUM,
                        dueAtMillis = DateTimeFormatters.addDaysAtHour(0, 18, 0)
                    )
                },
                onCreateStarterGoal = { title ->
                    viewModel.saveGoal(
                        title = title,
                        description = "",
                        categoryId = uiState.visibleCategories.firstOrNull()?.id,
                        targetDateMillis = DateTimeFormatters.addDaysAtHour(30, 18, 0)
                    )
                },
                onCreateStarterHabit = { title ->
                    viewModel.saveHabit(
                        title = title,
                        categoryId = uiState.visibleCategories.firstOrNull()?.id,
                        targetDaysPerWeek = 5
                    )
                },
                onCreateStarterEvent = { title ->
                    val start = DateTimeFormatters.addDaysAtHour(1, 10, 0)
                    viewModel.saveEvent(
                        title = title,
                        categoryId = uiState.visibleCategories.firstOrNull()?.id,
                        startAtMillis = start,
                        endAtMillis = start + TimeUnit.HOURS.toMillis(1)
                    )
                },
                onRestoreBackupJson = { json ->
                    viewModel.restoreFromBackupJson(json, completeOnboardingAfter = true)
                },
                onCompleteOnboarding = viewModel::completeOnboarding,
                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
            )
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val taskFilter by viewModel.taskFilter.collectAsStateWithLifecycle()
    val taskSort by viewModel.taskSort.collectAsStateWithLifecycle()
    val selectedCategoryFilterId by viewModel.selectedCategoryFilterId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val assistantMessages by viewModel.assistantMessages.collectAsStateWithLifecycle()
    val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
    val breakdownState by viewModel.breakdownState.collectAsStateWithLifecycle()
    val focusSession by viewModel.focusSession.collectAsStateWithLifecycle()

    var showQuickCapture by remember { mutableStateOf(false) }
    var quickCaptureInitialType by remember { mutableStateOf(CaptureType.TASK) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var inspectedTaskId by remember { mutableStateOf<Long?>(null) }

    val reducedMotion = LocalReducedMotion.current
    val isTopLevel = currentRoute in topLevelDestinations.map { it.route }
    val showCaptureFab = currentRoute in setOf(Routes.HOME, Routes.TASKS, Routes.CALENDAR, Routes.RADAR)

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useNavigationRail) {
                    NavigationBar {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val radarBadgeCount = if (dest.route == Routes.RADAR) uiState.snapshot.totalForgetRisks else 0
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (radarBadgeCount > 0) {
                                                Badge { Text(radarBadgeCount.coerceAtMost(99).toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (showCaptureFab) {
                    LifeRadarFab(
                        text = "Capture",
                        onClick = {
                            editingTask = null
                            quickCaptureInitialType = when (currentRoute) {
                                Routes.CALENDAR -> CaptureType.EVENT
                                Routes.RADAR -> CaptureType.REMINDER
                                else -> CaptureType.TASK
                            }
                            showQuickCapture = true
                        },
                        modifier = Modifier.testTag("quick_capture_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useNavigationRail) {
                    NavigationRail {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val radarBadgeCount = if (dest.route == Routes.RADAR) uiState.snapshot.totalForgetRisks else 0
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (radarBadgeCount > 0) {
                                                Badge { Text(radarBadgeCount.coerceAtMost(99).toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    enterTransition = {
                        if (reducedMotion) EnterTransition.None else fadeIn(animationSpec = tween(220))
                    },
                    exitTransition = {
                        if (reducedMotion) ExitTransition.None else fadeOut(animationSpec = tween(180))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        DashboardScreen(
                            uiState = uiState,
                            focusSession = focusSession,
                            onRefresh = viewModel::refreshDashboard,
                            onOpenProfile = { navigateTopLevel(Routes.PROFILE) },
                            onOpenSearch = { navController.navigate(Routes.SEARCH) },
                            onOpenCalendar = { navigateTopLevel(Routes.CALENDAR) },
                            onOpenRadar = { navigateTopLevel(Routes.RADAR) },
                            onOpenTasks = { navigateTopLevel(Routes.TASKS) },
                            onOpenAssistant = { navController.navigate(Routes.ASSISTANT) },
                            onQuickCapture = { type ->
                                editingTask = null
                                quickCaptureInitialType = type
                                showQuickCapture = true
                            },
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onSelectTask = { inspectedTaskId = it.task.id },
                            onEditTask = { task ->
                                editingTask = task
                                quickCaptureInitialType = CaptureType.TASK
                                showQuickCapture = true
                            },
                            onStartFocusTask = viewModel::startFocusTask,
                            onToggleFocusPause = viewModel::toggleFocusPause,
                            onStopFocusSession = viewModel::stopFocusSession,
                            onCompleteFocusedTask = viewModel::completeFocusedTask,
                            onMoveToToday = viewModel::rescheduleTaskToToday,
                            onPostponeLaterToday = viewModel::postponeTaskLaterToday,
                            onRescheduleTomorrow = viewModel::rescheduleTaskToTomorrow,
                            onPostponeNextWeek = viewModel::postponeTaskNextWeek,
                            onToggleHabitToday = viewModel::toggleHabitToday,
                            onSaveRankingWeights = viewModel::savePriorityRankingWeights,
                            onSaveDailyCheckIn = { energy, mood, stress, satisfaction ->
                                viewModel.saveTodayCheckIn(energy, mood, stress, satisfaction)
                            },
                            onSetShowDailyBalanceCard = viewModel::setShowDailyBalanceCard
                        )
                    }

                    composable(Routes.TASKS) {
                        TasksScreen(
                            uiState = uiState,
                            selectedFilter = taskFilter,
                            selectedSort = taskSort,
                            selectedCategoryId = selectedCategoryFilterId,
                            onOpenAssistant = { navController.navigate(Routes.ASSISTANT) },
                            onSelectFilter = viewModel::setTaskFilter,
                            onSelectSort = viewModel::setTaskSort,
                            onSelectCategory = viewModel::setSelectedCategoryFilter,
                            onQuickCapture = { type ->
                                editingTask = null
                                quickCaptureInitialType = type
                                showQuickCapture = true
                            },
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onDeleteTask = viewModel::deleteTask,
                            onSelectTask = { inspectedTaskId = it.task.id },
                            onToggleNotePinned = viewModel::toggleNotePinned,
                            onDeleteNote = viewModel::deleteNote
                        )
                    }

                    composable(Routes.CALENDAR) {
                        CalendarScreen(
                            uiState = uiState,
                            onOpenAssistant = { navController.navigate(Routes.ASSISTANT) },
                            onQuickCapture = { type ->
                                editingTask = null
                                quickCaptureInitialType = type
                                showQuickCapture = true
                            },
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onSelectTask = { inspectedTaskId = it.task.id },
                            onDeleteEvent = viewModel::deleteEvent,
                            onToggleReminder = viewModel::toggleReminderDone,
                            onDeleteReminder = viewModel::deleteReminder
                        )
                    }

                    composable(Routes.RADAR) {
                        RadarScreen(
                            uiState = uiState,
                            onOpenAssistant = { navController.navigate(Routes.ASSISTANT) },
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onRescheduleToday = viewModel::rescheduleTaskToToday,
                            onRescheduleTomorrow = viewModel::rescheduleTaskToTomorrow,
                            onSelectTask = { inspectedTaskId = it.task.id },
                            onToggleReminder = viewModel::toggleReminderDone,
                            onDeleteReminder = viewModel::deleteReminder,
                            onStepGoalProgress = viewModel::updateGoalProgress,
                            onDeleteGoal = viewModel::deleteGoal,
                            onToggleHabitToday = viewModel::toggleHabitToday,
                            onDeleteHabit = viewModel::deleteHabit,
                            onQuickCapture = { type ->
                                editingTask = null
                                quickCaptureInitialType = type
                                showQuickCapture = true
                            }
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            preferences = uiState.preferences,
                            visibleCategoryCount = uiState.visibleCategories.size,
                            onOpenAssistant = { navController.navigate(Routes.ASSISTANT) },
                            onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                            onReopenOnboarding = viewModel::reopenOnboarding,
                            onSaveProfile = viewModel::savePersonalProfile,
                            onSaveProfilePhotoPath = viewModel::saveProfilePhotoPath,
                            onSaveDailySchedule = viewModel::saveDailySchedule,
                            onSavePriorityPreferences = viewModel::savePriorityPreferences,
                            onSaveNotificationChannels = viewModel::saveNotificationChannels,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetDailyCapacityMinutes = viewModel::setDailyCapacityMinutes,
                            onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                            onSetAiConsent = viewModel::setAiConsent,
                            onBuildBackupJson = viewModel::buildBackupJson,
                            onRestoreBackupJson = { json -> viewModel.restoreFromBackupJson(json) },
                            onDeleteAllData = viewModel::deleteAllLocalData,
                            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }

                    composable(Routes.ASSISTANT) {
                        AssistantScreen(
                            uiState = uiState,
                            messages = assistantMessages,
                            assistantState = assistantState,
                            breakdownState = breakdownState,
                            onBack = { navController.popBackStack() },
                            onSetConsent = viewModel::setAiConsent,
                            onSendPrompt = viewModel::sendAssistantPrompt,
                            onRequestBreakdown = viewModel::requestTaskBreakdown,
                            onConfirmBreakdown = viewModel::confirmAndSaveBreakdown,
                            onDismissBreakdown = viewModel::dismissBreakdownProposal,
                            onClearConversation = viewModel::clearAssistantConversation
                        )
                    }

                    composable(Routes.SEARCH) {
                        SearchScreen(
                            uiState = uiState,
                            query = searchQuery,
                            onQueryChange = viewModel::setSearchQuery,
                            onBack = { navController.popBackStack() },
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onSelectTask = { inspectedTaskId = it.task.id }
                        )
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            categories = uiState.categories,
                            onBack = { navController.popBackStack() },
                            onSaveCategory = viewModel::saveCategory,
                            onToggleHidden = viewModel::toggleCategoryHidden,
                            onMoveCategory = viewModel::moveCategory,
                            onDeleteCategory = viewModel::deleteCategory
                        )
                    }
                }
            }
        }
    }

    if (showQuickCapture) {
        QuickCaptureBottomSheet(
            categories = uiState.visibleCategories.ifEmpty { uiState.categories },
            initialType = quickCaptureInitialType,
            use24Hour = uiState.preferences.use24HourFormat,
            editingTask = editingTask,
            onDismiss = {
                showQuickCapture = false
                editingTask = null
            },
            onSaveTask = { existing, title, notes, categoryId, priority, dueAt, est, prep, leadDays, reminder, proj, subtasks, importance ->
                viewModel.saveTask(
                    existingTask = existing,
                    title = title,
                    notes = notes,
                    categoryId = categoryId,
                    priority = priority,
                    dueAtMillis = dueAt,
                    estimatedMinutes = est,
                    needsAdvancePrep = prep,
                    prepLeadDays = leadDays,
                    reminderAtMillis = reminder,
                    projectLabel = proj,
                    initialSubtasks = subtasks,
                    userImportance = importance
                )
            },
            onSaveReminder = viewModel::saveReminder,
            onSaveEvent = { title, notes, categoryId, start, end, location, reminderMins ->
                viewModel.saveEvent(
                    title = title,
                    notes = notes,
                    categoryId = categoryId,
                    startAtMillis = start,
                    endAtMillis = end,
                    location = location,
                    reminderMinutesBefore = reminderMins
                )
            },
            onSaveNote = viewModel::saveNote,
            onSaveGoal = viewModel::saveGoal,
            onSaveHabit = { title, categoryId, targetDays ->
                viewModel.saveHabit(title, categoryId, targetDays)
            }
        )
    }

    val inspectedTask = inspectedTaskId?.let { id -> uiState.tasks.firstOrNull { it.task.id == id } }
    if (inspectedTask != null) {
        val cat = uiState.categories.firstOrNull { it.id == inspectedTask.task.categoryId }
        TaskDetailBottomSheet(
            item = inspectedTask,
            category = cat,
            use24Hour = uiState.preferences.use24HourFormat,
            onDismiss = { inspectedTaskId = null },
            onEdit = {
                editingTask = inspectedTask.task
                inspectedTaskId = null
                quickCaptureInitialType = CaptureType.TASK
                showQuickCapture = true
            },
            onToggleComplete = { viewModel.toggleTaskCompleted(inspectedTask.task) },
            onRescheduleToday = { viewModel.rescheduleTaskToToday(inspectedTask.task) },
            onRescheduleTomorrow = { viewModel.rescheduleTaskToTomorrow(inspectedTask.task) },
            onAddSubtask = { title ->
                viewModel.addSubtask(inspectedTask.task.id, title, inspectedTask.subtasks.size)
            },
            onToggleSubtask = viewModel::toggleSubtask,
            onDeleteSubtask = viewModel::deleteSubtask,
            onDeleteTask = { viewModel.deleteTask(inspectedTask.task.id) }
        )
    }
}
