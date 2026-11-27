package com.example.data.model

// --- TAB 1: LISTENING ---

data class DialogueLine(
    val speaker: String,
    val englishText: String,
    val vietnameseText: String
)

data class VocabItem(
    val word: String,
    val phonetic: String,
    val meaningVi: String
)

enum class ListeningQuestionType {
    MULTIPLE_CHOICE,
    FILL_BLANK
}

data class ListeningQuestion(
    val id: Int,
    val type: ListeningQuestionType,
    val promptEn: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanationVi: String
)

data class ListeningLesson(
    val titleEn: String,
    val settingVi: String,
    val dialogueLines: List<DialogueLine>,
    val keyVocab: List<VocabItem>,
    val questions: List<ListeningQuestion>
) {
    val fullEnglishTranscript: String
        get() = dialogueLines.joinToString("\n") { "${it.speaker}: ${it.englishText}" }

    val speakableScript: String
        get() = dialogueLines.joinToString(". ") { it.englishText }
}

// --- TAB 2: SPEAKING & ROLEPLAY ---

enum class SpeakingMode(val labelVi: String) {
    SHADOWING("Đọc theo mẫu"),
    ROLEPLAY("Đóng vai hội thoại")
}

data class ShadowingPrompt(
    val id: Int,
    val englishSentence: String,
    val ipaHint: String,
    val vietnameseMeaning: String,
    val contextTipVi: String,
    val keyExpression: String
)

data class SuggestedExpression(
    val english: String,
    val explanationVi: String
)

data class SpeakingEvaluation(
    val accuracyScore: Int,
    val naturalnessScore: Int,
    val overallScore: Double,
    val praiseVi: String,
    val mistakesVi: List<String>,
    val naturalSuggestions: List<SuggestedExpression>,
    val partnerReplyEn: String = "",
    val partnerReplyVi: String = ""
)

data class RoleplayScenario(
    val partnerName: String,
    val partnerRoleVi: String,
    val scenarioVi: String,
    val yourGoalVi: String,
    val openingMessageEn: String,
    val openingMessageVi: String,
    val suggestedStartersEn: List<String>
)

data class RoleplayMessage(
    val id: Long,
    val isUser: Boolean,
    val speakerLabel: String,
    val textEn: String,
    val translationVi: String = "",
    val evaluation: SpeakingEvaluation? = null
)

// --- TAB 3: GRAMMAR ---

enum class GrammarQuestionType(val labelVi: String) {
    MULTIPLE_CHOICE("Trắc nghiệm"),
    ERROR_CORRECTION("Sửa lỗi sai"),
    WORD_ORDER("Sắp xếp câu")
}

data class GrammarQuestion(
    val id: Int,
    val type: GrammarQuestionType,
    val instructionVi: String,
    val promptEn: String,
    val options: List<String>,
    val scrambledWords: List<String>,
    val referenceAnswer: String
)

data class GrammarQuiz(
    val titleVi: String,
    val grammarFocusVi: String,
    val quickTipVi: String,
    val questions: List<GrammarQuestion>
)

data class GrammarItemFeedback(
    val questionId: Int,
    val isCorrect: Boolean,
    val correctAnswer: String,
    val explanationVi: String,
    val formulaVi: String
)

data class GrammarGradingResult(
    val scoreOutOf10: Double,
    val correctCount: Int,
    val totalCount: Int,
    val overallFeedbackVi: String,
    val itemFeedbacks: List<GrammarItemFeedback>
)
