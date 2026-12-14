package com.example.data.local

import com.example.core.model.GameType
import com.example.core.model.SkillType

data class SentencePuzzleItem(
    val id: String,
    val promptUz: String,
    val targetSentenceEn: String,
    val shuffledTokens: List<String>,
    val hintUz: String
)

data class GrammarQuestionItem(
    val id: String,
    val ruleTitleUz: String,
    val explanationUz: String,
    val promptEn: String,
    val options: List<String>,
    val correctIndex: Int,
    val feedbackUz: String
)

data class StoryNodeItem(
    val id: String,
    val titleUz: String,
    val storyEn: String,
    val questionUz: String,
    val choices: List<Pair<String, Boolean>>,
    val explanationUz: String
)

data class DiagnosticItem(
    val id: String,
    val type: String, // "word", "sentence", "listen", "reply"
    val questionUz: String,
    val englishTarget: String,
    val options: List<String>,
    val correctOption: String
)

data class BugHunterItem(
    val id: String,
    val promptUz: String,
    val tokens: List<String>,
    val bugTokenIndex: Int,
    val fixOptions: List<String>,
    val correctFix: String,
    val explanationUz: String
)

data class SpeedRushItem(
    val id: String,
    val wordEn: String,
    val audioPromptEn: String,
    val correctMeaningUz: String,
    val optionsUz: List<String>
)

data class QuickPhraseOption(
    val phraseEn: String,
    val hintUz: String
)

data class RoleplayScenarioItem(
    val id: String,
    val titleUz: String,
    val titleEn: String,
    val characterName: String,
    val openingTutorUz: String,
    val openingEnglishEn: String,
    val quickPhrases: List<QuickPhraseOption>
)

data class CameraMissionItem(
    val id: String,
    val titleUz: String,
    val titleEn: String,
    val missionPromptUz: String,
    val hintUz: String,
    val targetConceptEn: String
)

data class AdventureMapMilestone(
    val id: String,
    val stepNumber: Int,
    val titleUz: String,
    val titleEn: String,
    val subtitleUz: String,
    val gameType: GameType,
    val xpReward: Int,
    val chestAfterId: String? = null,
    val chestXpReward: Int = 35
)

object SeedCurriculum {

    fun defaultSkills(): List<SkillAssessmentEntity> = SkillType.entries.map { skill ->
        SkillAssessmentEntity(
            skillType = skill.name,
            scorePercent = 0,
            evidenceCount = 0,
            confidence = 0f,
            lastEvidenceNoteUz = "Hali yetarli ma’lumot yo‘q"
        )
    }

