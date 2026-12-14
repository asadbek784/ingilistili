package com.example.core.model

enum class DifficultyDirective(val labelUz: String, val labelEn: String) {
    SIMPLIFY_AND_SUPPORT("Sodda va yordamchi rejim", "Supportive & Simplified"),
    STEADY_PRACTICE("Muvozanatli mashq", "Steady Practice"),
    CHALLENGE_UP("Yuqori daraja sinovi", "Challenge Up")
}

enum class FatigueLevel(val labelUz: String, val labelEn: String) {
    FRESH("Tetik va faol", "Fresh & Focused"),
    MODERATE("O‘rtacha sur’at", "Moderate Pace"),
    TIRED("Tanaffus yoki yengil o‘yin tavsiya etiladi", "Take it easy / Break suggested")
}

data class BehaviorTelemetrySample(
    val eventType: String,
    val activityName: String,
    val modality: String,
    val isSuccess: Boolean?,
    val responseTimeMs: Long,
    val usedHint: Boolean,
    val timestamp: Long
)

data class AdaptiveLearnerProfile(
    val preferredModalityUz: String = "O‘yin (Game)",
    val preferredModalityEn: String = "Game",
    val averageResponseSec: Float = 0f,
    val paceLabelUz: String = "Aniqlanmoqda",
    val paceLabelEn: String = "Calibrating",
    val fatigueLevel: FatigueLevel = FatigueLevel.FRESH,
    val difficultyDirective: DifficultyDirective = DifficultyDirective.STEADY_PRACTICE,
    val recentAccuracyPercent: Int = 0,
    val abandonedGamesCount: Int = 0,
    val hintUsageCount: Int = 0,
    val totalObservedEvents: Int = 0,
    val slowestActivityUz: String = "",
    val weakSpotSummaryUz: String = "Birinchi mashqlardan so‘ng qaysi joyda ko‘proq yordam kerakligi aniqlanadi.",
    val weakSpotSummaryEn: String = "After your first rounds, we will pinpoint where to focus next.",
    val targetedGameType: GameType = GameType.BUG_HUNTER,
    val targetedMissionTitleUz: String = "Xatolarni tuzatish va gap tuzish mashqi",
    val targetedMissionTitleEn: String = "Error Fix & Sentence Practice",
    val adaptiveTipUz: String = "Birinchi mashqlardan so‘ng AI sizning o‘rganish uslubingizga moslashadi."
) {
    fun toPromptSummary(): String = """
        AQLLI KUZATUVCHI AI (XULQ-ATVOR VA MOSLASHUV):
        - Kuzatilgan jami harakatlar: $totalObservedEvents
        - Eng qulay format: $preferredModalityUz
        - Javob tezligi: $paceLabelUz (o‘rtacha ${"%.1f".format(averageResponseSec)} soniya)
        - So‘nggi aniqlik: $recentAccuracyPercent% | Yordam tugmasi: $hintUsageCount marta | Tashlab ketilgan o‘yin: $abandonedGamesCount marta
        - Charchoq holati: ${fatigueLevel.labelUz}
        - ZAIF JOY VA SEKINLASHUV: $weakSpotSummaryUz
        - AI MOSLASHUV KO‘RSATMASI: ${difficultyDirective.labelUz} ($adaptiveTipUz)
    """.trimIndent()
}

object AdaptiveLearnerAnalyzer {

