package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AdaptiveLearnerProfile
import com.example.core.model.AppLanguage
import com.example.core.model.GameType
import com.example.ui.components.GamifiedStatChip
import com.example.ui.components.PlayfulTactileButton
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
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticSuccessLight

private data class GamePalette(
    val cardBg: Color,
    val iconBg: Color,
    val accent: Color,
    val xpReward: Int
)

@Composable
fun GamesScreen(
    recommendedGame: GameType,
    adaptiveProfile: AdaptiveLearnerProfile = AdaptiveLearnerProfile(),
    uiLanguage: AppLanguage,
    onSelectGame: (GameType) -> Unit,
    modifier: Modifier = Modifier
) {
    val isUz = uiLanguage == AppLanguage.UZ
    val adventureGames = listOf(
        GameType.ROLEPLAY_QUEST,
        GameType.BUG_HUNTER,
        GameType.SPEED_RUSH,
        GameType.CAMERA_MISSION
    )
    val skillGames = GameType.entries.filter { it !in adventureGames }
    val adventurePairs = adventureGames.chunked(2)
    val skillPairs = skillGames.chunked(2)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = if (isUz) "O‘yinlar olami" else "Learning Games",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isUz) {
                        "Qiziqarli raundlar, kombo bonuslar va har bir bosqichda checkpoint."
                    } else {
                        "Playful rounds with combo bonuses and automatic checkpoints."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Featured AI Recommended Game Hero Banner with Stitch 3D Arcade Art
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(BrandPrimaryDark, AccentTealDark)))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_games_arcade_1797268778415),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.36f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    BrandPrimaryDark.copy(alpha = 0.55f),
                                    BrandPrimary.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = AccentAmber,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFF1E2433),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isUz) "AI tavsiyasi • +30 XP" else "AI Pick • +30 XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E2433)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${recommendedGame.durationMinutes} daq",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = iconForGame(recommendedGame),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.padding(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = recommendedGame.titleEn,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isUz) recommendedGame.goalUz else recommendedGame.goalEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    PlayfulTactileButton(
                        onClick = { onSelectGame(recommendedGame) },
                        containerColor = AccentAmber,
                        lipColor = Color(0xFFD97706),
                        contentColor = Color(0xFF1E2433),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUz) "Hoziroq o‘ynash" else "Play now",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Adaptive AI Live Telemetry Insight Chip
        if (adaptiveProfile.totalObservedEvents > 0) {
            item {
                Surface(
                    color = AccentSkyLight,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.35f)),
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = BrandPrimaryDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUz) {
                                    "Aqlli Kuzatuvchi: ${adaptiveProfile.difficultyDirective.labelUz}"
                                } else {
                                    "Smart Adaptive AI: ${adaptiveProfile.difficultyDirective.labelEn}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimaryDark
                            )
                            Text(
                                text = if (isUz) {
                                    "Qulay usul: ${adaptiveProfile.preferredModalityUz} • Aniqlik: ${adaptiveProfile.recentAccuracyPercent}%"
                                } else {
                                    "Best format: ${adaptiveProfile.preferredModalityEn} • Accuracy: ${adaptiveProfile.recentAccuracyPercent}%"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = if (isUz) "Sarguzasht O‘yinlari (Game-First)" else "Adventure Quests",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Flagship 4 Game-First Adventure Modes
        items(adventurePairs) { pair ->
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { game ->
                    GameArcadeTile(
                        game = game,
                        isRecommended = game == recommendedGame,
                        isUz = isUz,
                        onClick = { onSelectGame(game) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = if (isUz) "Ko‘nikma Mashqlari" else "Skill Builders",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Classic Skill Builders Grid
        items(skillPairs) { pair ->
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { game ->
                    GameArcadeTile(
                        game = game,
                        isRecommended = game == recommendedGame,
                        isUz = isUz,
                        onClick = { onSelectGame(game) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun GameArcadeTile(
    game: GameType,
    isRecommended: Boolean,
    isUz: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = paletteForGame(game)
    // Tactile 3D lip wrapper
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(palette.accent.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
            .padding(bottom = 4.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
            border = BorderStroke(
                width = if (isRecommended) 2.dp else 1.2.dp,
                color = if (isRecommended) palette.accent else palette.accent.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .testTag("game_card_${game.name.lowercase()}")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.iconBg,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = iconForGame(game),
                            contentDescription = game.titleEn,
                            tint = Color.White,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play ${game.titleEn}",
                            tint = palette.accent,
                            modifier = Modifier.padding(7.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = game.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isUz) game.goalUz else game.goalEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GamifiedStatChip(
                        icon = Icons.Filled.Star,
                        label = "+${palette.xpReward}",
                        containerColor = Color.White,
                        contentColor = palette.accent,
                        borderColor = palette.accent.copy(alpha = 0.25f)
                    )
                    Text(
                        text = "${game.durationMinutes} daq",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                }
            }
        }
    }
}

private fun paletteForGame(game: GameType): GamePalette = when (game) {
    GameType.ROLEPLAY_QUEST -> GamePalette(AccentTealLight, AccentTeal, AccentTealDark, 40)
    GameType.BUG_HUNTER -> GamePalette(AccentCoralLight, AccentCoral, AccentCoralDark, 30)
    GameType.SPEED_RUSH -> GamePalette(AccentAmberLight, AccentAmber, Color(0xFFB45309), 35)
    GameType.CAMERA_MISSION -> GamePalette(AccentSkyLight, AccentSky, BrandPrimaryDark, 40)
    GameType.WORD_MATCH -> GamePalette(BrandPrimaryLight, BrandPrimary, BrandPrimary, 20)
    GameType.SENTENCE_BUILDER -> GamePalette(AccentTealLight, AccentTeal, AccentTeal, 25)
    GameType.LISTEN_AND_CHOOSE -> GamePalette(AccentSkyLight, AccentSky, AccentSky, 20)
    GameType.SPEAK_WITH_TEACHER -> GamePalette(AccentCoralLight, AccentCoral, AccentCoralDark, 35)
    GameType.MEMORY_CARDS -> GamePalette(AccentAmberLight, AccentAmber, Color(0xFFB45309), 20)
    GameType.STORY_ADVENTURE -> GamePalette(AccentVioletLight, AccentViolet, AccentViolet, 30)
    GameType.GRAMMAR_CHALLENGE -> GamePalette(SemanticSuccessLight, SemanticSuccess, SemanticSuccess, 25)
    GameType.REAL_LIFE_SIMULATOR -> GamePalette(AccentCoralLight, AccentCoralDark, AccentCoralDark, 40)
}

private fun iconForGame(game: GameType): ImageVector = when (game) {
    GameType.ROLEPLAY_QUEST -> Icons.Filled.Storefront
    GameType.BUG_HUNTER -> Icons.Filled.BugReport
    GameType.SPEED_RUSH -> Icons.Filled.Bolt
    GameType.CAMERA_MISSION -> Icons.Filled.CameraAlt
    GameType.WORD_MATCH -> Icons.Filled.Extension
    GameType.SENTENCE_BUILDER -> Icons.Filled.Spellcheck
    GameType.LISTEN_AND_CHOOSE -> Icons.AutoMirrored.Filled.VolumeUp
    GameType.SPEAK_WITH_TEACHER -> Icons.Filled.Mic
    GameType.MEMORY_CARDS -> Icons.Filled.Style
    GameType.STORY_ADVENTURE -> Icons.AutoMirrored.Filled.MenuBook
    GameType.GRAMMAR_CHALLENGE -> Icons.Filled.Psychology
    GameType.REAL_LIFE_SIMULATOR -> Icons.Filled.RecordVoiceOver
}
