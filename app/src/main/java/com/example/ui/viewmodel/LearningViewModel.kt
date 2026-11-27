package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiEnglishService
import com.example.data.ProgressRepository
import com.example.data.ProgressSummary
import com.example.data.model.CurriculumCatalog
import com.example.data.model.CurriculumUnit
import com.example.data.model.GrammarGradingResult
import com.example.data.model.GrammarQuestionType
import com.example.data.model.GrammarQuiz
import com.example.data.model.LearningTab
import com.example.data.model.ListeningLesson
import com.example.data.model.ListeningQuestion
import com.example.data.model.ProficiencyLevel
import com.example.data.model.RoleplayMessage
import com.example.data.model.RoleplayScenario
import com.example.data.model.ShadowingPrompt
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.SpeakingMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.round

sealed interface AsyncContent<out T> {
    data object Idle : AsyncContent<Nothing>
    data object Loading : AsyncContent<Nothing>
    data class Success<T>(val data: T) : AsyncContent<T>
    data class Error(val message: String) : AsyncContent<Nothing>
}

data class LearningUiState(
    val selectedTab: LearningTab = LearningTab.LISTENING,
    val selectedUnit: CurriculumUnit = CurriculumCatalog.units.first(),
    val selectedLevel: ProficiencyLevel = ProficiencyLevel.INTERMEDIATE,
    val customUnitText: String = "",
    val showProgressSheet: Boolean = false,
    val showCustomUnitSheet: Boolean = false,

    // Tab 1: Listening
    val listeningState: AsyncContent<ListeningLesson> = AsyncContent.Idle,
    val listeningAnswers: Map<Int, String> = emptyMap(),
    val listeningSubmitted: Boolean = false,
    val listeningScoreOutOf10: Double? = null,
    val showTranscript: Boolean = false,

    // Tab 2: Speaking & Roleplay
    val speakingMode: SpeakingMode = SpeakingMode.SHADOWING,
    val shadowingPromptsState: AsyncContent<List<ShadowingPrompt>> = AsyncContent.Idle,
    val currentShadowingIndex: Int = 0,
    val shadowingEvaluations: Map<Int, Pair<String, SpeakingEvaluation>> = emptyMap(),
    val roleplayScenarioState: AsyncContent<RoleplayScenario> = AsyncContent.Idle,
    val roleplayMessages: List<RoleplayMessage> = emptyList(),
    val isEvaluatingSpeech: Boolean = false,
    val speakingEvalError: String? = null,
    val showRoleplayTranslations: Boolean = true,

    // Tab 3: Grammar
    val grammarQuizState: AsyncContent<GrammarQuiz> = AsyncContent.Idle,
    val grammarTextAnswers: Map<Int, String> = emptyMap(),
    val grammarWordOrderSelections: Map<Int, List<Int>> = emptyMap(),
    val grammarGradingState: AsyncContent<GrammarGradingResult> = AsyncContent.Idle
)

