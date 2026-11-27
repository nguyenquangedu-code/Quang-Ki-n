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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProficiencyLevel
import com.example.data.model.RoleplayMessage
import com.example.data.model.RoleplayScenario
import com.example.data.model.ShadowingPrompt
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.SpeakingMode
import com.example.data.model.SpeechAccent
import com.example.speech.SpeechInputState
import com.example.speech.TtsState
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.ui.components.EmptyExercisePromptCard
import com.example.ui.components.LevelSelectorRow
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.AsyncContent
import com.example.ui.viewmodel.LearningUiState
import java.util.Locale

@Composable
fun SpeakingScreen(
    uiState: LearningUiState,
    ttsState: TtsState,
    speechState: SpeechInputState,
    headerContent: @Composable () -> Unit,
    onSelectMode: (SpeakingMode) -> Unit,
    onSelectLevel: (ProficiencyLevel) -> Unit,
    onSelectAccent: (SpeechAccent) -> Unit,
    onGenerateShadowing: () -> Unit,
    onSelectShadowingIndex: (Int) -> Unit,
    onStartRoleplay: () -> Unit,
    onToggleRoleplayTranslations: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit,
    onToggleTextFallback: (Boolean) -> Unit,
    onSubmitSpeakingText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var manualDraft by rememberSaveable(uiState.speakingMode) { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            headerContent()
        }

        // Mode Switcher + Level + Accent
        item(key = "mode_and_settings") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeakingMode.entries.forEach { mode ->
                        val selected = mode == uiState.speakingMode
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("speaking_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (mode == SpeakingMode.SHADOWING) {
                                        Icons.Rounded.RecordVoiceOver
                                    } else {
                                        Icons.Rounded.Forum
                                    },
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onSecondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = mode.labelVi,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSecondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }

                LevelSelectorRow(
                    selectedLevel = uiState.selectedLevel,
                    onSelectLevel = onSelectLevel
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Giọng nhận diện & đọc:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SpeechAccent.entries.forEach { accent ->
                            FilterChip(
                                selected = ttsState.accent == accent,
                                onClick = { onSelectAccent(accent) },
                                label = { Text(accent.shortTag, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.speakingMode == SpeakingMode.SHADOWING) {
            when (val content = uiState.shadowingPromptsState) {
                AsyncContent.Idle -> {
                    item(key = "shadow_idle") {
                        EmptyExercisePromptCard(
                            icon = Icons.Rounded.RecordVoiceOver,
                            titleVi = "Luyện đọc theo mẫu câu giao tiếp",
                            descriptionVi = "AI tạo 5 mẫu câu tiếng Anh thông dụng theo ${uiState.selectedUnit.code}: ${uiState.selectedUnit.titleVi}. Bạn nghe mẫu, bấm Micro đọc lại và nhận chấm điểm độ chính xác + độ tự nhiên trên thang 10.",
                            ctaTextVi = "Tạo bộ mẫu câu luyện nói",
                            ctaTestTag = "generate_shadowing_button",
                            onAction = onGenerateShadowing,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                AsyncContent.Loading -> {
                    item(key = "shadow_loading") {
                        AiLoadingCard(
                            titleVi = "Đang soạn mẫu câu luyện nói...",
                            subtitleVi = "Gemini AI đang chọn lọc các cấu trúc giao tiếp tự nhiên nhất cho chủ đề này.",
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is AsyncContent.Error -> {
                    item(key = "shadow_error") {
                        AiErrorCard(
                            message = content.message,
                            onRetry = onGenerateShadowing,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is AsyncContent.Success -> {
                    val prompts = content.data
                    val activePrompt = prompts.getOrNull(uiState.currentShadowingIndex)
                    if (activePrompt != null) {
                        item(key = "shadow_card") {
                            ShadowingPracticeCard(
                                prompt = activePrompt,
                                currentIndex = uiState.currentShadowingIndex,
                                totalCount = prompts.size,
                                onListenModel = { onSpeakText(activePrompt.englishSentence) },
                                onPrev = { onSelectShadowingIndex((uiState.currentShadowingIndex - 1).coerceAtLeast(0)) },
                                onNext = { onSelectShadowingIndex((uiState.currentShadowingIndex + 1).coerceAtMost(prompts.lastIndex)) },
                                onRegenerate = onGenerateShadowing,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        item(key = "shadow_input") {
                            SpeechCapturePanel(
                                speechState = speechState,
                                isEvaluating = uiState.isEvaluatingSpeech,
                                manualDraft = manualDraft,
                                onManualDraftChange = { manualDraft = it },
                                onStartMic = onStartMic,
                                onStopMic = onStopMic,
                                onToggleTextFallback = onToggleTextFallback,
                                onSendManual = {
                                    val text = manualDraft.trim()
                                    if (text.isNotBlank()) {
                                        onSubmitSpeakingText(text)
                                        manualDraft = ""
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        if (!uiState.speakingEvalError.isNullOrBlank()) {
                            item(key = "shadow_eval_err") {
                                AiErrorCard(
                                    message = uiState.speakingEvalError,
                                    onRetry = {
                                        if (manualDraft.isNotBlank()) onSubmitSpeakingText(manualDraft)
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        val savedEval = uiState.shadowingEvaluations[activePrompt.id]
                        if (savedEval != null) {
                            item(key = "shadow_eval_result") {
                                SpeakingEvaluationCard(
                                    userTranscript = savedEval.first,
                                    evaluation = savedEval.second,
                                    onPlaySuggestion = onSpeakText,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // ROLEPLAY MODE
            when (val content = uiState.roleplayScenarioState) {
                AsyncContent.Idle -> {
                    item(key = "rp_idle") {
                        EmptyExercisePromptCard(
                            icon = Icons.Rounded.Forum,
                            titleVi = "Đóng vai hội thoại với đối tác nước ngoài",
                            descriptionVi = "Gemini AI đóng vai đồng nghiệp hoặc đối tác quốc tế đặt câu hỏi theo tình huống ${uiState.selectedUnit.titleVi}. Bạn trả lời qua Micro (hoặc bàn phím), nhận chấm điểm và gợi ý diễn đạt chuyên nghiệp sau từng lượt.",
                            ctaTextVi = "Bắt đầu đóng vai hội thoại",
                            ctaTestTag = "start_roleplay_button",
                            onAction = onStartRoleplay,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                AsyncContent.Loading -> {
                    item(key = "rp_loading") {
                        AiLoadingCard(
                            titleVi = "Đang thiết lập tình huống đóng vai...",
                            subtitleVi = "AI đang tạo nhân vật đối tác quốc tế và lời mở đầu tự nhiên cho bạn.",
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is AsyncContent.Error -> {
                    item(key = "rp_error") {
                        AiErrorCard(
                            message = content.message,
                            onRetry = onStartRoleplay,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is AsyncContent.Success -> {
                    val scenario = content.data
                    item(key = "rp_briefing") {
                        RoleplayBriefingCard(
                            scenario = scenario,
                            showTranslations = uiState.showRoleplayTranslations,
                            onToggleTranslations = onToggleRoleplayTranslations,
                            onNewScenario = onStartRoleplay,
                            onUseStarter = { starter ->
                                manualDraft = starter
                                onToggleTextFallback(true)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    items(uiState.roleplayMessages, key = { it.id }) { message ->
                        RoleplayMessageBubble(
                            message = message,
                            showTranslation = uiState.showRoleplayTranslations,
                            onPlayText = onSpeakText,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (!uiState.speakingEvalError.isNullOrBlank()) {
                        item(key = "rp_eval_err") {
                            AiErrorCard(
                                message = uiState.speakingEvalError,
                                onRetry = onStartRoleplay,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    item(key = "rp_input") {
                        SpeechCapturePanel(
                            speechState = speechState,
                            isEvaluating = uiState.isEvaluatingSpeech,
                            manualDraft = manualDraft,
                            onManualDraftChange = { manualDraft = it },
                            onStartMic = onStartMic,
                            onStopMic = onStopMic,
                            onToggleTextFallback = onToggleTextFallback,
                            onSendManual = {
                                val text = manualDraft.trim()
                                if (text.isNotBlank()) {
                                    onSubmitSpeakingText(text)
                                    manualDraft = ""
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShadowingPracticeCard(
    prompt: ShadowingPrompt,
    currentIndex: Int,
    totalCount: Int,
    onListenModel: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Mẫu câu ${currentIndex + 1} / $totalCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                TextButton(onClick = onRegenerate) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Bộ câu mới")
                }
            }

            Text(
                text = prompt.englishSentence,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "Cụm từ đắt giá: ${prompt.keyExpression}  ·  ${prompt.ipaHint}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Text(
                text = "Nghĩa: ${prompt.vietnameseMeaning}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Mẹo hội nhập: ${prompt.contextTipVi}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onListenModel,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("listen_shadow_model_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Nghe mẫu",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Nghe đọc mẫu")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onPrev,
                        enabled = currentIndex > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("shadow_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Câu trước")
                    }
                    IconButton(
                        onClick = onNext,
                        enabled = currentIndex < totalCount - 1,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("shadow_next_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Câu tiếp")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoleplayBriefingCard(
    scenario: RoleplayScenario,
    showTranslations: Boolean,
    onToggleTranslations: () -> Unit,
    onNewScenario: () -> Unit,
    onUseStarter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Đối tác: ${scenario.partnerName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = scenario.partnerRoleVi,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Row {
                    IconButton(onClick = onToggleTranslations) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "Bật/tắt dịch tiếng Việt",
                            tint = if (showTranslations) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = onNewScenario) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Tình huống mới",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = scenario.scenarioVi,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Mục tiêu của bạn: ${scenario.yourGoalVi}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            if (scenario.suggestedStartersEn.isNotEmpty()) {
                Text(
                    text = "Gợi ý mở đầu (nhấn để chèn):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scenario.suggestedStartersEn.forEach { starter ->
                        Surface(
                            onClick = { onUseStarter(starter) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = starter,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleplayMessageBubble(
    message: RoleplayMessage,
    showTranslation: Boolean,
    onPlayText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = if (message.isUser) 18.dp else 6.dp,
                topEnd = if (message.isUser) 6.dp else 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .align(if (message.isUser) Alignment.End else Alignment.Start)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message.speakerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isUser) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = message.textEn,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (message.isUser) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (!message.isUser && showTranslation && message.translationVi.isNotBlank()) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = message.translationVi,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!message.isUser) {
                    IconButton(
                        onClick = { onPlayText(message.textEn) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Nghe đối tác nói",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (message.isUser && message.evaluation != null) {
            SpeakingEvaluationCard(
                userTranscript = null,
                evaluation = message.evaluation,
                onPlaySuggestion = onPlayText
            )
        }
    }
}

@Composable
private fun SpeechCapturePanel(
    speechState: SpeechInputState,
    isEvaluating: Boolean,
    manualDraft: String,
    onManualDraftChange: (String) -> Unit,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit,
    onToggleTextFallback: (Boolean) -> Unit,
    onSendManual: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isEvaluating) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = "Gemini AI đang chấm điểm độ chính xác & độ tự nhiên...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (speechState.isAvailable) {
                        Button(
                            onClick = if (speechState.isListening) onStopMic else onStartMic,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (speechState.isListening) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("mic_speak_button")
                        ) {
                            Icon(
                                imageVector = if (speechState.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = "Micro luyện nói",
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (speechState.isListening) "Đang nghe... Nhấn để dừng" else "Nhấn Micro để nói",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onToggleTextFallback(!speechState.preferTextFallback) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("toggle_text_fallback_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = "Nhập bằng bàn phím",
                            modifier = Modifier.size(20.dp)
                        )
                        if (!speechState.isAvailable) {
                            Spacer(Modifier.width(6.dp))
                            Text("Khung nhập văn bản")
                        }
                    }
                }

                if (speechState.isListening && speechState.partialTranscript.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "Đang nhận diện: \"${speechState.partialTranscript}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }

                if (!speechState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = speechState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning
                    )
                }

                AnimatedVisibility(visible = speechState.preferTextFallback || !speechState.isAvailable) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualDraft,
                            onValueChange = onManualDraftChange,
                            placeholder = { Text("Nhập câu trả lời tiếng Anh của bạn tại đây...") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("speaking_text_fallback_input")
                        )
                        Button(
                            onClick = onSendManual,
                            enabled = manualDraft.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_speaking_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Gửi câu trả lời để AI chấm điểm")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeakingEvaluationCard(
    userTranscript: String?,
    evaluation: SpeakingEvaluation,
    onPlaySuggestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("speaking_evaluation_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!userTranscript.isNullOrBlank()) {
                Text(
                    text = "Bạn đã nói: \"$userTranscript\"",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Scores row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScorePill(
                    label = "Tổng điểm",
                    value = "${String.format(Locale.US, "%.1f", evaluation.overallScore)}/10",
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                ScorePill(
                    label = "Chính xác",
                    value = "${evaluation.accuracyScore}/10",
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                ScorePill(
                    label = "Tự nhiên",
                    value = "${evaluation.naturalnessScore}/10",
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            // Praise
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusSuccess,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = evaluation.praiseVi,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Mistakes
            if (evaluation.mistakesVi.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusWarningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = StatusWarning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Điểm cần chỉnh (Từ vựng / Ngữ pháp)",
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusWarning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        evaluation.mistakesVi.forEach { mistake ->
                            Text(
                                text = "• $mistake",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusSuccessContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tuyệt vời! Không phát hiện lỗi ngữ pháp hay dùng từ đáng kể.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusSuccess,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Natural integration suggestions
            if (evaluation.naturalSuggestions.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Gợi ý diễn đạt tự nhiên & chuyên nghiệp hơn",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                evaluation.naturalSuggestions.forEach { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = suggestion.english,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = suggestion.explanationVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onPlaySuggestion(suggestion.english) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Nghe gợi ý",
                                    tint = MaterialTheme.colorScheme.secondary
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
private fun ScorePill(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}
