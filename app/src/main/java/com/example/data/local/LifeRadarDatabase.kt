package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LifeCategoryEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        EventEntity::class,
        HabitEntity::class,
        ReminderEntity::class,
        NoteEntity::class,
        GoalEntity::class,
        DailyCheckInEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LifeRadarDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun taskDao(): TaskDao
    abstract fun eventDao(): EventDao
    abstract fun habitDao(): HabitDao
    abstract fun reminderDao(): ReminderDao
    abstract fun noteDao(): NoteDao
    abstract fun goalDao(): GoalDao
    abstract fun dailyCheckInDao(): DailyCheckInDao

    companion object {
        @Volatile
        private var INSTANCE: LifeRadarDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `categoryId` INTEGER,
                        `remindAtMillis` INTEGER NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_remindAtMillis` ON `reminders` (`remindAtMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_categoryId` ON `reminders` (`categoryId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `categoryId` INTEGER,
                        `isPinned` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_categoryId` ON `notes` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAtMillis` ON `notes` (`updatedAtMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `categoryId` INTEGER,
                        `targetDateMillis` INTEGER,
                        `progressPercent` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_categoryId` ON `goals` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_targetDateMillis` ON `goals` (`targetDateMillis`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `userImportance` INTEGER NOT NULL DEFAULT 3")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_checkins` (
                        `epochDay` INTEGER NOT NULL,
                        `energyLevel` INTEGER,
                        `moodLevel` INTEGER,
                        `stressLevel` INTEGER,
                        `satisfactionLevel` INTEGER,
                        `note` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`epochDay`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): LifeRadarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeRadarDatabase::class.java,
                    "liferadar_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun defaultLifeCategories(): List<LifeCategoryEntity> = listOf(
            LifeCategoryEntity(name = "Personal", iconKey = "person", colorHex = 0xFF4F7CFF, sortOrder = 0),
            LifeCategoryEntity(name = "Work", iconKey = "work", colorHex = 0xFF31C8F5, sortOrder = 1),
            LifeCategoryEntity(name = "Education", iconKey = "school", colorHex = 0xFF9A7BFF, sortOrder = 2),
            LifeCategoryEntity(name = "Career", iconKey = "trending_up", colorHex = 0xFF0284C7, sortOrder = 3),
            LifeCategoryEntity(name = "Projects", iconKey = "folder", colorHex = 0xFF6366F1, sortOrder = 4),
            LifeCategoryEntity(name = "Finance", iconKey = "account_balance", colorHex = 0xFF22C55E, sortOrder = 5),
            LifeCategoryEntity(name = "Health", iconKey = "favorite", colorHex = 0xFFEF5350, sortOrder = 6),
            LifeCategoryEntity(name = "Fitness", iconKey = "fitness_center", colorHex = 0xFFF97316, sortOrder = 7),
            LifeCategoryEntity(name = "Family", iconKey = "family_restroom", colorHex = 0xFFF5B942, sortOrder = 8),
            LifeCategoryEntity(name = "Relationships", iconKey = "people", colorHex = 0xFFEC4899, sortOrder = 9),
            LifeCategoryEntity(name = "Home", iconKey = "home", colorHex = 0xFF14B8A6, sortOrder = 10),
            LifeCategoryEntity(name = "Learning", iconKey = "menu_book", colorHex = 0xFF818CF8, sortOrder = 11),
            LifeCategoryEntity(name = "Personal Development", iconKey = "self_improvement", colorHex = 0xFF10B981, sortOrder = 12),
            LifeCategoryEntity(name = "Administrative", iconKey = "description", colorHex = 0xFF8793A8, sortOrder = 13),
            LifeCategoryEntity(name = "Travel", iconKey = "flight", colorHex = 0xFF06B6D4, sortOrder = 14),
            LifeCategoryEntity(name = "Social Life", iconKey = "celebration", colorHex = 0xFFEAB308, sortOrder = 15),
            LifeCategoryEntity(name = "Spirituality", iconKey = "spa", colorHex = 0xFFA855F7, sortOrder = 16)
        )
    }
}