class LearningViewModel(
    private val aiService: GeminiEnglishService,
    private val progressRepository: ProgressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LearningUiState())
    val uiState: StateFlow<LearningUiState> = _uiState.asStateFlow()

    val progressSummary: StateFlow<ProgressSummary> = progressRepository.progressSummary
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ProgressSummary()
        )

    private val customNotesMap: StateFlow<Map<String, String>> = progressRepository.customNotesMap
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    init {
        viewModelScope.launch {
            customNotesMap.collect { notes ->
                val currentUnitId = _uiState.value.selectedUnit.id
                val saved = notes[currentUnitId].orEmpty()
                if (_uiState.value.customUnitText.isBlank() && saved.isNotBlank()) {
                    _uiState.update { it.copy(customUnitText = saved) }
                }
            }
        }
    }

    fun selectTab(tab: LearningTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectUnit(unit: CurriculumUnit) {
        val savedNote = customNotesMap.value[unit.id].orEmpty()
        _uiState.update {
            it.copy(
                selectedUnit = unit,
                customUnitText = savedNote
            )
        }
    }

    fun selectLevel(level: ProficiencyLevel) {
        _uiState.update { it.copy(selectedLevel = level) }
    }

    fun setShowProgressSheet(show: Boolean) {
        _uiState.update { it.copy(showProgressSheet = show) }
    }

    fun setShowCustomUnitSheet(show: Boolean) {
        _uiState.update { it.copy(showCustomUnitSheet = show) }
    }

    fun saveCustomUnitText(text: String) {
        val trimmed = text.trim()
        val unitId = _uiState.value.selectedUnit.id
        _uiState.update { it.copy(customUnitText = trimmed, showCustomUnitSheet = false) }
        viewModelScope.launch {
            progressRepository.saveCustomNote(unitId, trimmed)
        }
    }

    fun clearAllProgress() {
        viewModelScope.launch {
            progressRepository.clearAllProgress()
        }
    }

    // ==================== TAB 1: LISTENING ====================

    fun generateListeningLesson() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    listeningState = AsyncContent.Loading,
                    listeningAnswers = emptyMap(),
                    listeningSubmitted = false,
                    listeningScoreOutOf10 = null,
                    showTranscript = false
                )
            }
            try {
                val lesson = aiService.generateListeningLesson(
                    unit = state.selectedUnit,
                    level = state.selectedLevel,
                    customContent = state.customUnitText
                )
                _uiState.update { it.copy(listeningState = AsyncContent.Success(lesson)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(listeningState = AsyncContent.Error(e.message ?: "Không thể tạo bài nghe."))
                }
            }
        }
    }

    fun updateListeningAnswer(questionId: Int, answer: String) {
        if (_uiState.value.listeningSubmitted) return
        _uiState.update {
            it.copy(listeningAnswers = it.listeningAnswers + (questionId to answer))
        }
    }

    fun toggleTranscript() {
        _uiState.update { it.copy(showTranscript = !it.showTranscript) }
    }

    fun submitListeningQuiz() {
        val current = _uiState.value
        val lesson = (current.listeningState as? AsyncContent.Success)?.data ?: return
        if (lesson.questions.isEmpty()) return

        val correctCount = lesson.questions.count { q ->
            isListeningAnswerCorrect(q, current.listeningAnswers[q.id].orEmpty())
        }
        val score = round((correctCount.toDouble() / lesson.questions.size) * 100.0) / 10.0

        _uiState.update {
            it.copy(
                listeningSubmitted = true,
                listeningScoreOutOf10 = score,
                showTranscript = true
            )
        }

        viewModelScope.launch {
            progressRepository.recordCompletion(
                skillType = "LISTENING",
                unitTitle = "${current.selectedUnit.code}: ${current.selectedUnit.titleVi}",
                levelLabel = current.selectedLevel.labelVi,
                scoreOutOf10 = score,
                summary = "${lesson.titleEn} ($correctCount/${lesson.questions.size} câu đúng)"
            )
        }
    }

    fun isListeningAnswerCorrect(question: ListeningQuestion, userAnswer: String): Boolean {
        val cleanUser = normalizeAnswer(userAnswer)
        val cleanCorrect = normalizeAnswer(question.correctAnswer)
        if (cleanUser.isBlank()) return false
        return cleanUser == cleanCorrect
    }

    private fun normalizeAnswer(text: String): String {
        return text.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9'\\s]"), "")
            .replace(Regex("\\s+"), " ")
    }

    // ==================== TAB 2: SPEAKING & ROLEPLAY ====================

    fun selectSpeakingMode(mode: SpeakingMode) {
        _uiState.update { it.copy(speakingMode = mode, speakingEvalError = null) }
    }

    fun generateShadowingPrompts() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    shadowingPromptsState = AsyncContent.Loading,
                    currentShadowingIndex = 0,
                    shadowingEvaluations = emptyMap(),
                    speakingEvalError = null
                )
            }
            try {
                val prompts = aiService.generateShadowingPrompts(
                    unit = state.selectedUnit,
                    level = state.selectedLevel,
                    customContent = state.customUnitText
                )
                _uiState.update { it.copy(shadowingPromptsState = AsyncContent.Success(prompts)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(shadowingPromptsState = AsyncContent.Error(e.message ?: "Không thể tạo mẫu câu luyện nói."))
                }
            }
        }
    }

    fun selectShadowingIndex(index: Int) {
        _uiState.update { it.copy(currentShadowingIndex = index, speakingEvalError = null) }
    }

    fun startRoleplayScenario() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    roleplayScenarioState = AsyncContent.Loading,
                    roleplayMessages = emptyList(),
                    speakingEvalError = null
                )
            }
            try {
                val scenario = aiService.startRoleplayScenario(
                    unit = state.selectedUnit,
                    level = state.selectedLevel,
                    customContent = state.customUnitText
                )
                val firstMsg = RoleplayMessage(
                    id = System.currentTimeMillis(),
                    isUser = false,
                    speakerLabel = scenario.partnerName,
                    textEn = scenario.openingMessageEn,
                    translationVi = scenario.openingMessageVi
                )
                _uiState.update {
                    it.copy(
                        roleplayScenarioState = AsyncContent.Success(scenario),
                        roleplayMessages = listOf(firstMsg)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(roleplayScenarioState = AsyncContent.Error(e.message ?: "Không thể khởi tạo hội thoại đóng vai."))
                }
            }
        }
    }

    fun toggleRoleplayTranslations() {
        _uiState.update { it.copy(showRoleplayTranslations = !it.showRoleplayTranslations) }
    }

    fun submitSpeakingInput(spokenOrTypedText: String, onPartnerReply: ((String) -> Unit)? = null) {
        val cleaned = spokenOrTypedText.trim()
        if (cleaned.isBlank() || _uiState.value.isEvaluatingSpeech) return

        val state = _uiState.value
        if (state.speakingMode == SpeakingMode.SHADOWING) {
            val prompts = (state.shadowingPromptsState as? AsyncContent.Success)?.data ?: return
            val activePrompt = prompts.getOrNull(state.currentShadowingIndex) ?: return

            viewModelScope.launch {
                _uiState.update { it.copy(isEvaluatingSpeech = true, speakingEvalError = null) }
                try {
                    val eval = aiService.evaluateSpeakingTurn(
                        mode = SpeakingMode.SHADOWING,
                        unit = state.selectedUnit,
                        level = state.selectedLevel,
                        customContent = state.customUnitText,
                        targetOrScenario = activePrompt.englishSentence,
                        history = emptyList(),
                        userSpokenText = cleaned
                    )
                    _uiState.update {
                        it.copy(
                            isEvaluatingSpeech = false,
                            shadowingEvaluations = it.shadowingEvaluations + (activePrompt.id to (cleaned to eval))
                        )
                    }
                    progressRepository.recordCompletion(
                        skillType = "SPEAKING",
                        unitTitle = "${state.selectedUnit.code}: ${state.selectedUnit.titleVi}",
                        levelLabel = state.selectedLevel.labelVi,
                        scoreOutOf10 = eval.overallScore,
                        summary = "Đọc mẫu câu #${activePrompt.id} (${eval.overallScore}/10)"
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isEvaluatingSpeech = false,
                            speakingEvalError = e.message ?: "Không thể chấm điểm lượt nói."
                        )
                    }
                }
            }
        } else {
            val scenario = (state.roleplayScenarioState as? AsyncContent.Success)?.data ?: return
            val userMsgId = System.currentTimeMillis()
            val pendingUserMsg = RoleplayMessage(
                id = userMsgId,
                isUser = true,
                speakerLabel = "Bạn",
                textEn = cleaned
            )
            val updatedHistory = state.roleplayMessages + pendingUserMsg

            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        roleplayMessages = updatedHistory,
                        isEvaluatingSpeech = true,
                        speakingEvalError = null
                    )
                }
                try {
                    val eval = aiService.evaluateSpeakingTurn(
                        mode = SpeakingMode.ROLEPLAY,
                        unit = state.selectedUnit,
                        level = state.selectedLevel,
                        customContent = state.customUnitText,
                        targetOrScenario = "${scenario.partnerName} (${scenario.partnerRoleVi}): ${scenario.scenarioVi}. Learner goal: ${scenario.yourGoalVi}",
                        history = updatedHistory,
                        userSpokenText = cleaned
                    )
                    val evaluatedUserMsg = pendingUserMsg.copy(evaluation = eval)
                    val newList = _uiState.value.roleplayMessages.map { msg ->
                        if (msg.id == userMsgId) evaluatedUserMsg else msg
                    }.toMutableList()

                    if (eval.partnerReplyEn.isNotBlank()) {
                        newList.add(
                            RoleplayMessage(
                                id = System.currentTimeMillis() + 1L,
                                isUser = false,
                                speakerLabel = scenario.partnerName,
                                textEn = eval.partnerReplyEn,
                                translationVi = eval.partnerReplyVi
                            )
                        )
                        onPartnerReply?.invoke(eval.partnerReplyEn)
                    }

                    _uiState.update {
                        it.copy(
                            roleplayMessages = newList,
                            isEvaluatingSpeech = false
                        )
                    }

                    progressRepository.recordCompletion(
                        skillType = "SPEAKING",
                        unitTitle = "${state.selectedUnit.code}: ${state.selectedUnit.titleVi}",
                        levelLabel = state.selectedLevel.labelVi,
                        scoreOutOf10 = eval.overallScore,
                        summary = "Đóng vai cùng ${scenario.partnerName} (${eval.overallScore}/10)"
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isEvaluatingSpeech = false,
                            speakingEvalError = e.message ?: "Không thể đánh giá hội thoại."
                        )
                    }
                }
            }
        }
    }

    // ==================== TAB 3: GRAMMAR ====================

    fun generateGrammarQuiz() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    grammarQuizState = AsyncContent.Loading,
                    grammarTextAnswers = emptyMap(),
                    grammarWordOrderSelections = emptyMap(),
                    grammarGradingState = AsyncContent.Idle
                )
            }
            try {
                val quiz = aiService.generateGrammarQuiz(
                    unit = state.selectedUnit,
                    level = state.selectedLevel,
                    customContent = state.customUnitText
                )
                _uiState.update { it.copy(grammarQuizState = AsyncContent.Success(quiz)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(grammarQuizState = AsyncContent.Error(e.message ?: "Không thể tạo bài tập ngữ pháp."))
                }
            }
        }
    }

    fun updateGrammarTextAnswer(questionId: Int, answer: String) {
        if (_uiState.value.grammarGradingState is AsyncContent.Success) return
        _uiState.update {
            it.copy(grammarTextAnswers = it.grammarTextAnswers + (questionId to answer))
        }
    }

    fun toggleWordOrderToken(questionId: Int, wordIndex: Int) {
        if (_uiState.value.grammarGradingState is AsyncContent.Success) return
        _uiState.update { state ->
            val current = state.grammarWordOrderSelections[questionId].orEmpty()
            val updated = if (wordIndex in current) {
                current.filterNot { it == wordIndex }
            } else {
                current + wordIndex
            }
            state.copy(grammarWordOrderSelections = state.grammarWordOrderSelections + (questionId to updated))
        }
    }

    fun clearWordOrderSelection(questionId: Int) {
        if (_uiState.value.grammarGradingState is AsyncContent.Success) return
        _uiState.update { state ->
            state.copy(grammarWordOrderSelections = state.grammarWordOrderSelections + (questionId to emptyList()))
        }
    }

    fun submitGrammarQuiz() {
        val state = _uiState.value
        val quiz = (state.grammarQuizState as? AsyncContent.Success)?.data ?: return

        val compiledAnswers = quiz.questions.associate { q ->
            val ans = if (q.type == GrammarQuestionType.WORD_ORDER) {
                val indices = state.grammarWordOrderSelections[q.id].orEmpty()
                indices.mapNotNull { idx -> q.scrambledWords.getOrNull(idx) }.joinToString(" ")
            } else {
                state.grammarTextAnswers[q.id].orEmpty()
            }
            q.id to ans
        }

        viewModelScope.launch {
            _uiState.update { it.copy(grammarGradingState = AsyncContent.Loading) }
            try {
                val result = aiService.gradeGrammarQuiz(
                    unit = state.selectedUnit,
                    quiz = quiz,
                    userAnswers = compiledAnswers
                )
                _uiState.update { it.copy(grammarGradingState = AsyncContent.Success(result)) }
                progressRepository.recordCompletion(
                    skillType = "GRAMMAR",
                    unitTitle = "${state.selectedUnit.code}: ${state.selectedUnit.titleVi}",
                    levelLabel = state.selectedLevel.labelVi,
                    scoreOutOf10 = result.scoreOutOf10,
                    summary = "${quiz.titleVi} (${result.correctCount}/${result.totalCount} câu đúng)"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        grammarGradingState = AsyncContent.Error(
                            e.message ?: "Không thể chấm bài ngữ pháp."
                        )
                    )
                }
            }
        }
    }

    class Factory(
        private val aiService: GeminiEnglishService,
        private val progressRepository: ProgressRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LearningViewModel(aiService, progressRepository) as T
        }
    }
}
