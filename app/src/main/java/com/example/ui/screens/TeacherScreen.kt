package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.core.model.AppLanguage
import com.example.core.model.ChatTurn
import com.example.core.model.SaveSyncState
import com.example.core.model.TeacherAnimState
import com.example.core.model.TutorPersona
import com.example.ui.DAILY_LESSON_STAGES
import com.example.ui.TeacherSessionState
import com.example.ui.components.LiveCameraOverlay
import com.example.ui.components.MinimalistTutorAvatar
import com.example.ui.components.PlayfulTactileButton
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralDark
import com.example.ui.theme.AccentCoralLight
import com.example.ui.theme.AccentTeal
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
import com.example.ui.theme.SemanticWarningLight

@Composable
fun TeacherScreen(
    state: TeacherSessionState,
    saveState: SaveSyncState,
    isSpeaking: Boolean,
    isListening: Boolean,
    audioLevel: Float,
    partialTranscript: String,
    uiLanguage: AppLanguage,
    tutorPersona: TutorPersona,
    onTogglePersona: () -> Unit,
    onStartLessonIfNeeded: () -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onSetDurationMinutes: (Int) -> Unit,
    onAttachImageUri: (Uri) -> Unit,
    onCaptureCameraBitmap: (Bitmap, Boolean) -> Unit,
    onAttachPdfUri: (Uri) -> Unit,
    onChangePdfPage: (Int) -> Unit,
    onClearActiveMaterial: () -> Unit,
    onClearPendingImage: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onSpeakText: (String) -> Unit,
    onDismissVoiceNotice: () -> Unit,
    onFinishEarly: () -> Unit,
    onStartFreshLesson: () -> Unit,
    isGeneratingGame: Boolean = false,
    onGenerateMiniGame: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isUz = uiLanguage == AppLanguage.UZ
    var inputText by remember { mutableStateOf("") }
    var showTranscript by remember { mutableStateOf(true) }
    var showCameraOverlay by remember { mutableStateOf(false) }
    var showDurationMenu by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoice()
        } else {
            onDismissVoiceNotice()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showCameraOverlay = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImageUri(uri)
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onAttachPdfUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        onStartLessonIfNeeded()
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val effectiveAnimState = when {
        isListening -> TeacherAnimState.TEACHER_LISTENING
        isSpeaking -> TeacherAnimState.TEACHER_SPEAKING
        else -> state.animState
    }

    val stageInfo = DAILY_LESSON_STAGES.getOrNull(state.currentStep - 1) ?: DAILY_LESSON_STAGES.first()
    val formattedTimer = remember(state.remainingSeconds) {
        val m = state.remainingSeconds / 60
        val s = state.remainingSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Top Stage Header + Audio/Transcript/Finish Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = BrandPrimary,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "${stageInfo.stepIndex}/6",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUz) stageInfo.titleUz else stageInfo.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = when (saveState) {
                            SaveSyncState.SAVING -> if (isUz) "Xotira saqlanmoqda..." else "Saving memory..."
                            SaveSyncState.SAVED -> if (isUz) "Xotira va checkpoint saqlandi" else "Memory & checkpoint saved"
                            SaveSyncState.ERROR -> if (isUz) "Saqlashda xatolik" else "Save error"
                            SaveSyncState.IDLE -> state.topic
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (saveState == SaveSyncState.SAVED) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("teacher_mute_button")
                ) {
                    Icon(
                        imageVector = if (state.isVoiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Mute toggle",
                        tint = if (state.isVoiceMuted) MaterialTheme.colorScheme.onSurfaceVariant else AccentTeal
                    )
                }

                IconButton(
                    onClick = { showTranscript = !showTranscript },
                    modifier = Modifier.testTag("teacher_transcript_toggle")
                ) {
                    Icon(
                        imageVector = if (showTranscript) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = "Toggle transcript",
                        tint = BrandPrimary
                    )
                }

                if (!state.lessonCompleted) {
                    TextButton(onClick = onFinishEarly) {
                        Text(
                            text = if (isUz) "Tugatish" else "Finish",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Gamified Live Tutor Stage Card (Timer + Persona Switcher + Expressive "Simaylik" Avatar)
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    if (tutorPersona == TutorPersona.STRICT_TEACHER) BrandPrimaryLight else AccentTealLight,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Timer & Quick "Do‘stona / Ustoz" Switcher Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(50.dp),
                                border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.25f)),
                                modifier = Modifier.testTag("teacher_timer_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { showDurationMenu = true }
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Timer,
                                            contentDescription = "Duration",
                                            tint = BrandPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "$formattedTimer / ${state.plannedDurationMinutes}m",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = { if (state.isTimerRunning) onPauseTimer() else onStartTimer() },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("teacher_timer_play_pause")
                                    ) {
                                        Icon(
                                            imageVector = if (state.isTimerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (state.isTimerRunning) "Pause timer" else "Start timer",
                                            tint = BrandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = showDurationMenu,
                                onDismissRequest = { showDurationMenu = false }
                            ) {
                                listOf(15, 30, 45, 60).forEach { mins ->
                                    DropdownMenuItem(
                                        text = { Text(if (isUz) "$mins daqiqa" else "$mins minutes") },
                                        onClick = {
                                            showDurationMenu = false
                                            onSetDurationMinutes(mins)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isUz) "Maxsus vaqt..." else "Custom time...",
                                            fontWeight = FontWeight.Bold,
                                            color = BrandPrimary
                                        )
                                    },
                                    onClick = {
                                        showDurationMenu = false
                                        showCustomDurationDialog = true
                                    }
                                )
                            }
                        }

                        // Visible Segmented Persona Pill ("Do‘stona" vs "Ustoz")
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clickable { onTogglePersona() }
                                .testTag("teacher_persona_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PersonaSegmentChip(
                                    label = if (isUz) TutorPersona.FRIENDLY.labelUz else TutorPersona.FRIENDLY.labelEn,
                                    icon = Icons.Filled.EmojiEmotions,
                                    selected = tutorPersona == TutorPersona.FRIENDLY,
                                    activeColor = AccentTeal
                                )
                                PersonaSegmentChip(
                                    label = if (isUz) TutorPersona.STRICT_TEACHER.labelUz else TutorPersona.STRICT_TEACHER.labelEn,
                                    icon = Icons.Filled.School,
                                    selected = tutorPersona == TutorPersona.STRICT_TEACHER,
                                    activeColor = BrandPrimaryDark
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Central Expressive "Simaylik" Avatar + Voice Wave
                    MinimalistTutorAvatar(
                        state = effectiveAnimState,
                        audioLevel = audioLevel,
                        language = uiLanguage,
                        emotion = state.emotion,
                        persona = tutorPersona,
                        size = if (showTranscript) 136.dp else 224.dp,
                        showStatusPill = true
                    )

                    if (state.currentTask?.objective?.isNotBlank() == true) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = BrandPrimaryLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${if (isUz) "Vazifa" else "Task"}: ${state.currentTask.objective}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandPrimaryDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Active PDF Study Material Banner
            val activeMat = state.activeMaterial
            if (activeMat != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = AccentAmberLight,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val previewBmp = state.activePdfPreview
                        if (previewBmp != null) {
                            Image(
                                bitmap = previewBmp.asImageBitmap(),
                                contentDescription = "PDF preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 36.dp, height = 46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = "PDF",
                                tint = SemanticError,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeMat.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isUz) {
                                    "Sahifa ${activeMat.currentPage} / ${activeMat.pageCount}"
                                } else {
                                    "Page ${activeMat.currentPage} / ${activeMat.pageCount}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E)
                            )
                        }
                        Surface(
                            color = BrandPrimary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clickable(enabled = !isGeneratingGame) { onGenerateMiniGame() }
                                .testTag("teacher_pdf_to_game_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isGeneratingGame) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = "Generate mini game",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isUz) "O‘yin" else "Game",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = { onChangePdfPage(-1) },
                            enabled = activeMat.currentPage > 1,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page")
                        }
                        IconButton(
                            onClick = { onChangePdfPage(1) },
                            enabled = activeMat.currentPage < activeMat.pageCount,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page")
                        }
                        IconButton(
                            onClick = onClearActiveMaterial,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close PDF")
                        }
                    }
                }
            }

            // Transparent AI / Voice fallback banners
            AnimatedVisibility(visible = state.aiError != null) {
                Surface(
                    color = SemanticErrorLight,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.aiError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticError,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            val lastUser = state.messages.lastOrNull { !it.isTutor }?.text ?: "Salom ustoz!"
                            onSendMessage(lastUser)
                        }) {
                            Text(if (isUz) "Qayta urinish" else "Retry")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.textFallbackNotice != null) {
                Surface(
                    color = SemanticWarningLight,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.textFallbackNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissVoiceNotice) {
                            Text("OK")
                        }
                    }
                }
            }

            if (isListening && partialTranscript.isNotBlank()) {
                Text(
                    text = "“$partialTranscript”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentTeal,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // Live Bilingual Transcript
            if (showTranscript) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.messages, key = { it.id }) { turn ->
                        ChatBubble(
                            turn = turn,
                            onPlayEnglish = { onSpeakText(it) }
                        )
                    }
                    if (state.isLoading) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isUz) "Ustoz javob tayyorlamoqda..." else "Tutor is thinking...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            // Pending Image Attachment Chip
            val pendingBmp = state.pendingBitmap
            if (pendingBmp != null && !state.lessonCompleted) {
                Surface(
                    color = AccentVioletLight,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = pendingBmp.asImageBitmap(),
                            contentDescription = "Pending image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = state.pendingAttachmentLabel.ifBlank {
                                if (isUz) "Rasm tahlil uchun tayyor" else "Image ready for analysis"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentViolet,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = AccentViolet,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clickable(enabled = !isGeneratingGame) { onGenerateMiniGame() }
                                .testTag("teacher_image_to_game_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isGeneratingGame) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = "Generate mini game",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isUz) "O‘yin" else "Game",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onClearPendingImage,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove image", tint = AccentViolet)
                        }
                    }
                }
            }

            // Completion or Multimodal Input Control Dock
            if (state.lessonCompleted) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SemanticSuccessLight),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, SemanticSuccess),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isUz) "Barakalla! Bugungi dars saqlandi!" else "Great job! Today's lesson saved!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PlayfulTactileButton(
                            onClick = onStartFreshLesson,
                            containerColor = SemanticSuccess,
                            lipColor = SemanticSuccessDark,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isUz) "Yangi mashq boshlash" else "Start new practice",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // Colorful Labeled Multimodal Pills (Jonli kamera, Rasm, PDF)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MultimodalPillButton(
                        icon = Icons.Filled.CameraAlt,
                        label = if (isUz) "Kamera" else "Camera",
                        containerColor = AccentCoralLight,
                        contentColor = AccentCoralDark,
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                showCameraOverlay = true
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("teacher_camera_button")
                    )

                    MultimodalPillButton(
                        icon = Icons.Filled.Image,
                        label = if (isUz) "Rasm" else "Photo",
                        containerColor = AccentVioletLight,
                        contentColor = AccentViolet,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("teacher_photo_button")
                    )

                    MultimodalPillButton(
                        icon = Icons.Filled.PictureAsPdf,
                        label = "PDF",
                        containerColor = AccentAmberLight,
                        contentColor = Color(0xFFB45309),
                        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("teacher_pdf_button")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(if (isUz) "Savol yoki javobingizni yozing..." else "Write in English or Uzbek...")
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = BrandPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("teacher_text_input")
                    )

                    if (inputText.isNotBlank() || state.pendingBitmap != null) {
                        FilledIconButton(
                            onClick = {
                                val msg = inputText
                                inputText = ""
                                onSendMessage(msg)
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("teacher_send_button"),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = BrandPrimary)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    } else {
                        FilledIconButton(
                            onClick = {
                                if (isListening) {
                                    onStopVoice()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onStartVoice()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("teacher_mic_button"),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isListening) AccentCoral else AccentTeal
                            )
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = "Microphone"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCameraOverlay) {
        Dialog(
            onDismissRequest = { showCameraOverlay = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            LiveCameraOverlay(
                isAiBusy = state.isLoading,
                onCaptureFrame = { bmp, isAuto ->
                    if (!isAuto) showCameraOverlay = false
                    onCaptureCameraBitmap(bmp, isAuto)
                },
                onClose = { showCameraOverlay = false }
            )
        }
    }

    if (showCustomDurationDialog) {
        var customMins by remember(state.plannedDurationMinutes) {
            mutableIntStateOf(state.plannedDurationMinutes.coerceIn(5, 120))
        }
        AlertDialog(
            onDismissRequest = { showCustomDurationDialog = false },
            title = { Text(if (isUz) "Maxsus dars vaqti" else "Custom lesson timer") },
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
                            customMins = ((raw / 5f).toInt() * 5).coerceIn(5, 120)
                        },
                        valueRange = 5f..120f
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCustomDurationDialog = false
                        onSetDurationMinutes(customMins)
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

@Composable
private fun PersonaSegmentChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color
) {
    Surface(
        color = if (selected) activeColor else Color.Transparent,
        shape = RoundedCornerShape(50.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MultimodalPillButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f)),
        modifier = modifier
            .height(42.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun ChatBubble(
    turn: ChatTurn,
    onPlayEnglish: (String) -> Unit
) {
    val align = if (turn.isTutor) Alignment.Start else Alignment.End
    val containerColor = if (turn.isTutor) {
        MaterialTheme.colorScheme.surface
    } else {
        BrandPrimary
    }
    val textColor = if (turn.isTutor) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    val bubbleShape = RoundedCornerShape(
        topStart = 22.dp,
        topEnd = 22.dp,
        bottomEnd = if (turn.isTutor) 22.dp else 6.dp,
        bottomStart = if (turn.isTutor) 6.dp else 22.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Surface(
            color = containerColor,
            shape = bubbleShape,
            border = if (turn.isTutor) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
            tonalElevation = if (turn.isTutor) 1.dp else 0.dp,
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (turn.attachmentLabel.isNotBlank()) {
                    Surface(
                        color = if (turn.isTutor) BrandPrimaryLight else Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = when (turn.attachmentType) {
                                    "CAMERA" -> Icons.Filled.CameraAlt
                                    "PDF" -> Icons.Filled.PictureAsPdf
                                    else -> Icons.Filled.Image
                                },
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = turn.attachmentLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor
                            )
                        }
                    }
                }
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor
                )
                if (turn.isTutor && turn.englishExample.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = AccentTealLight,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayEnglish(turn.englishExample) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = turn.englishExample,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentTeal,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Listen English example",
                                tint = AccentTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
