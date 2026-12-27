package com.example.data.local

import com.example.data.model.CefrLevel
import com.example.data.model.CommonMistake
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.GrammarRule
import com.example.data.model.GrammarTable
import com.example.data.model.LessonContent
import com.example.data.model.LessonExample
import com.example.data.model.VocabItem
import org.json.JSONArray
import org.json.JSONObject

data class LessonValidationResult(
    val content: LessonContent,
    val isValid: Boolean,
    val notes: List<String>
)

object LessonJsonCodec {

    fun encodeLesson(content: LessonContent): String {
        val obj = JSONObject()
        obj.put("title", content.title)
        obj.put("level", content.level.code)
        obj.put("detectedLevel", content.detectedLevel?.code ?: JSONObject.NULL)
        obj.put("levelMismatchNote", content.levelMismatchNote ?: JSONObject.NULL)
        obj.put("summaryEn", content.summaryEn)
        obj.put("summaryDe", content.summaryDe ?: JSONObject.NULL)
        obj.put("isSampleResponse", content.isSampleResponse)
        obj.put("validationPassed", content.validationPassed)
        obj.put("validationNotes", JSONArray(content.validationNotes))

        val rulesArr = JSONArray()
        content.rules.forEach { rule ->
            val r = JSONObject()
            r.put("title", rule.title)
            r.put("explanationEn", rule.explanationEn)
            r.put("explanationDe", rule.explanationDe ?: JSONObject.NULL)
            val tablesArr = JSONArray()
            rule.tables.forEach { table ->
                val t = JSONObject()
                t.put("title", table.title)
                t.put("headers", JSONArray(table.headers))
                val rowsArr = JSONArray()
                table.rows.forEach { row -> rowsArr.put(JSONArray(row)) }
                t.put("rows", rowsArr)
                tablesArr.put(t)
            }
            r.put("tables", tablesArr)
            r.put("exceptions", JSONArray(rule.exceptions))
            r.put("memoryTips", JSONArray(rule.memoryTips))
            rulesArr.put(r)
        }
        obj.put("rules", rulesArr)

        val exArr = JSONArray()
        content.examples.forEach { ex ->
            exArr.put(
                JSONObject()
                    .put("german", ex.german)
                    .put("highlight", ex.highlight)
                    .put("english", ex.english)
                    .put("note", ex.note)
            )
        }
        obj.put("examples", exArr)

        val misArr = JSONArray()
        content.commonMistakes.forEach { m ->
            misArr.put(
                JSONObject()
                    .put("wrong", m.wrong)
                    .put("correct", m.correct)
                    .put("explanationEn", m.explanationEn)
                    .put("explanationDe", m.explanationDe ?: JSONObject.NULL)
            )
        }
        obj.put("commonMistakes", misArr)

        val vocabArr = JSONArray()
        content.vocabulary.forEach { v ->
            vocabArr.put(
                JSONObject()
                    .put("german", v.german)
                    .put("article", v.article ?: JSONObject.NULL)
                    .put("plural", v.plural ?: JSONObject.NULL)
                    .put("english", v.english)
                    .put("partOfSpeech", v.partOfSpeech)
                    .put("exampleSentence", v.exampleSentence)
            )
        }
        obj.put("vocabulary", vocabArr)

        val quizArr = JSONArray()
        content.exercises.forEach { quizArr.put(encodeExerciseObj(it)) }
        obj.put("exercises", quizArr)
        return obj.toString()
    }

    fun encodeExercise(exercise: Exercise): String = encodeExerciseObj(exercise).toString()

    private fun encodeExerciseObj(e: Exercise): JSONObject {
        return JSONObject()
            .put("id", e.id)
            .put("type", e.type.name)
            .put("prompt", e.prompt)
            .put("options", JSONArray(e.options))
            .put("scrambledWords", JSONArray(e.scrambledWords))
            .put("correctAnswer", e.correctAnswer)
            .put("acceptedAnswers", JSONArray(e.acceptedAnswers))
            .put("explanationEn", e.explanationEn)
            .put("explanationDe", e.explanationDe ?: JSONObject.NULL)
            .put("hint", e.hint ?: JSONObject.NULL)
    }

