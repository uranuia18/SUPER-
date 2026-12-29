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
import org.json.JSONArray
import org.json.JSONObject

/**
 * Explore Studio AI operations powered by the learner's personal Gemini API key.
 */
internal class PersonalExploreAiHelper(
    private val client: PersonalGeminiClient,
    private val systemInstruction: String,
    private val keyStore: PersonalGeminiKeyStore
) {

    private fun uiLanguageName(appLanguage: AppLanguage): String = when (appLanguage) {
        AppLanguage.ARABIC -> "Arabic"
        AppLanguage.FRENCH -> "French"
        AppLanguage.ENGLISH -> "English"
    }

    suspend fun translateOriginalText(
        apiKey: String,
        germanText: String,
        appLanguage: AppLanguage
    ): String {
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = "Translate the following original German news text faithfully into natural $uiLangName. Return ONLY the translation:\n\n$germanText"
        val translated = client.generateText(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = systemInstruction,
            prompt = prompt,
            maxOutputTokens = 4096,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
        if (translated.isBlank()) throw IllegalStateException("Empty translation returned.")
        return translated
    }

    suspend fun lookupGermanWord(
        apiKey: String,
        word: String,
        contextSentence: String,
        appLanguage: AppLanguage
    ): VocabItem {
        val uiLangName = uiLanguageName(appLanguage)
        val compactCtx = contextSentence.trim().take(140)
        val prompt = """
            Word: "$word" | Context: "$compactCtx"
            Return JSON: {"german":"lemma without article","article":"der|die|das|null","plural":"die ...|null","english":"concise $uiLangName meaning","partOfSpeech":"short label in $uiLangName","exampleSentence":"1 short German example"}
        """.trimIndent()
        val raw = client.generateJson(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = systemInstruction,
            prompt = prompt,
            maxOutputTokens = 1024,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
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
        apiKey: String,
        section: ExploreSection,
        level: CefrLevel,
        customTopic: String,
        appLanguage: AppLanguage
    ): ReadingArticle {
        val uiLangName = uiLanguageName(appLanguage)
        val targetLength = when (level) {
            CefrLevel.A1 -> "80–110 words in short simple sentences"
            CefrLevel.A2 -> "110–140 words with everyday past/present tenses"
            CefrLevel.B1 -> "140–175 words with connectors (weil, obwohl, dass)"
            CefrLevel.B2 -> "170–210 words with varied natural phrasing"
            CefrLevel.C1 -> "190–240 words with idiomatic advanced style"
            CefrLevel.C2 -> "210–260 words with nuanced journalistic/literary style"
        }

        val kind = if (section == ExploreSection.CULTURE) {
            val chosen = customTopic.ifBlank { "German everyday culture, traditions, etiquette and bakery life" }
            "German General Culture reading article about \"$chosen\""
        } else {
            val chosen = customTopic.ifBlank { "An interesting everyday situation or short story in Germany" }
            "German Reading Text about \"$chosen\""
        }

        val prompt = """
            Write an engaging $kind tailored to CEFR ${level.code} (${level.label}).
            Return a single JSON object with these exact keys:
            {
              "title": "natural German title",
              "category": "short label in $uiLangName",
              "dateLabel": null,
              "sourceNote": null,
              "germanText": "$targetLength in 2-3 paragraphs separated by \\n\\n, accurate ä ö ü ß",
              "translation": "accurate full translation in natural $uiLangName",
              "keyVocab": [
                {
                  "german": "singular noun or base word without article",
                  "article": "der | die | das | null",
                  "plural": "die ... | null",
                  "english": "meaning in $uiLangName",
                  "partOfSpeech": "noun/verb/adj in $uiLangName",
                  "exampleSentence": "short German example"
                }
              ],
              "questions": [
                {
                  "id": "rq_1",
                  "question": "comprehension question in $uiLangName",
                  "options": ["opt A", "opt B", "opt C"],
                  "correctIndex": 0,
                  "explanation": "concise explanation in $uiLangName"
                }
              ]
            }
            Include 6 keyVocab items and 4 comprehension questions (correctIndex 0..2).
        """.trimIndent()

        val rawJson = client.generateJson(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = systemInstruction,
            prompt = prompt,
            maxOutputTokens = 8192,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
        return parseReadingArticle(rawJson, level)
    }

    suspend fun generateQuizGame(
        apiKey: String,
        mode: QuizGameMode,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): List<QuizGameQuestion> {
        val uiLangName = uiLanguageName(appLanguage)
        val taskPrompt = when (mode) {
            QuizGameMode.ARTICLE_RUSH ->
                "Create exactly 8 German Article Rush questions for CEFR ${level.code}. Use singular nouns WITHOUT article in \"germanWord\", meaning hint in $uiLangName in \"prompt\", options EXACTLY [\"der\",\"die\",\"das\"], double-check correctIndex (0=der, 1=die, 2=das), and 1-sentence explanation in $uiLangName."
            QuizGameMode.MEANING_MATCH ->
                "Create exactly 8 German Meaning Match questions for CEFR ${level.code}. Include article on nouns in \"germanWord\", concise question in $uiLangName in \"prompt\", 4 plausible meanings in $uiLangName (only 1 right), correctIndex 0..3, and brief example/explanation in $uiLangName."
            QuizGameMode.TRIVIA_GAP ->
                "Create exactly 8 quick German Trivia & Fill-the-Gap questions for CEFR ${level.code}. Put German sentence with ___ or phrase in \"germanWord\", concise question in $uiLangName in \"prompt\", 4 options (only 1 right), correctIndex 0..3, and crisp 1-sentence explanation in $uiLangName."
        }
        val prompt = """
            $taskPrompt
            Return JSON: {"questions":[{"id":"q_1","prompt":"...","germanWord":"...","options":["..."],"correctIndex":0,"explanation":"..."}]}
        """.trimIndent()

        val rawJson = client.generateJson(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = systemInstruction,
            prompt = prompt,
            maxOutputTokens = 4096,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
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
            parsed.add(
                QuizGameQuestion(
                    id = obj.optString("id").ifBlank { "q_${i + 1}" },
                    prompt = promptText,
                    germanWord = germanWord,
                    options = options,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, options.lastIndex),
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
        apiKey: String,
        topic: String,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): TopicVocabDeck {
        val uiLangName = uiLanguageName(appLanguage)
        val prompt = """
            Generate a practical German vocabulary deck for "$topic" (CEFR ${level.code}).
            Return JSON:
            {
              "topicTitle": "concise title in $uiLangName (and/or German in parentheses)",
              "items": [
                {
                  "german": "singular German word WITHOUT article",
                  "article": "der | die | das | null",
                  "plural": "die ... | null",
                  "english": "concise meaning in $uiLangName",
                  "partOfSpeech": "noun/verb/adj in $uiLangName",
                  "exampleSentence": "short natural German sentence at CEFR ${level.code}"
                }
              ]
            }
            Provide exactly 14 essential words with accurate ä, ö, ü, ß and noun capitalization.
        """.trimIndent()

        val rawJson = client.generateJson(
            apiKey = apiKey,
            preferredModel = keyStore.getPreferredModel(),
            systemInstruction = systemInstruction,
            prompt = prompt,
            maxOutputTokens = 4096,
            appLanguage = appLanguage,
            onModelSelected = { keyStore.updatePreferredModel(it) }
        )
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