    fun initialVocabulary(): List<VocabularyEntity> = listOf(
        // Unit 1: Greetings & Basics
        VocabularyEntity("u1_hello", "hello", "salom", "he-lo", "Hello! How are you today?", "Salom! Bugun ahvolingiz qanday?", 1, "NEW"),
        VocabularyEntity("u1_name", "name", "ism", "neym", "My name is Aziza.", "Mening ismim Aziza.", 1, "NEW"),
        VocabularyEntity("u1_morning", "morning", "ertalab", "mor-ning", "Good morning, teacher!", "Xayrli tong, ustoz!", 1, "NEW"),
        VocabularyEntity("u1_thank", "thank you", "rahmat", "thank yu", "Thank you for your help.", "Yordamingiz uchun rahmat.", 1, "NEW"),
        VocabularyEntity("u1_please", "please", "iltimos", "pliz", "Please speak slowly.", "Iltimos, sekinroq gapiring.", 1, "NEW"),
        VocabularyEntity("u1_understand", "understand", "tushunmoq", "an-der-stend", "I understand this lesson.", "Men bu darsni tushunyapman.", 1, "NEW"),
        VocabularyEntity("u1_learn", "learn", "o‘rganmoq", "lern", "I want to learn English.", "Men ingliz tilini o‘rganmoqchiman.", 1, "NEW"),
        VocabularyEntity("u1_today", "today", "bugun", "tu-dey", "Today I am ready to practice.", "Bugun mashq qilishga tayyorman.", 1, "NEW"),

        // Unit 2: Food, Water & Cafe
        VocabularyEntity("u2_water", "water", "suv", "vo-ter", "I want a glass of water.", "Men bir stakan suv xohlayman.", 2, "NEW"),
        VocabularyEntity("u2_tea", "tea", "choy", "ti", "Would you like green tea?", "Ko‘k choy xohlaysizmi?", 2, "NEW"),
        VocabularyEntity("u2_bread", "bread", "non", "bred", "We eat fresh bread every morning.", "Biz har kuni ertalab yangi non yeymiz.", 2, "NEW"),
        VocabularyEntity("u2_apple", "apple", "olma", "e-pl", "This red apple is sweet.", "Bu qizil olma shirin.", 2, "NEW"),
        VocabularyEntity("u2_want", "want", "xohlamoq", "vont", "I want to order lunch.", "Men tushlik buyurtma qilmoqchiman.", 2, "NEW"),
        VocabularyEntity("u2_menu", "menu", "menyu", "men-yu", "Can I see the menu, please?", "Menyuni ko‘rsam bo‘ladimi?", 2, "NEW"),
        VocabularyEntity("u2_bill", "bill", "hisob", "bil", "Excuse me, the bill please.", "Kechirasiz, hisobni bering.", 2, "NEW"),
        VocabularyEntity("u2_delicious", "delicious", "mazali", "di-li-shes", "The food is very delicious!", "Ovqat juda mazali!", 2, "NEW"),

        // Unit 3: Daily Routine & Home
        VocabularyEntity("u3_work", "work", "ishlamoq / ish", "vork", "I go to work at nine.", "Men soat to‘qqizda ishga boraman.", 3, "NEW"),
        VocabularyEntity("u3_home", "home", "uy", "houm", "I arrive home at six.", "Men soat oltida uyga kelaman.", 3, "NEW"),
        VocabularyEntity("u3_read", "read", "o‘qimoq", "rid", "I read a short book every evening.", "Men har kechqurun qisqa kitob o‘qiyman.", 3, "NEW"),
        VocabularyEntity("u3_write", "write", "yozmoq", "rayt", "Write three new sentences.", "Uchta yangi gap yozing.", 3, "NEW"),
        VocabularyEntity("u3_time", "time", "vaqt", "taym", "What time is it now?", "Hozir soat necha?", 3, "NEW"),
        VocabularyEntity("u3_friend", "friend", "do‘st", "frend", "My friend lives in Samarkand.", "Do‘stim Samarqandda yashaydi.", 3, "NEW"),
        VocabularyEntity("u3_help", "help", "yordam bermoq", "help", "Can you help me with this?", "Menga bunda yordam bera olasizmi?", 3, "NEW"),
        VocabularyEntity("u3_ready", "ready", "tayyor", "re-di", "Are you ready to speak?", "Gapirishga tayyormisiz?", 3, "NEW"),

        // Unit 4: Travel, Shop & Directions
        VocabularyEntity("u4_street", "street", "ko‘cha", "strit", "This street is very quiet.", "Bu ko‘cha juda tinch.", 4, "NEW"),
        VocabularyEntity("u4_bus", "bus", "avtobus", "bas", "I take the bus to school.", "Men maktabga avtobusda boraman.", 4, "NEW"),
        VocabularyEntity("u4_price", "price", "narx", "prays", "What is the price of this bag?", "Bu sumkaning narxi qancha?", 4, "NEW"),
        VocabularyEntity("u4_ticket", "ticket", "chipta", "ti-ket", "I need a train ticket.", "Menga poyezd chiptasi kerak.", 4, "NEW"),
        VocabularyEntity("u4_left", "left", "chap", "left", "Turn left at the next corner.", "Keyingi burilishda chapga buriling.", 4, "NEW"),
        VocabularyEntity("u4_right", "right", "o‘ng", "rayt", "The station is on your right.", "Bekat sizning o‘ng tomoningizda.", 4, "NEW"),
        VocabularyEntity("u4_hotel", "hotel", "mehmonxona", "hou-tel", "Our hotel is near the park.", "Mehmonxonamiz bog‘ yaqinida.", 4, "NEW"),
        VocabularyEntity("u4_question", "question", "savol", "kves-chen", "I have one quick question.", "Menda bitta qisqa savol bor.", 4, "NEW")
    )

