package com.example.data.repo

import com.example.data.local.ChatMessageEntity
import com.example.data.local.CustomVocabEntity
import com.example.data.local.DeutschWerkDao
import com.example.data.local.ExerciseAttemptEntity
import com.example.data.local.ExploreJsonCodec
import com.example.data.local.LessonEntity
import com.example.data.local.LessonJsonCodec
import com.example.data.local.PronunciationHistoryEntity
import com.example.data.local.ReviewItemEntity
import com.example.data.local.StudyDayEntity
import com.example.data.local.VocabMasteryEntity
import com.example.data.model.CefrLevel
import com.example.data.model.ChatMessageItem
import com.example.data.model.Exercise
import com.example.data.model.ExerciseEvaluation
import com.example.data.model.ExploreSection
import com.example.data.model.LessonContent
import com.example.data.model.LessonSummary
import com.example.data.model.LevelStats
import com.example.data.model.ProgressSnapshot
import com.example.data.model.PronunciationAttemptSummary
import com.example.data.model.PronunciationTrendSnapshot
import com.example.data.model.ReviewCardItem
import com.example.data.model.SavedVocabCard
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.StudyActivityDay
import com.example.data.model.VocabItem
import com.example.data.model.WeakTopic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class StudyRepository(private val dao: DeutschWerkDao) {

    val allLessons: Flow<List<LessonSummary>> = dao.observeAllLessons().map { entities ->
        entities.map { entity -> entity.toSummary() }
    }

    val allReviewCards: Flow<List<ReviewCardItem>> = dao.observeAllReviewItems().map { entities ->
        entities.mapNotNull { entity -> entity.toReviewCard() }
    }

    val progressSnapshot: Flow<ProgressSnapshot> = combine(
        dao.observeAllLessons(),
        dao.observeAllReviewItems(),
        dao.observeAllStudyDays(),
        dao.observePronunciationHistory()
    ) { lessons, reviews, studyDays, pronunciation ->
        buildProgressSnapshot(lessons, reviews, studyDays, pronunciation)
    }

    val allSavedVocab: Flow<List<SavedVocabCard>> = combine(
        combine(
            dao.observeAllLessons(),
            dao.observeExploreBySection(ExploreSection.TOPICS.name),
            dao.observeExploreBySection(ExploreSection.READING.name),
            dao.observeExploreBySection(ExploreSection.CULTURE.name)
        ) { lessons, topics, reading, culture ->
            Quad(lessons, topics, reading, culture)
        },
        dao.observeAllCustomVocab(),
        dao.observeAllVocabMastery()
    ) { (lessons, topics, reading, culture), customRows, masteryRows ->
        val masteryByKey = masteryRows.associateBy { it.wordKey }
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<SavedVocabCard>()

        fun addCard(
            id: String,
            vocab: VocabItem,
            sourceLabel: String,
            sourceType: String,
            level: CefrLevel,
            isCustom: Boolean = false
        ) {
            val cleanGerman = vocab.german.trim()
            if (cleanGerman.isEmpty()) return
            val wordKey = makeVocabWordKey(vocab.article, cleanGerman)
            if (seenKeys.add(wordKey)) {
                val m = masteryByKey[wordKey]
                result.add(
                    SavedVocabCard(
                        id = id,
                        vocab = vocab,
                        sourceLabel = sourceLabel.trim(),
                        sourceType = sourceType,
                        level = level,
                        wordKey = wordKey,
                        isMastered = m?.isMastered ?: false,
                        repetitions = m?.repetitions ?: 0,
                        intervalDays = m?.intervalDays ?: 0,
                        nextReviewAt = m?.nextReviewAt ?: 0L,
                        stillLearningCount = m?.stillLearningCount ?: 0,
                        isCustom = isCustom
                    )
                )
            }
        }

        // Put user's custom and tapped-from-reading/news words first
        customRows.forEach { row ->
            addCard(
                id = "custom_${row.id}_${row.german}",
                vocab = VocabItem(
                    german = row.german,
                    article = row.article,
                    plural = row.plural,
                    english = row.translation,
                    partOfSpeech = row.partOfSpeech,
                    exampleSentence = row.exampleSentence
                ),
                sourceLabel = row.sourceLabel,
                sourceType = row.sourceType,
                level = CefrLevel.fromCode(row.levelCode),
                isCustom = true
            )
        }

        lessons.forEach { entity ->
            val decoded = runCatching {
                LessonJsonCodec.decodeAndValidateLesson(entity.contentJson).content
            }.getOrNull() ?: return@forEach
            val level = CefrLevel.fromCode(entity.levelCode)
            decoded.vocabulary.forEachIndexed { idx, item ->
                addCard(
                    id = "lesson_${entity.id}_${idx}_${item.german}",
                    vocab = item,
                    sourceLabel = entity.topic.ifBlank { entity.title },
                    sourceType = "LESSON",
                    level = level
                )
            }
        }

        topics.forEach { row ->
            val deck = ExploreJsonCodec.decodeTopicDeck(row.payloadJson) ?: return@forEach
            deck.items.forEachIndexed { idx, item ->
                addCard(
                    id = "topic_${row.id}_${idx}_${item.german}",
                    vocab = item,
                    sourceLabel = deck.topicTitle.ifBlank { row.title },
                    sourceType = "TOPIC",
                    level = deck.level
                )
            }
        }

        (reading + culture).forEach { row ->
            val article = ExploreJsonCodec.decodeArticle(row.payloadJson) ?: return@forEach
            article.keyVocab.forEachIndexed { idx, item ->
                addCard(
                    id = "article_${row.id}_${idx}_${item.german}",
                    vocab = item,
                    sourceLabel = article.title.ifBlank { row.title },
                    sourceType = "ARTICLE",
                    level = article.level
                )
            }
        }

        result
    }

    suspend fun saveCustomVocab(
        item: VocabItem,
        sourceLabel: String,
        sourceType: String = "CUSTOM",
        level: CefrLevel = CefrLevel.A1
    ) {
        val cleanGerman = item.german.trim()
        if (cleanGerman.isEmpty()) return
        val cleanArticle = item.article?.trim()?.takeIf { it.isNotEmpty() }
        val key = makeVocabWordKey(cleanArticle, cleanGerman)
        dao.upsertCustomVocab(
            CustomVocabEntity(
                wordKey = key,
                german = cleanGerman,
                article = cleanArticle,
                plural = item.plural?.trim()?.takeIf { it.isNotEmpty() },
                translation = item.english.trim(),
                partOfSpeech = item.partOfSpeech.trim().ifBlank { "noun" },
                exampleSentence = item.exampleSentence.trim(),
                sourceLabel = sourceLabel.trim().ifBlank { "Custom" },
                sourceType = sourceType,
                levelCode = level.code,
                createdAt = System.currentTimeMillis()
            )
        )
        recordStudyActivity()
    }

    suspend fun deleteCustomVocab(wordKey: String) {
        dao.deleteCustomVocabByKey(wordKey)
    }

    suspend fun recordFlashcardOutcome(wordKey: String, knewIt: Boolean) {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        val existing = dao.getVocabMastery(wordKey)
        val reps = existing?.repetitions ?: 0
        val interval = existing?.intervalDays ?: 0
        val ease = existing?.easeFactor ?: 2.5
        val misses = existing?.stillLearningCount ?: 0

        val updated = if (knewIt) {
            val newReps = reps + 1
            val newInterval = when (newReps) {
                1 -> 1
                2 -> 3
                else -> (max(1, interval) * ease).roundToInt().coerceAtMost(60)
            }
            val newEase = (ease + 0.08).coerceAtMost(3.0)
            VocabMasteryEntity(
                wordKey = wordKey,
                repetitions = newReps,
                intervalDays = newInterval,
                easeFactor = newEase,
                nextReviewAt = now + newInterval * dayMs,
                lastReviewedAt = now,
                isMastered = newReps >= 2,
                stillLearningCount = misses
            )
        } else {
            VocabMasteryEntity(
                wordKey = wordKey,
                repetitions = 0,
                intervalDays = 0,
                easeFactor = max(1.3, ease - 0.15),
                nextReviewAt = now,
                lastReviewedAt = now,
                isMastered = false,
                stillLearningCount = misses + 1
            )
        }
        dao.upsertVocabMastery(updated)
        recordStudyActivity()
    }

    suspend fun recordPronunciationAttempt(
        sentence: String,
        level: CefrLevel,
        evaluation: SpeakingEvaluation
    ) {
        dao.insertPronunciationHistory(
            PronunciationHistoryEntity(
                sentence = sentence.trim().ifBlank { evaluation.transcript.trim() },
                transcript = evaluation.transcript.trim(),
                accuracyScore = evaluation.accuracyScore.coerceIn(0, 100),
                intonationScore = evaluation.intonationScore.coerceIn(0, 100),
                fluencyLabel = evaluation.fluencyLabel,
                intonationLabel = evaluation.intonationLabel,
                mistakeCount = evaluation.mistakes.size,
                levelCode = level.code,
                createdAt = System.currentTimeMillis()
            )
        )
        recordStudyActivity()
    }

    fun observeLesson(lessonId: Long): Flow<Pair<LessonEntity, LessonContent>?> =
        dao.observeLessonById(lessonId).map { entity ->
            entity?.let {
                val decoded = LessonJsonCodec.decodeAndValidateLesson(it.contentJson).content
                it to decoded
            }
        }

    fun observeAttempts(lessonId: Long): Flow<List<ExerciseAttemptEntity>> =
        dao.observeAttemptsForLesson(lessonId)

    fun observeChat(lessonId: Long): Flow<List<ChatMessageItem>> =
        dao.observeChatMessages(lessonId).map { list ->
            list.map {
                ChatMessageItem(
                    id = it.id,
                    lessonId = it.lessonId,
                    isUser = it.isUser,
                    content = it.content,
                    isSampleResponse = it.isSampleResponse,
                    createdAt = it.createdAt
                )
            }
        }

    suspend fun saveNewLesson(topic: String, notes: String, content: LessonContent): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertLesson(
            LessonEntity(
                title = content.title,
                topic = topic.trim().ifBlank { content.title },
                userNotes = notes.trim(),
                levelCode = content.level.code,
                detectedLevelCode = content.detectedLevel?.code,
                contentJson = LessonJsonCodec.encodeLesson(content),
                bestScorePercent = null,
                lastScorePercent = null,
                attemptsCount = 0,
                exerciseCount = content.exercises.size,
                isSampleResponse = content.isSampleResponse,
                createdAt = now,
                updatedAt = now
            )
        )
        recordStudyActivity()
        return id
    }

    suspend fun updateLessonContent(lessonId: Long, content: LessonContent) {
        val existing = dao.getLessonById(lessonId) ?: return
        dao.updateLesson(
            existing.copy(
                contentJson = LessonJsonCodec.encodeLesson(content),
                exerciseCount = content.exercises.size,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteLesson(lessonId: Long) {
        dao.deleteLessonById(lessonId)
    }

    suspend fun recordExerciseResult(
        lessonId: Long,
        exercise: Exercise,
        userAnswer: String,
        evaluation: ExerciseEvaluation
    ) {
        val now = System.currentTimeMillis()
        dao.insertAttempt(
            ExerciseAttemptEntity(
                lessonId = lessonId,
                exerciseId = exercise.id,
                userAnswer = userAnswer.trim(),
                isCorrect = evaluation.isCorrect,
                feedbackEn = evaluation.feedbackEn,
                feedbackDe = evaluation.feedbackDe,
                suggestedVersion = evaluation.suggestedVersion,
                answeredAt = now
            )
        )

        val lesson = dao.getLessonById(lessonId)
        if (lesson != null) {
            val attempts = dao.getAttemptsForLesson(lessonId)
            val latestByExercise = attempts.groupBy { it.exerciseId }
                .mapValues { (_, list) -> list.maxByOrNull { it.answeredAt }!! }
            val totalAnswered = latestByExercise.size
            val totalCorrect = latestByExercise.values.count { it.isCorrect }
            val scorePercent = if (totalAnswered > 0) {
                ((totalCorrect.toDouble() / totalAnswered.toDouble()) * 100.0).roundToInt()
            } else 0

            val newBest = max(lesson.bestScorePercent ?: 0, scorePercent)
            dao.updateLesson(
                lesson.copy(
                    lastScorePercent = scorePercent,
                    bestScorePercent = newBest,
                    attemptsCount = attempts.size,
                    updatedAt = now
                )
            )

            // Automatically add mistakes to SM-2 spaced-repetition review deck
            val existingReview = dao.getReviewItemByKey(lessonId, exercise.id)
            if (!evaluation.isCorrect) {
                val dueSoon = now + 5 * 60_000L // ready in 5 min (treated as due immediately in UI)
                if (existingReview == null) {
                    dao.insertReviewItem(
                        ReviewItemEntity(
                            lessonId = lessonId,
                            lessonTopic = lesson.topic,
                            levelCode = lesson.levelCode,
                            exerciseKey = exercise.id,
                            exerciseJson = LessonJsonCodec.encodeExercise(exercise),
                            lastUserAnswer = userAnswer.trim(),
                            wrongCount = 1,
                            repetitions = 0,
                            intervalDays = 0,
                            easeFactor = 2.5,
                            nextReviewAt = now,
                            lastReviewedAt = now,
                            isMastered = false
                        )
                    )
                } else {
                    dao.updateReviewItem(
                        existingReview.copy(
                            lastUserAnswer = userAnswer.trim(),
                            wrongCount = existingReview.wrongCount + 1,
                            repetitions = 0,
                            intervalDays = 1,
                            easeFactor = max(1.3, existingReview.easeFactor - 0.2),
                            nextReviewAt = minOf(now, dueSoon),
                            lastReviewedAt = now,
                            isMastered = false
                        )
                    )
                }
            } else if (existingReview != null && !existingReview.isMastered) {
                applySm2Update(existingReview, quality = 4, now = now)
            }
        }
        recordStudyActivity()
    }

    /**
     * SM-2 spaced repetition review update.
     * quality: 1 = forgot / wrong, 3 = hard, 4 = good, 5 = easy.
     */
    suspend fun submitReviewOutcome(cardId: Long, quality: Int, cards: List<ReviewCardItem>) {
        val target = cards.firstOrNull { it.id == cardId } ?: return
        val existing = dao.getReviewItemByKey(target.lessonId, target.exercise.id) ?: return
        applySm2Update(existing, quality, System.currentTimeMillis())
        recordStudyActivity()
    }

    private suspend fun applySm2Update(
        item: ReviewItemEntity,
        quality: Int,
        now: Long
    ) {
        val dayMs = 24L * 60L * 60L * 1000L
        val (newReps, newInterval, newEase, mastered) = if (quality < 3) {
            Sm2Result(0, 1, max(1.3, item.easeFactor - 0.2), false)
        } else {
            val reps = item.repetitions + 1
            val interval = when (reps) {
                1 -> 1
                2 -> 3
                else -> (max(1, item.intervalDays) * item.easeFactor).roundToInt().coerceAtMost(60)
            }
            val ef = max(
                1.3,
                item.easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))
            )
            Sm2Result(reps, interval, ef, reps >= 3 && interval >= 7)
        }

        dao.updateReviewItem(
            item.copy(
                repetitions = newReps,
                intervalDays = newInterval,
                easeFactor = newEase,
                nextReviewAt = if (quality < 3) now else now + newInterval * dayMs,
                lastReviewedAt = now,
                isMastered = mastered,
                wrongCount = if (quality < 3) item.wrongCount + 1 else item.wrongCount
            )
        )
    }

    suspend fun addChatMessage(lessonId: Long, isUser: Boolean, content: String, isSample: Boolean) {
        dao.insertChatMessage(
            ChatMessageEntity(
                lessonId = lessonId,
                isUser = isUser,
                content = content.trim(),
                isSampleResponse = isSample,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun recordStudyActivity() {
        val todayKey = dateKeyFormat.format(Date())
        val existing = dao.getStudyDay(todayKey)
        dao.upsertStudyDay(
            StudyDayEntity(
                dateKey = todayKey,
                actionsCount = (existing?.actionsCount ?: 0) + 1,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private fun buildProgressSnapshot(
        lessons: List<LessonEntity>,
        reviews: List<ReviewItemEntity>,
        studyDays: List<StudyDayEntity>,
        pronunciationHistory: List<PronunciationHistoryEntity>
    ): ProgressSnapshot {
        val now = System.currentTimeMillis()
        val scoredLessons = lessons.mapNotNull { it.bestScorePercent }
        val avgScore = if (scoredLessons.isNotEmpty()) scoredLessons.average().roundToInt() else null

        val levelStats = CefrLevel.entries.map { level ->
            val group = lessons.filter { it.levelCode.equals(level.code, ignoreCase = true) }
            val scores = group.mapNotNull { it.bestScorePercent }
            LevelStats(
                level = level,
                lessonCount = group.size,
                completedCount = group.count { it.bestScorePercent != null },
                averageScorePercent = if (scores.isNotEmpty()) scores.average().roundToInt() else null
            )
        }

        val mistakesByLesson = reviews.groupBy { it.lessonId }
            .mapValues { (_, list) -> list.sumOf { it.wrongCount } }

        val weakTopics = lessons
            .map { l ->
                WeakTopic(
                    lessonId = l.id,
                    topic = l.topic,
                    level = CefrLevel.fromCode(l.levelCode),
                    scorePercent = l.bestScorePercent,
                    mistakeCount = mistakesByLesson[l.id] ?: 0
                )
            }
            .filter { (it.scorePercent != null && it.scorePercent < 85) || it.mistakeCount > 0 }
            .sortedWith(compareBy<WeakTopic> { it.scorePercent ?: -1 }.thenByDescending { it.mistakeCount })
            .take(5)

        val dayMap = studyDays.associateBy { it.dateKey }
        val recentDays = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = dateKeyFormat.format(cal.time)
            val label = dayShortFormat.format(cal.time)
            StudyActivityDay(key, label, dayMap[key]?.actionsCount ?: 0)
        }

        // Streak calculation (today or yesterday counts as active)
        var streak = 0
        val cal = Calendar.getInstance()
        val todayKey = dateKeyFormat.format(cal.time)
        val todayActions = dayMap[todayKey]?.actionsCount ?: 0
        if (todayActions == 0) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val k = dateKeyFormat.format(cal.time)
            if ((dayMap[k]?.actionsCount ?: 0) > 0) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else break
        }

        val pronSummaries = pronunciationHistory.map { p ->
            PronunciationAttemptSummary(
                id = p.id,
                sentence = p.sentence,
                accuracyScore = p.accuracyScore,
                intonationScore = p.intonationScore,
                fluencyLabel = p.fluencyLabel,
                intonationLabel = p.intonationLabel,
                mistakeCount = p.mistakeCount,
                level = CefrLevel.fromCode(p.levelCode),
                createdAt = p.createdAt
            )
        }
        val pronStats = if (pronSummaries.isEmpty()) {
            PronunciationTrendSnapshot()
        } else {
            val intonationScores = pronSummaries.map { it.intonationScore }.filter { it > 0 }
            PronunciationTrendSnapshot(
                totalRecordings = pronSummaries.size,
                averageAccuracy = pronSummaries.map { it.accuracyScore }.average().roundToInt(),
                averageIntonation = if (intonationScores.isNotEmpty()) intonationScores.average().roundToInt() else null,
                recentAttempts = pronSummaries.take(12)
            )
        }

        return ProgressSnapshot(
            currentStreak = streak,
            totalLessons = lessons.size,
            completedLessons = lessons.count { it.bestScorePercent != null },
            averageScorePercent = avgScore,
            masteredReviews = reviews.count { it.isMastered },
            dueReviews = reviews.count { !it.isMastered && it.nextReviewAt <= now },
            levelStats = levelStats,
            weakTopics = weakTopics,
            recentDays = recentDays,
            todayActionsCount = todayActions,
            pronunciationStats = pronStats
        )
    }

    private fun LessonEntity.toSummary() = LessonSummary(
        id = id,
        title = title,
        topic = topic,
        level = CefrLevel.fromCode(levelCode),
        detectedLevel = detectedLevelCode?.let { CefrLevel.fromCode(it) },
        bestScorePercent = bestScorePercent,
        exerciseCount = exerciseCount,
        attemptsCount = attemptsCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isSampleResponse = isSampleResponse
    )

    private fun ReviewItemEntity.toReviewCard(): ReviewCardItem? = runCatching {
        ReviewCardItem(
            id = id,
            lessonId = lessonId,
            lessonTopic = lessonTopic,
            level = CefrLevel.fromCode(levelCode),
            exercise = LessonJsonCodec.decodeExercise(exerciseJson),
            lastUserAnswer = lastUserAnswer,
            wrongCount = wrongCount,
            repetitions = repetitions,
            intervalDays = intervalDays,
            easeFactor = easeFactor,
            nextReviewAt = nextReviewAt,
            isMastered = isMastered
        )
    }.getOrNull()

    private data class Sm2Result(
        val repetitions: Int,
        val intervalDays: Int,
        val easeFactor: Double,
        val mastered: Boolean
    )

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        private val dayShortFormat = SimpleDateFormat("EEE", Locale.US)

        fun makeVocabWordKey(article: String?, german: String): String =
            "${article.orEmpty().trim().lowercase()}_${german.trim().lowercase()}"
    }
}
