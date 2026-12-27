package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FirebaseGermanAiRepository
import com.example.data.ai.GermanAiRepository
import com.example.data.local.DeutschWerkDatabase
import com.example.data.local.ExerciseAttemptEntity
import com.example.data.local.LessonEntity
import com.example.data.local.ThemePreferences
import com.example.data.model.AiVoiceOption
import com.example.data.model.AppDestination
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChatMessageItem
import com.example.data.model.Exercise
import com.example.data.model.ExerciseEvaluation
import com.example.data.model.ExerciseType
import com.example.data.model.ExploreSection
import com.example.data.model.LessonContent
import com.example.data.model.LessonSummary
import com.example.data.model.ProgressSnapshot
import com.example.data.model.QuizGameMode
import com.example.data.model.QuizGameQuestion
import com.example.data.model.ReadingArticle
import com.example.data.model.ReviewCardItem
import com.example.data.model.SavedVocabCard
import com.example.data.model.SpeakingEvaluation
import com.example.data.model.ThemeMode
import com.example.data.model.TopicVocabDeck
import com.example.data.model.VocabItem
import com.example.data.model.defaultSpeakingSentencesFor
import com.example.data.news.GermanNewsFetcher
import com.example.data.news.OriginalNewsItem
import com.example.data.offline.OfflineExploreTopicsAndGames
import com.example.data.repo.ExploreOfflineRepository
import com.example.data.repo.SavedExploreArticle
import com.example.data.repo.SavedTopicDeck
import com.example.data.repo.StudyRepository
import com.example.ui.components.WordLookupUiState
import com.example.util.AiAudioPlayer
import com.example.util.GermanAudioRecorder
import com.example.util.GermanTtsHelper
import com.example.util.NetworkMonitor
import com.example.util.StudyReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GenerationState {
    data object Idle : GenerationState
    data class Loading(val status: String = "Preparing lesson…", val progress: Float = 0.1f) : GenerationState
    data class Error(val message: String) : GenerationState
}

data class LessonActionState(
    val isSimplifying: Boolean = false,
    val simplifiedExplanation: String? = null,
    val isLoadingExamples: Boolean = false,
    val isLoadingExercises: Boolean = false,
    val isEvaluatingId: String? = null,
    val isSendingChat: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null
)

sealed interface SpeakingEvalState {
    data object Idle : SpeakingEvalState
    data class Recording(val elapsedSeconds: Int = 0, val amplitude: Float = 0f) : SpeakingEvalState
    data object Analyzing : SpeakingEvalState
    data class Result(val evaluation: SpeakingEvaluation) : SpeakingEvalState
    data class Error(val message: String) : SpeakingEvalState
}

data class AiReaderState(
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val activeText: String? = null,
    val selectedVoice: AiVoiceOption = AiVoiceOption.KORE,
    val errorMessage: String? = null
)

sealed interface ExploreArticleState {
    data object Idle : ExploreArticleState
    data object Loading : ExploreArticleState
    data class Success(val article: ReadingArticle) : ExploreArticleState
    data class Error(val message: String) : ExploreArticleState
}

sealed interface QuizGameState {
    data object Idle : QuizGameState
    data class Loading(val mode: QuizGameMode) : QuizGameState
    data class Success(val mode: QuizGameMode, val questions: List<QuizGameQuestion>) : QuizGameState
    data class Error(val mode: QuizGameMode, val message: String) : QuizGameState
}

sealed interface TopicVocabState {
    data object Idle : TopicVocabState
    data class Loading(val topicLabel: String) : TopicVocabState
    data class Success(val deck: TopicVocabDeck) : TopicVocabState
    data class Error(val topicLabel: String, val message: String) : TopicVocabState
}

sealed interface OriginalNewsState {
    data object Idle : OriginalNewsState
    data object Loading : OriginalNewsState
    data class Success(val items: List<OriginalNewsItem>, val focusPrompt: String) : OriginalNewsState
    data class Error(val message: String, val focusPrompt: String) : OriginalNewsState
}

sealed interface NewsTranslationState {
    data object Idle : NewsTranslationState
    data object Loading : NewsTranslationState
    data class Success(val text: String) : NewsTranslationState
    data class Error(val message: String) : NewsTranslationState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DeutschWerkDatabase.getInstance(application)
    private val studyRepo = StudyRepository(db.dao())
    private val exploreOfflineRepo = ExploreOfflineRepository(db.dao())
    private val aiRepo: GermanAiRepository = FirebaseGermanAiRepository(application)
    private val prefs = ThemePreferences(application)
    val tts = GermanTtsHelper(application)
    private val audioRecorder = GermanAudioRecorder(application)
    private val aiAudioPlayer = AiAudioPlayer()