    val sentencePuzzles: List<SentencePuzzleItem> = listOf(
        SentencePuzzleItem("sb_1", "«Men suv xohlayman» gapini tuzing", "I want water", listOf("water", "I", "want"), "Avval ega (I), keyin fe’l (want)"),
        SentencePuzzleItem("sb_2", "«Mening ismim Ali» gapini tuzing", "My name is Ali", listOf("is", "My", "Ali", "name"), "«My name» bilan boshlang"),
        SentencePuzzleItem("sb_3", "«Men ingliz tilini o‘rganyapman»", "I am learning English", listOf("English", "learning", "I", "am"), "«I am ...» qolipidan foydalaning"),
        SentencePuzzleItem("sb_4", "«Yordamingiz uchun rahmat»", "Thank you for your help", listOf("your", "Thank", "help", "you", "for"), "«Thank you» bilan boshlang"),
        SentencePuzzleItem("sb_5", "«Menyuni ko‘rsam bo‘ladimi?»", "Can I see the menu", listOf("menu", "I", "the", "Can", "see"), "Savol «Can I...» bilan boshlanadi"),
        SentencePuzzleItem("sb_6", "«Men har kuni o‘qiyman»", "I read every day", listOf("day", "I", "every", "read"), "Oxirida vaqt iborasi keladi")
    )

    val grammarQuestions: List<GrammarQuestionItem> = listOf(
        GrammarQuestionItem(
            id = "gr_1",
            ruleTitleUz = "«to be» fe’li: am / is / are",
            explanationUz = "«I» bilan har doim «am», «he/she/it» bilan «is», «you/we/they» bilan «are» ishlatiladi.",
            promptEn = "I ___ ready for my English lesson.",
            options = listOf("am", "is", "are"),
            correctIndex = 0,
            feedbackUz = "«I» olmoshi bilan doim «am» keladi: I am ready."
        ),
        GrammarQuestionItem(
            id = "gr_2",
            ruleTitleUz = "Hozirgi oddiy zamon (Present Simple)",
            explanationUz = "Odatiy harakatlarda «I/you/we/they» dan keyin fe’l o‘zgarishsiz keladi, «he/she» da esa -s qo‘shiladi.",
            promptEn = "My friend ___ green tea every morning.",
            options = listOf("drink", "drinks", "drinking"),
            correctIndex = 1,
            feedbackUz = "«My friend» (u) birlikda bo‘lgani uchun fe’lga -s qo‘shiladi: drinks."
        ),
        GrammarQuestionItem(
            id = "gr_3",
            ruleTitleUz = "Muloyim so‘rash: Can I ...?",
            explanationUz = "Biror narsa so‘rash uchun «Can I + fe’l» qolipi ishlatiladi.",
            promptEn = "___ I have a glass of water, please?",
            options = listOf("Can", "Am", "Does"),
            correctIndex = 0,
            feedbackUz = "Muloyim iltimos uchun «Can I have...» ishlatiladi."
        ),
        GrammarQuestionItem(
            id = "gr_4",
            ruleTitleUz = "Ko‘plik qo‘shimchasi",
            explanationUz = "Narsalarning ko‘pligini bildirish uchun odatda so‘z oxiriga -s qo‘shiladi.",
            promptEn = "I need two train ___ for tomorrow.",
            options = listOf("ticket", "tickets", "ticketing"),
            correctIndex = 1,
            feedbackUz = "«two» (ikkita) bo‘lgani uchun «tickets» ko‘plik shakli kerak."
        ),
        GrammarQuestionItem(
            id = "gr_5",
            ruleTitleUz = "Inkor gap: do not / does not",
            explanationUz = "«I» bilan inkor gap tuzishda «do not (don't)» ishlatiladi.",
            promptEn = "I ___ understand this difficult word.",
            options = listOf("don't", "doesn't", "am not"),
            correctIndex = 0,
            feedbackUz = "«understand» fe’li bilan «I don't understand» to‘g‘ri bo‘ladi."
        )
    )

    val storyNodes: List<StoryNodeItem> = listOf(
        StoryNodeItem(
            id = "st_1",
            titleUz = "1-bob: Toshkent kafesida",
            storyEn = "You enter a small cozy cafe in the morning. The waiter smiles and says: 'Good morning! What would you like to drink?'",
            questionUz = "Ofitsiantga qaysi javob eng to‘g‘ri va muloyim bo‘ladi?",
            choices = listOf(
                "Good morning! Can I have green tea, please?" to true,
                "Water now." to false,
                "Yesterday I sleep." to false
            ),
            explanationUz = "Salomlashib, «Can I have ..., please?» deyish tabiiy va muloyim inglizcha muloqotdir."
        ),
        StoryNodeItem(
            id = "st_2",
            titleUz = "2-bob: Yo‘l so‘rash",
            storyEn = "After tea, you walk outside and look for the train station. You see a kind person near the bus stop.",
            questionUz = "Vokzal qayerdaligini qanday so‘raysiz?",
            choices = listOf(
                "Excuse me, where is the train station?" to true,
                "Train station big price." to false,
                "I am a bus." to false
            ),
            explanationUz = "«Excuse me, where is ...?» — yo‘l so‘rashda eng ko‘p ishlatiladigan aniq qolip."
        ),
        StoryNodeItem(
            id = "st_3",
            titleUz = "3-bob: Chipta sotib olish",
            storyEn = "You reach the station. The clerk asks: 'Single or return ticket?' You want to go to Samarkand today.",
            questionUz = "Samarqandga bitta chipta so‘rash uchun nima deysiz?",
            choices = listOf(
                "One ticket to Samarkand, please." to true,
                "Samarkand is food." to false,
                "Turn left please." to false
            ),
            explanationUz = "«One ticket to [shahar], please.» aniq va tushunarli javob."
        )
    )

