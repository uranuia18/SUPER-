package com.example.data.model

import androidx.annotation.Keep
import com.example.data.offline.OfflineExploreTopicsAndGames
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.random.Random

enum class ChallengeMode(
    val titleEn: String,
    val titleFr: String,
    val titleAr: String,
    val descEn: String,
    val descFr: String,
    val descAr: String
) {
    MIXED_BLITZ(
        titleEn = "Mixed Blitz",
        titleFr = "Blitz Mixte",
        titleAr = "التحدي الشامل",
        descEn = "Articles, meanings & Germany trivia",
        descFr = "Articles, sens & culture allemande",
        descAr = "أدوات ومعاني ومعلومات سريعة"
    ),
    ARTICLE_RUSH(
        titleEn = "Article Rush",
        titleFr = "Course aux articles",
        titleAr = "سباق الأدوات",
        descEn = "der · die · das speed battle",
        descFr = "Duel rapide der · die · das",
        descAr = "تحدي السرعة der · die · das"
    ),
    MEANING_MATCH(
        titleEn = "Meaning Match",
        titleFr = "Sens des mots",
        titleAr = "توصيل المعاني",
        descEn = "German vocabulary showdown",
        descFr = "Duel de vocabulaire allemand",
        descAr = "مواجهة المفردات الألمانية"
    ),
    TRIVIA_GAP(
        titleEn = "Trivia & Gaps",
        titleFr = "Culture & Trous",
        titleAr = "معلومات وفراغات",
        descEn = "Grammar blanks & DACH facts",
        descFr = "Grammaire à trous & faits sur l'Allemagne",
        descAr = "فراغات القواعد وثقافة ألمانيا"
    );

    fun titleFor(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.FRENCH -> titleFr
        AppLanguage.ENGLISH -> titleEn
    }

    fun descFor(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> descAr
        AppLanguage.FRENCH -> descFr
        AppLanguage.ENGLISH -> descEn
    }

    companion object {
        fun fromRaw(raw: String?): ChallengeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MIXED_BLITZ
    }
}

enum class ChallengeStatus {
    WAITING,
    ACTIVE,
    CLOSED;

    companion object {
        fun fromRaw(raw: String?): ChallengeStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: WAITING
    }
}

@Keep
@IgnoreExtraProperties
data class ChallengeQuestion(
    val prompt: String = "",
    val germanWord: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "prompt" to prompt.ifBlank { "Choose the best answer" }.take(240),
        "germanWord" to germanWord.ifBlank { "Deutsch" }.take(200),
        "options" to options.take(4).map { it.take(120) },
        "correctIndex" to correctIndex.coerceIn(0L, (options.size - 1).coerceAtLeast(0).toLong()),
        "explanation" to explanation.take(300)
    )
}

@Keep
@IgnoreExtraProperties
data class ChallengePlayerState(
    val uid: String = "",
    val displayName: String = "Player",
    val score: Long = 0L,
    val correctCount: Long = 0L,
    val answeredCount: Long = 0L,
    val streak: Long = 0L,
    val bestStreak: Long = 0L,
    val completed: Boolean = false,
    val finishedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChallengeRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "Host",
    val title: String = "German Challenge",
    val mode: String = ChallengeMode.MIXED_BLITZ.name,
    val level: String = CefrLevel.A1.code,
    val languageCode: String = AppLanguage.ENGLISH.code,
    val status: String = ChallengeStatus.WAITING.name,
    val questionCount: Long = 8L,
    val questions: List<ChallengeQuestion> = emptyList(),
    val playerUids: List<String> = emptyList(),
    val playerStates: Map<String, ChallengePlayerState> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedMode: ChallengeMode get() = ChallengeMode.fromRaw(mode)
    val parsedLevel: CefrLevel get() = CefrLevel.fromCode(level)
    val parsedStatus: ChallengeStatus get() = ChallengeStatus.fromRaw(status)
    val parsedLanguage: AppLanguage get() = AppLanguage.fromCode(languageCode)

    fun leaderboard(): List<ChallengePlayerState> =
        playerStates.values.sortedWith(
            compareByDescending<ChallengePlayerState> { it.score }
                .thenByDescending { it.correctCount }
                .thenByDescending { it.completed }
                .thenBy { it.displayName.lowercase() }
        )
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    val userId: String = "",
    val displayName: String = "Learner",
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val totalPoints: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface ChallengeUiState<out T> {
    data object Loading : ChallengeUiState<Nothing>
    data class Success<T>(val data: T) : ChallengeUiState<T>
    data class Error(val message: String) : ChallengeUiState<Nothing>
}

private const val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

fun generateChallengeRoomCode(): String = buildString(6) {
    repeat(6) {
        append(ROOM_CODE_ALPHABET[Random.nextInt(ROOM_CODE_ALPHABET.length)])
    }
}

fun sanitizeRoomCode(raw: String): String =
    raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)

fun isValidRoomCodeFormat(code: String): Boolean =
    code.length == 6 && code.all { it in 'A'..'Z' || it in '0'..'9' }

fun buildChallengeQuestions(
    mode: ChallengeMode,
    language: AppLanguage,
    count: Int
): List<ChallengeQuestion> {
    val boundedCount = count.coerceIn(3, 12)
    val source: List<QuizGameQuestion> = when (mode) {
        ChallengeMode.ARTICLE_RUSH ->
            OfflineExploreTopicsAndGames.allQuizPoolFor(QuizGameMode.ARTICLE_RUSH, language)
        ChallengeMode.MEANING_MATCH ->
            OfflineExploreTopicsAndGames.allQuizPoolFor(QuizGameMode.MEANING_MATCH, language)
        ChallengeMode.TRIVIA_GAP ->
            OfflineExploreTopicsAndGames.allQuizPoolFor(QuizGameMode.TRIVIA_GAP, language)
        ChallengeMode.MIXED_BLITZ -> (
            OfflineExploreTopicsAndGames.allQuizPoolFor(QuizGameMode.ARTICLE_RUSH, language) +
                OfflineExploreTopicsAndGames.allQuizPoolFor(QuizGameMode.MEANING_MATCH, language) +
                OfflineExploreTopicsAndGames.allQuizPoolFor(QuizGameMode.TRIVIA_GAP, language)
            ).shuffled()
    }

    return source
        .distinctBy { it.germanWord }
        .filter { it.options.size in 2..4 }
        .shuffled()
        .take(boundedCount)
        .map { q ->
            val opts = q.options.take(4)
            ChallengeQuestion(
                prompt = q.prompt.ifBlank {
                    when (language) {
                        AppLanguage.ARABIC -> "اختر الإجابة الصحيحة"
                        AppLanguage.FRENCH -> "Choisissez la bonne réponse"
                        AppLanguage.ENGLISH -> "Choose the best answer"
                    }
                },
                germanWord = q.germanWord.ifBlank { "Deutsch" },
                options = opts,
                correctIndex = q.correctIndex.coerceIn(0, opts.lastIndex).toLong(),
                explanation = q.explanation
            )
        }
}
