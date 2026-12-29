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
 * Smart AI router that:
 * 1. Routes requests to the learner's personal Gemini key when saved, or default Firebase AI Logic otherwise.
 * 2. Serves repeat word lookups, news translations, and simplified lesson explanations from [AiResponseCache] (0 tokens).
 * 3. Evaluates exact normalized exercise matches locally before spending AI tokens.
 */
class SwitchingGermanAiRepository(
    private val keyStore: PersonalGeminiKeyStore,
    private val firebaseRepo: FirebaseGermanAiRepository,
    private val personalRepo: PersonalGeminiAiRepository,
    private val cache: AiResponseCache,
    private val tokenTracker: AiTokenTracker
) : GermanAiRepository {

    override val isPlaceholderMode: Boolean = false

    private fun active(): GermanAiRepository =
        if (keyStore.hasSavedKey()) personalRepo else firebaseRepo

    override suspend fun generateLesson(
        level: CefrLevel,
        topic: String,
        notes: String,
        appLanguage: AppLanguage,
        onProgress: (status: String, progress: Float) -> Unit
    ): Result<LessonContent> = active().generateLesson(level, topic, notes, appLanguage, onProgress)

    override suspend fun simplifyExplanation(
        lesson: LessonContent,
        appLanguage: AppLanguage
    ): Result<String> {
        cache.getCachedSimplified(lesson.title, lesson.level, appLanguage)?.let { cached ->
            tokenTracker.recordZeroTokenHit()
            return Result.success(cached)
        }
        return active().simplifyExplanation(lesson, appLanguage).onSuccess { text ->
            cache.putCachedSimplified(lesson.title, lesson.level, appLanguage, text)
        }
    }

    override suspend fun generateMoreExamples(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage
    ): Result<List<LessonExample>> = active().generateMoreExamples(lesson, existingCount, appLanguage)

    override suspend fun generateMoreExercises(
        lesson: LessonContent,
        existingCount: Int,
        appLanguage: AppLanguage
    ): Result<List<Exercise>> = active().generateMoreExercises(lesson, existingCount, appLanguage)

    override suspend fun evaluateOpenAnswer(
        level: CefrLevel,
        exercise: Exercise,
        userAnswer: String,
        appLanguage: AppLanguage
    ): Result<ExerciseEvaluation> {
        val normalizedUser = normalizeAnswer(userAnswer)
        if (normalizedUser.isNotEmpty()) {
            val validAnswers = buildList {
                add(exercise.correctAnswer)
                addAll(exercise.acceptedAnswers)
            }.map { normalizeAnswer(it) }.filter { it.isNotEmpty() }

            if (normalizedUser in validAnswers) {
                tokenTracker.recordZeroTokenHit()
                return Result.success(
                    ExerciseEvaluation(
                        isCorrect = true,
                        feedbackEn = when (appLanguage) {
                            AppLanguage.ARABIC -> "إجابة صحيحة وممتازة!"
                            AppLanguage.FRENCH -> "Exact ! Très bonne réponse."
                            AppLanguage.ENGLISH -> "Exact match! Great job."
                        },
                        feedbackDe = if (level.usesGermanExplanationsByDefault) "Richtig! Sehr gut gemacht." else null,
                        suggestedVersion = exercise.correctAnswer,
                        acceptedReason = null,
                        isSampleEvaluation = false
                    )
                )
            }
        }
        return active().evaluateOpenAnswer(level, exercise, userAnswer, appLanguage)
    }

    override suspend fun sendFollowUpMessage(
        lesson: LessonContent,
        history: List<ChatMessageItem>,
        question: String,
        appLanguage: AppLanguage
    ): Result<String> = active().sendFollowUpMessage(lesson, history, question, appLanguage)

    override suspend fun analyzeSpeaking(
        audioBytes: ByteArray,
        mimeType: String,
        targetSentence: String?,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<SpeakingEvaluation> = active().analyzeSpeaking(audioBytes, mimeType, targetSentence, level, appLanguage)

    override suspend fun readSentenceWithAi(
        text: String,
        voiceName: String,
        slow: Boolean,
        appLanguage: AppLanguage
    ): Result<AiAudioResult> = active().readSentenceWithAi(text, voiceName, slow, appLanguage)

    override suspend fun generateReadingArticle(
        section: ExploreSection,
        level: CefrLevel,
        customTopic: String,
        appLanguage: AppLanguage
    ): Result<ReadingArticle> = active().generateReadingArticle(section, level, customTopic, appLanguage)

    override suspend fun generateQuizGame(
        mode: QuizGameMode,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<List<QuizGameQuestion>> = active().generateQuizGame(mode, level, appLanguage)

    override suspend fun generateTopicVocabulary(
        topic: String,
        level: CefrLevel,
        appLanguage: AppLanguage
    ): Result<TopicVocabDeck> = active().generateTopicVocabulary(topic, level, appLanguage)

    override suspend fun translateOriginalText(
        germanText: String,
        appLanguage: AppLanguage
    ): Result<String> {
        cache.getCachedTranslation(germanText, appLanguage)?.let { cached ->
            tokenTracker.recordZeroTokenHit()
            return Result.success(cached)
        }
        return active().translateOriginalText(germanText, appLanguage).onSuccess { translated ->
            cache.putCachedTranslation(germanText, appLanguage, translated)
        }
    }

    override suspend fun lookupGermanWord(
        word: String,
        contextSentence: String,
        appLanguage: AppLanguage
    ): Result<VocabItem> {
        cache.getCachedWord(word, appLanguage)?.let { cached ->
            tokenTracker.recordZeroTokenHit()
            return Result.success(cached)
        }
        return active().lookupGermanWord(word, contextSentence, appLanguage).onSuccess { item ->
            cache.putCachedWord(word, appLanguage, item)
        }
    }

    private fun normalizeAnswer(input: String): String =
        input.trim()
            .lowercase()
            .replace(Regex("[.,!?;:\"'„“()\\[\\]]+"), "")
            .replace(Regex("\\s+"), " ")
}
