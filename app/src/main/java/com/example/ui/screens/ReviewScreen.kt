package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ExerciseEvaluation
import com.example.data.model.ExerciseType
import com.example.data.model.ReviewCardItem
import com.example.data.model.SavedVocabCard
import com.example.data.model.VocabItem
import com.example.ui.components.LevelBadge
import com.example.ui.components.SpeakerButton
import com.example.ui.components.UmlautKeyBar
import com.example.ui.components.VocabFlashcardsSection
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.flashcardStrings
import kotlin.math.max

private enum class ReviewMode {
    MISTAKES, FLASHCARDS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(
    allCards: List<ReviewCardItem>,
    onCheckAnswer: (ReviewCardItem, String, (ExerciseEvaluation) -> Unit) -> Unit,
    onRateCard: (Long, Int) -> Unit,
    onOpenLesson: (Long) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    savedVocab: List<SavedVocabCard> = emptyList(),
    starterVocab: List<SavedVocabCard> = emptyList(),
    onAiRead: (String, Boolean) -> Unit = { _, _ -> },
    onOpenTopics: () -> Unit = {},
    onRateFlashcard: (wordKey: String, knewIt: Boolean) -> Unit = { _, _ -> },
    onAddCustomWord: (VocabItem) -> Unit = {},
    onDeleteCustomWord: (wordKey: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fs = flashcardStrings()
    var activeMode by rememberSaveable { mutableStateOf(ReviewMode.MISTAKES) }
    val now = System.currentTimeMillis()
    val dueCards = remember(allCards, now) {
        allCards.filter { !it.isMastered && it.nextReviewAt <= now }
    }
    val masteredCount = remember(allCards) { allCards.count { it.isMastered } }
    val activeCard = dueCards.firstOrNull()

    var answerInput by remember(activeCard?.id) { mutableStateOf("") }
    var evaluation by remember(activeCard?.id) { mutableStateOf<ExerciseEvaluation?>(null) }
    val wordOrderSelection = remember(activeCard?.id) { mutableStateListOf<String>() }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_review) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.reviewTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.reviewSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mode switcher: Mistakes Review | Vocab Flashcards
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReviewModePill(
                        label = "${fs.modeMistakes} (${dueCards.size})",
                        icon = Icons.Rounded.AutoAwesome,
                        selected = activeMode == ReviewMode.MISTAKES,
                        testTag = "review_mode_mistakes",
                        onClick = { activeMode = ReviewMode.MISTAKES },
                        modifier = Modifier.weight(1f)
                    )
                    ReviewModePill(
                        label = "${fs.modeFlashcards} (${savedVocab.size})",
                        icon = Icons.Rounded.Style,
                        selected = activeMode == ReviewMode.FLASHCARDS,
                        testTag = "review_mode_flashcards",
                        onClick = { activeMode = ReviewMode.FLASHCARDS },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (activeMode == ReviewMode.FLASHCARDS) {
            item(key = "vocab_flashcards_mode") {
                VocabFlashcardsSection(
                    savedVocab = savedVocab,
                    starterVocab = starterVocab,
                    onSpeak = onSpeak,
                    onAiRead = onAiRead,
                    onOpenTopics = onOpenTopics,
                    onRateCard = onRateFlashcard,
                    onAddCustomWord = onAddCustomWord,
                    onDeleteCustomWord = onDeleteCustomWord
                )
            }
        } else {
        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReviewStatTile(
                    label = strings.dueNow,
                    value = dueCards.size.toString(),
                    highlight = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                ReviewStatTile(
                    label = strings.mastered,
                    value = masteredCount.toString(),
                    highlight = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                ReviewStatTile(
                    label = strings.tracked,
                    value = allCards.size.toString(),
                    highlight = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (activeCard == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_empty_review,
                        contentDescription = "All caught up flashcards",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(180.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Text(
                        text = if (allCards.isEmpty()) strings.noMistakesYetTitle else strings.caughtUpTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (allCards.isEmpty()) strings.noMistakesYetSubtitle else strings.caughtUpSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            item(key = activeCard.id) {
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
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LevelBadge(activeCard.level)
                                Text(
                                    text = activeCard.lessonTopic,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = strings.missedCount(activeCard.wrongCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Text(
                            text = activeCard.exercise.prompt,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (activeCard.lastUserAnswer.isNotBlank() && evaluation == null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            ) {
                                Text(
                                    text = strings.previousAnswer(activeCard.lastUserAnswer),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }

                        if (evaluation == null) {
                            when (activeCard.exercise.type) {
                                ExerciseType.MULTIPLE_CHOICE -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        activeCard.exercise.options.forEach { option ->
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onCheckAnswer(activeCard, option) { evaluation = it }
                                                    },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            ) {
                                                Text(
                                                    text = option,
                                                    modifier = Modifier.padding(14.dp),
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            }
                                        }
                                    }
                                }
                                ExerciseType.WORD_ORDER -> {
                                    val remaining = activeCard.exercise.scrambledWords.toMutableList().apply {
                                        wordOrderSelection.forEach { remove(it) }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            wordOrderSelection.forEachIndexed { i, w ->
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { wordOrderSelection.removeAt(i) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.primary
                                                ) {
                                                    Text(
                                                        text = w,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        color = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                }
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            remaining.forEach { w ->
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { wordOrderSelection.add(w) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = w,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onCheckAnswer(activeCard, wordOrderSelection.joinToString(" ")) { evaluation = it }
                                        },
                                        enabled = wordOrderSelection.isNotEmpty(),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(strings.checkAnswer)
                                    }
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = answerInput,
                                        onValueChange = { answerInput = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text(strings.shortWritingPlaceholder) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    UmlautKeyBar(onInsert = { answerInput += it })
                                    Button(
                                        onClick = {
                                            onCheckAnswer(activeCard, answerInput) { evaluation = it }
                                        },
                                        enabled = answerInput.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(strings.checkAnswer)
                                    }
                                }
                            }
                        } else {
                            val result = evaluation!!
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = if (result.isCorrect) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (result.isCorrect) strings.niceRecall else strings.practiceAgainSoon,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = result.feedbackEn,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = result.suggestedVersion,
                                                modifier = Modifier.weight(1f),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                        SpeakerButton(
                                            onClick = { onSpeak(result.suggestedVersion, false) },
                                            contentDescription = "Pronounce answer"
                                        )
                                    }
                                }
                            }

                            Text(
                                text = strings.scheduleNextReview,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onRateCard(activeCard.id, 1)
                                        evaluation = null
                                        answerInput = ""
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("review_rate_again"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.rateAgain)
                                }
                                Button(
                                    onClick = {
                                        onRateCard(activeCard.id, 4)
                                        evaluation = null
                                        answerInput = ""
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("review_rate_good"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary
                                    )
                                ) {
                                    Text(strings.rateGood)
                                }
                                Button(
                                    onClick = {
                                        onRateCard(activeCard.id, 5)
                                        evaluation = null
                                        answerInput = ""
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("review_rate_easy"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.rateEasy)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upcoming scheduled cards
        val upcoming = allCards.filter { it.id != activeCard?.id }
        if (upcoming.isNotEmpty()) {
            item {
                Text(
                    text = strings.trackedQueue(upcoming.size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(upcoming, key = { "q_${it.id}" }) { card ->
                val daysUntil = max(0L, (card.nextReviewAt - now) / (24L * 60L * 60L * 1000L))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenLesson(card.lessonId) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LevelBadge(card.level)
                                Text(
                                    text = card.lessonTopic,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(
                                text = card.exercise.prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = when {
                                card.isMastered -> strings.statusMastered
                                daysUntil == 0L -> strings.statusDue
                                else -> strings.statusInDays(daysUntil)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (card.isMastered) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ReviewModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f),
        tonalElevation = if (selected) 2.dp else 0.dp,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReviewStatTile(
    label: String,
    value: String,
    highlight: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = highlight
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
