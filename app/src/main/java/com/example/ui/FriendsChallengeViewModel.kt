package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChallengeMode
import com.example.data.model.ChallengeRoom
import com.example.data.model.ChallengeStatus
import com.example.data.model.ChallengeUiState
import com.example.data.model.PlayerProfile
import com.example.data.model.sanitizeRoomCode
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.repository.ChallengeRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FriendsChallengeViewModel(
    private val repository: ChallengeRepository,
    val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _selectedRoomCode = MutableStateFlow<String?>(null)
    val selectedRoomCode: StateFlow<String?> = _selectedRoomCode.asStateFlow()

    private val _actionLoading = MutableStateFlow(false)
    val actionLoading: StateFlow<Boolean> = _actionLoading.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionNotice = MutableStateFlow<String?>(null)
    val actionNotice: StateFlow<String?> = _actionNotice.asStateFlow()

    private val _isPlayingActiveRoom = MutableStateFlow(false)
    val isPlayingActiveRoom: StateFlow<Boolean> = _isPlayingActiveRoom.asStateFlow()

    private val recordedCompletedRooms = mutableSetOf<String>()

    val profileState: StateFlow<ChallengeUiState<PlayerProfile?>> =
        repository.observePlayerProfile(currentUserId)
            .map<PlayerProfile?, ChallengeUiState<PlayerProfile?>> { ChallengeUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing player profile", rootError)
                emit(ChallengeUiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = ChallengeUiState.Loading
            )

    val myRoomsState: StateFlow<ChallengeUiState<List<ChallengeRoom>>> =
        repository.observeMyRooms(currentUserId)
            .map<List<ChallengeRoom>, ChallengeUiState<List<ChallengeRoom>>> { ChallengeUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing challenge rooms", rootError)
                emit(ChallengeUiState.Error(rootError.message ?: "Failed to load challenges"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = ChallengeUiState.Loading
            )

    val activeRoomState: StateFlow<ChallengeUiState<ChallengeRoom?>> =
        _selectedRoomCode.flatMapLatest { code ->
            if (code.isNullOrBlank()) {
                flowOf<ChallengeUiState<ChallengeRoom?>>(ChallengeUiState.Success(null))
            } else {
                repository.observeRoom(code, currentUserId)
                    .map<ChallengeRoom?, ChallengeUiState<ChallengeRoom?>> { ChallengeUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing room $code", rootError)
                        emit(ChallengeUiState.Error(rootError.message ?: "Failed to load room"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = ChallengeUiState.Success(null)
        )

    private val fallbackName = initialDisplayName.trim().ifBlank { "Player" }.take(60)

    init {
        viewModelScope.launch {
            repository.ensurePlayerProfile(currentUserId, fallbackName)
        }
    }

    fun currentDisplayName(): String {
        val loaded = (profileState.value as? ChallengeUiState.Success)?.data?.displayName
        return loaded?.takeIf { it.isNotBlank() } ?: fallbackName
    }

    fun clearMessages() {
        _actionError.value = null
        _actionNotice.value = null
    }

    fun openRoom(roomCode: String) {
        _actionError.value = null
        _isPlayingActiveRoom.value = false
        _selectedRoomCode.value = sanitizeRoomCode(roomCode)
    }

    fun leaveRoomView() {
        _isPlayingActiveRoom.value = false
        _selectedRoomCode.value = null
        _actionError.value = null
    }

    fun startPlayingInRoom() {
        _isPlayingActiveRoom.value = true
    }

    fun stopPlayingInRoom() {
        _isPlayingActiveRoom.value = false
    }

    fun updateNickname(name: String, language: AppLanguage) {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) {
            _actionError.value = when (language) {
                AppLanguage.ARABIC -> "اكتب اسماً مستعاراً أولاً."
                AppLanguage.FRENCH -> "Veuillez saisir un pseudo."
                AppLanguage.ENGLISH -> "Please enter a nickname."
            }
            return
        }
        viewModelScope.launch {
            _actionLoading.value = true
            _actionError.value = null
            repository.updateDisplayName(currentUserId, clean)
                .onSuccess {
                    _actionNotice.value = when (language) {
                        AppLanguage.ARABIC -> "تم تحديث الاسم."
                        AppLanguage.FRENCH -> "Pseudo mis à jour."
                        AppLanguage.ENGLISH -> "Nickname updated."
                    }
                }
                .onFailure { e ->
                    _actionError.value = friendlyFirestoreMessage(e, language)
                }
            _actionLoading.value = false
        }
    }

    fun createChallenge(
        title: String,
        mode: ChallengeMode,
        level: CefrLevel,
        language: AppLanguage,
        questionCount: Int
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            _actionError.value = null
            repository.createRoom(
                title = title,
                hostName = currentDisplayName(),
                mode = mode,
                level = level,
                language = language,
                questionCount = questionCount
            ).onSuccess { code ->
                _isPlayingActiveRoom.value = false
                _selectedRoomCode.value = code
                _actionNotice.value = when (language) {
                    AppLanguage.ARABIC -> "تم إنشاء الغرفة: $code"
                    AppLanguage.FRENCH -> "Salon créé : $code"
                    AppLanguage.ENGLISH -> "Room created: $code"
                }
            }.onFailure { e ->
                _actionError.value = friendlyFirestoreMessage(e, language)
            }
            _actionLoading.value = false
        }
    }

    fun joinChallenge(rawCode: String, language: AppLanguage) {
        val code = sanitizeRoomCode(rawCode)
        if (code.length != 6) {
            _actionError.value = when (language) {
                AppLanguage.ARABIC -> "أدخل رمز الغرفة المكوّن من 6 أحرف أو أرقام."
                AppLanguage.FRENCH -> "Saisissez un code de salon valide à 6 caractères."
                AppLanguage.ENGLISH -> "Enter a valid 6-character room code."
            }
            return
        }
        viewModelScope.launch {
            _actionLoading.value = true
            _actionError.value = null
            repository.joinRoom(code, currentDisplayName())
                .onSuccess { room ->
                    _isPlayingActiveRoom.value = false
                    _selectedRoomCode.value = room.id
                    _actionNotice.value = when (language) {
                        AppLanguage.ARABIC -> "تم الانضمام إلى الغرفة ${room.id}"
                        AppLanguage.FRENCH -> "Salon ${room.id} rejoint"
                        AppLanguage.ENGLISH -> "Joined room ${room.id}"
                    }
                }
                .onFailure { e ->
                    _actionError.value = friendlyFirestoreMessage(e, language)
                }
            _actionLoading.value = false
        }
    }

    fun submitAnswerProgress(
        room: ChallengeRoom,
        score: Long,
        correctCount: Long,
        answeredCount: Long,
        streak: Long,
        bestStreak: Long,
        completed: Boolean,
        language: AppLanguage
    ) {
        if (room.parsedStatus == ChallengeStatus.CLOSED) return
        viewModelScope.launch {
            val result = repository.submitPlayerProgress(
                roomCode = room.id,
                displayName = currentDisplayName(),
                score = score,
                correctCount = correctCount,
                answeredCount = answeredCount,
                streak = streak,
                bestStreak = bestStreak,
                completed = completed
            )
            result.onFailure { e ->
                _actionError.value = friendlyFirestoreMessage(e, language)
            }
            if (completed && result.isSuccess && recordedCompletedRooms.add(room.id)) {
                val otherBest = room.playerStates.values
                    .filter { it.uid != currentUserId }
                    .maxOfOrNull { it.score } ?: -1L
                val won = room.playerStates.size > 1 && score >= otherBest
                repository.recordMatchCompleted(
                    userId = currentUserId,
                    displayName = currentDisplayName(),
                    pointsEarned = score,
                    bestStreak = bestStreak,
                    won = won
                )
            }
        }
    }

    fun closeRoom(roomCode: String, language: AppLanguage) {
        viewModelScope.launch {
            _actionLoading.value = true
            repository.closeRoom(roomCode)
                .onSuccess {
                    _actionNotice.value = when (language) {
                        AppLanguage.ARABIC -> "تم إغلاق التحدي."
                        AppLanguage.FRENCH -> "Défi fermé."
                        AppLanguage.ENGLISH -> "Challenge closed."
                    }
                }
                .onFailure { e ->
                    _actionError.value = friendlyFirestoreMessage(e, language)
                }
            _actionLoading.value = false
        }
    }

    fun deleteRoom(roomCode: String, language: AppLanguage) {
        viewModelScope.launch {
            _actionLoading.value = true
            repository.deleteRoom(roomCode)
                .onSuccess {
                    if (_selectedRoomCode.value == roomCode) {
                        _selectedRoomCode.value = null
                        _isPlayingActiveRoom.value = false
                    }
                    _actionNotice.value = when (language) {
                        AppLanguage.ARABIC -> "تم حذف الغرفة."
                        AppLanguage.FRENCH -> "Salon supprimé."
                        AppLanguage.ENGLISH -> "Room deleted."
                    }
                }
                .onFailure { e ->
                    _actionError.value = friendlyFirestoreMessage(e, language)
                }
            _actionLoading.value = false
        }
    }

    private companion object {
        const val TAG = "FriendsChallengeVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
