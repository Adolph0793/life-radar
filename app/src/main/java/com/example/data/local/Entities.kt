package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class TaskPriority(val level: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
    CRITICAL(4, "Critical");

    companion object {
        fun fromLevel(level: Int): TaskPriority =
            entries.firstOrNull { it.level == level } ?: MEDIUM
    }
}

@Entity(tableName = "life_categories")
data class LifeCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int,
    val isHidden: Boolean = false,
    val isCustom: Boolean = false
)

@Entity(
    tableName = "tasks",
    indices = [Index("categoryId"), Index("dueAtMillis"), Index("isCompleted")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val categoryId: Long? = null,
    val priorityLevel: Int = TaskPriority.MEDIUM.level,
    val userImportance: Int = 3,
    val dueAtMillis: Long? = null,
    val estimatedMinutes: Int = 30,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val needsAdvancePrep: Boolean = false,
    val prepLeadDays: Int = 2,
    val reminderAtMillis: Long? = null,
    val projectLabel: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val priority: TaskPriority
        get() = TaskPriority.fromLevel(priorityLevel)
}

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

data class TaskWithSubtasks(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subtasks: List<SubtaskEntity>
) {
    val completedSubtaskCount: Int
        get() = subtasks.count { it.isCompleted }

    val subtaskProgress: Float
        get() = if (subtasks.isEmpty()) 0f else completedSubtaskCount.toFloat() / subtasks.size
}

@Entity(
    tableName = "events",
    indices = [Index("startAtMillis"), Index("categoryId")]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val categoryId: Long? = null,
    val startAtMillis: Long,
    val endAtMillis: Long,
    val location: String = "",
    val reminderMinutesBefore: Int = 30,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habits",
    indices = [Index("categoryId")]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryId: Long? = null,
    val targetDaysPerWeek: Int = 5,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedEpochDay: Long? = null,
    val totalCompletions: Int = 0,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminders",
    indices = [Index("remindAtMillis"), Index("categoryId")]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val categoryId: Long? = null,
    val remindAtMillis: Long,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notes",
    indices = [Index("categoryId"), Index("updatedAtMillis")]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String = "",
    val categoryId: Long? = null,
    val isPinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goals",
    indices = [Index("categoryId"), Index("targetDateMillis")]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val categoryId: Long? = null,
    val targetDateMillis: Long? = null,
    val progressPercent: Int = 0,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_checkins")
data class DailyCheckInEntity(
    @PrimaryKey val epochDay: Long,
    val energyLevel: Int? = null,
    val moodLevel: Int? = null,
    val stressLevel: Int? = null,
    val satisfactionLevel: Int? = null,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
