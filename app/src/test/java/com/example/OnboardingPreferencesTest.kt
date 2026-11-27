package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PlanningStyle
import com.example.data.local.ReminderIntensity
import com.example.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingPreferencesTest {

    private lateinit var preferencesRepository: UserPreferencesRepository

    @Before
    fun setup() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        preferencesRepository = UserPreferencesRepository(context)
        preferencesRepository.resetAllPreferences()
    }

    @Test
    fun onboardingDefaultsToDarkThemeAndIncompleteStepZero() = runTest {
        val prefs = preferencesRepository.preferencesFlow.first()
        assertEquals("dark", prefs.themeMode)
        assertFalse(prefs.onboardingCompleted)
        assertEquals(0, prefs.onboardingCurrentStep)
    }

    @Test
    fun persistsOnboardingStepResumeProfileScheduleStyleAndNotifications() = runTest {
        // Simulate partial onboarding stopped at step 4
        preferencesRepository.setOnboardingStep(4)
        preferencesRepository.updatePersonalProfile(
            displayName = "Alex",
            languageName = "French",
            countryName = "Canada",
            timeZoneId = "America/Toronto",
            weekStartDay = "Sunday",
            use24HourFormat = false
        )
        preferencesRepository.setSelectedLifeAreas(setOf("Work", "Health", "Finances"))
        preferencesRepository.updateDailySchedule(
            wakeUpMinutes = 390,
            bedTimeMinutes = 1350,
            workStartMinutes = 510,
            workEndMinutes = 1050,
            preferredPlanningMinutes = 450,
            preferredBreakMinutes = 20
        )
        preferencesRepository.updatePriorityPreferences(
            planningStyle = PlanningStyle.GOAL_ORIENTED.key,
            reminderIntensity = ReminderIntensity.FREQUENT.key
        )
        preferencesRepository.updateNotificationChannels(
            dailyBriefing = true,
            taskReminders = true,
            eventReminders = false,
            deadlineAlerts = true,
            habitReminders = true,
            eveningReview = true,
            weeklyPlanning = false
        )

        val midState = preferencesRepository.preferencesFlow.first()
        assertFalse(midState.onboardingCompleted)
        assertEquals(4, midState.onboardingCurrentStep)
        assertEquals("Alex", midState.userDisplayName)
        assertEquals("French", midState.languageName)
        assertEquals("Canada", midState.countryName)
        assertEquals("America/Toronto", midState.timeZoneId)
        assertEquals("Sunday", midState.weekStartDay)
        assertFalse(midState.use24HourFormat)
        assertEquals(setOf("Work", "Health", "Finances"), midState.selectedLifeAreas)
        assertEquals(390, midState.wakeUpMinutes)
        assertEquals(1350, midState.bedTimeMinutes)
        assertEquals(20, midState.preferredBreakMinutes)
        assertEquals(PlanningStyle.GOAL_ORIENTED.key, midState.planningStyle)
        assertEquals(ReminderIntensity.FREQUENT.key, midState.reminderIntensity)
        assertTrue(midState.notifyDailyBriefing)
        assertFalse(midState.notifyEventReminders)
        assertTrue(midState.notifyEveningReview)
        assertFalse(midState.notifyWeeklyPlanning)

        // Complete onboarding
        preferencesRepository.setOnboardingCompleted(true)
        val finalState = preferencesRepository.preferencesFlow.first()
        assertTrue(finalState.onboardingCompleted)
        assertEquals(7, finalState.onboardingCurrentStep)
    }

    @Test
    fun persistsCustomPriorityRankingWeightsAndBalanceCardToggle() = runTest {
        preferencesRepository.updatePriorityRankingWeights(
            com.example.data.local.PriorityRankingWeights.QUICK_WINS
        )
        preferencesRepository.setShowDailyBalanceCard(false)

        val prefs = preferencesRepository.preferencesFlow.first()
        assertEquals("quick_wins", prefs.rankingWeights.presetKey)
        assertEquals(100, prefs.rankingWeights.effortFitWeight)
        assertEquals(95, prefs.rankingWeights.scheduleFitWeight)
        assertFalse(prefs.showDailyBalanceCard)
    }
}
