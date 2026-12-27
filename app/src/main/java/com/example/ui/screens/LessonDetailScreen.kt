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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseAttemptEntity
import com.example.data.local.LessonEntity
import com.example.data.model.ChatMessageItem
import com.example.data.model.Exercise
import com.example.data.model.LessonContent
import com.example.ui.LessonActionState
import com.example.ui.components.LevelBadge
import com.example.ui.components.SampleAiNoticeBanner
import com.example.ui.i18n.LocalAppStrings

private val LessonTabKeys = listOf("rules", "examples", "mistakes", "vocabulary", "exercises", "chat")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    entity: LessonEntity,
    content: LessonContent,
    attempts: List<ExerciseAttemptEntity>,
    chatMessages: List<ChatMessageItem>,
    actionState: LessonActionState,
    onBack: () -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onSimplify: () -> Unit,
    onDismissSimplified: () -> Unit,
    onMoreExamples: () -> Unit,
    onMoreExercises: () -> Unit,
    onClearBanner: () -> Unit,
    onSubmitExercise: (Exercise, String) -> Unit,
    onSendChat: (String) -> Unit,
    onAiRead: (String, Boolean) -> Unit = { _, _ -> },
    onPracticeSpeaking: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val tabLabels = listOf(
        strings.tabRules,
        strings.tabExamples,
        strings.tabMistakes,
        strings.tabVocabulary,
        strings.tabExercises,
        strings.tabChat
    )

    var selectedTab by remember { mutableIntStateOf(0) }
    // B2, C1, C2 start in simple German with English/Arabic toggle button
    var showGermanExplanation by remember(entity.id) {
        mutableStateOf(content.level.usesGermanExplanationsByDefault)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lesson_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LevelBadge(content.level)
                            if (entity.bestScorePercent != null) {
                                Text(
                                    text = strings.bestScore(entity.bestScorePercent),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        Text(
                            text = content.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Level mismatch notice & Sample AI notice
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (content.levelMismatchNote != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = "Level note",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = content.levelMismatchNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (content.isSampleResponse) {
                    SampleAiNoticeBanner(compact = true)
                }

                // Quick action chips bar: Explain simply, More examples, More exercises, Lang toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionPillButton(
                        label = if (actionState.isSimplifying) strings.actionSimplifying else strings.actionSimplify,
                        icon = Icons.Outlined.Lightbulb,
                        isLoading = actionState.isSimplifying,
                        onClick = onSimplify,
                        testTag = "simplify_button"
                    )
                    ActionPillButton(
                        label = if (actionState.isLoadingExamples) strings.actionAdding else strings.actionMoreExamples,
                        icon = Icons.Rounded.Add,
                        isLoading = actionState.isLoadingExamples,
                        onClick = {
                            onMoreExamples()
                            selectedTab = 1
                        },
                        testTag = "more_examples_button"
                    )
                    ActionPillButton(
                        label = if (actionState.isLoadingExercises) strings.actionAdding else strings.actionMoreExercises,
                        icon = Icons.Rounded.Add,
                        isLoading = actionState.isLoadingExercises,
                        onClick = {
                            onMoreExercises()
                            selectedTab = 4
                        },
                        testTag = "more_exercises_button"
                    )
                    ActionPillButton(
                        label = if (showGermanExplanation) strings.showNativeLanguage else strings.showGerman,
                        icon = Icons.Outlined.Translate,
                        isLoading = false,
                        onClick = { showGermanExplanation = !showGermanExplanation },
                        testTag = "toggle_language_button"
                    )
                }

                AnimatedVisibility(visible = actionState.simplifiedExplanation != null) {
                    actionState.simplifiedExplanation?.let { simplified ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = simplified,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                IconButton(onClick = onDismissSimplified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss simple explanation",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = actionState.bannerMessage != null || actionState.errorMessage != null) {
                    val msg = actionState.errorMessage ?: actionState.bannerMessage.orEmpty()
                    val isErr = actionState.errorMessage != null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.clickable { onClearBanner() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isErr) Icons.Outlined.WarningAmber else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Scrollable section tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabLabels.forEachIndexed { index, title ->
                    val key = LessonTabKeys[index]
                    val selected = selectedTab == index
                    val badgeCount = when (index) {
                        1 -> content.examples.size
                        3 -> content.vocabulary.size
                        4 -> content.exercises.size
                        else -> null
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lesson_tab_$key")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedTab = index },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Text(
                            text = if (badgeCount != null) "$title ($badgeCount)" else title,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            when (selectedTab) {
                0 -> RulesTabContent(content, showGermanExplanation, onSpeak)
                1 -> ExamplesTabContent(
                    content = content,
                    onSpeak = onSpeak,
                    onAiRead = onAiRead,
                    onPracticeSpeaking = onPracticeSpeaking
                )
                2 -> MistakesTabContent(content, showGermanExplanation, onSpeak)
                3 -> VocabularyTabContent(content, onSpeak)
                4 -> ExercisesTabContent(
                    exercises = content.exercises,
                    attempts = attempts,
                    isEvaluatingId = actionState.isEvaluatingId,
                    showGermanExplanation = showGermanExplanation,
                    validationPassed = content.validationPassed,
                    onSubmit = onSubmitExercise,
                    onSpeak = onSpeak
                )
                5 -> ChatTabContent(
                    lessonTitle = content.title,
                    messages = chatMessages,
                    isSending = actionState.isSendingChat,
                    onSend = onSendChat
                )
            }
        }
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isLoading: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !isLoading, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
