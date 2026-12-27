package com.example.data.offline

import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ExploreSection
import com.example.data.model.ReadingArticle
import com.example.data.model.ReadingQuestion
import com.example.data.model.VocabItem

/**
 * Curated, accurate offline starter library for Reading Texts and General Culture.
 * Always works without internet in both English and Arabic.
 */
object OfflineExploreArticles {

    fun readingTexts(language: AppLanguage): List<ReadingArticle> {
        val isAr = language == AppLanguage.ARABIC
        return listOf(
            ReadingArticle(
                title = "Ein Morgen in Berlin",
                level = CefrLevel.A1,
                category = if (isAr) "الحياة اليومية" else "Daily Life",
                germanText = "Anna wohnt in Berlin. Jeden Morgen steht sie um sieben Uhr auf. Sie trinkt eine Tasse Kaffee und isst ein frisches Brötchen mit Käse.\n\nDanach fährt sie mit der U-Bahn zur Arbeit. Im Büro begrüßt sie ihre Kollegen freundlich. Am Nachmittag lernt Anna Deutsch in einem Sprachkurs.",
                translation = if (isAr) {
                    "تعيش آنا في برلين. كل صباح تستيقظ في الساعة السابعة. تشرب فنجان قهوة وتأكل قطعة خبز طازجة مع الجبن.\n\nبعد ذلك تذهب بالمترو إلى العمل. في المكتب تُحيّي زملاءها بلطف. وفي فترة بعد الظهر تتعلّم آنا اللغة الألمانية في دورة لغة."
                } else {
                    "Anna lives in Berlin. Every morning she wakes up at seven o'clock. She drinks a cup of coffee and eats a fresh bread roll with cheese.\n\nAfterwards she takes the subway to work. At the office she greets her colleagues warmly. In the afternoon Anna learns German in a language course."
                },
                keyVocab = listOf(
                    VocabItem("Morgen", "der", "die Morgen", if (isAr) "الصباح" else "morning", "noun", "Jeden Morgen trinke ich Kaffee."),
                    VocabItem("Tasse", "die", "die Tassen", if (isAr) "فنجان / كوب" else "cup", "noun", "Eine Tasse Kaffee, bitte."),
                    VocabItem("Brötchen", "das", "die Brötchen", if (isAr) "قطعة خبز صغيرة" else "bread roll", "noun", "Das Brötchen ist frisch."),
                    VocabItem("U-Bahn", "die", "die U-Bahnen", if (isAr) "المترو" else "subway", "noun", "Sie fährt mit der U-Bahn."),
                    VocabItem("Büro", "das", "die Büros", if (isAr) "المكتب" else "office", "noun", "Anna arbeitet im Büro.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "r_a1_1",
                        question = if (isAr) "متى تستيقظ آنا؟" else "When does Anna wake up?",
                        options = if (isAr) listOf("الساعة السادسة", "الساعة السابعة", "الساعة الثامنة")
                        else listOf("At 6:00", "At 7:00", "At 8:00"),
                        correctIndex = 1,
                        explanation = if (isAr) "النص يقول: um sieben Uhr." else "The text says: um sieben Uhr."
                    ),
                    ReadingQuestion(
                        id = "r_a1_2",
                        question = if (isAr) "كيف تذهب إلى العمل؟" else "How does she go to work?",
                        options = if (isAr) listOf("بالدراجة", "بالمترو", "بالحافلة")
                        else listOf("By bike", "By subway (U-Bahn)", "By bus"),
                        correctIndex = 1,
                        explanation = if (isAr) "Sie fährt mit der U-Bahn." else "Sie fährt mit der U-Bahn."
                    ),
                    ReadingQuestion(
                        id = "r_a1_3",
                        question = if (isAr) "ماذا تفعل بعد الظهر؟" else "What does she do in the afternoon?",
                        options = if (isAr) listOf("تتعلّم الألمانية", "تطبخ العشاء", "تنام")
                        else listOf("Learns German", "Cooks dinner", "Sleeps"),
                        correctIndex = 0,
                        explanation = if (isAr) "تتعلّم الألمانية في دورة لغة." else "She learns German in a language course."
                    )
                )
            ),
            ReadingArticle(
                title = "Auf dem Wochenmarkt",
                level = CefrLevel.A2,
                category = if (isAr) "السوق والتسوق" else "Market & Life",
                germanText = "Am Samstag gehen Lukas und seine Schwester zum Wochenmarkt in der Altstadt. Dort gibt es frisches Obst, Gemüse, Käse und Blumen aus der Region.\n\nLukas kauft zwei Kilo Äpfel und einen Bund Karotten. Seine Schwester möchte lieber Erdbeeren und ein Stück Kuchen mitnehmen. Zum Schluss bezahlen sie an der Kasse und gehen zufrieden nach Hause.",
                translation = if (isAr) {
                    "يوم السبت يذهب لوكاس وأخته إلى السوق الأسبوعي في البلدة القديمة. هناك توجد فواكه وخضروات وأجبان وزهور طازجة من المنطقة.\n\nيشتري لوكاس كيلوغرامين من التفاح وحزمة جزر. وتفضل أخته أخذ الفراولة وقطعة كعك. في النهاية يدفعان الحساب ويعودان إلى المنزل مسرورَين."
                } else {
                    "On Saturday Lukas and his sister go to the weekly market in the old town. There they find fresh fruit, vegetables, cheese, and flowers from the region.\n\nLukas buys two kilos of apples and a bunch of carrots. His sister prefers to take strawberries and a piece of cake. In the end they pay and head home happily."
                },
                keyVocab = listOf(
                    VocabItem("Wochenmarkt", "der", "die Wochenmärkte", if (isAr) "السوق الأسبوعي" else "weekly market", "noun", "Der Wochenmarkt ist am Samstag."),
                    VocabItem("Obst", "das", null, if (isAr) "فواكه" else "fruit", "noun", "Frisches Obst schmeckt gut."),
                    VocabItem("Gemüse", "das", null, if (isAr) "خضروات" else "vegetables", "noun", "Wir kaufen oft Gemüse."),
                    VocabItem("Apfel", "der", "die Äpfel", if (isAr) "تفاحة" else "apple", "noun", "Ich nehme zwei Kilo Äpfel."),
                    VocabItem("Erdbeere", "die", "die Erdbeeren", if (isAr) "فراولة" else "strawberry", "noun", "Die Erdbeeren sind sehr süß.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "r_a2_1",
                        question = if (isAr) "أين يوجد السوق الأسبوعي؟" else "Where is the weekly market?",
                        options = if (isAr) listOf("في المطار", "في البلدة القديمة", "في الجامعة")
                        else listOf("At the airport", "In the old town", "At the university"),
                        correctIndex = 1,
                        explanation = if (isAr) "in der Altstadt تعني في البلدة القديمة." else "in der Altstadt means in the old town."
                    ),
                    ReadingQuestion(
                        id = "r_a2_2",
                        question = if (isAr) "ماذا اشترى لوكاس؟" else "What did Lukas buy?",
                        options = if (isAr) listOf("تفاحاً وجزراً", "فراولة وكعكاً", "خبزاً وزهوراً")
                        else listOf("Apples and carrots", "Strawberries and cake", "Bread and flowers"),
                        correctIndex = 0,
                        explanation = if (isAr) "اشترى كيلوغرامين من التفاح وحزمة جزر." else "He bought two kilos of apples and a bunch of carrots."
                    )
                )
            ),
            ReadingArticle(
                title = "Ein Wochenende in den Alpen",
                level = CefrLevel.B1,
                category = if (isAr) "سفر وطبيعة" else "Travel",
                germanText = "Obwohl das Wetter am Freitag noch ziemlich regnerisch war, beschlossen Miriam und Tobias, am Samstag früh in die bayerischen Alpen zu fahren. Sie hatten sich eine einfache Wanderroute ausgesucht, die an einem klaren Bergsee vorbeiführte.\n\nAls sie endlich am Gipfel ankamen, schien die Sonne warm über den Wolken. Die Aussicht war so beeindruckend, dass sie eine lange Pause machten, Fotos aufnahmen und ihre belegten Brote aßen. Am Sonntagabend fuhren sie müde, aber glücklich mit dem Zug zurück.",
                translation = if (isAr) {
                    "رغم أن الطقس كان ماطراً يوم الجمعة، قررت ميريام وتوبياس السفر صباح السبت إلى جبال الألب البافارية. اختارا مسار مشي بسيط يمر بجانب بحيرة جبلية صافية.\n\nوعندما وصلا أخيراً إلى القمة، أشرقت الشمس دافئة فوق الغيوم. كان المنظر مدهشاً لدرجة أنهما أخذا استراحة طويلة والتقطا صوراً وأكلا شطائرهما. وفي مساء الأحد عادا بالقطار متعبَين لكن سعيدَين."
                } else {
                    "Although the weather was still rather rainy on Friday, Miriam and Tobias decided to drive to the Bavarian Alps early on Saturday. They had chosen an easy hiking route passing by a clear mountain lake.\n\nWhen they finally reached the summit, the sun shone warmly above the clouds. The view was so impressive that they took a long break, snapped photos, and ate their sandwiches. On Sunday evening they returned tired but happy by train."
                },
                keyVocab = listOf(
                    VocabItem("Wanderroute", "die", "die Wanderrouten", if (isAr) "مسار مشي" else "hiking route", "noun", "Die Wanderroute ist gut markiert."),
                    VocabItem("Bergsee", "der", "die Bergseen", if (isAr) "بحيرة جبلية" else "mountain lake", "noun", "Der Bergsee ist eiskalt."),
                    VocabItem("Gipfel", "der", "die Gipfel", if (isAr) "قمة الجبل" else "summit", "noun", "Auf dem Gipfel ist die Luft klar."),
                    VocabItem("Aussicht", "die", "die Aussichten", if (isAr) "إطلالة / منظر" else "view", "noun", "Die Aussicht ist fantastisch."),
                    VocabItem("Pause", "die", "die Pausen", if (isAr) "استراحة" else "break", "noun", "Wir machen eine kurze Pause.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "r_b1_1",
                        question = if (isAr) "كيف كان الطقس يوم الجمعة؟" else "How was the weather on Friday?",
                        options = if (isAr) listOf("مشمساً وحاراً", "ماطراً", "مثلجاً")
                        else listOf("Sunny and hot", "Rainy", "Snowy"),
                        correctIndex = 1,
                        explanation = if (isAr) "regnerisch تعني ماطر." else "regnerisch means rainy."
                    ),
                    ReadingQuestion(
                        id = "r_b1_2",
                        question = if (isAr) "كيف عادا إلى المنزل مساء الأحد؟" else "How did they return home on Sunday evening?",
                        options = if (isAr) listOf("بالقطار", "بالسيارة", "بالطائرة")
                        else listOf("By train", "By car", "By plane"),
                        correctIndex = 0,
                        explanation = if (isAr) "mit dem Zug zurück تعني العودة بالقطار." else "mit dem Zug zurück means back by train."
                    )
                )
            ),
            ReadingArticle(
                title = "Homeoffice und neue Arbeitswelten",
                level = CefrLevel.B2,
                category = if (isAr) "العمل والمجتمع" else "Work & Society",
                germanText = "In den vergangenen Jahren hat sich die Arbeitswelt in Deutschland spürbar verändert. Immer mehr Unternehmen bieten ihren Beschäftigten hybride Modelle an, bei denen man einige Tage pro Woche von zu Hause aus arbeitet und an anderen Tagen ins Büro kommt.\n\nWährend Befürworter vor allem die gesparte Pendelzeit und die bessere Vereinbarkeit von Beruf und Familie loben, weisen Kritiker darauf hin, dass der informelle Austausch im Team leiden könne. Entscheidend bleibt daher eine klare Kommunikation, damit Vertrauen und Effizienz gleichermaßen erhalten bleiben.",
                translation = if (isAr) {
                    "شهد سوق العمل في ألمانيا تغيّراً ملموساً خلال السنوات الماضية. وتقدّم شركات متزايدة لموظفيها نماذج عمل هجينة تجمع بين العمل من المنزل لبضعة أيام والذهاب إلى المكتب في أيام أخرى.\n\nوبينما يشيد المؤيدون بتوفير وقت التنقّل وتحسين التوازن بين العمل والأسرة، يشير المنتقدون إلى أن التواصل غير الرسمي داخل الفريق قد يتأثر. لذلك يظل التواصل الواضح عاملاً حاسماً للحفاظ على الثقة والكفاءة معاً."
                } else {
                    "In recent years the world of work in Germany has noticeably changed. More and more companies offer hybrid models where employees work from home several days a week and come to the office on others.\n\nWhile supporters praise the saved commuting time and better work-life balance, critics point out that informal team exchange can suffer. Clear communication therefore remains crucial so trust and efficiency are maintained equally."
                },
                keyVocab = listOf(
                    VocabItem("Unternehmen", "das", "die Unternehmen", if (isAr) "شركة / مؤسسة" else "company", "noun", "Das Unternehmen wächst schnell."),
                    VocabItem("Pendelzeit", "die", "die Pendelzeiten", if (isAr) "وقت التنقّل للعمل" else "commuting time", "noun", "Im Homeoffice spare ich Pendelzeit."),
                    VocabItem("Vereinbarkeit", "die", null, if (isAr) "التوفيق / التوازن" else "compatibility / balance", "noun", "Die Vereinbarkeit von Beruf und Familie."),
                    VocabItem("Austausch", "der", null, if (isAr) "تبادل / تواصل" else "exchange", "noun", "Der Austausch im Team ist wichtig.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "r_b2_1",
                        question = if (isAr) "ما أبرز ميزة يذكرها مؤيدو العمل الهجين؟" else "What benefit do supporters praise?",
                        options = if (isAr) listOf("رواتب مضاعفة", "توفير وقت التنقّل", "إلغاء الاجتماعات")
                        else listOf("Double salaries", "Saved commuting time", "No meetings"),
                        correctIndex = 1,
                        explanation = if (isAr) "يشيدون بـ die gesparte Pendelzeit." else "They praise die gesparte Pendelzeit."
                    ),
                    ReadingQuestion(
                        id = "r_b2_2",
                        question = if (isAr) "ما التحدي الذي يشير إليه المنتقدون؟" else "What concern do critics raise?",
                        options = if (isAr) listOf("ضعف التواصل غير الرسمي في الفريق", "ارتفاع أسعار القهوة", "قلة الإجازات")
                        else listOf("Informal team exchange may suffer", "Higher coffee prices", "Fewer holidays"),
                        correctIndex = 0,
                        explanation = if (isAr) "der informelle Austausch im Team leiden könne." else "Informal team exchange may suffer."
                    )
                )
            ),
            ReadingArticle(
                title = "Mehrsprachigkeit als Bereicherung",
                level = CefrLevel.C1,
                category = if (isAr) "اللغة والتعليم" else "Language",
                germanText = "Dass das Erlernen mehrerer Sprachen weit über bloße Nützlichkeit hinausgeht, belegen zahlreiche sprachwissenschaftliche Studien. Wer regelmäßig zwischen verschiedenen Sprachsystemen wechselt, trainiert nicht nur sein Arbeitsgedächtnis, sondern entwickelt häufig auch eine ausgeprägte Sensibilität für kulturelle Zwischentöne.\n\nIm Alltag bedeutet dies jedoch keineswegs, dass jede Sprache fehlerfrei beherrscht werden müsste. Vielmehr liegt die eigentliche Stärke darin, Missverständnisse souverän zu klären, Perspektiven zu wechseln und sich in neuen Kontexten neugierig auszudrücken.",
                translation = if (isAr) {
                    "تُثبت دراسات لغوية عديدة أن تعلّم أكثر من لغة يتجاوز بكثير مجرد المنفعة العملية. فكل من يتنقّل بانتظام بين أنظمة لغوية مختلفة لا يدرّب ذاكرته العاملة فحسب، بل يطوّر غالباً حساسية واضحة تجاه الفروق الثقافية الدقيقة.\n\nوفي الحياة اليومية لا يعني ذلك بالضرورة إتقان كل لغة بلا أي أخطاء. بل تكمن القوة الحقيقية في توضيح سوء الفهم بثقة، وتغيير زاوية النظر، والتعبير عن النفس بفضول في سياقات جديدة."
                } else {
                    "Numerous linguistic studies prove that learning multiple languages goes far beyond sheer utility. Anyone who regularly switches between different linguistic systems not only trains working memory, but often develops a keen sensitivity for cultural nuances.\n\nIn everyday life, however, this by no means requires speaking every language flawlessly. Rather, the real strength lies in resolving misunderstandings gracefully, shifting perspectives, and expressing oneself curiously in new contexts."
                },
                keyVocab = listOf(
                    VocabItem("Bereicherung", "die", "die Bereicherungen", if (isAr) "إثراء / مكسب" else "enrichment", "noun", "Jede Sprache ist eine Bereicherung."),
                    VocabItem("Arbeitsgedächtnis", "das", null, if (isAr) "الذاكرة العاملة" else "working memory", "noun", "Lesen stärkt das Arbeitsgedächtnis."),
                    VocabItem("Missverständnis", "das", "die Missverständnisse", if (isAr) "سوء فهم" else "misunderstanding", "noun", "Wir haben das Missverständnis geklärt.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "r_c1_1",
                        question = if (isAr) "ما المقصود بالقوة الحقيقية لتعدد اللغات؟" else "What is described as the real strength of multilingualism?",
                        options = if (isAr) listOf("عدم ارتكاب أي خطأ أبداً", "حل سوء الفهم وتغيير زاوية النظر", "حفظ القاموس كاملاً")
                        else listOf("Never making mistakes", "Clarifying misunderstandings & shifting perspectives", "Memorizing dictionaries"),
                        correctIndex = 1,
                        explanation = if (isAr) "النص يؤكد أن الإتقان الكامل ليس شرطاً." else "The text stresses that flawless mastery isn't required."
                    )
                )
            )
        )
    }

