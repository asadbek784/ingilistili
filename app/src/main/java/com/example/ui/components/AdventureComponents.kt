package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticSuccessDark

/**
 * Top Game HUD showing XP, Fire Streak, Hearts/Energy, and Level badge.
 */
@Composable
fun GameHudBar(
    totalXp: Int,
    streakDays: Int,
    energyHearts: Int,
    level: Int,
    isUz: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HudBadgePill(
            icon = Icons.Filled.Star,
            value = "$totalXp XP",
            containerColor = AccentAmberLight,
            contentColor = Color(0xFFB45309),
            borderColor = AccentAmber.copy(alpha = 0.55f),
            modifier = Modifier
                .weight(1f)
                .testTag("hud_xp_badge")
        )
        HudBadgePill(
            icon = Icons.Filled.LocalFireDepartment,
            value = "$streakDays",
            containerColor = AccentCoralLight,
            contentColor = AccentCoralDark,
            borderColor = AccentCoral.copy(alpha = 0.45f),
            modifier = Modifier.testTag("hud_streak_badge")
        )
        HudBadgePill(
            icon = Icons.Filled.Favorite,
            value = "$energyHearts/5",
            containerColor = Color(0xFFFFE4E6),
            contentColor = Color(0xFFE11D48),
            borderColor = Color(0xFFF43F5E).copy(alpha = 0.4f),
            modifier = Modifier.testTag("hud_energy_badge")
        )
        HudBadgePill(
            icon = Icons.Filled.EmojiEvents,
            value = if (isUz) "Daraja $level" else "Lvl $level",
            containerColor = AccentVioletLight,
            contentColor = AccentViolet,
            borderColor = AccentViolet.copy(alpha = 0.4f),
            modifier = Modifier.testTag("hud_level_badge")
        )
    }
}

@Composable
private fun HudBadgePill(
    icon: ImageVector,
    value: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Cheerful animated companion mascot standing beside the zig-zag adventure map.
 */
@Composable
fun AdventureMascotCanvas(
    encouragementText: String,
    modifier: Modifier = Modifier,
    mascotSize: Dp = 92.dp
) {
    val infinite = rememberInfiniteTransition(label = "mascot_anim")
    val bobOffset by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )
    val waveAngle by infinite.animateFloat(
        initialValue = -16f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_wave"
    )
    val blinkScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_blink"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(mascotSize)
                .offset(y = bobOffset.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(mascotSize)) {
                val w = size.width
                val h = size.height
                val centerX = w * 0.5f
                val bodyTop = h * 0.22f

                // Ground soft shadow
                drawOval(
                    color = BrandPrimary.copy(alpha = 0.14f),
                    topLeft = Offset(w * 0.18f, h * 0.87f),
                    size = Size(w * 0.64f, h * 0.10f)
                )

                // Waving left arm
                rotate(degrees = waveAngle, pivot = Offset(w * 0.23f, h * 0.56f)) {
                    drawRoundRect(
                        color = AccentTeal,
                        topLeft = Offset(w * 0.07f, h * 0.44f),
                        size = Size(w * 0.18f, h * 0.14f),
                        cornerRadius = CornerRadius(24f, 24f)
                    )
                }

                // Right arm
                drawRoundRect(
                    color = AccentTealDark,
                    topLeft = Offset(w * 0.75f, h * 0.54f),
                    size = Size(w * 0.15f, h * 0.13f),
                    cornerRadius = CornerRadius(24f, 24f)
                )

                // Antenna / crest feather
                drawLine(
                    color = AccentAmber,
                    start = Offset(centerX, bodyTop),
                    end = Offset(centerX, h * 0.08f),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = AccentAmber,
                    radius = w * 0.075f,
                    center = Offset(centerX, h * 0.08f)
                )

                // Cute ears/tufts
                drawCircle(
                    color = BrandPrimaryDark,
                    radius = w * 0.11f,
                    center = Offset(w * 0.26f, h * 0.26f)
                )
                drawCircle(
                    color = BrandPrimaryDark,
                    radius = w * 0.11f,
                    center = Offset(w * 0.74f, h * 0.26f)
                )

                // Main rounded buddy body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(AccentSky, BrandPrimary)
                    ),
                    topLeft = Offset(w * 0.18f, bodyTop),
                    size = Size(w * 0.64f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
                )

                // Warm belly patch
                drawOval(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(w * 0.30f, h * 0.54f),
                    size = Size(w * 0.40f, h * 0.25f)
                )

                // Rosy cheeks
                drawCircle(
                    color = AccentCoral.copy(alpha = 0.45f),
                    radius = w * 0.06f,
                    center = Offset(w * 0.29f, h * 0.46f)
                )
                drawCircle(
                    color = AccentCoral.copy(alpha = 0.45f),
                    radius = w * 0.06f,
                    center = Offset(w * 0.71f, h * 0.46f)
                )

                // Expressive eyes
                val eyeRadius = w * 0.065f * blinkScale
                drawCircle(color = Color.White, radius = w * 0.095f, center = Offset(w * 0.38f, h * 0.39f))
                drawCircle(color = Color.White, radius = w * 0.095f, center = Offset(w * 0.62f, h * 0.39f))
                drawCircle(color = Color(0xFF1E293B), radius = eyeRadius, center = Offset(w * 0.39f, h * 0.39f))
                drawCircle(color = Color(0xFF1E293B), radius = eyeRadius, center = Offset(w * 0.63f, h * 0.39f))
                drawCircle(color = Color.White, radius = w * 0.022f, center = Offset(w * 0.41f, h * 0.37f))
                drawCircle(color = Color.White, radius = w * 0.022f, center = Offset(w * 0.65f, h * 0.37f))

                // Cheerful smile
                val smile = Path().apply {
                    moveTo(w * 0.42f, h * 0.48f)
                    quadraticTo(centerX, h * 0.56f, w * 0.58f, h * 0.48f)
                }
                drawPath(
                    path = smile,
                    color = Color(0xFF1E293B),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }
        }

        Surface(
            color = Color.White,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomEnd = 18.dp,
                bottomStart = 4.dp
            ),
            border = BorderStroke(1.5.dp, BrandPrimary.copy(alpha = 0.25f)),
            shadowElevation = 3.dp,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = encouragementText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

