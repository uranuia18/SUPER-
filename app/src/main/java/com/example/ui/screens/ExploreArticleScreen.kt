package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.CultureTopicChips
import com.example.data.model.ExploreSection
import com.example.data.model.NewsFocusChips
import com.example.data.model.ReadingArticle
import com.example.data.model.ReadingQuestion
import com.example.data.model.ReadingTopicChips
import com.example.data.model.VocabItem
import com.example.data.repo.SavedExploreArticle
import com.example.ui.AiReaderState
import com.example.ui.ExploreArticleState
import com.example.ui.components.LevelBadge
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.components.SpeakerButton
import com.example.ui.components.TappableGermanText
import com.example.ui.components.UmlautKeyBar
import com.example.ui.components.WordLookupBottomSheet
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.articleColor
import com.example.ui.i18n.exploreStringsFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreArticleScreen(
    section: ExploreSection,
    selectedLevel: CefrLevel,
    appLanguage: AppLanguage,
    state: ExploreArticleState,
    aiReaderState: AiReaderState,
    isOnline: Boolean,
    offlineArticles: List<SavedExploreArticle> = emptyList(),
    onBack: () -> Unit,
    onLoadArticle: (customTopic: String) -> Unit,
    onOpenSavedArticle: (ReadingArticle) -> Unit = {},
    onDeleteSavedArticle: (Long) -> Unit = {},
    onReset: () -> Unit,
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
    BackHandler(onBack = onBack)
    val exStrings = exploreStringsFor(appLanguage)
    val isAr = appLanguage == AppLanguage.ARABIC
    val chips = when (section) {
        ExploreSection.READING -> ReadingTopicChips
        ExploreSection.CULTURE -> CultureTopicChips
        else -> NewsFocusChips
    }
    var selectedTopic by remember(section) { mutableStateOf(chips.first().promptTopic) }
    var customTopicInput by remember(section) { mutableStateOf("") }
    var showTranslation by remember(state) { mutableStateOf(false) }
    val selectedAnswers = remember(state) { mutableStateMapOf<String, Int>() }

    val sectionIcon = when (section) {
        ExploreSection.READING -> Icons.Rounded.MenuBook
        ExploreSection.CULTURE -> Icons.Outlined.Public
        else -> Icons.Outlined.Newspaper
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("explore_article_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = sectionIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = exStrings.sectionTitle(section),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1
                        )
                        LevelBadge(selectedLevel)
                    }
                },
                actions = {
                    if (state is ExploreArticleState.Success) {
                        IconButton(
                            onClick = { onReset() },
                            modifier = Modifier.testTag("explore_new_article_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = exStrings.newArticleBtn)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!isOnline) {
                item { OfflineNoticeBanner() }
            }

            if (state !is ExploreArticleState.Success) {
                item {
                    Text(
                        text = when (section) {
                            ExploreSection.READING -> exStrings.readingSubtitle(selectedLevel.code)
                            ExploreSection.CULTURE -> exStrings.cultureSubtitle(selectedLevel.code)
                            else -> exStrings.newsSubtitle(selectedLevel.code)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Topic / News Focus Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chips.forEach { chip ->
                            val isSelected = customTopicInput.isBlank() && selectedTopic == chip.promptTopic
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("explore_chip_${chip.id}")
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedTopic = chip.promptTopic
                                        customTopicInput = ""
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline
                                )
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

                if (section != ExploreSection.NEWS) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customTopicInput,
                                onValueChange = { customTopicInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("explore_custom_topic_input"),
                                placeholder = {
                                    Text(
                                        if (section == ExploreSection.CULTURE) exStrings.customTopicPlaceholderCulture
                                        else exStrings.customTopicPlaceholderReading
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                            UmlautKeyBar(onInsert = { customTopicInput += it })
                        }
                    }
                }

                when (state) {
                    is ExploreArticleState.Loading -> item {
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
                                    text = if (section == ExploreSection.NEWS) exStrings.loadingNews
                                    else exStrings.loadingArticle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is ExploreArticleState.Error -> item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Button(
                                    onClick = { onLoadArticle(customTopicInput.ifBlank { selectedTopic }) },
                                    modifier = Modifier.testTag("explore_retry_button")
                                ) {
                                    Text(exStrings.retryBtn)
                                }
                            }
                        }
                    }

                    else -> item {
                        Button(
                            onClick = { onLoadArticle(customTopicInput.ifBlank { selectedTopic }) },
                            enabled = isOnline || section != ExploreSection.NEWS,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("explore_generate_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (section == ExploreSection.NEWS) Icons.Outlined.Newspaper else Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (section == ExploreSection.NEWS) exStrings.refreshNewsBtn
                                else exStrings.generateArticleBtn,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }

                // Offline Library: Saved AI items + built-in offline starter texts
                if (offlineArticles.isNotEmpty() && state !is ExploreArticleState.Loading) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OfflinePin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "${exStrings.availableOfflineTitle} (${offlineArticles.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    items(offlineArticles, key = { it.id }) { saved ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("offline_article_${saved.id}")
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenSavedArticle(saved.article) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LevelBadge(saved.article.level)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = if (saved.isBundled) exStrings.builtInBadge else exStrings.savedOfflineBadge,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = saved.article.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = saved.article.category,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!saved.isBundled) {
                                    IconButton(onClick = { onDeleteSavedArticle(saved.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val article = state.article
                item {
                    ArticleReaderCard(
                        article = article,
                        aiReaderState = aiReaderState,
                        showTranslation = showTranslation,
                        exStrings = exStrings,
                        onToggleTranslation = { showTranslation = !showTranslation },
                        onSpeakDevice = onSpeakDevice,
                        onReadWithAi = onReadWithAi,
                        onStopAiReading = onStopAiReading,
                        onPracticeSpeaking = onPracticeSpeaking,
                        appLanguage = appLanguage,
                        savedGermanWords = savedGermanWords,
                        highlightedWord = when (wordLookupState) {
                            is WordLookupUiState.Loading -> wordLookupState.word
                            is WordLookupUiState.Success -> wordLookupState.tappedWord
                            is WordLookupUiState.Error -> wordLookupState.word
                            WordLookupUiState.Idle -> null
                        },
                        onWordTap = onLookupWord
                    )
                }

                if (article.keyVocab.isNotEmpty()) {
                    item {
                        Text(
                            text = exStrings.keyVocabulary,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(article.keyVocab) { vocab ->
                        ExploreVocabRow(
                            item = vocab,
                            onSpeak = { onSpeakDevice(vocab.fullSpeakText(), false) },
                            onPracticeSpeaking = {
                                onPracticeSpeaking(vocab.exampleSentence.ifBlank { vocab.fullSpeakText() })
                            }
                        )
                    }
                }

                if (article.questions.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = exStrings.comprehensionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    items(article.questions, key = { it.id }) { q ->
                        ComprehensionQuestionCard(
                            question = q,
                            chosenIndex = selectedAnswers[q.id],
                            correctLabel = exStrings.correctBadge,
                            wrongLabel = exStrings.wrongBadge,
                            onChoose = { idx -> selectedAnswers[q.id] = idx }
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("explore_another_article_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(exStrings.newArticleBtn)
                    }
                }
            }
        }
    }

    val currentArticleTitle = (state as? ExploreArticleState.Success)?.article?.title
        ?: exStrings.sectionTitle(section)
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
        onSaveWord = { vocab -> onSaveLookedUpWord(vocab, currentArticleTitle) }
    )
}

@Composable
private fun ArticleReaderCard(
    article: ReadingArticle,
    aiReaderState: AiReaderState,
    showTranslation: Boolean,
    exStrings: com.example.ui.i18n.ExploreStrings,
    onToggleTranslation: () -> Unit,
    onSpeakDevice: (String, Boolean) -> Unit,
    onReadWithAi: (String, Boolean) -> Unit,
    onStopAiReading: () -> Unit,
    onPracticeSpeaking: (String) -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    savedGermanWords: Set<String> = emptySet(),
    highlightedWord: String? = null,
    onWordTap: (String, String) -> Unit = { _, _ -> }
) {
    val firstSentence = remember(article.germanText) {
        article.germanText.split(Regex("(?<=[.!?])\\s+")).firstOrNull()?.take(180) ?: article.title
    }
    val isThisReading = aiReaderState.activeText == article.germanText && (aiReaderState.isLoading || aiReaderState.isPlaying)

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
                LevelBadge(article.level)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = article.category,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (!article.dateLabel.isNullOrBlank()) {
                    Text(
                        text = article.dateLabel,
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

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TappableGermanText(
                    text = article.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    highlightedWord = highlightedWord,
                    savedWords = savedGermanWords,
                    onWordTap = onWordTap
                )
                TappableGermanText(
                    text = article.germanText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    highlightedWord = highlightedWord,
                    savedWords = savedGermanWords,
                    onWordTap = onWordTap
                )
            }

            if (!article.sourceNote.isNullOrBlank()) {
                Text(
                    text = article.sourceNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Audio & Speaking bar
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
                        onClick = { onReadWithAi(article.germanText, false) },
                        modifier = Modifier.testTag("explore_ai_read_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(exStrings.readFullTextAi)
                    }
                }
                OutlinedButton(
                    onClick = { onReadWithAi(article.germanText, true) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(exStrings.readSlowAi)
                }
                OutlinedButton(
                    onClick = { onSpeakDevice(article.germanText, false) },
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

            if (aiReaderState.errorMessage != null) {
                Text(
                    text = aiReaderState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedButton(
                onClick = onToggleTranslation,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_toggle_translation_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (showTranslation) exStrings.hideTranslation else exStrings.showTranslation)
            }

            AnimatedVisibility(visible = showTranslation) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = article.translation,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreVocabRow(
    item: VocabItem,
    onSpeak: () -> Unit,
    onPracticeSpeaking: () -> Unit
) {
    val color = articleColor(item.article)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSpeak),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!item.article.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = color.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = item.article,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = color
                                )
                            }
                        }
                        Text(
                            text = item.german,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!item.plural.isNullOrBlank()) {
                            Text(
                                text = "· ${item.plural}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = item.english,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SpeakerButton(onClick = onSpeak, contentDescription = "Listen to ${item.german}")
            IconButton(onClick = onPracticeSpeaking) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Practice ${item.german}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ComprehensionQuestionCard(
    question: ReadingQuestion,
    chosenIndex: Int?,
    correctLabel: String,
    wrongLabel: String,
    onChoose: (Int) -> Unit
) {
    val answered = chosenIndex != null
    val isRight = chosenIndex == question.correctIndex
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = question.question,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            question.options.forEachIndexed { idx, opt ->
                val isSelected = chosenIndex == idx
                val isCorrectOpt = idx == question.correctIndex
                val bg = when {
                    !answered -> MaterialTheme.colorScheme.surfaceContainerLow
                    isCorrectOpt -> MaterialTheme.colorScheme.tertiaryContainer
                    isSelected -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                val fg = when {
                    !answered -> MaterialTheme.colorScheme.onSurface
                    isCorrectOpt -> MaterialTheme.colorScheme.onTertiaryContainer
                    isSelected -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onChoose(idx) },
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(
                        1.dp,
                        if (answered && isCorrectOpt) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = opt, style = MaterialTheme.typography.bodyMedium, color = fg, modifier = Modifier.weight(1f))
                        if (answered && isCorrectOpt) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = correctLabel,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (answered) {
                Text(
                    text = "${if (isRight) correctLabel else wrongLabel} ${question.explanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isRight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun VocabItem.fullSpeakText(): String =
    if (!article.isNullOrBlank()) "$article $german" else german
