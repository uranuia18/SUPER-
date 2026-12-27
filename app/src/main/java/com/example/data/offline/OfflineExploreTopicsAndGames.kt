package com.example.data.offline

import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.QuizGameMode
import com.example.data.model.QuizGameQuestion
import com.example.data.model.TopicVocabDeck
import com.example.data.model.VocabItem

/**
 * Curated offline Topic Vocabulary decks (all 8 preset topics) and Quiz Game pools.
 * Works immediately with zero internet in both English and Arabic.
 */
object OfflineExploreTopicsAndGames {

    fun topicDeckFor(topicId: String, level: CefrLevel, language: AppLanguage): TopicVocabDeck? {
        val isAr = language == AppLanguage.ARABIC
        val (title, items) = when (topicId) {
            "school" -> (if (isAr) "أدوات المدرسة (Schulsachen)" else "School Things (Schulsachen)") to listOf(
                v("Buch", "das", "die Bücher", "book", "كتاب", "Das Buch liegt auf dem Tisch."),
                v("Heft", "das", "die Hefte", "notebook", "دفتر", "Ich schreibe die Übung ins Heft."),
                v("Stift", "der", "die Stifte", "pen / pencil", "قلم", "Hast du einen blauen Stift?"),
                v("Bleistift", "der", "die Bleistifte", "pencil", "قلم رصاص", "Ich zeichne mit dem Bleistift."),
                v("Radiergummi", "der", "die Radiergummis", "eraser", "ممحاة", "Wo ist mein Radiergummi?"),
                v("Lineal", "das", "die Lineale", "ruler", "مسطرة", "Das Lineal ist dreißig Zentimeter lang."),
                v("Schere", "die", "die Scheren", "scissors", "مقص", "Die Schere ist sehr scharf."),
                v("Rucksack", "der", "die Rucksäcke", "backpack", "حقيبة ظهر", "Mein Rucksack ist heute schwer."),
                v("Tafel", "die", "die Tafeln", "board / blackboard", "سبورة", "Der Lehrer schreibt an die Tafel."),
                v("Lehrer", "der", "die Lehrer", "teacher (m.)", "معلم", "Unser Lehrer erklärt gut."),
                v("Klassenzimmer", "das", "die Klassenzimmer", "classroom", "غرفة الصف", "Das Klassenzimmer ist hell."),
                v("Wörterbuch", "das", "die Wörterbücher", "dictionary", "قاموس", "Ich benutze ein Wörterbuch.")
            )

            "market" -> (if (isAr) "السوق والطعام (Markt & Essen)" else "Market & Food (Markt & Essen)") to listOf(
                v("Apfel", "der", "die Äpfel", "apple", "تفاحة", "Der rote Apfel ist süß."),
                v("Banane", "die", "die Bananen", "banana", "موزة", "Ich esse gern eine Banane."),
                v("Tomate", "die", "die Tomaten", "tomato", "طماطم", "Die Tomaten sind frisch."),
                v("Kartoffel", "die", "die Kartoffeln", "potato", "بطاطا", "Wir kochen heute Kartoffeln."),
                v("Brot", "das", "die Brote", "bread", "خبز", "Ein Vollkornbrot, bitte."),
                v("Käse", "der", "die Käse", "cheese", "جبن", "Der Käse kommt aus Bayern."),
                v("Milch", "die", null, "milk", "حليب", "Die Milch steht im Kühlschrank."),
                v("Ei", "das", "die Eier", "egg", "بيضة", "Ich kaufe sechs frische Eier."),
                v("Wasser", "das", null, "water", "ماء", "Eine Flasche Wasser, bitte."),
                v("Zucker", "der", null, "sugar", "سكر", "Ohne Zucker, danke."),
                v("Fleisch", "das", null, "meat", "لحم", "Kaufen wir heute Fleisch oder Fisch?"),
                v("Preis", "der", "die Preise", "price", "سعر", "Der Preis ist sehr fair.")
            )

            "home" -> (if (isAr) "المنزل والأثاث (Wohnung & Möbel)" else "Home & Furniture (Wohnung & Möbel)") to listOf(
                v("Haus", "das", "die Häuser", "house", "منزل", "Das Haus hat einen Garten."),
                v("Wohnung", "die", "die Wohnungen", "apartment", "شقة", "Unsere Wohnung ist gemütlich."),
                v("Küche", "die", "die Küchen", "kitchen", "مطبخ", "Wir kochen zusammen in der Küche."),
                v("Bett", "das", "die Betten", "bed", "سرير", "Das Bett ist sehr bequem."),
                v("Tisch", "der", "die Tische", "table", "طاولة", "Das Essen steht auf dem Tisch."),
                v("Stuhl", "der", "die Stühle", "chair", "كرسي", "Nimm bitte einen Stuhl."),
                v("Sofa", "das", "die Sofas", "sofa", "أريكة", "Am Abend sitzen wir auf dem Sofa."),
                v("Schrank", "der", "die Schränke", "wardrobe / cabinet", "خزانة", "Die Kleidung hängt im Schrank."),
                v("Lampe", "die", "die Lampen", "lamp", "مصباح", "Mach bitte die Lampe an."),
                v("Fenster", "das", "die Fenster", "window", "نافذة", "Ich öffne das Fenster."),
                v("Tür", "die", "die Türen", "door", "باب", "Die Tür ist geschlossen."),
                v("Schlüssel", "der", "die Schlüssel", "key", "مفتاح", "Hast du den Schlüssel dabei?")
            )

            "city" -> (if (isAr) "المدينة والمواصلات (Stadt & Verkehr)" else "City & Transport (Stadt & Verkehr)") to listOf(
                v("Bahnhof", "der", "die Bahnhöfe", "train station", "محطة قطار", "Der Zug fährt vom Bahnhof ab."),
                v("Zug", "der", "die Züge", "train", "قطار", "Der Zug hat fünf Minuten Verspätung."),
                v("Bus", "der", "die Busse", "bus", "حافلة", "Der Bus kommt gleich."),
                v("U-Bahn", "die", "die U-Bahnen", "subway", "مترو", "Die U-Bahn fährt alle fünf Minuten."),
                v("Straße", "die", "die Straßen", "street", "شارع", "Die Straße ist heute ruhig."),
                v("Brücke", "die", "die Brücken", "bridge", "جسر", "Wir gehen über die Brücke."),
                v("Ampel", "die", "die Ampeln", "traffic light", "إشارة مرور", "An der Ampel ist Rot."),
                v("Haltestelle", "die", "die Haltestellen", "stop", "موقف", "Die nächste Haltestelle ist Zentrum."),
                v("Apotheke", "die", "die Apotheken", "pharmacy", "صيدلية", "Die Apotheke ist gleich links."),
                v("Rathaus", "das", "die Rathäuser", "city hall", "مبنى البلدية", "Das Rathaus liegt am Marktplatz."),
                v("Fahrkarte", "die", "die Fahrkarten", "ticket", "تذكرة", "Eine Fahrkarte nach München, bitte."),
                v("Flughafen", "der", "die Flughäfen", "airport", "مطار", "Wir fahren zum Flughafen.")
            )

            "clothes" -> (if (isAr) "الملابس (Kleidung)" else "Clothes (Kleidung)") to listOf(
                v("Hemd", "das", "die Hemden", "shirt", "قميص", "Das weiße Hemd passt gut."),
                v("Hose", "die", "die Hosen", "pants / trousers", "بنطال", "Diese Hose ist zu lang."),
                v("Kleid", "das", "die Kleider", "dress", "فستان", "Sie trägt ein schönes Kleid."),
                v("Jacke", "die", "die Jacken", "jacket", "سترة", "Es ist kalt, zieh die Jacke an."),
                v("Mantel", "der", "die Mäntel", "coat", "معطف", "Mein Mantel ist warm."),
                v("Pullover", "der", "die Pullover", "sweater", "كنزة", "Der Pullover ist aus Wolle."),
                v("Schuh", "der", "die Schuhe", "shoe", "حذاء", "Die neuen Schuhe sind bequem."),
                v("Socke", "die", "die Socken", "sock", "جورب", "Wo ist meine zweite Socke?"),
                v("Mütze", "die", "die Mützen", "beanie / cap", "قبعة", "Im Winter trage ich eine Mütze."),
                v("Schal", "der", "die Schals", "scarf", "وشاح", "Der Schal hält den Hals warm."),
                v("Brille", "die", "die Brillen", "glasses", "نظارة", "Ich finde meine Brille nicht."),
                v("Tasche", "die", "die Taschen", "bag", "حقيبة", "Das Geld ist in der Tasche.")
            )

            "health" -> (if (isAr) "الجسم والصحة (Körper & Gesundheit)" else "Body & Health (Körper & Gesundheit)") to listOf(
                v("Kopf", "der", "die Köpfe", "head", "رأس", "Mir tut der Kopf weh."),
                v("Auge", "das", "die Augen", "eye", "عين", "Sie hat braune Augen."),
                v("Ohr", "das", "die Ohren", "ear", "أذن", "Er hat Ohrenschmerzen."),
                v("Nase", "die", "die Nasen", "nose", "أنف", "Meine Nase ist zu."),
                v("Mund", "der", "die Münder", "mouth", "فم", "Bitte öffnen Sie den Mund."),
                v("Hand", "die", "die Hände", "hand", "يد", "Wasch dir die Hände!"),
                v("Fuß", "der", "die Füße", "foot", "قدم", "Mein Fuß schmerzt."),
                v("Rücken", "der", "die Rücken", "back", "ظهر", "Langes Sitzen schadet dem Rücken."),
                v("Herz", "das", "die Herzen", "heart", "قلب", "Das Herz schlägt ruhig."),
                v("Arzt", "der", "die Ärzte", "doctor", "طبيب", "Ich gehe morgen zum Arzt."),
                v("Fieber", "das", null, "fever", "حمى / حرارة", "Das Kind hat hohes Fieber."),
                v("Medikament", "das", "die Medikamente", "medicine", "دواء", "Nehmen Sie das Medikament zweimal täglich.")
            )

            "work" -> (if (isAr) "العمل والمكتب (Arbeit & Büro)" else "Work & Office (Arbeit & Büro)") to listOf(
                v("Beruf", "der", "die Berufe", "profession", "مهنة", "Was sind Sie von Beruf?"),
                v("Büro", "das", "die Büros", "office", "مكتب", "Heute arbeite ich im Büro."),
                v("Chef", "der", "die Chefs", "boss", "مدير", "Mein Chef ruft gleich an."),
                v("Kollege", "der", "die Kollegen", "colleague", "زميل عمل", "Mein Kollege hilft mir oft."),
                v("Termin", "der", "die Termine", "appointment / meeting", "موعد", "Um zehn habe ich einen Termin."),
                v("Computer", "der", "die Computer", "computer", "حاسوب", "Der Computer ist sehr schnell."),
                v("Bildschirm", "der", "die Bildschirme", "screen", "شاشة", "Der Bildschirm ist groß."),
                v("Drucker", "der", "die Drucker", "printer", "طابعة", "Der Drucker hat kein Papier."),
                v("Vertrag", "der", "die Verträge", "contract", "عقد", "Ich unterschreibe den Vertrag."),
                v("Gehalt", "das", "die Gehälter", "salary", "راتب", "Das Gehalt kommt Ende des Monats."),
                v("Urlaub", "der", "die Urlaube", "vacation", "إجازة", "Im August nehme ich Urlaub."),
                v("Besprechung", "die", "die Besprechungen", "meeting", "اجتماع", "Die Besprechung dauert eine Stunde.")
            )

            "nature" -> (if (isAr) "الطبيعة والطقس (Natur & Wetter)" else "Nature & Weather (Natur & Wetter)") to listOf(
                v("Sonne", "die", null, "sun", "شمس", "Heute scheint die Sonne."),
                v("Regen", "der", null, "rain", "مطر", "Vergiss bei Regen den Schirm nicht."),
                v("Schnee", "der", null, "snow", "ثلج", "Im Winter fällt oft Schnee."),
                v("Wind", "der", "die Winde", "wind", "رياح", "Der Wind ist sehr stark."),
                v("Wolke", "die", "die Wolken", "cloud", "غيمة", "Am Himmel sind graue Wolken."),
                v("Baum", "der", "die Bäume", "tree", "شجرة", "Im Park stehen hohe Bäume."),
                v("Blume", "die", "die Blumen", "flower", "زهرة", "Die Blume duftet gut."),
                v("Fluss", "der", "die Flüsse", "river", "نهر", "Der Rhein ist ein langer Fluss."),
                v("Berg", "der", "die Berge", "mountain", "جبل", "Wir wandern in den Bergen."),
                v("Meer", "das", "die Meere", "sea", "بحر", "Im Sommer fahren wir ans Meer."),
                v("Wald", "der", "die Wälder", "forest", "غابة", "Der Wald ist ruhig und grün."),
                v("Himmel", "der", null, "sky", "سماء", "Der Himmel ist heute blau.")
            )

            else -> return null
        }

        val localizedItems = items.map { it.forLang(isAr) }
        return TopicVocabDeck(topicTitle = title, level = level, items = localizedItems)
    }

