package com.example.ai

import android.util.Log
import com.example.data.model.CurriculumUnit
import com.example.data.model.DialogueLine
import com.example.data.model.GrammarGradingResult
import com.example.data.model.GrammarItemFeedback
import com.example.data.model.GrammarQuestion
import com.example.data.model.GrammarQuestionType
import com.example.data.model.GrammarQuiz
import com.example.data.model.ListeningLesson
import com.example.data.model.ListeningQuestion
import com.example.data.model.ListeningQuestionType
import com.example.data.model.ProficiencyLevel
import com.example.data.model.RoleplayMessage
import com.example.data.model.RoleplayScenario
import com.example.data.model.ShadowingPrompt
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.SpeakingMode
import com.example.data.model.SuggestedExpression
import com.example.data.model.VocabItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiEnglishService"
private const val MODEL_NAME = "gemini-3.5-flash-lite"
private const val AI_TIMEOUT_MS = 60_000L

class GeminiEnglishService {

    private fun buildContextBlock(
        unit: CurriculumUnit,
        level: ProficiencyLevel,
        customContent: String
    ): String {
        val customSection = if (customContent.isNotBlank()) {
            "Custom textbook content (align 100% with these words/structures): ${customContent.trim()}"
        } else {
            "Key unit vocabulary: ${unit.focusKeywords.joinToString(", ")}"
        }

        return """
            |Textbook: "Tiếng Anh giao tiếp và hội nhập" (Vietnamese learners).
            |Unit: ${unit.code} - ${unit.titleVi} (${unit.subtitleEn}). Context: ${unit.contextPrompt}
            |Level: ${level.labelVi} (${level.cefrTag}) - ${level.promptDescription}
            |$customSection
        """.trimMargin()
    }

