package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ListeningLesson
import com.example.data.model.ListeningQuestion
import com.example.data.model.ListeningQuestionType
import com.example.data.model.ProficiencyLevel
import com.example.data.model.SpeechAccent
import com.example.speech.TtsState
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.ui.components.EmptyExercisePromptCard
import com.example.ui.components.LevelSelectorRow
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.viewmodel.AsyncContent
import com.example.ui.viewmodel.LearningUiState
import java.util.Locale

@Composable
fun ListeningScreen(
    uiState: LearningUiState,
    ttsState: TtsState,
    headerContent: @Composable () -> Unit,
    onSelectLevel: (ProficiencyLevel) -> Unit,
    onGenerateLesson: () -> Unit,
    onPlayFullScript: (String) -> Unit,
    onPlayLine: (String) -> Unit,
    onStopAudio: () -> Unit,
    onSelectAccent: (SpeechAccent) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleTranscript: () -> Unit,
    onUpdateAnswer: (Int, String) -> Unit,
    onSubmitQuiz: () -> Unit,
    isAnswerCorrect: (ListeningQuestion, String) -> Boolean,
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

        item(key = "controls") {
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
                        text = "Chọn trình độ luyện nghe",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.listeningState is AsyncContent.Success) {
                        FilledTonalButton(
                            onClick = onGenerateLesson,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("regenerate_listening_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Bài nghe mới", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                LevelSelectorRow(
                    selectedLevel = uiState.selectedLevel,
                    onSelectLevel = onSelectLevel
                )
            }
        }

        when (val content = uiState.listeningState) {
            AsyncContent.Idle -> {
                item(key = "empty") {
                    EmptyExercisePromptCard(
                        icon = Icons.Rounded.Headphones,
                        titleVi = "Sẵn sàng luyện nghe thực tế",
                        descriptionVi = "Gemini AI sẽ tạo một đoạn hội thoại hoặc bài nói 100–150 từ bám sát ${uiState.selectedUnit.code}: ${uiState.selectedUnit.titleVi}, kèm giọng đọc chuẩn Anh-Mỹ / Anh-Anh và bài kiểm tra nghe hiểu.",
                        ctaTextVi = "Tạo bài luyện nghe",
                        ctaTestTag = "generate_listening_button",
                        onAction = onGenerateLesson,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            AsyncContent.Loading -> {
                item(key = "loading") {
                    AiLoadingCard(
                        titleVi = "Đang soạn bài nghe cùng Gemini AI...",
                        subtitleVi = "Đang xây dựng hội thoại ứng dụng, từ vựng trọng tâm và câu hỏi nghe hiểu (${uiState.selectedLevel.labelVi}).",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            is AsyncContent.Error -> {
                item(key = "error") {
                    AiErrorCard(
                        message = content.message,
                        onRetry = onGenerateLesson,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            is AsyncContent.Success -> {
                val lesson = content.data

                item(key = "audio_player") {
                    ListeningAudioPlayerCard(
                        lesson = lesson,
                        ttsState = ttsState,
                        showTranscript = uiState.showTranscript,
                        onPlayFull = { onPlayFullScript(lesson.speakableScript) },
                        onStop = onStopAudio,
                        onSelectAccent = onSelectAccent,
                        onSelectSpeed = onSelectSpeed,
                        onToggleTranscript = onToggleTranscript,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "transcript") {
                    AnimatedVisibility(visible = uiState.showTranscript) {
                        TranscriptAndVocabCard(
                            lesson = lesson,
                            onPlayLine = onPlayLine,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                if (uiState.listeningSubmitted && uiState.listeningScoreOutOf10 != null) {
                    item(key = "score_banner") {
                        ListeningResultBanner(
                            score = uiState.listeningScoreOutOf10,
                            correctCount = lesson.questions.count { q ->
                                isAnswerCorrect(q, uiState.listeningAnswers[q.id].orEmpty())
                            },
                            totalCount = lesson.questions.size,
                            onNewLesson = onGenerateLesson,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                item(key = "questions_header") {
                    Text(
                        text = "Câu hỏi nghe hiểu (${lesson.questions.size} câu)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                itemsIndexed(lesson.questions, key = { _, q -> q.id }) { index, question ->
                    val userAnswer = uiState.listeningAnswers[question.id].orEmpty()
                    ListeningQuestionCard(
                        index = index + 1,
                        question = question,
                        userAnswer = userAnswer,
                        submitted = uiState.listeningSubmitted,
                        isCorrect = isAnswerCorrect(question, userAnswer),
                        onAnswerChange = { onUpdateAnswer(question.id, it) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (!uiState.listeningSubmitted) {
                    item(key = "submit_btn") {
                        Button(
                            onClick = onSubmitQuiz,
                            enabled = uiState.listeningAnswers.values.any { it.isNotBlank() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(52.dp)
                                .testTag("submit_listening_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Nộp bài & chấm điểm", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListeningAudioPlayerCard(
    lesson: ListeningLesson,
    ttsState: TtsState,
    showTranscript: Boolean,
    onPlayFull: () -> Unit,
    onStop: () -> Unit,
    onSelectAccent: (SpeechAccent) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleTranscript: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speeds = listOf(0.75f, 1.0f, 1.25f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = lesson.titleEn,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = lesson.settingVi,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Main Play / Stop Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = if (ttsState.isSpeaking) onStop else onPlayFull,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ttsState.isSpeaking) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("play_listening_audio_button")
                ) {
                    Icon(
                        imageVector = if (ttsState.isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (ttsState.isSpeaking) "Dừng phát" else "Nghe bài thoại",
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (ttsState.isSpeaking) "Đang phát... Nhấn để dừng" else "Nghe hội thoại",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Accent & Speed controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpeechAccent.entries.forEach { accent ->
                        FilterChip(
                            selected = ttsState.accent == accent,
                            onClick = { onSelectAccent(accent) },
                            label = { Text(accent.labelVi, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("accent_chip_${accent.shortTag.lowercase()}")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tốc độ:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                speeds.forEach { rate ->
                    val selected = ttsState.speechRate == rate
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSpeed(rate) },
                        label = {
                            Text(
                                text = "${rate}x",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("speed_chip_${rate}")
                    )
                }
            }

            if (!ttsState.statusMessage.isNullOrBlank()) {
                Text(
                    text = ttsState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = onToggleTranscript,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("toggle_transcript_button")
            ) {
                Icon(
                    imageVector = if (showTranscript) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (showTranscript) "Ẩn lời thoại (Transcript)" else "Hiện lời thoại & bản dịch tiếng Việt"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranscriptAndVocabCard(
    lesson: ListeningLesson,
    onPlayLine: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("transcript_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Lời thoại (Transcript) & Dịch nghĩa",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            lesson.dialogueLines.forEach { line ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.speaker,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = line.englishText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = line.vietnameseText,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onPlayLine(line.englishText) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Nghe câu này",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (lesson.keyVocab.isNotEmpty()) {
                Text(
                    text = "Từ vựng & cụm từ giao tiếp nổi bật",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lesson.keyVocab.forEach { vocab ->
                        Surface(
                            onClick = { onPlayLine(vocab.word) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = "${vocab.word} ${vocab.phonetic}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = vocab.meaningVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListeningQuestionCard(
    index: Int,
    question: ListeningQuestion,
    userAnswer: String,
    submitted: Boolean,
    isCorrect: Boolean,
    onAnswerChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        !submitted -> MaterialTheme.colorScheme.outlineVariant
        isCorrect -> StatusSuccess
        else -> StatusError
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (submitted) 1.5.dp else 1.dp, borderColor)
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
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (question.type == ListeningQuestionType.FILL_BLANK) {
                            "Câu $index · Điền từ"
                        } else {
                            "Câu $index · Trắc nghiệm"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (submitted) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = if (isCorrect) "Đúng" else "Sai",
                        tint = if (isCorrect) StatusSuccess else StatusError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = question.promptEn,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )

            if (question.type == ListeningQuestionType.MULTIPLE_CHOICE && question.options.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.options.forEachIndexed { optIdx, option ->
                        val selected = userAnswer == option
                        val isOptionRight = option.equals(question.correctAnswer, ignoreCase = true)
                        val containerColor = when {
                            submitted && isOptionRight -> StatusSuccessContainer
                            submitted && selected && !isOptionRight -> StatusErrorContainer
                            selected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        }
                        val optBorder = when {
                            submitted && isOptionRight -> StatusSuccess
                            submitted && selected && !isOptionRight -> StatusError
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Surface(
                            onClick = { onAnswerChange(option) },
                            enabled = !submitted,
                            shape = RoundedCornerShape(14.dp),
                            color = containerColor,
                            border = BorderStroke(1.dp, optBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("listening_q${question.id}_opt$optIdx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${('A' + optIdx)}.",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = userAnswer,
                    onValueChange = onAnswerChange,
                    enabled = !submitted,
                    singleLine = true,
                    placeholder = { Text("Nhập từ còn thiếu nghe được...") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listening_q${question.id}_fill_input")
                )
            }

            if (submitted) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCorrect) StatusSuccessContainer else StatusErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Đáp án đúng: ${question.correctAnswer}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) StatusSuccess else StatusError
                        )
                        Text(
                            text = question.explanationVi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListeningResultBanner(
    score: Double,
    correctCount: Int,
    totalCount: Int,
    onNewLesson: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kết quả bài nghe: ${String.format(Locale.US, "%.1f", score)}/10",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Bạn trả lời đúng $correctCount/$totalCount câu. Lời thoại đã được mở để bạn đối chiếu!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = onNewLesson,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Tạo bài mới"
                )
            }
        }
    }
}
