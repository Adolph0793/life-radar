package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.EventEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitEntity
import com.example.data.local.LifeRadarDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.repository.LifeRadarRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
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
class LifeRadarRepositoryTest {

    private lateinit var database: LifeRadarDatabase
    private lateinit var repository: LifeRadarRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, LifeRadarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LifeRadarRepository(database, notificationHelper = null)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun seedsAll17DefaultCategoriesAndPersistsAllEntitiesWithBackupRoundTrip() = runTest {
        repository.ensureDefaultCategoriesSeeded()
        val categories = repository.allCategories.first()
        assertEquals(17, categories.size)

        val workCatId = categories.first { it.name == "Work" }.id
        val taskId = repository.saveTask(
            task = TaskEntity(
                title = "Prepare semester roadmap",
                categoryId = workCatId,
                priorityLevel = TaskPriority.HIGH.level,
                estimatedMinutes = 60,
                needsAdvancePrep = true,
                prepLeadDays = 3
            ),
            initialSubtaskTitles = listOf("Collect syllabus dates", "Map exam milestones")
        )

        val savedTasks = repository.allTasks.first()
        assertEquals(1, savedTasks.size)
        assertEquals(taskId, savedTasks.first().task.id)
        assertEquals(2, savedTasks.first().subtasks.size)

        val now = System.currentTimeMillis()
        repository.saveEvent(
            EventEntity(
                title = "Dentist checkup",
                startAtMillis = now + 3_600_000L,
                endAtMillis = now + 7_200_000L,
                location = "Downtown Clinic"
            )
        )
        val habitId = repository.saveHabit(HabitEntity(title = "Evening 20m walk", targetDaysPerWeek = 5))
        val savedHabit = repository.activeHabits.first().first { it.id == habitId }
        repository.toggleHabitToday(savedHabit, nowMillis = now)

        val updatedHabit = repository.activeHabits.first().first { it.id == habitId }
        assertEquals(1, updatedHabit.currentStreak)
        assertEquals(1, updatedHabit.totalCompletions)

        val reminderId = repository.saveReminder(
            ReminderEntity(
                title = "Renew library book",
                notes = "Before 5 PM",
                categoryId = workCatId,
                remindAtMillis = now + 1_800_000L
            )
        )
        assertTrue(reminderId > 0L)
        assertEquals(1, repository.allReminders.first().size)

        val noteId = repository.saveNote(
            NoteEntity(
                title = "Weekly Reflection",
                content = "Keep mornings reserved for deep focus.",
                categoryId = workCatId,
                isPinned = true
            )
        )
        assertTrue(noteId > 0L)
        assertEquals(1, repository.allNotes.first().size)

        val goalId = repository.saveGoal(
            GoalEntity(
                title = "Run a 10K",
                description = "Build consistency over 8 weeks",
                categoryId = workCatId,
                progressPercent = 25
            )
        )
        val savedGoal = repository.allGoals.first().first { it.id == goalId }
        repository.updateGoalProgress(savedGoal, 100)
        val completedGoal = repository.allGoals.first().first { it.id == goalId }
        assertEquals(100, completedGoal.progressPercent)
        assertTrue(completedGoal.isCompleted)

        // Verify JSON Backup & Restore v2 round-trip
        val jsonBackup = repository.exportBackupJson()
        assertTrue(jsonBackup.contains("Prepare semester roadmap"))
        assertTrue(jsonBackup.contains("Dentist checkup"))
        assertTrue(jsonBackup.contains("Renew library book"))
        assertTrue(jsonBackup.contains("Weekly Reflection"))
        assertTrue(jsonBackup.contains("Run a 10K"))

        repository.deleteAllUserData()
        assertEquals(0, repository.allTasks.first().size)
        assertEquals(0, repository.allReminders.first().size)
        assertEquals(0, repository.allNotes.first().size)
        assertEquals(0, repository.allGoals.first().size)
        assertEquals(17, repository.allCategories.first().size)

        val summary = repository.importBackupJson(jsonBackup)
        assertEquals(17, summary.categoriesImported)
        assertEquals(1, summary.tasksImported)
        assertEquals(2, summary.subtasksImported)
        assertEquals(1, summary.eventsImported)
        assertEquals(1, summary.habitsImported)
        assertEquals(1, summary.remindersImported)
        assertEquals(1, summary.notesImported)
        assertEquals(1, summary.goalsImported)

        val restoredTasks = repository.allTasks.first()
        assertEquals(1, restoredTasks.size)
        assertEquals(2, restoredTasks.first().subtasks.size)
        assertEquals("Renew library book", repository.allReminders.first().first().title)
        assertEquals("Weekly Reflection", repository.allNotes.first().first().title)
        assertEquals("Run a 10K", repository.allGoals.first().first().title)
    }

    @Test
    fun applySelectedOnboardingAreasHidesUnselectedCategories() = runTest {
        repository.ensureDefaultCategoriesSeeded()
        repository.applySelectedOnboardingAreas(setOf("Studies", "Finances", "Health"))

        val categories = repository.allCategories.first()
        val byName = categories.associateBy { it.name }

        // Mapped areas + Personal stay visible
        assertFalse(byName.getValue("Education").isHidden)
        assertFalse(byName.getValue("Learning").isHidden)
        assertFalse(byName.getValue("Finance").isHidden)
        assertFalse(byName.getValue("Health").isHidden)
        assertFalse(byName.getValue("Personal").isHidden)

        // Unselected areas are hidden
        assertTrue(byName.getValue("Travel").isHidden)
        assertTrue(byName.getValue("Work").isHidden)
    }

    @Test
    fun persistsDailyCheckInAndRestoresViaBackupJson() = runTest {
        repository.ensureDefaultCategoriesSeeded()
        val epochDay = 20_400L
        repository.saveDailyCheckIn(
            com.example.data.local.DailyCheckInEntity(
                epochDay = epochDay,
                energyLevel = 4,
                moodLevel = 5,
                stressLevel = 2,
                satisfactionLevel = 4,
                note = "Calm morning focus"
            )
        )
        assertEquals(1, repository.allDailyCheckIns.first().size)
        val backup = repository.exportBackupJson()
        assertTrue(backup.contains("Calm morning focus"))

        repository.deleteAllUserData()
        assertEquals(0, repository.allDailyCheckIns.first().size)

        repository.importBackupJson(backup)
        val restored = repository.allDailyCheckIns.first()
        assertEquals(1, restored.size)
        assertEquals(4, restored.first().energyLevel)
        assertEquals(2, restored.first().stressLevel)
    }
}
