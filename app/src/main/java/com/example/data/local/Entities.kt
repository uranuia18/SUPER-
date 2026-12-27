package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topic: String,
    val userNotes: String,
    val levelCode: String,
    val detectedLevelCode: String?,
    val contentJson: String,
    val bestScorePercent: Int?,
    val lastScorePercent: Int?,
    val attemptsCount: Int,
    val exerciseCount: Int,
    val isSampleResponse: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "exercise_attempts",
    foreignKeys = [
        ForeignKey(
            entity = LessonEntity::class,
            parentColumns = ["id"],
            childColumns = ["lessonId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("lessonId"), Index("exerciseId")]
)
data class ExerciseAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: Long,
    val exerciseId: String,
    val userAnswer: String,
    val isCorrect: Boolean,
    val feedbackEn: String,
    val feedbackDe: String?,
    val suggestedVersion: String,
    val answeredAt: Long
)

@Entity(
    tableName = "review_items",
    foreignKeys = [
        ForeignKey(
            entity = LessonEntity::class,
            parentColumns = ["id"],
            childColumns = ["lessonId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("lessonId"), Index("nextReviewAt")]
)
data class ReviewItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: Long,
    val lessonTopic: String,
    val levelCode: String,
    val exerciseKey: String,
    val exerciseJson: String,
    val lastUserAnswer: String,
    val wrongCount: Int,
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val nextReviewAt: Long,
    val lastReviewedAt: Long,
    val isMastered: Boolean
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = LessonEntity::class,
            parentColumns = ["id"],
            childColumns = ["lessonId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("lessonId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: Long,
    val isUser: Boolean,
    val content: String,
    val isSampleResponse: Boolean,
    val createdAt: Long
)

@Entity(tableName = "study_days")
data class StudyDayEntity(
    @PrimaryKey val dateKey: String,
    val actionsCount: Int,
    val updatedAt: Long
)

@Entity(
    tableName = "explore_cache",
    indices = [
        Index(value = ["section"]),
        Index(value = ["itemKey"], unique = true)
    ]
)
data class ExploreCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val section: String,
    val itemKey: String,
    val levelCode: String,
    val languageCode: String,
    val title: String,
    val subtitle: String,
    val payloadJson: String,
    val createdAt: Long
)

@Entity(
    tableName = "custom_vocab",
    indices = [Index(value = ["wordKey"], unique = true)]
)
data class CustomVocabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordKey: String,
    val german: String,
    val article: String?,
    val plural: String?,
    val translation: String,
    val partOfSpeech: String,
    val exampleSentence: String,
    val sourceLabel: String,
    val sourceType: String,
    val levelCode: String,
    val createdAt: Long
)

@Entity(tableName = "vocab_mastery")
data class VocabMasteryEntity(
    @PrimaryKey val wordKey: String,
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val nextReviewAt: Long,
    val lastReviewedAt: Long,
    val isMastered: Boolean,
    val stillLearningCount: Int
)

@Entity(
    tableName = "pronunciation_history",
    indices = [Index(value = ["createdAt"])]
)
data class PronunciationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sentence: String,
    val transcript: String,
    val accuracyScore: Int,
    val intonationScore: Int,
    val fluencyLabel: String,
    val intonationLabel: String,
    val mistakeCount: Int,
    val levelCode: String,
    val createdAt: Long
)
