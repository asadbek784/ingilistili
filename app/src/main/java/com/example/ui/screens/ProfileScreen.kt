package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AppLanguage
import com.example.core.model.TutorPersona
import com.example.data.local.UserPreferencesState
import com.example.data.local.UserProfileEntity
import com.example.ui.components.PlayfulTactileButton
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDark
import com.example.ui.theme.AccentTealLight
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.BrandPrimaryLight
import com.example.ui.theme.SemanticError
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    profile: UserProfileEntity?,
    preferences: UserPreferencesState,
    onSetUiLanguage: (AppLanguage) -> Unit,
    onSetTutorPersona: (TutorPersona) -> Unit,
    onSetPreferredSessionMinutes: (Int) -> Unit,
    onUpdateDailyGoal: (minutes: Int, optIn120: Boolean) -> Unit,
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onSetTtsSpeed: (Float) -> Unit,
    onSetTtsPitch: (Float) -> Unit,
    onSetNaturalVoiceMode: (Boolean) -> Unit,
    onSetVoiceLocale: (String) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onExportJson: suspend () -> String,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isUz = preferences.uiLanguage == AppLanguage.UZ
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdateReminder(granted, preferences.reminderHour, preferences.reminderMinute)
    }

    val maxGoalMinutes = if (preferences.extendedLimitOptIn) 120f else 60f
    val currentGoal = (profile?.dailyGoalMinutes ?: 15).coerceIn(10, maxGoalMinutes.toInt())
    val learnerName = profile?.learnerName?.ifBlank { "O‘quvchi" } ?: "O‘quvchi"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Learner Profile Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(colors = listOf(BrandPrimary, AccentViolet))
                    )
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = learnerName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = profile?.learningGoal ?: if (isUz) "Kundalik muloqot" else "Daily conversation",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // App Language Card (UZ / EN only)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = BrandPrimaryLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null, tint = BrandPrimary, modifier = Modifier.padding(7.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isUz) "Ilova tili (O‘zbekcha / English)" else "App Language (Uzbek & English)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = preferences.uiLanguage == lang,
                                onClick = { onSetUiLanguage(lang) },
                                label = { Text(lang.displayLabel, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Interactive Visual Persona Cards ("Do‘stona" vs "Ustoz")
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isUz) "Ustoz muloqot uslubi (Persona)" else "Tutor Persona",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TutorPersona.entries.forEach { p ->
                            val selected = preferences.tutorPersona == p
                            val accentColor = if (p == TutorPersona.FRIENDLY) AccentTeal else BrandPrimaryDark
                            val bgTint = if (p == TutorPersona.FRIENDLY) AccentTealLight else BrandPrimaryLight
                            Surface(
                                color = if (selected) bgTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) accentColor else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetTutorPersona(p) }
                                    .testTag("persona_chip_${p.wireName}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = if (selected) accentColor else Color.White,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (p == TutorPersona.FRIENDLY) Icons.Filled.EmojiEmotions else Icons.Filled.School,
                                                contentDescription = null,
                                                tint = if (selected) Color.White else accentColor,
                                                modifier = Modifier.padding(7.dp)
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (isUz) p.labelUz else p.labelEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = p.descUz,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Lesson Duration, Daily Goal & Gentle Reminders
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = AccentAmberLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.padding(7.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isUz) "Dars davomiyligi va kunlik maqsad" else "Session & Daily Goal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isUz) "Standart dars taymeri" else "Default lesson timer",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val presets = listOf(15, 30, 45, 60)
                    val isCustomDuration = preferences.preferredSessionMinutes !in presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { mins ->
                            FilterChip(
                                selected = preferences.preferredSessionMinutes == mins,
                                onClick = { onSetPreferredSessionMinutes(mins) },
                                label = { Text(if (isUz) "${mins}d" else "${mins}m", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FilterChip(
                            selected = isCustomDuration,
                            onClick = { showCustomDurationDialog = true },
                            label = {
                                Text(
                                    text = if (isCustomDuration) {
                                        if (isUz) "${preferences.preferredSessionMinutes}d" else "${preferences.preferredSessionMinutes}m"
                                    } else {
                                        if (isUz) "Maxsus" else "Custom"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentViolet,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("profile_custom_duration_chip")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isUz) "Kunlik maqsad: $currentGoal daqiqa" else "Daily Goal: $currentGoal minutes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = currentGoal.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(10, maxGoalMinutes.toInt())
                            onUpdateDailyGoal(snapped, preferences.extendedLimitOptIn)
                        },
                        valueRange = 10f..maxGoalMinutes,
                        colors = SliderDefaults.colors(
                            thumbColor = BrandPrimary,
                            activeTrackColor = BrandPrimary
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUz) "Ixtiyoriy 120 daqiqa limiti" else "Optional 120-min limit",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = preferences.extendedLimitOptIn,
                            onCheckedChange = { optIn ->
                                val adjusted = if (!optIn && currentGoal > 60) 60 else currentGoal
                                onUpdateDailyGoal(adjusted, optIn)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = AccentTeal, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUz) "Kunlik yumshoq eslatma" else "Gentle daily reminder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isUz) "Bosimsiz • ${String.format("%02d:%02d", preferences.reminderHour, preferences.reminderMinute)}" else "Zero pressure • ${String.format("%02d:%02d", preferences.reminderHour, preferences.reminderMinute)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.reminderEnabled,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateReminder(checked, preferences.reminderHour, preferences.reminderMinute)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = AccentTeal),
                            modifier = Modifier.testTag("profile_reminder_switch")
                        )
                    }
                    if (preferences.reminderEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(9 to 0, 14 to 0, 19 to 0, 21 to 0).forEach { (h, m) ->
                                FilterChip(
                                    selected = preferences.reminderHour == h,
                                    onClick = { onUpdateReminder(true, h, m) },
                                    label = { Text(String.format("%02d:00", h)) }
                                )
                            }
                        }
                    }
                }
            }

            // Live Voice, Pitch, Speed & Typography Settings
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = AccentTealLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = AccentTeal, modifier = Modifier.padding(7.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isUz) "Ovoz va jonli nutq sozlamalari" else "Live Voice & Speech",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en-US" to "English (US)", "en-GB" to "English (UK)", "uz-UZ" to "O‘zbek").forEach { (tag, label) ->
                            FilterChip(
                                selected = preferences.voiceLocaleTag == tag,
                                onClick = { onSetVoiceLocale(tag) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentTeal,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isUz) "Ovoz tezligi: ${String.format("%.2fx", preferences.ttsSpeed)}" else "Voice speed: ${String.format("%.2fx", preferences.ttsSpeed)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = preferences.ttsSpeed,
                        onValueChange = onSetTtsSpeed,
                        valueRange = 0.75f..1.25f,
                        colors = SliderDefaults.colors(thumbColor = AccentTeal, activeTrackColor = AccentTeal)
                    )
                    Text(
                        text = if (isUz) "Ovoz ohangi (Pitch): ${String.format("%.2fx", preferences.ttsPitch)}" else "Voice pitch: ${String.format("%.2fx", preferences.ttsPitch)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = preferences.ttsPitch,
                        onValueChange = onSetTtsPitch,
                        valueRange = 0.80f..1.25f,
                        colors = SliderDefaults.colors(thumbColor = AccentTeal, activeTrackColor = AccentTeal)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUz) "Jonli tabiiy ovoz va mimika" else "Natural live voice & expression",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isUz) "Ohangni emotsiyaga moslaydi va o‘zbekcha izohlarni ham o‘qiydi" else "Adapts prosody to tutor emotion",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.naturalVoiceMode,
                            onCheckedChange = onSetNaturalVoiceMode,
                            colors = SwitchDefaults.colors(checkedTrackColor = AccentTeal),
                            modifier = Modifier.testTag("profile_natural_voice_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    PlayfulTactileButton(
                        onClick = onTestVoice,
                        containerColor = AccentTeal,
                        lipColor = AccentTealDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_test_voice_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isUz) "Ovozni sinab ko‘rish" else "Test voice",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isUz) "Matn kattaligi: ${String.format("%.2fx", preferences.textScale)}" else "Text scale: ${String.format("%.2fx", preferences.textScale)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = preferences.textScale,
                        onValueChange = onSetTextScale,
                        valueRange = 0.9f..1.25f
                    )
                }
            }

            // Privacy, Export & Delete Data
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isUz) "Maxfiylik va ma’lumotlar" else "Privacy & Data",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isUz) {
                            "Barcha o‘quv natijalaringiz faqat qurilmangizda saqlanadi. Audio yozuvlar standart holatda saqlanmaydi."
                        } else {
                            "All learning data is stored locally on your device. Voice recordings are not saved by default."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportJson()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "UzEng AI Progress Export")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export UzEng AI JSON"))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_export_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isUz) "Ma’lumotlarni eksport qilish (JSON)" else "Export Data (JSON)")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SemanticError),
                        border = BorderStroke(1.dp, SemanticError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_delete_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isUz) "Barcha ma’lumotlarni o‘chirish" else "Delete All Data")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isUz) "Ma’lumotlarni o‘chirish" else "Delete all data") },
            text = {
                Text(
                    if (isUz) {
                        "Barcha o‘tilgan darslar, so‘zlar va natijalar o‘chiriladi. Davom etasizmi?"
                    } else {
                        "All lessons, vocabulary progress, and checkpoints will be erased. Continue?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    }
                ) {
                    Text(if (isUz) "Ha, o‘chirish" else "Delete", color = SemanticError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isUz) "Bekor qilish" else "Cancel")
                }
            }
        )
    }

    if (showCustomDurationDialog) {
        var customMins by remember(preferences.preferredSessionMinutes) {
            mutableIntStateOf(preferences.preferredSessionMinutes.coerceIn(5, 120))
        }
        AlertDialog(
            onDismissRequest = { showCustomDurationDialog = false },
            title = {
                Text(if (isUz) "Maxsus dars davomiyligi" else "Custom lesson duration")
            },
            text = {
                Column {
                    Text(
                        text = if (isUz) "$customMins daqiqa" else "$customMins minutes",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = customMins.toFloat(),
                        onValueChange = { raw ->
                            customMins = ((raw / 5f).roundToInt() * 5).coerceIn(5, 120)
                        },
                        valueRange = 5f..120f
                    )
                    Text(
                        text = if (isUz) "5 dan 120 daqiqagacha belgilashingiz mumkin." else "Choose between 5 and 120 minutes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCustomDurationDialog = false
                        onSetPreferredSessionMinutes(customMins)
                    }
                ) {
                    Text(if (isUz) "Saqlash" else "Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDurationDialog = false }) {
                    Text(if (isUz) "Bekor qilish" else "Cancel")
                }
            }
        )
    }
}
