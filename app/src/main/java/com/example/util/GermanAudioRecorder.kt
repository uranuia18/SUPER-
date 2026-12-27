package com.example.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Lightweight AAC (.m4a) audio recorder writing to app cacheDir for Gemini multimodal
 * speaking evaluation. Produces small files (16kHz mono ~32-48kbps) well under 20MB.
 */
class GermanAudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    var isRecording: Boolean = false
        private set

    fun startRecording(): Result<File> = runCatching {
        stopAndDiscard()
        val file = File(context.cacheDir, "speaking_${System.currentTimeMillis()}.m4a")
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioChannels(1)
                setAudioEncodingBitRate(48000)
                setMaxDuration(45_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            isRecording = true
            file
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaRecorder", e)
            runCatching { mediaRecorder.release() }
            runCatching { file.delete() }
            recorder = null
            outputFile = null
            isRecording = false
            throw e
        }
    }

    /** Returns normalized microphone amplitude in 0f..1f for live UI pulsing. */
    fun getNormalizedAmplitude(): Float {
        if (!isRecording) return 0f
        return try {
            val raw = recorder?.maxAmplitude ?: 0
            (raw / 22000f).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    /** Stops recording and returns the recorded audio bytes + MIME type ("audio/mp4"). */
    fun stopAndReadBytes(): Result<Pair<ByteArray, String>> = runCatching {
        val currentRecorder = recorder
        val currentFile = outputFile
        recorder = null
        outputFile = null
        isRecording = false

        if (currentRecorder == null || currentFile == null) {
            throw IllegalStateException("No active recording.")
        }
        try {
            currentRecorder.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Recorder stop error (recording may be too short)", e)
            runCatching { currentRecorder.release() }
            runCatching { currentFile.delete() }
            throw IllegalStateException("Recording was too short. Hold and speak a German sentence.")
        }
        runCatching { currentRecorder.release() }

        val bytes = currentFile.readBytes()
        runCatching { currentFile.delete() }
        if (bytes.size < 1000) {
            throw IllegalStateException("Recording was too short or silent. Please try again.")
        }
        bytes to "audio/mp4"
    }

    fun stopAndDiscard() {
        val currentRecorder = recorder
        val currentFile = outputFile
        recorder = null
        outputFile = null
        isRecording = false

        if (currentRecorder != null) {
            runCatching { currentRecorder.stop() }
            runCatching { currentRecorder.release() }
        }
        if (currentFile != null) {
            runCatching { currentFile.delete() }
        }
    }

    companion object {
        private const val TAG = "GermanAudioRecorder"
    }
}