    val diagnosticItems: List<DiagnosticItem> = listOf(
        DiagnosticItem(
            id = "diag_1",
            type = "word",
            questionUz = "«water» so‘zining o‘zbekcha ma’nosi nima?",
            englishTarget = "water",
            options = listOf("suv", "non", "kitob"),
            correctOption = "suv"
        ),
        DiagnosticItem(
            id = "diag_2",
            type = "sentence",
            questionUz = "Qaysi inglizcha gap to‘g‘ri tuzilgan?",
            englishTarget = "I want tea",
            options = listOf("I want tea.", "Tea want I.", "I wanting tea."),
            correctOption = "I want tea."
        ),
        DiagnosticItem(
            id = "diag_3",
            type = "listen",
            questionUz = "Tinglab ko‘ring: «Good morning! How are you?» nimani anglatadi?",
            englishTarget = "Good morning! How are you?",
            options = listOf("Xayrli tong! Ahvolingiz qanday?", "Kechirasiz, hisobni bering.", "Men uyga ketyapman."),
            correctOption = "Xayrli tong! Ahvolingiz qanday?"
        ),
        DiagnosticItem(
            id = "diag_4",
            type = "reply",
            questionUz = "Agar ustoz «What is your name?» desa, qanday javob berasiz?",
            englishTarget = "What is your name?",
            options = listOf("My name is ...", "I am water.", "Turn right."),
            correctOption = "My name is ..."
        )
    )

    val bugHunterItems: List<BugHunterItem> = listOf(
        BugHunterItem(
            id = "bh_1",
            promptUz = "Gapdagi xato so‘zni bosib, to‘g‘ri shaklini tanlang:",
            tokens = listOf("I", "wants", "a", "glass", "of", "water."),
            bugTokenIndex = 1,
            fixOptions = listOf("want", "wanting", "wanted"),
            correctFix = "want",
            explanationUz = "«I» olmoshi bilan hozirgi oddiy zamonda fe’lga -s qo‘shilmaydi: I want."
        ),
        BugHunterItem(
            id = "bh_2",
            promptUz = "Yashirin grammatik xatoni ovlang!",
            tokens = listOf("She", "am", "very", "happy", "today."),
            bugTokenIndex = 1,
            fixOptions = listOf("is", "are", "be"),
            correctFix = "is",
            explanationUz = "«She / he / it» bilan doim «is» ishlatiladi: She is very happy."
        ),
        BugHunterItem(
            id = "bh_3",
            promptUz = "Qaysi so‘z xato yozilgan? Toping va tuzating!",
            tokens = listOf("My", "friend", "go", "to", "school", "by", "bus."),
            bugTokenIndex = 2,
            fixOptions = listOf("goes", "going", "gone"),
            correctFix = "goes",
            explanationUz = "«My friend» (u — 3-shaxs birlik) bo‘lgani uchun fe’lga -es qo‘shiladi: goes."
        ),
        BugHunterItem(
            id = "bh_4",
            promptUz = "Ko‘plik shaklida xato bor — ovlang!",
            tokens = listOf("I", "need", "two", "train", "ticket", "please."),
            bugTokenIndex = 4,
            fixOptions = listOf("tickets", "ticketed", "ticketing"),
            correctFix = "tickets",
            explanationUz = "«two» (ikkita) bo‘lgani uchun «tickets» ko‘plik shakli ishlatiladi."
        ),
        BugHunterItem(
            id = "bh_5",
            promptUz = "Inkor gapdagi xatoni toping:",
            tokens = listOf("I", "doesn't", "understand", "this", "question."),
            bugTokenIndex = 1,
            fixOptions = listOf("don't", "isn't", "aren't"),
            correctFix = "don't",
            explanationUz = "«I» bilan inkorda doim «don't» (do not) ishlatiladi."
        ),
        BugHunterItem(
            id = "bh_6",
            promptUz = "Suhbatdagi noaniq so‘zni tuzating:",
            tokens = listOf("Can", "I", "seeing", "the", "menu", "please?"),
            bugTokenIndex = 2,
            fixOptions = listOf("see", "saw", "seen"),
            correctFix = "see",
            explanationUz = "«Can I ...?» dan keyin fe’lning oddiy shakli (see) keladi."
        )
    )

