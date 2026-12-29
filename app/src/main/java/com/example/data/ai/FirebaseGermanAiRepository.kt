package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.data.local.LessonJsonCodec
import com.example.data.model.AiAudioResult
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChatMessageItem
import com.example.data.model.Exercise
import com.example.data.model.ExerciseEvaluation
import com.example.data.model.ExerciseType
import com.example.data.model.ExploreSection
import com.example.data.model.LessonContent
import com.example.data.model.LessonExample
import com.example.data.model.QuizGameMode
import com.example.data.model.QuizGameQuestion
import com.example.data.model.ReadingArticle
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.SpeakingMistake
import com.example.data.model.TopicVocabDeck
import com.example.util.NetworkMonitor
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "FirebaseGermanAiRepo"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403|404)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Production implementation of [GermanAiRepository] powered by Firebase AI Logic
 * using the Gemini Developer API backend (GenerativeBackend.googleAI()).
 *
 * Uses parallel split-schema streaming on [GeminiModelConfig.PRIMARY_MODEL]
 * (`gemini-3.5-flash-lite` with MINIMAL thinking) so full lessons generate in seconds.
 */
class FirebaseGermanAiRepository(
    private val context: Context,
    private val tokenTracker: AiTokenTracker? = null
) : GermanAiRepository {

    override val isPlaceholderMode: Boolean = false

    private val aiBackend by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    private val grammarTableSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "headers" to Schema.array(items = Schema.string()),
            "rows" to Schema.array(items = Schema.array(items = Schema.string()))
        )
    )

    private val ruleSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "explanationEn" to Schema.string(description = "Concise explanation in English (2-3 sentences)"),
            "explanationDe" to Schema.string(description = "Simple German explanation (required for B2-C2)", nullable = true),
            "tables" to Schema.array(items = grammarTableSchema),
            "exceptions" to Schema.array(items = Schema.string()),
            "memoryTips" to Schema.array(items = Schema.string())
        ),
        optionalProperties = listOf("explanationDe")
    )

    private val exampleSchema = Schema.obj(
        properties = mapOf(
            "german" to Schema.string(),
            "highlight" to Schema.string(description = "Exact phrase inside 'german' to highlight"),
            "english" to Schema.string(),
            "note" to Schema.string(description = "Brief 1-line note")
        )
    )

    private val mistakeSchema = Schema.obj(
        properties = mapOf(
            "wrong" to Schema.string(),
            "correct" to Schema.string(),
            "explanationEn" to Schema.string(),
            "explanationDe" to Schema.string(nullable = true)
        ),
        optionalProperties = listOf("explanationDe")
    )

    private val vocabSchema = Schema.obj(
        properties = mapOf(
            "german" to Schema.string(),
            "article" to Schema.string(nullable = true),
            "plural" to Schema.string(nullable = true),
            "english" to Schema.string(),
            "partOfSpeech" to Schema.string(),
            "exampleSentence" to Schema.string()
        ),
        optionalProperties = listOf("article", "plural")
    )

    private val exerciseSchema = Schema.obj(
        properties = mapOf(
            "id" to Schema.string(),
            "type" to Schema.enumeration(values = ExerciseType.entries.map { it.name }),
            "prompt" to Schema.string(),
            "options" to Schema.array(items = Schema.string()),
            "scrambledWords" to Schema.array(items = Schema.string()),
            "correctAnswer" to Schema.string(),
            "acceptedAnswers" to Schema.array(items = Schema.string()),
            "explanationEn" to Schema.string(),
            "explanationDe" to Schema.string(nullable = true),
            "hint" to Schema.string(nullable = true)
        ),
        optionalProperties = listOf("explanationDe", "hint", "acceptedAnswers")
    )

    // Split Schema A: core teaching content (fast parallel generation)
    private val coreLessonSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "level" to Schema.enumeration(CefrLevel.entries.map { it.code }),
            "detectedLevel" to Schema.enumeration(CefrLevel.entries.map { it.code }),
            "levelMismatchNote" to Schema.string(nullable = true),
            "summaryEn" to Schema.string(),
            "summaryDe" to Schema.string(nullable = true),
            "rules" to Schema.array(items = ruleSchema),
            "examples" to Schema.array(items = exampleSchema),
            "commonMistakes" to Schema.array(items = mistakeSchema),
            "vocabulary" to Schema.array(items = vocabSchema)
        ),
        optionalProperties = listOf("detectedLevel", "levelMismatchNote", "summaryDe")
    )

    // Split Schema B: 10 validated exercises (generated in parallel with Schema A)
    private val exercisesListSchema = Schema.obj(
        properties = mapOf("exercises" to Schema.array(items = exerciseSchema))
    )

    private val moreExamplesSchema = Schema.obj(
        properties = mapOf("examples" to Schema.array(items = exampleSchema))
    )

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "isCorrect" to Schema.boolean(),
            "feedbackEn" to Schema.string(),
            "feedbackDe" to Schema.string(nullable = true),
            "suggestedVersion" to Schema.string(),
            "acceptedReason" to Schema.string(nullable = true)
        ),
        optionalProperties = listOf("feedbackDe", "acceptedReason")
    )

    private val speakingMistakeSchema = Schema.obj(
        properties = mapOf(
            "heard" to Schema.string(description = "What the learner said or mispronounced"),
            "expected" to Schema.string(description = "Correct German word/phrase/sound"),
            "category" to Schema.string(description = "Short category like Pronunciation, Grammar, Article, Word Order, Ending, Missing Word"),
            "tip" to Schema.string(description = "Actionable 1-sentence coaching tip in the learner's UI language")
        )
    )

    private val speakingEvalSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "Exact German words heard in the audio"),
            "accuracyScore" to Schema.integer(description = "0 to 100 accuracy/pronunciation score"),
            "fluencyLabel" to Schema.string(description = "Short label like Excellent, Clear, Good, Needs practice"),
            "intonationScore" to Schema.integer(description = "0 to 100 score for German intonation, pitch contour, rhythm, and sentence stress"),
            "intonationLabel" to Schema.string(description = "Short intonation label like Natural melody, Good rise/fall, Slightly flat, Needs melody"),
            "intonationFeedback" to Schema.string(description = "1-2 sentences in learner's UI language explaining pitch contour (rising/falling), phrasing pauses, and rhythm"),
            "stressTip" to Schema.string(description = "Short tip highlighting which German words or syllables to stress (using CAPS for stressed syllable, e.g. 'MOR-gen', 'BER-lin')"),
            "summaryFeedback" to Schema.string(description = "Encouraging 1-2 sentence coaching summary in the learner's UI language"),
            "correctedSentence" to Schema.string(description = "Correct natural German sentence"),
            "mistakes" to Schema.array(items = speakingMistakeSchema),
            "isMatch" to Schema.boolean(description = "True if spoken German is accurate and natural")
        )
    )

    private val tutorSystemInstruction = content {
        text(
            "Expert German tutor (CEFR A1-C2). Exact ä/ö/ü/ß, noun capitalization, verified der/die/das. " +
                "Answer directly with zero filler, greetings, or repetition."
        )
    }

    // Lazily created models paired with their valid thinking levels
    private val primaryCoreModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, coreLessonSchema, 8192)
    }
    private val fallbackCoreModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, coreLessonSchema, 8192)
    }

    private val primaryExercisesModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, exercisesListSchema, 8192)
    }
    private val fallbackExercisesModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, exercisesListSchema, 8192)
    }

    private val primaryExamplesModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, moreExamplesSchema, 2048)
    }
    private val fallbackExamplesModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, moreExamplesSchema, 2048)
    }

    private val primaryEvalModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, evaluationSchema, 1024)
    }
    private val fallbackEvalModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, evaluationSchema, 1024)
    }

    private val primaryTextModel by lazy {
        createTextModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL)
    }
    private val fallbackTextModel by lazy {
        createTextModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL)
    }

    private val primarySpeakingModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, speakingEvalSchema, 4096)
    }
    private val fallbackSpeakingModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, speakingEvalSchema, 4096)
    }

    private val exploreHelper by lazy {
        FirebaseExploreAiHelper(
            aiBackend = aiBackend,
            tutorSystemInstruction = tutorSystemInstruction,
            runStreamWithFallback = { primary, fallback, prompt ->
                runStreamWithFallback(primary, fallback, prompt)
            }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private fun createTtsModel(voiceName: String): GenerativeModel = aiBackend.generativeModel(
        modelName = GeminiModelConfig.TTS_MODEL,
        generationConfig = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = SpeechConfig(
                voice = Voice(voiceName),
                languageCode = "de-DE"
            )
        }
    )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = aiBackend.generativeModel(
        modelName = modelName,
        systemInstruction = tutorSystemInstruction,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            temperature = 0.3f
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel
    ): GenerativeModel = aiBackend.generativeModel(
        modelName = modelName,
        systemInstruction = tutorSystemInstruction,
        generationConfig = generationConfig {
            maxOutputTokens = 2048
            temperature = 0.4f
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private fun uiLanguageName(appLanguage: AppLanguage): String = when (appLanguage) {
        AppLanguage.ARABIC -> "Arabic"
        AppLanguage.FRENCH -> "French"
        AppLanguage.ENGLISH -> "English"
    }

    override suspend fun generateLesson(
        level: CefrLevel,
        topic: String,
        notes: String,
        appLanguage: AppLanguage,
        onProgress: (status: String, progress: Float) -> Unit
    ): Result<LessonContent> = executeSafely("generating lesson") {
        ensureOnline()
        val uiLangName = uiLanguageName(appLanguage)
        onProgress(
            when (appLanguage) {
                AppLanguage.ARABIC -> "جاري الاتصال بـ Gemini…"
                AppLanguage.FRENCH -> "Connexion à Gemini…"
                AppLanguage.ENGLISH -> "Connecting to Gemini…"
            },
            0.12f
        )

        val langRule = if (level.usesGermanExplanationsByDefault) {
            "Include simple German in explanationDe/summaryDe AND clear $uiLangName in explanationEn/summaryEn."
        } else {
            "Write ALL explanations, translations, notes, and summaries in clear natural $uiLangName inside the explanationEn/summaryEn/english/note fields. Leave explanationDe/summaryDe null."
        }
        val notesSnippet = if (notes.isNotBlank()) "\nNotes:${notes.trim().take(800)}" else ""

        val corePrompt = """
            German lesson (${level.code}, UI=$uiLangName). Topic: "$topic".$notesSnippet
            Rules: level="${level.code}", set detectedLevel (+ brief levelMismatchNote in $uiLangName if different). $langRule German text strictly in German (accurate ä/ö/ü/ß, genders, plurals).
            Include: 1-2 crisp rules (2-sentence explanation, 1 compact table, 2 exceptions, 2 memory tips); 8 natural short examples (exact highlight, $uiLangName translation in english, 1-line note); 3 commonMistakes (wrong, correct, brief explanationEn in $uiLangName); 6 useful vocab items (german without article, article der/die/das, plural, meaning in $uiLangName, partOfSpeech, German exampleSentence).
        """.trimIndent()

        val exercisePrompt = """
            10 German exercises (${level.code}, UI=$uiLangName). Topic: "$topic".$notesSnippet
            Mix: 3 MULTIPLE_CHOICE, 2 FILL_IN_BLANK, 2 WORD_ORDER, 2 TRANSLATION ($uiLangName->DE), 1 SHORT_WRITING. IDs ex_1..ex_10.
            Rules: MC correctAnswer matches 1 of 3 options. WORD_ORDER scrambledWords = exact shuffled words of correctAnswer. Prompts/explanationEn crisp 1 sentence in $uiLangName. Leave explanationDe/hint null unless B2-C2.
        """.trimIndent()

        val coreDone = AtomicBoolean(false)
        val exercisesDone = AtomicBoolean(false)

        val (coreJson, exercisesJson) = coroutineScope {
            val coreDeferred = async {
                val res = runStreamWithFallback(primaryCoreModel, fallbackCoreModel, corePrompt) {
                    if (!exercisesDone.get()) {
                        onProgress(
                            when (appLanguage) {
                                AppLanguage.ARABIC -> "جاري كتابة القواعد والأمثلة والمفردات…"
                                AppLanguage.FRENCH -> "Rédaction des règles, exemples & vocabulaire…"
                                AppLanguage.ENGLISH -> "Writing rules, examples & vocab…"
                            },
                            0.35f
                        )
                    }
                }
                coreDone.set(true)
                onProgress(
                    when {
                        exercisesDone.get() && appLanguage == AppLanguage.ARABIC -> "جاري التحقق والحفظ…"
                        exercisesDone.get() && appLanguage == AppLanguage.FRENCH -> "Validation & sauvegarde…"
                        exercisesDone.get() -> "Validating & saving…"
                        appLanguage == AppLanguage.ARABIC -> "القواعد جاهزة! جاري إنهاء التمارين…"
                        appLanguage == AppLanguage.FRENCH -> "Règles prêtes ! Finalisation des exercices…"
                        else -> "Rules ready! Finishing exercises…"
                    },
                    if (exercisesDone.get()) 0.88f else 0.65f
                )
                res
            }
            val exDeferred = async {
                val res = runStreamWithFallback(primaryExercisesModel, fallbackExercisesModel, exercisePrompt) {
                    if (!coreDone.get()) {
                        onProgress(
                            when (appLanguage) {
                                AppLanguage.ARABIC -> "جاري إنشاء 10 تمارين…"
                                AppLanguage.FRENCH -> "Création de 10 exercices…"
                                AppLanguage.ENGLISH -> "Generating 10 exercises…"
                            },
                            0.38f
                        )
                    }
                }
                exercisesDone.set(true)
                onProgress(
                    when {
                        coreDone.get() && appLanguage == AppLanguage.ARABIC -> "جاري التحقق والحفظ…"
                        coreDone.get() && appLanguage == AppLanguage.FRENCH -> "Validation & sauvegarde…"
                        coreDone.get() -> "Validating & saving…"
                        appLanguage == AppLanguage.ARABIC -> "التمارين جاهزة! جاري إنهاء القواعد…"
                        appLanguage == AppLanguage.FRENCH -> "Exercices prêts ! Finalisation des règles…"
                        else -> "Exercises ready! Finishing rules…"
                    },
                    if (coreDone.get()) 0.88f else 0.65f
                )
                res
            }
            coreDeferred.await() to exDeferred.await()
        }

        if (coreJson.isBlank() || exercisesJson.isBlank()) {
            throw IllegalStateException("Gemini returned an incomplete response. Please try again.")
        }

        // Merge both fast parallel JSON payloads and validate strictly through LessonJsonCodec
        val merged = JSONObject(coreJson)
        val exercisesArray = JSONObject(exercisesJson).optJSONArray("exercises") ?: JSONArray()
        merged.put("exercises", exercisesArray)

        val validation = LessonJsonCodec.decodeAndValidateLesson(merged.toString())
        if (validation.content.rules.isEmpty() || validation.content.exercises.isEmpty()) {
            val detail = validation.notes.joinToString("; ")
            throw IllegalStateException("Lesson validation failed: $detail. Please tap Build Lesson to retry.")
        }
        onProgress("Done!", 1.0f)
        validation.content.copy(
            isSampleResponse = false,
            validationPassed = validation.isValid,
            validationNotes = validation.notes
        )
    }

    override suspend fun simplifyExplanation(
        lesson: LessonContent,
        appLanguage: AppLanguage
    ): Result<String> = executeSafely("simplifying explanation") {
        ensureOnline()
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = """
            Explain "${lesson.title}" (CEFR ${lesson.level.code}) much more simply in $uiLangName: 3 short bullet points + 2 tiny German examples with $uiLangName translations.
            Context: ${lesson.summaryEn}
        """.trimIndent()
        val text = runStreamWithFallback(primaryTextModel, fallbackTextModel, prompt)
        text.ifBlank { throw IllegalStateException("Gemini returned an empty explanation.") }
    }

    override suspend fun generateMoreExamples(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage
    ): Result<List<LessonExample>> = executeSafely("loading more examples") {
        ensureOnline()
        val uiLangName = uiLanguageName(appLanguage)
        val existing = lesson.examples.take(8).joinToString(" | ") { it.german }
        val prompt = """
            Generate 4 new German example sentences for "${lesson.title}" (${lesson.level.code}).
            Avoid: $existing
            Include exact "highlight", $uiLangName translation in "english", and 1-line note in $uiLangName.
        """.trimIndent()
        val rawJson = runStreamWithFallback(primaryExamplesModel, fallbackExamplesModel, prompt)
        val arr = JSONObject(rawJson).optJSONArray("examples") ?: JSONArray()
        val parsed = mutableListOf<LessonExample>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val german = obj.optString("german").trim()
            if (german.isNotBlank()) {
                parsed.add(
                    LessonExample(
                        german = german,
                        highlight = obj.optString("highlight").trim(),
                        english = obj.optString("english").trim(),
                        note = obj.optString("note").trim()
                    )
                )
            }
        }
        if (parsed.isEmpty()) throw IllegalStateException("No valid examples were returned.")
        parsed
    }

    override suspend fun generateMoreExercises(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage
    ): Result<List<Exercise>> = executeSafely("loading more exercises") {
        ensureOnline()
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = """
            Generate 4 new exercises for "${lesson.title}" (${lesson.level.code}), IDs "extra_${existingCount + 1}"..
            Write prompts and explanationEn in $uiLangName. Keep German sentences/answers in German.
            Mix MULTIPLE_CHOICE, FILL_IN_BLANK, WORD_ORDER, TRANSLATION.
            Ensure correctAnswer matches options (MC) or scrambledWords (WORD_ORDER) and explanationEn.
        """.trimIndent()
        val rawJson = runStreamWithFallback(primaryExercisesModel, fallbackExercisesModel, prompt)
        val wrapped = JSONObject().put("title", lesson.title).put("level", lesson.level.code)
            .put("exercises", JSONObject(rawJson).optJSONArray("exercises") ?: JSONArray())
        val validated = LessonJsonCodec.decodeAndValidateLesson(wrapped.toString()).content.exercises
        if (validated.isEmpty()) {
            throw IllegalStateException("Returned exercises did not pass answer validation. Please try again.")
        }
        validated
    }

    override suspend fun evaluateOpenAnswer(
        level: CefrLevel,
        exercise: Exercise,
        userAnswer: String,
        appLanguage: AppLanguage
    ): Result<ExerciseEvaluation> = executeSafely("evaluating answer") {
        ensureOnline()
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = """
            Evaluate a German learner's answer (${level.code}).
            Type: ${exercise.type.name} | Prompt: ${exercise.prompt}
            Reference: ${exercise.correctAnswer} | Student: "$userAnswer"
            Accept ANY grammatically correct German variation. Write feedbackEn in crisp, kind $uiLangName.
        """.trimIndent()
        val rawJson = runStreamWithFallback(primaryEvalModel, fallbackEvalModel, prompt)
        val obj = JSONObject(rawJson)
        ExerciseEvaluation(
            isCorrect = obj.optBoolean("isCorrect", false),
            feedbackEn = obj.optString("feedbackEn").trim().ifBlank { "Checked against reference answer." },
            feedbackDe = if (obj.has("feedbackDe") && !obj.isNull("feedbackDe")) obj.optString("feedbackDe").trim().ifBlank { null } else null,
            suggestedVersion = obj.optString("suggestedVersion").trim().ifBlank { exercise.correctAnswer },
            acceptedReason = if (obj.has("acceptedReason") && !obj.isNull("acceptedReason")) obj.optString("acceptedReason").trim().ifBlank { null } else null,
            isSampleEvaluation = false
        )
    }

    override suspend fun sendFollowUpMessage(
        lesson: LessonContent,
        history: List<ChatMessageItem>,
        question: String,
        appLanguage: AppLanguage
    ): Result<String> = executeSafely("sending follow-up chat") {
        ensureOnline()
        val uiLangName = uiLanguageName(appLanguage)
        val chatHistory = buildList {
            add(
                content("user") {
                    text("Lesson \"${lesson.title}\" (${lesson.level.code}). Reply in $uiLangName in 2-4 crisp lines (+1-2 short German examples when useful).")
                }
            )
            add(content("model") { text("Ready.") })
            history.takeLast(6).forEach { msg ->
                val compact = if (!msg.isUser && msg.content.length > 420) {
                    msg.content.take(420).trimEnd() + "…"
                } else {
                    msg.content
                }
                add(content(if (msg.isUser) "user" else "model") { text(compact) })
            }
        }
        val reply = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            var lastUsage: com.google.firebase.ai.type.UsageMetadata? = null
            chat.sendMessageStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
                chunk.usageMetadata?.let { lastUsage = it }
            }
            lastUsage?.let {
                tokenTracker?.recordTokens(it.promptTokenCount, it.candidatesTokenCount ?: 0, it.totalTokenCount)
            }
            buffer.toString()
        }
        reply.ifBlank { throw IllegalStateException("Gemini returned an empty reply.") }
    }

    override suspend fun analyzeSpeaking(
        audioBytes: ByteArray,
        mimeType: String,
        targetSentence: String?,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<SpeakingEvaluation> = executeSafely("analyzing speaking") {
        ensureOnline()
        val uiLangName = uiLanguageName(appLanguage)
        val modePrompt = if (!targetSentence.isNullOrBlank()) {
            """
            The learner (CEFR ${level.code}) tried to read aloud this German sentence:
            "$targetSentence"
            Listen carefully to the audio and:
            1. Transcribe exactly what you actually heard in German (do NOT blindly copy the target sentence if words were skipped, mispronounced, or wrong).
            2. Score pronunciation accuracy from 0 to 100.
            3. Score German INTONATION from 0 to 100: evaluate sentence melody (falling pitch at end of statements and W-questions, rising pitch at end of yes/no questions), natural pauses/rhythm, and stressed vs unstressed syllables.
            4. Give actionable intonationFeedback and a crisp stressTip marking stressed syllables in CAPS.
            5. Detect every real mistake: mispronounced sounds (ä, ö, ü, ß, ch, r, sp/st, z/w/v), wrong words, missing/extra words, wrong endings or stress.
            6. Set correctedSentence to the exact target sentence "$targetSentence".
            """.trimIndent()
        } else {
            """
            The learner (CEFR ${level.code}) spoke German freely without a fixed target sentence.
            Listen carefully to the audio and:
            1. Transcribe exactly what they said in German.
            2. Score overall accuracy, grammar, and pronunciation from 0 to 100.
            3. Score German INTONATION from 0 to 100: evaluate sentence melody (falling/rising pitch), pacing, phrasing, and word stress.
            4. Give actionable intonationFeedback and a crisp stressTip marking stressed syllables in CAPS.
            5. Detect grammar, article (der/die/das), conjugation, word order, and pronunciation mistakes (ä, ö, ü, ß, ch, r).
            6. Provide the most natural corrected German sentence in correctedSentence.
            """.trimIndent()
        }
        val prompt = content {
            inlineData(audioBytes, mimeType)
            text(
                "$modePrompt\nWrite fluencyLabel, intonationLabel, intonationFeedback, summaryFeedback, mistake category, and each mistake tip in clear, encouraging $uiLangName. " +
                    "Keep transcript, heard, expected, stressTip German words, and correctedSentence in German."
            )
        }
        val rawJson = runWithFallback(primarySpeakingModel, fallbackSpeakingModel) { model ->
            val buffer = StringBuilder()
            var lastUsage: com.google.firebase.ai.type.UsageMetadata? = null
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
                chunk.usageMetadata?.let { lastUsage = it }
            }
            lastUsage?.let {
                tokenTracker?.recordTokens(it.promptTokenCount, it.candidatesTokenCount ?: 0, it.totalTokenCount)
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty speaking analysis.")
        }
        val obj = JSONObject(rawJson)
        val mistakesArr = obj.optJSONArray("mistakes") ?: JSONArray()
        val mistakes = buildList {
            for (i in 0 until mistakesArr.length()) {
                val m = mistakesArr.optJSONObject(i) ?: continue
                val expected = m.optString("expected").trim()
                val tip = m.optString("tip").trim()
                if (expected.isNotBlank() || tip.isNotBlank()) {
                    add(
                        SpeakingMistake(
                            heard = m.optString("heard").trim(),
                            expected = expected,
                            category = m.optString("category").trim().ifBlank { "Pronunciation" },
                            tip = tip
                        )
                    )
                }
            }
        }
        val accScore = obj.optInt("accuracyScore", 0).coerceIn(0, 100)
        SpeakingEvaluation(
            transcript = obj.optString("transcript").trim(),
            accuracyScore = accScore,
            fluencyLabel = obj.optString("fluencyLabel").trim().ifBlank {
                when (appLanguage) {
                    AppLanguage.ARABIC -> "جيد"
                    AppLanguage.FRENCH -> "Bien"
                    AppLanguage.ENGLISH -> "Good"
                }
            },
            summaryFeedback = obj.optString("summaryFeedback").trim(),
            correctedSentence = obj.optString("correctedSentence").trim().ifBlank { targetSentence.orEmpty() },
            mistakes = mistakes,
            isMatch = obj.optBoolean("isMatch", accScore >= 85),
            intonationScore = obj.optInt("intonationScore", accScore).coerceIn(0, 100),
            intonationLabel = obj.optString("intonationLabel").trim().ifBlank {
                when (appLanguage) {
                    AppLanguage.ARABIC -> "نبرة جيدة"
                    AppLanguage.FRENCH -> "Bonne mélodie"
                    AppLanguage.ENGLISH -> "Good melody"
                }
            },
            intonationFeedback = obj.optString("intonationFeedback").trim(),
            stressTip = obj.optString("stressTip").trim()
        )
    }

    override suspend fun readSentenceWithAi(
        text: String,
        voiceName: String,
        slow: Boolean,
        appLanguage: AppLanguage
    ): Result<AiAudioResult> = executeSafely("reading sentence with AI") {
        ensureOnline()
        val clean = text.trim()
        if (clean.isEmpty()) {
            throw IllegalArgumentException(
                when (appLanguage) {
                    AppLanguage.ARABIC -> "اكتب جملة ألمانية أولاً."
                    AppLanguage.FRENCH -> "Saisissez d'abord une phrase allemande."
                    AppLanguage.ENGLISH -> "Enter a German sentence first."
                }
            )
        }
        val styleInstruction = if (slow) {
            "Read the following German sentence slowly, clearly, and distinctly for a German language learner. Pronounce every syllable and umlaut carefully:\n"
        } else {
            "Read the following German sentence aloud in a natural, clear standard German voice (Hochdeutsch):\n"
        }
        val ttsModel = createTtsModel(voiceName)
        val response = withTimeout(GeminiModelConfig.TTS_TIMEOUT_MS) {
            ttsModel.generateContent("$styleInstruction$clean")
        }
        val audioPart = response.candidates.firstOrNull()?.content?.parts
            ?.firstOrNull { it is InlineDataPart } as? InlineDataPart
            ?: throw IllegalStateException(
                when (appLanguage) {
                    AppLanguage.ARABIC -> "لم يُرجع Gemini صوتاً لهذه الجملة."
                    AppLanguage.FRENCH -> "Gemini n'a pas renvoyé d'audio pour cette phrase."
                    AppLanguage.ENGLISH -> "Gemini did not return audio for this sentence."
                }
            )
        AiAudioResult(
            bytes = audioPart.inlineData,
            mimeType = audioPart.mimeType
        )
    }

    override suspend fun generateReadingArticle(
        section: ExploreSection,
        level: CefrLevel,
        customTopic: String,
        appLanguage: AppLanguage
    ): Result<ReadingArticle> = executeSafely("generating ${section.name.lowercase()} article") {
        ensureOnline()
        exploreHelper.generateReadingArticle(section, level, customTopic, appLanguage)
    }

    override suspend fun generateQuizGame(
        mode: QuizGameMode,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<List<QuizGameQuestion>> = executeSafely("generating quiz game") {
        ensureOnline()
        exploreHelper.generateQuizGame(mode, level, appLanguage)
    }

    override suspend fun generateTopicVocabulary(
        topic: String,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<TopicVocabDeck> = executeSafely("generating topic vocabulary") {
        ensureOnline()
        exploreHelper.generateTopicVocabulary(topic, level, appLanguage)
    }

    override suspend fun translateOriginalText(
        germanText: String,
        appLanguage: AppLanguage
    ): Result<String> = executeSafely("translating news article") {
        ensureOnline()
        exploreHelper.translateOriginalText(germanText, appLanguage)
    }

    override suspend fun lookupGermanWord(
        word: String,
        contextSentence: String,
        appLanguage: AppLanguage
    ): Result<com.example.data.model.VocabItem> = executeSafely("looking up word") {
        ensureOnline()
        exploreHelper.lookupGermanWord(word, contextSentence, appLanguage)
    }

    private suspend fun runStreamWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
        onFirstChunk: () -> Unit = {}
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        var sawFirst = false
        var lastUsage: com.google.firebase.ai.type.UsageMetadata? = null
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                if (!sawFirst) {
                    sawFirst = true
                    onFirstChunk()
                }
                buffer.append(delta)
            }
            chunk.usageMetadata?.let { lastUsage = it }
        }
        lastUsage?.let {
            tokenTracker?.recordTokens(it.promptTokenCount, it.candidatesTokenCount ?: 0, it.totalTokenCount)
        }
        buffer.toString()
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(GeminiModelConfig.PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model (${GeminiModelConfig.PRIMARY_MODEL}) timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to ${GeminiModelConfig.FALLBACK_MODEL}", e)
        }
        return withTimeout(GeminiModelConfig.FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun ensureOnline() {
        if (!NetworkMonitor.isOnline(context)) {
            throw IOException("NO_INTERNET")
        }
    }

    private suspend fun <T> executeSafely(action: String, block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timeout while $action", e)
            Result.failure(Exception("Request timed out while $action. Check your connection and try again."))
        } catch (e: Exception) {
            Log.e(TAG, "Error while $action", e)
            Result.failure(Exception(mapFriendlyError(e)))
        }
    }

    private fun mapFriendlyError(e: Exception): String {
        val raw = e.message.orEmpty()
        val lower = raw.lowercase()
        val className = e.javaClass.simpleName
        return when {
            raw == "NO_INTERNET" || e is UnknownHostException || e is ConnectException ||
                "unable to resolve host" in lower || "network" in lower && "unreachable" in lower ->
                "No internet connection. Please connect to the internet to use Gemini. Your saved lessons remain readable offline."

            className == "ResponseStoppedException" || "max_tokens" in lower || "max tokens" in lower ->
                "The AI response was cut off before finishing. Please try again."

            "app check" in lower || "403" in lower && ("attest" in lower || "forbidden" in lower || "permission" in lower) ->
                "Firebase App Check rejected this request (HTTP 403). Make sure your App Check debug token is registered and restart the app."

            e is QuotaExceededException || "429" in lower || "quota" in lower || "resource_exhausted" in lower || "rate limit" in lower ->
                "Gemini quota exceeded or rate limit reached. Please wait a minute and try again."

            "404" in lower || "not found" in lower && "model" in lower || "model_not_found" in lower ->
                "Configured Gemini model (${GeminiModelConfig.PRIMARY_MODEL}) was not found. Check GeminiModelConfig.kt and your Firebase AI Logic setup."

            "400" in lower || "401" in lower || "invalid_argument" in lower ->
                "Gemini request configuration error ($raw). Please try again."

            e is RequestTimeoutException || e is SocketTimeoutException || "timeout" in lower || "deadline exceeded" in lower ->
                "The request timed out. Please try again on a stronger connection."

            else -> raw.ifBlank { "Something went wrong calling Gemini. Please try again." }
        }
    }
}
