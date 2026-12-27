package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseAttemptEntity
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.ui.components.SpeakerButton
import com.example.ui.components.UmlautKeyBar
import com.example.ui.i18n.LocalAppStrings

@Composable
fun ExercisesTabContent(
    exercises: List<Exercise>,
    attempts: List<ExerciseAttemptEntity>,
    isEvaluatingId: String?,
    showGermanExplanation: Boolean,
    validationPassed: Boolean,
    onSubmit: (Exercise, String) -> Unit,
    onSpeak: (String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val latestAttempts = remember(attempts) {
        attempts.groupBy { it.exerciseId }.mapValues { (_, list) -> list.maxByOrNull { it.answeredAt }!! }
    }
    val answeredCount = latestAttempts.size
    val correctCount = latestAttempts.values.count { it.isCorrect }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = strings.progressAnswered(answeredCount, exercises.size),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = strings.correctAutoSaved(correctCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (validationPassed) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = strings.validated,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.validated,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }

        itemsIndexed(exercises, key = { _, e -> e.id }) { index, exercise ->
            ExerciseCard(
                index = index + 1,
                exercise = exercise,
                latestAttempt = latestAttempts[exercise.id],
                isEvaluating = isEvaluatingId == exercise.id,
                showGermanExplanation = showGermanExplanation,
                onSubmit = { answer -> onSubmit(exercise, answer) },
                onSpeak = onSpeak
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCard(
    index: Int,
    exercise: Exercise,
    latestAttempt: ExerciseAttemptEntity?,
    isEvaluating: Boolean,
    showGermanExplanation: Boolean,
    onSubmit: (String) -> Unit,
    onSpeak: (String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var textAnswer by remember(exercise.id) { mutableStateOf("") }
    var selectedOption by remember(exercise.id) { mutableStateOf<String?>(null) }
    val selectedWords = remember(exercise.id) { mutableStateListOf<String>() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                latestAttempt?.isCorrect == true -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                latestAttempt?.isCorrect == false -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        text = "#$index · ${strings.exerciseTypeName(exercise.type)}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (latestAttempt != null) {
                    Icon(
                        imageVector = if (latestAttempt.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = if (latestAttempt.isCorrect) strings.feedbackCorrect else strings.feedbackNeedsWork,
                        tint = if (latestAttempt.isCorrect) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = exercise.prompt,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!exercise.hint.isNullOrBlank()) {
                Text(
                    text = "${strings.hintLabel}: ${exercise.hint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            when (exercise.type) {
                ExerciseType.MULTIPLE_CHOICE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        exercise.options.forEach { option ->
                            val isSelected = selectedOption == option
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedOption = option
                                        onSubmit(option)
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Text(
                                    text = option,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                ExerciseType.WORD_ORDER -> {
                    val remaining = exercise.scrambledWords.toMutableList().apply {
                        selectedWords.forEach { w -> remove(w) }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedWords.isEmpty()) {
                                Text(
                                    text = strings.tapWordsHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        selectedWords.forEachIndexed { wi, word ->
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { selectedWords.removeAt(wi) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = word,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            remaining.forEach { word ->
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedWords.add(word) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = word,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSubmit(selectedWords.joinToString(" ")) },
                            enabled = selectedWords.isNotEmpty() && !isEvaluating,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.checkSentence)
                        }
                        if (selectedWords.isNotEmpty()) {
                            TextButton(onClick = { selectedWords.clear() }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.clear)
                            }
                        }
                    }
                }

                ExerciseType.FILL_IN_BLANK,
                ExerciseType.TRANSLATION,
                ExerciseType.SHORT_WRITING -> {
                    OutlinedTextField(
                        value = textAnswer,
                        onValueChange = { textAnswer = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exercise_input_${exercise.id}"),
                        placeholder = {
                            Text(
                                when (exercise.type) {
                                    ExerciseType.FILL_IN_BLANK -> strings.fillBlankPlaceholder
                                    ExerciseType.TRANSLATION -> strings.translationPlaceholder
                                    else -> strings.shortWritingPlaceholder
                                }
                            )
                        },
                        singleLine = exercise.type == ExerciseType.FILL_IN_BLANK,
                        minLines = if (exercise.type == ExerciseType.SHORT_WRITING) 2 else 1,
                        shape = RoundedCornerShape(12.dp)
                    )
                    UmlautKeyBar(onInsert = { textAnswer += it })
                    Button(
                        onClick = { onSubmit(textAnswer) },
                        enabled = textAnswer.isNotBlank() && !isEvaluating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("check_exercise_${exercise.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isEvaluating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(strings.evaluating)
                        } else {
                            Text(strings.checkAnswer)
                        }
                    }
                }
            }

            // Feedback card
            if (latestAttempt != null) {
                val ok = latestAttempt.isCorrect
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (ok) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (ok) strings.feedbackCorrect else strings.feedbackNeedsWork,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (ok) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = if (showGermanExplanation && !latestAttempt.feedbackDe.isNullOrBlank()) {
                                latestAttempt.feedbackDe
                            } else {
                                latestAttempt.feedbackEn
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${strings.answerLabel}: ${latestAttempt.suggestedVersion}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            SpeakerButton(
                                onClick = { onSpeak(latestAttempt.suggestedVersion, false) },
                                contentDescription = "Listen to correct answer"
                            )
                        }
                    }
                }
            }
        }
    }
}