    fun decodeAndValidateLesson(rawJson: String): LessonValidationResult {
        val obj = JSONObject(rawJson)
        val notes = mutableListOf<String>()

        val title = obj.optString("title").trim().ifBlank {
            notes.add("Missing lesson title; defaulted.")
            "German Lesson"
        }
        val level = CefrLevel.fromCode(obj.optString("level", "A1"))
        val detectedLevel = obj.optNullableString("detectedLevel")?.let { CefrLevel.fromCode(it) }
        val levelMismatchNote = obj.optNullableString("levelMismatchNote")
        val summaryEn = obj.optString("summaryEn").trim()
        val summaryDe = obj.optNullableString("summaryDe")
        val isSample = obj.optBoolean("isSampleResponse", true)

        val rules = mutableListOf<GrammarRule>()
        val rulesArr = obj.optJSONArray("rules") ?: JSONArray()
        for (i in 0 until rulesArr.length()) {
            val r = rulesArr.optJSONObject(i) ?: continue
            val tables = mutableListOf<GrammarTable>()
            val tArr = r.optJSONArray("tables") ?: JSONArray()
            for (ti in 0 until tArr.length()) {
                val t = tArr.optJSONObject(ti) ?: continue
                val headers = t.optJSONArray("headers").toStringList()
                val rows = mutableListOf<List<String>>()
                val rowArr = t.optJSONArray("rows") ?: JSONArray()
                for (ri in 0 until rowArr.length()) {
                    rows.add(rowArr.optJSONArray(ri).toStringList())
                }
                if (headers.isNotEmpty() && rows.isNotEmpty()) {
                    tables.add(GrammarTable(t.optString("title"), headers, rows))
                }
            }
            rules.add(
                GrammarRule(
                    title = r.optString("title").trim(),
                    explanationEn = r.optString("explanationEn").trim(),
                    explanationDe = r.optNullableString("explanationDe"),
                    tables = tables,
                    exceptions = r.optJSONArray("exceptions").toStringList(),
                    memoryTips = r.optJSONArray("memoryTips").toStringList()
                )
            )
        }
        if (rules.isEmpty()) notes.add("Lesson had no grammar rules.")

        val examples = mutableListOf<LessonExample>()
        val exArr = obj.optJSONArray("examples") ?: JSONArray()
        for (i in 0 until exArr.length()) {
            val e = exArr.optJSONObject(i) ?: continue
            val german = e.optString("german").trim()
            if (german.isNotBlank()) {
                examples.add(
                    LessonExample(
                        german = german,
                        highlight = e.optString("highlight").trim(),
                        english = e.optString("english").trim(),
                        note = e.optString("note").trim()
                    )
                )
            }
        }
        if (examples.size < 8) {
            notes.add("Expected at least 8 examples; got ${examples.size}.")
        }

        val mistakes = mutableListOf<CommonMistake>()
        val misArr = obj.optJSONArray("commonMistakes") ?: JSONArray()
        for (i in 0 until misArr.length()) {
            val m = misArr.optJSONObject(i) ?: continue
            val wrong = m.optString("wrong").trim()
            val correct = m.optString("correct").trim()
            if (wrong.isNotBlank() && correct.isNotBlank()) {
                mistakes.add(
                    CommonMistake(
                        wrong = wrong,
                        correct = correct,
                        explanationEn = m.optString("explanationEn").trim(),
                        explanationDe = m.optNullableString("explanationDe")
                    )
                )
            }
        }

        val vocab = mutableListOf<VocabItem>()
        val vArr = obj.optJSONArray("vocabulary") ?: JSONArray()
        for (i in 0 until vArr.length()) {
            val v = vArr.optJSONObject(i) ?: continue
            val german = v.optString("german").trim()
            if (german.isNotBlank()) {
                vocab.add(
                    VocabItem(
                        german = german,
                        article = v.optNullableString("article"),
                        plural = v.optNullableString("plural"),
                        english = v.optString("english").trim(),
                        partOfSpeech = v.optString("partOfSpeech", "word").trim(),
                        exampleSentence = v.optString("exampleSentence").trim()
                    )
                )
            }
        }

        val exercises = mutableListOf<Exercise>()
        val qArr = obj.optJSONArray("exercises") ?: JSONArray()
        for (i in 0 until qArr.length()) {
            val q = qArr.optJSONObject(i) ?: continue
            val decoded = decodeExerciseObj(q, i)
            val issue = validateExercise(decoded)
            if (issue != null) {
                notes.add("Exercise #${i + 1}: $issue")
            } else {
                exercises.add(decoded)
            }
        }
        if (exercises.size < 10) {
            notes.add("Expected at least 10 valid exercises; got ${exercises.size}.")
        }

        val isValid = rules.isNotEmpty() && exercises.isNotEmpty() && notes.none { it.startsWith("Exercise #") }
        val lesson = LessonContent(
            title = title,
            level = level,
            detectedLevel = detectedLevel,
            levelMismatchNote = levelMismatchNote,
            summaryEn = summaryEn,
            summaryDe = summaryDe,
            rules = rules,
            examples = examples,
            commonMistakes = mistakes,
            vocabulary = vocab,
            exercises = exercises,
            isSampleResponse = isSample,
            validationPassed = isValid,
            validationNotes = notes
        )
        return LessonValidationResult(lesson, isValid, notes)
    }