/**
 * 3D Tactile Circular Adventure Map Node with progress ring and floating BOSHLASH / DAVOM ETISH callout.
 */
@Composable
fun ZigZagAdventureNode(
    stepNumber: Int,
    title: String,
    subtitle: String,
    xpReward: Int,
    isCompleted: Boolean,
    isActive: Boolean,
    isLocked: Boolean,
    hasCheckpoint: Boolean,
    isUz: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset = if (isPressed && !isLocked) 4.dp else 0.dp

    val infinite = rememberInfiniteTransition(label = "node_pulse_$stepNumber")
    val calloutBounce by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "callout_bounce"
    )
    val haloScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    val topColor = when {
        isCompleted -> SemanticSuccess
        isActive -> BrandPrimary
        else -> Color(0xFFE2E8F0)
    }
    val lipColor = when {
        isCompleted -> SemanticSuccessDark
        isActive -> BrandPrimaryDark
        else -> Color(0xFFCBD5E1)
    }
    val iconColor = if (isLocked) Color(0xFF64748B) else Color.White

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (isActive) {
            Surface(
                color = AccentAmber,
                shape = RoundedCornerShape(50.dp),
                border = BorderStroke(2.dp, Color(0xFFB45309)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .offset(y = calloutBounce.dp)
                    .padding(bottom = 6.dp)
            ) {
                Text(
                    text = when {
                        hasCheckpoint && isUz -> "DAVOM ETISH"
                        hasCheckpoint -> "CONTINUE"
                        isUz -> "BOSHLASH"
                        else -> "START"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E2433),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(96.dp)
        ) {
            if (isActive) {
                // Active circular progress halo
                Canvas(
                    modifier = Modifier.size((92 * haloScale).dp)
                ) {
                    val stroke = 6.dp.toPx()
                    drawCircle(
                        color = AccentAmber.copy(alpha = 0.28f),
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(AccentAmber, AccentCoral, BrandPrimary, AccentAmber)),
                        startAngle = -90f,
                        sweepAngle = if (hasCheckpoint) 235f else 145f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            // 3D Tactile Round Pedestal Button
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clickable(
                        enabled = true,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .testTag("adventure_node_$stepNumber"),
                contentAlignment = Alignment.TopCenter
            ) {
                // Bottom 3D lip
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .offset(y = 6.dp)
                        .clip(CircleShape)
                        .background(lipColor)
                )
                // Top tactile face
                Surface(
                    shape = CircleShape,
                    color = topColor,
                    border = BorderStroke(3.dp, Color.White),
                    modifier = Modifier
                        .size(74.dp)
                        .offset(y = pressOffset)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isCompleted -> Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = title,
                                tint = iconColor,
                                modifier = Modifier.size(34.dp)
                            )
                            isActive -> Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = title,
                                tint = iconColor,
                                modifier = Modifier.size(36.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = title,
                                tint = iconColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = if (isActive) BrandPrimaryLight else Color.White.copy(alpha = 0.92f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) BrandPrimary else MaterialTheme.colorScheme.outline
            )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isLocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$subtitle • +$xpReward XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) BrandPrimaryDark else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Interactive Mystery Treasure Chest placed between Zig-Zag path milestones.
 */
@Composable
fun MysteryChestNode(
    chestId: String,
    isUnlocked: Boolean,
    isOpened: Boolean,
    bonusXp: Int,
    isUz: Boolean,
    onOpenChest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "chest_$chestId")
    val wobble by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chest_wobble"
    )
    val lidLift by animateFloatAsState(
        targetValue = if (isOpened) 1f else 0f,
        animationSpec = spring(),
        label = "chest_lid"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = isUnlocked && !isOpened, onClick = onOpenChest)
            .padding(6.dp)
            .testTag("mystery_chest_$chestId")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(66.dp)
                .rotate(if (isUnlocked && !isOpened) wobble else 0f)
        ) {
            Canvas(modifier = Modifier.size(62.dp)) {
                val w = size.width
                val h = size.height
                val baseColor = when {
                    isOpened -> Color(0xFF94A3B8)
                    isUnlocked -> Color(0xFFD97706)
                    else -> Color(0xFFCBD5E1)
                }
                val trimColor = when {
                    isOpened -> Color(0xFFCBD5E1)
                    isUnlocked -> AccentAmber
                    else -> Color(0xFF94A3B8)
                }

                // Glow behind ready chest
                if (isUnlocked && !isOpened) {
                    drawCircle(
                        color = AccentAmber.copy(alpha = 0.35f),
                        radius = w * 0.48f
                    )
                }

                // Chest lower box
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(w * 0.14f, h * 0.44f),
                    size = Size(w * 0.72f, h * 0.42f),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                // Chest lid (lifts up if opened)
                val lidOffsetY = h * (0.20f - lidLift * 0.08f)
                drawRoundRect(
                    color = trimColor,
                    topLeft = Offset(w * 0.12f, lidOffsetY),
                    size = Size(w * 0.76f, h * 0.25f),
                    cornerRadius = CornerRadius(16f, 16f)
                )

                // Vertical gold straps
                drawRect(
                    color = trimColor,
                    topLeft = Offset(w * 0.26f, h * 0.44f),
                    size = Size(w * 0.10f, h * 0.42f)
                )
                drawRect(
                    color = trimColor,
                    topLeft = Offset(w * 0.64f, h * 0.44f),
                    size = Size(w * 0.10f, h * 0.42f)
                )

                // Center lock clasp
                drawCircle(
                    color = Color.White,
                    radius = w * 0.09f,
                    center = Offset(w * 0.50f, h * 0.47f)
                )
                drawCircle(
                    color = Color(0xFF1E293B),
                    radius = w * 0.04f,
                    center = Offset(w * 0.50f, h * 0.47f)
                )
            }
        }

        Surface(
            color = when {
                isOpened -> AccentTealLight
                isUnlocked -> AccentAmberLight
                else -> Color(0xFFF1F5F9)
            },
            shape = RoundedCornerShape(50.dp),
            border = BorderStroke(
                1.dp,
                when {
                    isOpened -> AccentTeal.copy(alpha = 0.4f)
                    isUnlocked -> AccentAmber
                    else -> Color(0xFFCBD5E1)
                }
            )
        ) {
            Text(
                text = when {
                    isOpened && isUz -> "Ochildi • +$bonusXp XP"
                    isOpened -> "Opened • +$bonusXp XP"
                    isUnlocked && isUz -> "Sirli Sandiq! Ochish"
                    isUnlocked -> "Mystery Chest! Tap"
                    isUz -> "Sirli Sandiq (yopiq)"
                    else -> "Locked Chest"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = when {
                    isOpened -> AccentTealDark
                    isUnlocked -> Color(0xFF92400E)
                    else -> Color(0xFF64748B)
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
