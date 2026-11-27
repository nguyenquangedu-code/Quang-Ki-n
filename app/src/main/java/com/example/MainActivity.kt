package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.GeminiEnglishService
import com.example.ai.configureAppCheck
import com.example.data.ProgressRepository
import com.example.data.local.AppDatabase
import com.example.data.model.LearningTab
import com.example.speech.SpeechInputManager
import com.example.speech.TtsManager
import com.example.ui.components.CustomUnitInputSheet
import com.example.ui.components.HeroHeaderAndUnitSelector
import com.example.ui.components.ProgressTrackerSheet
import com.example.ui.screens.GrammarScreen
import com.example.ui.screens.ListeningScreen
import com.example.ui.screens.SpeakingScreen
import com.example.ui.theme.HoiNhapEnTheme
import com.example.ui.viewmodel.LearningViewModel

class MainActivity : ComponentActivity() {

    private lateinit var ttsManager: TtsManager
    private lateinit var speechInputManager: SpeechInputManager
    private lateinit var learningViewModel: LearningViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = ProgressRepository(database.progressDao())
        val aiService = GeminiEnglishService()

        learningViewModel = ViewModelProvider(
            this,
            LearningViewModel.Factory(aiService, repository)
        )[LearningViewModel::class.java]

        ttsManager = TtsManager(applicationContext)
        speechInputManager = SpeechInputManager(this) { transcript ->
            learningViewModel.submitSpeakingInput(transcript) { partnerReplyEn ->
                ttsManager.speak(partnerReplyEn)
            }
        }

        setContent {
            HoiNhapEnTheme {
                HoiNhapEnApp(
                    viewModel = learningViewModel,
                    ttsManager = ttsManager,
                    speechInputManager = speechInputManager
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::speechInputManager.isInitialized) {
            speechInputManager.destroy()
        }
        if (::ttsManager.isInitialized) {
            ttsManager.shutdown()
        }
    }
}

@Composable
private fun HoiNhapEnApp(
    viewModel: LearningViewModel,
    ttsManager: TtsManager,
    speechInputManager: SpeechInputManager
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val progressSummary by viewModel.progressSummary.collectAsStateWithLifecycle()
    val ttsState by ttsManager.state.collectAsStateWithLifecycle()
    val speechState by speechInputManager.state.collectAsStateWithLifecycle()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechInputManager.startListening(ttsState.accent)
        } else {
            speechInputManager.markPermissionDenied()
        }
    }

    fun requestMicAndListen() {
        ttsManager.stop()
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            speechInputManager.startListening(ttsState.accent)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Handle system back from secondary tabs back to Listening tab
    BackHandler(enabled = uiState.selectedTab != LearningTab.LISTENING) {
        viewModel.selectTab(LearningTab.LISTENING)
    }

    val sharedHeader: @Composable () -> Unit = {
        HeroHeaderAndUnitSelector(
            selectedUnit = uiState.selectedUnit,
            hasCustomContent = uiState.customUnitText.isNotBlank(),
            progressSummary = progressSummary,
            onSelectUnit = { unit -> viewModel.selectUnit(unit) },
            onOpenCustomUnit = { viewModel.setShowCustomUnitSheet(true) },
            onOpenProgress = { viewModel.setShowProgressSheet(true) }
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 840.dp

            if (useNavigationRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        LearningTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    ttsManager.stop()
                                    speechInputManager.stopListening()
                                    viewModel.selectTab(tab)
                                },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.labelVi) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        ActiveTabContent(
                            uiState = uiState,
                            ttsState = ttsState,
                            speechState = speechState,
                            headerContent = sharedHeader,
                            viewModel = viewModel,
                            ttsManager = ttsManager,
                            speechInputManager = speechInputManager,
                            onStartMic = ::requestMicAndListen,
                            modifier = Modifier.widthIn(max = 860.dp)
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            LearningTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        ttsManager.stop()
                                        speechInputManager.stopListening()
                                        viewModel.selectTab(tab)
                                    },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tab.labelVi) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        ActiveTabContent(
                            uiState = uiState,
                            ttsState = ttsState,
                            speechState = speechState,
                            headerContent = sharedHeader,
                            viewModel = viewModel,
                            ttsManager = ttsManager,
                            speechInputManager = speechInputManager,
                            onStartMic = ::requestMicAndListen,
                            modifier = Modifier.widthIn(max = 720.dp)
                        )
                    }
                }
            }
        }
    }

    if (uiState.showCustomUnitSheet) {
        CustomUnitInputSheet(
            selectedUnit = uiState.selectedUnit,
            initialText = uiState.customUnitText,
            onSave = { viewModel.saveCustomUnitText(it) },
            onDismiss = { viewModel.setShowCustomUnitSheet(false) }
        )
    }

    if (uiState.showProgressSheet) {
        ProgressTrackerSheet(
            summary = progressSummary,
            onClearAll = { viewModel.clearAllProgress() },
            onDismiss = { viewModel.setShowProgressSheet(false) }
        )
    }
}

