package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AgeGroup
import com.example.core.model.AppLanguage
import com.example.core.model.TeacherAnimState
import com.example.data.local.SeedCurriculum
import com.example.ui.components.MinimalistTutorAvatar
import com.example.ui.components.PlayfulTactileButton
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealLight
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.BrandPrimaryLight
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticSuccessDark

@Composable
fun OnboardingScreen(
    onComplete: (
        learnerName: String,
        ageGroup: String,
        learningGoal: String,
        dailyGoalMinutes: Int,
        preferredMode: String,
        diagnosticScore: Int,
        diagnosticTotal: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0..3 (4 concise steps)
    var learnerName by remember { mutableStateOf("") }
    var ageGroup by remember { mutableStateOf(AgeGroup.ADULT) }
    var learningGoal by remember { mutableStateOf("Kundalik muloqot") }
    var dailyMinutes by remember { mutableIntStateOf(15) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var reminderEnabled by remember { mutableStateOf(false) }

    var diagIndex by remember { mutableIntStateOf(0) }
    var diagScore by remember { mutableIntStateOf(0) }
    var selectedDiagOption by remember { mutableStateOf<String?>(null) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        voiceEnabled = granted
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UzEng AI",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimary
                )
                Text(
                    text = "${step + 1} / 4",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(BrandPrimaryLight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((step + 1) / 4f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(Brush.horizontalGradient(listOf(BrandPrimary, AccentViolet)))
                )
            }
            Spacer(modifier = Modifier.height(22.dp))

            AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                when (currentStep) {
                    0 -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Brush.linearGradient(listOf(BrandPrimaryDark, BrandPrimary, AccentViolet)))
                                    .padding(vertical = 22.dp, horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_hero_learning_1797268778123),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .alpha(0.28f)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    MinimalistTutorAvatar(
                                        state = TeacherAnimState.TEACHER_SPEAKING,
                                        audioLevel = 0.55f,
                                        language = AppLanguage.UZ,
                                        size = 148.dp,
                                        showStatusPill = false
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Shaxsiy AI ingliz tili ustozingizga xush kelibsiz!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Har kuni oz-ozdan, bosimsiz mashq qilib inglizcha tushunish va gapirishni o‘rganamiz.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AccentTealLight),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Translate,
                                        contentDescription = null,
                                        tint = AccentTeal
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Qat’iy til qoidasi",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentTeal
                                        )
                                        Text(
                                            text = "Ustoz faqat o‘zbek va ingliz tillarida gapiradi. Tushuntirishlar sodda o‘zbekcha bo‘ladi.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedTextField(
                                value = learnerName,
                                onValueChange = { learnerName = it },
                                label = { Text("Ismingiz (ixtiyoriy)") },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )
                        }
                    }

                    1 -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "O‘zingizga mos reja tanlang",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Aniq tug‘ilgan sana so‘ralmaydi — faqat mos mavzular uchun yosh guruhini tanlang.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Yosh guruhi", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AgeGroup.entries.forEach { group ->
                                    FilterChip(
                                        selected = ageGroup == group,
                                        onClick = { ageGroup = group },
                                        label = { Text(group.labelUz) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            Text("Asosiy maqsadingiz", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            val goals = listOf("Kundalik muloqot", "Ish va o‘qish", "Sayohat")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                goals.forEach { g ->
                                    FilterChip(
                                        selected = learningGoal == g,
                                        onClick = { learningGoal = g },
                                        label = { Text(g) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            Text("Kunlik maqsad (15 daqiqa tavsiya etiladi)", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(10, 15, 20, 30).forEach { mins ->
                                    FilterChip(
                                        selected = dailyMinutes == mins,
                                        onClick = { dailyMinutes = mins },
                                        label = { Text("$mins daq") }
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Ovoz va eslatmalar",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ovozli mashq majburiy emas — xohlasangiz matnli rejimda ham to‘liq o‘qishingiz mumkin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(18.dp))

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null, tint = AccentTeal)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Ovozli suhbat (Mikrofon)", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Audio yozuvlar saqlanmaydi, faqat nutqni matnga aylantirish uchun ishlatiladi.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = voiceEnabled,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            } else {
                                                voiceEnabled = false
                                            }
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = BrandPrimary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Yumshoq kunlik eslatma (19:00)", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Streak yo‘qotish yoki bosimsiz. Istalgan payt o‘chirish mumkin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = reminderEnabled,
                                        onCheckedChange = { checked ->
                                            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                reminderEnabled = checked
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        val items = SeedCurriculum.diagnosticItems
                        val item = items[diagIndex]
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Qisqa daraja tekshiruvi (${diagIndex + 1}/${items.size})",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Bilmasangiz xavotir olmang — bu faqat darsni sizga moslash uchun.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = item.questionUz,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    item.options.forEach { option ->
                                        val isPicked = selectedDiagOption == option
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isPicked) BrandPrimaryLight else MaterialTheme.colorScheme.surfaceVariant,
                                            border = if (isPicked) BorderStroke(1.5.dp, BrandPrimary) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 5.dp)
                                                .clickable { selectedDiagOption = option }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isPicked) {
                                                    Icon(
                                                        Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = BrandPrimary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0 && step < 3) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.height(54.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("Orqaga", fontWeight = FontWeight.Bold)
                    }
                }
                PlayfulTactileButton(
                    onClick = {
                        if (step < 3) {
                            step += 1
                        } else {
                            val items = SeedCurriculum.diagnosticItems
                            val currentItem = items[diagIndex]
                            val nextScore = if (selectedDiagOption == currentItem.correctOption) diagScore + 1 else diagScore
                            if (diagIndex < items.lastIndex) {
                                diagScore = nextScore
                                diagIndex += 1
                                selectedDiagOption = null
                            } else {
                                onComplete(
                                    learnerName,
                                    ageGroup.wireName,
                                    learningGoal,
                                    dailyMinutes,
                                    if (voiceEnabled) "voice" else "text",
                                    nextScore,
                                    items.size,
                                    reminderEnabled,
                                    19,
                                    0
                                )
                            }
                        }
                    },
                    enabled = step < 3 || selectedDiagOption != null,
                    containerColor = if (step == 3 && diagIndex == SeedCurriculum.diagnosticItems.lastIndex) SemanticSuccess else BrandPrimary,
                    lipColor = if (step == 3 && diagIndex == SeedCurriculum.diagnosticItems.lastIndex) SemanticSuccessDark else BrandPrimaryDark,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_next_button")
                ) {
                    Text(
                        text = when {
                            step < 3 -> "Davom etish"
                            diagIndex < SeedCurriculum.diagnosticItems.lastIndex -> "Keyingi savol"
                            else -> "Darsni boshlash"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
            if (step == 3) {
                TextButton(
                    onClick = {
                        onComplete(
                            learnerName,
                            ageGroup.wireName,
                            learningGoal,
                            dailyMinutes,
                            if (voiceEnabled) "voice" else "text",
                            0,
                            SeedCurriculum.diagnosticItems.size,
                            reminderEnabled,
                            19,
                            0
                        )
                    }
                ) {
                    Text("Bilmayman, noldan boshlash", color = SemanticSuccess)
                }
            }
        }
    }
}
