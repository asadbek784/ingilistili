package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.TutorPersona
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "uzeng_preferences")

data class UserPreferencesState(
    val uiLanguage: AppLanguage = AppLanguage.UZ,
    val ttsSpeed: Float = 0.95f,
    val ttsPitch: Float = 1.0f,
    val voiceLocaleTag: String = "en-US", // Strictly en-US / en-GB / uz-UZ
    val naturalVoiceMode: Boolean = true,
    val tutorPersona: TutorPersona = TutorPersona.FRIENDLY,
    val preferredSessionMinutes: Int = 30,
    val textScale: Float = 1.0f,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val extendedLimitOptIn: Boolean = false,
    val audioStorageEnabled: Boolean = false,
    val totalXp: Int = 0,
    val streakDays: Int = 1,
    val energyHearts: Int = 5,
    val openedChestIds: Set<String> = emptySet(),
    val completedMapNodes: Set<String> = emptySet()
) {
    val playerLevel: Int
        get() = (totalXp / 100) + 1
}

class PreferencesManager(private val context: Context) {

    private object Keys {
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val NATURAL_VOICE_MODE = booleanPreferencesKey("natural_voice_mode")
        val TUTOR_PERSONA = stringPreferencesKey("tutor_persona")
        val PREFERRED_SESSION_MINUTES = intPreferencesKey("preferred_session_minutes")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val EXTENDED_LIMIT_OPT_IN = booleanPreferencesKey("extended_limit_opt_in")
        val AUDIO_STORAGE_ENABLED = booleanPreferencesKey("audio_storage_enabled")
        val TOTAL_XP = intPreferencesKey("total_xp")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
        val ENERGY_HEARTS = intPreferencesKey("energy_hearts")
        val OPENED_CHEST_IDS = stringSetPreferencesKey("opened_chest_ids")
        val COMPLETED_MAP_NODES = stringSetPreferencesKey("completed_map_nodes")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        val lang = AppLanguage.fromCode(prefs[Keys.UI_LANGUAGE])
        val rawVoice = prefs[Keys.VOICE_LOCALE] ?: "en-US"
        val safeVoice = if (rawVoice in listOf("en-US", "en-GB", "uz-UZ")) rawVoice else "en-US"
        UserPreferencesState(
            uiLanguage = lang,
            ttsSpeed = (prefs[Keys.TTS_SPEED] ?: 0.95f).coerceIn(0.70f, 1.40f),
            ttsPitch = (prefs[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.75f, 1.35f),
            voiceLocaleTag = safeVoice,
            naturalVoiceMode = prefs[Keys.NATURAL_VOICE_MODE] ?: true,
            tutorPersona = TutorPersona.fromWire(prefs[Keys.TUTOR_PERSONA]),
            preferredSessionMinutes = (prefs[Keys.PREFERRED_SESSION_MINUTES] ?: 30).coerceIn(10, 120),
            textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0f).coerceIn(0.9f, 1.25f),
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 19,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            extendedLimitOptIn = prefs[Keys.EXTENDED_LIMIT_OPT_IN] ?: false,
            audioStorageEnabled = prefs[Keys.AUDIO_STORAGE_ENABLED] ?: false,
            totalXp = (prefs[Keys.TOTAL_XP] ?: 0).coerceAtLeast(0),
            streakDays = (prefs[Keys.STREAK_DAYS] ?: 1).coerceAtLeast(1),
            energyHearts = (prefs[Keys.ENERGY_HEARTS] ?: 5).coerceIn(0, 5),
            openedChestIds = prefs[Keys.OPENED_CHEST_IDS] ?: emptySet(),
            completedMapNodes = prefs[Keys.COMPLETED_MAP_NODES] ?: emptySet()
        )
    }

    suspend fun setUiLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.UI_LANGUAGE] = language.code }
    }

    suspend fun setTtsSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.TTS_SPEED] = speed.coerceIn(0.70f, 1.40f) }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.dataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.75f, 1.35f) }
    }

    suspend fun setVoiceLocale(localeTag: String) {
        val safe = if (localeTag in listOf("en-US", "en-GB", "uz-UZ")) localeTag else "en-US"
        context.dataStore.edit { it[Keys.VOICE_LOCALE] = safe }
    }

    suspend fun setNaturalVoiceMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NATURAL_VOICE_MODE] = enabled }
    }

    suspend fun setTutorPersona(persona: TutorPersona) {
        context.dataStore.edit { it[Keys.TUTOR_PERSONA] = persona.wireName }
    }

    suspend fun setPreferredSessionMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.PREFERRED_SESSION_MINUTES] = minutes.coerceIn(10, 120) }
    }

    suspend fun setTextScale(scale: Float) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.9f, 1.25f) }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setExtendedLimitOptIn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EXTENDED_LIMIT_OPT_IN] = enabled }
    }

    suspend fun awardXp(xpDelta: Int) {
        if (xpDelta <= 0) return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        context.dataStore.edit { prefs ->
            val currentXp = (prefs[Keys.TOTAL_XP] ?: 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_XP] = currentXp + xpDelta
            val prevDate = prefs[Keys.LAST_ACTIVE_DATE]
            val currentStreak = (prefs[Keys.STREAK_DAYS] ?: 1).coerceAtLeast(1)
            if (prevDate != null && prevDate != today) {
                prefs[Keys.STREAK_DAYS] = currentStreak + 1
            } else if (prevDate == null) {
                prefs[Keys.STREAK_DAYS] = currentStreak
            }
            prefs[Keys.LAST_ACTIVE_DATE] = today
        }
    }

    suspend fun adjustEnergyHearts(delta: Int) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ENERGY_HEARTS] ?: 5).coerceIn(0, 5)
            prefs[Keys.ENERGY_HEARTS] = (current + delta).coerceIn(1, 5)
        }
    }

    suspend fun openMysteryChest(chestId: String, bonusXp: Int, bonusEnergy: Int) {
        context.dataStore.edit { prefs ->
            val opened = prefs[Keys.OPENED_CHEST_IDS] ?: emptySet()
            if (chestId !in opened) {
                prefs[Keys.OPENED_CHEST_IDS] = opened + chestId
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + bonusXp
                val curEnergy = (prefs[Keys.ENERGY_HEARTS] ?: 5).coerceIn(0, 5)
                prefs[Keys.ENERGY_HEARTS] = (curEnergy + bonusEnergy).coerceIn(1, 5)
            }
        }
    }

    suspend fun markMapNodeCompleted(nodeId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_MAP_NODES] ?: emptySet()
            prefs[Keys.COMPLETED_MAP_NODES] = current + nodeId
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
