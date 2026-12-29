package com.example.data.ai

import com.google.firebase.ai.type.ThinkingLevel

/**
 * Single source of truth for Gemini model names and thinking levels used across SUPER!.
 * Update these constants to switch models everywhere in one place.
 *
 * Supported models per Firebase AI Logic docs:
 * - gemini-3.5-flash-lite: ultra-fast, supports ThinkingLevel.MINIMAL (best for interactive lesson generation)
 * - gemini-4-hydrogen: requires ThinkingLevel.LOW or higher (never MINIMAL); used as automatic fallback
 */
object GeminiModelConfig {
    const val PRIMARY_MODEL = "gemini-3.5-flash-lite"
    val PRIMARY_THINKING_LEVEL = ThinkingLevel.MINIMAL

    const val FALLBACK_MODEL = "gemini-4-hydrogen"
    val FALLBACK_THINKING_LEVEL = ThinkingLevel.LOW

    const val PRIMARY_TIMEOUT_MS = 25_000L
    const val FALLBACK_TIMEOUT_MS = 35_000L

    // Dedicated Gemini TTS model for AI sentence reader (no billing required per docs)
    const val TTS_MODEL = "gemini-3.1-flash-tts-preview"
    const val TTS_TIMEOUT_MS = 25_000L
}
