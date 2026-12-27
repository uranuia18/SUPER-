package com.example.data.model

enum class ExploreSection {
    READING,
    CULTURE,
    NEWS,
    QUIZ,
    TOPICS,
    FRIENDS
}

data class ReadingQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ReadingArticle(
    val title: String,
    val level: CefrLevel,
    val category: String,
    val dateLabel: String? = null,
    val germanText: String,
    val translation: String,
    val keyVocab: List<VocabItem>,
    val questions: List<ReadingQuestion>,
    val sourceNote: String? = null
)

enum class QuizGameMode {
    ARTICLE_RUSH,
    MEANING_MATCH,
    TRIVIA_GAP
}

data class QuizGameQuestion(
    val id: String,
    val prompt: String,
    val germanWord: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class TopicPreset(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val promptTopic: String,
    val germanHint: String
)

data class TopicVocabDeck(
    val topicTitle: String,
    val level: CefrLevel,
    val items: List<VocabItem>
)

data class ExploreTopicChip(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val promptTopic: String
)

val DefaultTopicPresets: List<TopicPreset> = listOf(
    TopicPreset(
        id = "school",
        labelEn = "School Things",
        labelAr = "أدوات المدرسة",
        promptTopic = "School things and classroom supplies (Schulsachen)",
        germanHint = "Schulsachen"
    ),
    TopicPreset(
        id = "market",
        labelEn = "Market & Food",
        labelAr = "السوق والطعام",
        promptTopic = "Market, groceries, fruits, vegetables and everyday food",
        germanHint = "Markt & Essen"
    ),
    TopicPreset(
        id = "home",
        labelEn = "Home & Furniture",
        labelAr = "المنزل والأثاث",
        promptTopic = "Home, rooms, kitchen items and furniture",
        germanHint = "Wohnung & Möbel"
    ),
    TopicPreset(
        id = "city",
        labelEn = "City & Transport",
        labelAr = "المدينة والمواصلات",
        promptTopic = "City places, directions and public transport",
        germanHint = "Stadt & Verkehr"
    ),
    TopicPreset(
        id = "clothes",
        labelEn = "Clothes",
        labelAr = "الملابس",
        promptTopic = "Clothes, shoes and everyday accessories",
        germanHint = "Kleidung"
    ),
    TopicPreset(
        id = "health",
        labelEn = "Body & Health",
        labelAr = "الجسم والصحة",
        promptTopic = "Body parts, pharmacy, doctor visit and health",
        germanHint = "Körper & Gesundheit"
    ),
    TopicPreset(
        id = "work",
        labelEn = "Work & Office",
        labelAr = "العمل والمكتب",
        promptTopic = "Professions, office tools and workplace nouns",
        germanHint = "Arbeit & Büro"
    ),
    TopicPreset(
        id = "nature",
        labelEn = "Nature & Weather",
        labelAr = "الطبيعة والطقس",
        promptTopic = "Weather, seasons, animals and nature",
        germanHint = "Natur & Wetter"
    )
)

val ReadingTopicChips: List<ExploreTopicChip> = listOf(
    ExploreTopicChip("daily", "Daily Life", "الحياة اليومية", "Everyday life in a German city"),
    ExploreTopicChip("cafe", "Café & Travel", "مقهى وسفر", "Ordering at a café or taking a train in Germany"),
    ExploreTopicChip("story", "Short Story", "قصة قصيرة", "A warm short story about friendship or a weekend trip"),
    ExploreTopicChip("work", "Work & Study", "العمل والدراسة", "University or office day in Germany"),
    ExploreTopicChip("dialog", "Dialogue", "حوار", "A natural realistic conversation between two people")
)

val CultureTopicChips: List<ExploreTopicChip> = listOf(
    ExploreTopicChip("traditions", "Traditions", "تقاليد وعادات", "German traditions like Kaffee und Kuchen, Pfand, or Verein"),
    ExploreTopicChip("food", "Food & Bakery", "الطعام والمخبز", "German bread culture, regional dishes and bakery life"),
    ExploreTopicChip("etiquette", "Etiquette", "الإتيكيت", "German social rules, punctuality, Du vs Sie and quiet hours (Ruhezeit)"),
    ExploreTopicChip("holidays", "Holidays", "الأعياد", "German festivals and holidays like Oktoberfest, Christmas markets, or Karneval"),
    ExploreTopicChip("cities", "Cities & History", "المدن والتاريخ", "Interesting facts about German cities, regions and landmarks")
)

val NewsFocusChips: List<ExploreTopicChip> = listOf(
    ExploreTopicChip("germany", "Germany", "ألمانيا", "Germany top news today"),
    ExploreTopicChip("world", "World", "العالم", "Top world news today"),
    ExploreTopicChip("tech", "Tech & Science", "تقنية وعلوم", "Science and technology news today"),
    ExploreTopicChip("sport", "Sports", "الرياضة", "German and European sports news today")
)