    fun matchPresetId(promptOrLabel: String): String? {
        val low = promptOrLabel.lowercase()
        return when {
            "school" in low || "schulsach" in low || "مدرسة" in low -> "school"
            "market" in low || "food" in low || "essen" in low || "سوق" in low || "طعام" in low -> "market"
            "home" in low || "furniture" in low || "wohnung" in low || "منزل" in low || "أثاث" in low -> "home"
            "city" in low || "transport" in low || "verkehr" in low || "مدينة" in low || "مواصلات" in low -> "city"
            "cloth" in low || "kleidung" in low || "ملابس" in low -> "clothes"
            "health" in low || "body" in low || "körper" in low || "صحة" in low || "جسم" in low -> "health"
            "work" in low || "office" in low || "büro" in low || "عمل" in low || "مكتب" in low -> "work"
            "nature" in low || "weather" in low || "wetter" in low || "طبيعة" in low || "طقس" in low -> "nature"
            else -> null
        }
    }

    fun quizRoundFor(mode: QuizGameMode, language: AppLanguage): List<QuizGameQuestion> =
        allQuizPoolFor(mode, language).shuffled().take(8)

    fun allQuizPoolFor(mode: QuizGameMode, language: AppLanguage): List<QuizGameQuestion> {
        val isAr = language == AppLanguage.ARABIC
        val pool = when (mode) {
            QuizGameMode.ARTICLE_RUSH -> listOf(
                artQ("Tisch", 0, "table", "طاولة", "der Tisch — masculine", "der Tisch — مذكر"),
                artQ("Lampe", 1, "lamp", "مصباح", "die Lampe — feminine", "die Lampe — مؤنث"),
                artQ("Buch", 2, "book", "كتاب", "das Buch — neuter", "das Buch — محايد"),
                artQ("Apfel", 0, "apple", "تفاحة", "der Apfel — masculine", "der Apfel — مذكر"),
                artQ("Zeitung", 1, "newspaper", "جريدة", "Words ending in -ung are always die!", "الكلمات المنتهية بـ -ung دائماً die!"),
                artQ("Mädchen", 2, "girl", "فتاة", "Words ending in -chen are always das!", "الكلمات المنتهية بـ -chen دائماً das!"),
                artQ("Bahnhof", 0, "train station", "محطة قطار", "der Bahnhof — masculine", "der Bahnhof — مذكر"),
                artQ("Schule", 1, "school", "مدرسة", "die Schule — feminine", "die Schule — مؤنث"),
                artQ("Fenster", 2, "window", "نافذة", "das Fenster — neuter", "das Fenster — محايد"),
                artQ("Schlüssel", 0, "key", "مفتاح", "der Schlüssel — masculine", "der Schlüssel — مذكر"),
                artQ("Küche", 1, "kitchen", "مطبخ", "die Küche — feminine", "die Küche — مؤنث"),
                artQ("Auto", 2, "car", "سيارة", "das Auto — neuter", "das Auto — محايد"),
                artQ("Freiheit", 1, "freedom", "حرية", "Words ending in -heit are always die!", "الكلمات المنتهية بـ -heit دائماً die!"),
                artQ("Kaffee", 0, "coffee", "قهوة", "der Kaffee — masculine", "der Kaffee — مذكر"),
                artQ("Brot", 2, "bread", "خبز", "das Brot — neuter", "das Brot — محايد"),
                artQ("Musik", 1, "music", "موسيقى", "die Musik — feminine", "die Musik — مؤنث"),
                artQ("Flughafen", 0, "airport", "مطار", "der Flughafen — masculine", "der Flughafen — مذكر"),
                artQ("Zimmer", 2, "room", "غرفة", "das Zimmer — neuter", "das Zimmer — محايد")
            )

            QuizGameMode.MEANING_MATCH -> listOf(
                meanQ("der Bahnhof", "train station", "محطة القطار", listOf("airport", "train station", "library", "bakery"), listOf("المطار", "محطة القطار", "المكتبة", "المخبز"), 1, "Der Zug kommt am Bahnhof an."),
                meanQ("pünktlich", "punctual / on time", "دقيق في الموعد", listOf("late", "punctual / on time", "expensive", "tired"), listOf("متأخر", "دقيق في الموعد", "غالي", "متعب"), 1, "Der Bus ist heute pünktlich."),
                meanQ("die Umwelt", "environment", "البيئة", listOf("weather", "street", "environment", "kitchen"), listOf("الطقس", "الشارع", "البيئة", "المطبخ"), 2, "Wir schützen die Umwelt."),
                meanQ("die Fahrkarte", "ticket", "تذكرة", listOf("map", "suitcase", "ticket", "seat"), listOf("خريطة", "حقيبة", "تذكرة", "مقعد"), 2, "Bitte zeigen Sie Ihre Fahrkarte."),
                meanQ("gemütlich", "cozy", "مريح ودافئ", listOf("loud", "cozy", "empty", "fast"), listOf("صاخب", "مريح ودافئ", "فارغ", "سريع"), 1, "Das Café ist sehr gemütlich."),
                meanQ("die Apotheke", "pharmacy", "الصيدلية", listOf("hospital", "school", "pharmacy", "bank"), listOf("المستشفى", "المدرسة", "الصيدلية", "البنك"), 2, "Das Medikament gibt es in der Apotheke."),
                meanQ("aufstehen", "to get up", "الاستيقاظ / النهوض", listOf("to sleep", "to get up", "to buy", "to travel"), listOf("النوم", "الاستيقاظ / النهوض", "الشراء", "السفر"), 1, "Ich stehe um sieben Uhr auf."),
                meanQ("das Wörterbuch", "dictionary", "قاموس", listOf("notebook", "ruler", "dictionary", "novel"), listOf("دفتر", "مسطرة", "قاموس", "رواية"), 2, "Das Wort steht im Wörterbuch."),
                meanQ("das Abenteuer", "adventure", "مغامرة", listOf("habit", "adventure", "address", "answer"), listOf("عادة", "مغامرة", "عنوان", "إجابة"), 1, "Die Reise war ein echtes Abenteuer."),
                meanQ("erklären", "to explain", "يشرح", listOf("to forget", "to explain", "to drive", "to pay"), listOf("ينسى", "يشرح", "يقود", "يدفع"), 1, "Können Sie das noch einmal erklären?")
            )

            QuizGameMode.TRIVIA_GAP -> listOf(
                gapQ("Ich fahre ___ dem Bus zur Arbeit.", listOf("mit", "nach", "bei", "von"), 0, "Choose the right preposition:", "اختر حرف الجر الصحيح:", "mit always takes Dativ (mit dem Bus).", "حرف mit يأخذ دائماً Dativ (mit dem Bus)."),
                gapQ("Wie heißt die Hauptstadt von Deutschland?", listOf("München", "Hamburg", "Berlin", "Köln"), 2, "Germany trivia:", "معلومة عن ألمانيا:", "Berlin is the capital of Germany.", "برلين هي عاصمة ألمانيا."),
                gapQ("Gestern ___ ich nach Köln gefahren.", listOf("habe", "bin", "werde", "war"), 1, "Perfekt auxiliary:", "الفعل المساعد في الماضي:", "fahren uses sein in Perfekt (ich bin gefahren).", "الفعل fahren يأخذ sein في الماضي."),
                gapQ("Ich lerne Deutsch, ___ es mir Spaß macht.", listOf("weil", "und", "oder", "aber"), 0, "Subordinate clause (verb at end):", "جملة فرعية (الفعل في النهاية):", "weil sends the conjugated verb to the end.", "weil تنقل الفعل إلى نهاية الجملة."),
                gapQ("Einwegflaschen haben oft ___ Pfand.", listOf("5 Cent", "25 Cent", "2 Euro", "1 Euro"), 1, "German everyday culture:", "الثقافة الألمانية اليومية:", "Plastic single-use bottles carry a 25 Cent Pfand.", "الزجاجات البلاستيكية عليها تأمين 25 سنت."),
                gapQ("Sie liest ___ Buch.", listOf("ein", "einen", "einer", "einem"), 0, "Akkusativ article:", "أداة المفعول به Akkusativ:", "Buch is neuter (das), so Akkusativ stays ein.", "Buch محايد (das) لذا يبقى ein."),
                gapQ("Ab 22 Uhr gilt in Deutschland oft ___.", listOf("Abendbrot", "Ruhezeit", "Ferien", "Urlaub"), 1, "Social etiquette:", "الإتيكيت في ألمانيا:", "Ruhezeit means quiet hours from 10 p.m. to 6 a.m.", "Ruhezeit تعني وقت الهدوء."),
                gapQ("Wir gehen morgen ___ Supermarkt.", listOf("in den", "in dem", "zu der", "auf die"), 0, "Direction (Wohin?):", "الاتجاه (إلى أين؟):", "Wohin? takes Akkusativ: in den Supermarkt.", "السؤال Wohin يأخذ Akkusativ: in den."),
                gapQ("Das Gegenteil von „schnell“ ist ___.", listOf("groß", "langsam", "kalt", "neu"), 1, "Opposites:", "الأضداد:", "schnell = fast, langsam = slow.", "schnell سريع، langsam بطيء."),
                gapQ("Er gibt ___ Kind einen Apfel.", listOf("das", "der", "dem", "den"), 2, "Dativ article:", "أداة Dativ:", "Kind is neuter (das) -> Dativ is dem.", "Kind محايد (das) وفي Dativ يصبح dem.")
            )
        }.map { it.build(isAr) }

        return pool
    }

