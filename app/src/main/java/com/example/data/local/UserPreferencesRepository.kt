package com.example.data.local

import android.content.Context
import android.text.format.DateFormat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.TimeZone

private val Context.lifeRadarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "liferadar_preferences"
)

enum class PlanningStyle(val key: String, val label: String, val description: String) {
    BALANCED("balanced", "Balanced", "Even mix of priorities, deadlines, and breathing room."),
    STRUCTURED("structured", "Highly Structured", "Clear time-blocks, strict daily limits, and structured reviews."),
    FLEXIBLE("flexible", "Flexible", "Gentle daily focus list without rigid hour-by-hour constraints."),
    GOAL_ORIENTED("goal_oriented", "Goal-Oriented", "Highlights milestones and long-term progress ahead of busywork."),
    MINIMAL("minimal", "Minimal Reminders", "Quiet interface that surfaces only critical or overdue alerts.");

    companion object {
        fun fromKey(key: String): PlanningStyle = entries.firstOrNull { it.key == key } ?: BALANCED
    }
}

enum class ReminderIntensity(val key: String, val label: String, val description: String) {
    MINIMAL("minimal", "Minimal", "Only overdue items and explicit time-critical alerts."),
    NORMAL("normal", "Normal", "Daily overview, upcoming deadlines, and scheduled reminders."),
    FREQUENT("frequent", "Frequent", "Proactive advance-prep nudges, check-ins, and review prompts.");

