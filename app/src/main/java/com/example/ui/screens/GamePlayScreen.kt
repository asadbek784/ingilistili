package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.AppLanguage
import com.example.core.model.DifficultyDirective
import com.example.core.model.GameType
import com.example.ui.components.GamifiedStatChip
import com.example.ui.components.PlayfulTactileButton
import com.example.ui.games.GameSessionUiState
import com.example.ui.games.GamesViewModel
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralDark
import com.example.ui.theme.AccentCoralLight
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyLight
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamePlayScreen(
    state: GameSessionUiState,
    viewModel: GamesViewModel,
    uiLanguage: AppLanguage,
    onSpeakEnglish: (String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }
    val game = state.activeGame ?: return
    val isUz = uiLanguage == AppLanguage.UZ
    val context = LocalContext.current
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceTurn()
        }
    }

    val roundProgress by animateFloatAsState(
        targetValue = (state.round.toFloat() / state.totalRounds.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "game_round_progress"
    )
    val timerRatio by animateFloatAsState(
        targetValue = (state.roundSecondsLeft.toFloat() / state.roundTotalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "game_speed_timer"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp)) {
            // Gamified Top HUD Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onExit() }
                        .testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.titleEn,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isUz) {
                            "Raund ${state.round} / ${state.totalRounds}"
                        } else {
                            "Round ${state.round} / ${state.totalRounds}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.streak > 0) {
                    GamifiedStatChip(
                        icon = Icons.Filled.LocalFireDepartment,
                        label = "${state.streak}x",
                        containerColor = AccentCoralLight,
                        contentColor = AccentCoralDark,
                        borderColor = AccentCoral.copy(alpha = 0.35f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }

                GamifiedStatChip(
                    icon = Icons.Filled.Star,
                    label = "${state.xpEarned} XP",
                    containerColor = AccentAmberLight,
                    contentColor = Color(0xFFB45309),
                    borderColor = AccentAmber.copy(alpha = 0.45f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Rounded Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(BrandPrimaryLight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(roundProgress.coerceAtLeast(0.08f))
                        .height(10.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(Brush.horizontalGradient(listOf(BrandPrimary, AccentViolet)))
                )
            }

            // Speed Bonus Timer Strip for active timed rounds
            val usesTimer = game != GameType.SPEAK_WITH_TEACHER &&
                game != GameType.REAL_LIFE_SIMULATOR &&
                game != GameType.ROLEPLAY_QUEST &&
                game != GameType.CAMERA_MISSION
            if (!state.isFinished && usesTimer) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = if (state.roundSecondsLeft > 10) AccentTeal else AccentCoralDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(timerRatio)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (state.roundSecondsLeft > 10) AccentTeal else AccentAmber)
                        )
                    }
                    Text(
                        text = if (state.roundSecondsLeft > 10) {
                            "${state.roundSecondsLeft}s (+5 XP)"
                        } else {
                            "${state.roundSecondsLeft}s"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.roundSecondsLeft > 10) AccentTeal else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!state.isFinished) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (dirBg, dirFg) = when (state.adaptiveDirective) {
                        DifficultyDirective.SIMPLIFY_AND_SUPPORT -> AccentSkyLight to BrandPrimaryDark
                        DifficultyDirective.CHALLENGE_UP -> AccentCoralLight to AccentCoralDark
                        DifficultyDirective.STEADY_PRACTICE -> AccentVioletLight to AccentViolet
                    }
                    Surface(
                        color = dirBg,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = dirFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isUz) state.adaptiveDirective.labelUz else state.adaptiveDirective.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = dirFg
                            )
                        }
                    }

                    Surface(
                        color = AccentAmberLight,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable { viewModel.requestHintForCurrentRound() }
                            .testTag("game_hint_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = "Hint",
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isUz) "Maslahat" else "Hint",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = state.activeHintUz.isNotBlank()) {
                    Surface(
                        color = AccentAmberLight,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.activeHintUz,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF78350F)
                            )
                        }
                    }
                }
                if (state.isTargetedRemedial && !state.customSourceTitle.isNullOrBlank() && game != GameType.BUG_HUNTER) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = AccentCoralLight,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, AccentCoral.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = AccentCoralDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isUz) "Maqsadli mashq: ${state.customSourceTitle}" else "Targeted: ${state.customSourceTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AccentCoralDark
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (state.isFinished) {
                GameCelebrationCard(
                    state = state,
                    isUz = isUz,
                    onExit = onExit
                )
                return@Column
            }

            when (game) {
                GameType.ROLEPLAY_QUEST -> {
                    RoleplayQuestView(
                        state = state,
                        viewModel = viewModel,
                        isListening = isListening,
                        partialTranscript = partialTranscript,
                        isUz = isUz,
                        onSpeakEnglish = onSpeakEnglish,
                        onRequestMic = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.startVoiceTurn()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    )
                }

                GameType.BUG_HUNTER -> {
                    BugHunterView(
                        state = state,
                        viewModel = viewModel,
                        isUz = isUz,
                        onSpeakEnglish = onSpeakEnglish
                    )
                }

                GameType.SPEED_RUSH -> {
                    SpeedRushView(
                        state = state,
                        viewModel = viewModel,
                        isUz = isUz,
                        onSpeakEnglish = onSpeakEnglish
                    )
                }

                GameType.CAMERA_MISSION -> {
                    CameraMissionView(
                        state = state,
                        viewModel = viewModel,
                        isUz = isUz,
                        onSpeakEnglish = onSpeakEnglish
                    )
                }

                GameType.WORD_MATCH -> {
                    Surface(
                        color = BrandPrimaryLight,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isUz) {
                                "Inglizcha so‘zni tanlang, so‘ng uning o‘zbekcha ma’nosini juftlang:"
                            } else {
                                "Pick an English word, then tap its matching meaning:"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandPrimaryDark,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            state.matchWords.forEach { word ->
                                val isMatched = word.wordId in state.matchedWordIds
                                val isSelected = state.selectedWordId == word.wordId
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = when {
                                        isMatched -> SemanticSuccessLight
                                        isSelected -> BrandPrimary
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected || isMatched) 2.dp else 1.2.dp,
                                        color = when {
                                            isMatched -> SemanticSuccess
                                            isSelected -> BrandPrimaryDark
                                            else -> MaterialTheme.colorScheme.outline
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isMatched) {
                                            viewModel.selectMatchWord(word.wordId)
                                            onSpeakEnglish(word.wordEn)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = word.wordEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected && !isMatched) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isMatched) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = SemanticSuccess,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            state.matchOptionsUz.forEach { meaning ->
                                val matchedWord = state.matchWords.firstOrNull {
                                    it.meaningUz == meaning && it.wordId in state.matchedWordIds
                                }
                                val isMatched = matchedWord != null
                                val isWrong = state.wrongMatchMeaning == meaning
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = when {
                                        isMatched -> SemanticSuccessLight
                                        isWrong -> SemanticErrorLight
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        width = if (isMatched || isWrong) 2.dp else 1.2.dp,
                                        color = when {
                                            isMatched -> SemanticSuccess
                                            isWrong -> SemanticError
                                            else -> MaterialTheme.colorScheme.outline
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isMatched) {
                                            viewModel.selectMatchMeaning(meaning)
                                        }
                                ) {
                                    Text(
                                        text = meaning,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isMatched) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isMatched -> SemanticSuccessDark
                                            isWrong -> SemanticError
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (state.matchedWordIds.size == state.matchWords.size && state.matchWords.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(18.dp))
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
                                    if (isUz) "Keyingi raund" else "Next round"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                GameType.SENTENCE_BUILDER -> {
                    val puzzle = state.currentPuzzle
                    if (puzzle != null) {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (isUz) "Gapni inglizchaga tarjima qiling:" else "Build the English sentence:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrandPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = puzzle.promptUz,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        // Answer drop-zone card
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = BrandPrimaryLight,
                            border = BorderStroke(1.5.dp, BrandPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = if (isUz) "Siz tuzgan gap:" else "Your sentence:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimaryDark
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                if (state.selectedTokens.isEmpty()) {
                                    Text(
                                        text = if (isUz) "Pastdagi so‘z kartochkalarini bosing..." else "Tap the word tiles below...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        state.selectedTokens.forEach { token ->
                                            WordTokenTile(
                                                text = token,
                                                selected = true,
                                                enabled = state.feedbackIsCorrect == null,
                                                onClick = { viewModel.toggleSentenceToken(token, fromSelected = true) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            state.availableTokens.forEach { token ->
                                WordTokenTile(
                                    text = token,
                                    selected = false,
                                    enabled = state.feedbackIsCorrect == null,
                                    onClick = {
                                        viewModel.toggleSentenceToken(token, fromSelected = false)
                                        onSpeakEnglish(token)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        if (state.feedbackIsCorrect == null) {
                            PlayfulTactileButton(
                                onClick = { viewModel.checkSentenceBuilder() },
                                enabled = state.selectedTokens.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isUz) "Tekshirish" else "Check", fontWeight = FontWeight.Bold)
                            }
                        } else if (state.pendingReinforcementEn.isBlank()) {
                            PlayfulTactileButton(
                                onClick = { viewModel.nextRound() },
                                containerColor = SemanticSuccess,
                                lipColor = SemanticSuccessDark,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isUz) "Keyingi gap" else "Next sentence", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                GameType.LISTEN_AND_CHOOSE -> {
                    val target = state.listenTarget
                    if (target != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(AccentTeal, AccentSky)))
                                .padding(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isUz) "Ovozni eshiting va ma’noni tanlang" else "Listen and pick the meaning",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                PlayfulTactileButton(
                                    onClick = { onSpeakEnglish(target.wordEn) },
                                    containerColor = Color.White,
                                    lipColor = Color(0xFFCCFBF1),
                                    contentColor = AccentTealDark,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isUz) "So‘zni eshitish" else "Play word",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(50.dp),
                                    modifier = Modifier.clickable { viewModel.replayListenAudio() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isUz) "Gap ichida eshitish" else "Hear in sentence",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        state.listenOptions.forEach { option ->
                            val isPicked = state.selectedListenOption == option
                            val isAnswer = option == target.meaningUz
                            val evaluated = state.feedbackIsCorrect != null
                            ChoiceOptionCard(
                                label = option,
                                isSelected = isPicked,
                                isCorrectHighlight = evaluated && isAnswer,
                                isWrongHighlight = evaluated && isPicked && !isAnswer,
                                enabled = !evaluated,
                                onClick = { viewModel.submitListenChoice(option) }
                            )
                        }
                        if (state.feedbackIsCorrect != null && state.pendingReinforcementEn.isBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            PlayfulTactileButton(
                                onClick = { viewModel.nextRound() },
                                containerColor = SemanticSuccess,
                                lipColor = SemanticSuccessDark,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isUz) "Keyingi savol" else "Next question", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                GameType.MEMORY_CARDS -> {
                    val word = state.memoryWord
                    if (word != null) {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, AccentAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    color = AccentAmberLight,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = if (isUz) "O‘zbekcha ma’nosi" else "Uzbek meaning",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = word.meaningUz,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                if (!state.memoryRevealed) {
                                    Text(
                                        text = if (isUz) {
                                            "Inglizcha shaklini xotiradan eslashga urinib ko‘ring!"
                                        } else {
                                            "Try recalling the English word before revealing!"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    PlayfulTactileButton(
                                        onClick = { viewModel.revealMemoryCard() },
                                        containerColor = BrandPrimary,
                                        lipColor = BrandPrimaryDark,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (isUz) "Kartani ochish" else "Reveal card", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Surface(
                                        color = BrandPrimaryLight,
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = word.wordEn,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandPrimary
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                IconButton(
                                                    onClick = { onSpeakEnglish(word.wordEn) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Listen",
                                                        tint = BrandPrimary
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "[${word.pronunciationHint}]",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = BrandPrimaryDark
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = word.exampleEn,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    if (state.feedbackIsCorrect == null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            PlayfulTactileButton(
                                                onClick = { viewModel.submitMemoryRecall(false) },
                                                containerColor = AccentCoralLight,
                                                lipColor = AccentCoral.copy(alpha = 0.45f),
                                                contentColor = AccentCoralDark,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(if (isUz) "Takrorlayman" else "Review again", fontWeight = FontWeight.Bold)
                                            }
                                            PlayfulTactileButton(
                                                onClick = { viewModel.submitMemoryRecall(true) },
                                                containerColor = SemanticSuccess,
                                                lipColor = SemanticSuccessDark,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(if (isUz) "Esladim!" else "Got it!", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        PlayfulTactileButton(
                                            onClick = { viewModel.nextRound() },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(if (isUz) "Keyingi karta" else "Next card", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                GameType.STORY_ADVENTURE -> {
                    val node = state.storyNode
                    if (node != null) {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, AccentViolet.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Surface(
                                    color = AccentVioletLight,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = node.titleUz,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentViolet,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = node.storyEn,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { onSpeakEnglish(node.storyEn) },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = AccentViolet)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isUz) "Hikoyani tinglash" else "Listen to story", color = AccentViolet)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = node.questionUz,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        node.choices.forEachIndexed { idx, (label, isCorrectChoice) ->
                            val isPicked = state.selectedStoryIndex == idx
                            val evaluated = state.feedbackIsCorrect != null
                            ChoiceOptionCard(
                                label = label,
                                isSelected = isPicked,
                                isCorrectHighlight = evaluated && isCorrectChoice,
                                isWrongHighlight = evaluated && isPicked && !isCorrectChoice,
                                enabled = !evaluated,
                                onClick = { viewModel.submitStoryChoice(idx) }
                            )
                        }
                        if (state.feedbackIsCorrect != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            PlayfulTactileButton(
                                onClick = { viewModel.nextRound() },
                                containerColor = SemanticSuccess,
                                lipColor = SemanticSuccessDark,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isUz) "Davom etish" else "Continue", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                GameType.GRAMMAR_CHALLENGE -> {
                    val q = state.grammarQuestion
                    if (q != null) {
                        Surface(
                            color = BrandPrimaryLight,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = BrandPrimary,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Filled.Psychology, contentDescription = null, tint = Color.White, modifier = Modifier.padding(8.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = q.ruleTitleUz,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandPrimaryDark
                                    )
                                    Text(
                                        text = q.explanationUz,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = q.promptEn,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        q.options.forEachIndexed { idx, opt ->
                            val isPicked = state.selectedGrammarIndex == idx
                            val isAnswer = idx == q.correctIndex
                            val evaluated = state.feedbackIsCorrect != null
                            ChoiceOptionCard(
                                label = opt,
                                isSelected = isPicked,
                                isCorrectHighlight = evaluated && isAnswer,
                                isWrongHighlight = evaluated && isPicked && !isAnswer,
                                enabled = !evaluated,
                                onClick = { viewModel.submitGrammarChoice(idx) }
                            )
                        }
                        if (state.feedbackIsCorrect != null && state.pendingReinforcementEn.isBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            PlayfulTactileButton(
                                onClick = { viewModel.nextRound() },
                                containerColor = SemanticSuccess,
                                lipColor = SemanticSuccessDark,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isUz) "Keyingi savol" else "Next question", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                GameType.SPEAK_WITH_TEACHER, GameType.REAL_LIFE_SIMULATOR -> {
                    var replyText by remember { mutableStateOf("") }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Listen",
                                                    tint = AccentTealDark
                                                )
                                            }
                                        }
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
                                Text(if (isUz) "AI ustoz tekshirmoqda..." else "AI tutor is evaluating...")
                            }
                        }
                        if (state.aiError != null) {
                            Text(state.aiError, color = SemanticError, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = {
                                    Text(if (isUz) "Inglizcha gap yozing yoki gapiring..." else "Speak or write in English...")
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
                                        viewModel.sendAiGameTurn(msg)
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
                                        if (isListening) {
                                            viewModel.stopVoiceTurn()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                viewModel.startVoiceTurn()
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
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
            }

            // Instant Gamified Feedback Banner
            AnimatedVisibility(visible = state.feedbackIsCorrect != null && state.feedbackMessageUz.isNotBlank()) {
                val isOk = state.feedbackIsCorrect == true
                Surface(
                    color = if (isOk) SemanticSuccessLight else SemanticErrorLight,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.2.dp, if (isOk) SemanticSuccess.copy(alpha = 0.4f) else SemanticError.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.Close,
                            contentDescription = null,
                            tint = if (isOk) SemanticSuccess else SemanticError,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.feedbackMessageUz,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (isOk) SemanticSuccessDark else SemanticError
                            )
                            if (state.lastXpGain > 0) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "+${state.lastXpGain} XP",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Production & Remediation Card (shown on mistakes so learner writes/speaks the rule)
            AnimatedVisibility(visible = state.feedbackIsCorrect == false && state.pendingReinforcementEn.isNotBlank()) {
                var practiceInput by remember(state.round, state.pendingReinforcementEn) { mutableStateOf("") }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.reinforcementCompleted) SemanticSuccessLight else AccentAmberLight
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (state.reinforcementCompleted) SemanticSuccess else AccentAmber.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("reinforcement_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = if (state.reinforcementCompleted) SemanticSuccess else AccentAmber,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.reinforcementCompleted) Icons.Filled.CheckCircle else Icons.Filled.Psychology,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.padding(7.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isUz) "Endi o‘zingiz mustahkamlang!" else "Now produce it yourself!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.reinforcementCompleted) SemanticSuccessDark else Color(0xFF78350F)
                                )
                                Text(
                                    text = state.reinforcementPromptUz,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSpeakEnglish(state.pendingReinforcementEn) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.pendingReinforcementEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimaryDark,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Listen",
                                    tint = BrandPrimary
                                )
                            }
                        }

                        if (!state.reinforcementCompleted) {
                            if (isListening && partialTranscript.isNotBlank()) {
                                Text(
                                    text = "“$partialTranscript”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AccentTealDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = practiceInput,
                                    onValueChange = { practiceInput = it },
                                    placeholder = {
                                        Text(if (isUz) "To‘g‘ri gapni yozing..." else "Write the correct sentence...")
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reinforcement_input")
                                )
                                if (practiceInput.isNotBlank()) {
                                    FilledIconButton(
                                        onClick = { viewModel.submitReinforcementProduction(practiceInput, modality = "text") },
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = BrandPrimary),
                                        modifier = Modifier
                                            .size(50.dp)
                                            .testTag("reinforcement_submit_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Check reinforcement")
                                    }
                                } else {
                                    FilledIconButton(
                                        onClick = {
                                            if (isListening) {
                                                viewModel.stopVoiceTurn()
                                            } else {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    viewModel.startReinforcementVoice()
                                                } else {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = if (isListening) AccentCoral else AccentTeal
                                        ),
                                        modifier = Modifier
                                            .size(50.dp)
                                            .testTag("reinforcement_mic_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                            contentDescription = "Speak reinforcement"
                                        )
                                    }
                                }
                            }
                        }

                        if (state.reinforcementFeedbackUz.isNotBlank()) {
                            Text(
                                text = state.reinforcementFeedbackUz,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (state.reinforcementCompleted) SemanticSuccessDark else AccentCoralDark
                            )
                        }

                        if (state.reinforcementCompleted) {
                            PlayfulTactileButton(
                                onClick = { viewModel.nextRound() },
                                containerColor = SemanticSuccess,
                                lipColor = SemanticSuccessDark,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reinforcement_next_button")
                            ) {
                                Text(
                                    text = if (state.round >= state.totalRounds) {
                                        if (isUz) "Natijani ko‘rish" else "See results"
                                    } else {
                                        if (isUz) "Zo‘r! Keyingi raund" else "Great! Next round"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.nextRound() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (state.round >= state.totalRounds) {
                                        if (isUz) "Keyinroq mustahkamlayman → Natija" else "Skip → Results"
                                    } else {
                                        if (isUz) "Keyingisiga o‘tish" else "Skip to next"
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordTokenTile(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) BrandPrimary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (selected) BrandPrimaryDark else MaterialTheme.colorScheme.outline),
        shadowElevation = if (selected) 0.dp else 2.dp,
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun ChoiceOptionCard(
    label: String,
    isSelected: Boolean,
    isCorrectHighlight: Boolean,
    isWrongHighlight: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        isCorrectHighlight -> SemanticSuccessLight
        isWrongHighlight -> SemanticErrorLight
        isSelected -> BrandPrimaryLight
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isCorrectHighlight -> SemanticSuccess
        isWrongHighlight -> SemanticError
        isSelected -> BrandPrimary
        else -> MaterialTheme.colorScheme.outline
    }
    val textColor = when {
        isCorrectHighlight -> SemanticSuccessDark
        isWrongHighlight -> SemanticError
        isSelected -> BrandPrimaryDark
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (isCorrectHighlight || isWrongHighlight || isSelected) 2.dp else 1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                modifier = Modifier.weight(1f)
            )
            if (isCorrectHighlight) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SemanticSuccess)
            } else if (isWrongHighlight) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = SemanticError)
            }
        }
    }
}

@Composable
private fun GameCelebrationCard(
    state: GameSessionUiState,
    isUz: Boolean,
    onExit: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, AccentAmber),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(AccentAmber, AccentCoral))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            // 3-Star Rating Row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 1..3) {
                    val lit = i <= state.earnedStars
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (lit) AccentAmber else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(if (i == 2) 42.dp else 34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isUz) "Ajoyib natija!" else "Great job!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isUz) {
                    "To‘g‘ri javoblar: ${state.correctRounds} / ${state.totalRounds}. Natijalar va xotira bazaga saqlandi."
                } else {
                    "Correct rounds: ${state.correctRounds} / ${state.totalRounds}. Results saved."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = AccentAmberLight,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "+${state.xpEarned} XP",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB45309)
                        )
                        Text(
                            text = if (isUz) "Jami tajriba" else "Total XP",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Surface(
                    color = AccentCoralLight,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${state.bestStreak}x",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = AccentCoralDark
                        )
                        Text(
                            text = if (isUz) "Eng yaxshi kombo" else "Best combo",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            PlayfulTactileButton(
                onClick = onExit,
                containerColor = SemanticSuccess,
                lipColor = SemanticSuccessDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isUz) "O‘yinlarga qaytish" else "Back to Games", fontWeight = FontWeight.Bold)
            }
        }
    }
}
