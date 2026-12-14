package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.AppLanguage
import com.example.core.model.TeacherAnimState
import com.example.core.model.TutorEmotion
import com.example.core.model.TutorPersona
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.BrandPrimaryLight
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Expressive "Simaylik" Minimalist Tutor Avatar with live voice wave rings,
 * emotion-driven facial mimika (brows, blinking eyes, cheeks, smile/equalizer),
 * and persona tone styling (Friendly vs. Strict Teacher).
 */
@Composable
fun MinimalistTutorAvatar(
    state: TeacherAnimState,
    audioLevel: Float,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    emotion: TutorEmotion = TutorEmotion.CALM,
    persona: TutorPersona = TutorPersona.FRIENDLY,
    size: Dp = 180.dp,
    showStatusPill: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tutor_avatar_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val blinkCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )
    val isBlinking = blinkCycle > 0.94f

    val reactiveLevel by animateFloatAsState(
        targetValue = when (state) {
            TeacherAnimState.TEACHER_SPEAKING -> audioLevel.coerceAtLeast(0.45f)
            TeacherAnimState.TEACHER_LISTENING -> audioLevel.coerceAtLeast(0.35f)
            TeacherAnimState.ANSWER_CORRECT, TeacherAnimState.LESSON_COMPLETED -> 0.72f
            else -> 0.12f
        },
        animationSpec = spring(),
        label = "reactive_level"
    )

    val ringColor by animateColorAsState(
        targetValue = when {
            state == TeacherAnimState.TEACHER_LISTENING -> AccentTeal
            state == TeacherAnimState.TEACHER_THINKING -> SemanticWarning
            state == TeacherAnimState.ANSWER_CORRECT || state == TeacherAnimState.LESSON_COMPLETED ||
                emotion == TutorEmotion.HAPPY || emotion == TutorEmotion.PROUD -> SemanticSuccess
            state == TeacherAnimState.ANSWER_RETRY -> SemanticWarning
            persona == TutorPersona.STRICT_TEACHER || emotion == TutorEmotion.SERIOUS -> BrandPrimaryDark
            else -> BrandPrimary
        },
        label = "ring_color"
    )

    val statusText = if (language == AppLanguage.UZ) state.labelUz else state.labelEn

    Column(
        modifier = modifier.semantics {
            contentDescription = "UzEng AI Ustoz holati: $statusText"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseRadius = (this.size.minDimension / 2f) * 0.48f

                // Concentric voice wave rings
                for (ringIndex in 1..3) {
                    val pulseOffset = ((phase / (2f * PI.toFloat())) + ringIndex * 0.33f) % 1f
                    val expansion = when (state) {
                        TeacherAnimState.TEACHER_SPEAKING,
                        TeacherAnimState.TEACHER_LISTENING -> 1f + pulseOffset * (0.45f + reactiveLevel * 0.35f)
                        TeacherAnimState.ANSWER_CORRECT,
                        TeacherAnimState.LESSON_COMPLETED -> 1f + pulseOffset * 0.65f
                        else -> 1f + (ringIndex * 0.13f) * breathe
                    }
                    val alpha = when (state) {
                        TeacherAnimState.IDLE -> (0.16f - ringIndex * 0.04f).coerceAtLeast(0.04f)
                        else -> ((1f - pulseOffset) * 0.35f).coerceIn(0.05f, 0.38f)
                    }
                    drawCircle(
                        color = ringColor.copy(alpha = alpha),
                        radius = baseRadius * expansion,
                        center = center,
                        style = Stroke(width = (3.5f - ringIndex * 0.5f).dp.toPx())
                    )
                }

                // Soft glow behind avatar disc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ringColor.copy(alpha = 0.24f),
                            BrandPrimaryLight.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * 1.42f
                    ),
                    radius = baseRadius * 1.42f,
                    center = center
                )

                // Core disc
                val coreRadius = baseRadius * (if (state == TeacherAnimState.IDLE) breathe else 1f)
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(ringColor, BrandPrimary),
                        start = Offset(center.x - coreRadius, center.y - coreRadius),
                        end = Offset(center.x + coreRadius, center.y + coreRadius)
                    ),
                    radius = coreRadius,
                    center = center
                )

                // Warm cheek glow when happy / encouraging / proud
                val showWarmCheeks = emotion == TutorEmotion.HAPPY ||
                    emotion == TutorEmotion.PROUD ||
                    emotion == TutorEmotion.ENCOURAGING ||
                    state == TeacherAnimState.ANSWER_CORRECT
                if (showWarmCheeks) {
                    val cheekY = center.y + coreRadius * 0.1f
                    val cheekX = coreRadius * 0.44f
                    drawCircle(
                        color = Color(0xFFFFB4C8).copy(alpha = 0.34f),
                        radius = coreRadius * 0.16f,
                        center = Offset(center.x - cheekX, cheekY)
                    )
                    drawCircle(
                        color = Color(0xFFFFB4C8).copy(alpha = 0.34f),
                        radius = coreRadius * 0.16f,
                        center = Offset(center.x + cheekX, cheekY)
                    )
                }

                // Expressive eyebrows ("simaylik" mimika)
                val eyeOffsetX = coreRadius * 0.31f
                val eyeOffsetY = -coreRadius * 0.12f
                val eyeRadius = coreRadius * 0.088f
                val browY = eyeOffsetY - coreRadius * 0.18f
                val browHalfW = coreRadius * 0.12f
                val browSlope = when {
                    persona == TutorPersona.STRICT_TEACHER || emotion == TutorEmotion.SERIOUS -> coreRadius * 0.03f
                    emotion == TutorEmotion.ENCOURAGING || state == TeacherAnimState.ANSWER_RETRY -> -coreRadius * 0.035f
                    else -> 0f
                }
                // Left brow
                drawLine(
                    color = Color.White.copy(alpha = 0.9f),
                    start = Offset(center.x - eyeOffsetX - browHalfW, center.y + browY - browSlope),
                    end = Offset(center.x - eyeOffsetX + browHalfW, center.y + browY + browSlope),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Right brow
                drawLine(
                    color = Color.White.copy(alpha = 0.9f),
                    start = Offset(center.x + eyeOffsetX - browHalfW, center.y + browY + browSlope),
                    end = Offset(center.x + eyeOffsetX + browHalfW, center.y + browY - browSlope),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Eyes (happy squint, blinking, or expressive open eyes with highlight)
                val isHappySquint = state == TeacherAnimState.ANSWER_CORRECT ||
                    state == TeacherAnimState.LESSON_COMPLETED ||
                    emotion == TutorEmotion.HAPPY ||
                    emotion == TutorEmotion.PROUD

                if (isHappySquint) {
                    for (sign in listOf(-1f, 1f)) {
                        drawArc(
                            color = Color.White,
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(
                                center.x + sign * eyeOffsetX - eyeRadius * 1.3f,
                                center.y + eyeOffsetY - eyeRadius
                            ),
                            size = Size(eyeRadius * 2.6f, eyeRadius * 2.2f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                } else if (isBlinking) {
                    for (sign in listOf(-1f, 1f)) {
                        drawLine(
                            color = Color.White,
                            start = Offset(center.x + sign * eyeOffsetX - eyeRadius, center.y + eyeOffsetY),
                            end = Offset(center.x + sign * eyeOffsetX + eyeRadius, center.y + eyeOffsetY),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    for (sign in listOf(-1f, 1f)) {
                        val ex = center.x + sign * eyeOffsetX
                        val ey = center.y + eyeOffsetY
                        drawCircle(color = Color.White, radius = eyeRadius, center = Offset(ex, ey))
                        drawCircle(
                            color = ringColor.copy(alpha = 0.85f),
                            radius = eyeRadius * 0.45f,
                            center = Offset(ex + eyeRadius * 0.14f, ey + eyeRadius * 0.08f)
                        )
                    }
                }

                // Expressive mouth / live voice equalizer
                val mouthCenterY = center.y + coreRadius * 0.28f
                when (state) {
                    TeacherAnimState.TEACHER_SPEAKING,
                    TeacherAnimState.TEACHER_LISTENING -> {
                        val barCount = 5
                        val barWidth = coreRadius * 0.09f
                        val spacing = coreRadius * 0.16f
                        val totalWidth = (barCount - 1) * spacing
                        for (i in 0 until barCount) {
                            val wave = kotlin.math.abs(sin(phase * 2.2f + i * 0.85f))
                            val barHeight = coreRadius * (0.14f + wave * 0.34f * reactiveLevel)
                            val x = center.x - totalWidth / 2f + i * spacing - barWidth / 2f
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(x, mouthCenterY - barHeight / 2f),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }
                    }

                    TeacherAnimState.TEACHER_THINKING -> {
                        for (i in -1..1) {
                            val dotBounce = sin(phase * 2f + i * 1.1f) * coreRadius * 0.06f
                            drawCircle(
                                color = Color.White,
                                radius = coreRadius * 0.065f,
                                center = Offset(
                                    center.x + i * coreRadius * 0.22f,
                                    mouthCenterY + dotBounce
                                )
                            )
                        }
                    }

                    else -> {
                        if (persona == TutorPersona.STRICT_TEACHER && emotion == TutorEmotion.SERIOUS) {
                            // Calm composed line/slight smile
                            drawArc(
                                color = Color.White,
                                startAngle = 35f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(center.x - coreRadius * 0.22f, mouthCenterY - coreRadius * 0.08f),
                                size = Size(coreRadius * 0.44f, coreRadius * 0.16f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        } else {
                            val smileWidth = coreRadius * 0.56f
                            val smileHeight = coreRadius * 0.28f
                            drawArc(
                                color = Color.White,
                                startAngle = 20f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(center.x - smileWidth / 2f, mouthCenterY - smileHeight / 2f),
                                size = Size(smileWidth, smileHeight),
                                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                if (state == TeacherAnimState.TEACHER_THINKING) {
                    val orbitRadius = coreRadius * 1.18f
                    val dotX = center.x + cos(phase) * orbitRadius
                    val dotY = center.y + sin(phase) * orbitRadius
                    drawCircle(
                        color = SemanticWarning,
                        radius = 5.dp.toPx(),
                        center = Offset(dotX, dotY)
                    )
                }

                if (state == TeacherAnimState.ANSWER_CORRECT ||
                    state == TeacherAnimState.LESSON_COMPLETED ||
                    emotion == TutorEmotion.HAPPY ||
                    emotion == TutorEmotion.PROUD
                ) {
                    val starDist = coreRadius * 1.15f
                    val twinkle = 0.7f + 0.3f * sin(phase * 2.5f)
                    for (angleDeg in listOf(-45f, 45f, 145f, 215f)) {
                        val rad = (angleDeg * PI / 180.0).toFloat()
                        val sx = center.x + cos(rad) * starDist
                        val sy = center.y + sin(rad) * starDist
                        drawCircle(
                            color = SemanticWarning.copy(alpha = 0.85f * twinkle),
                            radius = 3.5.dp.toPx() * twinkle,
                            center = Offset(sx, sy)
                        )
                    }
                }
            }
        }

        if (showStatusPill) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = ringColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ringColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