    val speedRushItems: List<SpeedRushItem> = listOf(
        SpeedRushItem("sr_1", "water", "I want cold water.", "suv", listOf("suv", "non", "choy", "olma")),
        SpeedRushItem("sr_2", "ticket", "One train ticket, please.", "chipta", listOf("ko‘cha", "chipta", "hisob", "mehmonxona")),
        SpeedRushItem("sr_3", "delicious", "This food is delicious!", "mazali", listOf("mazali", "qiyin", "tezkor", "chap")),
        SpeedRushItem("sr_4", "morning", "Good morning, friend!", "ertalab", listOf("kechqurun", "ertalab", "bugun", "vaqt")),
        SpeedRushItem("sr_5", "understand", "I understand everything.", "tushunmoq", listOf("o‘qimoq", "yozmoq", "tushunmoq", "xohlamoq")),
        SpeedRushItem("sr_6", "left", "Turn left at the corner.", "chap", listOf("o‘ng", "chap", "uy", "do‘st")),
        SpeedRushItem("sr_7", "price", "What is the price?", "narx", listOf("narx", "savol", "menyu", "avtobus")),
        SpeedRushItem("sr_8", "ready", "Are you ready to play?", "tayyor", listOf("tayyor", "yangi", "shirin", "tinch"))
    )

    val roleplayScenarios: List<RoleplayScenarioItem> = listOf(
        RoleplayScenarioItem(
            id = "cafe",
            titleUz = "Kafe",
            titleEn = "Cafe",
            characterName = "Barista Amir",
            openingTutorUz = "Siz Toshkentdagi shinam kafedasiz! Barista sizga jilmayib inglizcha murojaat qildi.",
            openingEnglishEn = "Welcome to UzEng Cafe! What would you like to drink today?",
            quickPhrases = listOf(
                QuickPhraseOption("Hello! Can I have green tea, please?", "Salom! Ko‘k choy olsam bo‘ladimi?"),
                QuickPhraseOption("I would like water and fresh bread.", "Menga suv va yangi non bering."),
                QuickPhraseOption("Can I see the menu, please?", "Menyuni ko‘rsam bo‘ladimi?")
            )
        ),
        RoleplayScenarioItem(
            id = "airport",
            titleUz = "Aeroport",
            titleEn = "Airport",
            characterName = "Agent Laylo",
            openingTutorUz = "Siz xalqaro aeroportdasiz. Ro‘yxatdan o‘tish xodimi chiptangizni so‘rayapti!",
            openingEnglishEn = "Good morning! May I see your passport and ticket, please?",
            quickPhrases = listOf(
                QuickPhraseOption("Here is my ticket to London.", "Mana Londonga chiptam."),
                QuickPhraseOption("Where is gate number five?", "Beshinchi darvoza qayerda?"),
                QuickPhraseOption("Thank you! Have a nice day.", "Rahmat! Kuningiz xayrli o‘tsin.")
            )
        ),
        RoleplayScenarioItem(
            id = "shop",
            titleUz = "Do‘kon",
            titleEn = "Shop",
            characterName = "Sotuvchi Tim",
            openingTutorUz = "Siz kitob va sovg‘alar do‘konidasiz. Narx va rangni inglizcha so‘rab ko‘ring!",
            openingEnglishEn = "Hi there! Can I help you find something today?",
            quickPhrases = listOf(
                QuickPhraseOption("What is the price of this notebook?", "Bu daftarning narxi qancha?"),
                QuickPhraseOption("Do you have a blue pen?", "Sizda ko‘k ruchka bormi?"),
                QuickPhraseOption("I want to buy this one, please.", "Men shuni sotib olmoqchiman.")
            )
        ),
        RoleplayScenarioItem(
            id = "adventure",
            titleUz = "Sarguzasht",
            titleEn = "Adventure",
            characterName = "Yo‘lboshchi Leo",
            openingTutorUz = "Siz Samarqand bo‘ylab sayohatdasiz! Sayyoh do‘stingizga yo‘l ko‘rsating.",
            openingEnglishEn = "Excuse me! Can you help me find the nearest bus stop?",
            quickPhrases = listOf(
                QuickPhraseOption("Turn left at the next street.", "Keyingi ko‘chada chapga buriling."),
                QuickPhraseOption("The hotel is on your right.", "Mehmonxona sizning o‘ngingizda."),
                QuickPhraseOption("Follow me, I can show you!", "Ortimdan yuring, ko‘rsatib beraman!")
            )
        )
    )