    private data class LocalizedVocab(
        val german: String,
        val article: String?,
        val plural: String?,
        val en: String,
        val ar: String,
        val example: String
    ) {
        fun forLang(isAr: Boolean) = VocabItem(
            german = german,
            article = article,
            plural = plural,
            english = if (isAr) ar else en,
            partOfSpeech = if (isAr) "اسم" else "noun",
            exampleSentence = example
        )
    }

    private fun v(g: String, a: String?, p: String?, en: String, ar: String, ex: String) =
        LocalizedVocab(g, a, p, en, ar, ex)

    private data class RawQuizItem(
        val germanWord: String,
        val promptEn: String,
        val promptAr: String,
        val optionsEn: List<String>,
        val optionsAr: List<String>,
        val correctIndex: Int,
        val expEn: String,
        val expAr: String
    ) {
        fun build(isAr: Boolean) = QuizGameQuestion(
            id = "off_${germanWord.hashCode()}",
            prompt = if (isAr) promptAr else promptEn,
            germanWord = germanWord,
            options = if (isAr) optionsAr else optionsEn,
            correctIndex = correctIndex,
            explanation = if (isAr) expAr else expEn
        )
    }

    private fun artQ(word: String, idx: Int, en: String, ar: String, expEn: String, expAr: String) =
        RawQuizItem(word, en, ar, listOf("der", "die", "das"), listOf("der", "die", "das"), idx, expEn, expAr)

    private fun meanQ(word: String, en: String, ar: String, optsEn: List<String>, optsAr: List<String>, idx: Int, ex: String) =
        RawQuizItem(word, "What does this mean?", "ما معنى هذه الكلمة؟", optsEn, optsAr, idx, ex, ex)

    private fun gapQ(sentence: String, opts: List<String>, idx: Int, pEn: String, pAr: String, eEn: String, eAr: String) =
        RawQuizItem(sentence, pEn, pAr, opts, opts, idx, eEn, eAr)
}