    // 1. LISTENING LESSON GENERATION
    private val listeningModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "titleEn" to Schema.string(description = "Short English title"),
                "settingVi" to Schema.string(description = "1-sentence Vietnamese setting description"),
                "dialogueLines" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "speaker" to Schema.string(description = "Speaker name"),
                            "englishText" to Schema.string(description = "Spoken English line"),
                            "vietnameseText" to Schema.string(description = "Vietnamese translation")
                        )
                    ),
                    description = "5 to 6 dialogue turns totaling 100-140 English words"
                ),
                "keyVocab" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "word" to Schema.string(description = "Useful English phrase"),
                            "phonetic" to Schema.string(description = "Short IPA"),
                            "meaningVi" to Schema.string(description = "Concise Vietnamese meaning")
                        )
                    ),
                    description = "4 key expressions from the dialogue"
                ),
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "id" to Schema.integer(description = "1..4"),
                            "type" to Schema.string(description = "Either multiple_choice or fill_blank"),
                            "promptEn" to Schema.string(description = "English question or sentence with ____"),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "4 choices for multiple_choice, empty array for fill_blank"
                            ),
                            "correctAnswer" to Schema.string(description = "Exact correct choice or 1-2 word answer"),
                            "explanationVi" to Schema.string(description = "Short Vietnamese explanation")
                        )
                    ),
                    description = "4 questions: 3 multiple_choice and 1 fill_blank"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun generateListeningLesson(
        unit: CurriculumUnit,
        level: ProficiencyLevel,
        customContent: String
    ): ListeningLesson {
        val prompt = """
            |Create a practical English listening lesson.
            |${buildContextBlock(unit, level, customContent)}
            |
            |Rules:
            |- 5 to 6 natural dialogue turns (100-140 English words total) with Vietnamese translations.
            |- 4 useful expressions with IPA and Vietnamese meaning.
            |- Exactly 4 questions: Q1-Q3 type="multiple_choice" (4 options each), Q4 type="fill_blank" (with ____ in promptEn, 1-2 word exact answer from the dialogue, empty options array).
            |- Keep all Vietnamese explanations concise and clear.
        """.trimMargin()

        return runAiRequest("generateListeningLesson") {
            val json = JSONObject(collectStreamText(listeningModel, prompt))

            val linesJson = json.getJSONArray("dialogueLines")
            val dialogueLines = (0 until linesJson.length()).map { i ->
                val obj = linesJson.getJSONObject(i)
                DialogueLine(
                    speaker = obj.getString("speaker"),
                    englishText = obj.getString("englishText"),
                    vietnameseText = obj.getString("vietnameseText")
                )
            }

            val vocabJson = json.getJSONArray("keyVocab")
            val keyVocab = (0 until vocabJson.length()).map { i ->
                val obj = vocabJson.getJSONObject(i)
                VocabItem(
                    word = obj.getString("word"),
                    phonetic = obj.getString("phonetic"),
                    meaningVi = obj.getString("meaningVi")
                )
            }

            val questionsJson = json.getJSONArray("questions")
            val questions = (0 until questionsJson.length()).map { i ->
                val obj = questionsJson.getJSONObject(i)
                val typeStr = obj.optString("type", "multiple_choice").lowercase()
                val optionsArray = obj.optJSONArray("options") ?: JSONArray()
                val options = (0 until optionsArray.length()).map { idx -> optionsArray.getString(idx) }
                ListeningQuestion(
                    id = obj.optInt("id", i + 1),
                    type = if (typeStr.contains("fill") || options.isEmpty()) {
                        ListeningQuestionType.FILL_BLANK
                    } else {
                        ListeningQuestionType.MULTIPLE_CHOICE
                    },
                    promptEn = obj.getString("promptEn"),
                    options = options,
                    correctAnswer = obj.getString("correctAnswer"),
                    explanationVi = obj.getString("explanationVi")
                )
            }

            ListeningLesson(
                titleEn = json.getString("titleEn"),
                settingVi = json.getString("settingVi"),
                dialogueLines = dialogueLines,
                keyVocab = keyVocab,
                questions = questions
            )
        }
    }

    // 2A. SPEAKING SHADOWING PROMPTS
    private val shadowingModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "prompts" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "id" to Schema.integer(description = "1..5"),
                            "englishSentence" to Schema.string(description = "Natural communicative English sentence"),
                            "ipaHint" to Schema.string(description = "Key word IPA hint"),
                            "vietnameseMeaning" to Schema.string(description = "Vietnamese meaning"),
                            "contextTipVi" to Schema.string(description = "Short Vietnamese usage tip"),
                            "keyExpression" to Schema.string(description = "Key communicative phrase")
                        )
                    ),
                    description = "5 practical English sentences"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun generateShadowingPrompts(
        unit: CurriculumUnit,
        level: ProficiencyLevel,
        customContent: String
    ): List<ShadowingPrompt> {
        val prompt = """
            |Generate 5 practical English sentences for speaking & shadowing practice.
            |${buildContextBlock(unit, level, customContent)}
            |Keep Vietnamese meanings and usage tips concise and natural.
        """.trimMargin()

        return runAiRequest("generateShadowingPrompts") {
            val json = JSONObject(collectStreamText(shadowingModel, prompt))
            val arr = json.getJSONArray("prompts")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ShadowingPrompt(
                    id = obj.optInt("id", i + 1),
                    englishSentence = obj.getString("englishSentence"),
                    ipaHint = obj.getString("ipaHint"),
                    vietnameseMeaning = obj.getString("vietnameseMeaning"),
                    contextTipVi = obj.getString("contextTipVi"),
                    keyExpression = obj.getString("keyExpression")
                )
            }
        }
    }

    // 2B. ROLEPLAY SCENARIO STARTER
    private val roleplayStartModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "partnerName" to Schema.string(description = "Partner name"),
                "partnerRoleVi" to Schema.string(description = "Partner role in Vietnamese"),
                "scenarioVi" to Schema.string(description = "Short Vietnamese scenario context"),
                "yourGoalVi" to Schema.string(description = "Learner's goal in Vietnamese"),
                "openingMessageEn" to Schema.string(description = "Partner's opening remark + question in English"),
                "openingMessageVi" to Schema.string(description = "Vietnamese translation"),
                "suggestedStartersEn" to Schema.array(
                    items = Schema.string(),
                    description = "2 short English starter phrases"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun startRoleplayScenario(
        unit: CurriculumUnit,
        level: ProficiencyLevel,
        customContent: String
    ): RoleplayScenario {
        val prompt = """
            |Create a short interactive English roleplay where you play an international colleague/partner talking to a Vietnamese learner.
            |${buildContextBlock(unit, level, customContent)}
            |End openingMessageEn with a clear, friendly question.
        """.trimMargin()

        return runAiRequest("startRoleplayScenario") {
            val json = JSONObject(collectStreamText(roleplayStartModel, prompt))
            val startersArr = json.getJSONArray("suggestedStartersEn")
            RoleplayScenario(
                partnerName = json.getString("partnerName"),
                partnerRoleVi = json.getString("partnerRoleVi"),
                scenarioVi = json.getString("scenarioVi"),
                yourGoalVi = json.getString("yourGoalVi"),
                openingMessageEn = json.getString("openingMessageEn"),
                openingMessageVi = json.getString("openingMessageVi"),
                suggestedStartersEn = (0 until startersArr.length()).map { startersArr.getString(it) }
            )
        }
    }

    // 2C. SPEAKING & ROLEPLAY TURN EVALUATION
    private val speakingEvalModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "accuracyScore" to Schema.integer(description = "0 to 10"),
                "naturalnessScore" to Schema.integer(description = "0 to 10"),
                "overallScore" to Schema.double(description = "0.0 to 10.0"),
                "praiseVi" to Schema.string(description = "Short encouraging Vietnamese feedback"),
                "mistakesVi" to Schema.array(
                    items = Schema.string(),
                    description = "Vocab/grammar errors in Vietnamese, empty if none"
                ),
                "naturalSuggestions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "english" to Schema.string(description = "More natural professional English sentence"),
                            "explanationVi" to Schema.string(description = "Short Vietnamese reason")
                        )
                    ),
                    description = "1 to 2 natural professional alternatives"
                ),
                "partnerReplyEn" to Schema.string(description = "Partner reply + next question for roleplay, or empty string for shadowing"),
                "partnerReplyVi" to Schema.string(description = "Vietnamese translation of partnerReplyEn, or empty string")
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun evaluateSpeakingTurn(
        mode: SpeakingMode,
        unit: CurriculumUnit,
        level: ProficiencyLevel,
        customContent: String,
        targetOrScenario: String,
        history: List<RoleplayMessage>,
        userSpokenText: String
    ): SpeakingEvaluation {
        val historyBlock = if (mode == SpeakingMode.ROLEPLAY && history.isNotEmpty()) {
            history.takeLast(6).joinToString("\n") { msg ->
                "${if (msg.isUser) "Learner" else msg.speakerLabel}: ${msg.textEn}"
            }
        } else {
            "N/A"
        }

        val modeInstruction = if (mode == SpeakingMode.SHADOWING) {
            """
            |MODE: Shadowing Practice.
            |Target Sentence: "$targetOrScenario"
            |Learner Said: "$userSpokenText"
            |Set partnerReplyEn and partnerReplyVi to "".
            """.trimMargin()
        } else {
            """
            |MODE: Roleplay Conversation.
            |Context: $targetOrScenario
            |History:
            |$historyBlock
            |Learner's Reply: "$userSpokenText"
            |Write a natural in-character reply + follow-up question in partnerReplyEn and its Vietnamese translation in partnerReplyVi.
            """.trimMargin()
        }

        val prompt = """
            |Evaluate this Vietnamese learner's spoken English concisely.
            |${buildContextBlock(unit, level, customContent)}
            |$modeInstruction
            |Return accuracyScore (0-10), naturalnessScore (0-10), overallScore (0.0-10.0), praiseVi, mistakesVi (if any), and 1-2 naturalSuggestions.
        """.trimMargin()

        return runAiRequest("evaluateSpeakingTurn") {
            val json = JSONObject(collectStreamText(speakingEvalModel, prompt))
            val mistakesArr = json.optJSONArray("mistakesVi") ?: JSONArray()
            val mistakes = (0 until mistakesArr.length()).map { mistakesArr.getString(it) }

            val suggArr = json.optJSONArray("naturalSuggestions") ?: JSONArray()
            val suggestions = (0 until suggArr.length()).map { i ->
                val obj = suggArr.getJSONObject(i)
                SuggestedExpression(
                    english = obj.getString("english"),
                    explanationVi = obj.getString("explanationVi")
                )
            }

            SpeakingEvaluation(
                accuracyScore = json.getInt("accuracyScore").coerceIn(0, 10),
                naturalnessScore = json.getInt("naturalnessScore").coerceIn(0, 10),
                overallScore = json.getDouble("overallScore").coerceIn(0.0, 10.0),
                praiseVi = json.getString("praiseVi"),
                mistakesVi = mistakes,
                naturalSuggestions = suggestions,
                partnerReplyEn = json.optString("partnerReplyEn", ""),
                partnerReplyVi = json.optString("partnerReplyVi", "")
            )
        }
    }

    // 3A. GRAMMAR QUIZ GENERATION
    private val grammarGenModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "titleVi" to Schema.string(description = "Vietnamese title"),
                "grammarFocusVi" to Schema.string(description = "Grammar points covered in Vietnamese"),
                "quickTipVi" to Schema.string(description = "1 concise grammar tip in Vietnamese"),
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "id" to Schema.integer(description = "1..6"),
                            "type" to Schema.string(description = "One of: multiple_choice, error_correction, word_order"),
                            "instructionVi" to Schema.string(description = "Short Vietnamese instruction"),
                            "promptEn" to Schema.string(description = "Question prompt or Vietnamese hint for word_order"),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "4 choices for multiple_choice, empty array otherwise"
                            ),
                            "scrambledWords" to Schema.array(
                                items = Schema.string(),
                                description = "5-8 shuffled words for word_order, empty array otherwise"
                            ),
                            "referenceAnswer" to Schema.string(description = "Exact correct option or full sentence")
                        )
                    ),
                    description = "6 questions: 2 multiple_choice, 2 error_correction, 2 word_order"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun generateGrammarQuiz(
        unit: CurriculumUnit,
        level: ProficiencyLevel,
        customContent: String
    ): GrammarQuiz {
        val prompt = """
            |Create a 6-question applied communicative English grammar quiz.
            |${buildContextBlock(unit, level, customContent)}
            |
            |Breakdown:
            |- Q1-Q2: type="multiple_choice" (4 options, scrambledWords=[]).
            |- Q3-Q4: type="error_correction" (promptEn has ONE clear grammar error to rewrite; options=[], scrambledWords=[]).
            |- Q5-Q6: type="word_order" (promptEn is a Vietnamese meaning hint; scrambledWords has 5-8 shuffled English words; options=[]).
        """.trimMargin()

        return runAiRequest("generateGrammarQuiz") {
            val json = JSONObject(collectStreamText(grammarGenModel, prompt))
            val arr = json.getJSONArray("questions")
            val questions = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val typeStr = obj.optString("type", "multiple_choice").lowercase()
                val optionsArr = obj.optJSONArray("options") ?: JSONArray()
                val wordsArr = obj.optJSONArray("scrambledWords") ?: JSONArray()
                val options = (0 until optionsArr.length()).map { optionsArr.getString(it) }
                val words = (0 until wordsArr.length()).map { wordsArr.getString(it) }
                val type = when {
                    typeStr.contains("error") -> GrammarQuestionType.ERROR_CORRECTION
                    typeStr.contains("word") || words.isNotEmpty() -> GrammarQuestionType.WORD_ORDER
                    else -> GrammarQuestionType.MULTIPLE_CHOICE
                }
                GrammarQuestion(
                    id = obj.optInt("id", i + 1),
                    type = type,
                    instructionVi = obj.getString("instructionVi"),
                    promptEn = obj.getString("promptEn"),
                    options = options,
                    scrambledWords = words,
                    referenceAnswer = obj.getString("referenceAnswer")
                )
            }
            GrammarQuiz(
                titleVi = json.getString("titleVi"),
                grammarFocusVi = json.getString("grammarFocusVi"),
                quickTipVi = json.getString("quickTipVi"),
                questions = questions
            )
        }
    }

    // 3B. GRAMMAR QUIZ GRADING WITH VIETNAMESE EXPLANATIONS & FORMULAS
    private val grammarGradeModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "scoreOutOf10" to Schema.double(description = "0.0 to 10.0"),
                "correctCount" to Schema.integer(description = "Number of correct answers"),
                "overallFeedbackVi" to Schema.string(description = "Short Vietnamese summary & advice"),
                "itemFeedbacks" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "questionId" to Schema.integer(description = "Matching question id"),
                            "isCorrect" to Schema.boolean(description = "True if learner answer is correct"),
                            "correctAnswer" to Schema.string(description = "Model correct answer"),
                            "explanationVi" to Schema.string(description = "Clear Vietnamese explanation"),
                            "formulaVi" to Schema.string(description = "Concise memorable grammar formula")
                        )
                    ),
                    description = "Feedback for every question"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun gradeGrammarQuiz(
        unit: CurriculumUnit,
        quiz: GrammarQuiz,
        userAnswers: Map<Int, String>
    ): GrammarGradingResult {
        val submissionText = quiz.questions.joinToString("\n\n") { q ->
            val userAns = userAnswers[q.id]?.trim().orEmpty().ifBlank { "(Bỏ trống)" }
            "Q${q.id} [${q.type.name}]: ${q.promptEn} | Ref: ${q.referenceAnswer} | Learner: $userAns"
        }

        val prompt = """
            |Grade this Vietnamese learner's grammar quiz for "${unit.titleVi}".
            |Ignore minor punctuation/case differences and accept valid equivalent fixes; blank = false.
            |$submissionText
            |Return concise Vietnamese explanationVi and a memorable formulaVi for every question.
        """.trimMargin()

        return runAiRequest("gradeGrammarQuiz") {
            val json = JSONObject(collectStreamText(grammarGradeModel, prompt))
            val arr = json.getJSONArray("itemFeedbacks")
            val items = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                GrammarItemFeedback(
                    questionId = obj.getInt("questionId"),
                    isCorrect = obj.getBoolean("isCorrect"),
                    correctAnswer = obj.getString("correctAnswer"),
                    explanationVi = obj.getString("explanationVi"),
                    formulaVi = obj.getString("formulaVi")
                )
            }
            val correctCount = items.count { it.isCorrect }
            val computedScore = if (quiz.questions.isNotEmpty()) {
                kotlin.math.round((correctCount.toDouble() / quiz.questions.size) * 100.0) / 10.0
            } else 0.0

            GrammarGradingResult(
                scoreOutOf10 = json.optDouble("scoreOutOf10", computedScore).coerceIn(0.0, 10.0),
                correctCount = correctCount,
                totalCount = quiz.questions.size,
                overallFeedbackVi = json.getString("overallFeedbackVi"),
                itemFeedbacks = items
            )
        }
    }

    private suspend fun collectStreamText(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            chunk.text?.let { buffer.append(it) }
        }
        val result = buffer.toString().trim()
        if (result.isBlank()) {
            throw IllegalStateException("Phản hồi AI trống.")
        }
        return result
    }

    private suspend fun <T> runAiRequest(
        operation: String,
        block: suspend () -> T
    ): T {
        val startMs = System.currentTimeMillis()
        return try {
            withTimeout(AI_TIMEOUT_MS) {
                block()
            }.also {
                Log.d(TAG, "$operation completed in ${System.currentTimeMillis() - startMs}ms")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$operation timed out after ${AI_TIMEOUT_MS}ms", e)
            throw IllegalStateException(
                "Yêu cầu AI quá thời gian (60 giây). Vui lòng kiểm tra kết nối mạng trên máy ảo/thiết bị và nhấn Thử lại.",
                e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$operation failed after ${System.currentTimeMillis() - startMs}ms", e)
            throw IllegalStateException(
                "Không thể kết nối Gemini AI: ${e.localizedMessage ?: "Lỗi không xác định"}",
                e
            )
        }
    }
}
