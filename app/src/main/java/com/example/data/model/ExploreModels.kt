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
    val labelFr: String,
    val labelAr: String,
    val promptTopic: String,
    val germanHint: String
) {
    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }
}

data class TopicVocabDeck(
    val topicTitle: String,
    val level: CefrLevel,
    val items: List<VocabItem>
)

data class ExploreTopicChip(
    val id: String,
    val labelEn: String,
    val labelFr: String,
    val labelAr: String,
    val promptTopic: String
) {
    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }
}

val DefaultTopicPresets: List<TopicPreset> = listOf(
    TopicPreset(
        id = "school",
        labelEn = "School Things",
        labelFr = "Affaires scolaires",
        labelAr = "أدوات المدرسة",
        promptTopic = "School things and classroom supplies (Schulsachen)",
        germanHint = "Schulsachen"
    ),
    TopicPreset(
        id = "market",
        labelEn = "Market & Food",
        labelFr = "Marché & Cuisine",
        labelAr = "السوق والطعام",
        promptTopic = "Market, groceries, fruits, vegetables and everyday food",
        germanHint = "Markt & Essen"
    ),
    TopicPreset(
        id = "home",
        labelEn = "Home & Furniture",
        labelFr = "Maison & Meubles",
        labelAr = "المنزل والأثاث",
        promptTopic = "Home, rooms, kitchen items and furniture",
        germanHint = "Wohnung & Möbel"
    ),
    TopicPreset(
        id = "city",
        labelEn = "City & Transport",
        labelFr = "Ville & Transports",
        labelAr = "المدينة والمواصلات",
        promptTopic = "City places, directions and public transport",
        germanHint = "Stadt & Verkehr"
    ),
    TopicPreset(
        id = "clothes",
        labelEn = "Clothes",
        labelFr = "Vêtements",
        labelAr = "الملابس",
        promptTopic = "Clothes, shoes and everyday accessories",
        germanHint = "Kleidung"
    ),
    TopicPreset(
        id = "health",
        labelEn = "Body & Health",
        labelFr = "Corps & Santé",
        labelAr = "الجسم والصحة",
        promptTopic = "Body parts, pharmacy, doctor visit and health",
        germanHint = "Körper & Gesundheit"
    ),
    TopicPreset(
        id = "work",
        labelEn = "Work & Office",
        labelFr = "Travail & Bureau",
        labelAr = "العمل والمكتب",
        promptTopic = "Professions, office tools and workplace nouns",
        germanHint = "Arbeit & Büro"
    ),
    TopicPreset(
        id = "nature",
        labelEn = "Nature & Weather",
        labelFr = "Nature & Météo",
        labelAr = "الطبيعة والطقس",
        promptTopic = "Weather, seasons, animals and nature",
        germanHint = "Natur & Wetter"
    )
)

val ReadingTopicChips: List<ExploreTopicChip> = listOf(
    ExploreTopicChip("daily", "Daily Life", "Vie quotidienne", "الحياة اليومية", "Everyday life in a German city"),
    ExploreTopicChip("cafe", "Café & Travel", "Café & Voyage", "مقهى وسفر", "Ordering at a café or taking a train in Germany"),
    ExploreTopicChip("story", "Short Story", "Nouvelle", "قصة قصيرة", "A warm short story about friendship or a weekend trip"),
    ExploreTopicChip("work", "Work & Study", "Travail & Études", "العمل والدراسة", "University or office day in Germany"),
    ExploreTopicChip("dialog", "Dialogue", "Dialogue", "حوار", "A natural realistic conversation between two people")
)

val CultureTopicChips: List<ExploreTopicChip> = listOf(
    ExploreTopicChip("traditions", "Traditions", "Traditions", "تقاليد وعادات", "German traditions like Kaffee und Kuchen, Pfand, or Verein"),
    ExploreTopicChip("food", "Food & Bakery", "Cuisine & Boulangerie", "الطعام والمخبز", "German bread culture, regional dishes and bakery life"),
    ExploreTopicChip("etiquette", "Etiquette", "Savoir-vivre", "الإتيكيت", "German social rules, punctuality, Du vs Sie and quiet hours (Ruhezeit)"),
    ExploreTopicChip("holidays", "Holidays", "Fêtes", "الأعياد", "German festivals and holidays like Oktoberfest, Christmas markets, or Karneval"),
    ExploreTopicChip("cities", "Cities & History", "Villes & Histoire", "المدن والتاريخ", "Interesting facts about German cities, regions and landmarks")
)

val NewsFocusChips: List<ExploreTopicChip> = listOf(
    ExploreTopicChip("germany", "Germany", "Allemagne", "ألمانيا", "Germany top news today"),
    ExploreTopicChip("world", "World", "Monde", "العالم", "Top world news today"),
    ExploreTopicChip("tech", "Tech & Science", "Tech & Science", "تقنية وعلوم", "Science and technology news today"),
    ExploreTopicChip("sport", "Sports", "Sports", "الرياضة", "German and European sports news today")
)
