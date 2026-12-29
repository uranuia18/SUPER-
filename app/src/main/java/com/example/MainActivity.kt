package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppDestination
import com.example.data.model.ExploreSection
import com.example.data.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.PersonalGeminiKeySheet
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.ExploreArticleScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FriendsChallengeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OriginalNewsScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.QuizGamesScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SpeakScreen
import com.example.ui.screens.TopicVocabScreen
import com.example.ui.theme.DeutschWerkTheme
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            DeutschWerkApp()
        }
    }
}

@Composable
fun DeutschWerkApp(vm: MainViewModel = viewModel()) {
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val appLanguage by vm.appLanguage.collectAsStateWithLifecycle()
    val strings = stringsFor(appLanguage)
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val destination by vm.currentDestination.collectAsStateWithLifecycle()
    val selectedLevel by vm.selectedLevel.collectAsStateWithLifecycle()
    val topicInput by vm.topicInput.collectAsStateWithLifecycle()
    val notesInput by vm.notesInput.collectAsStateWithLifecycle()
    val generationState by vm.generationState.collectAsStateWithLifecycle()
    val allLessons by vm.allLessons.collectAsStateWithLifecycle()
    val reviewCards by vm.reviewCards.collectAsStateWithLifecycle()
    val savedVocabCards by vm.savedVocabCards.collectAsStateWithLifecycle()
    val progressSnapshot by vm.progressSnapshot.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val librarySearch by vm.librarySearch.collectAsStateWithLifecycle()
    val libraryLevelFilter by vm.libraryLevelFilter.collectAsStateWithLifecycle()

    val activeLesson by vm.activeLesson.collectAsStateWithLifecycle()
    val activeAttempts by vm.activeLessonAttempts.collectAsStateWithLifecycle()
    val activeChat by vm.activeLessonChat.collectAsStateWithLifecycle()
    val lessonActionState by vm.lessonActionState.collectAsStateWithLifecycle()

    val speakingTarget by vm.speakingTarget.collectAsStateWithLifecycle()
    val speakingFreeMode by vm.speakingFreeMode.collectAsStateWithLifecycle()
    val speakingEvalState by vm.speakingEvalState.collectAsStateWithLifecycle()
    val aiReaderState by vm.aiReaderState.collectAsStateWithLifecycle()
    val activeExploreSection by vm.activeExploreSection.collectAsStateWithLifecycle()
    val exploreArticleState by vm.exploreArticleState.collectAsStateWithLifecycle()
    val quizGameState by vm.quizGameState.collectAsStateWithLifecycle()
    val topicVocabState by vm.topicVocabState.collectAsStateWithLifecycle()
    val savedReading by vm.savedReadingArticles.collectAsStateWithLifecycle()
    val savedCulture by vm.savedCultureArticles.collectAsStateWithLifecycle()
    val savedNews by vm.savedNewsArticles.collectAsStateWithLifecycle()
    val savedTopics by vm.savedTopicDecks.collectAsStateWithLifecycle()
    val originalNewsState by vm.originalNewsState.collectAsStateWithLifecycle()
    val newsTranslationState by vm.newsTranslationState.collectAsStateWithLifecycle()
    val wordLookupState by vm.wordLookupState.collectAsStateWithLifecycle()
    val dailyGoalTarget by vm.dailyGoalTarget.collectAsStateWithLifecycle()
    val reminderEnabled by vm.reminderEnabled.collectAsStateWithLifecycle()
    val reminderHour by vm.reminderHour.collectAsStateWithLifecycle()
    val personalKeyMasked by vm.personalKeyMasked.collectAsStateWithLifecycle()
    val personalKeyModel by vm.personalKeyModel.collectAsStateWithLifecycle()
    val personalKeyUiState by vm.personalKeyUiState.collectAsStateWithLifecycle()
    val aiUsageSnapshot by vm.aiUsageSnapshot.collectAsStateWithLifecycle()
    var showPersonalKeySheet by remember { mutableStateOf(false) }
    val savedGermanWords = savedVocabCards.map { it.vocab.german.trim().lowercase() }.toSet()

    DeutschWerkTheme(darkTheme = useDarkTheme, isArabic = appLanguage.isRtl) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            val currentLessonPair = activeLesson
            val exploreSection = activeExploreSection
            if (currentLessonPair != null) {
            LessonDetailScreen(
                entity = currentLessonPair.first,
                content = currentLessonPair.second,
                attempts = activeAttempts,
                chatMessages = activeChat,
                actionState = lessonActionState,
                onBack = { vm.closeLesson() },
                onSpeak = { text, slow -> vm.speakGerman(text, slow) },
                onSimplify = { vm.simplifyCurrentLesson() },
                onDismissSimplified = { vm.dismissSimplifiedExplanation() },
                onMoreExamples = { vm.loadMoreExamples() },
                onMoreExercises = { vm.loadMoreExercises() },
                onClearBanner = { vm.clearLessonBanner() },
                onSubmitExercise = { ex, ans -> vm.submitExerciseAnswer(ex, ans) },
                onSendChat = { msg -> vm.sendChatQuestion(msg) },
                onAiRead = { text, slow -> vm.readWithAi(text, slow) },
                onPracticeSpeaking = { sentence -> vm.openSpeakWithSentence(sentence) }
            )
        } else if (exploreSection != null) {
            when (exploreSection) {
                ExploreSection.NEWS -> OriginalNewsScreen(
                    appLanguage = appLanguage,
                    state = originalNewsState,
                    translationState = newsTranslationState,
                    aiReaderState = aiReaderState,
                    savedArticles = savedNews,
                    isOnline = isOnline,
                    onBack = { vm.closeExploreSection() },
                    onFetchFeed = { focus -> vm.fetchOriginalNews(focus) },
                    onSaveNewsItem = { item -> vm.saveOriginalNewsArticle(item) },
                    onDeleteSavedArticle = { id -> vm.deleteSavedExploreItem(id) },
                    onTranslate = { text -> vm.translateOriginalNews(text) },
                    onClearTranslation = { vm.clearNewsTranslation() },
                    onSpeakDevice = { text, slow -> vm.speakGerman(text, slow) },
                    onReadWithAi = { text, slow -> vm.readWithAi(text, slow) },
                    onStopAiReading = { vm.stopAiReading() },
                    onPracticeSpeaking = { sentence -> vm.openSpeakWithSentence(sentence) },
                    wordLookupState = wordLookupState,
                    savedGermanWords = savedGermanWords,
                    onLookupWord = { word, ctx -> vm.lookupWord(word, ctx) },
                    onDismissLookup = { vm.dismissWordLookup() },
                    onSaveLookedUpWord = { vocab, src -> vm.saveCustomWord(vocab, src, "NEWS") }
                )

                ExploreSection.READING,
                ExploreSection.CULTURE -> {
                    val savedForSection = if (exploreSection == ExploreSection.READING) savedReading else savedCulture
                    val bundledForSection = vm.bundledArticlesFor(exploreSection)
                    ExploreArticleScreen(
                        section = exploreSection,
                        selectedLevel = selectedLevel,
                        appLanguage = appLanguage,
                        state = exploreArticleState,
                        aiReaderState = aiReaderState,
                        isOnline = isOnline,
                        offlineArticles = savedForSection + bundledForSection,
                        onBack = { vm.closeExploreSection() },
                        onLoadArticle = { topic -> vm.loadExploreArticle(exploreSection, topic) },
                        onOpenSavedArticle = { article -> vm.openSavedArticle(article) },
                        onDeleteSavedArticle = { id -> vm.deleteSavedExploreItem(id) },
                        onReset = { vm.resetExploreArticle() },
                        onSpeakDevice = { text, slow -> vm.speakGerman(text, slow) },
                        onReadWithAi = { text, slow -> vm.readWithAi(text, slow) },
                        onStopAiReading = { vm.stopAiReading() },
                        onPracticeSpeaking = { sentence -> vm.openSpeakWithSentence(sentence) },
                        wordLookupState = wordLookupState,
                        savedGermanWords = savedGermanWords,
                        onLookupWord = { word, ctx -> vm.lookupWord(word, ctx) },
                        onDismissLookup = { vm.dismissWordLookup() },
                        onSaveLookedUpWord = { vocab, src -> vm.saveCustomWord(vocab, src, "ARTICLE") }
                    )
                }

                ExploreSection.QUIZ -> QuizGamesScreen(
                    selectedLevel = selectedLevel,
                    appLanguage = appLanguage,
                    state = quizGameState,
                    isOnline = isOnline,
                    onBack = { vm.closeExploreSection() },
                    onStartMode = { mode -> vm.loadQuizGame(mode, preferOffline = false) },
                    onPlayOffline = { mode -> vm.startOfflineQuizGame(mode) },
                    onResetToModes = { vm.resetQuizGame() },
                    onSpeakGerman = { text -> vm.speakGerman(text, false) },
                    onOpenFriendsChallenge = { vm.openExploreSection(ExploreSection.FRIENDS) }
                )

                ExploreSection.FRIENDS -> FriendsChallengeScreen(
                    selectedLevel = selectedLevel,
                    appLanguage = appLanguage,
                    onBack = { vm.closeExploreSection() },
                    onSpeakGerman = { text -> vm.speakGerman(text, false) }
                )

                ExploreSection.TOPICS -> TopicVocabScreen(
                    selectedLevel = selectedLevel,
                    appLanguage = appLanguage,
                    state = topicVocabState,
                    isOnline = isOnline,
                    savedDecks = savedTopics,
                    onBack = { vm.closeExploreSection() },
                    onLoadTopic = { prompt, label, forceAi -> vm.loadTopicVocabulary(prompt, label, forceAi) },
                    onOpenSavedDeck = { deck -> vm.openSavedTopicDeck(deck) },
                    onDeleteSavedDeck = { id -> vm.deleteSavedExploreItem(id) },
                    onResetToTopics = { vm.resetTopicVocabulary() },
                    onSpeakDevice = { text -> vm.speakGerman(text, false) },
                    onReadWithAi = { text -> vm.readWithAi(text, false) },
                    onPracticeSpeaking = { sentence -> vm.openSpeakWithSentence(sentence) }
                )
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = destination == dest
                            val icon = when (dest) {
                                AppDestination.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                AppDestination.LIBRARY -> if (selected) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories
                                AppDestination.EXPLORE -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
                                AppDestination.SPEAK -> if (selected) Icons.Rounded.Mic else Icons.Outlined.Mic
                                AppDestination.REVIEW -> if (selected) Icons.Rounded.Style else Icons.Outlined.Style
                                AppDestination.PROGRESS -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.setDestination(dest) },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                                icon = {
                                    if (dest == AppDestination.REVIEW && progressSnapshot.dueReviews > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                ) {
                                                    Text(progressSnapshot.dueReviews.toString())
                                                }
                                            }
                                        ) {
                                            Icon(icon, contentDescription = strings.navLabel(dest))
                                        }
                                    } else {
                                        Icon(icon, contentDescription = strings.navLabel(dest))
                                    }
                                },
                                label = {
                                    Text(
                                        text = strings.navLabel(dest),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 720.dp)) {
                        when (destination) {
                            AppDestination.HOME -> HomeScreen(
                                selectedLevel = selectedLevel,
                                topicInput = topicInput,
                                notesInput = notesInput,
                                generationState = generationState,
                                recentLessons = allLessons,
                                currentStreak = progressSnapshot.currentStreak,
                                dueReviews = progressSnapshot.dueReviews,
                                isOnline = isOnline,
                                isPlaceholderAiMode = vm.isPlaceholderAiMode,
                                themeMode = themeMode,
                                appLanguage = appLanguage,
                                onSelectLevel = { vm.selectLevel(it) },
                                onTopicChanged = { vm.updateTopicInput(it) },
                                onNotesChanged = { vm.updateNotesInput(it) },
                                onInsertTopicChar = { vm.insertGermanCharIntoTopic(it) },
                                onInsertNotesChar = { vm.insertGermanCharIntoNotes(it) },
                                onGenerateClick = { vm.generateLesson() },
                                onCancelGenerate = { vm.cancelLessonGeneration() },
                                onOpenLesson = { vm.openLesson(it) },
                                onOpenLibrary = { vm.setDestination(AppDestination.LIBRARY) },
                                onOpenReview = { vm.setDestination(AppDestination.REVIEW) },
                                onOpenExplore = { section -> vm.openExploreSection(section) },
                                onCycleTheme = { vm.cycleThemeMode() },
                                onSelectLanguage = { vm.setLanguage(it) },
                                onToggleLanguage = { vm.toggleLanguage() },
                                todayActionsCount = progressSnapshot.todayActionsCount,
                                dailyGoalTarget = dailyGoalTarget,
                                onOpenProgress = { vm.setDestination(AppDestination.PROGRESS) },
                                personalKeyMasked = personalKeyMasked,
                                aiUsageSnapshot = aiUsageSnapshot,
                                onOpenAiKeySettings = {
                                    vm.resetPersonalKeyFeedback()
                                    showPersonalKeySheet = true
                                }
                            )
                            AppDestination.LIBRARY -> LibraryScreen(
                                lessons = allLessons,
                                searchQuery = librarySearch,
                                levelFilter = libraryLevelFilter,
                                onSearchChange = { vm.updateLibrarySearch(it) },
                                onFilterChange = { vm.setLibraryLevelFilter(it) },
                                onOpenLesson = { vm.openLesson(it) },
                                onDeleteLesson = { vm.deleteLesson(it) }
                            )
                            AppDestination.EXPLORE -> ExploreScreen(
                                selectedLevel = selectedLevel,
                                appLanguage = appLanguage,
                                isOnline = isOnline,
                                savedOfflineCount = savedReading.size + savedCulture.size + savedNews.size + savedTopics.size,
                                onOpenSection = { section -> vm.openExploreSection(section) }
                            )
                            AppDestination.SPEAK -> SpeakScreen(
                                selectedLevel = selectedLevel,
                                targetSentence = speakingTarget,
                                isFreeMode = speakingFreeMode,
                                speakingState = speakingEvalState,
                                aiReaderState = aiReaderState,
                                isOnline = isOnline,
                                onTargetChanged = { vm.updateSpeakingTarget(it) },
                                onInsertChar = { vm.insertGermanCharIntoSpeakingTarget(it) },
                                onSetFreeMode = { vm.setSpeakingFreeMode(it) },
                                onSelectVoice = { vm.selectAiVoice(it) },
                                onReadWithAi = { text, slow -> vm.readWithAi(text, slow) },
                                onStopAiReading = { vm.stopAiReading() },
                                onClearAiError = { vm.clearAiReaderError() },
                                onSpeakDevice = { text, slow -> vm.speakGerman(text, slow) },
                                onStartRecording = { vm.startRecording() },
                                onStopAndAnalyze = { vm.stopAndAnalyzeRecording() },
                                onCancelRecording = { vm.cancelRecording() },
                                onClearResult = { vm.clearSpeakingResult() }
                            )
                            AppDestination.REVIEW -> ReviewScreen(
                                allCards = reviewCards,
                                onCheckAnswer = { card, ans, cb -> vm.checkReviewAnswer(card, ans, cb) },
                                onRateCard = { id, q -> vm.recordReviewRating(id, q) },
                                onOpenLesson = { vm.openLesson(it) },
                                onSpeak = { text, slow -> vm.speakGerman(text, slow) },
                                savedVocab = savedVocabCards,
                                starterVocab = vm.starterFlashcards(appLanguage),
                                onAiRead = { text, slow -> vm.readWithAi(text, slow) },
                                onOpenTopics = { vm.openExploreSection(ExploreSection.TOPICS) },
                                onRateFlashcard = { key, knewIt -> vm.rateFlashcard(key, knewIt) },
                                onAddCustomWord = { vocab -> vm.saveCustomWord(vocab) },
                                onDeleteCustomWord = { key -> vm.deleteCustomWord(key) }
                            )
                            AppDestination.PROGRESS -> ProgressScreen(
                                snapshot = progressSnapshot,
                                onOpenLesson = { vm.openLesson(it) },
                                onOpenReview = { vm.setDestination(AppDestination.REVIEW) },
                                dailyGoalTarget = dailyGoalTarget,
                                reminderEnabled = reminderEnabled,
                                reminderHour = reminderHour,
                                onSelectGoalTarget = { vm.setDailyGoalTarget(it) },
                                onSetReminder = { enabled, hour -> vm.setStudyReminder(enabled, hour) }
                            )
                        }
                    }
                }
            }
            if (showPersonalKeySheet) {
                PersonalGeminiKeySheet(
                    appLanguage = appLanguage,
                    maskedKey = personalKeyMasked,
                    preferredModel = personalKeyModel,
                    usageSnapshot = aiUsageSnapshot,
                    uiState = personalKeyUiState,
                    onValidateAndSave = { key -> vm.saveAndValidatePersonalKey(key) },
                    onClearKey = { vm.clearPersonalKey() },
                    onDismiss = {
                        showPersonalKeySheet = false
                        vm.resetPersonalKeyFeedback()
                    }
                )
            }
        }
        }
    }
}
