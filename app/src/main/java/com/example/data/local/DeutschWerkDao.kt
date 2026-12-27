package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeutschWerkDao {
    // Lessons
    @Query("SELECT * FROM lessons ORDER BY updatedAt DESC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    fun observeLessonById(lessonId: Long): Flow<LessonEntity?>

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    suspend fun getLessonById(lessonId: Long): LessonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity): Long

    @Update
    suspend fun updateLesson(lesson: LessonEntity)

    @Query("DELETE FROM lessons WHERE id = :lessonId")
    suspend fun deleteLessonById(lessonId: Long)

    // Exercise attempts
    @Query("SELECT * FROM exercise_attempts WHERE lessonId = :lessonId ORDER BY answeredAt DESC")
    fun observeAttemptsForLesson(lessonId: Long): Flow<List<ExerciseAttemptEntity>>

    @Query("SELECT * FROM exercise_attempts WHERE lessonId = :lessonId ORDER BY answeredAt DESC")
    suspend fun getAttemptsForLesson(lessonId: Long): List<ExerciseAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: ExerciseAttemptEntity)

    // Review items (SM-2 spaced repetition)
    @Query("SELECT * FROM review_items ORDER BY nextReviewAt ASC")
    fun observeAllReviewItems(): Flow<List<ReviewItemEntity>>

    @Query("SELECT * FROM review_items WHERE lessonId = :lessonId AND exerciseKey = :exerciseKey LIMIT 1")
    suspend fun getReviewItemByKey(lessonId: Long, exerciseKey: String): ReviewItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewItem(item: ReviewItemEntity): Long

    @Update
    suspend fun updateReviewItem(item: ReviewItemEntity)

    @Query("DELETE FROM review_items WHERE id = :reviewId")
    suspend fun deleteReviewItem(reviewId: Long)

    // Chat messages
    @Query("SELECT * FROM chat_messages WHERE lessonId = :lessonId ORDER BY createdAt ASC")
    fun observeChatMessages(lessonId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    // Study days
    @Query("SELECT * FROM study_days ORDER BY dateKey DESC")
    fun observeAllStudyDays(): Flow<List<StudyDayEntity>>

    @Query("SELECT * FROM study_days WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getStudyDay(dateKey: String): StudyDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyDay(day: StudyDayEntity)

    // Explore offline cache (Reading Texts, Culture, News, Quiz Games, Topic Words)
    @Query("SELECT * FROM explore_cache WHERE section = :section ORDER BY createdAt DESC")
    fun observeExploreBySection(section: String): Flow<List<ExploreCacheEntity>>

    @Query("SELECT * FROM explore_cache WHERE section = :section ORDER BY createdAt DESC")
    suspend fun getExploreBySection(section: String): List<ExploreCacheEntity>

    @Query("SELECT * FROM explore_cache WHERE itemKey = :itemKey LIMIT 1")
    suspend fun getExploreByKey(itemKey: String): ExploreCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExploreItem(item: ExploreCacheEntity): Long

    @Query("DELETE FROM explore_cache WHERE id = :id")
    suspend fun deleteExploreById(id: Long)

    // Custom & tapped vocabulary saved straight to flashcards
    @Query("SELECT * FROM custom_vocab ORDER BY createdAt DESC")
    fun observeAllCustomVocab(): Flow<List<CustomVocabEntity>>

    @Query("SELECT * FROM custom_vocab WHERE wordKey = :wordKey LIMIT 1")
    suspend fun getCustomVocabByKey(wordKey: String): CustomVocabEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomVocab(item: CustomVocabEntity): Long

    @Query("DELETE FROM custom_vocab WHERE wordKey = :wordKey")
    suspend fun deleteCustomVocabByKey(wordKey: String)

    // Persistent flashcard SM-2 mastery
    @Query("SELECT * FROM vocab_mastery")
    fun observeAllVocabMastery(): Flow<List<VocabMasteryEntity>>

    @Query("SELECT * FROM vocab_mastery WHERE wordKey = :wordKey LIMIT 1")
    suspend fun getVocabMastery(wordKey: String): VocabMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVocabMastery(item: VocabMasteryEntity)

    // Pronunciation history & trends
    @Query("SELECT * FROM pronunciation_history ORDER BY createdAt DESC LIMIT 50")
    fun observePronunciationHistory(): Flow<List<PronunciationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPronunciationHistory(item: PronunciationHistoryEntity): Long
}
