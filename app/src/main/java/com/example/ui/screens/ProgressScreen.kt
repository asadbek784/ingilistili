package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AdaptiveLearnerProfile
import com.example.core.model.AppLanguage
import com.example.core.model.DifficultyDirective
import com.example.core.model.FatigueLevel
import com.example.core.model.MemoryFactCategory
import com.example.core.model.SkillType
import com.example.core.model.WordMasteryStage
import com.example.data.local.LearnerMemoryFactEntity
import com.example.data.local.LearningProfileEntity
import com.example.data.local.SkillAssessmentEntity
import com.example.data.local.StudentErrorEntity
import com.example.data.local.VocabularyEntity
import com.example.ui.ProgressReportState
import com.example.ui.components.GamifiedStatChip
import com.example.ui.components.PlayfulTactileButton
import com.example.ui.components.StitchMasteryRing
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralDark
import com.example.ui.theme.AccentCoralLight
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkyLight
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealLight
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletLight
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.BrandPrimaryLight
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticSuccessLight
import com.example.ui.theme.SemanticWarningLight

private data class SkillStyle(
    val icon: ImageVector,
    val color: Color,
    val bgTint: Color,
    val tipUz: String,
    val tipEn: String
)

@Composable
fun ProgressScreen(
    learningProfile: LearningProfileEntity?,
    skills: List<SkillAssessmentEntity>,
    vocabulary: List<VocabularyEntity>,
    errors: List<StudentErrorEntity>,
    memoryFacts: List<LearnerMemoryFactEntity>,
    reportState: ProgressReportState,
    uiLanguage: AppLanguage,
    adaptiveProfile: AdaptiveLearnerProfile = AdaptiveLearnerProfile(),
    onGenerateAiReport: () -> Unit,
    onResolveError: (Long) -> Unit,
    onDeleteMemoryFact: (Long) -> Unit,
    onSpeakWord: (String) -> Unit,
    onStartTargetedRemedial: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isUz = uiLanguage == AppLanguage.UZ
    val masteredCount = vocabulary.count { it.masteryStage == WordMasteryStage.MASTERED.name }
    val activeErrors = errors.filter { !it.resolved }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Progress Summary Banner
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = if (isUz) "Rivojlanish va ko‘nikmalar" else "Progress & Skills",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(colors = listOf(AccentTeal, BrandPrimary))
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_progress_trophy_1797268780423),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.34f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        BrandPrimaryDark.copy(alpha = 0.65f),
                                        AccentTeal.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val ringRatio = if (vocabulary.isNotEmpty()) {
                            masteredCount.toFloat() / vocabulary.size.toFloat()
                        } else 0f
                        StitchMasteryRing(
                            progress = ringRatio,
                            centerValue = "$masteredCount/${vocabulary.size}",
                            centerCaption = if (isUz) "so‘z" else "words",
                            size = 94.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (learningProfile?.cefrConfirmed == true) {
                                    learningProfile.levelEstimate
                                } else {
                                    if (isUz) "Taxminiy daraja: baholashdan keyin" else "Estimated level: after assessment"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GamifiedStatChip(
                                    icon = Icons.Filled.Schedule,
                                    label = "${learningProfile?.totalMinutesStudied ?: 0} daq",
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                                GamifiedStatChip(
                                    icon = Icons.Filled.Psychology,
                                    label = if (isUz) "${memoryFacts.size} fakt" else "${memoryFacts.size} facts",
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // "Aqlli Kuzatuvchi AI" App-Wide Adaptive Telemetry Card
        item {
            val directiveBg = when (adaptiveProfile.difficultyDirective) {
                DifficultyDirective.SIMPLIFY_AND_SUPPORT -> AccentSkyLight
                DifficultyDirective.CHALLENGE_UP -> AccentCoralLight
                DifficultyDirective.STEADY_PRACTICE -> AccentTealLight
            }
            val directiveFg = when (adaptiveProfile.difficultyDirective) {
                DifficultyDirective.SIMPLIFY_AND_SUPPORT -> BrandPrimaryDark
                DifficultyDirective.CHALLENGE_UP -> AccentCoralDark
                DifficultyDirective.STEADY_PRACTICE -> AccentTeal
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, AccentSky.copy(alpha = 0.4f)),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("progress_adaptive_ai_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = AccentSkyLight,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Speed,
                                    contentDescription = null,
                                    tint = BrandPrimaryDark,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isUz) "Aqlli Kuzatuvchi AI" else "Smart Adaptive AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(color = directiveBg, shape = RoundedCornerShape(50.dp)) {
                            Text(
                                text = if (isUz) adaptiveProfile.difficultyDirective.labelUz else adaptiveProfile.difficultyDirective.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = directiveFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GamifiedStatChip(
                            icon = Icons.Filled.Bolt,
                            label = if (isUz) {
                                "Format: ${adaptiveProfile.preferredModalityUz}"
                            } else {
                                "Format: ${adaptiveProfile.preferredModalityEn}"
                            },
                            containerColor = BrandPrimaryLight,
                            contentColor = BrandPrimaryDark
                        )
                        GamifiedStatChip(
                            icon = Icons.Filled.Schedule,
                            label = if (isUz) {
                                "${adaptiveProfile.paceLabelUz} (${"%.1f".format(adaptiveProfile.averageResponseSec)}s)"
                            } else {
                                "${adaptiveProfile.paceLabelEn} (${"%.1f".format(adaptiveProfile.averageResponseSec)}s)"
                            },
                            containerColor = AccentAmberLight,
                            contentColor = Color(0xFFB45309)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isUz) {
                            "Holat: ${adaptiveProfile.fatigueLevel.labelUz} • Aniqlik: ${adaptiveProfile.recentAccuracyPercent}% • Maslahat: ${adaptiveProfile.hintUsageCount} • Chiqib ketish: ${adaptiveProfile.abandonedGamesCount}"
                        } else {
                            "State: ${adaptiveProfile.fatigueLevel.labelEn} • Accuracy: ${adaptiveProfile.recentAccuracyPercent}% • Hints: ${adaptiveProfile.hintUsageCount} • Exits: ${adaptiveProfile.abandonedGamesCount}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (adaptiveProfile.fatigueLevel == FatigueLevel.TIRED) AccentCoralDark else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = AccentSkyLight,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = adaptiveProfile.adaptiveTipUz,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = BrandPrimaryDark
                            )
                            Text(
                                text = if (isUz) {
                                    "Zaif joy tahlili: ${adaptiveProfile.weakSpotSummaryUz}"
                                } else {
                                    "Weak-spot focus: ${adaptiveProfile.weakSpotSummaryEn}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentCoralDark
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    PlayfulTactileButton(
                        onClick = onStartTargetedRemedial,
                        containerColor = AccentCoral,
                        lipColor = AccentCoralDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("progress_targeted_remedial_button")
                    ) {
                        Icon(Icons.Filled.Psychology, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUz) "Aynan shu zaif joyni mashq qilish" else "Practice this weak spot",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // AI Progress Analyzer Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, BrandPrimary.copy(alpha = 0.22f)),
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = AccentVioletLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = AccentViolet,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isUz) "AI ustoz tahlili" else "AI Progress Insight",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (reportState.reportMessage.isNotBlank()) {
                        Surface(
                            color = BrandPrimaryLight,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = reportState.reportMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else if (reportState.error != null) {
                        Text(reportState.error, color = SemanticError, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                    } else {
                        Text(
                            text = if (isUz) {
                                "“Nimani yaxshi bajarding?” va “Nimani yana mashq qilamiz?” bo‘yicha shaxsiy tavsiya oling."
                            } else {
                                "Get an evidence-based report of strengths and next practice focus."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    PlayfulTactileButton(
                        onClick = onGenerateAiReport,
                        enabled = !reportState.isLoading,
                        containerColor = BrandPrimary,
                        lipColor = BrandPrimaryDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("progress_analyze_button")
                    ) {
                        if (reportState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isUz) "Natijani tahlil qilish" else "Analyze progress",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 6 Independent Skill Evidence Bars with Colors & Recommendations
        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = if (isUz) "6 ta ko‘nikma (dalil asosida)" else "6 Skills (evidence-based)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(SkillType.entries) { skillType ->
            val entity = skills.firstOrNull { it.skillType == skillType.name }
            val evidenceCount = entity?.evidenceCount ?: 0
            val hasEvidence = evidenceCount >= 2
            val score = entity?.scorePercent ?: 0
            val style = styleForSkill(skillType)

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, style.color.copy(alpha = 0.25f)),
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = style.bgTint,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                tint = style.color,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUz) skillType.titleUz else skillType.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (hasEvidence) {
                                    entity?.lastEvidenceNoteUz ?: if (isUz) style.tipUz else style.tipEn
                                } else {
                                    if (isUz) style.tipUz else style.tipEn
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (hasEvidence) style.bgTint else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = if (hasEvidence) "$score%" else if (isUz) "Hali yetarli ma’lumot yo‘q" else "Not enough data",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (hasEvidence) style.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(style.bgTint)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (hasEvidence) (score / 100f).coerceIn(0.05f, 1f) else 0.08f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (hasEvidence) style.color else style.color.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }

        // Unresolved Errors Section
        if (activeErrors.isNotEmpty()) {
            item {
                Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    Text(
                        text = if (isUz) "Takrorlash kerak bo‘lgan xatolar" else "Errors to review",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            items(activeErrors.take(6), key = { it.id }) { err ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SemanticWarningLight),
                    border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (isUz) {
                                "Siz: «${err.learnerAnswer}» → To‘g‘risi: «${err.correction}»"
                            } else {
                                "You: «${err.learnerAnswer}» → Correct: «${err.correction}»"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(err.explanationUz, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onResolveError(err.id) },
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isUz) "Tushundim" else "Got it")
                        }
                    }
                }
            }
        }

        // Long-Term Brain Memory Facts Section
        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Psychology, contentDescription = null, tint = AccentViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUz) "Miya — Uzoq muddatli xotira" else "Tutor Brain — Long-Term Memory",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (memoryFacts.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AccentVioletLight.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, AccentViolet.copy(alpha = 0.2f)),
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                ) {
                    Text(
                        text = if (isUz) {
                            "Darslar davomida ustoz sizning kuchli va kuchsiz tomonlaringiz hamda o‘zlashtirish uslubingizni bu yerga eslab qoladi."
                        } else {
                            "As you practice, your tutor records strengths, focus areas, and learning style here."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(memoryFacts.take(15), key = { "mem_${it.id}" }) { fact ->
                val cat = MemoryFactCategory.entries.firstOrNull { it.name == fact.category }
                val badgeColor = when (cat) {
                    MemoryFactCategory.STRENGTH -> SemanticSuccessLight
                    MemoryFactCategory.WEAKNESS -> AccentCoralLight
                    else -> BrandPrimaryLight
                }
                val textColor = when (cat) {
                    MemoryFactCategory.STRENGTH -> SemanticSuccess
                    MemoryFactCategory.WEAKNESS -> AccentCoralDark
                    else -> BrandPrimary
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(color = badgeColor, shape = RoundedCornerShape(50.dp)) {
                                Text(
                                    text = cat?.labelUz ?: fact.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = fact.factText, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { onDeleteMemoryFact(fact.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Forget fact")
                        }
                    }
                }
            }
        }

        // Vocabulary Mastery List
        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Text(
                    text = if (isUz) "So‘zlar lug‘ati va bosqichlari" else "Vocabulary Mastery",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(vocabulary.take(20), key = { it.wordId }) { word ->
            val stage = WordMasteryStage.fromName(word.masteryStage)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(word.wordEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = if (stage == WordMasteryStage.MASTERED) SemanticSuccessLight else BrandPrimaryLight,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = if (isUz) stage.labelUz else stage.labelEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (stage == WordMasteryStage.MASTERED) SemanticSuccess else BrandPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text("${word.meaningUz} • [${word.pronunciationHint}]", style = MaterialTheme.typography.bodyMedium)
                        Text(word.exampleEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        color = AccentTealLight,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        IconButton(onClick = { onSpeakWord(word.wordEn) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen", tint = AccentTeal)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

private fun styleForSkill(skill: SkillType): SkillStyle = when (skill) {
    SkillType.VOCABULARY -> SkillStyle(
        icon = Icons.AutoMirrored.Filled.MenuBook,
        color = BrandPrimary,
        bgTint = BrandPrimaryLight,
        tipUz = "Word Match va Memory Cards o‘yinlari bilan mustahkamlang",
        tipEn = "Boost with Word Match and Memory Cards"
    )
    SkillType.GRAMMAR -> SkillStyle(
        icon = Icons.Filled.Spellcheck,
        color = AccentViolet,
        bgTint = AccentVioletLight,
        tipUz = "Grammar Challenge raundlarida qoidalarni sinab ko‘ring",
        tipEn = "Practice rules in Grammar Challenge"
    )
    SkillType.SPEAKING -> SkillStyle(
        icon = Icons.Filled.RecordVoiceOver,
        color = AccentCoral,
        bgTint = AccentCoralLight,
        tipUz = "Jonli Ustoz bilan ovozli javob berib ko‘ring",
        tipEn = "Reply aloud with your Live Tutor"
    )
    SkillType.LISTENING -> SkillStyle(
        icon = Icons.Filled.Hearing,
        color = AccentTeal,
        bgTint = AccentTealLight,
        tipUz = "Listen & Choose mashqida talaffuzni tinglang",
        tipEn = "Train your ear in Listen & Choose"
    )
    SkillType.READING -> SkillStyle(
        icon = Icons.Filled.AutoStories,
        color = AccentSky,
        bgTint = AccentSkyLight,
        tipUz = "Story Adventure yoki PDF darslik bilan o‘qing",
        tipEn = "Read with Story Adventure or PDF books"
    )
    SkillType.WRITING -> SkillStyle(
        icon = Icons.Filled.EditNote,
        color = Color(0xFFB45309),
        bgTint = AccentAmberLight,
        tipUz = "Sentence Builder yordamida to‘liq gaplar tuzing",
        tipEn = "Build complete sentences in Sentence Builder"
    )
}
