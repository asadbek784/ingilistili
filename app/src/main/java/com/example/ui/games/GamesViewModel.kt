package com.example.ui.games

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiTutorService
import com.example.ai.TutorPrompts
import com.example.core.model.AdaptiveLearnerProfile
import com.example.core.model.ChatTurn
import com.example.core.model.DifficultyDirective
import com.example.core.model.GameType
import com.example.core.model.LanguagePolicyGuard
import com.example.core.model.MemoryFactCategory
import com.example.core.model.MemoryFactUpdate
import com.example.core.model.SkillType
import com.example.core.model.TutorEmotion
import com.example.data.local.BugHunterItem
import com.example.data.local.CameraMissionItem
import com.example.data.local.GrammarQuestionItem
import com.example.data.local.RoleplayScenarioItem
import com.example.data.local.SeedCurriculum
import com.example.data.local.SentencePuzzleItem
import com.example.data.local.SkillAssessmentEntity
import com.example.data.local.SpeedRushItem
import com.example.data.local.StoryNodeItem
import com.example.data.local.TutorRepository
import com.example.data.local.VocabularyEntity
import com.example.voice.VoiceManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

data class GameSessionUiState(
    val activeGame: GameType? = null,
    val activeMapNodeId: String? = null,
    val customSourceTitle: String? = null,
    val round: Int = 1,
    val totalRounds: Int = 4,
    val correctRounds: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val xpEarned: Int = 0,
    val lastXpGain: Int = 0,
    val roundSecondsLeft: Int = 25,
    val roundTotalSeconds: Int = 25,
    val isFinished: Boolean = false,
    val feedbackIsCorrect: Boolean? = null,
    val feedbackMessageUz: String = "",
    val activeHintUz: String = "",
    val usedHintInRound: Boolean = false,
    val adaptiveDirective: DifficultyDirective = DifficultyDirective.STEADY_PRACTICE,
    // Active Production & Remediation Loop
    val pendingReinforcementEn: String = "",
    val reinforcementPromptUz: String = "",
    val reinforcementCompleted: Boolean = false,
    val reinforcementFeedbackUz: String = "",
    val reinforcementWordId: String? = null,
    val isTargetedRemedial: Boolean = false,
    // Roleplay Quest (Cafe / Airport / Shop / Adventure)
    val selectedScenario: RoleplayScenarioItem = SeedCurriculum.roleplayScenarios.first(),
    val characterEmotion: TutorEmotion = TutorEmotion.HAPPY,
    // Bug Hunter (standard + PDF/Image/Targeted custom rounds)
    val bugHunterPool: List<BugHunterItem> = SeedCurriculum.bugHunterItems,
    val bugItem: BugHunterItem? = null,
    val tappedTokenIndex: Int? = null,
    val bugTokenFound: Boolean = false,
    val selectedBugFix: String? = null,
    // Speed Rush (Combo x1/x2/x3 arena + Spaced Repetition)
    val speedRushPool: List<SpeedRushItem> = SeedCurriculum.speedRushItems,
    val speedRushItem: SpeedRushItem? = null,
    val selectedSpeedOption: String? = null,
    // Camera Mission (Vision quest)
    val cameraMission: CameraMissionItem? = null,
    val cameraEvaluationText: String = "",
    val cameraEnglishExample: String = "",
    // Word Match
    val matchWords: List<VocabularyEntity> = emptyList(),
    val matchOptionsUz: List<String> = emptyList(),
    val selectedWordId: String? = null,
    val matchedWordIds: Set<String> = emptySet(),
    val wrongMatchMeaning: String? = null,
    // Sentence Builder
    val customSentencePool: List<SentencePuzzleItem>? = null,
    val currentPuzzle: SentencePuzzleItem? = null,
    val selectedTokens: List<String> = emptyList(),
    val availableTokens: List<String> = emptyList(),
    // Listen & Choose
    val listenTarget: VocabularyEntity? = null,
    val listenOptions: List<String> = emptyList(),
    val selectedListenOption: String? = null,
    // Memory Cards
    val memoryWord: VocabularyEntity? = null,
    val memoryRevealed: Boolean = false,
    // Story Adventure
    val storyNode: StoryNodeItem? = null,
    val selectedStoryIndex: Int? = null,
    // Grammar Challenge
    val grammarQuestion: GrammarQuestionItem? = null,
    val selectedGrammarIndex: Int? = null,
    // AI Voice / Text Turns
    val aiTurns: List<ChatTurn> = emptyList(),
    val isAiLoading: Boolean = false,
    val aiError: String? = null,
    val roleplayScenario: String = "Kafeda buyurtma berish (Cafe)"
) {
    val earnedStars: Int
        get() {
            val ratio = if (totalRounds > 0) correctRounds.toFloat() / totalRounds else 0f
            return when {
                ratio >= 0.85f -> 3
                ratio >= 0.5f -> 2
                else -> 1
            }
        }

    val comboMultiplier: Int
        get() = when {
            streak >= 3 -> 3
            streak >= 1 -> 2
            else -> 1
        }

    val needsReinforcement: Boolean
        get() = pendingReinforcementEn.isNotBlank() && !reinforcementCompleted
}

