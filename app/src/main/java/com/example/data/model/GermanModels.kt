package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LevelA1
import com.example.ui.theme.LevelA2
import com.example.ui.theme.LevelB1
import com.example.ui.theme.LevelB2
import com.example.ui.theme.LevelC1
import com.example.ui.theme.LevelC2

enum class CefrLevel(
    val code: String,
    val label: String,
    val shortDesc: String,
    val usesGermanExplanationsByDefault: Boolean,
    val accentColor: Color,
    val suggestedTopics: List<String>
) {
    A1(
        code = "A1",
        label = "Beginner",
        shortDesc = "Core grammar & everyday phrases",
        usesGermanExplanationsByDefault = false,
        accentColor = LevelA1,
        suggestedTopics = listOf(
            "Dativ prepositions",
            "Nominativ vs Akkusativ",
            "Separable verbs",
            "Modal verbs (können, müssen)"
        )
    ),
    A2(
        code = "A2",
        label = "Elementary",
        shortDesc = "Past tense & sentence structure",
        usesGermanExplanationsByDefault = false,
        accentColor = LevelA2,
        suggestedTopics = listOf(
            "Perfekt with sein and haben",
            "Two-way prepositions",
            "Comparative & superlative",
            "Nebensatz with weil & dass"
        )
    ),
    B1(
        code = "B1",
        label = "Intermediate",
        shortDesc = "Nuance, connectors & passive",
        usesGermanExplanationsByDefault = false,
        accentColor = LevelB1,
        suggestedTopics = listOf(
            "Relative clauses",
            "Präteritum vs Perfekt",
            "Passiv (Vorgangspassiv)",
            "Verbs with prepositions"
        )
    ),
    B2(
        code = "B2",
        label = "Upper-Intermediate",
        shortDesc = "Simple German + English toggle",
        usesGermanExplanationsByDefault = true,
        accentColor = LevelB2,
        suggestedTopics = listOf(
            "Konjunktiv II in the past",
            "Nominalisierung",
            "Genitiv prepositions",
            "N-Deklination"
        )
    ),
    C1(
        code = "C1",
        label = "Advanced",
        shortDesc = "Simple German + English toggle",
        usesGermanExplanationsByDefault = true,
        accentColor = LevelC1,
        suggestedTopics = listOf(
            "Konjunktiv I (indirect speech)",
            "Participial attributes",
            "Zustandspassiv vs Vorgangspassiv",
            "Modal particles (doch, halt, eben)"
        )
    ),
    C2(
        code = "C2",
        label = "Mastery",
        shortDesc = "Simple German + English toggle",
        usesGermanExplanationsByDefault = true,
        accentColor = LevelC2,
        suggestedTopics = listOf(
            "Stilmittel & register shifts",
            "Funktionsverbgefüge",
            "Subjunctive nuance in essays",
            "Idiomatic word order (Vorfeld)"
        )
    );

    companion object {
        fun fromCode(code: String): CefrLevel =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: A1
    }
}

enum class ExerciseType(val displayName: String) {
    MULTIPLE_CHOICE("Multiple Choice"),
    FILL_IN_BLANK("Fill in the Blank"),
    WORD_ORDER("Word Order"),
    TRANSLATION("Translation"),
    SHORT_WRITING("Short Writing");

    companion object {
        fun fromString(raw: String): ExerciseType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: MULTIPLE_CHOICE
    }
}