    val cameraMissions: List<CameraMissionItem> = listOf(
        CameraMissionItem(
            id = "cam_1",
            titleUz = "Stoldagi o‘quv qurollari",
            titleEn = "Study Gear Hunter",
            missionPromptUz = "Kamera orqali stolingizdagi 1-2 ta o‘quv buyumini (kitob, daftar, ruchka yoki stakan) ko‘rsating!",
            hintUz = "AI buyumlarni inglizcha nomlab, talaffuz va XP beradi.",
            targetConceptEn = "book, pen, notebook, cup"
        ),
        CameraMissionItem(
            id = "cam_2",
            titleUz = "Daftarga gap yozing",
            titleEn = "Notebook Sentence Check",
            missionPromptUz = "Qog‘oz yoki daftarga inglizcha «I want water» yoki «My name is ...» deb yozib kamerada ko‘rsating!",
            hintUz = "AI qo‘lyozmangizni o‘qib, xatosini tekshiradi.",
            targetConceptEn = "I want water / My name is ..."
        ),
        CameraMissionItem(
            id = "cam_3",
            titleUz = "Ranglar missiyasi",
            titleEn = "Color Explorer",
            missionPromptUz = "Atrofingizdagi ko‘k (blue), yashil (green) yoki qizil (red) rangli biror buyumni rasmga oling!",
            hintUz = "Rang va buyum nomidan inglizcha gap tuzamiz.",
            targetConceptEn = "red, blue, green object"
        )
    )

    val adventureMilestones: List<AdventureMapMilestone> = listOf(
        AdventureMapMilestone(
            id = "node_1",
            stepNumber = 1,
            titleUz = "Kafedagi ilk qadam",
            titleEn = "Cafe Kickoff",
            subtitleUz = "Tezkor Kombo Arena",
            gameType = GameType.SPEED_RUSH,
            xpReward = 25,
            chestAfterId = "chest_welcome",
            chestXpReward = 35
        ),
        AdventureMapMilestone(
            id = "node_2",
            stepNumber = 2,
            titleUz = "Xato Ovchisi missiyasi",
            titleEn = "Bug Hunter Mission",
            subtitleUz = "Gapdagi xatoni ovla",
            gameType = GameType.BUG_HUNTER,
            xpReward = 30
        ),
        AdventureMapMilestone(
            id = "node_3",
            stepNumber = 3,
            titleUz = "Jonli Rolli Sarguzasht",
            titleEn = "AI Roleplay Quest",
            subtitleUz = "Kafe / Aeroport suhbati",
            gameType = GameType.ROLEPLAY_QUEST,
            xpReward = 40,
            chestAfterId = "chest_mid_journey",
            chestXpReward = 50
        ),
        AdventureMapMilestone(
            id = "node_4",
            stepNumber = 4,
            titleUz = "Gap quruvchi ustaxona",
            titleEn = "Sentence Forge",
            subtitleUz = "So‘zlardan gap tuzish",
            gameType = GameType.SENTENCE_BUILDER,
            xpReward = 25
        ),
        AdventureMapMilestone(
            id = "node_5",
            stepNumber = 5,
            titleUz = "Kamera Missiyasi",
            titleEn = "Camera Explorer",
            subtitleUz = "Atrofni inglizcha kashf et",
            gameType = GameType.CAMERA_MISSION,
            xpReward = 40
        ),
        AdventureMapMilestone(
            id = "node_6",
            stepNumber = 6,
            titleUz = "Sarguzasht Boss sinovi",
            titleEn = "Story Boss Quest",
            subtitleUz = "Toshkent — Samarqand hikoyasi",
            gameType = GameType.STORY_ADVENTURE,
            xpReward = 50
        )
    )
}
