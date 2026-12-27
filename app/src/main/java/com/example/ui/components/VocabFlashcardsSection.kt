package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.SavedVocabCard
import com.example.data.model.VocabItem
import com.example.ui.i18n.FlashcardStrings
import com.example.ui.i18n.flashcardStrings

private enum class VocabSourceFilter {
    ALL, DUE, CUSTOM, LESSON, TOPIC, ARTICLE
}

@Composable
fun VocabFlashcardsSection(
    savedVocab: List<SavedVocabCard>,
    starterVocab: List<SavedVocabCard>,
    onSpeak: (String, Boolean) -> Unit,
    onAiRead: (String, Boolean) -> Unit,
    onOpenTopics: () -> Unit,
    onRateCard: (wordKey: String, knewIt: Boolean) -> Unit = { _, _ -> },
    onAddCustomWord: (VocabItem) -> Unit = {},
    onDeleteCustomWord: (wordKey: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val fs = flashcardStrings()
    val now = System.currentTimeMillis()
    var useStarterDeck by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(VocabSourceFilter.ALL) }
    var isShuffled by remember { mutableStateOf(false) }
    var sessionSeed by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }

    val baseList = if (useStarterDeck) starterVocab else savedVocab
    val filteredSource = remember(baseList, activeFilter) {
        when (activeFilter) {
            VocabSourceFilter.ALL -> baseList
            VocabSourceFilter.DUE -> baseList.filter { !it.isMastered || it.nextReviewAt <= now }
            VocabSourceFilter.CUSTOM -> baseList.filter { it.isCustom }
            VocabSourceFilter.LESSON -> baseList.filter { it.sourceType == "LESSON" }
            VocabSourceFilter.TOPIC -> baseList.filter { it.sourceType == "TOPIC" }
            VocabSourceFilter.ARTICLE -> baseList.filter { it.sourceType == "ARTICLE" }
        }
    }

    val latestByKey = remember(baseList) { baseList.associateBy { it.wordKey } }
    val sessionQueue = remember { mutableStateListOf<String>() }
    var currentIndex by remember { mutableIntStateOf(0) }
    var knownKeys by remember { mutableStateOf(emptySet<String>()) }
    var reQueuedCount by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    // Re-seed session ONLY when user switches filter, toggles starter/shuffle, restarts, or queue empties
    LaunchedEffect(activeFilter, useStarterDeck, isShuffled, sessionSeed, filteredSource.isEmpty()) {
        val keys = filteredSource.map { it.wordKey }
        sessionQueue.clear()
        sessionQueue.addAll(if (isShuffled) keys.shuffled() else keys)
        currentIndex = 0
        knownKeys = emptySet()
        reQueuedCount = 0
        isFlipped = false
    }

    // Keep queue synced when a word is added/deleted without resetting user's active index
    val currentSourceKeys = remember(filteredSource) { filteredSource.map { it.wordKey }.toSet() }
    LaunchedEffect(currentSourceKeys) {
        val existingSet = sessionQueue.toSet()
        if (sessionQueue.isNotEmpty()) {
            sessionQueue.removeAll { it !in currentSourceKeys }
            val added = filteredSource.map { it.wordKey }.filter { it !in existingSet }
            if (added.isNotEmpty() && activeFilter != VocabSourceFilter.DUE) {
                sessionQueue.addAll(0, added)
            }
            if (currentIndex > sessionQueue.size) {
                currentIndex = sessionQueue.size.coerceAtLeast(0)
            }
        }
    }

    val dueCount = remember(baseList, now) { baseList.count { !it.isMastered || it.nextReviewAt <= now } }
    val customCount = remember(baseList) { baseList.count { it.isCustom } }
    val lessonCount = remember(baseList) { baseList.count { it.sourceType == "LESSON" } }
    val topicCount = remember(baseList) { baseList.count { it.sourceType == "TOPIC" } }
    val articleCount = remember(baseList) { baseList.count { it.sourceType == "ARTICLE" } }
    val persistedMasteredCount = remember(baseList) { baseList.count { it.isMastered } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick action row: Add custom word + persisted mastery chip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = fs.knownCount(if (useStarterDeck) knownKeys.size else persistedMasteredCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            OutlinedButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("flashcard_add_custom_word"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(fs.addWord, maxLines = 1)
            }
        }

        // Optional banner when previewing offline starter deck
        if (useStarterDeck) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = fs.starterDeckBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            useStarterDeck = false
                            activeFilter = VocabSourceFilter.ALL
                        },
                        modifier = Modifier.testTag("flashcard_exit_starter")
                    ) {
                        Text(fs.exitStarterDeck)
                    }
                }
            }
        }

        // Source filter chips
        if (baseList.isNotEmpty() && !useStarterDeck) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChipPill(
                    label = "${fs.filterAll} (${baseList.size})",
                    selected = activeFilter == VocabSourceFilter.ALL,
                    testTag = "flashcard_filter_all",
                    onClick = { activeFilter = VocabSourceFilter.ALL }
                )
                FilterChipPill(
                    label = "${fs.filterDue} ($dueCount)",
                    selected = activeFilter == VocabSourceFilter.DUE,
                    testTag = "flashcard_filter_due",
                    onClick = { activeFilter = VocabSourceFilter.DUE }
                )
                if (customCount > 0) {
                    FilterChipPill(
                        label = "${fs.filterCustom} ($customCount)",
                        selected = activeFilter == VocabSourceFilter.CUSTOM,
                        testTag = "flashcard_filter_custom",
                        onClick = { activeFilter = VocabSourceFilter.CUSTOM }
                    )
                }
                FilterChipPill(
                    label = "${fs.filterLessons} ($lessonCount)",
                    selected = activeFilter == VocabSourceFilter.LESSON,
                    testTag = "flashcard_filter_lessons",
                    onClick = { activeFilter = VocabSourceFilter.LESSON }
                )
                FilterChipPill(
                    label = "${fs.filterTopics} ($topicCount)",
                    selected = activeFilter == VocabSourceFilter.TOPIC,
                    testTag = "flashcard_filter_topics",
                    onClick = { activeFilter = VocabSourceFilter.TOPIC }
                )
                FilterChipPill(
                    label = "${fs.filterArticles} ($articleCount)",
                    selected = activeFilter == VocabSourceFilter.ARTICLE,
                    testTag = "flashcard_filter_articles",
                    onClick = { activeFilter = VocabSourceFilter.ARTICLE }
                )
            }
        }

        if (filteredSource.isEmpty()) {
            FlashcardEmptyState(
                fs = fs,
                isFiltered = baseList.isNotEmpty(),
                hasStarter = starterVocab.isNotEmpty(),
                onOpenTopics = onOpenTopics,
                onTryStarter = {
                    useStarterDeck = true
                    activeFilter = VocabSourceFilter.ALL
                },
                onAddWord = { showAddSheet = true }
            )
        } else {
            val totalInSession = sessionQueue.size.coerceAtLeast(1)
            val isComplete = sessionQueue.isNotEmpty() && currentIndex >= sessionQueue.size
            val activeKey = sessionQueue.getOrNull(currentIndex)
            val activeCard = activeKey?.let { latestByKey[it] } ?: filteredSource.firstOrNull()
            val uniqueTotal = filteredSource.size
            val progress = if (isComplete) 1f else (currentIndex.toFloat() / totalInSession.toFloat()).coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "flashcard_progress"
            )

            // Session header: counter + shuffle toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = if (isComplete) fs.progressLabel(totalInSession, totalInSession)
                        else fs.progressLabel((currentIndex + 1).coerceAtMost(totalInSession), totalInSession),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = {
                        isShuffled = true
                        sessionSeed++
                    },
                    modifier = Modifier.testTag("flashcard_shuffle_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isShuffled) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = fs.shuffle,
                            tint = if (isShuffled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )

            if (isComplete) {
                FlashcardCompleteCard(
                    fs = fs,
                    knownCount = knownKeys.size,
                    totalCount = uniqueTotal,
                    reQueuedCount = reQueuedCount,
                    onPracticeAgain = {
                        isShuffled = false
                        sessionSeed++
                    },
                    onShuffleRestart = {
                        isShuffled = true
                        sessionSeed++
                    }
                )
            } else if (activeCard != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                ) {
                    if (currentIndex + 2 < sessionQueue.size) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .padding(horizontal = 18.dp)
                                .offset(y = 14.dp),
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {}
                    }
                    if (currentIndex + 1 < sessionQueue.size) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .padding(horizontal = 9.dp)
                                .offset(y = 7.dp),
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        ) {}
                    }

                    AnimatedContent(
                        targetState = activeCard.wordKey to currentIndex,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "flashcard_switch"
                    ) { _ ->
                        FlipFlashcard(
                            card = activeCard,
                            isFlipped = isFlipped,
                            fs = fs,
                            onToggleFlip = { isFlipped = !isFlipped },
                            onSpeak = onSpeak,
                            onAiRead = onAiRead
                        )
                    }
                }

                // Action Controls: Previous | Still Learning | Got It!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (currentIndex > 0) {
                                currentIndex--
                                isFlipped = false
                            }
                        },
                        enabled = currentIndex > 0,
                        modifier = Modifier.testTag("flashcard_prev_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = fs.prev,
                                tint = if (currentIndex > 0) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (!useStarterDeck) onRateCard(activeCard.wordKey, false)
                            sessionQueue.add(activeCard.wordKey)
                            reQueuedCount++
                            currentIndex++
                            isFlipped = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("flashcard_still_learning"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = fs.stillLearning,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            if (!useStarterDeck) onRateCard(activeCard.wordKey, true)
                            knownKeys = knownKeys + activeCard.wordKey
                            currentIndex++
                            isFlipped = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("flashcard_got_it"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = fs.gotIt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact word preview list with mastery indicator & delete for custom words
                if (filteredSource.size > 1) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = fs.upNextTitle(filteredSource.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        filteredSource.take(30).forEach { item ->
                            val isCurrent = activeCard.wordKey == item.wordKey
                            val fullWord = listOfNotNull(item.vocab.article, item.vocab.german).joinToString(" ")
                            val accent = articleColor(item.vocab.article)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val targetIdx = sessionQueue.indexOfFirst { it == item.wordKey }
                                        if (targetIdx >= 0) {
                                            currentIndex = targetIdx
                                            isFlipped = false
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = fullWord,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = item.vocab.english,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (item.isMastered) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = fs.masteredBadge,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier
                                                    .padding(end = 2.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                        SpeakerButton(
                                            onClick = { onSpeak(fullWord, false) },
                                            contentDescription = fs.listen,
                                            tint = accent
                                        )
                                        if (item.isCustom && !useStarterDeck) {
                                            IconButton(
                                                onClick = { onDeleteCustomWord(item.wordKey) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = fs.deleteCustomDesc,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddCustomWordSheet(
            onDismiss = { showAddSheet = false },
            onSave = { item ->
                onAddCustomWord(item)
                useStarterDeck = false
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun FlipFlashcard(
    card: SavedVocabCard,
    isFlipped: Boolean,
    fs: FlashcardStrings,
    onToggleFlip: () -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onAiRead: (String, Boolean) -> Unit
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 340f
        ),
        label = "card_flip_rotation"
    )
    val showingBack = rotation > 90f
    val accent = articleColor(card.vocab.article)
    val fullGermanWord = listOfNotNull(
        card.vocab.article?.trim()?.takeIf { it.isNotEmpty() },
        card.vocab.german.trim()
    ).joinToString(" ")
    val sourceTypeLabel = when (card.sourceType) {
        "LESSON" -> fs.sourceLesson
        "TOPIC" -> fs.sourceTopic
        "CUSTOM", "NEWS" -> fs.sourceCustom
        else -> fs.sourceArticle
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 310.dp)
            .testTag("flashcard_surface")
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onToggleFlip),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (showingBack) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else accent.copy(alpha = 0.55f)
        ),
        tonalElevation = 4.dp
    ) {
        if (!showingBack) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent, accent.copy(alpha = 0.55f), accent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 304.dp)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            LevelBadge(card.level)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "$sourceTypeLabel · ${card.sourceLabel}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (card.isMastered) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = fs.masteredBadge,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        card.vocab.article?.trim()?.takeIf { it.isNotEmpty() }?.let { art ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = art.lowercase(),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accent
                                    )
                                }
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = card.vocab.german,
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                        card.vocab.plural?.trim()?.takeIf { it.isNotEmpty() }?.let { plural ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = fs.pluralPrefix,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = plural,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AudioActionPill(
                                icon = Icons.Rounded.VolumeUp,
                                label = fs.listen,
                                tint = accent,
                                testTag = "flashcard_listen_button",
                                onClick = { onSpeak(fullGermanWord, false) }
                            )
                            AudioActionPill(
                                icon = Icons.Rounded.SlowMotionVideo,
                                label = fs.slow,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                testTag = "flashcard_slow_button",
                                onClick = { onSpeak(fullGermanWord, true) }
                            )
                            AudioActionPill(
                                icon = Icons.Rounded.GraphicEq,
                                label = fs.aiRead,
                                tint = MaterialTheme.colorScheme.secondary,
                                testTag = "flashcard_ai_read_button",
                                onClick = { onAiRead(fullGermanWord, false) }
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = fs.tapToFlip,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = 180f }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 304.dp)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = card.vocab.partOfSpeech.ifBlank { "word" },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = fullGermanWord,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = card.vocab.english,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        if (card.vocab.exampleSentence.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = fs.exampleLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = card.vocab.exampleSentence,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    SpeakerButton(
                                        onClick = { onSpeak(card.vocab.exampleSentence, false) },
                                        contentDescription = fs.listen,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = fs.tapToFlipBack,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FlashcardCompleteCard(
    fs: FlashcardStrings,
    knownCount: Int,
    totalCount: Int,
    reQueuedCount: Int,
    onPracticeAgain: () -> Unit,
    onShuffleRestart: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = fs.deckCompleteTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = fs.deckCompleteSubtitle(knownCount, totalCount),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (reQueuedCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = fs.reQueuedHint(reQueuedCount),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPracticeAgain,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("flashcard_practice_again"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(fs.practiceAgain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onShuffleRestart,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("flashcard_shuffle_restart"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(fs.shuffleRestart, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun FlashcardEmptyState(
    fs: FlashcardStrings,
    isFiltered: Boolean,
    hasStarter: Boolean,
    onOpenTopics: () -> Unit,
    onTryStarter: () -> Unit,
    onAddWord: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Style,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = fs.emptyTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isFiltered) fs.emptyFilteredSubtitle else fs.emptySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAddWord,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("flashcard_empty_add_word"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(fs.addWord)
            }
            if (!isFiltered) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasStarter) {
                        OutlinedButton(
                            onClick = onTryStarter,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("flashcard_try_starter"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(fs.tryStarterDeck, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenTopics,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("flashcard_open_topics"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(fs.browseTopics, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