    fun analyze(
        events: List<BehaviorTelemetrySample>,
        unresolvedErrorCategories: List<String> = emptyList(),
        dueWordLabels: List<String> = emptyList(),
        weakestSkill: SkillType? = null
    ): AdaptiveLearnerProfile {
        if (events.isEmpty() && unresolvedErrorCategories.isEmpty() && dueWordLabels.isEmpty()) {
            return AdaptiveLearnerProfile()
        }
        val recent = events.take(35)
        val answers = recent.filter { it.isSuccess != null }
        val correctCount = answers.count { it.isSuccess == true }
        val accuracy = if (answers.isNotEmpty()) ((correctCount * 100f) / answers.size).toInt() else 75

        val timedAnswers = answers.filter { it.responseTimeMs in 400L..120_000L }
        val avgMs = if (timedAnswers.isNotEmpty()) {
            timedAnswers.map { it.responseTimeMs }.average().toLong()
        } else 6_000L
        val avgSec = avgMs / 1000f

        val (paceUz, paceEn) = when {
            timedAnswers.isEmpty() -> "Aniqlanmoqda" to "Calibrating"
            avgSec <= 6.0f -> "Tezkor" to "Fast"
            avgSec <= 14.0f -> "Barqaror" to "Balanced"
            else -> "Chuqur o‘ylab" to "Thoughtful"
        }

        val modalityCounts = recent
            .filter { it.modality.isNotBlank() && it.modality != "timer" }
            .groupingBy { it.modality.lowercase() }
            .eachCount()
        val topModalityKey = modalityCounts.maxByOrNull { it.value }?.key ?: "game"
        val (modUz, modEn) = when (topModalityKey) {
            "voice" -> "Ovozli muloqot (Voice)" to "Voice"
            "camera", "image" -> "Kamera va vizual (Vision)" to "Camera & Visual"
            "pdf" -> "Kitob va PDF o‘qish" to "PDF Reading"
            "text" -> "Matnli mashq (Text)" to "Text"
            else -> "Interaktiv o‘yinlar (Game)" to "Interactive Games"
        }

        val recentShort = recent.take(8)
        val recentWrong = recentShort.count { it.isSuccess == false }
        val abandoned = recent.count { it.eventType == "GAME_ABANDONED" }
        val recentAbandoned = recentShort.count { it.eventType == "GAME_ABANDONED" }
        val hints = recent.count { it.usedHint || it.eventType == "HINT_USED" }
        val recentHints = recentShort.count { it.usedHint || it.eventType == "HINT_USED" }

        val fatigue = when {
            recentWrong >= 4 || recentAbandoned >= 2 || (recentWrong >= 3 && avgSec > 16f) -> FatigueLevel.TIRED
            recentWrong >= 2 || recentHints >= 3 -> FatigueLevel.MODERATE
            else -> FatigueLevel.FRESH
        }

        val directive = when {
            fatigue == FatigueLevel.TIRED || (answers.size >= 3 && accuracy < 55) || recentHints >= 3 ->
                DifficultyDirective.SIMPLIFY_AND_SUPPORT
            answers.size >= 4 && accuracy >= 82 && avgSec <= 10.5f && recentHints == 0 ->
                DifficultyDirective.CHALLENGE_UP
            else ->
                DifficultyDirective.STEADY_PRACTICE
        }

        // Detect where learner slowed down or made repeated mistakes
        val activityStats = timedAnswers
            .filter { it.activityName.isNotBlank() }
            .groupBy { it.activityName }
            .mapValues { (_, list) ->
                val meanSec = list.map { it.responseTimeMs }.average().toFloat() / 1000f
                val errors = list.count { it.isSuccess == false }
                meanSec to errors
            }
        val slowestEntry = activityStats.maxByOrNull { (_, pair) -> pair.first + pair.second * 4f }
        val slowestActivityName = slowestEntry?.key.orEmpty()
        val slowestSec = slowestEntry?.value?.first ?: 0f
        val slowestReadableUz = humanizeActivityUz(slowestActivityName)
        val slowestReadableEn = humanizeActivityEn(slowestActivityName)

        val topErrCat = unresolvedErrorCategories
            .groupingBy { it.uppercase() }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val (targetGame, missionUz, missionEn) = pickTargetedMission(
            topErrCat = topErrCat,
            slowestActivity = slowestActivityName,
            weakestSkill = weakestSkill,
            dueWordsPresent = dueWordLabels.isNotEmpty()
        )

        val weakSpotUz = buildString {
            when {
                topErrCat != null && dueWordLabels.isNotEmpty() -> {
                    append("${humanizeErrorCategoryUz(topErrCat)} bo‘yicha xatolar va ")
                    append("«${dueWordLabels.take(2).joinToString("», «")}» so‘zlarida takrorlash kerak.")
                }
                topErrCat != null -> {
                    append("${humanizeErrorCategoryUz(topErrCat)} mavzusida xatolar kuzatildi.")
                }
                slowestEntry != null && (slowestSec >= 9f || slowestEntry.value.second > 0) -> {
                    append("«$slowestReadableUz» mashqida o‘rtacha ${"%.1f".format(slowestSec)}s sekinlashuv kuzatildi.")
                }
                dueWordLabels.isNotEmpty() -> {
                    append("«${dueWordLabels.take(3).joinToString("», «")}» so‘zlarini qayta mustahkamlash vaqti keldi.")
                }
                weakestSkill != null -> {
                    append("${weakestSkill.titleUz} ko‘nikmasini amaliy mashq bilan kuchaytirish tavsiya etiladi.")
                }
                else -> {
                    append("Hozircha jiddiy sekinlashuv yo‘q — muvozanatli o‘rganish davom etmoqda.")
                }
            }
        }

        val weakSpotEn = buildString {
            when {
                topErrCat != null -> append("Errors detected in ${topErrCat.lowercase().replace('_', ' ')} — targeted practice ready.")
                slowestEntry != null && (slowestSec >= 9f || slowestEntry.value.second > 0) ->
                    append("Slowed down in $slowestReadableEn (${"%.1f".format(slowestSec)}s avg).")
                dueWordLabels.isNotEmpty() ->
                    append("Time to reinforce due words: ${dueWordLabels.take(3).joinToString(", ")}.")
                weakestSkill != null ->
                    append("Strengthen ${weakestSkill.titleEn} with focused practice.")
                else ->
                    append("Balanced pace across activities.")
            }
        }

        val tipUz = when (directive) {
            DifficultyDirective.SIMPLIFY_AND_SUPPORT ->
                "O‘quvchi biroz qiynalmoqda yoki charchagan — sodda misollar, qisqa qadamlar va muloyim yordam bering."
            DifficultyDirective.CHALLENGE_UP ->
                "O‘quvchi juda tez va aniq ishlamoqda — murakkabroq gaplar va qo‘shimcha sinov bering!"
            DifficultyDirective.STEADY_PRACTICE ->
                "O‘quvchi $modUz orqali yaxshi o‘zlashtirmoqda — muvozanatli mashqlarni davom ettiring."
        }

        return AdaptiveLearnerProfile(
            preferredModalityUz = modUz,
            preferredModalityEn = modEn,
            averageResponseSec = avgSec,
            paceLabelUz = paceUz,
            paceLabelEn = paceEn,
            fatigueLevel = fatigue,
            difficultyDirective = directive,
            recentAccuracyPercent = accuracy,
            abandonedGamesCount = abandoned,
            hintUsageCount = hints,
            totalObservedEvents = events.size,
            slowestActivityUz = if (slowestEntry != null) "$slowestReadableUz (${"%.1f".format(slowestSec)}s)" else "",
            weakSpotSummaryUz = weakSpotUz,
            weakSpotSummaryEn = weakSpotEn,
            targetedGameType = targetGame,
            targetedMissionTitleUz = missionUz,
            targetedMissionTitleEn = missionEn,
            adaptiveTipUz = tipUz
        )
    }

