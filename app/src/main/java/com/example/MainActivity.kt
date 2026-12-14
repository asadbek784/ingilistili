package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Games
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.core.model.AppLanguage
import com.example.core.model.TutorPersona
import com.example.ui.TutorViewModel
import com.example.ui.components.StitchAtmosphericBackground
import com.example.ui.components.StitchFloatingNavBar
import com.example.ui.components.StitchNavItem
import com.example.ui.games.GamesViewModel
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TeacherScreen
import com.example.ui.theme.UzEngAiTheme

private const val ROUTE_HOME = "home"
private const val ROUTE_TEACHER = "teacher"
private const val ROUTE_GAMES = "games"
private const val ROUTE_PROGRESS = "progress"
private const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val labelUz: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val APP_TABS = listOf(
    NavTab(ROUTE_HOME, "Bosh sahifa", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTab(ROUTE_TEACHER, "Ustoz", "Teacher", Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
    NavTab(ROUTE_GAMES, "O‘yinlar", "Games", Icons.Filled.Games, Icons.Outlined.Games),
    NavTab(ROUTE_PROGRESS, "Natija", "Progress", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavTab(ROUTE_PROFILE, "Profil", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory App Check configuration with launch Intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val tutorViewModel: TutorViewModel = viewModel()
            val preferences by tutorViewModel.preferences.collectAsStateWithLifecycle()
            val isInitialized by tutorViewModel.isInitialized.collectAsStateWithLifecycle()
            val profile by tutorViewModel.profile.collectAsStateWithLifecycle()

            UzEngAiTheme(textScale = preferences.textScale) {
                if (!isInitialized) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (profile?.onboardingCompleted != true) {
                    StitchAtmosphericBackground(modifier = Modifier.fillMaxSize()) {
                        OnboardingScreen(
                            onComplete = { name, age, goal, mins, mode, diagScore, diagTotal, remEn, remH, remM ->
                                tutorViewModel.completeOnboarding(
                                    learnerName = name,
                                    ageGroup = age,
                                    learningGoal = goal,
                                    dailyGoalMinutes = mins,
                                    preferredMode = mode,
                                    diagnosticScore = diagScore,
                                    diagnosticTotal = diagTotal,
                                    reminderEnabled = remEn,
                                    reminderHour = remH,
                                    reminderMinute = remM
                                )
                            }
                        )
                    }
                } else {
                    UzEngMainShell(tutorViewModel = tutorViewModel)
                }
            }
        }
    }
}

@Composable
private fun UzEngMainShell(tutorViewModel: TutorViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val gamesViewModel: GamesViewModel = viewModel(
        factory = GamesViewModel.Factory(
            repository = tutorViewModel.repository,
            aiService = tutorViewModel.aiService,
            voiceManager = tutorViewModel.voiceManager
        )
    )

    val preferences by tutorViewModel.preferences.collectAsStateWithLifecycle()
    val profile by tutorViewModel.profile.collectAsStateWithLifecycle()
    val learningProfile by tutorViewModel.learningProfile.collectAsStateWithLifecycle()
    val checkpoint by tutorViewModel.activeCheckpoint.collectAsStateWithLifecycle()
    val dueWords by tutorViewModel.dueWordCount.collectAsStateWithLifecycle()
    val skills by tutorViewModel.skillAssessments.collectAsStateWithLifecycle()
    val vocabulary by tutorViewModel.vocabulary.collectAsStateWithLifecycle()
    val errors by tutorViewModel.errors.collectAsStateWithLifecycle()
    val memoryFacts by tutorViewModel.memoryFacts.collectAsStateWithLifecycle()
    val teacherState by tutorViewModel.teacherState.collectAsStateWithLifecycle()
    val syncSaveState by tutorViewModel.saveState.collectAsStateWithLifecycle()
    val progressReport by tutorViewModel.progressReport.collectAsStateWithLifecycle()
    val isSpeaking by tutorViewModel.isSpeaking.collectAsStateWithLifecycle()
    val isListening by tutorViewModel.isListening.collectAsStateWithLifecycle()
    val audioLevel by tutorViewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by tutorViewModel.partialTranscript.collectAsStateWithLifecycle()
    val adaptiveProfile by tutorViewModel.adaptiveProfile.collectAsStateWithLifecycle()
    val isGeneratingGame by tutorViewModel.isGeneratingGame.collectAsStateWithLifecycle()
    val gameSession by gamesViewModel.uiState.collectAsStateWithLifecycle()

    val isUz = preferences.uiLanguage == AppLanguage.UZ
    val recommendedGame = gamesViewModel.recommendGame(skills)

    val navigateToTab: (String) -> Unit = { route ->
        if (gameSession.activeGame != null) {
            gamesViewModel.closeGame()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    StitchAtmosphericBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = Color.Transparent,
                bottomBar = {
                    if (!useNavRail && gameSession.activeGame == null) {
                        StitchFloatingNavBar(
                            items = APP_TABS.map { tab ->
                                StitchNavItem(
                                    route = tab.route,
                                    label = if (isUz) tab.labelUz else tab.labelEn,
                                    selectedIcon = tab.selectedIcon,
                                    unselectedIcon = tab.unselectedIcon
                                )
                            },
                            currentRoute = currentRoute,
                            onSelectRoute = navigateToTab
                        )
                    }
                }
            ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && gameSession.activeGame == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = if (isUz) tab.labelUz else tab.labelEn
                                    )
                                },
                                label = { Text(if (isUz) tab.labelUz else tab.labelEn) }
                            )
                        }
                    }
                }

                if (gameSession.activeGame != null) {
                    GamePlayScreen(
                        state = gameSession,
                        viewModel = gamesViewModel,
                        uiLanguage = preferences.uiLanguage,
                        onSpeakEnglish = { tutorViewModel.speakText(it) },
                        onExit = { gamesViewModel.closeGame() },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                profile = profile,
                                learningProfile = learningProfile,
                                activeCheckpoint = checkpoint,
                                preferences = preferences,
                                dueWordCount = dueWords,
                                recommendedGame = recommendedGame,
                                adaptiveProfile = adaptiveProfile,
                                onSelectSessionDuration = { tutorViewModel.setSessionDurationMinutes(it) },
                                onStartOrContinueLesson = { navigateToTab(ROUTE_TEACHER) },
                                onLaunchGame = { game, step, nodeId ->
                                    navigateToTab(ROUTE_GAMES)
                                    gamesViewModel.startGame(game, resumeStep = step, mapNodeId = nodeId)
                                },
                                onStartTargetedRemedial = {
                                    navigateToTab(ROUTE_GAMES)
                                    gamesViewModel.startTargetedRemedialMission()
                                },
                                onOpenMysteryChest = { chestId, bonusXp ->
                                    tutorViewModel.openMysteryChest(chestId, bonusXp)
                                },
                                onOpenGames = { navigateToTab(ROUTE_GAMES) },
                                onOpenProfile = { navigateToTab(ROUTE_PROFILE) }
                            )
                        }
                        composable(ROUTE_TEACHER) {
                            TeacherScreen(
                                state = teacherState,
                                saveState = syncSaveState,
                                isSpeaking = isSpeaking,
                                isListening = isListening,
                                audioLevel = audioLevel,
                                partialTranscript = partialTranscript,
                                uiLanguage = preferences.uiLanguage,
                                tutorPersona = preferences.tutorPersona,
                                onTogglePersona = {
                                    val next = if (preferences.tutorPersona == TutorPersona.FRIENDLY) {
                                        TutorPersona.STRICT_TEACHER
                                    } else {
                                        TutorPersona.FRIENDLY
                                    }
                                    tutorViewModel.setTutorPersona(next)
                                },
                                onStartLessonIfNeeded = { tutorViewModel.startOrResumeDailyLesson() },
                                onStartTimer = { tutorViewModel.startTimer() },
                                onPauseTimer = { tutorViewModel.pauseTimer() },
                                onSetDurationMinutes = { tutorViewModel.setSessionDurationMinutes(it) },
                                onAttachImageUri = { tutorViewModel.attachImageUri(it) },
                                onCaptureCameraBitmap = { bmp, isAuto -> tutorViewModel.analyzeCameraBitmap(bmp, isAuto) },
                                onAttachPdfUri = { tutorViewModel.attachPdfUri(it) },
                                onChangePdfPage = { tutorViewModel.changePdfPage(it) },
                                onClearActiveMaterial = { tutorViewModel.clearActiveMaterial() },
                                onClearPendingImage = { tutorViewModel.clearPendingImage() },
                                onSendMessage = { tutorViewModel.sendLearnerMessage(it) },
                                onStartVoice = { tutorViewModel.startVoiceInput() },
                                onStopVoice = { tutorViewModel.stopVoiceInput() },
                                onToggleMute = { tutorViewModel.toggleVoiceMute() },
                                onSpeakText = { tutorViewModel.speakText(it) },
                                onDismissVoiceNotice = { tutorViewModel.dismissVoiceFallbackNotice() },
                                onFinishEarly = { tutorViewModel.finishLessonEarly() },
                                onStartFreshLesson = { tutorViewModel.startFreshLesson() },
                                isGeneratingGame = isGeneratingGame,
                                onGenerateMiniGame = {
                                    tutorViewModel.generateMiniGameFromAttachment { rounds, title ->
                                        navigateToTab(ROUTE_GAMES)
                                        gamesViewModel.startCustomBugHunterGame(rounds, title)
                                    }
                                }
                            )
                        }
                        composable(ROUTE_GAMES) {
                            GamesScreen(
                                recommendedGame = recommendedGame,
                                adaptiveProfile = adaptiveProfile,
                                uiLanguage = preferences.uiLanguage,
                                onSelectGame = { game -> gamesViewModel.startGame(game) }
                            )
                        }
                        composable(ROUTE_PROGRESS) {
                            ProgressScreen(
                                learningProfile = learningProfile,
                                skills = skills,
                                vocabulary = vocabulary,
                                errors = errors,
                                memoryFacts = memoryFacts,
                                reportState = progressReport,
                                uiLanguage = preferences.uiLanguage,
                                adaptiveProfile = adaptiveProfile,
                                onGenerateAiReport = { tutorViewModel.generateAiProgressAnalysis() },
                                onResolveError = { id ->
                                    tutorViewModel.resolveError(id)
                                },
                                onDeleteMemoryFact = { id ->
                                    tutorViewModel.deleteMemoryFact(id)
                                },
                                onSpeakWord = { tutorViewModel.speakText(it) },
                                onStartTargetedRemedial = {
                                    navigateToTab(ROUTE_GAMES)
                                    gamesViewModel.startTargetedRemedialMission()
                                }
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                profile = profile,
                                preferences = preferences,
                                onSetUiLanguage = { tutorViewModel.setUiLanguage(it) },
                                onSetTutorPersona = { tutorViewModel.setTutorPersona(it) },
                                onSetPreferredSessionMinutes = { tutorViewModel.setSessionDurationMinutes(it) },
                                onUpdateDailyGoal = { mins, optIn -> tutorViewModel.updateDailyGoal(mins, optIn) },
                                onUpdateReminder = { en, h, m -> tutorViewModel.updateReminderSettings(en, h, m) },
                                onSetTtsSpeed = { tutorViewModel.setTtsSpeed(it) },
                                onSetTtsPitch = { tutorViewModel.setTtsPitch(it) },
                                onSetNaturalVoiceMode = { tutorViewModel.setNaturalVoiceMode(it) },
                                onSetVoiceLocale = { tutorViewModel.setVoiceLocale(it) },
                                onSetTextScale = { tutorViewModel.setTextScale(it) },
                                onTestVoice = { tutorViewModel.testVoiceSample() },
                                onExportJson = { tutorViewModel.exportDataJson() },
                                onDeleteAllData = { tutorViewModel.deleteAllData() }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
