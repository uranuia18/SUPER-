package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Plays raw PCM (e.g., 24kHz 16-bit mono from Gemini TTS) or WAV audio bytes using AudioTrack.
 */
class AiAudioPlayer {

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    @Volatile
    private var currentTrack: AudioTrack? = null

    suspend fun play(audioBytes: ByteArray, mimeType: String?) {
        stop()
        withContext(Dispatchers.IO) {
            val (pcmBytes, sampleRate) = extractPcmAndSampleRate(audioBytes, mimeType)
            if (pcmBytes.isEmpty()) {
                Log.w(TAG, "Empty PCM bytes for AI audio playback")
                return@withContext
            }
            val channelConfig = AudioFormat.CHANNEL_OUT_MONO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val minBuffer = AudioTrack.getMinBufferSize(sampleRate, channelConfig, encoding)
                .coerceAtLeast(pcmBytes.size.coerceAtMost(8192))

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(encoding)
                            .setSampleRate(sampleRate)
                            .setChannelMask(channelConfig)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuffer, pcmBytes.size))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create AudioTrack", e)
                throw e
            }

            currentTrack = track
            _isPlaying.value = true
            try {
                track.write(pcmBytes, 0, pcmBytes.size)
                track.play()
                val durationMs = ((pcmBytes.size / 2L) * 1000L / sampleRate).coerceAtLeast(150L)
                var waited = 0L
                while (waited < durationMs + 180L && currentTrack === track) {
                    kotlinx.coroutines.delay(50L)
                    waited += 50L
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING && waited > 150L) break
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (currentTrack === track) {
                    currentTrack = null
                    _isPlaying.value = false
                }
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    fun stop() {
        val track = currentTrack
        currentTrack = null
        _isPlaying.value = false
        if (track != null) {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun extractPcmAndSampleRate(bytes: ByteArray, mimeType: String?): Pair<ByteArray, Int> {
        val defaultRate = parseRateFromMime(mimeType) ?: 24_000
        // If payload has a RIFF/WAVE header, parse sample rate and skip to the "data" chunk.
        if (bytes.size > 44 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val rate = buf.getInt(24).takeIf { it in 8_000..48_000 } ?: defaultRate
            var offset = 12
            while (offset + 8 <= bytes.size) {
                val id = String(bytes, offset, 4, Charsets.US_ASCII)
                val chunkSize = buf.getInt(offset + 4).coerceAtLeast(0)
                if (id == "data") {
                    val dataStart = offset + 8
                    val dataEnd = (dataStart + chunkSize).coerceAtMost(bytes.size)
                    return bytes.copyOfRange(dataStart, dataEnd) to rate
                }
                offset += 8 + chunkSize + (chunkSize and 1)
            }
            return bytes.copyOfRange(44, bytes.size) to rate
        }
        return bytes to defaultRate
    }

    private fun parseRateFromMime(mimeType: String?): Int? {
        if (mimeType.isNullOrBlank()) return null
        val match = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 8_000..48_000 }
    }

    companion object {
        private const val TAG = "AiAudioPlayer"
    }
}
