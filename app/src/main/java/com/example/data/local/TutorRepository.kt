package com.example.data.local

import com.example.core.model.AdaptiveLearnerAnalyzer
import com.example.core.model.AdaptiveLearnerProfile
import com.example.core.model.BehaviorTelemetrySample
import com.example.core.model.MemoryFactUpdate
import com.example.core.model.SaveSyncState
import com.example.core.model.SkillType
import com.example.core.model.WordMasteryStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TutorRepository(
    private val db: UzEngDatabase,
    private val preferencesManager: PreferencesManager
) {
    private val profileDao = db.profileDao()
    private val lessonDao = db.lessonDao()
    private val vocabDao = db.vocabularyDao()
    private val assessmentDao = db.assessmentDao()
    private val memoryBrainDao = db.memoryBrainDao()
    private val behaviorTelemetryDao = db.behaviorTelemetryDao()

    private val _saveState = MutableStateFlow(SaveSyncState.IDLE)
    val saveState: StateFlow<SaveSyncState> = _saveState.asStateFlow()

    val profileFlow: Flow<UserProfileEntity?> = profileDao.observeProfile()
    val learningProfileFlow: Flow<LearningProfileEntity?> = profileDao.observeLearningProfile()
    val activeCheckpointFlow: Flow<LessonCheckpointEntity?> = lessonDao.observeActiveCheckpoint()
    val lessonsFlow: Flow<List<LessonEntity>> = lessonDao.observeLessons()
    val vocabularyFlow: Flow<List<VocabularyEntity>> = vocabDao.observeAllVocabulary()
    val skillAssessmentsFlow: Flow<List<SkillAssessmentEntity>> = assessmentDao.observeSkillAssessments()
    val errorsFlow: Flow<List<StudentErrorEntity>> = assessmentDao.observeErrors()
    val memorySummariesFlow: Flow<List<MemorySummaryEntity>> = assessmentDao.observeMemorySummaries()
    val memoryFactsFlow: Flow<List<LearnerMemoryFactEntity>> = memoryBrainDao.observeMemoryFacts()
    val materialsFlow: Flow<List<StudyMaterialEntity>> = memoryBrainDao.observeMaterials()
    val preferencesFlow: Flow<UserPreferencesState> = preferencesManager.preferencesFlow
    val behaviorEventsFlow: Flow<List<BehaviorEventEntity>> = behaviorTelemetryDao.observeRecentEvents()
    val adaptiveProfileFlow: Flow<AdaptiveLearnerProfile> = combine(
        behaviorEventsFlow,
        errorsFlow,
        skillAssessmentsFlow,
        vocabularyFlow
    ) { events, errors, skills, words ->
        val now = System.currentTimeMillis()
        val unresolvedCats = errors.filter { !it.resolved }.map { it.category }
        val dueLabels = words.filter { it.reviewDueAt <= now || it.attemptCount > it.correctCount }.map { it.wordEn }
        val weakestSkill = skills
            .minByOrNull { if (it.evidenceCount == 0) -1 else it.scorePercent }
            ?.let { SkillType.fromWire(it.skillType) }
        AdaptiveLearnerAnalyzer.analyze(
            events = events.map {
                BehaviorTelemetrySample(
                    eventType = it.eventType,
                    activityName = it.activityName,
                    modality = it.modality,
                    isSuccess = it.isSuccess,
                    responseTimeMs = it.responseTimeMs,
                    usedHint = it.usedHint,
                    timestamp = it.timestamp
                )
            },
            unresolvedErrorCategories = unresolvedCats,
            dueWordLabels = dueLabels,
            weakestSkill = weakestSkill
        )
    }

    suspend fun ensureInitialized() {
        withContext(Dispatchers.IO) {
            if (profileDao.getProfileOnce() == null) {
                profileDao.upsertProfile(UserProfileEntity())
            }
            if (profileDao.getLearningProfileOnce() == null) {
                profileDao.upsertLearningProfile(LearningProfileEntity())
            }
            if (vocabDao.getAllVocabularyOnce().isEmpty()) {
                vocabDao.insertAllIgnore(SeedCurriculum.initialVocabulary())
            }
            if (assessmentDao.getSkillAssessmentsOnce().isEmpty()) {
                assessmentDao.insertDefaultSkills(SeedCurriculum.defaultSkills())
            }
        }
    }

    suspend fun completeOnboarding(
        learnerName: String,
        ageGroup: String,
        learningGoal: String,
        dailyGoalMinutes: Int,
        preferredMode: String,
        diagnosticScore: Int,
        diagnosticTotal: Int
    ) {
        withContext(Dispatchers.IO) {
            _saveState.value = SaveSyncState.SAVING
            val cleanName = learnerName.trim().ifBlank { "O‘quvchi" }
            val existing = profileDao.getProfileOnce() ?: UserProfileEntity()
            profileDao.upsertProfile(
                existing.copy(
                    learnerName = cleanName,
                    ageGroup = ageGroup,
                    learningGoal = learningGoal,
                    dailyGoalMinutes = dailyGoalMinutes.coerceIn(10, 120),
                    preferredMode = preferredMode,
                    onboardingCompleted = true,
                    diagnosticCompleted = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
            preferencesManager.setPreferredSessionMinutes(dailyGoalMinutes)
            val ratio = if (diagnosticTotal > 0) diagnosticScore.toFloat() / diagnosticTotal else 0f
            val estimate = when {
                ratio >= 0.85f -> "Taxminiy A1–A2 (diagnostikaga ko‘ra)"
                ratio >= 0.5f -> "Taxminiy A1 (boshlang‘ich)"
                else -> "Taxminiy A0 (mutlaqo boshlang‘ich)"
            }
            val lp = profileDao.getLearningProfileOnce() ?: LearningProfileEntity()
            profileDao.upsertLearningProfile(
                lp.copy(
                    levelEstimate = estimate,
                    cefrConfirmed = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
            val basePercent = (ratio * 65).toInt().coerceAtLeast(15)
            recordSkillEvidence(
                SkillType.VOCABULARY,
                basePercent,
                "Boshlang‘ich diagnostika natijasi ($diagnosticScore/$diagnosticTotal)"
            )
            recordSkillEvidence(
                SkillType.LISTENING,
                basePercent,
                "Diagnostika tinglash savoli"
            )
            _saveState.value = SaveSyncState.SAVED
        }
    }

    suspend fun updateDailyGoalMinutes(minutes: Int) {
        withContext(Dispatchers.IO) {
            _saveState.value = SaveSyncState.SAVING
            val current = profileDao.getProfileOnce() ?: UserProfileEntity()
            profileDao.upsertProfile(
                current.copy(
                    dailyGoalMinutes = minutes.coerceIn(10, 120),
                    updatedAt = System.currentTimeMillis()
                )
            )
            _saveState.value = SaveSyncState.SAVED
        }
    }

    suspend fun saveCheckpoint(
        lessonId: String,
        activityType: String,
        activityId: String,
        activityTitle: String,
        step: Int,
        totalSteps: Int,
        plannedDurationMinutes: Int = 30,
        remainingSeconds: Int = plannedDurationMinutes * 60,
        activeMaterialId: String? = null,
        stateJson: String,
        completedItems: List<String> = emptyList(),
        pendingItems: List<String> = emptyList(),
        nextAction: String = "continue"
    ) {
        withContext(Dispatchers.IO) {
            _saveState.value = SaveSyncState.SAVING
            lessonDao.upsertCheckpoint(
                LessonCheckpointEntity(
                    id = 1,
                    lessonId = lessonId,
                    activityType = activityType,
                    activityId = activityId,
                    activityTitle = activityTitle,
                    step = step,
                    totalSteps = totalSteps,
                    plannedDurationMinutes = plannedDurationMinutes,
                    remainingSeconds = remainingSeconds.coerceAtLeast(0),
                    activeMaterialId = activeMaterialId,
                    stateJson = stateJson,
                    completedItemsJson = JSONArray(completedItems).toString(),
                    pendingItemsJson = JSONArray(pendingItems).toString(),
                    nextAction = nextAction,
                    savedAt = System.currentTimeMillis()
                )
            )
            _saveState.value = SaveSyncState.SAVED
        }
    }

    suspend fun clearCheckpoint() {
        withContext(Dispatchers.IO) {
            _saveState.value = SaveSyncState.SAVING
            lessonDao.clearActiveCheckpoint()
            _saveState.value = SaveSyncState.SAVED
        }
    }

    suspend fun saveConversationMessage(msg: ConversationMessageEntity) {
        withContext(Dispatchers.IO) {
            memoryBrainDao.insertMessage(msg)
        }
    }

    suspend fun getMessagesForLesson(lessonId: String): List<ConversationMessageEntity> = withContext(Dispatchers.IO) {
        memoryBrainDao.getMessagesForLesson(lessonId)
    }

    suspend fun recordMemoryFacts(updates: List<MemoryFactUpdate>) {
        if (updates.isEmpty()) return
        withContext(Dispatchers.IO) {
            val existing = memoryBrainDao.getMemoryFactsOnce()
            updates.forEach { upd ->
                val clean = upd.factText.trim()
                if (clean.isNotBlank() && existing.none {
                        it.category == upd.category.name && it.factText.equals(clean, ignoreCase = true)
                    }
                ) {
                    memoryBrainDao.insertMemoryFact(
                        LearnerMemoryFactEntity(
                            category = upd.category.name,
                            factText = clean
                        )
                    )
                }
            }
        }
    }

    suspend fun deleteMemoryFact(id: Long) {
        withContext(Dispatchers.IO) {
            memoryBrainDao.deleteMemoryFact(id)
        }
    }

    suspend fun upsertStudyMaterial(material: StudyMaterialEntity) {
        withContext(Dispatchers.IO) {
            memoryBrainDao.upsertMaterial(material)
        }
    }

    suspend fun updateStudyMaterialPage(materialId: String, page: Int) {
        withContext(Dispatchers.IO) {
            memoryBrainDao.updateMaterialPage(materialId, page)
        }
    }

    suspend fun getStudyMaterialById(materialId: String): StudyMaterialEntity? = withContext(Dispatchers.IO) {
        memoryBrainDao.getMaterialById(materialId)
    }

    suspend fun upsertLessonProgress(lesson: LessonEntity) {
        withContext(Dispatchers.IO) {
            _saveState.value = SaveSyncState.SAVING
            lessonDao.upsertLesson(lesson)
            _saveState.value = SaveSyncState.SAVED
        }
    }

    suspend fun addStudyMinutes(minutesDelta: Int) {
        if (minutesDelta <= 0) return
        withContext(Dispatchers.IO) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val current = profileDao.getLearningProfileOnce() ?: LearningProfileEntity()
            val todayTotal = if (current.lastStudyDate == today) {
                current.todayMinutesStudied + minutesDelta
            } else {
                minutesDelta
            }
            profileDao.upsertLearningProfile(
                current.copy(
                    todayMinutesStudied = todayTotal,
                    totalMinutesStudied = current.totalMinutesStudied + minutesDelta,
                    lastStudyDate = today,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun recordWordPractice(
        wordId: String,
        isCorrect: Boolean,
        contextType: String
    ) {
        withContext(Dispatchers.IO) {
            _saveState.value = SaveSyncState.SAVING
            val word = vocabDao.getWordById(wordId) ?: return@withContext
            val now = System.currentTimeMillis()
            val newAttempts = word.attemptCount + 1
            val newCorrect = if (isCorrect) word.correctCount + 1 else word.correctCount
            val newSentenceCount = if (isCorrect && contextType == "sentence") word.usedInSentenceCount + 1 else word.usedInSentenceCount
            val newConvCount = if (isCorrect && contextType == "conversation") word.usedInConversationCount + 1 else word.usedInConversationCount

            val currentStage = WordMasteryStage.fromName(word.masteryStage)
            val nextStage = if (!isCorrect) {
                if (currentStage == WordMasteryStage.MASTERED) WordMasteryStage.USED_IN_SENTENCE else currentStage
            } else {
                when {
                    newSentenceCount >= 1 && newConvCount >= 1 && newCorrect >= 3 -> WordMasteryStage.MASTERED
                    newSentenceCount >= 1 -> WordMasteryStage.USED_IN_SENTENCE
                    contextType == "recall" && newCorrect >= 2 -> WordMasteryStage.RECALLED
                    contextType == "match" && currentStage == WordMasteryStage.NEW -> WordMasteryStage.RECOGNIZED
                    currentStage == WordMasteryStage.RECOGNIZED -> WordMasteryStage.UNDERSTOOD
                    else -> currentStage
                }
            }

            val nextIntervalDays = if (!isCorrect) {
                0
            } else {
                when (nextStage) {
                    WordMasteryStage.NEW, WordMasteryStage.RECOGNIZED -> 1
                    WordMasteryStage.UNDERSTOOD -> 2
                    WordMasteryStage.RECALLED -> 4
                    WordMasteryStage.USED_IN_SENTENCE -> 7
                    WordMasteryStage.MASTERED -> 14
                }
            }
            val dueMillis = now + nextIntervalDays * 24L * 60L * 60L * 1000L

            vocabDao.upsertWord(
                word.copy(
                    masteryStage = nextStage.name,
                    correctCount = newCorrect,
                    attemptCount = newAttempts,
                    usedInSentenceCount = newSentenceCount,
                    usedInConversationCount = newConvCount,
                    intervalDays = nextIntervalDays,
                    reviewDueAt = dueMillis,
                    lastReviewedAt = now
                )
            )
            vocabDao.insertReview(
                VocabularyReviewEntity(
                    wordId = wordId,
                    reviewResult = if (isCorrect) "CORRECT" else "RETRY",
                    context = contextType,
                    reviewedAt = now
                )
            )
            _saveState.value = SaveSyncState.SAVED
        }
    }

    suspend fun recordSkillEvidence(
        skillType: SkillType,
        observedScorePercent: Int,
        evidenceNoteUz: String
    ) {
        withContext(Dispatchers.IO) {
            val all = assessmentDao.getSkillAssessmentsOnce()
            val existing = all.firstOrNull { it.skillType == skillType.name }
                ?: SkillAssessmentEntity(skillType = skillType.name)
            val nextCount = existing.evidenceCount + 1
            val blendedScore = if (existing.evidenceCount == 0) {
                observedScorePercent.coerceIn(0, 100)
            } else {
                ((existing.scorePercent * 0.7f) + (observedScorePercent * 0.3f)).toInt().coerceIn(0, 100)
            }
            val confidence = (nextCount / 5f).coerceIn(0.2f, 1.0f)
            assessmentDao.upsertSkill(
                existing.copy(
                    scorePercent = blendedScore,
                    evidenceCount = nextCount,
                    confidence = confidence,
                    lastEvidenceNoteUz = evidenceNoteUz,
                    assessedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun recordStudentError(
        category: String,
        learnerAnswer: String,
        correction: String,
        explanationUz: String
    ) {
        withContext(Dispatchers.IO) {
            assessmentDao.insertError(
                StudentErrorEntity(
                    category = category,
                    learnerAnswer = learnerAnswer,
                    correction = correction,
                    explanationUz = explanationUz
                )
            )
        }
    }

    suspend fun resolveError(errorId: Long) {
        withContext(Dispatchers.IO) {
            assessmentDao.resolveError(errorId)
        }
    }

    suspend fun saveMemorySummary(summary: String) {
        withContext(Dispatchers.IO) {
            assessmentDao.insertMemorySummary(MemorySummaryEntity(structuredSummary = summary))
        }
    }

    suspend fun getDueVocabulary(limit: Int = 8): List<VocabularyEntity> = withContext(Dispatchers.IO) {
        vocabDao.getDueVocabularyOnce(System.currentTimeMillis(), limit)
    }

    suspend fun buildLearnerContextSnapshot(): String = withContext(Dispatchers.IO) {
        val profile = profileDao.getProfileOnce() ?: UserProfileEntity()
        val learning = profileDao.getLearningProfileOnce() ?: LearningProfileEntity()
        val checkpoint = lessonDao.getActiveCheckpointOnce()
        val allWords = vocabDao.getAllVocabularyOnce()
        val masteredCount = allWords.count { it.masteryStage == WordMasteryStage.MASTERED.name }
        val dueWords = vocabDao.getDueVocabularyOnce(System.currentTimeMillis(), 6)
        val errors = assessmentDao.getUnresolvedErrorsOnce().take(5)
        val skills = assessmentDao.getSkillAssessmentsOnce()
        val summaries = assessmentDao.getRecentSummariesOnce().take(2)
        val brainFacts = memoryBrainDao.getMemoryFactsOnce().take(15)
        val recentMsgs = memoryBrainDao.getRecentMessages(6).reversed()
        val recentEvents = behaviorTelemetryDao.getRecentEventsOnce(40)
        val weakestSkill = skills
            .minByOrNull { if (it.evidenceCount == 0) -1 else it.scorePercent }
            ?.let { SkillType.fromWire(it.skillType) }
        val adaptive = AdaptiveLearnerAnalyzer.analyze(
            events = recentEvents.map {
                BehaviorTelemetrySample(
                    eventType = it.eventType,
                    activityName = it.activityName,
                    modality = it.modality,
                    isSuccess = it.isSuccess,
                    responseTimeMs = it.responseTimeMs,
                    usedHint = it.usedHint,
                    timestamp = it.timestamp
                )
            },
            unresolvedErrorCategories = errors.map { it.category },
            dueWordLabels = dueWords.map { it.wordEn },
            weakestSkill = weakestSkill
        )

        buildString {
            appendLine("O‘QUVCHI PROFILI:")
            appendLine("- Ism: ${profile.learnerName}, Yosh guruhi: ${profile.ageGroup}, Maqsad: ${profile.learningGoal}")
            appendLine("- Kunlik maqsad: ${profile.dailyGoalMinutes} daq, Bugun o‘qilgan: ${learning.todayMinutesStudied} daq, Jami: ${learning.totalMinutesStudied} daq")
            appendLine("- Daraja taxmini: ${learning.levelEstimate}, Hozirgi bo‘lim: ${learning.currentUnit}, O‘zlashtirilgan so‘zlar: $masteredCount/${allWords.size}")
            appendLine(adaptive.toPromptSummary())

            if (brainFacts.isNotEmpty()) {
                appendLine("UZOQ MUDDATLI XOTIRA (MIYA):")
                brainFacts.forEach { fact ->
                    appendLine("- [${fact.category}] ${fact.factText}")
                }
            }

            appendLine("KO‘NIKMALAR (dalilga asoslangan):")
            skills.forEach {
                val label = if (it.evidenceCount < 2) "Hali aniq emas (dalil=${it.evidenceCount})" else "${it.scorePercent}% (dalil=${it.evidenceCount})"
                appendLine("- ${it.skillType}: $label")
            }
            if (dueWords.isNotEmpty()) {
                appendLine("TAKRORLASH VAQTI KELGAN SO‘ZLAR:")
                dueWords.forEach { appendLine("- ${it.wordEn} (${it.meaningUz}) [${it.masteryStage}]") }
            }
            if (errors.isNotEmpty()) {
                appendLine("HAL QILINMAGAN XATOLAR:")
                errors.forEach { appendLine("- [${it.category}] '${it.learnerAnswer}' -> '${it.correction}' (${it.explanationUz})") }
            }
            if (checkpoint != null) {
                appendLine("OXIRGI CHECKPOINT: ${checkpoint.activityTitle} (${checkpoint.step}/${checkpoint.totalSteps}-bosqich, qolgan vaqt: ${checkpoint.remainingSeconds / 60} daq)")
            }
            if (summaries.isNotEmpty()) {
                appendLine("SO‘NGGI DARS XULOSASI: ${summaries.first().structuredSummary}")
            }
            if (recentMsgs.isNotEmpty()) {
                appendLine("OLDINGI SUHBAT XOTIRASI:")
                recentMsgs.forEach { msg ->
                    val role = if (msg.isTutor) "USTOZ" else "O‘QUVCHI"
                    appendLine("$role: ${msg.text.take(140)}")
                }
            }
        }
    }

    suspend fun logBehaviorEvent(
        eventType: String,
        activityName: String,
        modality: String,
        isSuccess: Boolean? = null,
        responseTimeMs: Long = 0L,
        usedHint: Boolean = false,
        detailUz: String = ""
    ) {
        withContext(Dispatchers.IO) {
            behaviorTelemetryDao.insertEvent(
                BehaviorEventEntity(
                    eventType = eventType,
                    activityName = activityName,
                    modality = modality,
                    isSuccess = isSuccess,
                    responseTimeMs = responseTimeMs.coerceAtLeast(0L),
                    usedHint = usedHint,
                    detailUz = detailUz
                )
            )
        }
    }

    suspend fun computeAdaptiveProfileOnce(): AdaptiveLearnerProfile = withContext(Dispatchers.IO) {
        val events = behaviorTelemetryDao.getRecentEventsOnce(50)
        val errors = assessmentDao.getUnresolvedErrorsOnce()
        val skills = assessmentDao.getSkillAssessmentsOnce()
        val dueWords = vocabDao.getDueVocabularyOnce(System.currentTimeMillis(), 10)
        val weakestSkill = skills
            .minByOrNull { if (it.evidenceCount == 0) -1 else it.scorePercent }
            ?.let { SkillType.fromWire(it.skillType) }
        AdaptiveLearnerAnalyzer.analyze(
            events = events.map {
                BehaviorTelemetrySample(
                    eventType = it.eventType,
                    activityName = it.activityName,
                    modality = it.modality,
                    isSuccess = it.isSuccess,
                    responseTimeMs = it.responseTimeMs,
                    usedHint = it.usedHint,
                    timestamp = it.timestamp
                )
            },
            unresolvedErrorCategories = errors.map { it.category },
            dueWordLabels = dueWords.map { it.wordEn },
            weakestSkill = weakestSkill
        )
    }

    suspend fun getUnresolvedErrorsOnce(): List<StudentErrorEntity> = withContext(Dispatchers.IO) {
        assessmentDao.getUnresolvedErrorsOnce()
    }

    suspend fun getAllVocabularyOnce(): List<VocabularyEntity> = withContext(Dispatchers.IO) {
        vocabDao.getAllVocabularyOnce()
    }

    suspend fun exportAllDataAsJson(): String = withContext(Dispatchers.IO) {
        val profile = profileDao.getProfileOnce()
        val learning = profileDao.getLearningProfileOnce()
        val skills = assessmentDao.getSkillAssessmentsOnce()
        val words = vocabDao.getAllVocabularyOnce()
        val lessons = lessonDao.getRecentLessonsOnce()
        val errors = assessmentDao.getUnresolvedErrorsOnce()
        val facts = memoryBrainDao.getMemoryFactsOnce()

        JSONObject().apply {
            put("app", "UzEng AI")
            put("exported_at", System.currentTimeMillis())
            put("profile", JSONObject().apply {
                put("name", profile?.learnerName ?: "")
                put("age_group", profile?.ageGroup ?: "")
                put("daily_goal_minutes", profile?.dailyGoalMinutes ?: 15)
                put("level_estimate", learning?.levelEstimate ?: "")
                put("total_minutes", learning?.totalMinutesStudied ?: 0)
            })
            put("memory_brain_facts", JSONArray().apply {
                facts.forEach { f ->
                    put(JSONObject().apply {
                        put("category", f.category)
                        put("fact", f.factText)
                    })
                }
            })
            put("skills", JSONArray().apply {
                skills.forEach { s ->
                    put(JSONObject().apply {
                        put("skill", s.skillType)
                        put("score_percent", s.scorePercent)
                        put("evidence_count", s.evidenceCount)
                    })
                }
            })
            put("vocabulary_mastered_count", words.count { it.masteryStage == WordMasteryStage.MASTERED.name })
            put("vocabulary_total_count", words.size)
            put("recent_lessons_count", lessons.size)
            put("unresolved_errors_count", errors.size)
        }.toString(2)
    }

    suspend fun awardAdventureXp(xpDelta: Int) {
        preferencesManager.awardXp(xpDelta)
    }

    suspend fun adjustEnergyHearts(delta: Int) {
        preferencesManager.adjustEnergyHearts(delta)
    }

    suspend fun openMysteryChest(chestId: String, bonusXp: Int = 35, bonusEnergy: Int = 1) {
        preferencesManager.openMysteryChest(chestId, bonusXp, bonusEnergy)
    }

    suspend fun completeMapNode(nodeId: String) {
        preferencesManager.markMapNodeCompleted(nodeId)
    }

    suspend fun deleteAllUserData() {
        withContext(Dispatchers.IO) {
            _saveState.value = SaveSyncState.SAVING
            db.clearAllTables()
            preferencesManager.clearAll()
            ensureInitialized()
            _saveState.value = SaveSyncState.SAVED
        }
    }
}