data class GrammarTable(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

data class GrammarRule(
    val title: String,
    val explanationEn: String,
    val explanationDe: String? = null,
    val tables: List<GrammarTable> = emptyList(),
    val exceptions: List<String> = emptyList(),
    val memoryTips: List<String> = emptyList()
)

data class LessonExample(
    val german: String,
    val highlight: String,
    val english: String,
    val note: String
)

data class CommonMistake(
    val wrong: String,
    val correct: String,
    val explanationEn: String,
    val explanationDe: String? = null
)

data class VocabItem(
    val german: String,
    val article: String? = null,
    val plural: String? = null,
    val english: String,
    val partOfSpeech: String,
    val exampleSentence: String = ""
)

data class Exercise(
    val id: String,
    val type: ExerciseType,
    val prompt: String,
    val options: List<String> = emptyList(),
    val scrambledWords: List<String> = emptyList(),
    val correctAnswer: String,
    val acceptedAnswers: List<String> = emptyList(),
    val explanationEn: String,
    val explanationDe: String? = null,
    val hint: String? = null
)

data class LessonContent(
    val title: String,
    val level: CefrLevel,
    val detectedLevel: CefrLevel? = null,
    val levelMismatchNote: String? = null,
    val summaryEn: String,
    val summaryDe: String? = null,
    val rules: List<GrammarRule>,
    val examples: List<LessonExample>,
    val commonMistakes: List<CommonMistake>,
    val vocabulary: List<VocabItem>,
    val exercises: List<Exercise>,
    val isSampleResponse: Boolean = true,
    val validationPassed: Boolean = true,
    val validationNotes: List<String> = emptyList()
)

data class ExerciseEvaluation(
    val isCorrect: Boolean,
    val feedbackEn: String,
    val feedbackDe: String? = null,
    val suggestedVersion: String,
    val acceptedReason: String? = null,
    val isSampleEvaluation: Boolean = true
)

data class LessonSummary(
    val id: Long,
    val title: String,
    val topic: String,
    val level: CefrLevel,
    val detectedLevel: CefrLevel?,
    val bestScorePercent: Int?,
    val exerciseCount: Int,
    val attemptsCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val isSampleResponse: Boolean
)

data class LevelStats(
    val level: CefrLevel,
    val lessonCount: Int,
    val completedCount: Int,
    val averageScorePercent: Int?
)

data class WeakTopic(
    val lessonId: Long,
    val topic: String,
    val level: CefrLevel,
    val scorePercent: Int?,
    val mistakeCount: Int
)

data class StudyActivityDay(
    val dateKey: String,
    val dayLabel: String,
    val actionsCount: Int
)

data class PronunciationAttemptSummary(
    val id: Long,
    val sentence: String,
    val accuracyScore: Int,
    val intonationScore: Int,
    val fluencyLabel: String,
    val intonationLabel: String,
    val mistakeCount: Int,
    val level: CefrLevel,
    val createdAt: Long
)

data class PronunciationTrendSnapshot(
    val totalRecordings: Int = 0,
    val averageAccuracy: Int? = null,
    val averageIntonation: Int? = null,
    val recentAttempts: List<PronunciationAttemptSummary> = emptyList()
)

data class ProgressSnapshot(
    val currentStreak: Int,
    val totalLessons: Int,
    val completedLessons: Int,
    val averageScorePercent: Int?,
    val masteredReviews: Int,
    val dueReviews: Int,
    val levelStats: List<LevelStats>,
    val weakTopics: List<WeakTopic>,
    val recentDays: List<StudyActivityDay>,
    val todayActionsCount: Int = 0,
    val pronunciationStats: PronunciationTrendSnapshot = PronunciationTrendSnapshot()
)

data class ReviewCardItem(
    val id: Long,
    val lessonId: Long,
    val lessonTopic: String,
    val level: CefrLevel,
    val exercise: Exercise,
    val lastUserAnswer: String,
    val wrongCount: Int,
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val nextReviewAt: Long,
    val isMastered: Boolean
)

data class SavedVocabCard(
    val id: String,
    val vocab: VocabItem,
    val sourceLabel: String,
    val sourceType: String,
    val level: CefrLevel,
    val wordKey: String = "${vocab.article.orEmpty().trim().lowercase()}_${vocab.german.trim().lowercase()}",
    val isMastered: Boolean = false,
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val nextReviewAt: Long = 0L,
    val stillLearningCount: Int = 0,
    val isCustom: Boolean = false
)

data class ChatMessageItem(
    val id: Long,
    val lessonId: Long,
    val isUser: Boolean,
    val content: String,
    val isSampleResponse: Boolean,
    val createdAt: Long
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val shortBadge: String,
    val isRtl: Boolean
) {
    ENGLISH("en", "English", "EN", isRtl = false),
    FRENCH("fr", "Français", "FR", isRtl = false),
    ARABIC("ar", "العربية", "ع", isRtl = true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

data class SpeakingMistake(
    val heard: String,
    val expected: String,
    val category: String,
    val tip: String
)

data class SpeakingEvaluation(
    val transcript: String,
    val accuracyScore: Int,
    val fluencyLabel: String,
    val summaryFeedback: String,
    val correctedSentence: String,
    val mistakes: List<SpeakingMistake>,
    val isMatch: Boolean,
    val intonationScore: Int = 0,
    val intonationLabel: String = "",
    val intonationFeedback: String = "",
    val stressTip: String = ""
)

data class AiAudioResult(
    val bytes: ByteArray,
    val mimeType: String
)

enum class AiVoiceOption(
    val voiceName: String,
    val labelEn: String,
    val labelFr: String,
    val labelAr: String
) {
    KORE("Kore", "Kore", "Kore", "كوري"),
    PUCK("Puck", "Puck", "Puck", "باك"),
    CHARON("Charon", "Charon", "Charon", "شارون"),
    AOEDE("Aoede", "Aoede", "Aoede", "أويدي"),
    FENRIR("Fenrir", "Fenrir", "Fenrir", "فنرير");

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }
}

fun defaultSpeakingSentencesFor(level: CefrLevel): List<String> = when (level) {
    CefrLevel.A1 -> listOf(
        "Ich komme aus Deutschland und wohne jetzt in Berlin.",
        "Entschuldigung, wie viel kostet dieses Buch bitte?",
        "Am Wochenende gehe ich mit meinen Freunden ins Kino."
    )
    CefrLevel.A2 -> listOf(
        "Gestern bin ich früh aufgestanden und mit dem Zug gefahren.",
        "Weil es heute regnet, bleibe ich lieber zu Hause.",
        "Kannst du mir bitte sagen, wo der nächste Bahnhof ist?"
    )
    CefrLevel.B1 -> listOf(
        "Obwohl ich wenig Zeit hatte, habe ich das Projekt pünktlich abgeschlossen.",
        "Das Buch, das du mir empfohlen hast, hat mir sehr gut gefallen.",
        "Wenn ich mehr Deutsch sprechen würde, wäre ich im Alltag sicherer."
    )
    CefrLevel.B2 -> listOf(
        "Hätte ich früher davon gewusst, hätte ich eine andere Entscheidung getroffen.",
        "Die zunehmende Digitalisierung stellt viele Unternehmen vor neue Herausforderungen.",
        "Trotz der schwierigen Umstände gelang es dem Team, eine Lösung zu finden."
    )
    CefrLevel.C1 -> listOf(
        "Es wird häufig behauptet, dass die Vereinbarkeit von Beruf und Familie verbessert werden müsse.",
        "Die im letzten Jahr verabschiedete Reform wird voraussichtlich langfristige Folgen haben.",
        "Er hat den Vorschlag doch eigentlich nur aus Höflichkeit angenommen."
    )
    CefrLevel.C2 -> listOf(
        "Nichtsdestotrotz bleibt die Frage, inwieweit technologischer Fortschritt gesellschaftlichen Wandel bedingt.",
        "Aufgrund der vielschichtigen Argumentation lässt sich kein eindeutiges Urteil fällen.",
        "Kaum hatte die Rednerin ihre Ausführungen beendet, entbrannte eine hitzige Debatte."
    )
}

enum class AppDestination(val label: String) {
    HOME("Home"),
    LIBRARY("Lessons"),
    EXPLORE("Explore"),
    SPEAK("Speak"),
    REVIEW("Review"),
    PROGRESS("Progress")
}
