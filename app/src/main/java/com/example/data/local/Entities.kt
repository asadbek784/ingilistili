package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val learnerName: String = "O‘quvchi",
    val ageGroup: String = "adult",
    val learningGoal: String = "Kundalik muloqot",
    val nativeLanguage: String = "uz",
    val targetLanguage: String = "en",
    val dailyGoalMinutes: Int = 15,
    val preferredMode: String = "voice",
    val onboardingCompleted: Boolean = false,
    val diagnosticCompleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_profiles")
data class LearningProfileEntity(
    @PrimaryKey val id: Int = 1,
    val levelEstimate: String = "Boshlang‘ich (hali baholanmagan)",
    val cefrConfirmed: Boolean = false,
    val currentUnit: Int = 1,
    val todayMinutesStudied: Int = 0,
    val totalMinutesStudied: Int = 0,
    val lastStudyDate: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val lessonId: String,
    val topic: String,
    val unitNumber: Int,
    val status: String, // IN_PROGRESS, COMPLETED
    val targetMinutes: Int,
    val completedSteps: Int,
    val totalSteps: Int,
    val startedAt: Long,
    val completedAt: Long? = null,
    val resultSummaryUz: String = ""
)

@Entity(tableName = "lesson_checkpoints")
data class LessonCheckpointEntity(
    @PrimaryKey val id: Int = 1, // Active global resume point
    val lessonId: String,
    val activityType: String, // DAILY_LESSON or GAME
    val activityId: String,
    val activityTitle: String,
    val step: Int,
    val totalSteps: Int,
    val plannedDurationMinutes: Int = 30,
    val remainingSeconds: Int = 1800,
    val activeMaterialId: String? = null,
    val stateJson: String,
    val completedItemsJson: String,
    val pendingItemsJson: String,
    val nextAction: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversation_messages")
data class ConversationMessageEntity(
    @PrimaryKey val id: String,
    val lessonId: String,
    val isTutor: Boolean,
    val text: String,
    val englishExample: String = "",
    val attachmentType: String = "",
    val attachmentLabel: String = "",
    val emotion: String = "calm",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "learner_memory_facts")
data class LearnerMemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // STRENGTH, WEAKNESS, LEARNING_STYLE, COVERED_TOPIC
    val factText: String,
    val confidence: Float = 0.8f,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_materials")
data class StudyMaterialEntity(
    @PrimaryKey val materialId: String,
    val title: String,
    val mimeType: String, // application/pdf or image/*
    val localPath: String,
    val pageCount: Int = 1,
    val currentPage: Int = 1,
    val extractedSummary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vocabulary")
data class VocabularyEntity(
    @PrimaryKey val wordId: String,
    val wordEn: String,
    val meaningUz: String,
    val pronunciationHint: String,
    val exampleEn: String,
    val exampleUz: String,
    val unitNumber: Int,
    val masteryStage: String = "NEW",
    val correctCount: Int = 0,
    val attemptCount: Int = 0,
    val usedInSentenceCount: Int = 0,
    val usedInConversationCount: Int = 0,
    val intervalDays: Int = 0,
    val reviewDueAt: Long = 0L,
    val lastReviewedAt: Long? = null
)

@Entity(tableName = "vocabulary_reviews")
data class VocabularyReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: String,
    val reviewResult: String, // CORRECT or RETRY
    val context: String,
    val reviewedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "student_errors")
data class StudentErrorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val learnerAnswer: String,
    val correction: String,
    val explanationUz: String,
    val resolved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "skill_assessments")
data class SkillAssessmentEntity(
    @PrimaryKey val skillType: String, // VOCABULARY, GRAMMAR, SPEAKING, LISTENING, READING, WRITING
    val scorePercent: Int = 0,
    val evidenceCount: Int = 0,
    val confidence: Float = 0f,
    val lastEvidenceNoteUz: String = "Hali yetarli dalil yo‘q",
    val assessedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_summaries")
data class MemorySummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val summaryVersion: Int = 1,
    val structuredSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "behavior_events")
data class BehaviorEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String, // GAME_SELECTED, GAME_ABANDONED, ANSWER_CORRECT, ANSWER_WRONG, HINT_USED, INPUT_VOICE, INPUT_TEXT, MEDIA_CAMERA, MEDIA_IMAGE, MEDIA_PDF, TIMER_STATE
    val activityName: String,
    val modality: String, // game, voice, camera, image, pdf, text
    val isSuccess: Boolean? = null,
    val responseTimeMs: Long = 0L,
    val usedHint: Boolean = false,
    val detailUz: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
