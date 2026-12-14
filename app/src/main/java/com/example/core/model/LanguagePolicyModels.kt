package com.example.core.model

enum class AppLanguage(val code: String, val displayLabel: String) {
    UZ("uz", "O‘zbekcha"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UZ
    }
}

enum class TeacherAnimState(val wireName: String, val labelUz: String, val labelEn: String) {
    IDLE("idle", "Tayyor", "Ready"),
    TEACHER_LISTENING("teacher_listening", "Tinglayapman...", "Listening..."),
    TEACHER_THINKING("teacher_thinking", "O‘ylayapman...", "Thinking..."),
    TEACHER_SPEAKING("teacher_speaking", "Gapiryapman", "Speaking"),
    ANSWER_CORRECT("answer_correct", "Barakalla!", "Great job!"),
    ANSWER_RETRY("answer_retry", "Qayta urinib ko‘ramiz", "Let's try again"),
    LESSON_COMPLETED("lesson_completed", "Dars yakunlandi!", "Lesson complete!");

    companion object {
        fun fromWire(value: String?): TeacherAnimState =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: TEACHER_SPEAKING
    }
}

enum class SkillType(val titleUz: String, val titleEn: String) {
    VOCABULARY("So‘z boyligi", "Vocabulary"),
    GRAMMAR("Grammatika", "Grammar"),
    SPEAKING("Gapirish", "Speaking"),
    LISTENING("Tinglash", "Listening"),
    READING("O‘qish", "Reading"),
    WRITING("Yozish", "Writing");

    companion object {
        fun fromWire(value: String?): SkillType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: VOCABULARY
    }
}

enum class WordMasteryStage(val stepIndex: Int, val labelUz: String, val labelEn: String) {
    NEW(0, "Yangi", "New"),
    RECOGNIZED(1, "Tanildi", "Recognized"),
    UNDERSTOOD(2, "Ma’nosi tushunildi", "Understood"),
    RECALLED(3, "Xotiradan eslandi", "Recalled"),
    USED_IN_SENTENCE(4, "Gapda ishlatildi", "Used in sentence"),
    MASTERED(5, "O‘zlashtirildi", "Mastered");

    companion object {
        fun fromName(name: String?): WordMasteryStage =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NEW
    }
}

enum class AgeGroup(val wireName: String, val labelUz: String, val labelEn: String) {
    YOUTH("youth", "Bolalar (7–12)", "Kids (7–12)"),
    TEEN("teen", "O‘smirlar (13–17)", "Teens (13–17)"),
    ADULT("adult", "Kattalar (18+)", "Adults (18+)");

    companion object {
        fun fromWire(value: String?): AgeGroup =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: ADULT
    }
}

enum class GameType(
    val titleUz: String,
    val titleEn: String,
    val goalUz: String,
    val goalEn: String,
    val durationMinutes: Int,
    val skill: SkillType
) {
    ROLEPLAY_QUEST(
        "AI Rolli Sarguzasht",
        "Roleplay Quest",
        "Kafe, aeroport yoki do‘konda jonli ovoz va tezkor iboralar bilan muloqot",
        "Speak with AI characters in cafe, airport, or shop scenes",
        4,
        SkillType.SPEAKING
    ),
    BUG_HUNTER(
        "Xato Ovchisi",
        "Bug Hunter",
        "Gapdagi yashirin xatoni topib, to‘g‘ri so‘z bilan almashtiring",
        "Spot the buggy word in a sentence and fix it fast",
        2,
        SkillType.GRAMMAR
    ),
    SPEED_RUSH(
        "Tezkor Kombo Arena",
        "Speed Rush",
        "Vaqt va x2/x3 kombo bilan inglizcha so‘zlarni chaqmoqdek toping",
        "Beat the clock with x2/x3 fiery combo multipliers",
        2,
        SkillType.LISTENING
    ),
    CAMERA_MISSION(
        "Kamera Missiyasi",
        "Camera Mission",
        "Atrofdagi buyum yoki daftar yozuvini kamerada ko‘rsatib XP yig‘ing",
        "Show real objects or notebook notes to Gemini Vision for XP",
        3,
        SkillType.VOCABULARY
    ),
    WORD_MATCH(
        "Word Match",
        "Word Match",
        "Inglizcha so‘z va o‘zbekcha ma’noni bog‘lash",
        "Match English words with Uzbek meanings",
        2,
        SkillType.VOCABULARY
    ),
    SENTENCE_BUILDER(
        "Sentence Builder",
        "Sentence Builder",
        "So‘zlardan to‘liq inglizcha gap tuzish",
        "Build complete English sentences from words",
        3,
        SkillType.WRITING
    ),
    LISTEN_AND_CHOOSE(
        "Listen & Choose",
        "Listen & Choose",
        "Ovozni eshitib to‘g‘ri javobni tanlash",
        "Listen carefully and pick the right answer",
        2,
        SkillType.LISTENING
    ),
    SPEAK_WITH_TEACHER(
        "Speak With Teacher",
        "Speak With Teacher",
        "Oddiy savolga ovoz yoki matn bilan to‘liq javob berish",
        "Answer simple questions in full sentences",
        3,
        SkillType.SPEAKING
    ),
    MEMORY_CARDS(
        "Memory Cards",
        "Memory Cards",
        "Oldin o‘rganilgan so‘zlarni xotiradan takrorlash",
        "Recall previously learned words from memory",
        2,
        SkillType.VOCABULARY
    ),
    STORY_ADVENTURE(
        "Story Adventure",
        "Story Adventure",
        "Qisqa interaktiv hikoyada kontekstda o‘qish",
        "Read and choose actions in a mini story",
        3,
        SkillType.READING
    ),
    GRAMMAR_CHALLENGE(
        "Grammar Challenge",
        "Grammar Challenge",
        "To‘g‘ri gap shaklini tanlab qo‘llash",
        "Choose and apply the correct grammar form",
        2,
        SkillType.GRAMMAR
    ),
    REAL_LIFE_SIMULATOR(
        "Real Life Simulator",
        "Real Life Simulator",
        "Kafe, do‘kon yoki sayohatda hayotiy muloqot",
        "Practice real-life cafe, shop, or travel dialogue",
        4,
        SkillType.SPEAKING
    )
}

