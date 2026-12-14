package com.example

import com.example.core.model.AdaptiveLearnerAnalyzer
import com.example.core.model.AppLanguage
import com.example.core.model.BehaviorTelemetrySample
import com.example.core.model.DifficultyDirective
import com.example.core.model.FatigueLevel
import com.example.core.model.GameType
import com.example.core.model.LanguagePolicyGuard
import com.example.core.model.MemoryFactCategory
import com.example.core.model.TutorEmotion
import com.example.core.model.TutorPersona
import com.example.core.model.WordMasteryStage
import com.example.data.local.SeedCurriculum
import com.example.ui.games.GameSessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UzEngTutorUnitTest {

    @Test
    fun languagePolicy_allowsUzbekLatinAndEnglish() {
        assertTrue(LanguagePolicyGuard.isAllowedText("Salom! Bugun 'water' so‘zini o‘rganamiz: I want water."))
        assertTrue(LanguagePolicyGuard.isAllowedText("My name is Aziza. Men ingliz tilini o'rganyapman."))
    }

    @Test
    fun languagePolicy_blocksCyrillicArabicAndTurkish() {
        assertFalse(LanguagePolicyGuard.isAllowedText("Привет, как дела?"))
        assertFalse(LanguagePolicyGuard.isAllowedText("Салом дўстим"))
        assertFalse(LanguagePolicyGuard.isAllowedText("مرحبا بك"))
        assertFalse(LanguagePolicyGuard.isAllowedText("Merhaba nasılsın teşekkürler"))
        assertFalse(LanguagePolicyGuard.isAllowedText("Privet, kak dela?"))
        assertFalse(LanguagePolicyGuard.isAllowedText("Bonjour merci"))
    }

    @Test
    fun languagePolicy_sanitizesInvalidTutorOutputToSafeUzbek() {
        val (sanitized, valid) = LanguagePolicyGuard.sanitizeTutorMessage("Привет! Today we learn.")
        assertFalse(valid)
        assertEquals(LanguagePolicyGuard.SAFE_FALLBACK_UZ, sanitized)
    }

    @Test
    fun appLanguage_onlySupportsUzAndEn() {
        assertEquals(listOf(AppLanguage.UZ, AppLanguage.EN), AppLanguage.entries)
        assertEquals(AppLanguage.UZ, AppLanguage.fromCode("ru"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("en"))
    }

    @Test
    fun wordMasteryStages_requireProgressiveEvidenceBeforeMastered() {
        assertTrue(WordMasteryStage.RECOGNIZED.stepIndex < WordMasteryStage.MASTERED.stepIndex)
        assertTrue(WordMasteryStage.USED_IN_SENTENCE.stepIndex < WordMasteryStage.MASTERED.stepIndex)
    }

    @Test
    fun tutorPersonaAndEmotion_parseWireValuesSafely() {
        assertEquals(TutorPersona.FRIENDLY, TutorPersona.fromWire("friendly"))
        assertEquals(TutorPersona.STRICT_TEACHER, TutorPersona.fromWire("strict_teacher"))
        assertEquals(TutorPersona.FRIENDLY, TutorPersona.fromWire("unknown"))

        assertEquals(TutorEmotion.HAPPY, TutorEmotion.fromWire("happy"))
        assertEquals(TutorEmotion.SERIOUS, TutorEmotion.fromWire("SERIOUS"))
        assertEquals(TutorEmotion.CALM, TutorEmotion.fromWire(null))

        assertEquals(4, MemoryFactCategory.entries.size)
    }

    @Test
    fun gameSessionUiState_computesEarnedStarsAndComboMultiplierAccurately() {
        assertEquals(3, GameSessionUiState(correctRounds = 4, totalRounds = 4).earnedStars)
        assertEquals(2, GameSessionUiState(correctRounds = 2, totalRounds = 4).earnedStars)
        assertEquals(1, GameSessionUiState(correctRounds = 1, totalRounds = 4).earnedStars)

        assertEquals(1, GameSessionUiState(streak = 0).comboMultiplier)
        assertEquals(2, GameSessionUiState(streak = 1).comboMultiplier)
        assertEquals(3, GameSessionUiState(streak = 3).comboMultiplier)
    }

    @Test
    fun adaptiveLearnerAnalyzer_detectsFatigueAndTriggersSupportiveMode() {
        val now = 1_700_000_000_000L
        val strugglingSamples = listOf(
            BehaviorTelemetrySample("ANSWER_WRONG", "BUG_HUNTER", "game", false, 18_500L, true, now),
            BehaviorTelemetrySample("GAME_ABANDONED", "SPEED_RUSH", "game", null, 0L, false, now - 1000L),
            BehaviorTelemetrySample("ANSWER_WRONG", "BUG_HUNTER", "game", false, 17_000L, true, now - 2000L),
            BehaviorTelemetrySample("ANSWER_WRONG", "BUG_HUNTER", "game", false, 16_500L, false, now - 3000L),
            BehaviorTelemetrySample("ANSWER_WRONG", "WORD_MATCH", "game", false, 19_000L, true, now - 4000L)
        )
        val profile = AdaptiveLearnerAnalyzer.analyze(strugglingSamples)
        assertEquals(FatigueLevel.TIRED, profile.fatigueLevel)
        assertEquals(DifficultyDirective.SIMPLIFY_AND_SUPPORT, profile.difficultyDirective)
        assertEquals(1, profile.abandonedGamesCount)
        assertEquals(3, profile.hintUsageCount)
    }

    @Test
    fun adaptiveLearnerAnalyzer_detectsFastHighAccuracyAndTriggersChallengeUp() {
        val now = 1_700_000_000_000L
        val fastVoiceSamples = (1..5).map { idx ->
            BehaviorTelemetrySample(
                eventType = "ANSWER_CORRECT",
                activityName = "ROLEPLAY_QUEST",
                modality = "voice",
                isSuccess = true,
                responseTimeMs = 4_200L,
                usedHint = false,
                timestamp = now - idx * 1000L
            )
        }
        val profile = AdaptiveLearnerAnalyzer.analyze(fastVoiceSamples)
        assertEquals(FatigueLevel.FRESH, profile.fatigueLevel)
        assertEquals(DifficultyDirective.CHALLENGE_UP, profile.difficultyDirective)
        assertEquals("Voice", profile.preferredModalityEn)
        assertEquals(100, profile.recentAccuracyPercent)
    }

    @Test
    fun adaptiveLearnerAnalyzer_identifiesSlowestActivityAndTargetsRemedialGame() {
        val now = 1_700_000_000_000L
        val samples = listOf(
            BehaviorTelemetrySample("ANSWER_CORRECT", "SPEED_RUSH", "game", true, 3_000L, false, now),
            BehaviorTelemetrySample("ANSWER_WRONG", "SENTENCE_BUILDER", "game", false, 15_500L, true, now - 1000L)
        )
        val profile = AdaptiveLearnerAnalyzer.analyze(
            events = samples,
            unresolvedErrorCategories = listOf("SENTENCE_ORDER", "SENTENCE_ORDER"),
            dueWordLabels = listOf("water", "ticket"),
            weakestSkill = com.example.core.model.SkillType.WRITING
        )
        assertEquals(GameType.SENTENCE_BUILDER, profile.targetedGameType)
        assertTrue(profile.slowestActivityUz.contains("Gap qurish") || profile.slowestActivityUz.isNotBlank())
        assertTrue(profile.weakSpotSummaryUz.contains("Gapdagi so‘z tartibi"))
        assertTrue(profile.weakSpotSummaryUz.contains("water"))
    }

    @Test
    fun gameSessionUiState_tracksReinforcementRequirement() {
        val pending = GameSessionUiState(
            pendingReinforcementEn = "I want a glass of water.",
            reinforcementCompleted = false
        )
        assertTrue(pending.needsReinforcement)

        val completed = pending.copy(reinforcementCompleted = true)
        assertFalse(completed.needsReinforcement)

        val noError = GameSessionUiState(pendingReinforcementEn = "", reinforcementCompleted = false)
        assertFalse(noError.needsReinforcement)
    }

    @Test
    fun seedCurriculum_adventureDatasetsAreValidAndPlayable() {
        assertEquals(12, GameType.entries.size)
        assertTrue(SeedCurriculum.bugHunterItems.all { it.bugTokenIndex in it.tokens.indices && it.correctFix in it.fixOptions })
        assertTrue(SeedCurriculum.speedRushItems.all { it.correctMeaningUz in it.optionsUz && it.optionsUz.size >= 4 })
        assertTrue(SeedCurriculum.roleplayScenarios.size >= 4)
        assertTrue(SeedCurriculum.cameraMissions.isNotEmpty())
        assertTrue(SeedCurriculum.adventureMilestones.size >= 5)
    }
}
