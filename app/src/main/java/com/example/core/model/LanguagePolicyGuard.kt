package com.example.core.model

/**
 * Enforces the mandatory product rule:
 * AI and user-facing tutor content must ONLY use Uzbek (Latin) and English.
 * Blocks Cyrillic (Russian/etc.), Arabic, CJK, Turkish-only letters, and common non-uz/en phrases.
 */
object LanguagePolicyGuard {

    const val REFUSAL_MESSAGE_UZ =
        "Men faqat o‘zbek va ingliz tillarida yordam bera olaman."

    const val SAFE_FALLBACK_UZ =
        "Keling, o‘zbek va ingliz tillarida davom etamiz. Oddiy inglizcha gap tuzishga tayyormisiz?"

    private val DISALLOWED_SCRIPT_REGEX = Regex(
        "[\\u0400-\\u04FF\\u0500-\\u052F\\u0600-\\u06FF\\u0750-\\u077F\\u0900-\\u097F\\u4E00-\\u9FFF\\u3040-\\u30FF\\uAC00-\\uD7AF\\u0370-\\u03FF]"
    )

    // Turkish-specific letters not present in Uzbek Latin or English
    private val TURKISH_ONLY_CHARS = Regex("[ğĞşŞıİçÇöÖüÜ]")

    private val DISALLOWED_FOREIGN_MARKERS = listOf(
        "privet", "spasibo", "kak dela", "khorosho", "pozhaluysta", "ponyatno",
        "merhaba", "nasilsin", "tesekkur", "lutfen", "turkce", "gunaydin",
        "shukran", "marhaba", "habibi", "salam alaykum",
        "bonjour", "merci", "comment allez", "hola", "gracias", "buenos dias",
        "guten tag", "danke", "wie geht"
    )

    fun isAllowedText(text: String): Boolean {
        if (text.isBlank()) return true
        if (DISALLOWED_SCRIPT_REGEX.containsMatchIn(text)) return false
        if (TURKISH_ONLY_CHARS.containsMatchIn(text)) return false

        val normalized = text.lowercase()
        if (DISALLOWED_FOREIGN_MARKERS.any { marker ->
                Regex("\\b${Regex.escape(marker)}\\b").containsMatchIn(normalized)
            }
        ) {
            return false
        }
        return true
    }

    fun sanitizeTutorMessage(text: String, fallback: String = SAFE_FALLBACK_UZ): Pair<String, Boolean> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return fallback to false
        return if (isAllowedText(trimmed)) {
            trimmed to true
        } else {
            fallback to false
        }
    }

    fun detectDisallowedUserInput(userInput: String): Boolean {
        if (userInput.isBlank()) return false
        return !isAllowedText(userInput)
    }
}
