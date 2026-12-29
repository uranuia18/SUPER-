package com.example.data.ai

import android.content.Context
import com.example.data.local.LessonJsonCodec
import com.example.data.model.AiAudioResult
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChatMessageItem
import com.example.data.model.Exercise
import com.example.data.model.ExerciseEvaluation
import com.example.data.model.ExploreSection
import com.example.data.model.LessonContent
import com.example.data.model.LessonExample
import com.example.data.model.QuizGameMode
import com.example.data.model.QuizGameQuestion
import com.example.data.model.ReadingArticle
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.SpeakingMistake
import com.example.data.model.TopicVocabDeck
import com.example.data.model.VocabItem
import com.example.util.NetworkMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/**
 * [GermanAiRepository] implementation backed by a friend's own Gemini API key
 * stored encrypted on-device in [PersonalGeminiKeyStore].
 */
class PersonalGeminiAiRepository(
    private val context: Context,
    private val keyStore: PersonalGeminiKeyStore,
    tokenTracker: AiTokenTracker? = null
) : GermanAiRepository {

    override val isPlaceholderMode: Boolean = false

    private val client = PersonalGeminiClient(tokenTracker = tokenTracker)

    private val tutorSystemInstruction =
        "Expert German tutor (CEFR A1-C2). Exact ä/ö/ü/ß, noun capitalization, verified der/die/das. " +
            "Answer directly with zero filler, greetings, or repetition."

    private val exploreHelper = PersonalExploreAiHelper(
        client = client,
        systemInstruction = tutorSystemInstruction,
        keyStore = keyStore
    )

    suspend fun validateKey(
        rawKey: String,
        appLanguage: AppLanguage
    ): Result<String> {
        if (!NetworkMonitor.isOnline(context)) {
            return Result.failure(
                IOException(
                    when (appLanguage) {
                        AppLanguage.ARABIC -> "لا يوجد اتصال بالإنترنت للتحقق من المفتاح."
                        AppLanguage.FRENCH -> "Aucune connexion Internet pour vérifier la clé."
                        AppLanguage.ENGLISH -> "No internet connection to verify your key."
                    }
                )
            )
        }
        return client.validateKey(rawKey, appLanguage)
    }

    override suspend fun generateLesson(
        level: CefrLevel,
        topic: String,
        notes: String,
        appLanguage: AppLanguage,
        onProgress: (status: String, progress: Float) -> Unit
    ): Result<LessonContent> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
        val uiLangName = uiLanguageName(appLanguage)
        onProgress(
            when (appLanguage) {
                AppLanguage.ARABIC -> "جاري الاتصال بمفتاح Gemini الخاص بك…"
                AppLanguage.FRENCH -> "Connexion avec votre clé Gemini…"
                AppLanguage.ENGLISH -> "Connecting with your Gemini key…"
            },
            0.14f
        )

        val langRule = if (level.usesGermanExplanationsByDefault) {
            "Include simple German in explanationDe/summaryDe AND clear $uiLangName in explanationEn/summaryEn."
        } else {
            "Write ALL explanations, translations, notes, and summaries in clear natural $uiLangName inside explanationEn/summaryEn/english/note. Leave explanationDe/summaryDe null."
        }
        val notesSnippet = if (notes.isNotBlank()) "\nNotes:${notes.trim().take(800)}" else ""

        val corePrompt = """
            Build the teaching part of a German lesson for CEFR ${level.code} (${level.label}).
            Student's UI/native language: $uiLangName.
            Topic: "$topic".$notesSnippet
            - Set level="${level.code}", detectedLevel (CEFR A1-C2), brief levelMismatchNote in $uiLangName if different (else null).
            - $langRule
            - Keep ALL German sentences, highlights, articles (der/die/das), plurals, and tables strictly in German with accurate ä, ö, ü, ß.
            Return a single JSON object with these exact keys:
            {
              "title": "lesson title",
              "level": "${level.code}",
              "detectedLevel": "${level.code}",
              "levelMismatchNote": null,
              "summaryEn": "concise summary in $uiLangName",
              "summaryDe": null,
              "rules": [
                {
                  "title": "rule title",
                  "explanationEn": "2-3 sentence explanation in $uiLangName",
                  "explanationDe": null,
                  "tables": [{"title":"...","headers":["..."],"rows":[["..."]]}],
                  "exceptions": ["exception in $uiLangName"],
                  "memoryTips": ["tip in $uiLangName"]
                }
              ],
              "examples": [
                {"german":"...","highlight":"exact substring","english":"translation in $uiLangName","note":"1-line note in $uiLangName"}
              ],
              "commonMistakes": [
                {"wrong":"wrong German","correct":"correct German","explanationEn":"brief note in $uiLangName","explanationDe":null}
              ],
              "vocabulary": [
                {"german":"word without article","article":"der|die|das|null","plural":"die ...|null","english":"meaning in $uiLangName","partOfSpeech":"noun/verb/adj","exampleSentence":"German example"}
              ]
            }
            Include 1-2 rules, exactly 8 examples, 3 commonMistakes, and 6 vocabulary items.
        """.trimIndent()

        val exercisePrompt = """
            Create exactly 10 concise German practice exercises for CEFR ${level.code}, topic: "$topic".$notesSnippet
            Student's language for prompts and explanations: $uiLangName.
            Mix: 3 MULTIPLE_CHOICE, 2 FILL_IN_BLANK, 2 WORD_ORDER, 2 TRANSLATION (from $uiLangName to German), 1 SHORT_WRITING.
            Strict rules:
            - MULTIPLE_CHOICE: "correctAnswer" must exactly match one string in "options" (3 options).
            - WORD_ORDER: "scrambledWords" must contain the exact shuffled words of "correctAnswer".
            - Write prompts and explanationEn in concise $uiLangName (1 sentence), matching correctAnswer (German).
            Return JSON:
            {
              "exercises": [
                {
                  "id": "ex_1",
                  "type": "MULTIPLE_CHOICE | FILL_IN_BLANK | WORD_ORDER | TRANSLATION | SHORT_WRITING",
                  "prompt": "...",
                  "options": [],
                  "scrambledWords": [],
                  "correctAnswer": "...",
                  "acceptedAnswers": [],
                  "explanationEn": "...",
                  "explanationDe": null,
                  "hint": null
                }
              ]
            }
        """.trimIndent()

        val (coreJson, exercisesJson) = coroutineScope {
            val coreDeferred = async {
                client.generateJson(
                    apiKey = apiKey,
                    preferredModel = keyStore.getPreferredModel(),
                    systemInstruction = tutorSystemInstruction,
                    prompt = corePrompt,
                    maxOutputTokens = 8192,
                    appLanguage = appLanguage,
                    onModelSelected = { keyStore.updatePreferredModel(it) }
                ).also {
                    onProgress(
                        when (appLanguage) {
                            AppLanguage.ARABIC -> "القواعد جاهزة! جاري إنهاء التمارين…"
                            AppLanguage.FRENCH -> "Règles prêtes ! Finalisation des exercices…"
                            AppLanguage.ENGLISH -> "Rules ready! Finishing exercises…"
                        },
                        0.66f
                    )
                }
            }
            val exDeferred = async {
                client.generateJson(
                    apiKey = apiKey,
                    preferredModel = keyStore.getPreferredModel(),
                    systemInstruction = tutorSystemInstruction,
                    prompt = exercisePrompt,
                    maxOutputTokens = 8192,
                    appLanguage = appLanguage,
                    onModelSelected = { keyStore.updatePreferredModel(it) }
                )
            }
            coreDeferred.await() to exDeferred.await()
        }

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
    ): Result<String> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = """
            Explain "${lesson.title}" (CEFR ${lesson.level.code}) much more simply in $uiLangName: 3 short bullet points + 2 tiny German examples with $uiLangName translations.
            Context: ${lesson.summaryEn}
        """.trimIndent()
        val text = client.generateText(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = tutorSystemInstruction,
            prompt = prompt,
            maxOutputTokens = 2048,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
        text.ifBlank { throw IllegalStateException("Gemini returned an empty explanation.") }
    }

    override suspend fun generateMoreExamples(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage
    ): Result<List<LessonExample>> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
        val uiLangName = uiLanguageName(appLanguage)
        val existing = lesson.examples.take(8).joinToString(" | ") { it.german }
        val prompt = """
            Generate 4 new German example sentences for "${lesson.title}" (${lesson.level.code}).
            Avoid: $existing
            Return JSON: {"examples":[{"german":"...","highlight":"exact phrase in german","english":"$uiLangName translation","note":"1-line note in $uiLangName"}]}
        """.trimIndent()
        val rawJson = client.generateJson(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = tutorSystemInstruction,
            prompt = prompt,
            maxOutputTokens = 4096,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
        val arr = JSONObject(rawJson).optJSONArray("examples") ?: JSONArray()
        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val german = obj.optString("german").trim()
                if (german.isNotBlank()) {
                    add(
                        LessonExample(
                            german = german,
                            highlight = obj.optString("highlight").trim(),
                            english = obj.optString("english").trim(),
                            note = obj.optString("note").trim()
                        )
                    )
                }
            }
        }
        if (parsed.isEmpty()) throw IllegalStateException("No valid examples were returned.")
        parsed
    }

    override suspend fun generateMoreExercises(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage
    ): Result<List<Exercise>> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = """
            Generate 4 new exercises for "${lesson.title}" (${lesson.level.code}), IDs "extra_${existingCount + 1}"..
            Write prompts and explanationEn in $uiLangName. Keep German sentences/answers in German.
            Mix MULTIPLE_CHOICE, FILL_IN_BLANK, WORD_ORDER, TRANSLATION.
            Ensure correctAnswer matches options (MC) or scrambledWords (WORD_ORDER).
            Return JSON: {"exercises":[{"id":"...","type":"...","prompt":"...","options":[],"scrambledWords":[],"correctAnswer":"...","acceptedAnswers":[],"explanationEn":"...","explanationDe":null,"hint":null}]}
        """.trimIndent()
        val rawJson = client.generateJson(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = tutorSystemInstruction,
            prompt = prompt,
            maxOutputTokens = 4096,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
        val wrapped = JSONObject()
            .put("title", lesson.title)
            .put("level", lesson.level.code)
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
    ): Result<ExerciseEvaluation> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = """
            Evaluate a German learner's answer (${level.code}).
            Type: ${exercise.type.name} | Prompt: ${exercise.prompt}
            Reference: ${exercise.correctAnswer} | Student: "$userAnswer"
            Accept ANY grammatically correct German variation.
            Return JSON: {"isCorrect":true/false,"feedbackEn":"crisp kind feedback in $uiLangName","feedbackDe":null,"suggestedVersion":"German","acceptedReason":null}
        """.trimIndent()
        val rawJson = client.generateJson(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = tutorSystemInstruction,
            prompt = prompt,
            maxOutputTokens = 2048,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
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
    ): Result<String> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
        val uiLangName = uiLanguageName(appLanguage)
        val contents = JSONArray().apply {
            put(PersonalGeminiClient.textContent("user", "Lesson \"${lesson.title}\" (${lesson.level.code}). Reply in $uiLangName in 2-4 crisp lines (+1-2 short German examples when useful)."))
            put(PersonalGeminiClient.textContent("model", "Ready."))
            history.takeLast(6).forEach { msg ->
                val compact = if (!msg.isUser && msg.content.length > 420) {
                    msg.content.take(420).trimEnd() + "…"
                } else {
                    msg.content
                }
                put(PersonalGeminiClient.textContent(if (msg.isUser) "user" else "model", compact))
            }
            put(PersonalGeminiClient.textContent("user", question))
        }
        val reply = client.generateChat(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = tutorSystemInstruction,
            contents = contents,
            maxOutputTokens = 2048,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
        reply.ifBlank { throw IllegalStateException("Gemini returned an empty reply.") }
    }

    override suspend fun analyzeSpeaking(
        audioBytes: ByteArray,
        mimeType: String,
        targetSentence: String?,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<SpeakingEvaluation> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
        val uiLangName = uiLanguageName(appLanguage)
        val instruction = if (!targetSentence.isNullOrBlank()) {
            "The learner (CEFR ${level.code}) read aloud: \"$targetSentence\". Transcribe what you actually heard in German, score pronunciation and German intonation (0-100), detect real mistakes, and set correctedSentence to \"$targetSentence\"."
        } else {
            "The learner (CEFR ${level.code}) spoke German freely. Transcribe exactly what they said in German, score overall accuracy and German intonation (0-100), detect grammar/article/pronunciation mistakes, and give the natural corrected German sentence."
        }
        val prompt = """
            $instruction
            Write labels, feedback, mistake category, and tips in clear, encouraging $uiLangName.
            Keep transcript, heard, expected, stressTip German words (CAPS for stressed syllable), and correctedSentence in German.
            Return JSON:
            {
              "transcript": "...",
              "accuracyScore": 0,
              "fluencyLabel": "...",
              "intonationScore": 0,
              "intonationLabel": "...",
              "intonationFeedback": "...",
              "stressTip": "...",
              "summaryFeedback": "...",
              "correctedSentence": "...",
              "mistakes": [{"heard":"...","expected":"...","category":"...","tip":"..."}],
              "isMatch": true
            }
        """.trimIndent()
        val rawJson = client.generateWithInlineAudio(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = tutorSystemInstruction,
            audioBytes = audioBytes,
            mimeType = mimeType,
            prompt = prompt,
            maxOutputTokens = 4096,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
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
            fluencyLabel = obj.optString("fluencyLabel").trim().ifBlank { "Good" },
            summaryFeedback = obj.optString("summaryFeedback").trim(),
            correctedSentence = obj.optString("correctedSentence").trim().ifBlank { targetSentence.orEmpty() },
            mistakes = mistakes,
            isMatch = obj.optBoolean("isMatch", accScore >= 85),
            intonationScore = obj.optInt("intonationScore", accScore).coerceIn(0, 100),
            intonationLabel = obj.optString("intonationLabel").trim().ifBlank { "Good melody" },
            intonationFeedback = obj.optString("intonationFeedback").trim(),
            stressTip = obj.optString("stressTip").trim()
        )
    }

    override suspend fun readSentenceWithAi(
        text: String,
        voiceName: String,
        slow: Boolean,
        appLanguage: AppLanguage
    ): Result<AiAudioResult> = executeSafely(appLanguage) {
        val apiKey = requireKey(appLanguage)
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
        client.generateTtsAudio(apiKey, clean, voiceName, slow, appLanguage)
    }

    override suspend fun generateReadingArticle(
        section: ExploreSection,
        level: CefrLevel,
        customTopic: String,
        appLanguage: AppLanguage
    ): Result<ReadingArticle> = executeSafely(appLanguage) {
        exploreHelper.generateReadingArticle(requireKey(appLanguage), section, level, customTopic, appLanguage)
    }

    override suspend fun generateQuizGame(
        mode: QuizGameMode,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<List<QuizGameQuestion>> = executeSafely(appLanguage) {
        exploreHelper.generateQuizGame(requireKey(appLanguage), mode, level, appLanguage)
    }

    override suspend fun generateTopicVocabulary(
        topic: String,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<TopicVocabDeck> = executeSafely(appLanguage) {
        exploreHelper.generateTopicVocabulary(requireKey(appLanguage), topic, level, appLanguage)
    }

    override suspend fun translateOriginalText(
        germanText: String,
        appLanguage: AppLanguage
    ): Result<String> = executeSafely(appLanguage) {
        exploreHelper.translateOriginalText(requireKey(appLanguage), germanText, appLanguage)
    }

    override suspend fun lookupGermanWord(
        word: String,
        contextSentence: String,
        appLanguage: AppLanguage
    ): Result<VocabItem> = executeSafely(appLanguage) {
        exploreHelper.lookupGermanWord(requireKey(appLanguage), word, contextSentence, appLanguage)
    }

    private fun uiLanguageName(appLanguage: AppLanguage): String = when (appLanguage) {
        AppLanguage.ARABIC -> "Arabic"
        AppLanguage.FRENCH -> "French"
        AppLanguage.ENGLISH -> "English"
    }

    private fun requireKey(appLanguage: AppLanguage): String {
        if (!NetworkMonitor.isOnline(context)) {
            throw IOException(
                when (appLanguage) {
                    AppLanguage.ARABIC -> "لا يوجد اتصال بالإنترنت. اتصل بالإنترنت لاستخدام مفتاح Gemini."
                    AppLanguage.FRENCH -> "Pas de connexion Internet. Connectez-vous pour utiliser votre clé Gemini."
                    AppLanguage.ENGLISH -> "No internet connection. Please connect to use your Gemini key."
                }
            )
        }
        return keyStore.getKey() ?: throw IllegalStateException(
            when (appLanguage) {
                AppLanguage.ARABIC -> "لم يتم العثور على مفتاح Gemini شخصي محفوظ."
                AppLanguage.FRENCH -> "Aucune clé Gemini personnelle enregistrée."
                AppLanguage.ENGLISH -> "No saved personal Gemini key was found."
            }
        )
    }

    private suspend fun <T> executeSafely(
        appLanguage: AppLanguage,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val msg = e.message.orEmpty().ifBlank {
            when (appLanguage) {
                AppLanguage.ARABIC -> "حدث خطأ أثناء الاتصال بمفتاح Gemini الشخصي."
                AppLanguage.FRENCH -> "Erreur lors de l'appel avec votre clé Gemini."
                AppLanguage.ENGLISH -> "Something went wrong calling Gemini with your personal key."
            }
        }
        Result.failure(Exception(msg))
    }
}
