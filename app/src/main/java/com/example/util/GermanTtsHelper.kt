package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class GermanTtsHelper(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
            _statusMessage.value = "German voice unavailable on this device."
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val langResult = tts?.setLanguage(Locale.GERMAN)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Still allow default fallback while showing friendly status
                _isReady.value = true
                _statusMessage.value = "German voice pack not installed; using device default."
            } else {
                tts?.setSpeechRate(0.92f)
                _isReady.value = true
                _statusMessage.value = null
            }
        } else {
            _isReady.value = false
            _statusMessage.value = "Text-to-speech could not start."
        }
    }

    fun speak(text: String, slow: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts ?: return
        if (!_isReady.value) return
        engine.setSpeechRate(if (slow) 0.72f else 0.92f)
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "dw_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        private const val TAG = "GermanTtsHelper"
    }
}
