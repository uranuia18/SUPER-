package com.example.data.news

import android.text.Html
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ReadingArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

data class OriginalNewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val fullText: String,
    val category: String,
    val sourceName: String,
    val sourceUrl: String,
    val dateLabel: String
) {
    /**
     * Converts directly to ReadingArticle with ZERO AI simplification and ZERO quota usage.
     */
    fun toReadingArticle(): ReadingArticle = ReadingArticle(
        title = title,
        level = CefrLevel.C1, // unused for News UI (shows ORIGINAL badge instead)
        category = category,
        dateLabel = dateLabel.ifBlank { null },
        germanText = fullText.ifBlank { summary }.ifBlank { title },
        translation = "", // optional on-demand translation only when user asks
        keyVocab = emptyList(),
        questions = emptyList(),
        sourceNote = buildString {
            append("Original · ")
            append(sourceName)
            if (sourceUrl.isNotBlank()) {
                append(" · ")
                append(sourceUrl)
            }
        }
    )
}

/**
 * Fetches 100% original, unmodified German news directly from official public
 * ARD Tagesschau / Sportschau RSS & Atom feeds.
 *
 * - Zero Gemini API quota usage (never triggers quota exceeded).
 * - Original authentic German headlines and text (NOT simplified to A1-C2).
 */
object GermanNewsFetcher {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MAX_ITEMS = 12

    private data class FeedSource(
        val url: String,
        val sourceName: String,
        val categoryEn: String,
        val categoryFr: String,
        val categoryAr: String
    )

    private fun feedForFocus(focusPrompt: String): FeedSource {
        val low = focusPrompt.lowercase()
        return when {
            "world" in low || "monde" in low || "ausland" in low || "العالم" in low ->
                FeedSource("https://www.tagesschau.de/ausland/index~rss2.xml", "tagesschau.de", "World", "Monde", "العالم")
            "tech" in low || "science" in low || "wissen" in low || "تقنية" in low || "علوم" in low ->
                FeedSource("https://www.tagesschau.de/wissen/index~rss2.xml", "tagesschau.de", "Science & Tech", "Sciences & Tech", "علوم وتقنية")
            "sport" in low || "رياضة" in low ->
                FeedSource("https://www.sportschau.de/index~atom.xml", "sportschau.de", "Sports", "Sports", "الرياضة")
            else ->
                FeedSource("https://www.tagesschau.de/xml/rss2", "tagesschau.de", "Germany", "Allemagne", "ألمانيا")
        }
    }

    suspend fun fetchOriginalNews(
        focusPrompt: String,
        appLanguage: AppLanguage
    ): Result<List<OriginalNewsItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val primary = feedForFocus(focusPrompt)
            val categoryLabel = when (appLanguage) {
                AppLanguage.ARABIC -> primary.categoryAr
                AppLanguage.FRENCH -> primary.categoryFr
                AppLanguage.ENGLISH -> primary.categoryEn
            }

            val xml = fetchUrlText(primary.url)
            var items = parseFeed(xml, primary.sourceName, categoryLabel)

            // Fallback to main Tagesschau feed if a category feed is temporarily empty
            if (items.isEmpty() && primary.url != "https://www.tagesschau.de/xml/rss2") {
                val fallbackXml = fetchUrlText("https://www.tagesschau.de/xml/rss2")
                items = parseFeed(fallbackXml, "tagesschau.de", categoryLabel)
            }

            if (items.isEmpty()) {
                throw IllegalStateException(
                    when (appLanguage) {
                        AppLanguage.ARABIC -> "لم نتمكن من قراءة أخبار اليوم حالياً. حاول مجدداً."
                        AppLanguage.FRENCH -> "Impossible de charger les actualités originales pour le moment. Veuillez réessayer."
                        AppLanguage.ENGLISH -> "Could not load original news right now. Please try again."
                    }
                )
            }
            items
        }
    }

    private fun fetchUrlText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SUPER-German-App/1.0 (Android)")
            setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("News feed returned HTTP $code")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseFeed(xml: String, sourceName: String, category: String): List<OriginalNewsItem> {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        val items = mutableListOf<OriginalNewsItem>()
        var insideItem = false
        var currentTag = ""
        var title = ""
        var description = ""
        var encodedContent = ""
        var link = ""
        var dateRaw = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT && items.size < MAX_ITEMS) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name?.lowercase().orEmpty()
                    if (name == "item" || name == "entry") {
                        insideItem = true
                        title = ""
                        description = ""
                        encodedContent = ""
                        link = ""
                        dateRaw = ""
                    } else if (insideItem) {
                        currentTag = name
                        if (name == "link") {
                            val href = parser.getAttributeValue(null, "href")
                            if (!href.isNullOrBlank()) {
                                link = href.trim()
                            }
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    if (insideItem) {
                        val txt = parser.text.orEmpty()
                        when (currentTag) {
                            "title" -> title += txt
                            "description", "summary" -> description += txt
                            "content:encoded", "content" -> encodedContent += txt
                            "link" -> if (link.isBlank()) link += txt
                            "pubdate", "updated", "published" -> dateRaw += txt
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val name = parser.name?.lowercase().orEmpty()
                    if (name == "item" || name == "entry") {
                        val cleanTitle = cleanHtml(title).trim()
                        val cleanDesc = cleanHtml(description).trim()
                        val cleanFull = cleanHtml(encodedContent).trim()
                        val bestText = when {
                            cleanFull.length > cleanDesc.length + 20 -> cleanFull
                            cleanDesc.isNotBlank() -> cleanDesc
                            else -> cleanTitle
                        }
                        if (cleanTitle.isNotBlank()) {
                            items.add(
                                OriginalNewsItem(
                                    id = "news_${cleanTitle.hashCode()}_${items.size}",
                                    title = cleanTitle,
                                    summary = cleanDesc.ifBlank { bestText }.take(220),
                                    fullText = bestText,
                                    category = category,
                                    sourceName = sourceName,
                                    sourceUrl = link.trim(),
                                    dateLabel = formatDateLabel(dateRaw.trim())
                                )
                            )
                        }
                        insideItem = false
                        currentTag = ""
                    } else if (insideItem && currentTag == name) {
                        currentTag = ""
                    }
                }
            }
            eventType = parser.next()
        }
        return items
    }

    private fun cleanHtml(raw: String): String {
        if (raw.isBlank()) return ""
        val withBreaks = raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("</li>", RegexOption.IGNORE_CASE), "\n")
        val decoded = Html.fromHtml(withBreaks, Html.FROM_HTML_MODE_LEGACY).toString()
        return decoded
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun formatDateLabel(raw: String): String {
        if (raw.isBlank()) return ""
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        val out = SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.GERMANY)
        for (pattern in formats) {
            try {
                val parsed = SimpleDateFormat(pattern, Locale.US).parse(raw)
                if (parsed != null) return out.format(parsed)
            } catch (_: Exception) {
            }
        }
        return raw.take(16)
    }
}
