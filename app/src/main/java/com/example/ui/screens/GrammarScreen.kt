package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GrammarGradingResult
import com.example.data.model.GrammarItemFeedback
import com.example.data.model.GrammarQuestion
import com.example.data.model.GrammarQuestionType
import com.example.data.model.ProficiencyLevel
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.ui.components.EmptyExercisePromptCard
import com.example.ui.components.LevelSelectorRow
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.AsyncContent
import com.example.ui.viewmodel.LearningUiState
import java.util.Locale

@Composable
fun GrammarScreen(
    uiState: LearningUiState,
    headerContent: @Composable () -> Unit,
    onSelectLevel: (ProficiencyLevel) -> Unit,
    onGenerateQuiz: () -> Unit,
    onUpdateTextAnswer: (Int, String) -> Unit,
    onToggleWordToken: (Int, Int) -> Unit,
    onClearWordOrder: (Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            headerContent()
        }

        item(key = "level_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chọn trình độ bài tập ngữ pháp",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.grammarQuizState is AsyncContent.Success) {
                        FilledTonalButton(
                            onClick = onGenerateQuiz,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("regenerate_grammar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Bộ bài mới", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                LevelSelectorRow(
                    selectedLevel = uiState.selectedLevel,
                    onSelectLevel = onSelectLevel
                )
            }
        }

        when (val quizState = uiState.grammarQuizState) {
            AsyncContent.Idle -> {
                item(key = "grammar_idle") {
                    EmptyExercisePromptCard(
                        icon = Icons.Rounded.MenuBook,
                        titleVi = "Ngữ pháp ứng dụng trong giao tiếp",
                        descriptionVi = "Gemini AI tạo bộ 6 câu hỏi đa dạng (Trắc nghiệm 4 đáp án, Sửa lỗi sai, Sắp xếp từ thành câu) theo ${uiState.selectedUnit.code}: ${uiState.selectedUnit.titleVi}, chấm điểm và giải thích chi tiết kèm công thức dễ nhớ.",
                        ctaTextVi = "Tạo bộ bài tập ngữ pháp",
                        ctaTestTag = "generate_grammar_button",
                        onAction = onGenerateQuiz,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            AsyncContent.Loading -> {
                item(key = "grammar_loading") {
                    AiLoadingCard(
                        titleVi = "Đang soạn bài tập ngữ pháp ứng dụng...",
                        subtitleVi = "Tích hợp trắc nghiệm, sửa lỗi sai và sắp xếp câu giao tiếp chuyên nghiệp.",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            is AsyncContent.Error -> {
                item(key = "grammar_error") {
                    AiErrorCard(
                        message = quizState.message,
                        onRetry = onGenerateQuiz,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            is AsyncContent.Success -> {
                val quiz = quizState.data
                val gradingResult = (uiState.grammarGradingState as? AsyncContent.Success)?.data
                val feedbackById = gradingResult?.itemFeedbacks?.associateBy { it.questionId }.orEmpty()

                // Quiz Overview Card
                item(key = "quiz_overview") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = quiz.titleVi,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Trọng tâm: ${quiz.grammarFocusVi}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = quiz.quickTipVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                // Grading Summary Card (when graded)
                if (gradingResult != null) {
                    item(key = "grading_summary") {
                        GrammarResultSummaryCard(
                            result = gradingResult,
                            onNewQuiz = onGenerateQuiz,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                itemsIndexed(quiz.questions, key = { _, q -> q.id }) { idx, question ->
                    GrammarQuestionCard(
                        number = idx + 1,
                        question = question,
                        textAnswer = uiState.grammarTextAnswers[question.id].orEmpty(),
                        selectedWordIndices = uiState.grammarWordOrderSelections[question.id].orEmpty(),
                        feedback = feedbackById[question.id],
                        locked = gradingResult != null || uiState.grammarGradingState is AsyncContent.Loading,
                        onUpdateTextAnswer = { onUpdateTextAnswer(question.id, it) },
                        onToggleWordIndex = { wordIdx -> onToggleWordToken(question.id, wordIdx) },
                        onClearWordOrder = { onClearWordOrder(question.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                when (val gradeState = uiState.grammarGradingState) {
                    AsyncContent.Loading -> {
                        item(key = "grading_loading") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                    Text(
                                        text = "Gemini AI đang chấm bài và soạn giải thích chi tiết...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    is AsyncContent.Error -> {
                        item(key = "grading_error") {
                            AiErrorCard(
                                message = gradeState.message,
                                onRetry = onSubmitQuiz,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    AsyncContent.Idle -> {
                        item(key = "submit_grammar") {
                            Button(
                                onClick = onSubmitQuiz,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(52.dp)
                                    .testTag("submit_grammar_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Nộp bài & nhờ AI chấm điểm", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    is AsyncContent.Success -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrammarQuestionCard(
    number: Int,
    question: GrammarQuestion,
    textAnswer: String,
    selectedWordIndices: List<Int>,
    feedback: GrammarItemFeedback?,
    locked: Boolean,
    onUpdateTextAnswer: (String) -> Unit,
    onToggleWordIndex: (Int) -> Unit,
    onClearWordOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        feedback == null -> MaterialTheme.colorScheme.outlineVariant
        feedback.isCorrect -> StatusSuccess
        else -> StatusError
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (feedback != null) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Câu $number · ${question.type.labelVi}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (feedback != null) {
                    Icon(
                        imageVector = if (feedback.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = if (feedback.isCorrect) "Đúng" else "Sai",
                        tint = if (feedback.isCorrect) StatusSuccess else StatusError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = question.instructionVi,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when (question.type) {
                GrammarQuestionType.MULTIPLE_CHOICE -> {
                    Text(
                        text = question.promptEn,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        question.options.forEachIndexed { idx, opt ->
                            val selected = textAnswer == opt
                            val isModelRight = feedback != null &&
                                opt.equals(feedback.correctAnswer, ignoreCase = true)
                            val bg = when {
                                feedback != null && isModelRight -> StatusSuccessContainer
                                feedback != null && selected && !feedback.isCorrect -> StatusErrorContainer
                                selected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                            Surface(
                                onClick = { onUpdateTextAnswer(opt) },
                                enabled = !locked,
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("grammar_q${question.id}_opt$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${('A' + idx)}.",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = opt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                GrammarQuestionType.ERROR_CORRECTION -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusWarningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = question.promptEn,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = textAnswer,
                        onValueChange = onUpdateTextAnswer,
                        enabled = !locked,
                        placeholder = { Text("Viết lại câu đúng hoàn chỉnh...") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grammar_q${question.id}_correction_input")
                    )
                }

                GrammarQuestionType.WORD_ORDER -> {
                    Text(
                        text = "Ý nghĩa gợi ý: ${question.promptEn}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    val builtSentence = selectedWordIndices
                        .mapNotNull { question.scrambledWords.getOrNull(it) }
                        .joinToString(" ")

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = builtSentence.ifBlank { "Nhấn các từ bên dưới theo đúng thứ tự..." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (builtSentence.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedWordIndices.isNotEmpty() && !locked) {
                                TextButton(onClick = onClearWordOrder) {
                                    Icon(
                                        imageVector = Icons.Rounded.Backspace,
                                        contentDescription = "Xóa câu đang xếp",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        question.scrambledWords.forEachIndexed { wordIdx, word ->
                            val isChosen = wordIdx in selectedWordIndices
                            Surface(
                                onClick = { onToggleWordIndex(wordIdx) },
                                enabled = !locked,
                                shape = RoundedCornerShape(12.dp),
                                color = if (isChosen) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.testTag("grammar_q${question.id}_word$wordIdx")
                            ) {
                                Text(
                                    text = word,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isChosen) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Detailed AI Feedback + Formula
            if (feedback != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (feedback.isCorrect) StatusSuccessContainer else StatusErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (feedback.isCorrect) {
                                "Chính xác! ${feedback.correctAnswer}"
                            } else {
                                "Đáp án đúng: ${feedback.correctAnswer}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (feedback.isCorrect) StatusSuccess else StatusError
                        )
                        Text(
                            text = feedback.explanationVi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Công thức nhớ nhanh: ${feedback.formulaVi}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarResultSummaryCard(
    result: GrammarGradingResult,
    onNewQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("grammar_result_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Điểm ngữ pháp: ${String.format(Locale.US, "%.1f", result.scoreOutOf10)}/10",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Đúng ${result.correctCount}/${result.totalCount} câu",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FilledTonalButton(onClick = onNewQuiz) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Làm bộ mới")
                }
            }
            Text(
                text = result.overallFeedbackVi,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
