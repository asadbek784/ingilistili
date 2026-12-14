package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.core.model.TeacherAnimState
import com.example.core.model.TutorPersona
import com.example.data.local.LearningProfileEntity
import com.example.data.local.LessonCheckpointEntity
import com.example.data.local.SeedCurriculum
import com.example.data.local.UserPreferencesState
import com.example.data.local.UserProfileEntity
import com.example.ui.components.AdventureMascotCanvas
import com.example.ui.components.GameHudBar
import com.example.ui.components.MinimalistTutorAvatar
import com.example.ui.components.MysteryChestNode
import com.example.ui.components.PlayfulTactileButton
import com.example.ui.components.ZigZagAdventureNode
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralDark
import com.example.ui.theme.AccentCoralLight
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletLight
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.BrandPrimaryLight
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticSuccessDark
import com.example.ui.theme.SemanticSuccessLight

@Composable
fun HomeScreen(
    profile: UserProfileEntity?,
    learningProfile: LearningProfileEntity?,
    activeCheckpoint: LessonCheckpointEntity?,
    preferences: UserPreferencesState,
    dueWordCount: Int,
    recommendedGame: GameType,
    adaptiveProfile: AdaptiveLearnerProfile = AdaptiveLearnerProfile(),
    onSelectSessionDuration: (Int) -> Unit,
    onStartOrContinueLesson: () -> Unit,
    onLaunchGame: (GameType, Int, String?) -> Unit,
    onStartTargetedRemedial: () -> Unit = {},
    onOpenMysteryChest: (String, Int) -> Unit,
    onOpenGames: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiLanguage = preferences.uiLanguage
    val tutorPersona = preferences.tutorPersona
    val plannedDurationMinutes = preferences.preferredSessionMinutes
    val isUz = uiLanguage == AppLanguage.UZ
    val name = profile?.learnerName?.ifBlank { "O‘quvchi" } ?: "O‘quvchi"
    val dailyGoal = profile?.dailyGoalMinutes ?: 15
    val todayStudied = learningProfile?.todayMinutesStudied ?: 0
    val rawProgress = (todayStudied.toFloat() / dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(),
        label = "daily_goal_progress"
    )
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var chestBannerText by remember { mutableStateOf<String?>(null) }

    val milestones = SeedCurriculum.adventureMilestones
    val completedNodes = preferences.completedMapNodes
    val nextMilestone = milestones.firstOrNull { it.id !in completedNodes } ?: milestones.last()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Game-First HUD: XP, Fire Streak, Hearts/Energy, Level + Profile
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameHudBar(
                    totalXp = preferences.totalXp,
                    streakDays = preferences.streakDays,
                    energyHearts = preferences.energyHearts,
                    level = preferences.playerLevel,
                    isUz = isUz,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = BrandPrimaryLight,
                    border = BorderStroke(2.dp, BrandPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onOpenProfile() }
                        .testTag("home_profile_badge")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "Profile",
                        tint = BrandPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Chest Reward Celebration Banner
            AnimatedVisibility(visible = chestBannerText != null) {
                Surface(
                    color = AccentAmberLight,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, AccentAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color(0xFFB45309))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = chestBannerText.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF78350F)
                            )
                        }
                        TextButton(onClick = { chestBannerText = null }) {
                            Text("OK", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Hero "To‘xtagan joydan davom etish" / Active Adventure Mission Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(BrandPrimaryDark, BrandPrimary, AccentViolet)))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_learning_1797268778123),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.30f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    BrandPrimaryDark.copy(alpha = 0.78f),
                                    BrandPrimary.copy(alpha = 0.54f),
                                    AccentViolet.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(82.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MinimalistTutorAvatar(
                                    state = TeacherAnimState.IDLE,
                                    audioLevel = 0.25f,
                                    language = uiLanguage,
                                    persona = tutorPersona,
                                    size = 76.dp,
                                    showStatusPill = false
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = if (activeCheckpoint != null) AccentAmber else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = when {
                                        activeCheckpoint != null && isUz -> "To‘xtagan joydan davom etish"
                                        activeCheckpoint != null -> "Continue checkpoint"
                                        isUz -> "Salom, $name! Sarguzasht tayyor"
                                        else -> "Hi $name! Quest ready"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeCheckpoint != null) Color(0xFF1E2433) else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeCheckpoint?.activityTitle ?: if (isUz) nextMilestone.titleUz else nextMilestone.titleEn,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitleText = if (activeCheckpoint != null) {
                                val remM = activeCheckpoint.remainingSeconds / 60
                                val remS = activeCheckpoint.remainingSeconds % 60
                                val remFormatted = String.format("%02d:%02d", remM, remS)
                                if (isUz) {
                                    "${activeCheckpoint.step}/${activeCheckpoint.totalSteps}-qadam • Qoldi: $remFormatted"
                                } else {
                                    "Step ${activeCheckpoint.step}/${activeCheckpoint.totalSteps} • Left: $remFormatted"
                                }
                            } else {
                                if (isUz) {
                                    "Missiya ${nextMilestone.stepNumber}/${milestones.size} • +${nextMilestone.xpReward} XP • $plannedDurationMinutes daq reja"
                                } else {
                                    "Quest ${nextMilestone.stepNumber}/${milestones.size} • +${nextMilestone.xpReward} XP"
                                }
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }

                    // Daily goal mini bar inside hero card
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUz) "Kunlik o‘yin maqsadi" else "Daily quest goal",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Text(
                            text = "$todayStudied / $dailyGoal daq",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AccentAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.08f))
                                .height(9.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(Brush.horizontalGradient(listOf(AccentAmber, SemanticSuccess)))
                        )
                    }

                    if (activeCheckpoint == null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val presets = listOf(15, 30, 45, 60)
                        val isCustom = plannedDurationMinutes !in presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presets.forEach { mins ->
                                val selected = plannedDurationMinutes == mins
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectSessionDuration(mins) },
                                    label = {
                                        Text(
                                            text = if (isUz) "${mins}d" else "${mins}m",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        labelColor = Color.White,
                                        selectedContainerColor = Color.White,
                                        selectedLabelColor = BrandPrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = Color.White.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FilterChip(
                                selected = isCustom,
                                onClick = { showCustomDurationDialog = true },
                                label = {
                                    Text(
                                        text = if (isCustom) {
                                            if (isUz) "${plannedDurationMinutes}d" else "${plannedDurationMinutes}m"
                                        } else "+",
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = if (!isCustom) {
                                    {
                                        Icon(
                                            Icons.Filled.Tune,
                                            contentDescription = if (isUz) "Maxsus vaqt" else "Custom duration",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    labelColor = Color.White,
                                    iconColor = Color.White,
                                    selectedContainerColor = AccentAmber,
                                    selectedLabelColor = Color(0xFF1E2433)
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isCustom,
                                    borderColor = Color.White.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.testTag("home_custom_duration_chip")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    PlayfulTactileButton(
                        onClick = {
                            if (activeCheckpoint != null && activeCheckpoint.activityType == "GAME") {
                                val g = GameType.entries.firstOrNull { it.name == activeCheckpoint.activityId }
                                if (g != null) {
                                    onLaunchGame(g, activeCheckpoint.step, nextMilestone.id)
                                } else {
                                    onStartOrContinueLesson()
                                }
                            } else if (activeCheckpoint != null) {
                                onStartOrContinueLesson()
                            } else {
                                onLaunchGame(nextMilestone.gameType, 1, nextMilestone.id)
                            }
                        },
                        containerColor = AccentAmber,
                        lipColor = Color(0xFFD97706),
                        contentColor = Color(0xFF1E2433),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_primary_lesson_button")
                    ) {
                        Icon(
                            imageVector = if (activeCheckpoint != null) Icons.Filled.Bookmark else Icons.Filled.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                activeCheckpoint != null && isUz -> "To‘xtagan joydan davom etish"
                                activeCheckpoint != null -> "Continue from checkpoint"
                                isUz -> "Missiyani boshlash (+${nextMilestone.xpReward} XP)"
                                else -> "Start quest (+${nextMilestone.xpReward} XP)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Animated Mascot Companion greeting next to the Adventure Map
            AdventureMascotCanvas(
                encouragementText = if (isUz) {
                    "Olg‘a, $name! Pastdagi sarguzasht yo‘lidan yurib Sirli Sandiqlarni och va XP yig‘!"
                } else {
                    "Go $name! Follow the zig-zag adventure trail and unlock Mystery Chests!"
                },
                modifier = Modifier.fillMaxWidth()
            )

            // 3D Zig-Zag Adventure Map Card
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isUz) "Sarguzasht xaritasi" else "Adventure Trail",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isUz) "Har bir tugun — jonli inglizcha o‘yin" else "Every node is a live mini-game",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = BrandPrimaryLight,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "${completedNodes.size} / ${milestones.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Zig-Zag S-Curve Trail with Alternating Offsets + Mystery Chests
                    val zigZagMultipliers = listOf(0f, 0.24f, -0.24f, 0.22f, -0.22f, 0f)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(300f)
                        val maxShiftDp = (maxWidth * 0.24f).coerceAtMost(72.dp)

                        // Background curved trail canvas
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(vertical = 48.dp)
                        ) {
                            val stepHeight = size.height / (milestones.size - 1).coerceAtLeast(1)
                            for (i in 0 until milestones.lastIndex) {
                                val startX = size.width * 0.5f + (widthPx * zigZagMultipliers[i] * 0.65f)
                                val endX = size.width * 0.5f + (widthPx * zigZagMultipliers[i + 1] * 0.65f)
                                val startY = i * stepHeight
                                val endY = (i + 1) * stepHeight
                                val path = Path().apply {
                                    moveTo(startX, startY)
                                    cubicTo(
                                        startX,
                                        (startY + endY) / 2f,
                                        endX,
                                        (startY + endY) / 2f,
                                        endX,
                                        endY
                                    )
                                }
                                val segmentDone = milestones[i].id in completedNodes
                                drawPath(
                                    path = path,
                                    color = if (segmentDone) SemanticSuccess.copy(alpha = 0.55f) else BrandPrimary.copy(alpha = 0.22f),
                                    style = Stroke(
                                        width = 8.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 16f), 0f)
                                    )
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            milestones.forEachIndexed { idx, milestone ->
                                val isCompleted = milestone.id in completedNodes
                                val isActive = milestone.id == nextMilestone.id
                                val isLocked = !isCompleted && !isActive && milestone.stepNumber > nextMilestone.stepNumber
                                val hasCp = activeCheckpoint != null &&
                                    activeCheckpoint.activityType == "GAME" &&
                                    activeCheckpoint.activityId == milestone.gameType.name
                                val shiftX = maxShiftDp * (zigZagMultipliers.getOrElse(idx) { 0f } / 0.24f)

                                ZigZagAdventureNode(
                                    stepNumber = milestone.stepNumber,
                                    title = if (isUz) milestone.titleUz else milestone.titleEn,
                                    subtitle = milestone.subtitleUz,
                                    xpReward = milestone.xpReward,
                                    isCompleted = isCompleted,
                                    isActive = isActive,
                                    isLocked = isLocked,
                                    hasCheckpoint = hasCp,
                                    isUz = isUz,
                                    onClick = {
                                        onLaunchGame(
                                            milestone.gameType,
                                            if (hasCp) activeCheckpoint?.step ?: 1 else 1,
                                            milestone.id
                                        )
                                    },
                                    modifier = Modifier.offset(x = shiftX)
                                )

                                // Mystery Treasure Chest between milestones
                                if (milestone.chestAfterId != null) {
                                    val chestId = milestone.chestAfterId
                                    val chestOpened = chestId in preferences.openedChestIds
                                    val chestUnlocked = if (chestId == "chest_welcome") {
                                        true
                                    } else {
                                        completedNodes.size >= 2 || preferences.totalXp >= 60
                                    }
                                    MysteryChestNode(
                                        chestId = chestId,
                                        isUnlocked = chestUnlocked,
                                        isOpened = chestOpened,
                                        bonusXp = milestone.chestXpReward,
                                        isUz = isUz,
                                        onOpenChest = {
                                            onOpenMysteryChest(chestId, milestone.chestXpReward)
                                            chestBannerText = if (isUz) {
                                                "Tabriklaymiz! Sirli Sandiqdan +${milestone.chestXpReward} XP va +1 ❤️ olindi!"
                                            } else {
                                                "Awesome! Mystery Chest gave +${milestone.chestXpReward} XP & +1 ❤️!"
                                            }
                                        },
                                        modifier = Modifier.offset(x = -shiftX * 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Smart Weak-Spot Diagnosis & One-Tap Targeted Mission Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, AccentCoral.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_weak_spot_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = AccentCoralLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = null,
                                tint = AccentCoralDark,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUz) "Zaif joy va maqsadli mashq" else "Weak Spot & Targeted Drill",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isUz) adaptiveProfile.targetedMissionTitleUz else adaptiveProfile.targetedMissionTitleEn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentCoralDark
                            )
                        }
                    }
                    Text(
                        text = if (isUz) adaptiveProfile.weakSpotSummaryUz else adaptiveProfile.weakSpotSummaryEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PlayfulTactileButton(
                        onClick = onStartTargetedRemedial,
                        containerColor = AccentCoral,
                        lipColor = AccentCoralDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_targeted_remedial_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUz) "Mashqni boshlash" else "Start targeted drill",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom Quick Action Row: Memory Review & AI Live Tutor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = AccentCoralLight),
                    border = BorderStroke(1.5.dp, AccentCoral.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenGames() }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Surface(
                            color = AccentCoral,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = Color.White, modifier = Modifier.padding(8.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isUz) "Xotirani takrorlash" else "Memory review",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AccentCoralDark
                        )
                        Text(
                            text = if (isUz) "$dueWordCount ta so‘z navbatda" else "$dueWordCount words due",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = AccentCoralDark, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isUz) "Tezkor o‘yin" else "Quick refresh",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentCoralDark
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = AccentVioletLight),
                    border = BorderStroke(1.5.dp, AccentViolet.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onLaunchGame(recommendedGame, 1, null) }
                        .testTag("home_recommended_game_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Surface(
                            color = AccentViolet,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.padding(8.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isUz) "AI tavsiyasi" else "AI Pick",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AccentViolet
                        )
                        Text(
                            text = if (isUz) recommendedGame.titleUz else recommendedGame.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isUz) "+30 XP raund" else "+30 XP quest",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentViolet
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = AccentViolet, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCustomDurationDialog) {
        var customMins by remember(plannedDurationMinutes) {
            mutableIntStateOf(plannedDurationMinutes.coerceIn(5, 120))
        }
        AlertDialog(
            onDismissRequest = { showCustomDurationDialog = false },
            title = {
                Text(if (isUz) "Dars vaqtini belgilang" else "Set custom lesson time")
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
                        onSelectSessionDuration(customMins)
                    }
                ) {
                    Text(if (isUz) "Tasdiqlash" else "Confirm", fontWeight = FontWeight.Bold)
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
