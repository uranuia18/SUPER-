package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.NewsFocusChips
import com.example.data.news.OriginalNewsItem
import com.example.data.repo.SavedExploreArticle
import com.example.ui.AiReaderState
import com.example.ui.NewsTranslationState
import com.example.ui.OriginalNewsState
import com.example.data.model.VocabItem
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.components.TappableGermanText
import com.example.ui.components.WordLookupBottomSheet
import com.example.ui.components.WordLookupUiState
import com.example.ui.i18n.exploreStringsFor

/**
 * Live Original German News screen powered directly by official ARD Tagesschau
 * and Sportschau RSS/Atom feeds.
 *
 * - ZERO Gemini API quota required to load or read news.
 * - Keeps every headline & article 100% original (never simplified to A1-C2).
 * - Optional on-demand translation button calls Gemini only when the user taps it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OriginalNewsScreen(
    appLanguage: AppLanguage,
    state: OriginalNewsState,
    translationState: NewsTranslationState,
    aiReaderState: AiReaderState,
    savedArticles: List<SavedExploreArticle>,
    isOnline: Boolean,
    onBack: () -> Unit,
    onFetchFeed: (focusPrompt: String) -> Unit,
    onSaveNewsItem: (OriginalNewsItem) -> Unit,
    onDeleteSavedArticle: (Long) -> Unit,
    onTranslate: (String) -> Unit,
    onClearTranslation: () -> Unit,
    onSpeakDevice: (String, Boolean) -> Unit,
    onReadWithAi: (String, Boolean) -> Unit,
    onStopAiReading: () -> Unit,
    onPracticeSpeaking: (String) -> Unit,
    wordLookupState: WordLookupUiState = WordLookupUiState.Idle,
    savedGermanWords: Set<String> = emptySet(),
    onLookupWord: (word: String, contextSentence: String) -> Unit = { _, _ -> },
    onDismissLookup: () -> Unit = {},
    onSaveLookedUpWord: (VocabItem, String) -> Unit = { _, _ -> }
) {
    val isAr = appLanguage == AppLanguage.ARABIC
    val exStrings = exploreStringsFor(appLanguage)
    val uriHandler = LocalUriHandler.current
    var selectedFocus by remember { mutableStateOf(NewsFocusChips.first().promptTopic) }
    var activeItem by remember { mutableStateOf<OriginalNewsItem?>(null) }

    BackHandler {
        if (activeItem != null) {
            activeItem = null
            onClearTranslation()
            onStopAiReading()
        } else {
            onBack()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeItem != null) {
                                activeItem = null
                                onClearTranslation()
                                onStopAiReading()
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("news_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Newspaper,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(exStrings.cardNewsTitle, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFFCE00)
                        ) {
                            Text(
                                text = when (appLanguage) {
                                    AppLanguage.ARABIC -> "أصلي"
                                    AppLanguage.FRENCH -> "ORIGINAL"
                                    AppLanguage.ENGLISH -> "ORIGINAL"
                                },
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF141413)
                            )
                        }
                    }
                },
                actions = {
                    if (activeItem == null) {
                        IconButton(
                            onClick = { onFetchFeed(selectedFocus) },
                            modifier = Modifier.testTag("news_refresh_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = exStrings.refreshNewsBtn)
                        }
                    }
                }
            )
        }
    ) { padding ->
        val openItem = activeItem
        if (openItem != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    val isThisReading = aiReaderState.activeText == openItem.fullText &&
                        (aiReaderState.isLoading || aiReaderState.isPlaying)
                    val firstSentence = remember(openItem.fullText) {
                        openItem.fullText.split(Regex("(?<=[.!?])\\s+")).firstOrNull()?.take(180) ?: openItem.title
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = openItem.category,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = openItem.sourceName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (openItem.dateLabel.isNotBlank()) {
                                    Text(
                                        text = openItem.dateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = when (appLanguage) {
                                        AppLanguage.ARABIC -> "💡 اضغط على أي كلمة ألمانية لإظهار المعنى وحفظها"
                                        AppLanguage.FRENCH -> "Touchez un mot allemand pour voir sa traduction et l'enregistrer"
                                        AppLanguage.ENGLISH -> "Tap any German word for instant meaning & save"
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            val activeHighlight = when (wordLookupState) {
                                is WordLookupUiState.Loading -> wordLookupState.word
                                is WordLookupUiState.Success -> wordLookupState.tappedWord
                                is WordLookupUiState.Error -> wordLookupState.word
                                WordLookupUiState.Idle -> null
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                TappableGermanText(
                                    text = openItem.title,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    highlightedWord = activeHighlight,
                                    savedWords = savedGermanWords,
                                    onWordTap = onLookupWord
                                )
                                TappableGermanText(
                                    text = openItem.fullText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    highlightedWord = activeHighlight,
                                    savedWords = savedGermanWords,
                                    onWordTap = onLookupWord
                                )
                            }

                            // Audio & Speaking controls
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isThisReading) {
                                    Button(
                                        onClick = onStopAiReading,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (aiReaderState.isLoading) "…" else "Stop")
                                    }
                                } else {
                                    Button(
                                        onClick = { onReadWithAi(openItem.fullText, false) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(exStrings.readFullTextAi)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onReadWithAi(openItem.fullText, true) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(exStrings.readSlowAi)
                                }
                                OutlinedButton(
                                    onClick = { onSpeakDevice("${openItem.title}. ${openItem.fullText}", false) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(exStrings.listenDevice)
                                }
                                OutlinedButton(
                                    onClick = { onPracticeSpeaking(firstSentence) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(exStrings.practiceSpeaking)
                                }
                            }

                            // Open original full web article
                            if (openItem.sourceUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { runCatching { uriHandler.openUri(openItem.sourceUrl) } },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        when (appLanguage) {
                                            AppLanguage.ARABIC -> "اقرأ المقال الكامل على ${openItem.sourceName}"
                                            AppLanguage.FRENCH -> "Lire l'article complet sur ${openItem.sourceName}"
                                            AppLanguage.ENGLISH -> "Read full article on ${openItem.sourceName}"
                                        }
                                    )
                                }
                            }

                            // Optional on-demand translation (never called automatically -> preserves AI quota)
                            when (translationState) {
                                is NewsTranslationState.Idle -> {
                                    OutlinedButton(
                                        onClick = { onTranslate("${openItem.title}\n\n${openItem.fullText}") },
                                        enabled = isOnline,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("news_translate_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            when (appLanguage) {
                                                AppLanguage.ARABIC -> "ترجمة اختيارية إلى العربية"
                                                AppLanguage.FRENCH -> "Traduction facultative en français"
                                                AppLanguage.ENGLISH -> "Optional translation to English"
                                            }
                                        )
                                    }
                                }
                                is NewsTranslationState.Loading -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            when (appLanguage) {
                                                AppLanguage.ARABIC -> "جاري الترجمة…"
                                                AppLanguage.FRENCH -> "Traduction…"
                                                AppLanguage.ENGLISH -> "Translating…"
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                is NewsTranslationState.Error -> {
                                    Text(
                                        text = translationState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                is NewsTranslationState.Success -> {
                                    AnimatedVisibility(visible = true) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow
                                        ) {
                                            Text(
                                                text = translationState.text,
                                                modifier = Modifier.padding(14.dp),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isOnline) {
                    item { OfflineNoticeBanner() }
                }

                item {
                    Text(
                        text = exStrings.newsSubtitle(""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Category filter chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NewsFocusChips.forEach { chip ->
                            val isSelected = selectedFocus == chip.promptTopic
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("news_chip_${chip.id}")
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedFocus = chip.promptTopic
                                        onFetchFeed(chip.promptTopic)
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = chip.labelFor(appLanguage),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                when (state) {
                    is OriginalNewsState.Loading -> item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = when (appLanguage) {
                                        AppLanguage.ARABIC -> "جاري تحميل الأخبار الألمانية الأصلية…"
                                        AppLanguage.FRENCH -> "Chargement des actualités allemandes originales…"
                                        AppLanguage.ENGLISH -> "Loading original German news…"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is OriginalNewsState.Error -> item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(state.message, color = MaterialTheme.colorScheme.onErrorContainer)
                                Button(onClick = { onFetchFeed(selectedFocus) }) {
                                    Text(exStrings.retryBtn)
                                }
                            }
                        }
                    }

                    is OriginalNewsState.Success -> {
                        items(state.items, key = { it.id }) { news ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("news_item_${news.id}")
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        onClearTranslation()
                                        onSaveNewsItem(news)
                                        activeItem = news
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = news.sourceName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (news.dateLabel.isNotBlank()) {
                                            Text(
                                                text = "· ${news.dateLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = news.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (news.summary.isNotBlank() && news.summary != news.title) {
                                            Text(
                                                text = news.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                }

                // Saved offline news archive
                if (savedArticles.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.OfflinePin, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "${exStrings.availableOfflineTitle} (${savedArticles.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    items(savedArticles, key = { it.id }) { saved ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onClearTranslation()
                                    val src = saved.article.sourceNote.orEmpty()
                                    val urlMatch = Regex("https?://\\S+").find(src)?.value.orEmpty()
                                    activeItem = OriginalNewsItem(
                                        id = "saved_${saved.id}",
                                        title = saved.article.title,
                                        summary = saved.article.germanText.take(180),
                                        fullText = saved.article.germanText,
                                        category = saved.article.category,
                                        sourceName = if ("sportschau" in src) "sportschau.de" else "tagesschau.de",
                                        sourceUrl = urlMatch,
                                        dateLabel = saved.article.dateLabel.orEmpty()
                                    )
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = saved.article.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = listOfNotNull(saved.article.dateLabel, exStrings.savedOfflineBadge).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteSavedArticle(saved.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val newsSourceTitle = activeItem?.title ?: exStrings.cardNewsTitle
    val isLookupSaved = (wordLookupState as? WordLookupUiState.Success)?.let {
        it.vocab.german.trim().lowercase() in savedGermanWords
    } ?: false
    WordLookupBottomSheet(
        state = wordLookupState,
        appLanguage = appLanguage,
        isSaved = isLookupSaved,
        onDismiss = onDismissLookup,
        onSpeak = onSpeakDevice,
        onPracticeSpeaking = onPracticeSpeaking,
        onSaveWord = { vocab -> onSaveLookedUpWord(vocab, newsSourceTitle) }
    )
}
