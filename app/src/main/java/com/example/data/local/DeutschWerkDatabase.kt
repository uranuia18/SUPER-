package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LessonEntity::class,
        ExerciseAttemptEntity::class,
        ReviewItemEntity::class,
        ChatMessageEntity::class,
        StudyDayEntity::class,
        ExploreCacheEntity::class,
        CustomVocabEntity::class,
        VocabMasteryEntity::class,
        PronunciationHistoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class DeutschWerkDatabase : RoomDatabase() {
    abstract fun dao(): DeutschWerkDao

    companion object {
        @Volatile
        private var INSTANCE: DeutschWerkDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `explore_cache` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `section` TEXT NOT NULL,
                        `itemKey` TEXT NOT NULL,
                        `levelCode` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_explore_cache_section` ON `explore_cache` (`section`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_explore_cache_itemKey` ON `explore_cache` (`itemKey`)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_vocab` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `wordKey` TEXT NOT NULL,
                        `german` TEXT NOT NULL,
                        `article` TEXT,
                        `plural` TEXT,
                        `translation` TEXT NOT NULL,
                        `partOfSpeech` TEXT NOT NULL,
                        `exampleSentence` TEXT NOT NULL,
                        `sourceLabel` TEXT NOT NULL,
                        `sourceType` TEXT NOT NULL,
                        `levelCode` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_vocab_wordKey` ON `custom_vocab` (`wordKey`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vocab_mastery` (
                        `wordKey` TEXT NOT NULL,
                        `repetitions` INTEGER NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `easeFactor` REAL NOT NULL,
                        `nextReviewAt` INTEGER NOT NULL,
                        `lastReviewedAt` INTEGER NOT NULL,
                        `isMastered` INTEGER NOT NULL,
                        `stillLearningCount` INTEGER NOT NULL,
                        PRIMARY KEY(`wordKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pronunciation_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sentence` TEXT NOT NULL,
                        `transcript` TEXT NOT NULL,
                        `accuracyScore` INTEGER NOT NULL,
                        `intonationScore` INTEGER NOT NULL,
                        `fluencyLabel` TEXT NOT NULL,
                        `intonationLabel` TEXT NOT NULL,
                        `mistakeCount` INTEGER NOT NULL,
                        `levelCode` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pronunciation_history_createdAt` ON `pronunciation_history` (`createdAt`)"
                )
            }
        }

        fun getInstance(context: Context): DeutschWerkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeutschWerkDatabase::class.java,
                    "deutschwerk.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