class GamesViewModel(
    private val repository: TutorRepository,
    private val aiService: GeminiTutorService,
    private val voiceManager: VoiceManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameSessionUiState())
    val uiState: StateFlow<GameSessionUiState> = _uiState.asStateFlow()

    val isListening: StateFlow<Boolean> = voiceManager.isListening
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val adaptiveProfile: StateFlow<AdaptiveLearnerProfile> = repository.adaptiveProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdaptiveLearnerProfile())

    private var cachedVocab: List<VocabularyEntity> = emptyList()
    private var roundTimerJob: Job? = null
    private var roundStartTimestampMs: Long = System.currentTimeMillis()
    private var lastInputModality: String = "game"

    fun recommendGame(skills: List<SkillAssessmentEntity>): GameType {
        val adaptive = adaptiveProfile.value
        if (adaptive.totalObservedEvents >= 4) {
            if (adaptive.fatigueLevel == com.example.core.model.FatigueLevel.TIRED) {
                return GameType.MEMORY_CARDS
            }
            if (adaptive.preferredModalityEn == "Voice") {
                return GameType.ROLEPLAY_QUEST
            }
            if (adaptive.preferredModalityEn == "Camera & Visual") {
                return GameType.CAMERA_MISSION
            }
        }
        val weakest = skills.minByOrNull { if (it.evidenceCount == 0) -1 else it.scorePercent }
        return when (SkillType.fromWire(weakest?.skillType)) {
            SkillType.VOCABULARY -> GameType.CAMERA_MISSION
            SkillType.WRITING -> GameType.SENTENCE_BUILDER
            SkillType.LISTENING -> GameType.SPEED_RUSH
            SkillType.SPEAKING -> GameType.ROLEPLAY_QUEST
            SkillType.READING -> GameType.STORY_ADVENTURE
            SkillType.GRAMMAR -> GameType.BUG_HUNTER
        }
    }

    fun startGame(gameType: GameType, resumeStep: Int? = null, mapNodeId: String? = null) {
        roundTimerJob?.cancel()
        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = "GAME_SELECTED",
                activityName = gameType.name,
                modality = when (gameType) {
                    GameType.ROLEPLAY_QUEST, GameType.SPEAK_WITH_TEACHER, GameType.REAL_LIFE_SIMULATOR -> "voice"
                    GameType.CAMERA_MISSION -> "camera"
                    else -> "game"
                },
                detailUz = "${gameType.titleEn} o‘yini tanlandi"
            )
            val dueWords = repository.getDueVocabulary(20)
            val allVocab = repository.getAllVocabularyOnce().ifEmpty { SeedCurriculum.initialVocabulary() }
            val dueIds = dueWords.map { it.wordId }.toSet()
            cachedVocab = dueWords + allVocab.filter { it.wordId !in dueIds }
            roundStartTimestampMs = System.currentTimeMillis()
            var restoredCorrect = 0
            var restoredStreak = 0
            var restoredBestStreak = 0
            var restoredXp = 0

            if (resumeStep != null) {
                val cp = repository.activeCheckpointFlow.first()
                if (cp != null && cp.activityType == "GAME" && cp.activityId == gameType.name) {
                    val obj = runCatching { JSONObject(cp.stateJson) }.getOrNull()
                    if (obj != null) {
                        restoredCorrect = obj.optInt("correct_rounds", 0)
                        restoredStreak = obj.optInt("streak", 0)
                        restoredBestStreak = obj.optInt("best_streak", 0)
                        restoredXp = obj.optInt("xp_earned", 0)
                    }
                }
            }

            val startRound = (resumeStep ?: 1).coerceIn(1, 4)

            when (gameType) {
                GameType.ROLEPLAY_QUEST -> setupRoleplayQuest(
                    scenario = SeedCurriculum.roleplayScenarios.first(),
                    round = startRound,
                    correctRounds = restoredCorrect,
                    streak = restoredStreak,
                    bestStreak = restoredBestStreak,
                    xpEarned = restoredXp,
                    mapNodeId = mapNodeId
                )
                GameType.BUG_HUNTER -> setupBugHunter(
                    pool = SeedCurriculum.bugHunterItems,
                    round = startRound,
                    correctRounds = restoredCorrect,
                    streak = restoredStreak,
                    bestStreak = restoredBestStreak,
                    xpEarned = restoredXp,
                    mapNodeId = mapNodeId,
                    customTitle = null
                )
                GameType.SPEED_RUSH -> setupSpeedRush(
                    pool = buildSpacedRepetitionSpeedRushPool(cachedVocab),
                    round = startRound,
                    correctRounds = restoredCorrect,
                    streak = restoredStreak,
                    bestStreak = restoredBestStreak,
                    xpEarned = restoredXp,
                    mapNodeId = mapNodeId
                )
                GameType.CAMERA_MISSION -> setupCameraMission(
                    round = startRound.coerceIn(1, SeedCurriculum.cameraMissions.size),
                    correctRounds = restoredCorrect,
                    streak = restoredStreak,
                    bestStreak = restoredBestStreak,
                    xpEarned = restoredXp,
                    mapNodeId = mapNodeId
                )
                GameType.WORD_MATCH -> setupWordMatch(startRound, restoredCorrect, restoredStreak, restoredBestStreak, restoredXp, mapNodeId)
                GameType.SENTENCE_BUILDER -> setupSentenceBuilder(startRound, restoredCorrect, restoredStreak, restoredBestStreak, restoredXp, mapNodeId)
                GameType.LISTEN_AND_CHOOSE -> setupListenAndChoose(startRound, restoredCorrect, restoredStreak, restoredBestStreak, restoredXp, mapNodeId)
                GameType.MEMORY_CARDS -> setupMemoryCards(startRound, restoredCorrect, restoredStreak, restoredBestStreak, restoredXp, mapNodeId)
                GameType.STORY_ADVENTURE -> setupStoryAdventure(startRound, restoredCorrect, restoredStreak, restoredBestStreak, restoredXp, mapNodeId)
                GameType.GRAMMAR_CHALLENGE -> setupGrammarChallenge(startRound, restoredCorrect, restoredStreak, restoredBestStreak, restoredXp, mapNodeId)
                GameType.SPEAK_WITH_TEACHER, GameType.REAL_LIFE_SIMULATOR -> setupAiVoiceGame(gameType, startRound, restoredCorrect, restoredStreak, restoredBestStreak, restoredXp, mapNodeId)
            }
        }
    }

    fun startCustomBugHunterGame(rounds: List<BugHunterItem>, sourceTitle: String) {
        roundTimerJob?.cancel()
        val safeRounds = rounds.ifEmpty { SeedCurriculum.bugHunterItems.take(3) }
        setupBugHunter(
            pool = safeRounds,
            round = 1,
            correctRounds = 0,
            streak = 0,
            bestStreak = 0,
            xpEarned = 0,
            mapNodeId = null,
            customTitle = sourceTitle
        )
    }

    fun startTargetedRemedialMission() {
        roundTimerJob?.cancel()
        viewModelScope.launch {
            val adaptive = repository.computeAdaptiveProfileOnce()
            val unresolvedErrors = repository.getUnresolvedErrorsOnce()
            val dueWords = repository.getDueVocabulary(20)
            val allVocab = repository.getAllVocabularyOnce().ifEmpty { SeedCurriculum.initialVocabulary() }
            val dueIds = dueWords.map { it.wordId }.toSet()
            cachedVocab = dueWords + allVocab.filter { it.wordId !in dueIds }
            roundStartTimestampMs = System.currentTimeMillis()

            repository.logBehaviorEvent(
                eventType = "TARGETED_MISSION_STARTED",
                activityName = adaptive.targetedGameType.name,
                modality = "game",
                detailUz = adaptive.targetedMissionTitleUz
            )

            when (adaptive.targetedGameType) {
                GameType.BUG_HUNTER -> {
                    val errorDerived = unresolvedErrors
                        .filter { it.category in setOf("BUG_HUNTER", "GRAMMAR") }
                        .mapNotNull { err ->
                            val grammarMatch = SeedCurriculum.grammarQuestions.firstOrNull { g ->
                                g.options.getOrNull(g.correctIndex).equals(err.correction, ignoreCase = true)
                            }
                            if (grammarMatch != null && !err.learnerAnswer.contains(" ")) {
                                val filled = grammarMatch.promptEn.replace("___", err.learnerAnswer)
                                val tokens = filled.split(" ").filter { it.isNotBlank() }
                                val bugIdx = tokens.indexOfFirst { it.equals(err.learnerAnswer, ignoreCase = true) }
                                if (bugIdx >= 0) {
                                    BugHunterItem(
                                        id = "rem_gr_${err.id}",
                                        promptUz = "Oldingi xatoni tuzating (${grammarMatch.ruleTitleUz}):",
                                        tokens = tokens,
                                        bugTokenIndex = bugIdx,
                                        fixOptions = grammarMatch.options,
                                        correctFix = err.correction,
                                        explanationUz = err.explanationUz.ifBlank { grammarMatch.feedbackUz }
                                    )
                                } else null
                            } else {
                                SeedCurriculum.bugHunterItems.firstOrNull {
                                    it.correctFix.equals(err.correction, ignoreCase = true)
                                }
                            }
                        }
                    val pool = (errorDerived + SeedCurriculum.bugHunterItems)
                        .distinctBy { it.correctFix + it.tokens.joinToString(" ") }
                        .take(4)
                    setupBugHunter(
                        pool = pool,
                        round = 1,
                        correctRounds = 0,
                        streak = 0,
                        bestStreak = 0,
                        xpEarned = 0,
                        mapNodeId = null,
                        customTitle = adaptive.targetedMissionTitleUz,
                        isTargetedRemedial = true
                    )
                }

                GameType.SENTENCE_BUILDER -> {
                    val errorPuzzles = unresolvedErrors
                        .filter { it.category == "SENTENCE_ORDER" && it.correction.contains(" ") }
                        .map { err ->
                            val tokens = err.correction.split(" ").filter { it.isNotBlank() }
                            SentencePuzzleItem(
                                id = "rem_sb_${err.id}",
                                promptUz = "Oldingi xatoni to‘g‘ri tartibda tuzing: ${err.explanationUz}",
                                targetSentenceEn = err.correction,
                                shuffledTokens = tokens.shuffled(),
                                hintUz = err.explanationUz
                            )
                        }
                    val dueWordPuzzles = dueWords.take(2).mapNotNull { w ->
                        val clean = w.exampleEn.trim().trimEnd('.', '!', '?')
                        val tokens = clean.split(" ").filter { it.isNotBlank() }
                        if (tokens.size in 3..7) {
                            SentencePuzzleItem(
                                id = "rem_w_${w.wordId}",
                                promptUz = "«${w.wordEn}» (${w.meaningUz}) so‘zini gapda qo‘llang:",
                                targetSentenceEn = clean,
                                shuffledTokens = tokens.shuffled(),
                                hintUz = w.exampleUz
                            )
                        } else null
                    }
                    val pool = (errorPuzzles + dueWordPuzzles + SeedCurriculum.sentencePuzzles)
                        .distinctBy { it.targetSentenceEn }
                        .take(4)
                    setupSentenceBuilder(
                        round = 1,
                        correctRounds = 0,
                        streak = 0,
                        bestStreak = 0,
                        xpEarned = 0,
                        mapNodeId = null,
                        customPool = pool,
                        isTargetedRemedial = true,
                        customTitle = adaptive.targetedMissionTitleUz
                    )
                }

                GameType.SPEED_RUSH -> {
                    setupSpeedRush(
                        pool = buildSpacedRepetitionSpeedRushPool(cachedVocab),
                        round = 1,
                        correctRounds = 0,
                        streak = 0,
                        bestStreak = 0,
                        xpEarned = 0,
                        mapNodeId = null,
                        isTargetedRemedial = true,
                        customTitle = adaptive.targetedMissionTitleUz
                    )
                }

                GameType.ROLEPLAY_QUEST -> {
                    val speakingErr = unresolvedErrors.firstOrNull { it.category == "SPEAKING" }
                    val scenario = SeedCurriculum.roleplayScenarios.first()
                    val customScenario = if (speakingErr != null) {
                        scenario.copy(
                            openingTutorUz = "Zaif joyingiz ustida ishlaymiz! Avvalgi ibora: «${speakingErr.correction}». ${scenario.openingTutorUz}",
                            quickPhrases = (listOf(
                                com.example.data.local.QuickPhraseOption(
                                    phraseEn = speakingErr.correction,
                                    hintUz = "Oldingi xatoni to‘g‘ri shaklda qo‘llash"
                                )
                            ) + scenario.quickPhrases).take(4)
                        )
                    } else scenario
                    setupRoleplayQuest(
                        scenario = customScenario,
                        round = 1,
                        correctRounds = 0,
                        streak = 0,
                        bestStreak = 0,
                        xpEarned = 0,
                        mapNodeId = null,
                        isTargetedRemedial = true,
                        customTitle = adaptive.targetedMissionTitleUz
                    )
                }

                else -> {
                    setupListenAndChoose(
                        round = 1,
                        correctRounds = 0,
                        streak = 0,
                        bestStreak = 0,
                        xpEarned = 0,
                        mapNodeId = null,
                        isTargetedRemedial = true,
                        customTitle = adaptive.targetedMissionTitleUz
                    )
                }
            }
        }
    }

    private fun startRoundTimer(seconds: Int = 25) {
        roundTimerJob?.cancel()
        roundStartTimestampMs = System.currentTimeMillis()
        val directive = adaptiveProfile.value.difficultyDirective
        val adaptedSeconds = when (directive) {
            DifficultyDirective.SIMPLIFY_AND_SUPPORT -> seconds + 10
            DifficultyDirective.CHALLENGE_UP -> (seconds - 3).coerceAtLeast(10)
            DifficultyDirective.STEADY_PRACTICE -> seconds
        }
        _uiState.value = _uiState.value.copy(
            roundSecondsLeft = adaptedSeconds,
            roundTotalSeconds = adaptedSeconds,
            adaptiveDirective = directive,
            activeHintUz = "",
            usedHintInRound = false
        )
        roundTimerJob = viewModelScope.launch {
            while (_uiState.value.roundSecondsLeft > 0 &&
                _uiState.value.feedbackIsCorrect == null &&
                !_uiState.value.isFinished
            ) {
                delay(1000L)
                val st = _uiState.value
                if (st.feedbackIsCorrect == null && !st.isFinished && st.roundSecondsLeft > 0) {
                    _uiState.value = st.copy(roundSecondsLeft = st.roundSecondsLeft - 1)
                }
            }
        }
    }

    fun requestHintForCurrentRound() {
        val st = _uiState.value
        val game = st.activeGame ?: return
        val hintText = when (game) {
            GameType.BUG_HUNTER -> {
                val item = st.bugItem
                if (item != null) {
                    val wrongWord = item.tokens.getOrNull(item.bugTokenIndex).orEmpty()
                    "Maslahat: «$wrongWord» so‘ziga e’tibor bering! ${item.explanationUz}"
                } else ""
            }
            GameType.SPEED_RUSH -> {
                val item = st.speedRushItem
                if (item != null) "Maslahat: «${item.audioPromptEn}» gapidagi ma’noni o‘ylang." else ""
            }
            GameType.SENTENCE_BUILDER -> st.currentPuzzle?.hintUz.orEmpty()
            GameType.GRAMMAR_CHALLENGE -> st.grammarQuestion?.explanationUz.orEmpty()
            GameType.ROLEPLAY_QUEST -> "Maslahat: Pastdagi tezkor ibora kartochkalaridan birini bosing!"
            GameType.CAMERA_MISSION -> st.cameraMission?.hintUz.orEmpty()
            GameType.WORD_MATCH -> "Maslahat: Inglizcha so‘zni bosib talaffuzini tinglang."
            GameType.LISTEN_AND_CHOOSE -> "Maslahat: «Gap ichida eshitish» tugmasi ma’noni ochib beradi."
            GameType.MEMORY_CARDS -> st.memoryWord?.exampleUz.orEmpty()
            GameType.STORY_ADVENTURE -> st.storyNode?.explanationUz.orEmpty()
            else -> "Inglizcha qisqa gap bilan javob berib ko‘ring!"
        }
        if (hintText.isBlank()) return
        _uiState.value = st.copy(activeHintUz = hintText, usedHintInRound = true)
        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = "HINT_USED",
                activityName = game.name,
                modality = "game",
                usedHint = true,
                detailUz = "Maslahat tugmasidan foydalandi"
            )
        }
    }

    private fun recordRoundTelemetry(game: GameType, isSuccess: Boolean, modality: String = "game", detail: String = "") {
        val elapsedMs = (System.currentTimeMillis() - roundStartTimestampMs).coerceIn(300L, 120_000L)
        val usedHint = _uiState.value.usedHintInRound
        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = if (isSuccess) "ANSWER_CORRECT" else "ANSWER_WRONG",
                activityName = game.name,
                modality = modality,
                isSuccess = isSuccess,
                responseTimeMs = elapsedMs,
                usedHint = usedHint,
                detailUz = detail
            )
        }
    }

    private suspend fun speakWithUserPrefs(text: String, emotion: TutorEmotion = TutorEmotion.CALM) {
        if (text.isBlank()) return
        val prefs = repository.preferencesFlow.first()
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

    private fun computeXpGain(isCorrect: Boolean, currentStreak: Int, secondsLeft: Int): Int {
        if (!isCorrect) return 2
        val base = 10
        val comboBonus = (currentStreak * 4).coerceAtMost(20)
        val speedBonus = if (secondsLeft > 8) 5 else 0
        val challengeBonus = if (_uiState.value.adaptiveDirective == DifficultyDirective.CHALLENGE_UP) 5 else 0
        return base + comboBonus + speedBonus + challengeBonus
    }

    // 1. AI ROLEPLAY QUEST (Cafe / Airport / Shop / Adventure)
    fun switchRoleplayScenario(scenario: RoleplayScenarioItem) {
        roundTimerJob?.cancel()
        setupRoleplayQuest(
            scenario = scenario,
            round = 1,
            correctRounds = 0,
            streak = 0,
            bestStreak = 0,
            xpEarned = _uiState.value.xpEarned,
            mapNodeId = _uiState.value.activeMapNodeId
        )
    }

    private fun setupRoleplayQuest(
        scenario: RoleplayScenarioItem,
        round: Int,
        correctRounds: Int,
        streak: Int,
        bestStreak: Int,
        xpEarned: Int,
        mapNodeId: String?,
        isTargetedRemedial: Boolean = false,
        customTitle: String? = null
    ) {
        val starter = ChatTurn(
            id = UUID.randomUUID().toString(),
            isTutor = true,
            text = "${scenario.characterName}: ${scenario.openingTutorUz}",
            englishExample = scenario.openingEnglishEn,
            emotion = TutorEmotion.HAPPY
        )
        _uiState.value = GameSessionUiState(
            activeGame = GameType.ROLEPLAY_QUEST,
            activeMapNodeId = mapNodeId,
            customSourceTitle = customTitle,
            isTargetedRemedial = isTargetedRemedial,
            round = round,
            totalRounds = 4,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            selectedScenario = scenario,
            characterEmotion = TutorEmotion.HAPPY,
            roleplayScenario = "${scenario.titleUz} (${scenario.titleEn})",
            aiTurns = listOf(starter)
        )
        roundStartTimestampMs = System.currentTimeMillis()
        viewModelScope.launch { speakWithUserPrefs(scenario.openingEnglishEn, TutorEmotion.HAPPY) }
    }

    // 2. BUG HUNTER (Tap buggy word -> choose fix)
    private fun setupBugHunter(
        pool: List<BugHunterItem>,
        round: Int,
        correctRounds: Int,
        streak: Int,
        bestStreak: Int,
        xpEarned: Int,
        mapNodeId: String?,
        customTitle: String?,
        isTargetedRemedial: Boolean = false
    ) {
        val total = pool.size.coerceIn(3, 5)
        val item = pool[(round - 1) % pool.size]
        _uiState.value = GameSessionUiState(
            activeGame = GameType.BUG_HUNTER,
            activeMapNodeId = mapNodeId,
            customSourceTitle = customTitle,
            isTargetedRemedial = isTargetedRemedial,
            round = round.coerceIn(1, total),
            totalRounds = total,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            bugHunterPool = pool,
            bugItem = item
        )
        startRoundTimer(30)
    }

    fun tapBugHunterToken(index: Int) {
        val st = _uiState.value
        val item = st.bugItem ?: return
        if (st.feedbackIsCorrect != null || st.bugTokenFound) return
        val isBug = index == item.bugTokenIndex
        if (isBug) {
            _uiState.value = st.copy(
                tappedTokenIndex = index,
                bugTokenFound = true
            )
            viewModelScope.launch { speakWithUserPrefs(item.tokens.joinToString(" ")) }
        } else {
            _uiState.value = st.copy(
                tappedTokenIndex = index,
                bugTokenFound = false
            )
        }
    }

    fun selectBugHunterFix(fixWord: String) {
        val st = _uiState.value
        val item = st.bugItem ?: return
        if (st.feedbackIsCorrect != null) return
        roundTimerJob?.cancel()
        val isCorrect = fixWord.equals(item.correctFix, ignoreCase = true)
        recordRoundTelemetry(GameType.BUG_HUNTER, isCorrect, "game", "BugHunter fix=$fixWord")
        viewModelScope.launch {
            repository.recordSkillEvidence(SkillType.GRAMMAR, if (isCorrect) 92 else 45, "Bug Hunter: ${item.correctFix}")
            if (!isCorrect) {
                repository.recordStudentError(
                    category = "BUG_HUNTER",
                    learnerAnswer = fixWord,
                    correction = item.correctFix,
                    explanationUz = item.explanationUz
                )
            }
            val nextStreak = if (isCorrect) st.streak + 1 else 0
            val nextBest = maxOf(st.bestStreak, nextStreak)
            val xpGain = computeXpGain(isCorrect, nextStreak, st.roundSecondsLeft)
            repository.awardAdventureXp(xpGain)
            val nextCorrect = if (isCorrect) st.correctRounds + 1 else st.correctRounds
            saveGameCheckpoint(
                game = GameType.BUG_HUNTER,
                step = st.round,
                total = st.totalRounds,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain
            )
            val fixedSentence = item.tokens.mapIndexed { idx, w ->
                if (idx == item.bugTokenIndex) item.correctFix else w
            }.joinToString(" ")
            val matchedWord = cachedVocab.firstOrNull { fixedSentence.contains(it.wordEn, ignoreCase = true) }
            _uiState.value = st.copy(
                selectedBugFix = fixWord,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain,
                lastXpGain = xpGain,
                feedbackIsCorrect = isCorrect,
                feedbackMessageUz = if (isCorrect) {
                    "Ovlandi! To‘liq gap: «$fixedSentence». ${item.explanationUz}"
                } else {
                    "To‘g‘ri tuzatish «${item.correctFix}» edi. ${item.explanationUz}"
                },
                pendingReinforcementEn = if (!isCorrect) fixedSentence else "",
                reinforcementPromptUz = if (!isCorrect) {
                    "Qoidani mustahkamlash uchun to‘g‘ri gapni yozing yoki ovozda ayting:"
                } else "",
                reinforcementCompleted = false,
                reinforcementFeedbackUz = "",
                reinforcementWordId = matchedWord?.wordId
            )
            if (isCorrect) speakWithUserPrefs(fixedSentence, TutorEmotion.HAPPY)
        }
    }

    // 3. SPEED RUSH (Combo x1/x2/x3 Arena + Spaced Repetition)
    private fun buildSpacedRepetitionSpeedRushPool(vocab: List<VocabularyEntity>): List<SpeedRushItem> {
        val all = if (vocab.size >= 4) vocab else SeedCurriculum.initialVocabulary()
        val now = System.currentTimeMillis()
        val prioritized = all.sortedWith(
            compareByDescending<VocabularyEntity> { it.reviewDueAt <= now || it.attemptCount > it.correctCount }
                .thenBy { it.reviewDueAt }
        )
        val dynamicItems = prioritized.take(4).map { word ->
            val distractors = all.filter { it.wordId != word.wordId && it.meaningUz != word.meaningUz }
                .map { it.meaningUz }
                .distinct()
                .shuffled()
                .take(3)
            val fallbackMeanings = SeedCurriculum.speedRushItems
                .map { it.correctMeaningUz }
                .filter { it != word.meaningUz && it !in distractors }
            val options = (listOf(word.meaningUz) + distractors + fallbackMeanings).distinct().take(4).shuffled()
            SpeedRushItem(
                id = "sr_due_${word.wordId}",
                wordEn = word.wordEn,
                audioPromptEn = word.exampleEn.ifBlank { word.wordEn },
                correctMeaningUz = word.meaningUz,
                optionsUz = options
            )
        }
        val existingWords = dynamicItems.map { it.wordEn.lowercase() }.toSet()
        return (dynamicItems + SeedCurriculum.speedRushItems.filter { it.wordEn.lowercase() !in existingWords })
            .take(5)
            .ifEmpty { SeedCurriculum.speedRushItems }
    }

    private fun setupSpeedRush(
        pool: List<SpeedRushItem> = SeedCurriculum.speedRushItems,
        round: Int,
        correctRounds: Int,
        streak: Int,
        bestStreak: Int,
        xpEarned: Int,
        mapNodeId: String?,
        isTargetedRemedial: Boolean = false,
        customTitle: String? = null
    ) {
        val safePool = pool.ifEmpty { SeedCurriculum.speedRushItems }
        val total = safePool.size.coerceIn(3, 5)
        val item = safePool[(round - 1) % safePool.size]
        _uiState.value = GameSessionUiState(
            activeGame = GameType.SPEED_RUSH,
            activeMapNodeId = mapNodeId,
            customSourceTitle = customTitle,
            isTargetedRemedial = isTargetedRemedial,
            round = round.coerceIn(1, total),
            totalRounds = total,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            speedRushPool = safePool,
            speedRushItem = item
        )
        startRoundTimer(15)
        viewModelScope.launch { speakWithUserPrefs(item.wordEn) }
    }

    fun submitSpeedRushOption(meaningUz: String) {
        val st = _uiState.value
        val item = st.speedRushItem ?: return
        if (st.feedbackIsCorrect != null) return
        roundTimerJob?.cancel()
        val isCorrect = meaningUz == item.correctMeaningUz
        recordRoundTelemetry(GameType.SPEED_RUSH, isCorrect, "game", "SpeedRush word=${item.wordEn}")
        viewModelScope.launch {
            repository.recordSkillEvidence(SkillType.LISTENING, if (isCorrect) 90 else 48, "Speed Rush: ${item.wordEn}")
            val matchedWord = cachedVocab.firstOrNull { it.wordEn.equals(item.wordEn, ignoreCase = true) }
            if (matchedWord != null) {
                repository.recordWordPractice(matchedWord.wordId, isCorrect, "recall")
            }
            val nextStreak = if (isCorrect) st.streak + 1 else 0
            val nextBest = maxOf(st.bestStreak, nextStreak)
            val multiplier = when {
                nextStreak >= 3 -> 3
                nextStreak >= 2 -> 2
                else -> 1
            }
            val rawGain = computeXpGain(isCorrect, nextStreak, st.roundSecondsLeft)
            val xpGain = if (isCorrect) rawGain + (multiplier - 1) * 5 else 2
            repository.awardAdventureXp(xpGain)
            val nextCorrect = if (isCorrect) st.correctRounds + 1 else st.correctRounds
            saveGameCheckpoint(
                game = GameType.SPEED_RUSH,
                step = st.round,
                total = st.totalRounds,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain
            )
            _uiState.value = st.copy(
                selectedSpeedOption = meaningUz,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain,
                lastXpGain = xpGain,
                feedbackIsCorrect = isCorrect,
                feedbackMessageUz = if (isCorrect) {
                    "Chaqmoqdek! (${multiplier}x kombo) «${item.wordEn}» = «${item.correctMeaningUz}»."
                } else {
                    "«${item.wordEn}» — «${item.correctMeaningUz}» edi. Misol: ${item.audioPromptEn}"
                },
                pendingReinforcementEn = if (!isCorrect) item.audioPromptEn else "",
                reinforcementPromptUz = if (!isCorrect) {
                    "«${item.wordEn}» (${item.correctMeaningUz}) so‘zini eslab qolish uchun misol gapni yozing yoki ayting:"
                } else "",
                reinforcementCompleted = false,
                reinforcementFeedbackUz = "",
                reinforcementWordId = matchedWord?.wordId
            )
        }
    }

    // 4. CAMERA MISSION (Gemini Vision quest)
    private fun setupCameraMission(
        round: Int,
        correctRounds: Int,
        streak: Int,
        bestStreak: Int,
        xpEarned: Int,
        mapNodeId: String?
    ) {
        val missions = SeedCurriculum.cameraMissions
        val mission = missions[(round - 1) % missions.size]
        _uiState.value = GameSessionUiState(
            activeGame = GameType.CAMERA_MISSION,
            activeMapNodeId = mapNodeId,
            round = round.coerceIn(1, missions.size),
            totalRounds = missions.size,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            cameraMission = mission
        )
        roundStartTimestampMs = System.currentTimeMillis()
    }

    fun evaluateCameraMissionBitmap(bitmap: Bitmap) {
        val st = _uiState.value
        val mission = st.cameraMission ?: return
        if (st.isAiLoading) return
        _uiState.value = st.copy(isAiLoading = true, aiError = null)
        viewModelScope.launch {
            val snapshot = repository.buildLearnerContextSnapshot()
            val prompt = TutorPrompts.buildCameraMissionPrompt(
                questTitleUz = mission.titleUz,
                missionPromptUz = mission.missionPromptUz,
                targetConceptEn = mission.targetConceptEn,
                learnerContext = snapshot
            )
            aiService.requestStructuredTurn(
                prompt = prompt,
                userInput = mission.titleUz,
                imageBitmap = bitmap
            ).onSuccess { res ->
                repository.recordMemoryFacts(res.memoryUpdates)
                val isOk = res.assessment?.isCorrect ?: true
                recordRoundTelemetry(GameType.CAMERA_MISSION, isOk, "camera", "Kamera Missiyasi: ${mission.titleUz}")
                repository.recordSkillEvidence(
                    SkillType.VOCABULARY,
                    if (isOk) 92 else 55,
                    "Kamera Missiyasi: ${mission.titleUz}"
                )
                val nextStreak = if (isOk) st.streak + 1 else 0
                val nextBest = maxOf(st.bestStreak, nextStreak)
                val xpGain = if (isOk) 20 + nextStreak * 5 else 5
                repository.awardAdventureXp(xpGain)
                val nextCorrect = if (isOk) st.correctRounds + 1 else st.correctRounds
                _uiState.value = _uiState.value.copy(
                    isAiLoading = false,
                    correctRounds = nextCorrect,
                    streak = nextStreak,
                    bestStreak = nextBest,
                    xpEarned = st.xpEarned + xpGain,
                    lastXpGain = xpGain,
                    cameraEvaluationText = res.message,
                    cameraEnglishExample = res.englishPrompt,
                    feedbackIsCorrect = isOk,
                    feedbackMessageUz = res.message
                )
                if (res.englishPrompt.isNotBlank()) {
                    speakWithUserPrefs(res.englishPrompt, res.emotion)
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isAiLoading = false,
                    aiError = err.localizedMessage ?: "Rasmni tahlil qilib bo‘lmadi."
                )
            }
        }
    }

    // CLASSIC GAMES (Preserved & XP-synced)
    private fun setupWordMatch(
        round: Int,
        correctRounds: Int = _uiState.value.correctRounds,
        streak: Int = _uiState.value.streak,
        bestStreak: Int = _uiState.value.bestStreak,
        xpEarned: Int = _uiState.value.xpEarned,
        mapNodeId: String? = _uiState.value.activeMapNodeId
    ) {
        val slice = cachedVocab.shuffled().take(4)
        _uiState.value = GameSessionUiState(
            activeGame = GameType.WORD_MATCH,
            activeMapNodeId = mapNodeId,
            round = round.coerceIn(1, 3),
            totalRounds = 3,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            matchWords = slice,
            matchOptionsUz = slice.map { it.meaningUz }.shuffled()
        )
        startRoundTimer(30)
    }

    fun selectMatchWord(wordId: String) {
        _uiState.value = _uiState.value.copy(
            selectedWordId = wordId,
            wrongMatchMeaning = null,
            feedbackIsCorrect = null,
            feedbackMessageUz = ""
        )
    }

    fun selectMatchMeaning(meaningUz: String) {
        val st = _uiState.value
        val selectedId = st.selectedWordId ?: return
        val word = st.matchWords.firstOrNull { it.wordId == selectedId } ?: return
        val isCorrect = word.meaningUz == meaningUz
        recordRoundTelemetry(GameType.WORD_MATCH, isCorrect, "game", "WordMatch: ${word.wordEn}")

        viewModelScope.launch {
            repository.recordWordPractice(word.wordId, isCorrect, "match")
            if (isCorrect) {
                val nextStreak = st.streak + 1
                val nextBest = maxOf(st.bestStreak, nextStreak)
                val xpGain = computeXpGain(true, nextStreak, st.roundSecondsLeft)
                repository.awardAdventureXp(xpGain)
                val updatedMatched = st.matchedWordIds + word.wordId
                val allDone = updatedMatched.size >= st.matchWords.size
                if (allDone) {
                    roundTimerJob?.cancel()
                    repository.recordSkillEvidence(SkillType.VOCABULARY, 88, "Word Match raundi ${st.round}")
                    saveGameCheckpoint(
                        game = GameType.WORD_MATCH,
                        step = st.round,
                        total = st.totalRounds,
                        correctRounds = st.correctRounds + 1,
                        streak = nextStreak,
                        bestStreak = nextBest,
                        xpEarned = st.xpEarned + xpGain
                    )
                }
                _uiState.value = st.copy(
                    matchedWordIds = updatedMatched,
                    selectedWordId = null,
                    wrongMatchMeaning = null,
                    streak = nextStreak,
                    bestStreak = nextBest,
                    xpEarned = st.xpEarned + xpGain,
                    lastXpGain = xpGain,
                    correctRounds = if (allDone) st.correctRounds + 1 else st.correctRounds,
                    feedbackIsCorrect = true,
                    feedbackMessageUz = "To‘g‘ri! «${word.wordEn}» — «${word.meaningUz}». Misol: ${word.exampleEn}"
                )
            } else {
                _uiState.value = st.copy(
                    selectedWordId = null,
                    wrongMatchMeaning = meaningUz,
                    streak = 0,
                    lastXpGain = 0,
                    feedbackIsCorrect = false,
                    feedbackMessageUz = "«${word.wordEn}» bu emas — yana bir bor urinib ko‘ring!"
                )
            }
        }
    }

    private fun setupSentenceBuilder(
        round: Int,
        correctRounds: Int = _uiState.value.correctRounds,
        streak: Int = _uiState.value.streak,
        bestStreak: Int = _uiState.value.bestStreak,
        xpEarned: Int = _uiState.value.xpEarned,
        mapNodeId: String? = _uiState.value.activeMapNodeId,
        customPool: List<SentencePuzzleItem>? = null,
        isTargetedRemedial: Boolean = false,
        customTitle: String? = null
    ) {
        val pool = customPool?.takeIf { it.isNotEmpty() } ?: SeedCurriculum.sentencePuzzles
        val total = pool.size.coerceIn(3, 4)
        val puzzle = pool[(round - 1) % pool.size]
        _uiState.value = GameSessionUiState(
            activeGame = GameType.SENTENCE_BUILDER,
            activeMapNodeId = mapNodeId,
            customSourceTitle = customTitle,
            isTargetedRemedial = isTargetedRemedial,
            round = round.coerceIn(1, total),
            totalRounds = total,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            customSentencePool = customPool,
            currentPuzzle = puzzle,
            availableTokens = puzzle.shuffledTokens.shuffled(),
            selectedTokens = emptyList()
        )
        startRoundTimer(30)
    }

    fun toggleSentenceToken(token: String, fromSelected: Boolean) {
        val st = _uiState.value
        if (st.feedbackIsCorrect != null) return
        if (fromSelected) {
            val nextSelected = st.selectedTokens.toMutableList().apply { remove(token) }
            val nextAvail = st.availableTokens + token
            _uiState.value = st.copy(selectedTokens = nextSelected, availableTokens = nextAvail)
        } else {
            val nextAvail = st.availableTokens.toMutableList().apply { remove(token) }
            val nextSelected = st.selectedTokens + token
            _uiState.value = st.copy(selectedTokens = nextSelected, availableTokens = nextAvail)
        }
    }

    fun checkSentenceBuilder() {
        val st = _uiState.value
        val puzzle = st.currentPuzzle ?: return
        roundTimerJob?.cancel()
        val built = st.selectedTokens.joinToString(" ").trim()
        val isCorrect = built.equals(puzzle.targetSentenceEn, ignoreCase = true)
        recordRoundTelemetry(GameType.SENTENCE_BUILDER, isCorrect, "game", "SentenceBuilder: $built")

        viewModelScope.launch {
            repository.recordSkillEvidence(
                SkillType.WRITING,
                if (isCorrect) 90 else 45,
                "Sentence Builder: $built"
            )
            cachedVocab.filter { puzzle.targetSentenceEn.contains(it.wordEn, ignoreCase = true) }
                .forEach { repository.recordWordPractice(it.wordId, isCorrect, "sentence") }

            if (!isCorrect) {
                repository.recordStudentError(
                    category = "SENTENCE_ORDER",
                    learnerAnswer = built,
                    correction = puzzle.targetSentenceEn,
                    explanationUz = puzzle.hintUz
                )
            }
            val nextStreak = if (isCorrect) st.streak + 1 else 0
            val nextBest = maxOf(st.bestStreak, nextStreak)
            val xpGain = computeXpGain(isCorrect, nextStreak, st.roundSecondsLeft)
            repository.awardAdventureXp(xpGain)
            val nextCorrect = if (isCorrect) st.correctRounds + 1 else st.correctRounds
            saveGameCheckpoint(
                game = GameType.SENTENCE_BUILDER,
                step = st.round,
                total = st.totalRounds,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain
            )
            val matchedWord = cachedVocab.firstOrNull { puzzle.targetSentenceEn.contains(it.wordEn, ignoreCase = true) }
            _uiState.value = st.copy(
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain,
                lastXpGain = xpGain,
                feedbackIsCorrect = isCorrect,
                feedbackMessageUz = if (isCorrect) {
                    "Ajoyib! To‘liq gap: «${puzzle.targetSentenceEn}»"
                } else {
                    "Yaxshi urinish! To‘g‘ri tartib: «${puzzle.targetSentenceEn}». ${puzzle.hintUz}"
                },
                pendingReinforcementEn = if (!isCorrect) puzzle.targetSentenceEn else "",
                reinforcementPromptUz = if (!isCorrect) {
                    "To‘g‘ri so‘z tartibini o‘zingiz yozing yoki ovozda ayting:"
                } else "",
                reinforcementCompleted = false,
                reinforcementFeedbackUz = "",
                reinforcementWordId = matchedWord?.wordId
            )
            if (isCorrect) speakWithUserPrefs(puzzle.targetSentenceEn, TutorEmotion.HAPPY)
        }
    }

    private fun setupListenAndChoose(
        round: Int,
        correctRounds: Int = _uiState.value.correctRounds,
        streak: Int = _uiState.value.streak,
        bestStreak: Int = _uiState.value.bestStreak,
        xpEarned: Int = _uiState.value.xpEarned,
        mapNodeId: String? = _uiState.value.activeMapNodeId,
        isTargetedRemedial: Boolean = false,
        customTitle: String? = null
    ) {
        val source = if (cachedVocab.size >= 4) cachedVocab else SeedCurriculum.initialVocabulary()
        val target = source[(round - 1) % source.size]
        val distractors = source.filter { it.wordId != target.wordId }
            .map { it.meaningUz }
            .distinct()
            .filter { it != target.meaningUz }
            .shuffled()
            .take(3)
        val options = (listOf(target.meaningUz) + distractors).shuffled()
        _uiState.value = GameSessionUiState(
            activeGame = GameType.LISTEN_AND_CHOOSE,
            activeMapNodeId = mapNodeId,
            customSourceTitle = customTitle,
            isTargetedRemedial = isTargetedRemedial,
            round = round,
            totalRounds = 4,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            listenTarget = target,
            listenOptions = options
        )
        startRoundTimer(25)
        viewModelScope.launch { speakWithUserPrefs(target.wordEn) }
    }

    fun replayListenAudio() {
        val word = _uiState.value.listenTarget ?: return
        viewModelScope.launch { speakWithUserPrefs(word.exampleEn) }
    }

    fun submitListenChoice(meaningUz: String) {
        val st = _uiState.value
        val target = st.listenTarget ?: return
        if (st.feedbackIsCorrect != null) return
        roundTimerJob?.cancel()
        val isCorrect = meaningUz == target.meaningUz
        recordRoundTelemetry(GameType.LISTEN_AND_CHOOSE, isCorrect, "game", "ListenChoose: ${target.wordEn}")

        viewModelScope.launch {
            repository.recordSkillEvidence(SkillType.LISTENING, if (isCorrect) 90 else 45, "Listen & Choose: ${target.wordEn}")
            repository.recordWordPractice(target.wordId, isCorrect, "recall")
            val nextStreak = if (isCorrect) st.streak + 1 else 0
            val nextBest = maxOf(st.bestStreak, nextStreak)
            val xpGain = computeXpGain(isCorrect, nextStreak, st.roundSecondsLeft)
            repository.awardAdventureXp(xpGain)
            val nextCorrect = if (isCorrect) st.correctRounds + 1 else st.correctRounds
            saveGameCheckpoint(
                game = GameType.LISTEN_AND_CHOOSE,
                step = st.round,
                total = st.totalRounds,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain
            )
            _uiState.value = st.copy(
                selectedListenOption = meaningUz,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain,
                lastXpGain = xpGain,
                feedbackIsCorrect = isCorrect,
                feedbackMessageUz = if (isCorrect) {
                    "Barakalla! «${target.wordEn}» — «${target.meaningUz}»."
                } else {
                    "Bu «${target.wordEn}» (${target.meaningUz}) edi. Misol: ${target.exampleEn}"
                },
                pendingReinforcementEn = if (!isCorrect) target.exampleEn else "",
                reinforcementPromptUz = if (!isCorrect) {
                    "«${target.wordEn}» (${target.meaningUz}) so‘zini misol gapda yozing yoki ayting:"
                } else "",
                reinforcementCompleted = false,
                reinforcementFeedbackUz = "",
                reinforcementWordId = target.wordId
            )
        }
    }

    private fun setupMemoryCards(
        round: Int,
        correctRounds: Int = _uiState.value.correctRounds,
        streak: Int = _uiState.value.streak,
        bestStreak: Int = _uiState.value.bestStreak,
        xpEarned: Int = _uiState.value.xpEarned,
        mapNodeId: String? = _uiState.value.activeMapNodeId
    ) {
        val word = cachedVocab[(round - 1) % cachedVocab.size]
        _uiState.value = GameSessionUiState(
            activeGame = GameType.MEMORY_CARDS,
            activeMapNodeId = mapNodeId,
            round = round,
            totalRounds = 4,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            memoryWord = word,
            memoryRevealed = false
        )
        startRoundTimer(25)
    }

    fun revealMemoryCard() {
        val word = _uiState.value.memoryWord ?: return
        _uiState.value = _uiState.value.copy(memoryRevealed = true)
        viewModelScope.launch { speakWithUserPrefs(word.wordEn) }
    }

    fun submitMemoryRecall(remembered: Boolean) {
        val st = _uiState.value
        val word = st.memoryWord ?: return
        roundTimerJob?.cancel()
        recordRoundTelemetry(GameType.MEMORY_CARDS, remembered, "game", "MemoryCards: ${word.wordEn}")
        viewModelScope.launch {
            repository.recordWordPractice(word.wordId, remembered, "recall")
            repository.recordSkillEvidence(SkillType.VOCABULARY, if (remembered) 88 else 48, "Memory Cards: ${word.wordEn}")
            val nextStreak = if (remembered) st.streak + 1 else 0
            val nextBest = maxOf(st.bestStreak, nextStreak)
            val xpGain = computeXpGain(remembered, nextStreak, st.roundSecondsLeft)
            repository.awardAdventureXp(xpGain)
            val nextCorrect = if (remembered) st.correctRounds + 1 else st.correctRounds
            saveGameCheckpoint(
                game = GameType.MEMORY_CARDS,
                step = st.round,
                total = st.totalRounds,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain
            )
            _uiState.value = st.copy(
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain,
                lastXpGain = xpGain,
                feedbackIsCorrect = remembered,
                feedbackMessageUz = if (remembered) {
                    "Zo‘r! Endi «${word.wordEn}» so‘zini gapda ham ishlata olasiz."
                } else {
                    "Hechqisi yo‘q! Bu so‘zni tez orada yana takrorlaymiz: ${word.wordEn} — ${word.meaningUz}."
                }
            )
        }
    }

    private fun setupStoryAdventure(
        round: Int,
        correctRounds: Int = _uiState.value.correctRounds,
        streak: Int = _uiState.value.streak,
        bestStreak: Int = _uiState.value.bestStreak,
        xpEarned: Int = _uiState.value.xpEarned,
        mapNodeId: String? = _uiState.value.activeMapNodeId
    ) {
        val node = SeedCurriculum.storyNodes[(round - 1) % SeedCurriculum.storyNodes.size]
        _uiState.value = GameSessionUiState(
            activeGame = GameType.STORY_ADVENTURE,
            activeMapNodeId = mapNodeId,
            round = round.coerceIn(1, SeedCurriculum.storyNodes.size),
            totalRounds = SeedCurriculum.storyNodes.size,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            storyNode = node
        )
        startRoundTimer(35)
    }

    fun submitStoryChoice(choiceIndex: Int) {
        val st = _uiState.value
        val node = st.storyNode ?: return
        if (st.feedbackIsCorrect != null) return
        roundTimerJob?.cancel()
        val (_, isCorrect) = node.choices[choiceIndex]
        recordRoundTelemetry(GameType.STORY_ADVENTURE, isCorrect, "game", "StoryAdventure: ${node.titleUz}")
        viewModelScope.launch {
            repository.recordSkillEvidence(SkillType.READING, if (isCorrect) 90 else 50, "Story Adventure: ${node.titleUz}")
            val nextStreak = if (isCorrect) st.streak + 1 else 0
            val nextBest = maxOf(st.bestStreak, nextStreak)
            val xpGain = computeXpGain(isCorrect, nextStreak, st.roundSecondsLeft)
            repository.awardAdventureXp(xpGain)
            val nextCorrect = if (isCorrect) st.correctRounds + 1 else st.correctRounds
            saveGameCheckpoint(
                game = GameType.STORY_ADVENTURE,
                step = st.round,
                total = st.totalRounds,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain
            )
            _uiState.value = st.copy(
                selectedStoryIndex = choiceIndex,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain,
                lastXpGain = xpGain,
                feedbackIsCorrect = isCorrect,
                feedbackMessageUz = node.explanationUz
            )
        }
    }

    private fun setupGrammarChallenge(
        round: Int,
        correctRounds: Int = _uiState.value.correctRounds,
        streak: Int = _uiState.value.streak,
        bestStreak: Int = _uiState.value.bestStreak,
        xpEarned: Int = _uiState.value.xpEarned,
        mapNodeId: String? = _uiState.value.activeMapNodeId
    ) {
        val q = SeedCurriculum.grammarQuestions[(round - 1) % SeedCurriculum.grammarQuestions.size]
        _uiState.value = GameSessionUiState(
            activeGame = GameType.GRAMMAR_CHALLENGE,
            activeMapNodeId = mapNodeId,
            round = round,
            totalRounds = 4,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            grammarQuestion = q
        )
        startRoundTimer(25)
    }

    fun submitGrammarChoice(optionIndex: Int) {
        val st = _uiState.value
        val q = st.grammarQuestion ?: return
        if (st.feedbackIsCorrect != null) return
        roundTimerJob?.cancel()
        val isCorrect = optionIndex == q.correctIndex
        recordRoundTelemetry(GameType.GRAMMAR_CHALLENGE, isCorrect, "game", "Grammar: ${q.ruleTitleUz}")
        viewModelScope.launch {
            repository.recordSkillEvidence(SkillType.GRAMMAR, if (isCorrect) 90 else 45, "Grammar: ${q.ruleTitleUz}")
            if (!isCorrect) {
                repository.recordStudentError(
                    category = "GRAMMAR",
                    learnerAnswer = q.options[optionIndex],
                    correction = q.options[q.correctIndex],
                    explanationUz = q.feedbackUz
                )
            }
            val nextStreak = if (isCorrect) st.streak + 1 else 0
            val nextBest = maxOf(st.bestStreak, nextStreak)
            val xpGain = computeXpGain(isCorrect, nextStreak, st.roundSecondsLeft)
            repository.awardAdventureXp(xpGain)
            val nextCorrect = if (isCorrect) st.correctRounds + 1 else st.correctRounds
            saveGameCheckpoint(
                game = GameType.GRAMMAR_CHALLENGE,
                step = st.round,
                total = st.totalRounds,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain
            )
            val filledSentence = q.promptEn.replace("___", q.options[q.correctIndex])
            val matchedWord = cachedVocab.firstOrNull { filledSentence.contains(it.wordEn, ignoreCase = true) }
            _uiState.value = st.copy(
                selectedGrammarIndex = optionIndex,
                correctRounds = nextCorrect,
                streak = nextStreak,
                bestStreak = nextBest,
                xpEarned = st.xpEarned + xpGain,
                lastXpGain = xpGain,
                feedbackIsCorrect = isCorrect,
                feedbackMessageUz = q.feedbackUz,
                pendingReinforcementEn = if (!isCorrect) filledSentence else "",
                reinforcementPromptUz = if (!isCorrect) {
                    "Grammatik qoidani mustahkamlash uchun to‘g‘ri gapni yozing yoki ayting:"
                } else "",
                reinforcementCompleted = false,
                reinforcementFeedbackUz = "",
                reinforcementWordId = matchedWord?.wordId
            )
            if (isCorrect) speakWithUserPrefs(filledSentence, TutorEmotion.HAPPY)
        }
    }

    private fun setupAiVoiceGame(
        gameType: GameType,
        round: Int,
        correctRounds: Int = 0,
        streak: Int = 0,
        bestStreak: Int = 0,
        xpEarned: Int = 0,
        mapNodeId: String? = null
    ) {
        val starter = if (gameType == GameType.SPEAK_WITH_TEACHER) {
            ChatTurn(
                id = UUID.randomUUID().toString(),
                isTutor = true,
                text = "Keling gaplashamiz! Qisqa va to‘liq inglizcha gap bilan javob bering: «What is your favorite drink and why?»",
                englishExample = "Hello! What do you want to drink today?"
            )
        } else {
            ChatTurn(
                id = UUID.randomUUID().toString(),
                isTutor = true,
                text = "Tasavvur qiling, siz Toshkentdagi zamonaviy kafedasiz. Ofitsiant siz bilan inglizcha salomlashdi — buyurtma bering!",
                englishExample = "Good morning! Welcome to our cafe. What would you like today?"
            )
        }
        _uiState.value = GameSessionUiState(
            activeGame = gameType,
            activeMapNodeId = mapNodeId,
            round = round,
            totalRounds = 4,
            correctRounds = correctRounds,
            streak = streak,
            bestStreak = bestStreak,
            xpEarned = xpEarned,
            aiTurns = listOf(starter)
        )
        roundStartTimestampMs = System.currentTimeMillis()
        viewModelScope.launch { speakWithUserPrefs(starter.englishExample) }
    }

    fun sendAiGameTurn(userReply: String, modality: String = "text") {
        val trimmed = userReply.trim()
        val st = _uiState.value
        val game = st.activeGame ?: return
        if (trimmed.isEmpty() || st.isAiLoading) return

        val updated = st.aiTurns + ChatTurn(id = UUID.randomUUID().toString(), isTutor = false, text = trimmed)
        _uiState.value = st.copy(aiTurns = updated, isAiLoading = true, aiError = null)

        viewModelScope.launch {
            repository.logBehaviorEvent(
                eventType = if (modality == "voice") "INPUT_VOICE" else "INPUT_TEXT",
                activityName = game.name,
                modality = modality,
                detailUz = "${game.titleEn} ($modality)"
            )
            if (LanguagePolicyGuard.detectDisallowedUserInput(trimmed)) {
                _uiState.value = _uiState.value.copy(
                    aiTurns = updated + ChatTurn(
                        id = UUID.randomUUID().toString(),
                        isTutor = true,
                        text = LanguagePolicyGuard.REFUSAL_MESSAGE_UZ,
                        isCorrect = false
                    ),
                    isAiLoading = false
                )
                return@launch
            }

            val prefs = repository.preferencesFlow.first()
            val snapshot = repository.buildLearnerContextSnapshot()
            val prompt = if (game == GameType.REAL_LIFE_SIMULATOR || game == GameType.ROLEPLAY_QUEST) {
                TutorPrompts.buildRoleplayPrompt(st.roleplayScenario, snapshot, trimmed, st.round)
            } else {
                TutorPrompts.buildLessonTurnPrompt(
                    learnerContext = snapshot,
                    persona = prefs.tutorPersona,
                    lessonStage = "Speak With Teacher (${st.round}/${st.totalRounds})",
                    stageGoal = "O‘quvchini to‘liq inglizcha gapirishga undash va muloyim tuzatish",
                    userInput = trimmed,
                    recentHistory = updated.takeLast(4).joinToString("\n") { it.text }
                )
            }

            aiService.requestStructuredTurn(prompt, trimmed)
                .onSuccess { res ->
                    repository.recordMemoryFacts(res.memoryUpdates)
                    val isOk = res.assessment?.isCorrect ?: true
                    recordRoundTelemetry(game, isOk, modality, "${game.titleEn} raund ${st.round}")
                    roundStartTimestampMs = System.currentTimeMillis()
                    repository.recordSkillEvidence(
                        SkillType.SPEAKING,
                        if (isOk) 88 else 55,
                        "${game.titleEn} raund ${st.round}"
                    )
                    if (!isOk && res.assessment?.correction?.isNotBlank() == true) {
                        repository.recordStudentError(
                            category = "SPEAKING",
                            learnerAnswer = trimmed,
                            correction = res.assessment.correction,
                            explanationUz = res.assessment.explanationUz
                        )
                    }
                    val nextStreak = if (isOk) st.streak + 1 else 0
                    val nextBest = maxOf(st.bestStreak, nextStreak)
                    val xpGain = computeXpGain(isOk, nextStreak, 15)
                    repository.awardAdventureXp(xpGain)
                    val nextCorrect = if (isOk) st.correctRounds + 1 else st.correctRounds
                    val nextRound = st.round + 1
                    val finished = nextRound > st.totalRounds
                    if (finished) {
                        finalizeGameSession(game, nextCorrect, st.totalRounds, st.xpEarned + xpGain, st.activeMapNodeId)
                    } else {
                        saveGameCheckpoint(
                            game = game,
                            step = nextRound,
                            total = st.totalRounds,
                            correctRounds = nextCorrect,
                            streak = nextStreak,
                            bestStreak = nextBest,
                            xpEarned = st.xpEarned + xpGain
                        )
                    }
                    val tutorTurn = ChatTurn(
                        id = UUID.randomUUID().toString(),
                        isTutor = true,
                        text = res.message,
                        englishExample = res.englishPrompt,
                        isCorrect = isOk,
                        emotion = res.emotion
                    )
                    _uiState.value = _uiState.value.copy(
                        aiTurns = updated + tutorTurn,
                        characterEmotion = res.emotion,
                        round = nextRound.coerceAtMost(st.totalRounds),
                        correctRounds = nextCorrect,
                        streak = nextStreak,
                        bestStreak = nextBest,
                        xpEarned = st.xpEarned + xpGain,
                        lastXpGain = xpGain,
                        isAiLoading = false,
                        isFinished = finished
                    )
                    if (res.englishPrompt.isNotBlank()) {
                        speakWithUserPrefs(res.englishPrompt, res.emotion)
                    }
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isAiLoading = false,
                        aiError = err.localizedMessage ?: "AI bilan bog‘lanishda xatolik."
                    )
                }
        }
    }

    fun startVoiceTurn() {
        val st = _uiState.value
        if (st.isAiLoading || st.isFinished) return
        viewModelScope.launch {
            val prefs = repository.preferencesFlow.first()
            voiceManager.startListening(
                localeTag = prefs.voiceLocaleTag,
                onFinalResult = { spoken ->
                    sendAiGameTurn(spoken, modality = "voice")
                },
                onFallbackToText = { reason ->
                    _uiState.value = _uiState.value.copy(aiError = reason)
                }
            )
        }
    }

    fun stopVoiceTurn() {
        voiceManager.stopListening()
    }

    fun submitReinforcementProduction(input: String, modality: String = "text") {
        val st = _uiState.value
        val target = st.pendingReinforcementEn.trim()
        if (target.isBlank() || st.reinforcementCompleted) return
        val normInput = normalizeEnglishForCheck(input)
        val normTarget = normalizeEnglishForCheck(target)
        val targetTokens = normTarget.split(" ").filter { it.isNotBlank() }
        val inputTokens = normInput.split(" ").filter { it.isNotBlank() }.toSet()
        val matchedCount = targetTokens.count { it in inputTokens }
        val isMatch = normInput == normTarget ||
            (targetTokens.size >= 3 && matchedCount >= (targetTokens.size * 0.75).toInt().coerceAtLeast(2))

        if (isMatch) {
            val bonusXp = 5
            _uiState.value = st.copy(
                reinforcementCompleted = true,
                reinforcementFeedbackUz = "Barakalla! Endi bu qoida va ibora mustahkamlandi (+$bonusXp XP).",
                xpEarned = st.xpEarned + bonusXp,
                lastXpGain = bonusXp
            )
            viewModelScope.launch {
                repository.awardAdventureXp(bonusXp)
                if (st.reinforcementWordId != null) {
                    repository.recordWordPractice(st.reinforcementWordId, true, "sentence")
                }
                repository.logBehaviorEvent(
                    eventType = "REINFORCEMENT_COMPLETED",
                    activityName = st.activeGame?.name ?: "GAME",
                    modality = modality,
                    isSuccess = true,
                    detailUz = "Xatodan keyin to‘g‘ri gapni mustahkamladi: $target"
                )
                speakWithUserPrefs(target, TutorEmotion.HAPPY)
            }
        } else {
            _uiState.value = st.copy(
                reinforcementFeedbackUz = "Yana bir bor urinib ko‘ring: «$target» deb to‘liq yozing yoki ayting."
            )
        }
    }

    fun startReinforcementVoice() {
        val st = _uiState.value
        if (st.pendingReinforcementEn.isBlank() || st.reinforcementCompleted) return
        viewModelScope.launch {
            val prefs = repository.preferencesFlow.first()
            voiceManager.startListening(
                localeTag = prefs.voiceLocaleTag,
                onFinalResult = { spoken ->
                    submitReinforcementProduction(spoken, modality = "voice")
                },
                onFallbackToText = { reason ->
                    _uiState.value = _uiState.value.copy(reinforcementFeedbackUz = reason)
                }
            )
        }
    }

    private fun normalizeEnglishForCheck(text: String): String = text
        .lowercase()
        .replace(Regex("[^a-z0-9'\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    fun nextRound() {
        val st = _uiState.value
        val game = st.activeGame ?: return
        if (st.round >= st.totalRounds) {
            roundTimerJob?.cancel()
            viewModelScope.launch {
                finalizeGameSession(game, st.correctRounds, st.totalRounds, st.xpEarned, st.activeMapNodeId)
            }
            _uiState.value = st.copy(isFinished = true)
            return
        }
        val next = st.round + 1
        when (game) {
            GameType.BUG_HUNTER -> setupBugHunter(
                pool = st.bugHunterPool,
                round = next,
                correctRounds = st.correctRounds,
                streak = st.streak,
                bestStreak = st.bestStreak,
                xpEarned = st.xpEarned,
                mapNodeId = st.activeMapNodeId,
                customTitle = st.customSourceTitle,
                isTargetedRemedial = st.isTargetedRemedial
            )
            GameType.SPEED_RUSH -> setupSpeedRush(
                pool = st.speedRushPool,
                round = next,
                correctRounds = st.correctRounds,
                streak = st.streak,
                bestStreak = st.bestStreak,
                xpEarned = st.xpEarned,
                mapNodeId = st.activeMapNodeId,
                isTargetedRemedial = st.isTargetedRemedial,
                customTitle = st.customSourceTitle
            )
            GameType.CAMERA_MISSION -> setupCameraMission(next, st.correctRounds, st.streak, st.bestStreak, st.xpEarned, st.activeMapNodeId)
            GameType.WORD_MATCH -> setupWordMatch(next, st.correctRounds, st.streak, st.bestStreak, st.xpEarned, st.activeMapNodeId)
            GameType.SENTENCE_BUILDER -> setupSentenceBuilder(
                round = next,
                correctRounds = st.correctRounds,
                streak = st.streak,
                bestStreak = st.bestStreak,
                xpEarned = st.xpEarned,
                mapNodeId = st.activeMapNodeId,
                customPool = st.customSentencePool,
                isTargetedRemedial = st.isTargetedRemedial,
                customTitle = st.customSourceTitle
            )
            GameType.LISTEN_AND_CHOOSE -> setupListenAndChoose(
                round = next,
                correctRounds = st.correctRounds,
                streak = st.streak,
                bestStreak = st.bestStreak,
                xpEarned = st.xpEarned,
                mapNodeId = st.activeMapNodeId,
                isTargetedRemedial = st.isTargetedRemedial,
                customTitle = st.customSourceTitle
            )
            GameType.MEMORY_CARDS -> setupMemoryCards(next, st.correctRounds, st.streak, st.bestStreak, st.xpEarned, st.activeMapNodeId)
            GameType.STORY_ADVENTURE -> setupStoryAdventure(next, st.correctRounds, st.streak, st.bestStreak, st.xpEarned, st.activeMapNodeId)
            GameType.GRAMMAR_CHALLENGE -> setupGrammarChallenge(next, st.correctRounds, st.streak, st.bestStreak, st.xpEarned, st.activeMapNodeId)
            else -> Unit
        }
    }

    private suspend fun finalizeGameSession(
        game: GameType,
        correctRounds: Int,
        totalRounds: Int,
        xpEarned: Int,
        mapNodeId: String?
    ) {
        repository.addStudyMinutes(game.durationMinutes)
        repository.adjustEnergyHearts(1) // Gently recharge 1 heart on mission finish
        if (!mapNodeId.isNullOrBlank()) {
            repository.completeMapNode(mapNodeId)
        }
        repository.saveMemorySummary("${game.titleEn} o‘yini yakunlandi ($correctRounds/$totalRounds, +$xpEarned XP).")
        val facts = mutableListOf(
            MemoryFactUpdate(
                category = MemoryFactCategory.COVERED_TOPIC,
                factText = "${game.titleEn} (${game.skill.titleUz}) mashqi bajarildi: $correctRounds/$totalRounds"
            )
        )
        if (correctRounds >= totalRounds - 1) {
            facts.add(
                MemoryFactUpdate(
                    category = MemoryFactCategory.STRENGTH,
                    factText = "${game.titleEn} o‘yinida yuqori natija ko‘rsatdi"
                )
            )
        }
        repository.recordMemoryFacts(facts)
        repository.clearCheckpoint()
    }

    fun closeGame() {
        val st = _uiState.value
        val active = st.activeGame
        if (active != null && !st.isFinished && st.correctRounds < st.totalRounds) {
            viewModelScope.launch {
                repository.logBehaviorEvent(
                    eventType = "GAME_ABANDONED",
                    activityName = active.name,
                    modality = "game",
                    detailUz = "${active.titleEn} (${st.round}/${st.totalRounds}-raundda chiqib ketdi)"
                )
            }
        }
        roundTimerJob?.cancel()
        voiceManager.stopListening()
        _uiState.value = GameSessionUiState()
    }

    private suspend fun saveGameCheckpoint(
        game: GameType,
        step: Int,
        total: Int,
        correctRounds: Int,
        streak: Int,
        bestStreak: Int,
        xpEarned: Int
    ) {
        val stateJson = JSONObject().apply {
            put("game_type", game.name)
            put("correct_rounds", correctRounds)
            put("streak", streak)
            put("best_streak", bestStreak)
            put("xp_earned", xpEarned)
        }.toString()
        repository.saveCheckpoint(
            lessonId = "game_${game.name}",
            activityType = "GAME",
            activityId = game.name,
            activityTitle = game.titleEn,
            step = step,
            totalSteps = total,
            plannedDurationMinutes = game.durationMinutes,
            remainingSeconds = (total - step + 1) * 60,
            stateJson = stateJson,
            nextAction = "continue_game"
        )
    }

    class Factory(
        private val repository: TutorRepository,
        private val aiService: GeminiTutorService,
        private val voiceManager: VoiceManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GamesViewModel(repository, aiService, voiceManager) as T
        }
    }
}
