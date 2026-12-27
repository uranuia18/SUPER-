package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.DefaultTopicPresets
import com.example.data.model.TopicPreset
import com.example.data.model.TopicVocabDeck
import com.example.data.model.VocabItem
import com.example.data.repo.SavedTopicDeck
import com.example.ui.TopicVocabState
import com.example.ui.components.LevelBadge
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.components.SpeakerButton
import com.example.ui.components.UmlautKeyBar
import com.example.ui.components.articleColor
import com.example.ui.i18n.exploreStringsFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicVocabScreen(
    selectedLevel: CefrLevel,
    appLanguage: AppLanguage,
    state: TopicVocabState,
    isOnline: Boolean,
    savedDecks: List<SavedTopicDeck> = emptyList(),
    onBack: () -> Unit,
    onLoadTopic: (promptTopic: String, displayLabel: String, forceAi: Boolean) -> Unit,
    onOpenSavedDeck: (TopicVocabDeck) -> Unit = {},
    onDeleteSavedDeck: (Long) -> Unit = {},
    onResetToTopics: () -> Unit,
    onSpeakDevice: (String) -> Unit,
    onReadWithAi: (String) -> Unit,
    onPracticeSpeaking: (String) -> Unit
) {
    BackHandler {
        if (state is TopicVocabState.Idle) onBack() else onResetToTopics()
    }
    val exStrings = exploreStringsFor(appLanguage)
    val isAr = appLanguage == AppLanguage.ARABIC
    var customTopic by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(
                        onClick = { if (state is TopicVocabState.Idle) onBack() else onResetToTopics() },
                        modifier = Modifier.testTag("topics_back_button")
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
                            imageVector = Icons.Rounded.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(exStrings.topicsTitle, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        LevelBadge(selectedLevel)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isOnline) {
                item { OfflineNoticeBanner() }
            }

            when (state) {
                is TopicVocabState.Idle -> {
                    item {
                        Text(
                            text = exStrings.topicsSubtitle(selectedLevel.code),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Custom Topic Input
                    item {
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customTopic,
                                        onValueChange = { customTopic = it },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("custom_vocab_topic_input"),
                                        placeholder = { Text(exStrings.customVocabPlaceholder) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                        )
                                    )
                                    Button(
                                        onClick = {
                                            if (customTopic.isNotBlank()) {
                                                onLoadTopic(customTopic.trim(), customTopic.trim(), true)
                                            }
                                        },
                                        enabled = customTopic.isNotBlank() && isOnline,
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("custom_vocab_generate_btn"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(exStrings.loadCustomVocab)
                                    }
                                }
                                UmlautKeyBar(onInsert = { customTopic += it })
                            }
                        }
                    }

                    // 2-column preset cards (all available offline!)
                    val pairs = DefaultTopicPresets.chunked(2)
                    items(pairs) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { preset ->
                                TopicPresetCard(
                                    preset = preset,
                                    isAr = isAr,
                                    offlineBadge = exStrings.offlineReadyBadge,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val label = if (isAr) preset.labelAr else preset.labelEn
                                        onLoadTopic(preset.promptTopic, label, false)
                                    }
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    // Saved offline AI-generated decks
                    if (savedDecks.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.OfflinePin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "${exStrings.savedDecksTitle} (${savedDecks.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        items(savedDecks, key = { it.id }) { saved ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenSavedDeck(saved.deck) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            saved.deck.topicTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            "${saved.deck.level.code} · ${exStrings.wordsCount(saved.deck.items.size)} · ${exStrings.savedOfflineBadge}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSavedDeck(saved.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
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

                is TopicVocabState.Loading -> item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = state.topicLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = exStrings.loadingVocab,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is TopicVocabState.Error -> item {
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onLoadTopic(state.topicLabel, state.topicLabel, true) }) {
                                    Text(exStrings.retryBtn)
                                }
                                OutlinedButton(onClick = onResetToTopics) {
                                    Text(exStrings.backToTopics)
                                }
                            }
                        }
                    }
                }

                is TopicVocabState.Success -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.deck.topicTitle,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${exStrings.wordsCount(state.deck.items.size)} · ${exStrings.savedOfflineBadge}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                OutlinedButton(
                                    onClick = onResetToTopics,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(exStrings.backToTopics)
                                }
                            }
                            if (isOnline) {
                                OutlinedButton(
                                    onClick = { onLoadTopic(state.deck.topicTitle, state.deck.topicTitle, true) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(exStrings.refreshWithAiBtn)
                                }
                            }
                        }
                    }

                    items(state.deck.items) { item ->
                        TopicWordCard(
                            item = item,
                            onSpeakDevice = { onSpeakDevice(it) },
                            onReadWithAi = { onReadWithAi(it) },
                            onPracticeSpeaking = { onPracticeSpeaking(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicPresetCard(
    preset: TopicPreset,
    isAr: Boolean,
    offlineBadge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, tint) = presetVisual(preset.id)
    Surface(
        modifier = modifier
            .testTag("topic_preset_${preset.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = tint.copy(alpha = 0.14f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = offlineBadge,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = if (isAr) preset.labelAr else preset.labelEn,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = preset.germanHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TopicWordCard(
    item: VocabItem,
    onSpeakDevice: (String) -> Unit,
    onReadWithAi: (String) -> Unit,
    onPracticeSpeaking: (String) -> Unit
) {
    val artColor = articleColor(item.article)
    val fullWord = if (!item.article.isNullOrBlank()) "${item.article} ${item.german}" else item.german
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSpeakDevice(fullWord) },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                                    color = artColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.article,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = artColor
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                SpeakerButton(onClick = { onSpeakDevice(fullWord) }, contentDescription = "Hear $fullWord")
                IconButton(onClick = { onReadWithAi(item.exampleSentence.ifBlank { fullWord }) }) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "AI read $fullWord",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { onPracticeSpeaking(item.exampleSentence.ifBlank { fullWord }) }) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Speak $fullWord",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (item.exampleSentence.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = item.exampleSentence,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun presetVisual(id: String): Pair<ImageVector, Color> = when (id) {
    "school" -> Icons.Outlined.School to Color(0xFF1A5A9C)
    "market" -> Icons.Outlined.ShoppingBasket to Color(0xFFC81E1E)
    "home" -> Icons.Outlined.Home to Color(0xFFC58E00)
    "city" -> Icons.Outlined.DirectionsBus to Color(0xFF1F6E4A)
    "clothes" -> Icons.Outlined.Checkroom to Color(0xFF8C1D24)
    "health" -> Icons.Outlined.HealthAndSafety to Color(0xFF1F6E4A)
    "work" -> Icons.Outlined.WorkOutline to Color(0xFF4F4B45)
    else -> Icons.Outlined.WbSunny to Color(0xFFC58E00)
}