    fun cultureArticles(language: AppLanguage): List<ReadingArticle> {
        val isAr = language == AppLanguage.ARABIC
        return listOf(
            ReadingArticle(
                title = "Kaffee und Kuchen am Sonntag",
                level = CefrLevel.A2,
                category = if (isAr) "تقاليد" else "Traditions",
                germanText = "In vielen deutschen Familien ist der Sonntag ohne „Kaffee und Kuchen“ kaum vorstellbar. Zwischen 15 und 17 Uhr trifft man sich mit Freunden oder Verwandten am Wohnzimmertisch oder im Café.\n\nDazu gibt es oft selbstgebackenen Apfelkuchen, Käsekuchen oder Torte mit Sahne. Es geht dabei nicht nur um das Essen, sondern vor allem um Zeit füreinander, gute Gespräche und eine entspannte Pause vor der neuen Woche.",
                translation = if (isAr) {
                    "في كثير من العائلات الألمانية يصعب تخيّل يوم الأحد من دون «القهوة والكعك». بين الساعة الثالثة والخامسة عصراً يجتمع الأصدقاء أو الأقارب حول طاولة غرفة الجلوس أو في مقهى.\n\nغالباً ما يُقدَّم معها كعك التفاح المنزلي أو التشيز كيك أو تورتة بالكريمة. والأمر لا يتعلق بالطعام فقط، بل بقضاء وقت جميل معاً والحديث الهادئ قبل بداية الأسبوع الجديد."
                } else {
                    "In many German families, Sunday is hard to imagine without 'coffee and cake'. Between 3 and 5 p.m., people gather with friends or relatives at the living room table or in a café.\n\nHomemade apple cake, cheesecake, or cream tortes are often served. It is not just about the food, but mainly about spending time together, good conversation, and a relaxed pause before the new week."
                },
                keyVocab = listOf(
                    VocabItem("Verwandte", "der/die", "die Verwandten", if (isAr) "أقارب" else "relatives", "noun", "Wir besuchen unsere Verwandten."),
                    VocabItem("Kuchen", "der", "die Kuchen", if (isAr) "كعكة" else "cake", "noun", "Der Apfelkuchen ist lecker."),
                    VocabItem("Sahne", "die", null, if (isAr) "كريمة" else "whipped cream", "noun", "Möchtest du Sahne dazu?")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "c_1",
                        question = if (isAr) "متى يُقام عادةً وقت Kaffee und Kuchen؟" else "When does Kaffee und Kuchen usually take place?",
                        options = if (isAr) listOf("8 – 10 صباحاً", "15 – 17 عصراً", "20 – 22 مساءً")
                        else listOf("8 – 10 a.m.", "3 – 5 p.m.", "8 – 10 p.m."),
                        correctIndex = 1,
                        explanation = if (isAr) "Zwischen 15 und 17 Uhr." else "Zwischen 15 und 17 Uhr."
                    )
                )
            ),
            ReadingArticle(
                title = "Das Pfandsystem in Deutschland",
                level = CefrLevel.B1,
                category = if (isAr) "الحياة اليومية والبيئة" else "Everyday Life",
                germanText = "Wer in Deutschland Wasser oder Limonade kauft, bezahlt an der Kasse oft ein kleines Pfand pro Flasche. Bei Einwegflaschen aus Plastik oder Dosen sind es meistens 25 Cent, bei Mehrwegflaschen aus Glas oft 8 bis 15 Cent.\n\nNach dem Trinken wirft man diese Flaschen nicht in den Müll, sondern bringt sie zum Pfandautomaten im Supermarkt. Dort erhält man einen Bon, den man an der Kasse gegen Bargeld oder als Rabatt einlösen kann. Dieses System schützt die Umwelt und sorgt für saubere Straßen.",
                translation = if (isAr) {
                    "من يشتري ماءً أو مشروباً غازياً في ألمانيا يدفع غالباً تأميناً صغيراً (Pfand) عن كل زجاجة. وتكون القيمة عادة 25 سنتاً للزجاجات البلاستيكية أو العلب ذات الاستخدام الواحد، و8 إلى 15 سنتاً للزجاجات الزجاجية القابلة لإعادة الاستخدام.\n\nبعد الشرب لا تُرمى هذه الزجاجات في القمامة، بل تُعاد إلى جهاز استرداد الزجاجات في السوبرماركت، فيحصل المشتري على قسيمة يمكن صرفها نقداً أو كخصم. يحمي هذا النظام البيئة ويحافظ على نظافة الشوارع."
                } else {
                    "Anyone buying water or soda in Germany often pays a small bottle deposit (Pfand). Single-use plastic bottles and cans usually cost 25 cents deposit, while reusable glass bottles are often 8 to 15 cents.\n\nAfter drinking, you don't throw these bottles in the trash — you return them to a reverse vending machine at the supermarket. You receive a voucher redeemable for cash or a discount at checkout. This system protects the environment and keeps streets clean."
                },
                keyVocab = listOf(
                    VocabItem("Pfand", "das", null, if (isAr) "تأمين استرداد الزجاجة" else "bottle deposit", "noun", "Auf dieser Flasche ist Pfand."),
                    VocabItem("Flasche", "die", "die Flaschen", if (isAr) "زجاجة" else "bottle", "noun", "Ich bringe die Flaschen zurück."),
                    VocabItem("Bon", "der", "die Bons", if (isAr) "إيصال / قسيمة" else "receipt / voucher", "noun", "Den Bon gebe ich an der Kasse ab."),
                    VocabItem("Umwelt", "die", null, if (isAr) "البيئة" else "environment", "noun", "Recycling schützt die Umwelt.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "c_2",
                        question = if (isAr) "كم تبلغ قيمة Pfand للزجاجة البلاستيكية ذات الاستخدام الواحد عادة؟" else "How much is the typical deposit on a single-use plastic bottle?",
                        options = if (isAr) listOf("5 سنت", "25 سنت", "1 يورو")
                        else listOf("5 cents", "25 cents", "1 euro"),
                        correctIndex = 1,
                        explanation = if (isAr) "25 سنت للـ Einwegflaschen." else "25 cents for Einwegflaschen."
                    )
                )
            ),
            ReadingArticle(
                title = "Die deutsche Brotkultur",
                level = CefrLevel.B1,
                category = if (isAr) "الطعام والمخبز" else "Food & Bakery",
                germanText = "Deutschland ist weltweit berühmt für seine große Auswahl an Brotsorten. In über 3.000 registrierten Varianten findet man Vollkornbrot, Sauerteigbrot, Pumpernickel, Roggenmischbrot und natürlich knusprige Brezeln.\n\nDas traditionelle Abendessen heißt oft „Abendbrot“: Man isst einfach frisches Brot mit Butter, Käse, Wurst oder Aufstrich und etwas Rohkost wie Tomaten oder Gurken. Seit 2014 gehört die deutsche Brotkultur sogar zum immateriellen Kulturerbe.",
                translation = if (isAr) {
                    "تشتهر ألمانيا عالمياً بتنوعها الكبير في أصناف الخبز. فهناك أكثر من 3000 نوع مسجّل تشمل خبز الحبوب الكاملة والخبز المخمّر الطبيعي وخبز الجاودار وبالطبع البريتزل المقرمش.\n\nويُسمّى العشاء التقليدي غالباً «Abendbrot» (خبز المساء)، حيث يتناول الناس خبزاً طازجاً مع الزبدة والجبن وبعض الخضار الطازجة مثل الطماطم والخيار. ومنذ عام 2014 أصبحت ثقافة الخبز الألماني جزءاً من التراث الثقافي غير المادي."
                } else {
                    "Germany is famous worldwide for its huge variety of bread. Among over 3,000 registered types you'll find whole-grain bread, sourdough, pumpernickel, rye mix, and crispy pretzels.\n\nTraditional dinner is often called 'Abendbrot' (evening bread): simply fresh bread with butter, cheese, cold cuts or spreads, plus raw veggies like tomatoes or cucumbers. Since 2014 German bread culture has even been listed as intangible cultural heritage."
                },
                keyVocab = listOf(
                    VocabItem("Brot", "das", "die Brote", if (isAr) "خبز" else "bread", "noun", "Ich kaufe ein dunkles Brot."),
                    VocabItem("Brezel", "die", "die Brezeln", if (isAr) "بريتزل" else "pretzel", "noun", "Die Brezel ist noch warm."),
                    VocabItem("Gurke", "die", "die Gurken", if (isAr) "خيار" else "cucumber", "noun", "Zum Abendbrot gibt es Gurke.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "c_3",
                        question = if (isAr) "ما اسم العشاء التقليدي الألماني؟" else "What is the traditional German bread dinner called?",
                        options = if (isAr) listOf("Frühstück", "Abendbrot", "Mittagstisch")
                        else listOf("Frühstück", "Abendbrot", "Mittagstisch"),
                        correctIndex = 1,
                        explanation = if (isAr) "Abendbrot يعني حرفياً خبز المساء." else "Abendbrot literally means evening bread."
                    )
                )
            ),
            ReadingArticle(
                title = "Du oder Sie? Pünktlichkeit und Ruhezeit",
                level = CefrLevel.B2,
                category = if (isAr) "الإتيكيت" else "Etiquette",
                germanText = "Wer neu nach Deutschland kommt, bemerkt schnell zwei wichtige soziale Regeln. Erstens unterscheidet man zwischen dem formellen „Sie“ für Fremde, Behörden oder Vorgesetzte und dem vertrauten „Du“ für Familie, Freunde und oft auch Kommilitonen. Im Zweifel sollte man zuerst „Sie“ sagen, bis einem das „Du“ angeboten wird.\n\nZweitens spielen Pünktlichkeit und Ruhezeit eine große Rolle. Zu Terminen kommt man idealerweise fünf Minuten früher. Und zwischen 22 Uhr abends und 6 Uhr morgens sowie oft sonntags ganztägig gilt die Ruhezeit: Laute Musik, Bohren oder Staubsaugen sollte man dann vermeiden.",
                translation = if (isAr) {
                    "مَن ينتقل حديثاً إلى ألمانيا يلاحظ بسرعة قاعدتين اجتماعيتين مهمتين. أولاً، يُفرَّق بين صيغة الاحترام الرسمية «Sie» مع الغرباء والدوائر الرسمية والمدراء، وبين صيغة «Du» مع العائلة والأصدقاء وغالباً زملاء الجامعة. عند الشك من الأفضل استخدام «Sie» حتى يُعرض عليك الانتقال إلى «Du».\n\nثانياً، تلعب الدقة في المواعيد وأوقات الهدوء دوراً كبيراً. في المواعيد يُفضَّل الوصول قبل خمس دقائق. وبين الساعة العاشرة مساءً والسادسة صباحاً وطوال يوم الأحد غالباً تسري قاعدة الهدوء (Ruhezeit)، فيُتجنّب تشغيل الموسيقى العالية أو الحفر أو استخدام المكنسة الكهربائية."
                } else {
                    "Newcomers to Germany quickly notice two important social rules. First, people distinguish between formal 'Sie' for strangers, offices, or bosses and informal 'Du' for family, friends, and often fellow students. When in doubt, use 'Sie' first until 'Du' is offered.\n\nSecond, punctuality and quiet hours matter greatly. Arrive about five minutes early for appointments. Between 10 p.m. and 6 a.m. — and often all day Sunday — quiet hours (Ruhezeit) apply, so avoid loud music, drilling, or vacuuming."
                },
                keyVocab = listOf(
                    VocabItem("Pünktlichkeit", "die", null, if (isAr) "الدقة في المواعيد" else "punctuality", "noun", "Pünktlichkeit ist hier sehr wichtig."),
                    VocabItem("Ruhezeit", "die", "die Ruhezeiten", if (isAr) "وقت الهدوء" else "quiet hours", "noun", "Ab 22 Uhr beginnt die Ruhezeit."),
                    VocabItem("Termin", "der", "die Termine", if (isAr) "موعد" else "appointment", "noun", "Ich habe um 10 Uhr einen Termin.")
                ),
                questions = listOf(
                    ReadingQuestion(
                        id = "c_4",
                        question = if (isAr) "أي صيغة يُنصح باستخدامها عند الشك مع شخص لا تعرفه؟" else "Which form should you use first when in doubt with a stranger?",
                        options = if (isAr) listOf("Du", "Sie", "Ihr")
                        else listOf("Du", "Sie", "Ihr"),
                        correctIndex = 1,
                        explanation = if (isAr) "استخدم صيغة Sie الرسمية أولاً." else "Use formal Sie until Du is offered."
                    )
                )
            )
        )
    }

    fun forSection(section: ExploreSection, language: AppLanguage): List<ReadingArticle> = when (section) {
        ExploreSection.READING -> readingTexts(language)
        ExploreSection.CULTURE -> cultureArticles(language)
        else -> emptyList()
    }
}
