package com.example.data.ai

import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ExploreSection
import com.example.data.model.QuizGameMode
import com.example.data.model.QuizGameQuestion
import com.example.data.model.ReadingArticle
import com.example.data.model.ReadingQuestion
import com.example.data.model.TopicVocabDeck
import com.example.data.model.VocabItem
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import org.json.JSONArray
import org.json.JSONObject

/**
 * Modular AI helper for Explore Studio features:
 * - Reading Texts (CEFR-adapted German passages)
 * - General Culture (German traditions, etiquette, food, holidays, cities)
 * - On-demand faithful translation for original German news (never simplified)
 * - Quiz Games (Article Rush, Meaning Match, Trivia & Gap)
 * - Topic Vocabulary Decks (School Things, Market, Home, custom topics)
 */
internal class FirebaseExploreAiHelper(
    private val aiBackend: FirebaseAI,
    private val tutorSystemInstruction: Content,
    private val runStreamWithFallback: suspend (GenerativeModel, GenerativeModel, String) -> String
) {

    private val vocabSchema = Schema.obj(
        properties = mapOf(
            "german" to Schema.string(),
            "article" to Schema.string(nullable = true),
            "plural" to Schema.string(nullable = true),
            "english" to Schema.string(description = "Meaning in the learner's UI language (English or Arabic)"),
            "partOfSpeech" to Schema.string(),
            "exampleSentence" to Schema.string()
        ),
        optionalProperties = listOf("article", "plural")
    )

    private val readingQuestionSchema = Schema.obj(
        properties = mapOf(
            "id" to Schema.string(),
            "question" to Schema.string(),
            "options" to Schema.array(items = Schema.string()),
            "correctIndex" to Schema.integer(),
            "explanation" to Schema.string()
        )
    )

    private val readingArticleSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "German headline or title"),
            "category" to Schema.string(),
            "dateLabel" to Schema.string(nullable = true),
            "germanText" to Schema.string(description = "Well-formatted German passage separated into paragraphs with \\n\\n"),
            "translation" to Schema.string(description = "Accurate translation of the full passage in the learner's UI language"),
            "keyVocab" to Schema.array(items = vocabSchema),
            "questions" to Schema.array(items = readingQuestionSchema),
            "sourceNote" to Schema.string(nullable = true)
        ),
        optionalProperties = listOf("dateLabel", "sourceNote")
    )

    private val quizQuestionSchema = Schema.obj(
        properties = mapOf(
            "id" to Schema.string(),
            "prompt" to Schema.string(),
            "germanWord" to Schema.string(),
            "options" to Schema.array(items = Schema.string()),
            "correctIndex" to Schema.integer(),
            "explanation" to Schema.string()
        )
    )

    private val quizGameSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(items = quizQuestionSchema)
        )
    )

    private val topicDeckSchema = Schema.obj(
        properties = mapOf(
            "topicTitle" to Schema.string(),
            "items" to Schema.array(items = vocabSchema)
        )
    )

    private val primaryArticleModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, readingArticleSchema, 4096)
    }
    private val fallbackArticleModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, readingArticleSchema, 4096)
    }

    private val primaryQuizModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, quizGameSchema, 3072)
    }
    private val fallbackQuizModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, quizGameSchema, 3072)
    }

    private val primaryTopicModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, topicDeckSchema, 3072)
    }
    private val fallbackTopicModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, topicDeckSchema, 3072)
    }

    private val primaryTranslateModel by lazy {
        aiBackend.generativeModel(
            modelName = GeminiModelConfig.PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = GeminiModelConfig.PRIMARY_THINKING_LEVEL }
            }
        )
    }
    private val fallbackTranslateModel by lazy {
        aiBackend.generativeModel(
            modelName = GeminiModelConfig.FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = GeminiModelConfig.FALLBACK_THINKING_LEVEL }
            }
        )
    }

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
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryLookupModel by lazy {
        createJsonModel(GeminiModelConfig.PRIMARY_MODEL, GeminiModelConfig.PRIMARY_THINKING_LEVEL, vocabSchema, 512)
    }
    private val fallbackLookupModel by lazy {
        createJsonModel(GeminiModelConfig.FALLBACK_MODEL, GeminiModelConfig.FALLBACK_THINKING_LEVEL, vocabSchema, 512)
    }

    suspend fun translateOriginalText(
        germanText: String,
        appLanguage: AppLanguage
    ): String {
        val uiLangName = if (appLanguage == AppLanguage.ARABIC) "Arabic" else "English"
        val prompt = "Translate the following original German news text faithfully into natural $uiLangName. Return ONLY the translation:\n\n$germanText"
        val translated = runStreamWithFallback(primaryTranslateModel, fallbackTranslateModel, prompt).trim()
        if (translated.isBlank()) throw IllegalStateException("Empty translation returned.")
        return translated
    }

    suspend fun lookupGermanWord(
        word: String,
        contextSentence: String,
        appLanguage: AppLanguage
    ): VocabItem {
        val uiLangName = if (appLanguage == AppLanguage.ARABIC) "Arabic" else "English"
        val prompt = """
            Look up the German word "$word" appearing in this context:
            "$contextSentence"
            Return JSON matching the schema:
            - "german": clean dictionary base form (singular capitalized noun, infinitive verb, or base adjective; NO article inside "german").
            - "article": "der", "die", or "das" if noun, otherwise null.
            - "plural": "die ..." if countable noun, otherwise null.
            - "english": accurate, concise meaning in $uiLangName fitting the context.
            - "partOfSpeech": short label (noun, verb, adj, adv, etc.) in $uiLangName.
            - "exampleSentence": 1 short, clear German example sentence using this word.
        """.trimIndent()
        val raw = runStreamWithFallback(primaryLookupModel, fallbackLookupModel, prompt)
        val obj = JSONObject(raw)
        val german = obj.optString("german").trim().ifBlank { word.trim() }
        val english = obj.optString("english").trim()
        if (english.isBlank()) throw IllegalStateException("No definition returned for \"$word\".")
        return VocabItem(
            german = german,
            article = obj.optNullableString("article"),
            plural = obj.optNullableString("plural"),
            english = english,
            partOfSpeech = obj.optString("partOfSpeech").trim().ifBlank { "word" },
            exampleSentence = obj.optString("exampleSentence").trim()
        )
    }

    suspend fun generateReadingArticle(
        section: ExploreSection,
        level: CefrLevel,
        customTopic: String,
        appLanguage: AppLanguage
    ): ReadingArticle {
        val uiLangName = if (appLanguage == AppLanguage.ARABIC) "Arabic" else "English"
        val targetLength = when (level) {
            CefrLevel.A1 -> "80–110 words in short simple sentences"
            CefrLevel.A2 -> "110–140 words with everyday past/present tenses"
            CefrLevel.B1 -> "140–175 words with connectors (weil, obwohl, dass)"
            CefrLevel.B2 -> "170–210 words with varied natural phrasing"
            CefrLevel.C1 -> "190–240 words with idiomatic advanced style"
            CefrLevel.C2 -> "210–260 words with nuanced journalistic/literary style"
        }

        val prompt = when (section) {
            ExploreSection.CULTURE -> {
                val chosen = customTopic.ifBlank { "German everyday culture, traditions, etiquette and bakery life" }
                """
                Write a fascinating German General Culture reading article tailored to CEFR ${level.code} (${level.label}).
                Topic: "$chosen".
                Requirements:
                - title: engaging German title.
                - category: short cultural label in $uiLangName (e.g., Culture / ثقافة).
                - dateLabel: null.
                - sourceNote: null.
                - germanText: $targetLength covering interesting, accurate facts about Germany / DACH culture in 2–3 paragraphs separated by \n\n. Accurate ä, ö, ü, ß.
                - translation: natural full translation in $uiLangName.
                - keyVocab: 6 useful German cultural terms from the text (article der/die/das and plural for nouns, meaning in $uiLangName inside "english", partOfSpeech, German exampleSentence).
                - questions: 4 comprehension multiple-choice questions (question in $uiLangName, 3 options, correctIndex 0..2, concise explanation in $uiLangName).
                """.trimIndent()
            }

            else -> {
                val chosen = customTopic.ifBlank { "An interesting everyday situation or short story in Germany" }
                """
                Write an engaging German Reading Text tailored to CEFR ${level.code} (${level.label}).
                Topic/Theme: "$chosen".
                Requirements:
                - title: natural German title.
                - category: short theme label in $uiLangName.
                - dateLabel: null.
                - sourceNote: null.
                - germanText: $targetLength in 2–3 readable paragraphs separated by \n\n (or clear dialogue lines if requested). Accurate ä, ö, ü, ß.
                - translation: accurate full translation in natural $uiLangName.
                - keyVocab: 6 useful German words from the passage (article der/die/das and plural for nouns, meaning in $uiLangName inside "english", partOfSpeech, German exampleSentence).
                - questions: 4 comprehension multiple-choice questions (question in $uiLangName, 3 options, correctIndex 0..2, concise explanation in $uiLangName).
                """.trimIndent()
            }
        }

        val rawJson = runStreamWithFallback(primaryArticleModel, fallbackArticleModel, prompt)
        return parseReadingArticle(rawJson, level)
    }

    suspend fun generateQuizGame(
        mode: QuizGameMode,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): List<QuizGameQuestion> {
        val uiLangName = if (appLanguage == AppLanguage.ARABIC) "Arabic" else "English"
        val prompt = when (mode) {
            QuizGameMode.ARTICLE_RUSH -> """
                Create exactly 8 German Article Rush quiz questions for CEFR ${level.code}.
                Rules:
                - Pick 8 varied, useful German singular nouns appropriate for ${level.code} (no duplicates, capitalize nouns).
                - For each item:
                  - "id": "q_1".."q_8"
                  - "germanWord": noun WITHOUT its article (e.g. "Tisch", "Zeit", "Mädchen")
                  - "prompt": short $uiLangName hint showing the meaning (e.g. "table" or "طاولة")
                  - "options": EXACTLY ["der", "die", "das"]
                  - "correctIndex": 0 for der, 1 for die, 2 for das (DOUBLE-CHECK grammatical gender!)
                  - "explanation": 1-sentence tip in $uiLangName giving the full phrase (e.g. "der Tisch — masculine").
            """.trimIndent()

            QuizGameMode.MEANING_MATCH -> """
                Create exactly 8 German Meaning Match quiz questions for CEFR ${level.code}.
                Rules:
                - Pick 8 useful German words or short phrases (nouns include article der/die/das) for ${level.code}.
                - "id": "q_1".."q_8"
                - "germanWord": the German word/phrase (with article if noun).
                - "prompt": concise question in $uiLangName asking for its meaning.
                - "options": 4 plausible meanings in $uiLangName (ONLY 1 correct).
                - "correctIndex": 0..3 matching the exact right option.
                - "explanation": 1-sentence example sentence in German with brief $uiLangName note.
            """.trimIndent()

            QuizGameMode.TRIVIA_GAP -> """
                Create exactly 8 quick German Trivia & Fill-the-Gap quiz questions for CEFR ${level.code}.
                Mix grammar gaps (___), prepositions, verb conjugations, and fun Germany facts.
                - "id": "q_1".."q_8"
                - "germanWord": the German sentence with ___ or key German phrase.
                - "prompt": concise question in $uiLangName.
                - "options": 4 choices (ONLY 1 correct).
                - "correctIndex": 0..3 matching the exact right option.
                - "explanation": crisp 1-sentence explanation in $uiLangName.
            """.trimIndent()
        }

        val rawJson = runStreamWithFallback(primaryQuizModel, fallbackQuizModel, prompt)
        val arr = JSONObject(rawJson).optJSONArray("questions") ?: JSONArray()
        val parsed = mutableListOf<QuizGameQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val germanWord = obj.optString("germanWord").trim()
            val promptText = obj.optString("prompt").trim()
            val options = if (mode == QuizGameMode.ARTICLE_RUSH) {
                listOf("der", "die", "das")
            } else {
                obj.optJSONArray("options").toStringList()
            }
            if (germanWord.isBlank() || options.size < 2) continue
            val idx = obj.optInt("correctIndex", 0).coerceIn(0, options.lastIndex)
            parsed.add(
                QuizGameQuestion(
                    id = obj.optString("id").ifBlank { "q_${i + 1}" },
                    prompt = promptText,
                    germanWord = germanWord,
                    options = options,
                    correctIndex = idx,
                    explanation = obj.optString("explanation").trim()
                )
            )
        }
        if (parsed.isEmpty()) {
            throw IllegalStateException("Gemini returned no valid quiz questions. Please try again.")
        }
        return parsed
    }

    suspend fun generateTopicVocabulary(
        topic: String,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): TopicVocabDeck {
        val uiLangName = if (appLanguage == AppLanguage.ARABIC) "Arabic" else "English"
        val prompt = """
            Generate a practical German vocabulary deck for the topic: "$topic" (CEFR ${level.code}).
            Requirements:
            - "topicTitle": clean concise title for the deck in $uiLangName (and/or German in parentheses).
            - "items": exactly 14 essential, everyday German words/names for this topic (prioritize concrete nouns with accurate capitalization!).
            - For each item:
              - "german": singular German noun/word with accurate ä, ö, ü, ß (NO article inside "german").
              - "article": "der", "die", or "das" for singular nouns (null only for verbs/adjectives/pluralia tantum).
              - "plural": German plural form with "die ..." (e.g. "die Stifte"), or null if uncountable/non-noun.
              - "english": accurate concise meaning in $uiLangName.
              - "partOfSpeech": "noun" (or verb/adj in $uiLangName).
              - "exampleSentence": 1 natural, short German sentence using the word at CEFR ${level.code}.
        """.trimIndent()

        val rawJson = runStreamWithFallback(primaryTopicModel, fallbackTopicModel, prompt)
        val obj = JSONObject(rawJson)
        val items = parseVocabArray(obj.optJSONArray("items"))
        if (items.isEmpty()) {
            throw IllegalStateException("Gemini returned an empty vocabulary deck. Please try again.")
        }
        return TopicVocabDeck(
            topicTitle = obj.optString("topicTitle").trim().ifBlank { topic },
            level = level,
            items = items
        )
    }

    private fun parseReadingArticle(rawJson: String, level: CefrLevel): ReadingArticle {
        val obj = JSONObject(rawJson)
        val germanText = obj.optString("germanText").trim()
        if (germanText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty article. Please try again.")
        }
        val questionsArr = obj.optJSONArray("questions") ?: JSONArray()
        val questions = buildList {
            for (i in 0 until questionsArr.length()) {
                val q = questionsArr.optJSONObject(i) ?: continue
                val text = q.optString("question").trim()
                val options = q.optJSONArray("options").toStringList()
                if (text.isBlank() || options.size < 2) continue
                add(
                    ReadingQuestion(
                        id = q.optString("id").ifBlank { "rq_${i + 1}" },
                        question = text,
                        options = options,
                        correctIndex = q.optInt("correctIndex", 0).coerceIn(0, options.lastIndex),
                        explanation = q.optString("explanation").trim()
                    )
                )
            }
        }
        return ReadingArticle(
            title = obj.optString("title").trim().ifBlank { "Lesetext (${level.code})" },
            level = level,
            category = obj.optString("category").trim().ifBlank { level.code },
            dateLabel = obj.optNullableString("dateLabel"),
            germanText = germanText,
            translation = obj.optString("translation").trim(),
            keyVocab = parseVocabArray(obj.optJSONArray("keyVocab")),
            questions = questions,
            sourceNote = obj.optNullableString("sourceNote")
        )
    }

    private fun parseVocabArray(arr: JSONArray?): List<VocabItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optJSONObject(i) ?: continue
                val german = v.optString("german").trim()
                if (german.isBlank()) continue
                add(
                    VocabItem(
                        german = german,
                        article = v.optNullableString("article"),
                        plural = v.optNullableString("plural"),
                        english = v.optString("english").trim(),
                        partOfSpeech = v.optString("partOfSpeech").trim().ifBlank { "noun" },
                        exampleSentence = v.optString("exampleSentence").trim()
                    )
                )
            }
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().ifBlank { null }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val s = optString(i).trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }
}
