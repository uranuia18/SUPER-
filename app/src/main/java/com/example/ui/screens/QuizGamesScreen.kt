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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.QuizGameMode
import com.example.ui.QuizGameState
import com.example.ui.components.LevelBadge
import com.example.ui.components.OfflineNoticeBanner
import com.example.ui.components.SpeakerButton
import com.example.ui.components.articleColor
import com.example.ui.i18n.exploreStringsFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizGamesScreen(
    selectedLevel: CefrLevel,
    appLanguage: AppLanguage,
    state: QuizGameState,
    isOnline: Boolean,
    onBack: () -> Unit,
    onStartMode: (QuizGameMode) -> Unit,
    onPlayOffline: (QuizGameMode) -> Unit = onStartMode,
    onResetToModes: () -> Unit,
    onSpeakGerman: (String) -> Unit,
    onOpenFriendsChallenge: () -> Unit = {}
) {
    BackHandler {
        if (state is QuizGameState.Idle) onBack() else onResetToModes()
    }
    val exStrings = exploreStringsFor(appLanguage)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(
                        onClick = { if (state is QuizGameState.Idle) onBack() else onResetToModes() },
                        modifier = Modifier.testTag("quiz_games_back")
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
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(exStrings.quizTitle, style = MaterialTheme.typography.titleLarge)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!isOnline) {
                item { OfflineNoticeBanner() }
            }

            when (state) {
                is QuizGameState.Idle -> {
                    item {
                        Text(
                            text = exStrings.quizSubtitle(selectedLevel.code),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isOnline) {
                        item {
                            Text(
                                text = exStrings.offlineModeNoticeQuiz,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    item {
                        val chStrings = com.example.ui.i18n.challengeStringsFor(appLanguage)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_challenge_friends_cta")
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenFriendsChallenge),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = chStrings.challengeFriendsCta,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chStrings.challengeFriendsCta,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = chStrings.cardDesc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    item {
                        QuizModeCard(
                            title = exStrings.modeArticleRush,
                            desc = exStrings.modeArticleRushDesc,
                            icon = Icons.Rounded.Bolt,
                            accent = Color(0xFF1A5A9C),
                            offlineBadge = exStrings.offlineReadyBadge,
                            playOfflineLabel = exStrings.playOfflineBtn,
                            playAiLabel = exStrings.playWithAiBtn,
                            isOnline = isOnline,
                            testTag = "quiz_mode_article_rush",
                            onClick = { onStartMode(QuizGameMode.ARTICLE_RUSH) },
                            onPlayOffline = { onPlayOffline(QuizGameMode.ARTICLE_RUSH) }
                        )
                    }
                    item {
                        QuizModeCard(
                            title = exStrings.modeMeaningMatch,
                            desc = exStrings.modeMeaningMatchDesc,
                            icon = Icons.Outlined.Style,
                            accent = MaterialTheme.colorScheme.primary,
                            offlineBadge = exStrings.offlineReadyBadge,
                            playOfflineLabel = exStrings.playOfflineBtn,
                            playAiLabel = exStrings.playWithAiBtn,
                            isOnline = isOnline,
                            testTag = "quiz_mode_meaning_match",
                            onClick = { onStartMode(QuizGameMode.MEANING_MATCH) },
                            onPlayOffline = { onPlayOffline(QuizGameMode.MEANING_MATCH) }
                        )
                    }
                    item {
                        QuizModeCard(
                            title = exStrings.modeTriviaGap,
                            desc = exStrings.modeTriviaGapDesc,
                            icon = Icons.Outlined.Psychology,
                            accent = MaterialTheme.colorScheme.tertiary,
                            offlineBadge = exStrings.offlineReadyBadge,
                            playOfflineLabel = exStrings.playOfflineBtn,
                            playAiLabel = exStrings.playWithAiBtn,
                            isOnline = isOnline,
                            testTag = "quiz_mode_trivia_gap",
                            onClick = { onStartMode(QuizGameMode.TRIVIA_GAP) },
                            onPlayOffline = { onPlayOffline(QuizGameMode.TRIVIA_GAP) }
                        )
                    }
                }

                is QuizGameState.Loading -> item {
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
                                text = exStrings.loadingQuiz,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is QuizGameState.Error -> item {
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
                                Button(onClick = { onStartMode(state.mode) }) { Text(exStrings.retryBtn) }
                                OutlinedButton(onClick = onResetToModes) { Text(exStrings.switchGame) }
                            }
                        }
                    }
                }

                is QuizGameState.Success -> item {
                    QuizPlaySession(
                        mode = state.mode,
                        questions = state.questions,
                        exStrings = exStrings,
                        onSpeakGerman = onSpeakGerman,
                        onPlayAgain = { onStartMode(state.mode) },
                        onSwitchGame = onResetToModes
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizModeCard(
    title: String,
    desc: String,
    icon: ImageVector,
    accent: Color,
    offlineBadge: String,
    playOfflineLabel: String,
    playAiLabel: String,
    isOnline: Boolean,
    testTag: String,
    onClick: () -> Unit,
    onPlayOffline: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.size(50.dp),
                    shape = RoundedCornerShape(15.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = offlineBadge,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPlayOffline,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(playOfflineLabel, maxLines = 1)
                }
                if (isOnline) {
                    Button(
                        onClick = onClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(playAiLabel, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizPlaySession(
    mode: QuizGameMode,
    questions: List<com.example.data.model.QuizGameQuestion>,
    exStrings: com.example.ui.i18n.ExploreStrings,
    onSpeakGerman: (String) -> Unit,
    onPlayAgain: () -> Unit,
    onSwitchGame: () -> Unit
) {
    var currentIndex by remember(questions) { mutableIntStateOf(0) }
    var chosenIndex by remember(questions, currentIndex) { mutableStateOf<Int?>(null) }
    var score by remember(questions) { mutableIntStateOf(0) }
    var streak by remember(questions) { mutableIntStateOf(0) }
    var finished by remember(questions) { mutableStateOf(false) }

    if (finished || currentIndex >= questions.size) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    text = exStrings.quizDoneTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = exStrings.quizDoneSubtitle(score, questions.size),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onPlayAgain, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(exStrings.playAgain)
                    }
                    OutlinedButton(onClick = onSwitchGame, shape = RoundedCornerShape(14.dp)) {
                        Text(exStrings.switchGame)
                    }
                }
            }
        }
        return
    }

    val q = questions[currentIndex]
    val answered = chosenIndex != null
    val isRight = chosenIndex == q.correctIndex

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = exStrings.questionProgress(currentIndex + 1, questions.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = exStrings.scoreLabel(score),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (streak > 0) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = exStrings.streakLabel(streak),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = q.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = q.germanWord,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                    SpeakerButton(
                        onClick = {
                            val spoken = if (answered && mode == QuizGameMode.ARTICLE_RUSH) {
                                "${q.options[q.correctIndex]} ${q.germanWord}"
                            } else q.germanWord
                            onSpeakGerman(spoken)
                        },
                        contentDescription = "Listen to ${q.germanWord}"
                    )
                }
            }
        }

        if (mode == QuizGameMode.ARTICLE_RUSH) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                q.options.forEachIndexed { idx, opt ->
                    val artColor = articleColor(opt)
                    val isSelected = chosenIndex == idx
                    val isCorrectOpt = idx == q.correctIndex
                    val bg = when {
                        !answered -> artColor.copy(alpha = 0.14f)
                        isCorrectOpt -> MaterialTheme.colorScheme.tertiary
                        isSelected -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val fg = when {
                        !answered -> artColor
                        isCorrectOpt || isSelected -> Color.White
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("quiz_article_opt_$opt")
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !answered) {
                                chosenIndex = idx
                                if (idx == q.correctIndex) {
                                    score++
                                    streak++
                                    onSpeakGerman("$opt ${q.germanWord}")
                                } else {
                                    streak = 0
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = bg,
                        border = BorderStroke(
                            if (!answered) 1.5.dp else 0.dp,
                            if (!answered) artColor.copy(alpha = 0.4f) else Color.Transparent
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                q.options.forEachIndexed { idx, opt ->
                    val isSelected = chosenIndex == idx
                    val isCorrectOpt = idx == q.correctIndex
                    val bg = when {
                        !answered -> MaterialTheme.colorScheme.surfaceContainerLowest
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
                            .testTag("quiz_option_$idx")
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !answered) {
                                chosenIndex = idx
                                if (idx == q.correctIndex) {
                                    score++
                                    streak++
                                } else {
                                    streak = 0
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(
                            1.dp,
                            if (answered && isCorrectOpt) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodyLarge, color = fg, modifier = Modifier.weight(1f))
                            if (answered && isCorrectOpt) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }
        }

        if (answered) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (isRight) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isRight) exStrings.correctBadge else exStrings.wrongBadge,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isRight) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = q.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isRight) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Button(
                onClick = {
                    if (currentIndex < questions.lastIndex) currentIndex++ else finished = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("quiz_next_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(if (currentIndex < questions.lastIndex) exStrings.nextQuestion else exStrings.seeResults)
            }
        }
    }
}