    val isPlaceholderAiMode: Boolean = aiRepo.isPlaceholderMode

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val appLanguage: StateFlow<AppLanguage> = prefs.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH)

    val dailyGoalTarget: StateFlow<Int> = prefs.dailyGoalTarget
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val reminderEnabled: StateFlow<Boolean> = prefs.reminderEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val reminderHour: StateFlow<Int> = prefs.reminderHour
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 19)

    private val _wordLookupState = MutableStateFlow<WordLookupUiState>(WordLookupUiState.Idle)
    val wordLookupState: StateFlow<WordLookupUiState> = _wordLookupState.asStateFlow()

    private var wordLookupJob: Job? = null

    private val _selectedLevel = MutableStateFlow(CefrLevel.A1)
    val selectedLevel: StateFlow<CefrLevel> = _selectedLevel.asStateFlow()

    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _activeLessonId = MutableStateFlow<Long?>(null)
    val activeLessonId: StateFlow<Long?> = _activeLessonId.asStateFlow()

    private val _topicInput = MutableStateFlow("")
    val topicInput: StateFlow<String> = _topicInput.asStateFlow()

    private val _notesInput = MutableStateFlow("")
    val notesInput: StateFlow<String> = _notesInput.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    private var generateJob: Job? = null

    private val _lessonActionState = MutableStateFlow(LessonActionState())
    val lessonActionState: StateFlow<LessonActionState> = _lessonActionState.asStateFlow()

    private val _isOnline = MutableStateFlow(NetworkMonitor.isOnline(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _librarySearch = MutableStateFlow("")
    val librarySearch: StateFlow<String> = _librarySearch.asStateFlow()

    private val _libraryLevelFilter = MutableStateFlow<CefrLevel?>(null)
    val libraryLevelFilter: StateFlow<CefrLevel?> = _libraryLevelFilter.asStateFlow()

    // Speaking Detector & AI Sentence Reader state
    private val _speakingTarget = MutableStateFlow(defaultSpeakingSentencesFor(CefrLevel.A1).first())
    val speakingTarget: StateFlow<String> = _speakingTarget.asStateFlow()

    private val _speakingFreeMode = MutableStateFlow(false)
    val speakingFreeMode: StateFlow<Boolean> = _speakingFreeMode.asStateFlow()

    private val _speakingEvalState = MutableStateFlow<SpeakingEvalState>(SpeakingEvalState.Idle)
    val speakingEvalState: StateFlow<SpeakingEvalState> = _speakingEvalState.asStateFlow()

    private val _aiReaderState = MutableStateFlow(AiReaderState())
    val aiReaderState: StateFlow<AiReaderState> = _aiReaderState.asStateFlow()

    private var recordingPollJob: Job? = null
    private var aiReadJob: Job? = null

    // Explore Studio state (Reading, General Culture, Today's News, Quiz Games, Topic Vocabulary)
    private val _activeExploreSection = MutableStateFlow<ExploreSection?>(null)
    val activeExploreSection: StateFlow<ExploreSection?> = _activeExploreSection.asStateFlow()

    private val _exploreArticleState = MutableStateFlow<ExploreArticleState>(ExploreArticleState.Idle)
    val exploreArticleState: StateFlow<ExploreArticleState> = _exploreArticleState.asStateFlow()

    private val _quizGameState = MutableStateFlow<QuizGameState>(QuizGameState.Idle)
    val quizGameState: StateFlow<QuizGameState> = _quizGameState.asStateFlow()

    private val _topicVocabState = MutableStateFlow<TopicVocabState>(TopicVocabState.Idle)
    val topicVocabState: StateFlow<TopicVocabState> = _topicVocabState.asStateFlow()

    private val _originalNewsState = MutableStateFlow<OriginalNewsState>(OriginalNewsState.Idle)
    val originalNewsState: StateFlow<OriginalNewsState> = _originalNewsState.asStateFlow()

    private val _newsTranslationState = MutableStateFlow<NewsTranslationState>(NewsTranslationState.Idle)
    val newsTranslationState: StateFlow<NewsTranslationState> = _newsTranslationState.asStateFlow()

    private var exploreArticleJob: Job? = null
    private var quizGameJob: Job? = null
    private var topicVocabJob: Job? = null
    private var originalNewsJob: Job? = null
    private var newsTranslateJob: Job? = null

    val savedReadingArticles: StateFlow<List<SavedExploreArticle>> =
        exploreOfflineRepo.observeSavedArticles(ExploreSection.READING)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCultureArticles: StateFlow<List<SavedExploreArticle>> =
        exploreOfflineRepo.observeSavedArticles(ExploreSection.CULTURE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedNewsArticles: StateFlow<List<SavedExploreArticle>> =
        exploreOfflineRepo.observeSavedArticles(ExploreSection.NEWS)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedTopicDecks: StateFlow<List<SavedTopicDeck>> =
        exploreOfflineRepo.observeSavedTopicDecks()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLessons: StateFlow<List<LessonSummary>> = studyRepo.allLessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviewCards: StateFlow<List<ReviewCardItem>> = studyRepo.allReviewCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedVocabCards: StateFlow<List<SavedVocabCard>> = studyRepo.allSavedVocab
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun starterFlashcards(language: AppLanguage): List<SavedVocabCard> {
        val level = _selectedLevel.value
        val school = OfflineExploreTopicsAndGames.topicDeckFor("school", level, language)
        val market = OfflineExploreTopicsAndGames.topicDeckFor("market", level, language)
        val result = mutableListOf<SavedVocabCard>()
        listOfNotNull(school, market).forEachIndexed { dIdx, deck ->
            deck.items.forEachIndexed { iIdx, item ->
                result.add(
                    SavedVocabCard(
                        id = "starter_${dIdx}_${iIdx}_${item.german}",
                        vocab = item,
                        sourceLabel = deck.topicTitle,
                        sourceType = "TOPIC",
                        level = deck.level
                    )
                )
            }
        }
        return result
    }

    val progressSnapshot: StateFlow<ProgressSnapshot> = studyRepo.progressSnapshot
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ProgressSnapshot(0, 0, 0, null, 0, 0, emptyList(), emptyList(), emptyList())
        )

    val activeLesson: StateFlow<Pair<LessonEntity, LessonContent>?> = _activeLessonId
        .flatMapLatest { id -> if (id != null) studyRepo.observeLesson(id) else flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeLessonAttempts: StateFlow<List<ExerciseAttemptEntity>> = _activeLessonId
        .flatMapLatest { id -> if (id != null) studyRepo.observeAttempts(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeLessonChat: StateFlow<List<ChatMessageItem>> = _activeLessonId
        .flatMapLatest { id -> if (id != null) studyRepo.observeChat(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            prefs.lastSelectedLevel.collect { level ->
                _selectedLevel.value = level
            }
        }
        viewModelScope.launch {
            aiAudioPlayer.isPlaying.collect { playing ->
                _aiReaderState.value = _aiReaderState.value.copy(
                    isPlaying = playing,
                    activeText = if (!playing && !_aiReaderState.value.isLoading) null else _aiReaderState.value.activeText
                )
            }
        }
    }

    fun refreshNetworkStatus() {
        _isOnline.value = NetworkMonitor.isOnline(getApplication())
    }

    fun setDestination(destination: AppDestination) {
        _currentDestination.value = destination
        _activeLessonId.value = null
        _activeExploreSection.value = null
        refreshNetworkStatus()
    }

    fun openExploreSection(section: ExploreSection) {
        _activeLessonId.value = null
        _activeExploreSection.value = section
        refreshNetworkStatus()
        if (section == ExploreSection.READING || section == ExploreSection.CULTURE) {
            _exploreArticleState.value = ExploreArticleState.Idle
        }
        if (section == ExploreSection.NEWS && _originalNewsState.value is OriginalNewsState.Idle) {
            fetchOriginalNews("Germany top news today")
        }
    }

    fun fetchOriginalNews(focusPrompt: String) {
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        originalNewsJob?.cancel()
        refreshNetworkStatus()
        if (!NetworkMonitor.isOnline(getApplication())) {
            _originalNewsState.value = OriginalNewsState.Error(
                message = if (isAr) "أنت غير متصل بالإنترنت. يمكنك قراءة الأخبار المحفوظة أدناه بدون إنترنت."
                else "You're offline. Saved original news articles remain readable below.",
                focusPrompt = focusPrompt
            )
            return
        }
        originalNewsJob = viewModelScope.launch {
            _originalNewsState.value = OriginalNewsState.Loading
            GermanNewsFetcher.fetchOriginalNews(focusPrompt, lang).fold(
                onSuccess = { items ->
                    _originalNewsState.value = OriginalNewsState.Success(items, focusPrompt)
                },
                onFailure = { e ->
                    _originalNewsState.value = OriginalNewsState.Error(
                        message = e.localizedMessage ?: if (isAr) "تعذّر جلب الأخبار الأصلية. حاول مجدداً."
                        else "Could not load original news. Please try again.",
                        focusPrompt = focusPrompt
                    )
                }
            )
        }
    }

    fun saveOriginalNewsArticle(item: OriginalNewsItem) {
        val lang = appLanguage.value
        viewModelScope.launch {
            exploreOfflineRepo.saveArticle(ExploreSection.NEWS, item.toReadingArticle(), lang)
        }
    }

    fun translateOriginalNews(germanText: String) {
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        newsTranslateJob?.cancel()
        refreshNetworkStatus()
        newsTranslateJob = viewModelScope.launch {
            _newsTranslationState.value = NewsTranslationState.Loading
            aiRepo.translateOriginalText(germanText, lang).fold(
                onSuccess = { translated ->
                    _newsTranslationState.value = NewsTranslationState.Success(translated)
                },
                onFailure = { e ->
                    _newsTranslationState.value = NewsTranslationState.Error(
                        e.localizedMessage ?: if (isAr) "تعذّرت الترجمة الآن."
                        else "Translation unavailable right now."
                    )
                }
            )
        }
    }

    fun clearNewsTranslation() {
        newsTranslateJob?.cancel()
        _newsTranslationState.value = NewsTranslationState.Idle
    }

    fun closeExploreSection() {
        _activeExploreSection.value = null
        dismissWordLookup()
        tts.stop()
        stopAiReading()
    }

    fun lookupWord(word: String, contextSentence: String) {
        val clean = word.trim().trim('-', '.', ',', '!', '?', ':', ';', '"', '„', '“')
        if (clean.length < 2) return
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        wordLookupJob?.cancel()

        // Instant zero-quota hit against already saved offline vocabulary!
        val lower = clean.lowercase()
        val offlineMatch = savedVocabCards.value.firstOrNull {
            it.vocab.german.trim().lowercase() == lower
        }?.vocab
        if (offlineMatch != null) {
            _wordLookupState.value = WordLookupUiState.Success(
                tappedWord = clean,
                vocab = offlineMatch,
                isFromOfflineCache = true
            )
            return
        }

        refreshNetworkStatus()
        if (!NetworkMonitor.isOnline(getApplication())) {
            _wordLookupState.value = WordLookupUiState.Error(
                word = clean,
                message = if (isAr) "أنت غير متصل بالإنترنت. الكلمة غير محفوظة محلياً بعد."
                else "You're offline. This word isn't saved locally yet."
            )
            return
        }

        wordLookupJob = viewModelScope.launch {
            _wordLookupState.value = WordLookupUiState.Loading(clean, contextSentence)
            aiRepo.lookupGermanWord(clean, contextSentence, lang).fold(
                onSuccess = { vocab ->
                    _wordLookupState.value = WordLookupUiState.Success(
                        tappedWord = clean,
                        vocab = vocab,
                        isFromOfflineCache = false
                    )
                },
                onFailure = { e ->
                    _wordLookupState.value = WordLookupUiState.Error(
                        word = clean,
                        message = e.localizedMessage ?: if (isAr) "تعذّر البحث عن المعنى."
                        else "Could not look up word."
                    )
                }
            )
        }
    }

    fun dismissWordLookup() {
        wordLookupJob?.cancel()
        _wordLookupState.value = WordLookupUiState.Idle
    }

    fun saveCustomWord(item: VocabItem, sourceLabel: String = "Custom", sourceType: String = "CUSTOM") {
        viewModelScope.launch {
            studyRepo.saveCustomVocab(item, sourceLabel, sourceType, _selectedLevel.value)
        }
    }

    fun deleteCustomWord(wordKey: String) {
        viewModelScope.launch {
            studyRepo.deleteCustomVocab(wordKey)
        }
    }

    fun rateFlashcard(wordKey: String, knewIt: Boolean) {
        viewModelScope.launch {
            studyRepo.recordFlashcardOutcome(wordKey, knewIt)
        }
    }

    fun setDailyGoalTarget(target: Int) {
        viewModelScope.launch {
            prefs.setDailyGoalTarget(target)
        }
    }

    fun setStudyReminder(enabled: Boolean, hour: Int) {
        val ctx = getApplication<Application>()
        val isAr = appLanguage.value == AppLanguage.ARABIC
        viewModelScope.launch {
            prefs.setReminder(enabled, hour, 0)
            if (enabled) {
                StudyReminderScheduler.scheduleDaily(ctx, hour, 0, isAr)
            } else {
                StudyReminderScheduler.cancel(ctx)
            }
        }
    }

    fun openSavedArticle(article: ReadingArticle) {
        exploreArticleJob?.cancel()
        _exploreArticleState.value = ExploreArticleState.Success(article)
    }

    fun bundledArticlesFor(section: ExploreSection): List<SavedExploreArticle> =
        exploreOfflineRepo.bundledArticles(section, appLanguage.value)

    fun deleteSavedExploreItem(id: Long) {
        viewModelScope.launch { exploreOfflineRepo.deleteSavedItem(id) }
    }

    fun loadExploreArticle(section: ExploreSection, customTopic: String) {
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        exploreArticleJob?.cancel()
        refreshNetworkStatus()
        if (!NetworkMonitor.isOnline(getApplication()) && section != ExploreSection.NEWS) {
            val bundled = exploreOfflineRepo.bundledArticles(section, lang)
            val fallback = bundled.firstOrNull { it.article.level == _selectedLevel.value } ?: bundled.firstOrNull()
            if (fallback != null) {
                _exploreArticleState.value = ExploreArticleState.Success(fallback.article)
                return
            }
        }
        exploreArticleJob = viewModelScope.launch {
            _exploreArticleState.value = ExploreArticleState.Loading
            aiRepo.generateReadingArticle(
                section = section,
                level = _selectedLevel.value,
                customTopic = customTopic.trim(),
                appLanguage = lang
            ).fold(
                onSuccess = { article ->
                    exploreOfflineRepo.saveArticle(section, article, lang)
                    _exploreArticleState.value = ExploreArticleState.Success(article)
                },
                onFailure = { e ->
                    _exploreArticleState.value = ExploreArticleState.Error(
                        e.localizedMessage ?: if (isAr) "تعذّر إنشاء المحتوى. يرجى المحاولة مجدداً."
                        else "Could not load content. Please try again."
                    )
                }
            )
        }
    }

    fun resetExploreArticle() {
        exploreArticleJob?.cancel()
        _exploreArticleState.value = ExploreArticleState.Idle
        tts.stop()
        stopAiReading()
    }

    fun startOfflineQuizGame(mode: QuizGameMode) {
        quizGameJob?.cancel()
        val lang = appLanguage.value
        quizGameJob = viewModelScope.launch {
            val offlineQuestions = exploreOfflineRepo.loadOfflineQuizRound(mode, lang)
            _quizGameState.value = QuizGameState.Success(mode, offlineQuestions)
        }
    }

    fun loadQuizGame(mode: QuizGameMode, preferOffline: Boolean = false) {
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        quizGameJob?.cancel()
        refreshNetworkStatus()
        if (preferOffline || !NetworkMonitor.isOnline(getApplication())) {
            startOfflineQuizGame(mode)
            return
        }
        quizGameJob = viewModelScope.launch {
            _quizGameState.value = QuizGameState.Loading(mode)
            aiRepo.generateQuizGame(
                mode = mode,
                level = _selectedLevel.value,
                appLanguage = lang
            ).fold(
                onSuccess = { questions ->
                    exploreOfflineRepo.saveQuizRound(mode, _selectedLevel.value, lang, questions)
                    _quizGameState.value = QuizGameState.Success(mode, questions)
                },
                onFailure = {
                    // Gracefully fall back to offline quiz bank so games are always playable
                    val offlineQuestions = exploreOfflineRepo.loadOfflineQuizRound(mode, lang)
                    if (offlineQuestions.isNotEmpty()) {
                        _quizGameState.value = QuizGameState.Success(mode, offlineQuestions)
                    } else {
                        _quizGameState.value = QuizGameState.Error(
                            mode = mode,
                            message = if (isAr) "تعذّر إنشاء اللعبة. يرجى المحاولة مجدداً."
                            else "Could not generate quiz. Please try again."
                        )
                    }
                }
            )
        }
    }

    fun resetQuizGame() {
        quizGameJob?.cancel()
        _quizGameState.value = QuizGameState.Idle
    }

    fun openSavedTopicDeck(deck: TopicVocabDeck) {
        topicVocabJob?.cancel()
        _topicVocabState.value = TopicVocabState.Success(deck)
    }

    fun loadTopicVocabulary(topic: String, displayLabel: String = topic, forceAi: Boolean = false) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        topicVocabJob?.cancel()
        refreshNetworkStatus()
        topicVocabJob = viewModelScope.launch {
            val online = NetworkMonitor.isOnline(getApplication())
            if (!forceAi) {
                val offlineDeck = exploreOfflineRepo.loadOfflineTopicDeck(clean, _selectedLevel.value, lang)
                if (offlineDeck != null) {
                    _topicVocabState.value = TopicVocabState.Success(offlineDeck)
                    return@launch
                }
            }
            if (!online) {
                val offlineDeck = exploreOfflineRepo.loadOfflineTopicDeck(clean, _selectedLevel.value, lang)
                if (offlineDeck != null) {
                    _topicVocabState.value = TopicVocabState.Success(offlineDeck)
                } else {
                    _topicVocabState.value = TopicVocabState.Error(
                        topicLabel = displayLabel,
                        message = if (isAr) "أنت غير متصل بالإنترنت. اختر أحد المواضيع الجاهزة أعلاه للتعلّم بدون إنترنت."
                        else "You're offline. Pick any built-in topic above or open a saved deck to study offline."
                    )
                }
                return@launch
            }
            _topicVocabState.value = TopicVocabState.Loading(displayLabel)
            aiRepo.generateTopicVocabulary(
                topic = clean,
                level = _selectedLevel.value,
                appLanguage = lang
            ).fold(
                onSuccess = { deck ->
                    exploreOfflineRepo.saveTopicDeck(clean, deck, lang)
                    _topicVocabState.value = TopicVocabState.Success(deck)
                },
                onFailure = { e ->
                    val offlineDeck = exploreOfflineRepo.loadOfflineTopicDeck(clean, _selectedLevel.value, lang)
                    if (offlineDeck != null) {
                        _topicVocabState.value = TopicVocabState.Success(offlineDeck)
                    } else {
                        _topicVocabState.value = TopicVocabState.Error(
                            topicLabel = displayLabel,
                            message = e.localizedMessage ?: if (isAr) "تعذّر إنشاء المفردات. يرجى المحاولة مجدداً."
                            else "Could not generate vocabulary. Please try again."
                        )
                    }
                }
            )
        }
    }

    fun resetTopicVocabulary() {
        topicVocabJob?.cancel()
        _topicVocabState.value = TopicVocabState.Idle
        tts.stop()
        stopAiReading()
    }

    fun openLesson(lessonId: Long) {
        _lessonActionState.value = LessonActionState()
        _activeExploreSection.value = null
        _activeLessonId.value = lessonId
    }

    fun closeLesson() {
        _activeLessonId.value = null
        _lessonActionState.value = LessonActionState()
        tts.stop()
    }

    fun selectLevel(level: CefrLevel) {
        _selectedLevel.value = level
        viewModelScope.launch { prefs.setLastSelectedLevel(level) }
    }

    fun updateTopicInput(value: String) {
        _topicInput.value = value
        if (_generationState.value is GenerationState.Error) {
            _generationState.value = GenerationState.Idle
        }
    }

    fun updateNotesInput(value: String) {
        _notesInput.value = value
    }

    fun insertGermanCharIntoTopic(char: String) {
        _topicInput.value += char
    }

    fun insertGermanCharIntoNotes(char: String) {
        _notesInput.value += char
    }

    fun updateLibrarySearch(query: String) {
        _librarySearch.value = query
    }

    fun setLibraryLevelFilter(level: CefrLevel?) {
        _libraryLevelFilter.value = level
    }

    fun cycleThemeMode() {
        viewModelScope.launch {
            val next = when (themeMode.value) {
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.SYSTEM
            }
            prefs.setThemeMode(next)
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (appLanguage.value == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
            prefs.setAppLanguage(next)
        }
    }

    fun generateLesson() {
        val topic = _topicInput.value.trim()
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        if (topic.isEmpty()) {
            _generationState.value = GenerationState.Error(
                if (isAr) "يرجى كتابة الموضوع الذي درسته (مثلاً: حروف الجر Dativ)."
                else "Please enter what you studied (e.g., Dativ prepositions)."
            )
            return
        }
        generateJob?.cancel()
        refreshNetworkStatus()
        generateJob = viewModelScope.launch {
            _generationState.value = GenerationState.Loading(
                if (isAr) "جاري الاتصال بـ Gemini…" else "Connecting to Gemini…",
                0.08f
            )
            val result = aiRepo.generateLesson(
                level = _selectedLevel.value,
                topic = topic,
                notes = _notesInput.value.trim(),
                appLanguage = lang,
                onProgress = { status, progress ->
                    _generationState.value = GenerationState.Loading(status, progress)
                }
            )
            result.fold(
                onSuccess = { lesson ->
                    val savedId = studyRepo.saveNewLesson(topic, _notesInput.value, lesson)
                    _generationState.value = GenerationState.Idle
                    _topicInput.value = ""
                    _notesInput.value = ""
                    openLesson(savedId)
                },
                onFailure = { error ->
                    _generationState.value = GenerationState.Error(
                        error.localizedMessage ?: if (isAr) "تعذّر إنشاء الدرس. يرجى المحاولة مجدداً."
                        else "Could not generate lesson. Please try again."
                    )
                }
            )
        }
    }

    fun cancelLessonGeneration() {
        generateJob?.cancel()
        generateJob = null
        _generationState.value = GenerationState.Idle
    }

    fun deleteLesson(lessonId: Long) {
        viewModelScope.launch {
            studyRepo.deleteLesson(lessonId)
            if (_activeLessonId.value == lessonId) {
                closeLesson()
            }
        }
    }

    fun simplifyCurrentLesson() {
        val content = activeLesson.value?.second ?: return
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        viewModelScope.launch {
            _lessonActionState.value = _lessonActionState.value.copy(
                isSimplifying = true,
                errorMessage = null
            )
            aiRepo.simplifyExplanation(content, appLanguage = lang).fold(
                onSuccess = { text ->
                    _lessonActionState.value = _lessonActionState.value.copy(
                        isSimplifying = false,
                        simplifiedExplanation = text
                    )
                },
                onFailure = { e ->
                    _lessonActionState.value = _lessonActionState.value.copy(
                        isSimplifying = false,
                        errorMessage = e.localizedMessage ?: if (isAr) "تعذّر تبسيط الشرح." else "Could not simplify explanation."
                    )
                }
            )
        }
    }

    fun dismissSimplifiedExplanation() {
        _lessonActionState.value = _lessonActionState.value.copy(simplifiedExplanation = null)
    }

    fun loadMoreExamples() {
        val (entity, content) = activeLesson.value ?: return
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        viewModelScope.launch {
            _lessonActionState.value = _lessonActionState.value.copy(
                isLoadingExamples = true,
                bannerMessage = null,
                errorMessage = null
            )
            aiRepo.generateMoreExamples(content, content.examples.size, appLanguage = lang).fold(
                onSuccess = { extras ->
                    val updated = content.copy(examples = content.examples + extras)
                    studyRepo.updateLessonContent(entity.id, updated)
                    _lessonActionState.value = _lessonActionState.value.copy(
                        isLoadingExamples = false,
                        bannerMessage = if (isAr) "تمت إضافة ${extras.size} أمثلة جديدة (محفوظة دون إنترنت)."
                        else "Added ${extras.size} more examples (saved offline)."
                    )
                },
                onFailure = { e ->
                    _lessonActionState.value = _lessonActionState.value.copy(
                        isLoadingExamples = false,
                        errorMessage = e.localizedMessage ?: if (isAr) "تعذّر تحميل أمثلة إضافية." else "Could not load more examples."
                    )
                }
            )
        }
    }

    fun loadMoreExercises() {
        val (entity, content) = activeLesson.value ?: return
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        viewModelScope.launch {
            _lessonActionState.value = _lessonActionState.value.copy(
                isLoadingExercises = true,
                bannerMessage = null,
                errorMessage = null
            )
            aiRepo.generateMoreExercises(content, content.exercises.size, appLanguage = lang).fold(
                onSuccess = { extras ->
                    val updated = content.copy(exercises = content.exercises + extras)
                    studyRepo.updateLessonContent(entity.id, updated)
                    _lessonActionState.value = _lessonActionState.value.copy(
                        isLoadingExercises = false,
                        bannerMessage = if (isAr) "تمت إضافة ${extras.size} تمارين جديدة (محفوظة دون إنترنت)."
                        else "Added ${extras.size} more exercises (saved offline)."
                    )
                },
                onFailure = { e ->
                    _lessonActionState.value = _lessonActionState.value.copy(
                        isLoadingExercises = false,
                        errorMessage = e.localizedMessage ?: if (isAr) "تعذّر تحميل تمارين إضافية." else "Could not load more exercises."
                    )
                }
            )
        }
    }

    fun clearLessonBanner() {
        _lessonActionState.value = _lessonActionState.value.copy(
            bannerMessage = null,
            errorMessage = null
        )
    }

    fun submitExerciseAnswer(exercise: Exercise, userAnswer: String) {
        val (entity, content) = activeLesson.value ?: return
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        viewModelScope.launch {
            _lessonActionState.value = _lessonActionState.value.copy(
                isEvaluatingId = exercise.id,
                errorMessage = null
            )
            val evaluation = when (exercise.type) {
                ExerciseType.MULTIPLE_CHOICE,
                ExerciseType.WORD_ORDER -> {
                    val isCorrect = normalizeSimple(userAnswer) == normalizeSimple(exercise.correctAnswer)
                    ExerciseEvaluation(
                        isCorrect = isCorrect,
                        feedbackEn = if (isCorrect) {
                            if (isAr) "صحيح! ${exercise.explanationEn}" else "Correct! ${exercise.explanationEn}"
                        } else {
                            if (isAr) "ليس تماماً. ${exercise.explanationEn}" else "Not quite. ${exercise.explanationEn}"
                        },
                        feedbackDe = exercise.explanationDe,
                        suggestedVersion = exercise.correctAnswer,
                        isSampleEvaluation = false
                    )
                }
                ExerciseType.FILL_IN_BLANK -> {
                    val accepted = (listOf(exercise.correctAnswer) + exercise.acceptedAnswers)
                        .map { normalizeSimple(it) }
                    val isCorrect = normalizeSimple(userAnswer) in accepted
                    ExerciseEvaluation(
                        isCorrect = isCorrect,
                        feedbackEn = if (isCorrect) {
                            if (isAr) "ممتاز! ${exercise.explanationEn}" else "Spot on! ${exercise.explanationEn}"
                        } else {
                            if (isAr) "قريب جداً! الإجابة المتوقعة \"${exercise.correctAnswer}\". ${exercise.explanationEn}"
                            else "Almost! Expected \"${exercise.correctAnswer}\". ${exercise.explanationEn}"
                        },
                        feedbackDe = exercise.explanationDe,
                        suggestedVersion = exercise.correctAnswer,
                        isSampleEvaluation = false
                    )
                }
                ExerciseType.TRANSLATION,
                ExerciseType.SHORT_WRITING -> {
                    aiRepo.evaluateOpenAnswer(content.level, exercise, userAnswer, appLanguage = lang).getOrElse {
                        ExerciseEvaluation(
                            isCorrect = false,
                            feedbackEn = if (isAr) "خطأ في التقييم: ${it.localizedMessage ?: "حاول مرة أخرى."}"
                            else "Evaluation error: ${it.localizedMessage ?: "Try again."}",
                            feedbackDe = null,
                            suggestedVersion = exercise.correctAnswer,
                            isSampleEvaluation = true
                        )
                    }
                }
            }
            studyRepo.recordExerciseResult(entity.id, exercise, userAnswer, evaluation)
            _lessonActionState.value = _lessonActionState.value.copy(isEvaluatingId = null)
        }
    }

    fun sendChatQuestion(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val (entity, content) = activeLesson.value ?: return
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        viewModelScope.launch {
            _lessonActionState.value = _lessonActionState.value.copy(isSendingChat = true)
            studyRepo.addChatMessage(entity.id, isUser = true, content = trimmed, isSample = false)
            val reply = aiRepo.sendFollowUpMessage(content, activeLessonChat.value, trimmed, appLanguage = lang)
            reply.fold(
                onSuccess = { answer ->
                    studyRepo.addChatMessage(entity.id, isUser = false, content = answer, isSample = aiRepo.isPlaceholderMode)
                },
                onFailure = { e ->
                    studyRepo.addChatMessage(
                        entity.id,
                        isUser = false,
                        content = if (isAr) "تعذّر الرد: ${e.localizedMessage ?: "يرجى المحاولة مجدداً."}"
                        else "Could not respond: ${e.localizedMessage ?: "Please try again."}",
                        isSample = true
                    )
                }
            )
            _lessonActionState.value = _lessonActionState.value.copy(isSendingChat = false)
        }
    }

    fun checkReviewAnswer(
        card: ReviewCardItem,
        userAnswer: String,
        onResult: (ExerciseEvaluation) -> Unit
    ) {
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        viewModelScope.launch {
            val eval = if (card.exercise.type == ExerciseType.TRANSLATION || card.exercise.type == ExerciseType.SHORT_WRITING) {
                aiRepo.evaluateOpenAnswer(card.level, card.exercise, userAnswer, appLanguage = lang).getOrElse {
                    ExerciseEvaluation(
                        false,
                        if (isAr) "تعذّر التحقق من الإجابة." else "Could not check answer.",
                        null,
                        card.exercise.correctAnswer,
                        isSampleEvaluation = true
                    )
                }
            } else {
                val accepted = (listOf(card.exercise.correctAnswer) + card.exercise.acceptedAnswers)
                    .map { normalizeSimple(it) }
                val ok = normalizeSimple(userAnswer) in accepted
                ExerciseEvaluation(
                    isCorrect = ok,
                    feedbackEn = if (ok) {
                        if (isAr) "صحيح! ${card.exercise.explanationEn}" else "Correct! ${card.exercise.explanationEn}"
                    } else {
                        if (isAr) "ليس تماماً. ${card.exercise.explanationEn}" else "Not quite. ${card.exercise.explanationEn}"
                    },
                    feedbackDe = card.exercise.explanationDe,
                    suggestedVersion = card.exercise.correctAnswer,
                    isSampleEvaluation = false
                )
            }
            onResult(eval)
        }
    }

    fun recordReviewRating(cardId: Long, quality: Int) {
        viewModelScope.launch {
            studyRepo.submitReviewOutcome(cardId, quality, reviewCards.value)
        }
    }

    fun speakGerman(text: String, slow: Boolean = false) {
        stopAiReading()
        tts.speak(text, slow)
    }

    fun openSpeakWithSentence(sentence: String) {
        _speakingTarget.value = sentence
        _speakingFreeMode.value = false
        _speakingEvalState.value = SpeakingEvalState.Idle
        _activeLessonId.value = null
        _activeExploreSection.value = null
        _currentDestination.value = AppDestination.SPEAK
        refreshNetworkStatus()
    }

    fun updateSpeakingTarget(sentence: String) {
        _speakingTarget.value = sentence
        if (_speakingEvalState.value is SpeakingEvalState.Error) {
            _speakingEvalState.value = SpeakingEvalState.Idle
        }
    }

    fun insertGermanCharIntoSpeakingTarget(char: String) {
        _speakingTarget.value += char
    }

    fun setSpeakingFreeMode(freeMode: Boolean) {
        _speakingFreeMode.value = freeMode
        _speakingEvalState.value = SpeakingEvalState.Idle
    }

    fun selectAiVoice(voice: AiVoiceOption) {
        _aiReaderState.value = _aiReaderState.value.copy(selectedVoice = voice)
    }

    fun clearAiReaderError() {
        _aiReaderState.value = _aiReaderState.value.copy(errorMessage = null)
    }

    fun readWithAi(text: String, slow: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        tts.stop()
        aiReadJob?.cancel()
        aiAudioPlayer.stop()
        refreshNetworkStatus()
        val voice = _aiReaderState.value.selectedVoice
        val lang = appLanguage.value
        aiReadJob = viewModelScope.launch {
            _aiReaderState.value = _aiReaderState.value.copy(
                isLoading = true,
                isPlaying = false,
                activeText = clean,
                errorMessage = null
            )
            val result = aiRepo.readSentenceWithAi(
                text = clean,
                voiceName = voice.voiceName,
                slow = slow,
                appLanguage = lang
            )
            result.fold(
                onSuccess = { audio ->
                    _aiReaderState.value = _aiReaderState.value.copy(
                        isLoading = false,
                        activeText = clean,
                        errorMessage = null
                    )
                    try {
                        aiAudioPlayer.play(audio.bytes, audio.mimeType)
                    } catch (e: Exception) {
                        _aiReaderState.value = _aiReaderState.value.copy(
                            isLoading = false,
                            isPlaying = false,
                            activeText = null,
                            errorMessage = e.localizedMessage ?: "Audio playback failed."
                        )
                    }
                },
                onFailure = { e ->
                    _aiReaderState.value = _aiReaderState.value.copy(
                        isLoading = false,
                        isPlaying = false,
                        activeText = null,
                        errorMessage = e.localizedMessage ?: if (lang == AppLanguage.ARABIC) {
                            "تعذّر تشغيل صوت الذكاء الاصطناعي."
                        } else {
                            "Could not generate AI voice."
                        }
                    )
                }
            )
        }
    }

    fun stopAiReading() {
        aiReadJob?.cancel()
        aiReadJob = null
        aiAudioPlayer.stop()
        _aiReaderState.value = _aiReaderState.value.copy(
            isLoading = false,
            isPlaying = false,
            activeText = null
        )
    }

    fun startRecording() {
        stopAiReading()
        tts.stop()
        val isAr = appLanguage.value == AppLanguage.ARABIC
        val started = audioRecorder.startRecording()
        started.fold(
            onSuccess = {
                _speakingEvalState.value = SpeakingEvalState.Recording(elapsedSeconds = 0, amplitude = 0f)
                recordingPollJob?.cancel()
                recordingPollJob = viewModelScope.launch {
                    val startMs = System.currentTimeMillis()
                    while (audioRecorder.isRecording) {
                        val elapsed = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                        val amp = audioRecorder.getNormalizedAmplitude()
                        _speakingEvalState.value = SpeakingEvalState.Recording(elapsed, amp)
                        if (elapsed >= 40) {
                            stopAndAnalyzeRecording()
                            break
                        }
                        delay(120L)
                    }
                }
            },
            onFailure = { e ->
                _speakingEvalState.value = SpeakingEvalState.Error(
                    e.localizedMessage ?: if (isAr) "تعذّر تشغيل الميكروفون." else "Could not start microphone."
                )
            }
        )
    }

    fun cancelRecording() {
        recordingPollJob?.cancel()
        recordingPollJob = null
        audioRecorder.stopAndDiscard()
        _speakingEvalState.value = SpeakingEvalState.Idle
    }

    fun stopAndAnalyzeRecording() {
        recordingPollJob?.cancel()
        recordingPollJob = null
        val lang = appLanguage.value
        val isAr = lang == AppLanguage.ARABIC
        val stopped = audioRecorder.stopAndReadBytes()
        stopped.fold(
            onSuccess = { (bytes, mime) ->
                _speakingEvalState.value = SpeakingEvalState.Analyzing
                viewModelScope.launch {
                    val target = if (_speakingFreeMode.value) null else _speakingTarget.value.trim().ifBlank { null }
                    val result = aiRepo.analyzeSpeaking(
                        audioBytes = bytes,
                        mimeType = mime,
                        targetSentence = target,
                        level = _selectedLevel.value,
                        appLanguage = lang
                    )
                    result.fold(
                        onSuccess = { eval ->
                            _speakingEvalState.value = SpeakingEvalState.Result(eval)
                            studyRepo.recordPronunciationAttempt(
                                sentence = target ?: eval.transcript,
                                level = _selectedLevel.value,
                                evaluation = eval
                            )
                        },
                        onFailure = { e ->
                            _speakingEvalState.value = SpeakingEvalState.Error(
                                e.localizedMessage ?: if (isAr) "تعذّر تحليل التسجيل." else "Could not analyze speech."
                            )
                        }
                    )
                }
            },
            onFailure = { e ->
                _speakingEvalState.value = SpeakingEvalState.Error(
                    e.localizedMessage ?: if (isAr) "التسجيل قصير جداً. حاول مجدداً." else "Recording was too short. Please try again."
                )
            }
        )
    }

    fun clearSpeakingResult() {
        _speakingEvalState.value = SpeakingEvalState.Idle
    }

    private fun normalizeSimple(input: String): String =
        input.trim()
            .lowercase()
            .replace(Regex("[.,!?;:\"'„“]+"), "")
            .replace(Regex("\\s+"), " ")

    override fun onCleared() {
        super.onCleared()
        recordingPollJob?.cancel()
        audioRecorder.stopAndDiscard()
        aiReadJob?.cancel()
        aiAudioPlayer.stop()
        tts.shutdown()
    }
}