    companion object {
        fun fromKey(key: String): ReminderIntensity = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

data class PriorityRankingWeights(
    val presetKey: String = "balanced",
    val priorityWeight: Int = 80,
    val dueDateWeight: Int = 90,
    val userImportanceWeight: Int = 70,
    val projectWeight: Int = 50,
    val effortFitWeight: Int = 45,
    val scheduleFitWeight: Int = 60
) {
    companion object {
        val BALANCED = PriorityRankingWeights(
            presetKey = "balanced",
            priorityWeight = 80,
            dueDateWeight = 90,
            userImportanceWeight = 70,
            projectWeight = 50,
            effortFitWeight = 45,
            scheduleFitWeight = 60
        )
        val DEADLINE_FIRST = PriorityRankingWeights(
            presetKey = "deadline_first",
            priorityWeight = 70,
            dueDateWeight = 100,
            userImportanceWeight = 50,
            projectWeight = 40,
            effortFitWeight = 30,
            scheduleFitWeight = 50
        )
        val HIGH_IMPACT = PriorityRankingWeights(
            presetKey = "high_impact",
            priorityWeight = 100,
            dueDateWeight = 65,
            userImportanceWeight = 100,
            projectWeight = 85,
            effortFitWeight = 20,
            scheduleFitWeight = 40
        )
        val QUICK_WINS = PriorityRankingWeights(
            presetKey = "quick_wins",
            priorityWeight = 60,
            dueDateWeight = 75,
            userImportanceWeight = 55,
            projectWeight = 35,
            effortFitWeight = 100,
            scheduleFitWeight = 95
        )
    }
}

data class UserPreferences(
    val themeMode: String = "dark",
    val dailyCapacityMinutes: Int = 360,
    val notificationsEnabled: Boolean = false,
    val aiContextSharingConsented: Boolean = false,
    val userDisplayName: String = "",
    // Onboarding & Profile Personalization (Prompt 02)
    val onboardingCompleted: Boolean = false,
    val onboardingCurrentStep: Int = 0,
    val profilePhotoPath: String = "",
    val languageName: String = Locale.getDefault().displayLanguage.ifBlank { "English" },
    val countryName: String = Locale.getDefault().displayCountry.ifBlank { "United States" },
    val timeZoneId: String = TimeZone.getDefault().id,
    val weekStartDay: String = "Monday",
    val use24HourFormat: Boolean = true,
    val selectedLifeAreas: Set<String> = emptySet(),
    val wakeUpMinutes: Int = 420,           // 07:00
    val bedTimeMinutes: Int = 1380,         // 23:00
    val workStartMinutes: Int = 540,        // 09:00
    val workEndMinutes: Int = 1020,         // 17:00
    val preferredPlanningMinutes: Int = 480,// 08:00
    val preferredBreakMinutes: Int = 15,
    val planningStyle: String = PlanningStyle.BALANCED.key,
    val reminderIntensity: String = ReminderIntensity.NORMAL.key,
    val notifyDailyBriefing: Boolean = true,
    val notifyTaskReminders: Boolean = true,
    val notifyEventReminders: Boolean = true,
    val notifyDeadlineAlerts: Boolean = true,
    val notifyHabitReminders: Boolean = false,
    val notifyEveningReview: Boolean = false,
    val notifyWeeklyPlanning: Boolean = false,
    // Dashboard Personalization (Prompt 03)
    val rankingWeights: PriorityRankingWeights = PriorityRankingWeights.BALANCED,
    val showDailyBalanceCard: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_CAPACITY_MINUTES = intPreferencesKey("daily_capacity_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val AI_CONTEXT_SHARING_CONSENTED = booleanPreferencesKey("ai_context_sharing_consented")
        val USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")

        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONBOARDING_CURRENT_STEP = intPreferencesKey("onboarding_current_step")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val LANGUAGE_NAME = stringPreferencesKey("language_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val TIME_ZONE_ID = stringPreferencesKey("time_zone_id")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val SELECTED_LIFE_AREAS = stringSetPreferencesKey("selected_life_areas")

        val WAKE_UP_MINUTES = intPreferencesKey("wake_up_minutes")
        val BED_TIME_MINUTES = intPreferencesKey("bed_time_minutes")
        val WORK_START_MINUTES = intPreferencesKey("work_start_minutes")
        val WORK_END_MINUTES = intPreferencesKey("work_end_minutes")
        val PREFERRED_PLANNING_MINUTES = intPreferencesKey("preferred_planning_minutes")
        val PREFERRED_BREAK_MINUTES = intPreferencesKey("preferred_break_minutes")

        val PLANNING_STYLE = stringPreferencesKey("planning_style")
        val REMINDER_INTENSITY = stringPreferencesKey("reminder_intensity")

        val NOTIFY_DAILY_BRIEFING = booleanPreferencesKey("notify_daily_briefing")
        val NOTIFY_TASK_REMINDERS = booleanPreferencesKey("notify_task_reminders")
        val NOTIFY_EVENT_REMINDERS = booleanPreferencesKey("notify_event_reminders")
        val NOTIFY_DEADLINE_ALERTS = booleanPreferencesKey("notify_deadline_alerts")
        val NOTIFY_HABIT_REMINDERS = booleanPreferencesKey("notify_habit_reminders")
        val NOTIFY_EVENING_REVIEW = booleanPreferencesKey("notify_evening_review")
        val NOTIFY_WEEKLY_PLANNING = booleanPreferencesKey("notify_weekly_planning")

        val RANK_PRESET = stringPreferencesKey("rank_preset")
        val RANK_PRIORITY_WEIGHT = intPreferencesKey("rank_priority_weight")
        val RANK_DUE_WEIGHT = intPreferencesKey("rank_due_weight")
        val RANK_IMPORTANCE_WEIGHT = intPreferencesKey("rank_importance_weight")
        val RANK_PROJECT_WEIGHT = intPreferencesKey("rank_project_weight")
        val RANK_EFFORT_WEIGHT = intPreferencesKey("rank_effort_weight")
        val RANK_SCHEDULE_WEIGHT = intPreferencesKey("rank_schedule_weight")
        val SHOW_DAILY_BALANCE_CARD = booleanPreferencesKey("show_daily_balance_card")
    }

    private val default24Hour: Boolean
        get() = try {
            DateFormat.is24HourFormat(context)
        } catch (_: Exception) {
            true
        }

    val preferencesFlow: Flow<UserPreferences> = context.lifeRadarDataStore.data.map { prefs ->
        val locale = Locale.getDefault()
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE] ?: "dark",
            dailyCapacityMinutes = (prefs[Keys.DAILY_CAPACITY_MINUTES] ?: 360).coerceIn(60, 720),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            aiContextSharingConsented = prefs[Keys.AI_CONTEXT_SHARING_CONSENTED] ?: false,
            userDisplayName = prefs[Keys.USER_DISPLAY_NAME] ?: "",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            onboardingCurrentStep = (prefs[Keys.ONBOARDING_CURRENT_STEP] ?: 0).coerceIn(0, 7),
            profilePhotoPath = prefs[Keys.PROFILE_PHOTO_PATH] ?: "",
            languageName = prefs[Keys.LANGUAGE_NAME] ?: locale.displayLanguage.ifBlank { "English" },
            countryName = prefs[Keys.COUNTRY_NAME] ?: locale.displayCountry.ifBlank { "United States" },
            timeZoneId = prefs[Keys.TIME_ZONE_ID] ?: TimeZone.getDefault().id,
            weekStartDay = prefs[Keys.WEEK_START_DAY] ?: "Monday",
            use24HourFormat = prefs[Keys.USE_24_HOUR_FORMAT] ?: default24Hour,
            selectedLifeAreas = prefs[Keys.SELECTED_LIFE_AREAS] ?: emptySet(),
            wakeUpMinutes = prefs[Keys.WAKE_UP_MINUTES] ?: 420,
            bedTimeMinutes = prefs[Keys.BED_TIME_MINUTES] ?: 1380,
            workStartMinutes = prefs[Keys.WORK_START_MINUTES] ?: 540,
            workEndMinutes = prefs[Keys.WORK_END_MINUTES] ?: 1020,
            preferredPlanningMinutes = prefs[Keys.PREFERRED_PLANNING_MINUTES] ?: 480,
            preferredBreakMinutes = prefs[Keys.PREFERRED_BREAK_MINUTES] ?: 15,
            planningStyle = prefs[Keys.PLANNING_STYLE] ?: PlanningStyle.BALANCED.key,
            reminderIntensity = prefs[Keys.REMINDER_INTENSITY] ?: ReminderIntensity.NORMAL.key,
            notifyDailyBriefing = prefs[Keys.NOTIFY_DAILY_BRIEFING] ?: true,
            notifyTaskReminders = prefs[Keys.NOTIFY_TASK_REMINDERS] ?: true,
            notifyEventReminders = prefs[Keys.NOTIFY_EVENT_REMINDERS] ?: true,
            notifyDeadlineAlerts = prefs[Keys.NOTIFY_DEADLINE_ALERTS] ?: true,
            notifyHabitReminders = prefs[Keys.NOTIFY_HABIT_REMINDERS] ?: false,
            notifyEveningReview = prefs[Keys.NOTIFY_EVENING_REVIEW] ?: false,
            notifyWeeklyPlanning = prefs[Keys.NOTIFY_WEEKLY_PLANNING] ?: false,
            rankingWeights = PriorityRankingWeights(
                presetKey = prefs[Keys.RANK_PRESET] ?: "balanced",
                priorityWeight = (prefs[Keys.RANK_PRIORITY_WEIGHT] ?: 80).coerceIn(0, 100),
                dueDateWeight = (prefs[Keys.RANK_DUE_WEIGHT] ?: 90).coerceIn(0, 100),
                userImportanceWeight = (prefs[Keys.RANK_IMPORTANCE_WEIGHT] ?: 70).coerceIn(0, 100),
                projectWeight = (prefs[Keys.RANK_PROJECT_WEIGHT] ?: 50).coerceIn(0, 100),
                effortFitWeight = (prefs[Keys.RANK_EFFORT_WEIGHT] ?: 45).coerceIn(0, 100),
                scheduleFitWeight = (prefs[Keys.RANK_SCHEDULE_WEIGHT] ?: 60).coerceIn(0, 100)
            ),
            showDailyBalanceCard = prefs[Keys.SHOW_DAILY_BALANCE_CARD] ?: true
        )
    }

    suspend fun setThemeMode(mode: String) {
        context.lifeRadarDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setDailyCapacityMinutes(minutes: Int) {
        context.lifeRadarDataStore.edit {
            it[Keys.DAILY_CAPACITY_MINUTES] = minutes.coerceIn(60, 720)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.lifeRadarDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setAiContextSharingConsented(consented: Boolean) {
        context.lifeRadarDataStore.edit { it[Keys.AI_CONTEXT_SHARING_CONSENTED] = consented }
    }

    suspend fun setUserDisplayName(name: String) {
        context.lifeRadarDataStore.edit { it[Keys.USER_DISPLAY_NAME] = name.trim() }
    }

    suspend fun setOnboardingStep(step: Int) {
        context.lifeRadarDataStore.edit { it[Keys.ONBOARDING_CURRENT_STEP] = step.coerceIn(0, 7) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.lifeRadarDataStore.edit {
            it[Keys.ONBOARDING_COMPLETED] = completed
            if (completed) it[Keys.ONBOARDING_CURRENT_STEP] = 7
        }
    }

    suspend fun setProfilePhotoPath(path: String) {
        context.lifeRadarDataStore.edit { it[Keys.PROFILE_PHOTO_PATH] = path }
    }

    suspend fun updatePersonalProfile(
        displayName: String,
        languageName: String,
        countryName: String,
        timeZoneId: String,
        weekStartDay: String,
        use24HourFormat: Boolean
    ) {
        context.lifeRadarDataStore.edit {
            it[Keys.USER_DISPLAY_NAME] = displayName.trim()
            it[Keys.LANGUAGE_NAME] = languageName.trim().ifBlank { Locale.getDefault().displayLanguage }
            it[Keys.COUNTRY_NAME] = countryName.trim().ifBlank { Locale.getDefault().displayCountry }
            it[Keys.TIME_ZONE_ID] = timeZoneId.trim().ifBlank { TimeZone.getDefault().id }
            it[Keys.WEEK_START_DAY] = weekStartDay
            it[Keys.USE_24_HOUR_FORMAT] = use24HourFormat
        }
    }

    suspend fun setSelectedLifeAreas(areas: Set<String>) {
        context.lifeRadarDataStore.edit { it[Keys.SELECTED_LIFE_AREAS] = areas }
    }

    suspend fun updateDailySchedule(
        wakeUpMinutes: Int,
        bedTimeMinutes: Int,
        workStartMinutes: Int,
        workEndMinutes: Int,
        preferredPlanningMinutes: Int,
        preferredBreakMinutes: Int
    ) {
        context.lifeRadarDataStore.edit {
            it[Keys.WAKE_UP_MINUTES] = wakeUpMinutes.coerceIn(0, 1439)
            it[Keys.BED_TIME_MINUTES] = bedTimeMinutes.coerceIn(0, 1439)
            it[Keys.WORK_START_MINUTES] = workStartMinutes.coerceIn(0, 1439)
            it[Keys.WORK_END_MINUTES] = workEndMinutes.coerceIn(0, 1439)
            it[Keys.PREFERRED_PLANNING_MINUTES] = preferredPlanningMinutes.coerceIn(0, 1439)
            it[Keys.PREFERRED_BREAK_MINUTES] = preferredBreakMinutes.coerceIn(5, 90)
        }
    }

    suspend fun updatePriorityPreferences(planningStyle: String, reminderIntensity: String) {
        context.lifeRadarDataStore.edit {
            it[Keys.PLANNING_STYLE] = planningStyle
            it[Keys.REMINDER_INTENSITY] = reminderIntensity
        }
    }

    suspend fun updateNotificationChannels(
        dailyBriefing: Boolean,
        taskReminders: Boolean,
        eventReminders: Boolean,
        deadlineAlerts: Boolean,
        habitReminders: Boolean,
        eveningReview: Boolean,
        weeklyPlanning: Boolean
    ) {
        context.lifeRadarDataStore.edit {
            it[Keys.NOTIFY_DAILY_BRIEFING] = dailyBriefing
            it[Keys.NOTIFY_TASK_REMINDERS] = taskReminders
            it[Keys.NOTIFY_EVENT_REMINDERS] = eventReminders
            it[Keys.NOTIFY_DEADLINE_ALERTS] = deadlineAlerts
            it[Keys.NOTIFY_HABIT_REMINDERS] = habitReminders
            it[Keys.NOTIFY_EVENING_REVIEW] = eveningReview
            it[Keys.NOTIFY_WEEKLY_PLANNING] = weeklyPlanning
        }
    }

    suspend fun updatePriorityRankingWeights(weights: PriorityRankingWeights) {
        context.lifeRadarDataStore.edit {
            it[Keys.RANK_PRESET] = weights.presetKey
            it[Keys.RANK_PRIORITY_WEIGHT] = weights.priorityWeight.coerceIn(0, 100)
            it[Keys.RANK_DUE_WEIGHT] = weights.dueDateWeight.coerceIn(0, 100)
            it[Keys.RANK_IMPORTANCE_WEIGHT] = weights.userImportanceWeight.coerceIn(0, 100)
            it[Keys.RANK_PROJECT_WEIGHT] = weights.projectWeight.coerceIn(0, 100)
            it[Keys.RANK_EFFORT_WEIGHT] = weights.effortFitWeight.coerceIn(0, 100)
            it[Keys.RANK_SCHEDULE_WEIGHT] = weights.scheduleFitWeight.coerceIn(0, 100)
        }
    }

    suspend fun setShowDailyBalanceCard(show: Boolean) {
        context.lifeRadarDataStore.edit { it[Keys.SHOW_DAILY_BALANCE_CARD] = show }
    }

    suspend fun resetAllPreferences() {
        context.lifeRadarDataStore.edit { it.clear() }
    }
}