    private fun pickTargetedMission(
        topErrCat: String?,
        slowestActivity: String,
        weakestSkill: SkillType?,
        dueWordsPresent: Boolean
    ): Triple<GameType, String, String> {
        return when {
            topErrCat in setOf("GRAMMAR", "BUG_HUNTER") -> Triple(
                GameType.BUG_HUNTER,
                "Xatolaringiz asosida Xato Ovchisi",
                "Targeted Bug Hunter from your errors"
            )
            topErrCat == "SENTENCE_ORDER" -> Triple(
                GameType.SENTENCE_BUILDER,
                "Gap tartibini to‘g‘rilash mashqi",
                "Targeted Sentence Builder"
            )
            topErrCat == "SPEAKING" -> Triple(
                GameType.ROLEPLAY_QUEST,
                "Jonli suhbatda gapirishni tuzatish",
                "Targeted Speaking Roleplay"
            )
            slowestActivity == GameType.BUG_HUNTER.name || slowestActivity == GameType.GRAMMAR_CHALLENGE.name -> Triple(
                GameType.BUG_HUNTER,
                "Sekinlashilgan grammatika bo‘yicha mashq",
                "Slow-spot Grammar Drill"
            )
            slowestActivity == GameType.SENTENCE_BUILDER.name -> Triple(
                GameType.SENTENCE_BUILDER,
                "Gap tuzish tezligini oshirish",
                "Sentence Building Drill"
            )
            dueWordsPresent -> Triple(
                GameType.SPEED_RUSH,
                "Unutilishga yaqin so‘zlarni takrorlash",
                "Spaced Repetition Speed Rush"
            )
            weakestSkill == SkillType.SPEAKING -> Triple(
                GameType.ROLEPLAY_QUEST,
                "Gapirish ko‘nikmasini kuchaytirish",
                "Speaking Confidence Quest"
            )
            weakestSkill == SkillType.WRITING -> Triple(
                GameType.SENTENCE_BUILDER,
                "Yozma gap tuzish mashqi",
                "Writing Sentence Forge"
            )
            weakestSkill == SkillType.LISTENING -> Triple(
                GameType.LISTEN_AND_CHOOSE,
                "Eshitib tushunish mashqi",
                "Listening Focus Drill"
            )
            else -> Triple(
                GameType.BUG_HUNTER,
                "Shaxsiy mustahkamlash missiyasi",
                "Personal Reinforcement Mission"
            )
        }
    }

    private fun humanizeActivityUz(activity: String): String = when {
        activity.startsWith("TEACHER") -> "Ustoz bilan dars"
        else -> GameType.entries.firstOrNull { it.name == activity }?.titleUz ?: "Mashq"
    }

    private fun humanizeActivityEn(activity: String): String = when {
        activity.startsWith("TEACHER") -> "Live Tutor lesson"
        else -> GameType.entries.firstOrNull { it.name == activity }?.titleEn ?: "Practice"
    }

    private fun humanizeErrorCategoryUz(cat: String): String = when (cat) {
        "GRAMMAR", "BUG_HUNTER" -> "Grammatika va fe’l shakllari"
        "SENTENCE_ORDER" -> "Gapdagi so‘z tartibi"
        "SPEAKING" -> "Inglizcha gapirish va iboralar"
        else -> "So‘z va qoidalar"
    }
}

