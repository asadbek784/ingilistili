package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM learning_profiles WHERE id = 1")
    fun observeLearningProfile(): Flow<LearningProfileEntity?>

    @Query("SELECT * FROM learning_profiles WHERE id = 1")
    suspend fun getLearningProfileOnce(): LearningProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLearningProfile(learningProfile: LearningProfileEntity)
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY startedAt DESC")
    fun observeLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons ORDER BY startedAt DESC LIMIT 10")
    suspend fun getRecentLessonsOnce(): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(lesson: LessonEntity)

    @Query("SELECT * FROM lesson_checkpoints WHERE id = 1")
    fun observeActiveCheckpoint(): Flow<LessonCheckpointEntity?>

    @Query("SELECT * FROM lesson_checkpoints WHERE id = 1")
    suspend fun getActiveCheckpointOnce(): LessonCheckpointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckpoint(checkpoint: LessonCheckpointEntity)

    @Query("DELETE FROM lesson_checkpoints WHERE id = 1")
    suspend fun clearActiveCheckpoint()
}

@Dao
interface VocabularyDao {
    @Query("SELECT * FROM vocabulary ORDER BY unitNumber ASC, wordEn ASC")
    fun observeAllVocabulary(): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary ORDER BY unitNumber ASC, wordEn ASC")
    suspend fun getAllVocabularyOnce(): List<VocabularyEntity>

    @Query("SELECT * FROM vocabulary WHERE reviewDueAt <= :nowMillis AND masteryStage != 'MASTERED' ORDER BY reviewDueAt ASC LIMIT :limit")
    suspend fun getDueVocabularyOnce(nowMillis: Long, limit: Int = 10): List<VocabularyEntity>

    @Query("SELECT * FROM vocabulary WHERE reviewDueAt <= :nowMillis AND masteryStage != 'MASTERED'")
    fun observeDueVocabulary(nowMillis: Long): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary WHERE wordId = :wordId")
    suspend fun getWordById(wordId: String): VocabularyEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(words: List<VocabularyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWord(word: VocabularyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: VocabularyReviewEntity)

    @Query("SELECT * FROM vocabulary_reviews ORDER BY reviewedAt DESC LIMIT 30")
    suspend fun getRecentReviewsOnce(): List<VocabularyReviewEntity>
}

@Dao
interface AssessmentDao {
    @Query("SELECT * FROM skill_assessments ORDER BY skillType ASC")
    fun observeSkillAssessments(): Flow<List<SkillAssessmentEntity>>

    @Query("SELECT * FROM skill_assessments")
    suspend fun getSkillAssessmentsOnce(): List<SkillAssessmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(skill: SkillAssessmentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaultSkills(skills: List<SkillAssessmentEntity>)

    @Query("SELECT * FROM student_errors ORDER BY createdAt DESC LIMIT 50")
    fun observeErrors(): Flow<List<StudentErrorEntity>>

    @Query("SELECT * FROM student_errors WHERE resolved = 0 ORDER BY createdAt DESC LIMIT 20")
    suspend fun getUnresolvedErrorsOnce(): List<StudentErrorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertError(error: StudentErrorEntity)

    @Query("UPDATE student_errors SET resolved = 1 WHERE id = :id")
    suspend fun resolveError(id: Long)

    @Query("SELECT * FROM memory_summaries ORDER BY createdAt DESC LIMIT 5")
    fun observeMemorySummaries(): Flow<List<MemorySummaryEntity>>

    @Query("SELECT * FROM memory_summaries ORDER BY createdAt DESC LIMIT 5")
    suspend fun getRecentSummariesOnce(): List<MemorySummaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemorySummary(summary: MemorySummaryEntity)

    @Transaction
    suspend fun wipeAllLearningTables(
        profileDao: ProfileDao,
        lessonDao: LessonDao,
        vocabularyDao: VocabularyDao
    ) {
        // Executed via RoomDatabase.clearAllTables() in repository
    }
}

@Dao
interface MemoryBrainDao {
    @Query("SELECT * FROM conversation_messages ORDER BY timestamp ASC")
    fun observeAllMessages(): Flow<List<ConversationMessageEntity>>

    @Query("SELECT * FROM conversation_messages WHERE lessonId = :lessonId ORDER BY timestamp ASC")
    suspend fun getMessagesForLesson(lessonId: String): List<ConversationMessageEntity>

    @Query("SELECT * FROM conversation_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 16): List<ConversationMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: ConversationMessageEntity)

    @Query("SELECT * FROM learner_memory_facts ORDER BY updatedAt DESC")
    fun observeMemoryFacts(): Flow<List<LearnerMemoryFactEntity>>

    @Query("SELECT * FROM learner_memory_facts ORDER BY updatedAt DESC LIMIT 30")
    suspend fun getMemoryFactsOnce(): List<LearnerMemoryFactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemoryFact(fact: LearnerMemoryFactEntity)

    @Query("DELETE FROM learner_memory_facts WHERE id = :id")
    suspend fun deleteMemoryFact(id: Long)

    @Query("SELECT * FROM study_materials ORDER BY createdAt DESC")
    fun observeMaterials(): Flow<List<StudyMaterialEntity>>

    @Query("SELECT * FROM study_materials WHERE materialId = :id")
    suspend fun getMaterialById(id: String): StudyMaterialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaterial(material: StudyMaterialEntity)

    @Query("UPDATE study_materials SET currentPage = :page WHERE materialId = :id")
    suspend fun updateMaterialPage(id: String, page: Int)
}

@Dao
interface BehaviorTelemetryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: BehaviorEventEntity)

    @Query("SELECT * FROM behavior_events ORDER BY timestamp DESC LIMIT 80")
    fun observeRecentEvents(): Flow<List<BehaviorEventEntity>>

    @Query("SELECT * FROM behavior_events ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentEventsOnce(limit: Int = 80): List<BehaviorEventEntity>
}
