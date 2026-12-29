package com.example.data.ai

import android.content.Context
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.VocabItem
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Lightweight bounded local cache for repeatable AI requests (word lookups,
 * news translations, and simplified lesson explanations) so learners get instant
 * answers while spending zero extra tokens on repeat taps.
 */
class AiResponseCache(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getCachedWord(word: String, appLanguage: AppLanguage): VocabItem? {
        val map = loadJson(KEY_WORDS)
        val raw = map.optJSONObject(wordKey(word, appLanguage)) ?: return null
        val german = raw.optString("german").trim()
        val english = raw.optString("english").trim()
        if (german.isBlank() || english.isBlank()) return null
        return VocabItem(
            german = german,
            article = raw.optString("article").trim().ifBlank { null },
            plural = raw.optString("plural").trim().ifBlank { null },
            english = english,
            partOfSpeech = raw.optString("partOfSpeech").trim().ifBlank { "word" },
            exampleSentence = raw.optString("exampleSentence").trim()
        )
    }

    @Synchronized
    fun putCachedWord(word: String, appLanguage: AppLanguage, item: VocabItem) {
        val map = loadJson(KEY_WORDS)
        val obj = JSONObject()
            .put("german", item.german)
            .put("article", item.article.orEmpty())
            .put("plural", item.plural.orEmpty())
            .put("english", item.english)
            .put("partOfSpeech", item.partOfSpeech)
            .put("exampleSentence", item.exampleSentence)
        val entryKey = wordKey(word, appLanguage)
        map.put(entryKey, obj)
        // Also index under the returned dictionary lemma so inflected forms benefit too.
        val lemmaKey = wordKey(item.german, appLanguage)
        if (lemmaKey != entryKey) {
            map.put(lemmaKey, obj)
        }
        trimObject(map, MAX_WORD_ENTRIES)
        prefs.edit().putString(KEY_WORDS, map.toString()).apply()
    }

    @Synchronized
    fun getCachedTranslation(germanText: String, appLanguage: AppLanguage): String? {
        val map = loadJson(KEY_TRANSLATIONS)
        return map.optString(textKey(germanText, appLanguage)).takeIf { it.isNotBlank() }
    }

    @Synchronized
    fun putCachedTranslation(germanText: String, appLanguage: AppLanguage, translation: String) {
        val clean = translation.trim()
        if (clean.isEmpty()) return
        val map = loadJson(KEY_TRANSLATIONS)
        map.put(textKey(germanText, appLanguage), clean)
        trimObject(map, MAX_TRANSLATION_ENTRIES)
        prefs.edit().putString(KEY_TRANSLATIONS, map.toString()).apply()
    }

    @Synchronized
    fun getCachedSimplified(title: String, level: CefrLevel, appLanguage: AppLanguage): String? {
        val map = loadJson(KEY_SIMPLIFIED)
        return map.optString(textKey("${level.code}|$title", appLanguage)).takeIf { it.isNotBlank() }
    }

    @Synchronized
    fun putCachedSimplified(title: String, level: CefrLevel, appLanguage: AppLanguage, explanation: String) {
        val clean = explanation.trim()
        if (clean.isEmpty()) return
        val map = loadJson(KEY_SIMPLIFIED)
        map.put(textKey("${level.code}|$title", appLanguage), clean)
        trimObject(map, MAX_SIMPLIFIED_ENTRIES)
        prefs.edit().putString(KEY_SIMPLIFIED, map.toString()).apply()
    }

    private fun wordKey(word: String, appLanguage: AppLanguage): String {
        val clean = word.trim()
            .lowercase()
            .replace(Regex("^[.,!?;:\"'„“()\\[\\]]+|[.,!?;:\"'„“()\\[\\]]+$"), "")
        return "${appLanguage.code}:$clean"
    }

    private fun textKey(text: String, appLanguage: AppLanguage): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.trim().toByteArray(Charsets.UTF_8))
        val hex = digest.take(12).joinToString("") { "%02x".format(it) }
        return "${appLanguage.code}:$hex"
    }

    private fun loadJson(prefKey: String): JSONObject {
        val raw = prefs.getString(prefKey, null) ?: return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }

    private fun trimObject(obj: JSONObject, maxEntries: Int) {
        val keys = obj.keys().asSequence().toList()
        if (keys.size <= maxEntries) return
        val overflow = keys.size - maxEntries
        keys.take(overflow).forEach { obj.remove(it) }
    }

    companion object {
        private const val PREFS_NAME = "ai_response_cache_prefs"
        private const val KEY_WORDS = "word_lookups"
        private const val KEY_TRANSLATIONS = "news_translations"
        private const val KEY_SIMPLIFIED = "simplified_lessons"
        private const val MAX_WORD_ENTRIES = 240
        private const val MAX_TRANSLATION_ENTRIES = 40
        private const val MAX_SIMPLIFIED_ENTRIES = 40
    }
}
