package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.model.LanguagePolicyGuard
import com.example.core.model.MemoryFactCategory
import com.example.core.model.MemoryFactUpdate
import com.example.core.model.SkillType
import com.example.core.model.TeacherAnimState
import com.example.core.model.TutorAssessmentPayload
import com.example.core.model.TutorCheckpointPayload
import com.example.core.model.TutorEmotion
import com.example.core.model.TutorStructuredResponse
import com.example.core.model.TutorTaskPayload
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiTutorService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiTutorService {

    private val tutorResponseSchema = Schema.obj(
        properties = mapOf(
            "language" to Schema.enumeration(
                values = listOf("uz", "en"),
                description = "Primary explanation language, always uz or en"
            ),
            "teacher_state" to Schema.enumeration(
                values = listOf(
                    "teacher_speaking",
                    "answer_correct",
                    "answer_retry",
                    "lesson_completed"
                ),
                description = "Avatar animation reaction state"
            ),
            "emotion" to Schema.enumeration(
                values = listOf("calm", "happy", "encouraging", "thinking", "serious", "proud"),
                description = "Expressive facial emotion matching tone"
            ),
            "message" to Schema.string(
                description = "Clear explanation or guidance for learner in Uzbek (Latin) or English"
            ),
            "english_prompt" to Schema.string(
                description = "Short English sentence or phrase to speak aloud; empty if none",
                nullable = true
            ),
            "task" to Schema.obj(
                properties = mapOf(
                    "type" to Schema.string("Task type e.g. vision_check, pdf_study, sentence_builder, speak"),
                    "objective" to Schema.string("Clear single objective in Uzbek"),
                    "target_word_en" to Schema.string("Optional focus English word", nullable = true),
                    "completion_rule" to Schema.string("Measurable completion condition in Uzbek")
                ),
                optionalProperties = listOf("target_word_en")
            ),
            "assessment" to Schema.obj(
                properties = mapOf(
                    "skill" to Schema.enumeration(
                        values = listOf("VOCABULARY", "GRAMMAR", "SPEAKING", "LISTENING", "READING", "WRITING")
                    ),
                    "is_correct" to Schema.boolean("Whether learner response/work was correct", nullable = true),
                    "confidence" to Schema.double("Confidence 0.0 to 1.0"),
                    "error_category" to Schema.string("Error category if incorrect", nullable = true),
                    "correction" to Schema.string("Corrected form/solution if applicable", nullable = true),
                    "explanation_uz" to Schema.string("Brief Uzbek explanation", nullable = true)
                ),
                optionalProperties = listOf("is_correct", "error_category", "correction", "explanation_uz")
            ),
            "checkpoint" to Schema.obj(
                properties = mapOf(
                    "activity_id" to Schema.string("Activity identifier"),
                    "step" to Schema.integer("Step number"),
                    "next_action" to Schema.string("wait_for_answer or next_stage")
                )
            ),
            "memory_updates" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(
                            values = listOf("STRENGTH", "WEAKNESS", "LEARNING_STYLE", "COVERED_TOPIC")
                        ),
                        "fact_text" to Schema.string("Short durable observation about the learner in Uzbek")
                    )
                ),
                description = "Durable memory facts discovered about learner",
                nullable = true
            )
        ),
        optionalProperties = listOf("english_prompt", "memory_updates")
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(TutorPrompts.MASTER_SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tutorResponseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private suspend fun streamStructuredJson(
        inputContent: Content,
        onPartialText: ((String) -> Unit)? = null
    ): String = runWithFallback { model ->
        val buffer = StringBuilder()
        model.generateContentStream(inputContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartialText?.invoke(buffer.toString())
            }
        }
        buffer.toString()
    }

    suspend fun requestStructuredTurn(
        prompt: String,
        userInput: String = "",
        imageBitmap: Bitmap? = null,
        pdfBytes: ByteArray? = null,
        onStreamProgress: ((String) -> Unit)? = null
    ): Result<TutorStructuredResponse> {
        if (LanguagePolicyGuard.detectDisallowedUserInput(userInput)) {
            return Result.success(
                TutorStructuredResponse(
                    language = "uz",
                    teacherState = TeacherAnimState.ANSWER_RETRY,
                    emotion = TutorEmotion.ENCOURAGING,
                    message = LanguagePolicyGuard.REFUSAL_MESSAGE_UZ,
                    englishPrompt = "Let's practice in English or Uzbek!",
                    task = TutorTaskPayload(
                        type = "language_policy",
                        objective = "O‘zbek yoki ingliz tilida javob berish",
                        completionRule = "O‘quvchi o‘zbek yoki ingliz tilida yozadi"
                    )
                )
            )
        }

        val inputContent = content {
            if (imageBitmap != null) {
                image(imageBitmap)
            }
            if (pdfBytes != null && pdfBytes.isNotEmpty()) {
                inlineData(bytes = pdfBytes, mimeType = "application/pdf")
            }
            text(prompt)
        }

        return try {
            var rawJson = streamStructuredJson(inputContent, onStreamProgress)
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI model bo‘sh javob qaytardi."))
            }

            var parsed = parseResponseJson(rawJson)
            val combinedText = listOf(
                parsed.message,
                parsed.englishPrompt,
                parsed.assessment?.explanationUz.orEmpty(),
                parsed.task?.objective.orEmpty()
            ).joinToString(" ")

            if (!LanguagePolicyGuard.isAllowedText(combinedText)) {
                Log.w(TAG, "LanguagePolicyGuard caught disallowed script/language; regenerating once.")
                val strictContent = content {
                    if (imageBitmap != null) image(imageBitmap)
                    if (pdfBytes != null && pdfBytes.isNotEmpty()) {
                        inlineData(bytes = pdfBytes, mimeType = "application/pdf")
                    }
                    text("$prompt\n\nDIQQAT: Avvalgi javobda ruxsat etilmagan til belgilari aniqlandi. FAQAT o‘zbek (lotin) va ingliz tillarida javob ber!")
                }
                rawJson = streamStructuredJson(strictContent, null)
                parsed = parseResponseJson(rawJson)
                val rechecked = listOf(parsed.message, parsed.englishPrompt).joinToString(" ")
                if (!LanguagePolicyGuard.isAllowedText(rechecked)) {
                    parsed = parsed.copy(
                        message = LanguagePolicyGuard.SAFE_FALLBACK_UZ,
                        englishPrompt = "Let's continue learning step by step.",
                        assessment = parsed.assessment?.copy(
                            explanationUz = LanguagePolicyGuard.REFUSAL_MESSAGE_UZ
                        )
                    )
                }
            }

            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out after fallback", e)
            Result.failure(Exception("AI javobi vaqti tugadi. Internet aloqasini tekshirib qayta urinib ko‘ring.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI xizmatida xatolik yuz berdi.", e))
        }
    }

    suspend fun generateMiniGameFromMaterial(
        materialTitle: String,
        learnerContext: String,
        imageBitmap: Bitmap? = null,
        pdfBytes: ByteArray? = null
    ): Result<List<com.example.data.local.BugHunterItem>> {
        val miniGameSchema = Schema.obj(
            properties = mapOf(
                "rounds" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "prompt_uz" to Schema.string("Short Uzbek prompt"),
                            "tokens" to Schema.array(items = Schema.string("Word token")),
                            "bug_token_index" to Schema.integer("0-based index of buggy token"),
                            "fix_options" to Schema.array(items = Schema.string("3 fix options")),
                            "correct_fix" to Schema.string("Correct replacement word"),
                            "explanation_uz" to Schema.string("Short Uzbek explanation")
                        )
                    )
                )
            )
        )

        val prompt = TutorPrompts.buildMaterialMiniGamePrompt(materialTitle, learnerContext)
        val inputContent = content {
            if (imageBitmap != null) image(imageBitmap)
            if (pdfBytes != null && pdfBytes.isNotEmpty()) {
                inlineData(bytes = pdfBytes, mimeType = "application/pdf")
            }
            text(prompt)
        }

        return try {
            val rawJson = runWithFallback { baseModel ->
                val customModel = Firebase.ai.generativeModel(
                    modelName = "gemini-4-hydrogen",
                    systemInstruction = content { text(TutorPrompts.MASTER_SYSTEM_PROMPT) },
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                        responseSchema = miniGameSchema
                        maxOutputTokens = 2048
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = ThinkingLevel.LOW
                        }
                    }
                )
                val targetModel = if (baseModel === fallbackModel) {
                    Firebase.ai.generativeModel(
                        modelName = "gemini-3.5-flash-lite",
                        systemInstruction = content { text(TutorPrompts.MASTER_SYSTEM_PROMPT) },
                        generationConfig = generationConfig {
                            responseMimeType = "application/json"
                            responseSchema = miniGameSchema
                            maxOutputTokens = 2048
                            thinkingConfig = thinkingConfig {
                                thinkingLevel = ThinkingLevel.MINIMAL
                            }
                        }
                    )
                } else {
                    customModel
                }
                val resp = targetModel.generateContent(inputContent)
                resp.text.orEmpty()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Mini-o‘yin yaratishda bo‘sh javob keldi."))
            }

            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("rounds") ?: return Result.failure(IllegalStateException("Raundlar topilmadi."))
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val promptUz = LanguagePolicyGuard.sanitizeTutorMessage(
                        obj.optString("prompt_uz", "Materialdagi xatoni toping:"),
                        "Materialdagi xatoni toping:"
                    ).first
                    val tokensJson = obj.optJSONArray("tokens") ?: continue
                    val tokens = buildList {
                        for (t in 0 until tokensJson.length()) {
                            val tok = tokensJson.optString(t).trim()
                            if (tok.isNotEmpty()) add(tok)
                        }
                    }
                    if (tokens.size < 3) continue
                    val bugIdx = obj.optInt("bug_token_index", 0).coerceIn(0, tokens.lastIndex)
                    val correctFix = obj.optString("correct_fix", "").trim()
                    val optionsJson = obj.optJSONArray("fix_options")
                    val rawOptions = buildList {
                        if (optionsJson != null) {
                            for (o in 0 until optionsJson.length()) {
                                val opt = optionsJson.optString(o).trim()
                                if (opt.isNotEmpty()) add(opt)
                            }
                        }
                    }.distinct().toMutableList()
                    if (correctFix.isBlank()) continue
                    if (correctFix !in rawOptions) rawOptions.add(0, correctFix)
                    val explanationUz = LanguagePolicyGuard.sanitizeTutorMessage(
                        obj.optString("explanation_uz", "To‘g‘ri shaklini tanlang."),
                        "To‘g‘ri shaklini tanlang."
                    ).first
                    if (!LanguagePolicyGuard.isAllowedText(tokens.joinToString(" ") + " " + explanationUz)) {
                        continue
                    }
                    add(
                        com.example.data.local.BugHunterItem(
                            id = "ai_bh_$i",
                            promptUz = promptUz,
                            tokens = tokens,
                            bugTokenIndex = bugIdx,
                            fixOptions = rawOptions.take(3),
                            correctFix = correctFix,
                            explanationUz = explanationUz
                        )
                    )
                }
            }
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("Material asosida o‘yin raundlarini ajratib bo‘lmadi."))
            } else {
                Result.success(parsed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Mini-game generation from material failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Materialdan mini-o‘yin yasab bo‘lmadi.", e))
        }
    }

    private fun parseResponseJson(jsonString: String): TutorStructuredResponse {
        val root = JSONObject(jsonString)
        val lang = if (root.optString("language", "uz") == "en") "en" else "uz"
        val state = TeacherAnimState.fromWire(root.optString("teacher_state", "teacher_speaking"))
        val emotion = TutorEmotion.fromWire(root.optString("emotion", "calm"))
        val rawMsg = root.optString("message", LanguagePolicyGuard.SAFE_FALLBACK_UZ)
        val (safeMsg, _) = LanguagePolicyGuard.sanitizeTutorMessage(rawMsg)
        val englishPrompt = root.optString("english_prompt", "").let {
            if (it == "null") "" else LanguagePolicyGuard.sanitizeTutorMessage(it, "").first
        }

        val taskObj = root.optJSONObject("task")
        val task = taskObj?.let {
            TutorTaskPayload(
                type = it.optString("type", "practice"),
                objective = LanguagePolicyGuard.sanitizeTutorMessage(it.optString("objective", ""), "").first,
                targetWordEn = it.optString("target_word_en", "").takeIf { w -> w != "null" }.orEmpty(),
                completionRule = LanguagePolicyGuard.sanitizeTutorMessage(it.optString("completion_rule", ""), "").first
            )
        }

        val assessObj = root.optJSONObject("assessment")
        val assessment = assessObj?.let {
            val hasIsCorrect = it.has("is_correct") && !it.isNull("is_correct")
            TutorAssessmentPayload(
                skill = SkillType.fromWire(it.optString("skill", "VOCABULARY")),
                confidence = it.optDouble("confidence", 0.7).toFloat().coerceIn(0f, 1f),
                isCorrect = if (hasIsCorrect) it.optBoolean("is_correct") else null,
                errorCategory = it.optString("error_category", "").takeIf { s -> s != "null" }.orEmpty(),
                correction = it.optString("correction", "").takeIf { s -> s != "null" }.orEmpty(),
                explanationUz = LanguagePolicyGuard.sanitizeTutorMessage(
                    it.optString("explanation_uz", "").takeIf { s -> s != "null" }.orEmpty(),
                    ""
                ).first
            )
        }

        val cpObj = root.optJSONObject("checkpoint")
        val checkpoint = cpObj?.let {
            TutorCheckpointPayload(
                activityId = it.optString("activity_id", "lesson_step"),
                step = it.optInt("step", 1),
                nextAction = it.optString("next_action", "wait_for_answer")
            )
        }

        val memArray = root.optJSONArray("memory_updates")
        val memoryUpdates = buildList {
            if (memArray != null) {
                for (i in 0 until memArray.length()) {
                    val obj = memArray.optJSONObject(i) ?: continue
                    val cat = runCatching {
                        MemoryFactCategory.valueOf(obj.optString("category", "COVERED_TOPIC"))
                    }.getOrDefault(MemoryFactCategory.COVERED_TOPIC)
                    val fact = LanguagePolicyGuard.sanitizeTutorMessage(obj.optString("fact_text", ""), "").first
                    if (fact.isNotBlank()) {
                        add(MemoryFactUpdate(cat, fact))
                    }
                }
            }
        }

        return TutorStructuredResponse(
            language = lang,
            teacherState = state,
            emotion = emotion,
            message = safeMsg,
            englishPrompt = englishPrompt,
            task = task,
            assessment = assessment,
            checkpoint = checkpoint,
            memoryUpdates = memoryUpdates
        )
    }
}
