package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        LearningProfileEntity::class,
        LessonEntity::class,
        LessonCheckpointEntity::class,
        ConversationMessageEntity::class,
        LearnerMemoryFactEntity::class,
        StudyMaterialEntity::class,
        VocabularyEntity::class,
        VocabularyReviewEntity::class,
        StudentErrorEntity::class,
        SkillAssessmentEntity::class,
        MemorySummaryEntity::class,
        BehaviorEventEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class UzEngDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun lessonDao(): LessonDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun assessmentDao(): AssessmentDao
    abstract fun memoryBrainDao(): MemoryBrainDao
    abstract fun behaviorTelemetryDao(): BehaviorTelemetryDao

    companion object {
        @Volatile
        private var INSTANCE: UzEngDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE lesson_checkpoints ADD COLUMN plannedDurationMinutes INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE lesson_checkpoints ADD COLUMN remainingSeconds INTEGER NOT NULL DEFAULT 1800")
                db.execSQL("ALTER TABLE lesson_checkpoints ADD COLUMN activeMaterialId TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS conversation_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        lessonId TEXT NOT NULL,
                        isTutor INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        englishExample TEXT NOT NULL,
                        attachmentType TEXT NOT NULL,
                        attachmentLabel TEXT NOT NULL,
                        emotion TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS learner_memory_facts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        category TEXT NOT NULL,
                        factText TEXT NOT NULL,
                        confidence REAL NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_materials (
                        materialId TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        localPath TEXT NOT NULL,
                        pageCount INTEGER NOT NULL,
                        currentPage INTEGER NOT NULL,
                        extractedSummary TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS behavior_events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        eventType TEXT NOT NULL,
                        activityName TEXT NOT NULL,
                        modality TEXT NOT NULL,
                        isSuccess INTEGER,
                        responseTimeMs INTEGER NOT NULL,
                        usedHint INTEGER NOT NULL,
                        detailUz TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): UzEngDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    UzEngDatabase::class.java,
                    "uzeng_ai.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