    fun decodeExercise(rawJson: String): Exercise = decodeExerciseObj(JSONObject(rawJson), 0)

    private fun decodeExerciseObj(q: JSONObject, index: Int): Exercise {
        return Exercise(
            id = q.optString("id").ifBlank { "ex_${index + 1}" },
            type = ExerciseType.fromString(q.optString("type", "MULTIPLE_CHOICE")),
            prompt = q.optString("prompt").trim(),
            options = q.optJSONArray("options").toStringList(),
            scrambledWords = q.optJSONArray("scrambledWords").toStringList(),
            correctAnswer = q.optString("correctAnswer").trim(),
            acceptedAnswers = q.optJSONArray("acceptedAnswers").toStringList(),
            explanationEn = q.optString("explanationEn").trim(),
            explanationDe = q.optNullableString("explanationDe"),
            hint = q.optNullableString("hint")
        )
    }

    /**
     * Strict validation: verifies every exercise has a non-empty prompt, correct answer,
     * and explanation, and checks structural alignment between answer and options/words.
     */
    fun validateExercise(exercise: Exercise): String? {
        if (exercise.prompt.isBlank()) return "Missing prompt."
        if (exercise.correctAnswer.isBlank()) return "Missing correct answer."
        if (exercise.explanationEn.isBlank()) return "Missing explanation."

        return when (exercise.type) {
            ExerciseType.MULTIPLE_CHOICE -> {
                if (exercise.options.size < 2) "Multiple choice needs at least 2 options."
                else if (exercise.options.none { it.equals(exercise.correctAnswer, ignoreCase = true) }) {
                    "Correct answer is not present in options."
                } else null
            }
            ExerciseType.WORD_ORDER -> {
                if (exercise.scrambledWords.size < 2) "Word order needs at least 2 words."
                else {
                    val expectedTokens = normalizeTokens(exercise.correctAnswer)
                    val availableTokens = exercise.scrambledWords.map { normalizeToken(it) }.sorted()
                    if (expectedTokens.sorted() != availableTokens) {
                        "Scrambled words do not match the correct sentence."
                    } else null
                }
            }
            ExerciseType.FILL_IN_BLANK,
            ExerciseType.TRANSLATION,
            ExerciseType.SHORT_WRITING -> null
        }
    }

    private fun normalizeTokens(sentence: String): List<String> =
        sentence.trim()
            .split(Regex("\\s+"))
            .map { normalizeToken(it) }
            .filter { it.isNotEmpty() }

    private fun normalizeToken(token: String): String =
        token.lowercase().trim('.', ',', '!', '?', ';', ':', '"', '\'', '„', '“')

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key).trim()
        return value.ifBlank { null }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length())
            .map { optString(it).trim() }
            .filter { it.isNotBlank() }
    }
}
