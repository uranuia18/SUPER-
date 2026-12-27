package com.example.data.local

import com.example.data.model.CefrLevel
import com.example.data.model.QuizGameQuestion
import com.example.data.model.ReadingArticle
import com.example.data.model.ReadingQuestion
import com.example.data.model.TopicVocabDeck
import com.example.data.model.VocabItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight org.json codec for storing Explore Studio content offline in Room.
 */
object ExploreJsonCodec {

    fun encodeArticle(article: ReadingArticle): String {
        val obj = JSONObject()
        obj.put("title", article.title)
        obj.put("level", article.level.code)
        obj.put("category", article.category)
        if (article.dateLabel != null) obj.put("dateLabel", article.dateLabel)
        obj.put("germanText", article.germanText)
        obj.put("translation", article.translation)
        if (article.sourceNote != null) obj.put("sourceNote", article.sourceNote)
        obj.put("keyVocab", encodeVocabList(article.keyVocab))
        val qArr = JSONArray()
        article.questions.forEach { q ->
            val qo = JSONObject()
            qo.put("id", q.id)
            qo.put("question", q.question)
            qo.put("options", JSONArray(q.options))
            qo.put("correctIndex", q.correctIndex)
            qo.put("explanation", q.explanation)
            qArr.put(qo)
        }
        obj.put("questions", qArr)
        return obj.toString()
    }

    fun decodeArticle(rawJson: String): ReadingArticle? = runCatching {
        val obj = JSONObject(rawJson)
        val qArr = obj.optJSONArray("questions") ?: JSONArray()
        val questions = buildList {
            for (i in 0 until qArr.length()) {
                val qo = qArr.optJSONObject(i) ?: continue
                val optsArr = qo.optJSONArray("options") ?: JSONArray()
                val opts = buildList {
                    for (j in 0 until optsArr.length()) {
                        val s = optsArr.optString(j).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
                if (opts.size < 2) continue
                add(
                    ReadingQuestion(
                        id = qo.optString("id").ifBlank { "rq_${i + 1}" },
                        question = qo.optString("question").trim(),
                        options = opts,
                        correctIndex = qo.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                        explanation = qo.optString("explanation").trim()
                    )
                )
            }
        }
        ReadingArticle(
            title = obj.optString("title").trim(),
            level = CefrLevel.fromCode(obj.optString("level")),
            category = obj.optString("category").trim(),
            dateLabel = obj.optNullable("dateLabel"),
            germanText = obj.optString("germanText").trim(),
            translation = obj.optString("translation").trim(),
            keyVocab = decodeVocabList(obj.optJSONArray("keyVocab")),
            questions = questions,
            sourceNote = obj.optNullable("sourceNote")
        )
    }.getOrNull()

    fun encodeQuizQuestions(questions: List<QuizGameQuestion>): String {
        val arr = JSONArray()
        questions.forEach { q ->
            val obj = JSONObject()
            obj.put("id", q.id)
            obj.put("prompt", q.prompt)
            obj.put("germanWord", q.germanWord)
            obj.put("options", JSONArray(q.options))
            obj.put("correctIndex", q.correctIndex)
            obj.put("explanation", q.explanation)
            arr.put(obj)
        }
        return JSONObject().put("questions", arr).toString()
    }

    fun decodeQuizQuestions(rawJson: String): List<QuizGameQuestion> = runCatching {
        val arr = JSONObject(rawJson).optJSONArray("questions") ?: JSONArray()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val optsArr = obj.optJSONArray("options") ?: JSONArray()
                val opts = buildList {
                    for (j in 0 until optsArr.length()) {
                        val s = optsArr.optString(j).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
                if (opts.size < 2) continue
                add(
                    QuizGameQuestion(
                        id = obj.optString("id").ifBlank { "q_${i + 1}" },
                        prompt = obj.optString("prompt").trim(),
                        germanWord = obj.optString("germanWord").trim(),
                        options = opts,
                        correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                        explanation = obj.optString("explanation").trim()
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun encodeTopicDeck(deck: TopicVocabDeck): String {
        val obj = JSONObject()
        obj.put("topicTitle", deck.topicTitle)
        obj.put("level", deck.level.code)
        obj.put("items", encodeVocabList(deck.items))
        return obj.toString()
    }

    fun decodeTopicDeck(rawJson: String): TopicVocabDeck? = runCatching {
        val obj = JSONObject(rawJson)
        val items = decodeVocabList(obj.optJSONArray("items"))
        if (items.isEmpty()) return@runCatching null
        TopicVocabDeck(
            topicTitle = obj.optString("topicTitle").trim(),
            level = CefrLevel.fromCode(obj.optString("level")),
            items = items
        )
    }.getOrNull()

    private fun encodeVocabList(items: List<VocabItem>): JSONArray {
        val arr = JSONArray()
        items.forEach { v ->
            val vo = JSONObject()
            vo.put("german", v.german)
            if (v.article != null) vo.put("article", v.article)
            if (v.plural != null) vo.put("plural", v.plural)
            vo.put("english", v.english)
            vo.put("partOfSpeech", v.partOfSpeech)
            vo.put("exampleSentence", v.exampleSentence)
            arr.put(vo)
        }
        return arr
    }

    private fun decodeVocabList(arr: JSONArray?): List<VocabItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val vo = arr.optJSONObject(i) ?: continue
                val german = vo.optString("german").trim()
                if (german.isBlank()) continue
                add(
                    VocabItem(
                        german = german,
                        article = vo.optNullable("article"),
                        plural = vo.optNullable("plural"),
                        english = vo.optString("english").trim(),
                        partOfSpeech = vo.optString("partOfSpeech").trim().ifBlank { "noun" },
                        exampleSentence = vo.optString("exampleSentence").trim()
                    )
                )
            }
        }
    }

    private fun JSONObject.optNullable(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().ifBlank { null }
    }
}
