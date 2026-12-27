package com.example.data.repo

import com.example.data.local.DeutschWerkDao
import com.example.data.local.ExploreCacheEntity
import com.example.data.local.ExploreJsonCodec
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ExploreSection
import com.example.data.model.QuizGameMode
import com.example.data.model.QuizGameQuestion
import com.example.data.model.ReadingArticle
import com.example.data.model.TopicVocabDeck
import com.example.data.offline.OfflineExploreArticles
import com.example.data.offline.OfflineExploreTopicsAndGames
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SavedExploreArticle(
    val id: Long,
    val article: ReadingArticle,
    val isBundled: Boolean
)

data class SavedTopicDeck(
    val id: Long,
    val deck: TopicVocabDeck,
    val itemKey: String
)

/**
 * Unified offline repository for Reading Texts, General Culture, Today's News archive,
 * Quiz Games, and Topic Vocabulary decks. Auto-saves every Gemini-generated item into Room
 * and provides curated bundled offline content so features work even with zero internet.
 */
class ExploreOfflineRepository(private val dao: DeutschWerkDao) {

    fun observeSavedArticles(section: ExploreSection): Flow<List<SavedExploreArticle>> =
        dao.observeExploreBySection(section.name).map { rows ->
            rows.mapNotNull { row ->
                ExploreJsonCodec.decodeArticle(row.payloadJson)?.let {
                    SavedExploreArticle(id = row.id, article = it, isBundled = false)
                }
            }
        }

    fun observeSavedTopicDecks(): Flow<List<SavedTopicDeck>> =
        dao.observeExploreBySection(ExploreSection.TOPICS.name).map { rows ->
            rows.mapNotNull { row ->
                ExploreJsonCodec.decodeTopicDeck(row.payloadJson)?.let {
                    SavedTopicDeck(id = row.id, deck = it, itemKey = row.itemKey)
                }
            }
        }

    suspend fun saveArticle(section: ExploreSection, article: ReadingArticle, language: AppLanguage) {
        val key = "${section.name}_${article.level.code}_${language.code}_${slug(article.title)}"
        dao.upsertExploreItem(
            ExploreCacheEntity(
                section = section.name,
                itemKey = key,
                levelCode = article.level.code,
                languageCode = language.code,
                title = article.title,
                subtitle = article.category,
                payloadJson = ExploreJsonCodec.encodeArticle(article),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveQuizRound(
        mode: QuizGameMode,
        level: CefrLevel,
        language: AppLanguage,
        questions: List<QuizGameQuestion>
    ) {
        val key = "QUIZ_${mode.name}_${level.code}_${language.code}_${System.currentTimeMillis()}"
        dao.upsertExploreItem(
            ExploreCacheEntity(
                section = ExploreSection.QUIZ.name,
                itemKey = key,
                levelCode = level.code,
                languageCode = language.code,
                title = mode.name,
                subtitle = level.code,
                payloadJson = ExploreJsonCodec.encodeQuizQuestions(questions),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveTopicDeck(topicKeyHint: String, deck: TopicVocabDeck, language: AppLanguage) {
        val key = "TOPIC_${deck.level.code}_${language.code}_${slug(topicKeyHint)}"
        dao.upsertExploreItem(
            ExploreCacheEntity(
                section = ExploreSection.TOPICS.name,
                itemKey = key,
                levelCode = deck.level.code,
                languageCode = language.code,
                title = deck.topicTitle,
                subtitle = "${deck.items.size} words",
                payloadJson = ExploreJsonCodec.encodeTopicDeck(deck),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSavedItem(id: Long) {
        dao.deleteExploreById(id)
    }

    fun bundledArticles(section: ExploreSection, language: AppLanguage): List<SavedExploreArticle> =
        OfflineExploreArticles.forSection(section, language).mapIndexed { idx, article ->
            SavedExploreArticle(id = -(idx + 1).toLong(), article = article, isBundled = true)
        }

    suspend fun loadOfflineQuizRound(mode: QuizGameMode, language: AppLanguage): List<QuizGameQuestion> {
        val savedRows = dao.getExploreBySection(ExploreSection.QUIZ.name)
            .filter { it.itemKey.startsWith("QUIZ_${mode.name}_") && it.languageCode == language.code }
        val savedQuestions = savedRows.flatMap { ExploreJsonCodec.decodeQuizQuestions(it.payloadJson) }
        val bundled = OfflineExploreTopicsAndGames.quizRoundFor(mode, language)
        val combined = (savedQuestions + bundled).distinctBy { it.germanWord.lowercase() }
        return combined.shuffled().take(8).ifEmpty { bundled }
    }

    suspend fun loadOfflineTopicDeck(
        promptOrId: String,
        level: CefrLevel,
        language: AppLanguage
    ): TopicVocabDeck? {
        val presetId = OfflineExploreTopicsAndGames.matchPresetId(promptOrId) ?: promptOrId
        // Check saved Room decks first (user may have generated an AI version)
        val saved = dao.getExploreBySection(ExploreSection.TOPICS.name)
        val matchingSaved = saved.firstOrNull { row ->
            row.languageCode == language.code &&
                (row.itemKey.contains(slug(promptOrId)) || row.title.lowercase().contains(promptOrId.lowercase()))
        }
        if (matchingSaved != null) {
            ExploreJsonCodec.decodeTopicDeck(matchingSaved.payloadJson)?.let { return it }
        }
        return OfflineExploreTopicsAndGames.topicDeckFor(presetId, level, language)
    }

    private fun slug(input: String): String =
        input.lowercase()
            .replace(Regex("[^a-z0-9äöüß\\u0600-\\u06FF]+"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "item" }
}