enum class SaveSyncState {
    IDLE,
    SAVING,
    SAVED,
    ERROR
}

data class TutorTaskPayload(
    val type: String = "question",
    val objective: String = "",
    val items: List<String> = emptyList(),
    val targetWordEn: String = "",
    val completionRule: String = ""
)

data class TutorAssessmentPayload(
    val skill: SkillType = SkillType.VOCABULARY,
    val evidence: String = "",
    val confidence: Float = 0.0f,
    val isCorrect: Boolean? = null,
    val errorCategory: String = "",
    val correction: String = "",
    val explanationUz: String = ""
)

data class TutorCheckpointPayload(
    val activityId: String = "",
    val step: Int = 1,
    val nextAction: String = "wait_for_answer"
)

enum class TutorPersona(val wireName: String, val labelUz: String, val labelEn: String, val descUz: String) {
    FRIENDLY(
        "friendly",
        "Do‘stona",
        "Friendly",
        "Samimiy, oddiy va qo‘llab-quvvatlovchi uslub"
    ),
    STRICT_TEACHER(
        "strict_teacher",
        "Ustoz",
        "Tutor",
        "Intizomli, talabchan va chuqur tushuntiruvchi uslub"
    );

    companion object {
        fun fromWire(value: String?): TutorPersona =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: FRIENDLY
    }
}

enum class TutorEmotion(val wireName: String) {
    CALM("calm"),
    HAPPY("happy"),
    ENCOURAGING("encouraging"),
    THINKING("thinking"),
    SERIOUS("serious"),
    PROUD("proud");

    companion object {
        fun fromWire(value: String?): TutorEmotion =
            entries.firstOrNull { it.wireName.equals(value, ignoreCase = true) } ?: CALM
    }
}

enum class MemoryFactCategory(val labelUz: String) {
    STRENGTH("Kuchli tomon"),
    WEAKNESS("Kuchsiz tomon"),
    LEARNING_STYLE("O‘zlashtirish uslubi"),
    COVERED_TOPIC("O‘tilgan mavzu")
}

data class MemoryFactUpdate(
    val category: MemoryFactCategory,
    val factText: String
)

data class TutorStructuredResponse(
    val language: String = "uz",
    val teacherState: TeacherAnimState = TeacherAnimState.TEACHER_SPEAKING,
    val emotion: TutorEmotion = TutorEmotion.CALM,
    val message: String,
    val englishPrompt: String = "",
    val task: TutorTaskPayload? = null,
    val assessment: TutorAssessmentPayload? = null,
    val checkpoint: TutorCheckpointPayload? = null,
    val memoryUpdates: List<MemoryFactUpdate> = emptyList()
)

data class ChatTurn(
    val id: String,
    val isTutor: Boolean,
    val text: String,
    val englishExample: String = "",
    val feedbackNote: String = "",
    val isCorrect: Boolean? = null,
    val attachmentType: String = "", // "", "IMAGE", "CAMERA", "PDF"
    val attachmentLabel: String = "",
    val emotion: TutorEmotion = TutorEmotion.CALM,
    val timestamp: Long = System.currentTimeMillis()
)
