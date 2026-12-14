package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.core.model.AppLanguage
import com.example.core.model.TeacherAnimState
import com.example.data.local.SeedCurriculum
import com.example.media.MediaHelper
import com.example.ui.components.LiveCameraOverlay
import com.example.ui.components.MinimalistTutorAvatar
import com.example.ui.components.PlayfulTactileButton
import com.example.ui.games.GameSessionUiState
import com.example.ui.games.GamesViewModel
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralDark
import com.example.ui.theme.AccentCoralLight
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDark
import com.example.ui.theme.AccentTealLight
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletLight
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.BrandPrimaryLight
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticErrorLight
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticSuccessDark
import com.example.ui.theme.SemanticSuccessLight
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleplayQuestView(
    state: GameSessionUiState,
    viewModel: GamesViewModel,
    isListening: Boolean,
    partialTranscript: String,
    isUz: Boolean,
    onSpeakEnglish: (String) -> Unit,
    onRequestMic: () -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    val scenario = state.selectedScenario

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scene Selector Tabs: Cafe / Airport / Shop / Adventure
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeedCurriculum.roleplayScenarios.forEach { sc ->
                val selected = sc.id == scenario.id
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.switchRoleplayScenario(sc) },
                    label = {
                        Text(
                            text = if (isUz) sc.titleUz else sc.titleEn,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandPrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Character Header with Live Emotion & Mission Progress
        Surface(
            color = AccentTealLight,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, AccentTeal.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MinimalistTutorAvatar(
                    state = if (state.isAiLoading) TeacherAnimState.TEACHER_THINKING else TeacherAnimState.IDLE,
                    audioLevel = if (isListening) 0.7f else 0.2f,
                    language = if (isUz) AppLanguage.UZ else AppLanguage.EN,
                    emotion = state.characterEmotion,
                    size = 76.dp,
                    showStatusPill = false
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scenario.characterName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AccentTealDark
                    )
                    Text(
                        text = if (isUz) {
                            "Missiya ${state.round}/${state.totalRounds} • ${scenario.titleUz} sahnasi"
                        } else {
                            "Quest ${state.round}/${state.totalRounds} • ${scenario.titleEn} scene"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Conversation Bubbles
        state.aiTurns.forEach { turn ->
            Surface(
                color = if (turn.isTutor) MaterialTheme.colorScheme.surface else BrandPrimary,
                shape = RoundedCornerShape(20.dp),
                border = if (turn.isTutor) BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = turn.text,
                        color = if (turn.isTutor) MaterialTheme.colorScheme.onSurface else Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (turn.englishExample.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = AccentTealLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSpeakEnglish(turn.englishExample) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = turn.englishExample,
                                    color = AccentTealDark,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen", tint = AccentTealDark)
                            }
                        }
                    }
                }
            }
        }

        // Quick Phrase Cards ("Tezkor ibora kartochkalari")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isUz) "Tezkor ibora kartochkalari (bosing va yuboring):" else "Quick Phrase Cards (tap to use):",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = BrandPrimaryDark
            )
            scenario.quickPhrases.forEachIndexed { idx, qp ->
                Surface(
                    color = BrandPrimaryLight,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !state.isAiLoading) {
                            onSpeakEnglish(qp.phraseEn)
                            viewModel.sendAiGameTurn(qp.phraseEn, modality = "game")
                        }
                        .testTag("roleplay_quick_phrase_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = qp.phraseEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimaryDark
                            )
                            Text(
                                text = qp.hintUz,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Use phrase", tint = BrandPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (isListening && partialTranscript.isNotBlank()) {
            Text(
                text = "“$partialTranscript”",
                style = MaterialTheme.typography.bodyMedium,
                color = AccentTeal,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (state.isAiLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isUz) "${scenario.characterName} javob yozmoqda..." else "${scenario.characterName} is replying...")
            }
        }
        if (state.aiError != null) {
            Text(state.aiError, color = SemanticError, style = MaterialTheme.typography.bodySmall)
        }

        // Voice / Text Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                placeholder = {
                    Text(if (isUz) "Inglizcha gapiring yoki yozing..." else "Speak or type in English...")
                },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            if (replyText.isNotBlank()) {
                FilledIconButton(
                    onClick = {
                        val msg = replyText
                        replyText = ""
                        viewModel.sendAiGameTurn(msg, modality = "text")
                    },
                    enabled = !state.isAiLoading,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = BrandPrimary),
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            } else {
                FilledIconButton(
                    onClick = {
                        if (isListening) viewModel.stopVoiceTurn() else onRequestMic()
                    },
                    enabled = !state.isAiLoading,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isListening) AccentCoral else AccentTeal
                    ),
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Voice reply"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BugHunterView(
    state: GameSessionUiState,
    viewModel: GamesViewModel,
    isUz: Boolean,
    onSpeakEnglish: (String) -> Unit
) {
    val item = state.bugItem ?: return

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!state.customSourceTitle.isNullOrBlank()) {
            Surface(
                color = if (state.isTargetedRemedial) AccentCoralLight else AccentVioletLight,
                shape = RoundedCornerShape(50.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (state.isTargetedRemedial) AccentCoralDark else AccentViolet,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isTargetedRemedial) {
                            if (isUz) "Maqsadli mashq: ${state.customSourceTitle}" else "Targeted: ${state.customSourceTitle}"
                        } else {
                            if (isUz) "Materialdan yaratildi: ${state.customSourceTitle}" else "Generated from: ${state.customSourceTitle}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isTargetedRemedial) AccentCoralDark else AccentViolet
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, BrandPrimary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = AccentCoralLight,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Filled.BugReport, contentDescription = null, tint = AccentCoralDark, modifier = Modifier.padding(8.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = item.promptUz,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                // Interactive Sentence Tokens
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item.tokens.forEachIndexed { idx, token ->
                        val isBugFoundThis = state.bugTokenFound && idx == item.bugTokenIndex
                        val isWrongTap = state.tappedTokenIndex == idx && !state.bugTokenFound
                        val bg = when {
                            isBugFoundThis && state.feedbackIsCorrect == true -> SemanticSuccessLight
                            isBugFoundThis -> AccentAmberLight
                            isWrongTap -> SemanticErrorLight
                            else -> BrandPrimaryLight
                        }
                        val border = when {
                            isBugFoundThis && state.feedbackIsCorrect == true -> SemanticSuccess
                            isBugFoundThis -> AccentAmber
                            isWrongTap -> SemanticError
                            else -> BrandPrimary.copy(alpha = 0.25f)
                        }
                        val shownText = if (isBugFoundThis && state.selectedBugFix != null && state.feedbackIsCorrect == true) {
                            item.correctFix
                        } else token

                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, border),
                            modifier = Modifier
                                .clickable(enabled = state.feedbackIsCorrect == null && !state.bugTokenFound) {
                                    viewModel.tapBugHunterToken(idx)
                                    onSpeakEnglish(token)
                                }
                                .testTag("bug_hunter_token_$idx")
                        ) {
                            Text(
                                text = shownText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isBugFoundThis && state.feedbackIsCorrect == true) SemanticSuccessDark else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.tappedTokenIndex != null && !state.bugTokenFound) {
            Text(
                text = if (isUz) "Bu so‘z to‘g‘ri! Boshqa so‘zni tekshirib ko‘ring." else "That word is fine! Tap the buggy word.",
                style = MaterialTheme.typography.bodyMedium,
                color = AccentCoralDark,
                fontWeight = FontWeight.SemiBold
            )
        }

        AnimatedVisibility(visible = state.bugTokenFound) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isUz) "Xato topildi! To‘g‘ri so‘zni tanlang:" else "Bug found! Pick the right fix:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimaryDark
                )
                item.fixOptions.forEachIndexed { idx, opt ->
                    val isPicked = state.selectedBugFix == opt
                    val isCorrect = opt == item.correctFix
                    val evaluated = state.feedbackIsCorrect != null
                    Surface(
                        color = when {
                            evaluated && isCorrect -> SemanticSuccessLight
                            evaluated && isPicked && !isCorrect -> SemanticErrorLight
                            else -> MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = if (evaluated && (isCorrect || isPicked)) 2.dp else 1.2.dp,
                            color = when {
                                evaluated && isCorrect -> SemanticSuccess
                                evaluated && isPicked && !isCorrect -> SemanticError
                                else -> MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !evaluated) {
                                viewModel.selectBugHunterFix(opt)
                            }
                            .testTag("bug_hunter_fix_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(opt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (evaluated && isCorrect) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SemanticSuccess)
                            }
                        }
                    }
                }
            }
        }

        if (state.feedbackIsCorrect != null && state.pendingReinforcementEn.isBlank()) {
            PlayfulTactileButton(
                onClick = { viewModel.nextRound() },
                containerColor = SemanticSuccess,
                lipColor = SemanticSuccessDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (state.round >= state.totalRounds) {
                        if (isUz) "Natijani ko‘rish" else "See results"
                    } else {
                        if (isUz) "Keyingi xato" else "Next bug"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SpeedRushView(
    state: GameSessionUiState,
    viewModel: GamesViewModel,
    isUz: Boolean,
    onSpeakEnglish: (String) -> Unit
) {
    val item = state.speedRushItem ?: return

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Combo Arena Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(AccentCoralDark, AccentAmber)))
                .padding(18.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = Color.White.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${state.comboMultiplier}x KOMBO",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.wordEn,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onSpeakEnglish(item.audioPromptEn) },
                    border = BorderStroke(1.dp, Color.White),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isUz) "Talaffuzni tinglash" else "Hear word", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2x2 Fast Answer Grid
        val rows = item.optionsUz.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { option ->
                    val evaluated = state.feedbackIsCorrect != null
                    val isPicked = state.selectedSpeedOption == option
                    val isAnswer = option == item.correctMeaningUz
                    val bg = when {
                        evaluated && isAnswer -> SemanticSuccessLight
                        evaluated && isPicked && !isAnswer -> SemanticErrorLight
                        else -> Color.White
                    }
                    val lip = when {
                        evaluated && isAnswer -> SemanticSuccessDark
                        evaluated && isPicked && !isAnswer -> SemanticError
                        else -> BrandPrimaryDark
                    }
                    PlayfulTactileButton(
                        onClick = { viewModel.submitSpeedRushOption(option) },
                        enabled = !evaluated,
                        containerColor = bg,
                        lipColor = lip,
                        contentColor = if (evaluated && isAnswer) SemanticSuccessDark else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speed_rush_option_$option")
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (state.feedbackIsCorrect != null && state.pendingReinforcementEn.isBlank()) {
            PlayfulTactileButton(
                onClick = { viewModel.nextRound() },
                containerColor = SemanticSuccess,
                lipColor = SemanticSuccessDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isUz) "Keyingi raund" else "Next round", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CameraMissionView(
    state: GameSessionUiState,
    viewModel: GamesViewModel,
    isUz: Boolean,
    onSpeakEnglish: (String) -> Unit
) {
    val mission = state.cameraMission ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCamera by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showCamera = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = MediaHelper.loadScaledBitmapFromUri(context, uri)
                if (bmp != null) {
                    viewModel.evaluateCameraMissionBitmap(bmp)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, AccentSky.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Surface(
                    color = BrandPrimaryLight,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = if (isUz) mission.titleUz else mission.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrandPrimaryDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = mission.missionPromptUz,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = mission.hintUz,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlayfulTactileButton(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) showCamera = true else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                },
                enabled = !state.isAiLoading,
                containerColor = AccentCoral,
                lipColor = AccentCoralDark,
                modifier = Modifier
                    .weight(1f)
                    .testTag("camera_mission_open_camera")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isUz) "Kamera" else "Camera", fontWeight = FontWeight.Bold)
            }

            PlayfulTactileButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !state.isAiLoading,
                containerColor = AccentViolet,
                lipColor = Color(0xFF5B21B6),
                modifier = Modifier
                    .weight(1f)
                    .testTag("camera_mission_pick_photo")
            ) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isUz) "Galereya" else "Photo", fontWeight = FontWeight.Bold)
            }
        }

        if (state.isAiLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(if (isUz) "Gemini Vision rasmni tekshirmoqda..." else "Gemini Vision is analyzing...")
            }
        }
        if (state.aiError != null) {
            Text(state.aiError, color = SemanticError, style = MaterialTheme.typography.bodySmall)
        }
        if (state.cameraEnglishExample.isNotBlank()) {
            Surface(
                color = AccentTealLight,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSpeakEnglish(state.cameraEnglishExample) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.cameraEnglishExample,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AccentTealDark,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onSpeakEnglish(state.cameraEnglishExample) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen", tint = AccentTealDark)
                    }
                }
            }
        }

        if (state.feedbackIsCorrect != null) {
            PlayfulTactileButton(
                onClick = { viewModel.nextRound() },
                containerColor = SemanticSuccess,
                lipColor = SemanticSuccessDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isUz) "Keyingi missiya" else "Next mission", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showCamera) {
        Dialog(
            onDismissRequest = { showCamera = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            LiveCameraOverlay(
                isAiBusy = state.isAiLoading,
                onCaptureFrame = { bmp, _ ->
                    showCamera = false
                    viewModel.evaluateCameraMissionBitmap(bmp)
                },
                onClose = { showCamera = false }
            )
        }
    }
}
