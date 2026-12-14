package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiTutorService
import com.example.ai.TutorPrompts
import com.example.core.model.AdaptiveLearnerProfile
import com.example.core.model.AppLanguage
import com.example.core.model.ChatTurn
import com.example.core.model.LanguagePolicyGuard
import com.example.core.model.SaveSyncState
import com.example.core.model.SkillType
import com.example.core.model.TeacherAnimState
import com.example.core.model.TutorEmotion
import com.example.core.model.TutorPersona
import com.example.core.model.TutorTaskPayload
import com.example.data.local.BugHunterItem
import com.example.data.local.ConversationMessageEntity
import com.example.data.local.LearnerMemoryFactEntity
import com.example.data.local.LearningProfileEntity
import com.example.data.local.LessonCheckpointEntity
import com.example.data.local.LessonEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SkillAssessmentEntity
import com.example.data.local.StudentErrorEntity
import com.example.data.local.StudyMaterialEntity
import com.example.data.local.TutorRepository
import com.example.data.local.UserPreferencesState
import com.example.data.local.UserProfileEntity
import com.example.data.local.UzEngDatabase
import com.example.data.local.VocabularyEntity
import com.example.media.MediaHelper
import com.example.notifications.ReminderScheduler
import com.example.voice.VoiceManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

data class LessonStageInfo(
    val stepIndex: Int,
    val titleUz: String,
    val titleEn: String,
    val goalUz: String
)

val DAILY_LESSON_STAGES = listOf(
    LessonStageInfo(1, "Salomlashish", "Greeting", "Bugungi qisqa reja va kayfiyatni bilish"),
    LessonStageInfo(2, "Takrorlash", "Spaced Review", "Oldingi yoki muddati kelgan so‘zlarni eslash"),
    LessonStageInfo(3, "Yangi bilim", "New Concept", "Bitta yangi tushuncha, so‘z yoki materialni sodda misol bilan o‘rgatish"),
    LessonStageInfo(4, "Faol mashq", "Active Practice", "O‘quvchiga amaliy mashq, gap tuzish yoki masala yechish berish"),
    LessonStageInfo(5, "Mini tekshiruv", "Mini Check", "O‘quvchining tushunganini mustaqil ishlatishi bilan tekshirish"),
    LessonStageInfo(6, "Xulosa va saqlash", "Save & Summary", "Dars yakuni, kuchli tomonlar va keyingi qadam")
)

data class TeacherSessionState(
    val lessonId: String = "",
    val topic: String = "Shaxsiy AI-Repetitor darsi",
    val currentStep: Int = 1,
    val totalSteps: Int = 6,
    val plannedDurationMinutes: Int = 30,
    val remainingSeconds: Int = 1800,
    val loggedElapsedMinutes: Int = 0,
    val isTimerRunning: Boolean = false,
    val animState: TeacherAnimState = TeacherAnimState.IDLE,
    val emotion: TutorEmotion = TutorEmotion.CALM,
    val currentTask: TutorTaskPayload? = null,
    val messages: List<ChatTurn> = emptyList(),
    val pendingBitmap: Bitmap? = null,
    val pendingAttachmentType: String = "", // IMAGE or CAMERA
    val pendingAttachmentLabel: String = "",
    val activeMaterial: StudyMaterialEntity? = null,
    val activePdfPreview: Bitmap? = null,
    val isLoading: Boolean = false,
    val isVoiceMuted: Boolean = false,
    val textFallbackNotice: String? = null,
    val aiError: String? = null,
    val lessonCompleted: Boolean = false
)

data class ProgressReportState(
    val isLoading: Boolean = false,
    val reportMessage: String = "",
    val error: String? = null
)

class TutorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = UzEngDatabase.getInstance(application)
    val preferencesManager = PreferencesManager(application)
    val repository = TutorRepository(db, preferencesManager)
    val aiService = GeminiTutorService()
    val voiceManager = VoiceManager(application)

    val profile: StateFlow<UserProfileEntity?> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val learningProfile: StateFlow<LearningProfileEntity?> = repository.learningProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeCheckpoint: StateFlow<LessonCheckpointEntity?> = repository.activeCheckpointFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val vocabulary: StateFlow<List<VocabularyEntity>> = repository.vocabularyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val skillAssessments: StateFlow<List<SkillAssessmentEntity>> = repository.skillAssessmentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val errors: StateFlow<List<StudentErrorEntity>> = repository.errorsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryFacts: StateFlow<List<LearnerMemoryFactEntity>> = repository.memoryFactsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lessons: StateFlow<List<LessonEntity>> = repository.lessonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferencesState> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    val saveState: StateFlow<SaveSyncState> = repository.saveState

    val adaptiveProfile: StateFlow<AdaptiveLearnerProfile> = repository.adaptiveProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdaptiveLearnerProfile())

    private val _teacherState = MutableStateFlow(TeacherSessionState())
    val teacherState: StateFlow<TeacherSessionState> = _teacherState.asStateFlow()

    private val _isGeneratingGame = MutableStateFlow(false)
    val isGeneratingGame: StateFlow<Boolean> = _isGeneratingGame.asStateFlow()

    private val _progressReport = MutableStateFlow(ProgressReportState())
    val progressReport: StateFlow<ProgressReportState> = _progressReport.asStateFlow()

    private val _dueWordCount = MutableStateFlow(0)
    val dueWordCount: StateFlow<Int> = _dueWordCount.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    val isSpeaking: StateFlow<Boolean> = voiceManager.isSpeaking
    val isListening: StateFlow<Boolean> = voiceManager.isListening
    val audioLevel: StateFlow<Float> = voiceManager.audioLevel
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript

    private var timerJob: Job? = null
    private var lastPromptTimestampMs: Long = System.currentTimeMillis()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            refreshDueWordCount()
            restoreLessonFromCheckpointIfPresent()
            _isInitialized.value = true
        }
        viewModelScope.launch {
            combine(vocabulary, profile) { words, _ ->
                val now = System.currentTimeMillis()
                words.count { it.reviewDueAt <= now && it.masteryStage != "MASTERED" }
            }.collect { count ->
                _dueWordCount.value = count
            }
        }
    }

    private suspend fun refreshDueWordCount() {
        _dueWordCount.value = repository.getDueVocabulary(50).size
    }

    private suspend fun restoreLessonFromCheckpointIfPresent() {
        val cp = repository.activeCheckpointFlow.first()
        if (cp != null && cp.activityType == "DAILY_LESSON") {
            val stateObj = runCatching { JSONObject(cp.stateJson) }.getOrNull()
            val savedMsgs = repository.getMessagesForLesson(cp.lessonId)
            val restoredTurns = if (savedMsgs.isNotEmpty()) {
                savedMsgs.map { m ->
                    ChatTurn(
                        id = m.id,
                        isTutor = m.isTutor,
                        text = m.text,
                        englishExample = m.englishExample,
                        attachmentType = m.attachmentType,
                        attachmentLabel = m.attachmentLabel,
                        emotion = TutorEmotion.fromWire(m.emotion),
                        timestamp = m.timestamp
                    )
                }
            } else {
                val lastTutorMsg = stateObj?.optString("last_tutor_message").orEmpty()
                val lastEnglish = stateObj?.optString("last_english_prompt").orEmpty()
                if (lastTutorMsg.isNotBlank()) {
                    listOf(
                        ChatTurn(
                            id = UUID.randomUUID().toString(),
                            isTutor = true,
                            text = lastTutorMsg,
                            englishExample = lastEnglish
                        )
                    )
                } else {
                    emptyList()
                }
            }

            val material = cp.activeMaterialId?.let { repository.getStudyMaterialById(it) }
            val preview = material?.let {
                MediaHelper.renderPdfPageBitmap(it.localPath, (it.currentPage - 1).coerceAtLeast(0))
            }

            _teacherState.value = TeacherSessionState(
                lessonId = cp.lessonId,
                topic = cp.activityTitle,
                currentStep = cp.step.coerceIn(1, 6),
                totalSteps = 6,
                plannedDurationMinutes = cp.plannedDurationMinutes.coerceIn(10, 120),
                remainingSeconds = cp.remainingSeconds.coerceAtLeast(0),
                isTimerRunning = false,
                animState = TeacherAnimState.IDLE,
                messages = restoredTurns,
                activeMaterial = material,
                activePdfPreview = preview,
                currentTask = TutorTaskPayload(
                    type = "resumed",
                    objective = stateObj?.optString("objective").orEmpty()
                )
            )
        }
    }

    fun startTimer() {
        if (_teacherState.value.lessonCompleted) return
        if (_teacherState.value.remainingSeconds <= 0) {
            _teacherState.value = _teacherState.value.copy(
                remainingSeconds = _teacherState.value.plannedDurationMinutes * 60
            )
        }
        _teacherState.value = _teacherState.value.copy(isTimerRunning = true)
        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = "TIMER_STATE",
                activityName = "TEACHER_SESSION",
                modality = "timer",
                detailUz = "Taymer ishga tushirildi (${_teacherState.value.plannedDurationMinutes} daq)"
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var tickCounter = 0
            while (_teacherState.value.isTimerRunning && _teacherState.value.remainingSeconds > 0) {
                delay(1000L)
                val stNow = _teacherState.value
                val nextSec = (stNow.remainingSeconds - 1).coerceAtLeast(0)
                val totalElapsedMin = ((stNow.plannedDurationMinutes * 60 - nextSec) / 60).coerceAtLeast(0)
                val deltaMin = (totalElapsedMin - stNow.loggedElapsedMinutes).coerceAtLeast(0)
                if (deltaMin > 0) {
                    repository.addStudyMinutes(deltaMin)
                }
                _teacherState.value = stNow.copy(
                    remainingSeconds = nextSec,
                    loggedElapsedMinutes = stNow.loggedElapsedMinutes + deltaMin
                )
                tickCounter++
                if (tickCounter % 15 == 0 || nextSec == 0) {
                    persistCurrentCheckpoint()
                }
                if (nextSec == 0) {
                    _teacherState.value = _teacherState.value.copy(isTimerRunning = false)
                    onTimerElapsed()
                    break
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _teacherState.value = _teacherState.value.copy(isTimerRunning = false)
        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = "TIMER_STATE",
                activityName = "TEACHER_SESSION",
                modality = "timer",
                detailUz = "Dars vaqtincha to‘xtatildi"
            )
            persistCurrentCheckpoint()
        }
    }

    fun setSessionDurationMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 120)
        viewModelScope.launch {
            preferencesManager.setPreferredSessionMinutes(safeMinutes)
            _teacherState.value = _teacherState.value.copy(
                plannedDurationMinutes = safeMinutes,
                remainingSeconds = safeMinutes * 60,
                loggedElapsedMinutes = 0
            )
            repository.logBehaviorEvent(
                eventType = "TIMER_STATE",
                activityName = "TEACHER_SESSION",
                modality = "timer",
                detailUz = "Dars davomiyligi $safeMinutes daqiqaga sozlandi"
            )
            persistCurrentCheckpoint()
        }
    }

    private suspend fun onTimerElapsed() {
        val st = _teacherState.value
        val summaryMsg = "Belgilangan ${st.plannedDurationMinutes} daqiqalik dars vaqti tugadi! Jarayoningiz aniq shu nuqtada saqlandi — keyingi safar shu joydan davom etamiz."
        val turn = ChatTurn(
            id = UUID.randomUUID().toString(),
            isTutor = true,
            text = summaryMsg,
            emotion = TutorEmotion.PROUD
        )
        persistTurn(st.lessonId, turn)
        val remainingDelta = (st.plannedDurationMinutes - st.loggedElapsedMinutes).coerceAtLeast(0)
        if (remainingDelta > 0) {
            repository.addStudyMinutes(remainingDelta)
        }
        repository.logBehaviorEvent(
            eventType = "TIMER_STATE",
            activityName = "TEACHER_SESSION",
            modality = "timer",
            detailUz = "${st.plannedDurationMinutes} daqiqalik taymer yakunlandi"
        )
        _teacherState.value = st.copy(
            messages = st.messages + turn,
            loggedElapsedMinutes = st.plannedDurationMinutes,
            animState = TeacherAnimState.LESSON_COMPLETED,
            emotion = TutorEmotion.PROUD
        )
        persistCurrentCheckpoint()
    }

    fun completeOnboarding(
        learnerName: String,
        ageGroup: String,
        learningGoal: String,
        dailyGoalMinutes: Int,
        preferredMode: String,
        diagnosticScore: Int,
        diagnosticTotal: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) {
        viewModelScope.launch {
            repository.completeOnboarding(
                learnerName = learnerName,
                ageGroup = ageGroup,
                learningGoal = learningGoal,
                dailyGoalMinutes = dailyGoalMinutes,
                preferredMode = preferredMode,
                diagnosticScore = diagnosticScore,
                diagnosticTotal = diagnosticTotal
            )
            preferencesManager.setReminder(reminderEnabled, reminderHour, reminderMinute)
            ReminderScheduler.scheduleDailyReminder(
                context = getApplication(),
                enabled = reminderEnabled,
                hour = reminderHour,
                minute = reminderMinute,
                langCode = preferences.value.uiLanguage.code
            )
            startOrResumeDailyLesson()
        }
    }

    fun startOrResumeDailyLesson() {
        val current = _teacherState.value
        if (current.lessonId.isNotBlank() && !current.lessonCompleted && current.messages.isNotEmpty()) {
            if (!current.isTimerRunning && current.remainingSeconds > 0) startTimer()
            return
        }

        viewModelScope.launch {
            val existingCp = repository.activeCheckpointFlow.first()
            if (existingCp != null && existingCp.activityType == "DAILY_LESSON" && current.messages.isNotEmpty()) {
                startTimer()
                return@launch
            }
            val lessonId = "lesson_${System.currentTimeMillis()}"
            val lp = learningProfile.value ?: LearningProfileEntity()
            val plannedMins = preferences.value.preferredSessionMinutes
            val topic = when (lp.currentUnit) {
                1 -> "Salomlashish va tanishuv (Unit 1)"
                2 -> "Suv, choy va kafe muloqoti (Unit 2)"
                3 -> "Kundalik reja va vaqt (Unit 3)"
                else -> "Sayohat va yo‘l so‘rash (Unit 4)"
            }
            _teacherState.value = TeacherSessionState(
                lessonId = lessonId,
                topic = topic,
                currentStep = 1,
                totalSteps = 6,
                plannedDurationMinutes = plannedMins,
                remainingSeconds = plannedMins * 60,
                isTimerRunning = true,
                animState = TeacherAnimState.TEACHER_THINKING,
                isLoading = true
            )
            startTimer()
            repository.upsertLessonProgress(
                LessonEntity(
                    lessonId = lessonId,
                    topic = topic,
                    unitNumber = lp.currentUnit,
                    status = "IN_PROGRESS",
                    targetMinutes = plannedMins,
                    completedSteps = 0,
                    totalSteps = 6,
                    startedAt = System.currentTimeMillis()
                )
            )
            sendPromptToTutor(
                userText = "Salom ustoz! Men $plannedMins daqiqalik darsni boshlashga tayyorman.",
                appendUserBubble = false,
                advanceStage = false
            )
        }
    }

    fun attachImageUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = MediaHelper.loadScaledBitmapFromUri(getApplication(), uri)
            if (bmp != null) {
                repository.logBehaviorEvent(
                    eventType = "MEDIA_IMAGE",
                    activityName = "TEACHER_SESSION",
                    modality = "camera",
                    detailUz = "Rasm biriktirildi"
                )
                _teacherState.value = _teacherState.value.copy(
                    pendingBitmap = bmp,
                    pendingAttachmentType = "IMAGE",
                    pendingAttachmentLabel = "Rasm biriktirildi"
                )
            }
        }
    }

    fun analyzeCameraBitmap(bitmap: Bitmap, isAutoScan: Boolean) {
        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = "MEDIA_CAMERA",
                activityName = "TEACHER_SESSION",
                modality = "camera",
                detailUz = if (isAutoScan) "Jonli kamera tahlili" else "Kamera surati"
            )
        }
        _teacherState.value = _teacherState.value.copy(
            pendingBitmap = bitmap,
            pendingAttachmentType = "CAMERA",
            pendingAttachmentLabel = if (isAutoScan) "Jonli kamera kadri" else "Kamera surati"
        )
        val prompt = if (isAutoScan) {
            "Jonli kameradan ko‘rinayotgan narsani yoki daftar/kitobdagi yozuvni qisqa tahlil qiling va xato bo‘lsa ayting."
        } else {
            "Kameradan olingan ushbu rasmni o‘qib, formula, matn yoki xatolarni tushuntirib bering."
        }
        sendLearnerMessage(prompt)
    }

    fun attachPdfUri(uri: Uri) {
        viewModelScope.launch {
            val info = MediaHelper.copyPdfToAppStorage(getApplication(), uri) ?: return@launch
            repository.logBehaviorEvent(
                eventType = "MEDIA_PDF",
                activityName = "TEACHER_SESSION",
                modality = "pdf",
                detailUz = "PDF yuklandi: ${info.title}"
            )
            val material = StudyMaterialEntity(
                materialId = info.materialId,
                title = info.title,
                mimeType = "application/pdf",
                localPath = info.localPath,
                pageCount = info.pageCount,
                currentPage = 1
            )
            repository.upsertStudyMaterial(material)
            val preview = MediaHelper.renderPdfPageBitmap(info.localPath, 0)
            _teacherState.value = _teacherState.value.copy(
                activeMaterial = material,
                activePdfPreview = preview
            )
            persistCurrentCheckpoint()
            sendLearnerMessage("Men «${info.title}» (${info.pageCount} sahifali PDF) faylini yukladim. 1-sahifadan boshlab dars o‘ting.")
        }
    }

    fun changePdfPage(delta: Int) {
        val mat = _teacherState.value.activeMaterial ?: return
        val nextPage = (mat.currentPage + delta).coerceIn(1, mat.pageCount.coerceAtLeast(1))
        if (nextPage == mat.currentPage) return
        viewModelScope.launch {
            repository.updateStudyMaterialPage(mat.materialId, nextPage)
            val updated = mat.copy(currentPage = nextPage)
            val preview = MediaHelper.renderPdfPageBitmap(mat.localPath, nextPage - 1)
            _teacherState.value = _teacherState.value.copy(
                activeMaterial = updated,
                activePdfPreview = preview
            )
            persistCurrentCheckpoint()
        }
    }

    fun clearActiveMaterial() {
        _teacherState.value = _teacherState.value.copy(activeMaterial = null, activePdfPreview = null)
        viewModelScope.launch { persistCurrentCheckpoint() }
    }

    fun clearPendingImage() {
        _teacherState.value = _teacherState.value.copy(
            pendingBitmap = null,
            pendingAttachmentType = "",
            pendingAttachmentLabel = ""
        )
    }

    fun sendLearnerMessage(inputText: String) {
        val st = _teacherState.value
        val trimmed = inputText.trim()
        if ((trimmed.isEmpty() && st.pendingBitmap == null) || st.isLoading) return
        val effectiveText = trimmed.ifEmpty { "Ushbu rasmni tahlil qilib tushuntirib bering." }
        val modality = when {
            st.pendingBitmap != null -> "camera"
            st.activeMaterial != null -> "pdf"
            else -> "text"
        }
        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = "INPUT_TEXT",
                activityName = "TEACHER_SESSION",
                modality = modality,
                detailUz = "Yozma xabar yuborildi"
            )
        }
        voiceManager.stopListening()
        sendPromptToTutor(userText = effectiveText, appendUserBubble = true, advanceStage = true, modality = modality)
    }

    fun startVoiceInput() {
        val state = _teacherState.value
        if (state.isLoading) return
        _teacherState.value = state.copy(
            animState = TeacherAnimState.TEACHER_LISTENING,
            textFallbackNotice = null
        )
        voiceManager.startListening(
            localeTag = preferences.value.voiceLocaleTag,
            onFinalResult = { spoken ->
                viewModelScope.launch {
                    repository.logBehaviorEvent(
                        eventType = "INPUT_VOICE",
                        activityName = "TEACHER_SESSION",
                        modality = "voice",
                        detailUz = "Ovozli javob berdi"
                    )
                }
                _teacherState.value = _teacherState.value.copy(animState = TeacherAnimState.TEACHER_THINKING)
                sendPromptToTutor(userText = spoken, appendUserBubble = true, advanceStage = true, modality = "voice")
            },
            onFallbackToText = { reason ->
                _teacherState.value = _teacherState.value.copy(
                    animState = TeacherAnimState.IDLE,
                    textFallbackNotice = reason
                )
            }
        )
    }

    fun openMysteryChest(chestId: String, bonusXp: Int) {
        viewModelScope.launch {
            repository.openMysteryChest(chestId, bonusXp, 1)
            repository.logBehaviorEvent(
                eventType = "MYSTERY_CHEST_OPENED",
                activityName = chestId,
                modality = "game",
                detailUz = "Sirli sandiq ochildi (+$bonusXp XP)"
            )
        }
    }

    fun generateMiniGameFromAttachment(onRoundsReady: (List<BugHunterItem>, String) -> Unit) {
        val st = _teacherState.value
        if (_isGeneratingGame.value) return
        val mat = st.activeMaterial
        val bmp = st.pendingBitmap ?: st.activePdfPreview
        if (mat == null && bmp == null) return

        viewModelScope.launch {
            _isGeneratingGame.value = true
            _teacherState.value = _teacherState.value.copy(aiError = null)
            val title = mat?.title ?: st.pendingAttachmentLabel.ifBlank { "Yuklangan rasm" }
            val pdfBytes = mat?.let { MediaHelper.readPdfBytesIfWithinLimit(it.localPath) }
            val effectiveBmp = if (pdfBytes == null) bmp else null
            val snapshot = repository.buildLearnerContextSnapshot()
            repository.logBehaviorEvent(
                eventType = "MATERIAL_MINI_GAME_REQUESTED",
                activityName = title,
                modality = if (mat != null) "pdf" else "camera",
                detailUz = "Materialdan mini-o‘yin yaratish boshlandi"
            )
            aiService.generateMiniGameFromMaterial(
                materialTitle = title,
                learnerContext = snapshot,
                imageBitmap = effectiveBmp,
                pdfBytes = pdfBytes
            ).onSuccess { rounds ->
                _isGeneratingGame.value = false
                onRoundsReady(rounds, title)
            }.onFailure { err ->
                _isGeneratingGame.value = false
                _teacherState.value = _teacherState.value.copy(
                    aiError = err.localizedMessage ?: "Materialdan o‘yin yasab bo‘lmadi."
                )
            }
        }
    }

    fun stopVoiceInput() {
        voiceManager.stopListening()
        _teacherState.value = _teacherState.value.copy(animState = TeacherAnimState.IDLE)
    }

    fun toggleVoiceMute() {
        val next = !_teacherState.value.isVoiceMuted
        if (next) voiceManager.stopSpeaking()
        _teacherState.value = _teacherState.value.copy(isVoiceMuted = next)
    }

    fun speakText(text: String, emotion: TutorEmotion = _teacherState.value.emotion) {
        if (_teacherState.value.isVoiceMuted || text.isBlank()) return
        val prefs = preferences.value
        voiceManager.speakEnglish(
            text = text,
            localeTag = prefs.voiceLocaleTag,
            speed = prefs.ttsSpeed,
            pitch = prefs.ttsPitch,
            emotion = emotion,
            persona = prefs.tutorPersona,
            naturalMode = prefs.naturalVoiceMode
        )
    }

    fun testVoiceSample() {
        val prefs = preferences.value
        val sample = when (prefs.voiceLocaleTag) {
            "uz-UZ" -> if (prefs.tutorPersona == TutorPersona.FRIENDLY) {
                "Salom do‘stim! Bugun ingliz tilini birga quvnoq o‘rganamiz!"
            } else {
                "Assalomu alaykum! Bugungi darsimizni intizom bilan boshlaymiz."
            }
            "en-GB" -> if (prefs.tutorPersona == TutorPersona.FRIENDLY) {
                "Hello there! Lovely to practise English with you today."
            } else {
                "Good day. Let us begin today's lesson with focus and precision."
            }
            else -> if (prefs.tutorPersona == TutorPersona.FRIENDLY) {
                "Hey friend! Let's practice English together and have fun!"
            } else {
                "Hello. Please focus carefully as we practice your English grammar."
            }
        }
        voiceManager.speakEnglish(
            text = sample,
            localeTag = prefs.voiceLocaleTag,
            speed = prefs.ttsSpeed,
            pitch = prefs.ttsPitch,
            emotion = if (prefs.tutorPersona == TutorPersona.FRIENDLY) TutorEmotion.HAPPY else TutorEmotion.SERIOUS,
            persona = prefs.tutorPersona,
            naturalMode = prefs.naturalVoiceMode
        )
    }

    fun dismissVoiceFallbackNotice() {
        _teacherState.value = _teacherState.value.copy(textFallbackNotice = null)
    }

    fun finishLessonEarly() {
        timerJob?.cancel()
        viewModelScope.launch {
            val st = _teacherState.value
            val studiedMins = ((st.plannedDurationMinutes * 60 - st.remainingSeconds) / 60).coerceAtLeast(1)
            val remainingDelta = (studiedMins - st.loggedElapsedMinutes).coerceAtLeast(0)
            if (remainingDelta > 0) {
                repository.addStudyMinutes(remainingDelta)
            }
            val summary = "O‘quvchi '${st.topic}' darsining ${st.currentStep}/6 bosqichini ($studiedMins daqiqa) bajardi."
            repository.upsertLessonProgress(
                LessonEntity(
                    lessonId = st.lessonId.ifBlank { "lesson_${System.currentTimeMillis()}" },
                    topic = st.topic,
                    unitNumber = learningProfile.value?.currentUnit ?: 1,
                    status = "COMPLETED",
                    targetMinutes = st.plannedDurationMinutes,
                    completedSteps = st.currentStep,
                    totalSteps = 6,
                    startedAt = System.currentTimeMillis() - 300_000L,
                    completedAt = System.currentTimeMillis(),
                    resultSummaryUz = summary
                )
            )
            repository.saveMemorySummary(summary)
            repository.clearCheckpoint()
            _teacherState.value = st.copy(
                isTimerRunning = false,
                loggedElapsedMinutes = studiedMins,
                animState = TeacherAnimState.LESSON_COMPLETED,
                emotion = TutorEmotion.PROUD,
                lessonCompleted = true
            )
        }
    }

    fun startFreshLesson() {
        timerJob?.cancel()
        _teacherState.value = TeacherSessionState()
        startOrResumeDailyLesson()
    }

    private suspend fun persistTurn(lessonId: String, turn: ChatTurn) {
        if (lessonId.isBlank()) return
        repository.saveConversationMessage(
            ConversationMessageEntity(
                id = turn.id,
                lessonId = lessonId,
                isTutor = turn.isTutor,
                text = turn.text,
                englishExample = turn.englishExample,
                attachmentType = turn.attachmentType,
                attachmentLabel = turn.attachmentLabel,
                emotion = turn.emotion.wireName,
                timestamp = turn.timestamp
            )
        )
    }

    private suspend fun persistCurrentCheckpoint(lastTutorMsg: String = "", lastEnglish: String = "", objective: String = "") {
        val st = _teacherState.value
        if (st.lessonId.isBlank() || st.lessonCompleted) return
        val cpJson = JSONObject().apply {
            put("last_tutor_message", lastTutorMsg.ifBlank { st.messages.lastOrNull { it.isTutor }?.text.orEmpty() })
            put("last_english_prompt", lastEnglish.ifBlank { st.messages.lastOrNull { it.isTutor }?.englishExample.orEmpty() })
            put("objective", objective.ifBlank { st.currentTask?.objective.orEmpty() })
        }.toString()
        repository.saveCheckpoint(
            lessonId = st.lessonId,
            activityType = "DAILY_LESSON",
            activityId = "stage_${st.currentStep}",
            activityTitle = st.topic,
            step = st.currentStep,
            totalSteps = 6,
            plannedDurationMinutes = st.plannedDurationMinutes,
            remainingSeconds = st.remainingSeconds,
            activeMaterialId = st.activeMaterial?.materialId,
            stateJson = cpJson,
            nextAction = "wait_for_answer"
        )
    }

    private fun sendPromptToTutor(
        userText: String,
        appendUserBubble: Boolean,
        advanceStage: Boolean,
        modality: String = "text"
    ) {
        viewModelScope.launch {
            val current = _teacherState.value
            val attachedBmp = current.pendingBitmap
            val attachType = current.pendingAttachmentType
            val attachLabel = current.pendingAttachmentLabel
            val activeMat = current.activeMaterial

            val userTurn = ChatTurn(
                id = UUID.randomUUID().toString(),
                isTutor = false,
                text = userText,
                attachmentType = attachType,
                attachmentLabel = attachLabel
            )
            val updatedMessages = if (appendUserBubble) {
                persistTurn(current.lessonId, userTurn)
                current.messages + userTurn
            } else {
                current.messages
            }

            _teacherState.value = current.copy(
                messages = updatedMessages,
                pendingBitmap = null,
                pendingAttachmentType = "",
                pendingAttachmentLabel = "",
                isLoading = true,
                aiError = null,
                animState = TeacherAnimState.TEACHER_THINKING,
                emotion = TutorEmotion.THINKING
            )

            if (LanguagePolicyGuard.detectDisallowedUserInput(userText)) {
                val refusalTurn = ChatTurn(
                    id = UUID.randomUUID().toString(),
                    isTutor = true,
                    text = LanguagePolicyGuard.REFUSAL_MESSAGE_UZ,
                    englishExample = "Let's speak Uzbek or English!",
                    isCorrect = false,
                    emotion = TutorEmotion.ENCOURAGING
                )
                persistTurn(current.lessonId, refusalTurn)
                _teacherState.value = _teacherState.value.copy(
                    messages = updatedMessages + refusalTurn,
                    isLoading = false,
                    animState = TeacherAnimState.ANSWER_RETRY,
                    emotion = TutorEmotion.ENCOURAGING
                )
                return@launch
            }

            val stageIndex = current.currentStep.coerceIn(1, 6)
            val stageInfo = DAILY_LESSON_STAGES[stageIndex - 1]
            val contextSnapshot = repository.buildLearnerContextSnapshot()
            val recentHistory = updatedMessages.takeLast(6).joinToString("\n") { turn ->
                val who = if (turn.isTutor) "USTOZ" else "O‘QUVCHI"
                "$who: ${turn.text}"
            }

            val pdfBytes = if (activeMat != null) {
                MediaHelper.readPdfBytesIfWithinLimit(activeMat.localPath)
            } else null

            // If PDF is larger than 15MB or no inline bytes, fall back to active PDF page bitmap
            val effectiveBitmap = attachedBmp ?: if (activeMat != null && pdfBytes == null) {
                current.activePdfPreview
            } else null

            val activeMaterialInfo = activeMat?.let {
                "Fayl: ${it.title}, joriy sahifa: ${it.currentPage}/${it.pageCount}"
            }.orEmpty()

            val prefs = preferences.value
            val prompt = TutorPrompts.buildLessonTurnPrompt(
                learnerContext = contextSnapshot,
                persona = prefs.tutorPersona,
                plannedMinutes = current.plannedDurationMinutes,
                remainingMinutes = (current.remainingSeconds / 60).coerceAtLeast(1),
                lessonStage = "${stageInfo.stepIndex}/6 - ${stageInfo.titleUz}",
                stageGoal = stageInfo.goalUz,
                activeMaterialInfo = activeMaterialInfo,
                userInput = userText,
                recentHistory = recentHistory
            )

            val result = aiService.requestStructuredTurn(
                prompt = prompt,
                userInput = userText,
                imageBitmap = effectiveBitmap,
                pdfBytes = pdfBytes
            )
            result.onSuccess { response ->
                repository.recordMemoryFacts(response.memoryUpdates)

                val assessment = response.assessment
                val responseTimeMs = (System.currentTimeMillis() - lastPromptTimestampMs).coerceIn(500L, 120_000L)
                lastPromptTimestampMs = System.currentTimeMillis()
                if (assessment?.isCorrect != null) {
                    repository.logBehaviorEvent(
                        eventType = if (assessment.isCorrect) "ANSWER_CORRECT" else "ANSWER_WRONG",
                        activityName = "TEACHER_STAGE_${stageInfo.stepIndex}",
                        modality = modality,
                        isSuccess = assessment.isCorrect,
                        responseTimeMs = responseTimeMs,
                        detailUz = "Dars bosqichi: ${stageInfo.titleUz}"
                    )
                    val observed = if (assessment.isCorrect) 88 else 45
                    repository.recordSkillEvidence(
                        skillType = assessment.skill,
                        observedScorePercent = observed,
                        evidenceNoteUz = "Dars bosqichi: ${stageInfo.titleUz}"
                    )
                    if (!assessment.isCorrect && assessment.correction.isNotBlank()) {
                        repository.recordStudentError(
                            category = assessment.errorCategory.ifBlank { assessment.skill.name },
                            learnerAnswer = userText,
                            correction = assessment.correction,
                            explanationUz = assessment.explanationUz.ifBlank { response.message }
                        )
                    }
                    val targetWord = response.task?.targetWordEn.orEmpty()
                    if (targetWord.isNotBlank()) {
                        val matchedWord = vocabulary.value.firstOrNull {
                            it.wordEn.equals(targetWord, ignoreCase = true)
                        }
                        if (matchedWord != null) {
                            repository.recordWordPractice(
                                wordId = matchedWord.wordId,
                                isCorrect = assessment.isCorrect,
                                contextType = "conversation"
                            )
                        }
                    }
                }

                val nextStep = if (advanceStage && assessment?.isCorrect != false) {
                    (stageIndex + 1).coerceAtMost(6)
                } else {
                    stageIndex
                }
                val isComplete = nextStep == 6 && stageIndex == 6 && advanceStage && activeMat == null
                val nextAnim = when {
                    isComplete -> TeacherAnimState.LESSON_COMPLETED
                    assessment?.isCorrect == true -> TeacherAnimState.ANSWER_CORRECT
                    assessment?.isCorrect == false -> TeacherAnimState.ANSWER_RETRY
                    else -> TeacherAnimState.TEACHER_SPEAKING
                }

                val tutorTurn = ChatTurn(
                    id = UUID.randomUUID().toString(),
                    isTutor = true,
                    text = response.message,
                    englishExample = response.englishPrompt,
                    feedbackNote = assessment?.explanationUz.orEmpty(),
                    isCorrect = assessment?.isCorrect,
                    emotion = response.emotion
                )
                persistTurn(current.lessonId, tutorTurn)

                if (isComplete) {
                    timerJob?.cancel()
                    val studiedMins = ((current.plannedDurationMinutes * 60 - current.remainingSeconds) / 60).coerceAtLeast(1)
                    val remainingDelta = (studiedMins - current.loggedElapsedMinutes).coerceAtLeast(0)
                    if (remainingDelta > 0) {
                        repository.addStudyMinutes(remainingDelta)
                    }
                    repository.saveMemorySummary("${current.topic} yakunlandi.")
                    repository.clearCheckpoint()
                    repository.upsertLessonProgress(
                        LessonEntity(
                            lessonId = current.lessonId.ifBlank { "lesson_${System.currentTimeMillis()}" },
                            topic = current.topic,
                            unitNumber = learningProfile.value?.currentUnit ?: 1,
                            status = "COMPLETED",
                            targetMinutes = current.plannedDurationMinutes,
                            completedSteps = 6,
                            totalSteps = 6,
                            startedAt = System.currentTimeMillis() - 300_000L,
                            completedAt = System.currentTimeMillis(),
                            resultSummaryUz = "Dars muvaffaqiyatli yakunlandi!"
                        )
                    )
                } else {
                    _teacherState.value = _teacherState.value.copy(currentStep = nextStep)
                    persistCurrentCheckpoint(
                        lastTutorMsg = response.message,
                        lastEnglish = response.englishPrompt,
                        objective = response.task?.objective.orEmpty()
                    )
                }

                _teacherState.value = _teacherState.value.copy(
                    currentStep = nextStep,
                    messages = updatedMessages + tutorTurn,
                    currentTask = response.task,
                    isLoading = false,
                    animState = nextAnim,
                    emotion = response.emotion,
                    lessonCompleted = isComplete
                )

                if (!_teacherState.value.isVoiceMuted) {
                    val toSpeak = response.englishPrompt.ifBlank {
                        if (prefs.naturalVoiceMode) response.message else ""
                    }
                    if (toSpeak.isNotBlank()) {
                        speakText(toSpeak, response.emotion)
                    }
                }
            }.onFailure { err ->
                _teacherState.value = _teacherState.value.copy(
                    isLoading = false,
                    animState = TeacherAnimState.IDLE,
                    emotion = TutorEmotion.CALM,
                    aiError = err.localizedMessage ?: "AI ustoz bilan bog‘lanib bo‘lmadi."
                )
            }
        }
    }

    fun generateAiProgressAnalysis() {
        viewModelScope.launch {
            _progressReport.value = ProgressReportState(isLoading = true)
            val snapshot = repository.buildLearnerContextSnapshot()
            val prompt = TutorPrompts.buildProgressReportPrompt(snapshot)
            aiService.requestStructuredTurn(prompt)
                .onSuccess { res ->
                    _progressReport.value = ProgressReportState(
                        isLoading = false,
                        reportMessage = res.message
                    )
                }
                .onFailure { err ->
                    _progressReport.value = ProgressReportState(
                        isLoading = false,
                        error = err.localizedMessage ?: "Tahlil yaratishda xatolik yuz berdi."
                    )
                }
        }
    }

    fun setUiLanguage(lang: AppLanguage) {
        viewModelScope.launch { preferencesManager.setUiLanguage(lang) }
    }

    fun setTtsSpeed(speed: Float) {
        viewModelScope.launch { preferencesManager.setTtsSpeed(speed) }
    }

    fun setTtsPitch(pitch: Float) {
        viewModelScope.launch { preferencesManager.setTtsPitch(pitch) }
    }

    fun setVoiceLocale(localeTag: String) {
        viewModelScope.launch { preferencesManager.setVoiceLocale(localeTag) }
    }

    fun setNaturalVoiceMode(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNaturalVoiceMode(enabled) }
    }

    fun setTutorPersona(persona: TutorPersona) {
        viewModelScope.launch { preferencesManager.setTutorPersona(persona) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { preferencesManager.setTextScale(scale) }
    }

    fun updateDailyGoal(minutes: Int, optIn120: Boolean) {
        viewModelScope.launch {
            preferencesManager.setExtendedLimitOptIn(optIn120)
            repository.updateDailyGoalMinutes(minutes)
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesManager.setReminder(enabled, hour, minute)
            ReminderScheduler.scheduleDailyReminder(
                context = getApplication(),
                enabled = enabled,
                hour = hour,
                minute = minute,
                langCode = preferences.value.uiLanguage.code
            )
        }
    }

    fun resolveError(errorId: Long) {
        viewModelScope.launch { repository.resolveError(errorId) }
    }

    fun deleteMemoryFact(id: Long) {
        viewModelScope.launch { repository.deleteMemoryFact(id) }
    }

    suspend fun exportDataJson(): String = repository.exportAllDataAsJson()

    fun deleteAllData() {
        timerJob?.cancel()
        viewModelScope.launch {
            ReminderScheduler.scheduleDailyReminder(getApplication(), false, 19, 0, "uz")
            repository.deleteAllUserData()
            _teacherState.value = TeacherSessionState()
            _progressReport.value = ProgressReportState()
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        voiceManager.release()
    }
}