@Composable
private fun ActiveTabContent(
    uiState: com.example.ui.viewmodel.LearningUiState,
    ttsState: com.example.speech.TtsState,
    speechState: com.example.speech.SpeechInputState,
    headerContent: @Composable () -> Unit,
    viewModel: LearningViewModel,
    ttsManager: TtsManager,
    speechInputManager: SpeechInputManager,
    onStartMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState.selectedTab) {
        LearningTab.LISTENING -> ListeningScreen(
            uiState = uiState,
            ttsState = ttsState,
            headerContent = headerContent,
            onSelectLevel = viewModel::selectLevel,
            onGenerateLesson = {
                ttsManager.stop()
                viewModel.generateListeningLesson()
            },
            onPlayFullScript = { script -> ttsManager.speak(script, "full_script") },
            onPlayLine = { line -> ttsManager.speak(line) },
            onStopAudio = { ttsManager.stop() },
            onSelectAccent = { ttsManager.setAccent(it) },
            onSelectSpeed = { ttsManager.setSpeechRate(it) },
            onToggleTranscript = viewModel::toggleTranscript,
            onUpdateAnswer = viewModel::updateListeningAnswer,
            onSubmitQuiz = viewModel::submitListeningQuiz,
            isAnswerCorrect = viewModel::isListeningAnswerCorrect,
            modifier = modifier
        )

        LearningTab.SPEAKING -> SpeakingScreen(
            uiState = uiState,
            ttsState = ttsState,
            speechState = speechState,
            headerContent = headerContent,
            onSelectMode = {
                ttsManager.stop()
                speechInputManager.stopListening()
                viewModel.selectSpeakingMode(it)
            },
            onSelectLevel = viewModel::selectLevel,
            onSelectAccent = { ttsManager.setAccent(it) },
            onGenerateShadowing = viewModel::generateShadowingPrompts,
            onSelectShadowingIndex = viewModel::selectShadowingIndex,
            onStartRoleplay = viewModel::startRoleplayScenario,
            onToggleRoleplayTranslations = viewModel::toggleRoleplayTranslations,
            onSpeakText = { text -> ttsManager.speak(text) },
            onStartMic = onStartMic,
            onStopMic = { speechInputManager.stopListening() },
            onToggleTextFallback = { speechInputManager.setPreferTextFallback(it) },
            onSubmitSpeakingText = { text ->
                viewModel.submitSpeakingInput(text) { partnerReplyEn ->
                    ttsManager.speak(partnerReplyEn)
                }
            },
            modifier = modifier
        )

        LearningTab.GRAMMAR -> GrammarScreen(
            uiState = uiState,
            headerContent = headerContent,
            onSelectLevel = viewModel::selectLevel,
            onGenerateQuiz = viewModel::generateGrammarQuiz,
            onUpdateTextAnswer = viewModel::updateGrammarTextAnswer,
            onToggleWordToken = viewModel::toggleWordOrderToken,
            onClearWordOrder = viewModel::clearWordOrderSelection,
            onSubmitQuiz = viewModel::submitGrammarQuiz,
            modifier = modifier
        )
    }
}

@Composable
private fun TabIcon(tab: LearningTab, selected: Boolean) {
    val icon = when (tab) {
        LearningTab.LISTENING -> if (selected) Icons.Rounded.Headphones else Icons.Outlined.Headphones
        LearningTab.SPEAKING -> if (selected) Icons.Rounded.RecordVoiceOver else Icons.Outlined.RecordVoiceOver
        LearningTab.GRAMMAR -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    }
    Icon(imageVector = icon, contentDescription = tab.labelVi)
}
