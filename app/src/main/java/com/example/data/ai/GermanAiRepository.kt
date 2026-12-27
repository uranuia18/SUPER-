package com.example.data.ai

import com.example.data.model.AiAudioResult
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChatMessageItem
import com.example.data.model.Exercise
import com.example.data.model.ExerciseEvaluation
import com.example.data.model.ExploreSection
import com.example.data.model.LessonContent
import com.example.data.model.LessonExample
import com.example.data.model.QuizGameMode
import com.example.data.model.QuizGameQuestion
import com.example.data.model.ReadingArticle
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.TopicVocabDeck
import com.example.data.model.VocabItem

/**
 * Single abstraction for all AI-powered German learning operations.
 * Implemented by [FirebaseGermanAiRepository] using Firebase AI Logic.
 */
interface GermanAiRepository {
    val isPlaceholderMode: Boolean

    suspend fun generateLesson(
        level: CefrLevel,
        topic: String,
        notes: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH,
        onProgress: (status: String, progress: Float) -> Unit = { _, _ -> }
    ): Result<LessonContent>

    suspend fun simplifyExplanation(
        lesson: LessonContent,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<String>

    suspend fun generateMoreExamples(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<List<LessonExample>>

    suspend fun generateMoreExercises(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<List<Exercise>>

    suspend fun evaluateOpenAnswer(
        level: CefrLevel,
        exercise: Exercise,
        userAnswer: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<ExerciseEvaluation>

    suspend fun sendFollowUpMessage(
        lesson: LessonContent,
        history: List<ChatMessageItem>,
        question: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<String>

    suspend fun analyzeSpeaking(
        audioBytes: ByteArray,
        mimeType: String,
        targetSentence: String?,
        level: CefrLevel,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<SpeakingEvaluation>

    suspend fun readSentenceWithAi(
        text: String,
        voiceName: String = "Kore",
        slow: Boolean = false,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<AiAudioResult>

    suspend fun generateReadingArticle(
        section: ExploreSection,
        level: CefrLevel,
        customTopic: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<ReadingArticle>

    suspend fun generateQuizGame(
        mode: QuizGameMode,
        level: CefrLevel,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<List<QuizGameQuestion>>

    suspend fun generateTopicVocabulary(
        topic: String,
        level: CefrLevel,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<TopicVocabDeck>

    suspend fun translateOriginalText(
        germanText: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<String>

    suspend fun lookupGermanWord(
        word: String,
        contextSentence: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<VocabItem>
}
