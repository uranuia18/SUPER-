package com.example.data.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class AiUsageSnapshot(
    val tokensToday: Int = 0,
    val promptTokensToday: Int = 0,
    val outputTokensToday: Int = 0,
    val requestsToday: Int = 0,
    val cacheHitsToday: Int = 0
)

/**
 * Tracks real Gemini token usage (from response usageMetadata) and local
 * zero-token cache/shortcut hits per calendar day.
 */
class AiTokenTracker(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _snapshot = MutableStateFlow(loadTodaySnapshot())
    val snapshot: StateFlow<AiUsageSnapshot> = _snapshot.asStateFlow()

    @Synchronized
    fun recordTokens(promptTokens: Int, outputTokens: Int, totalTokens: Int) {
        ensureToday()
        val safePrompt = promptTokens.coerceAtLeast(0)
        val safeOutput = outputTokens.coerceAtLeast(0)
        val safeTotal = if (totalTokens > 0) totalTokens else (safePrompt + safeOutput)

        val current = _snapshot.value
        val updated = current.copy(
            tokensToday = current.tokensToday + safeTotal,
            promptTokensToday = current.promptTokensToday + safePrompt,
            outputTokensToday = current.outputTokensToday + safeOutput,
            requestsToday = current.requestsToday + 1
        )
        persist(updated)
        _snapshot.value = updated
    }

    @Synchronized
    fun recordZeroTokenHit() {
        ensureToday()
        val current = _snapshot.value
        val updated = current.copy(cacheHitsToday = current.cacheHitsToday + 1)
        persist(updated)
        _snapshot.value = updated
    }

    @Synchronized
    fun resetToday() {
        val empty = AiUsageSnapshot()
        prefs.edit().putString(KEY_DATE, todayIso()).apply()
        persist(empty)
        _snapshot.value = empty
    }

    private fun ensureToday() {
        val today = todayIso()
        if (prefs.getString(KEY_DATE, null) != today) {
            val empty = AiUsageSnapshot()
            prefs.edit().putString(KEY_DATE, today).apply()
            persist(empty)
            _snapshot.value = empty
        }
    }

    private fun loadTodaySnapshot(): AiUsageSnapshot {
        val today = todayIso()
        if (prefs.getString(KEY_DATE, null) != today) {
            prefs.edit()
                .putString(KEY_DATE, today)
                .putInt(KEY_TOKENS, 0)
                .putInt(KEY_PROMPT_TOKENS, 0)
                .putInt(KEY_OUTPUT_TOKENS, 0)
                .putInt(KEY_REQUESTS, 0)
                .putInt(KEY_CACHE_HITS, 0)
                .apply()
            return AiUsageSnapshot()
        }
        return AiUsageSnapshot(
            tokensToday = prefs.getInt(KEY_TOKENS, 0),
            promptTokensToday = prefs.getInt(KEY_PROMPT_TOKENS, 0),
            outputTokensToday = prefs.getInt(KEY_OUTPUT_TOKENS, 0),
            requestsToday = prefs.getInt(KEY_REQUESTS, 0),
            cacheHitsToday = prefs.getInt(KEY_CACHE_HITS, 0)
        )
    }

    private fun persist(s: AiUsageSnapshot) {
        prefs.edit()
            .putString(KEY_DATE, todayIso())
            .putInt(KEY_TOKENS, s.tokensToday)
            .putInt(KEY_PROMPT_TOKENS, s.promptTokensToday)
            .putInt(KEY_OUTPUT_TOKENS, s.outputTokensToday)
            .putInt(KEY_REQUESTS, s.requestsToday)
            .putInt(KEY_CACHE_HITS, s.cacheHitsToday)
            .apply()
    }

    private fun todayIso(): String = LocalDate.now().toString()

    companion object {
        private const val PREFS_NAME = "ai_usage_tracker_prefs"
        private const val KEY_DATE = "usage_date"
        private const val KEY_TOKENS = "tokens_today"
        private const val KEY_PROMPT_TOKENS = "prompt_tokens_today"
        private const val KEY_OUTPUT_TOKENS = "output_tokens_today"
        private const val KEY_REQUESTS = "requests_today"
        private const val KEY_CACHE_HITS = "cache_hits_today"
    }
}
