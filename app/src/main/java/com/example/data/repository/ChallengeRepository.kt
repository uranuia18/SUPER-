package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChallengeMode
import com.example.data.model.ChallengePlayerState
import com.example.data.model.ChallengeQuestion
import com.example.data.model.ChallengeRoom
import com.example.data.model.ChallengeStatus
import com.example.data.model.PlayerProfile
import com.example.data.model.buildChallengeQuestions
import com.example.data.model.generateChallengeRoomCode
import com.example.data.model.isValidRoomCodeFormat
import com.example.data.model.sanitizeRoomCode
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChallengeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing challenges.")

    private fun safeName(raw: String): String =
        raw.trim().ifBlank { "Player" }.take(60)

    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensurePlayerProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName(displayName),
                    "wins" to 0L,
                    "matchesPlayed" to 0L,
                    "totalPoints" to 0L,
                    "bestStreak" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val clean = safeName(displayName)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to clean,
                        "wins" to 0L,
                        "matchesPlayed" to 0L,
                        "totalPoints" to 0L,
                        "bestStreak" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchCompleted(
        userId: String,
        displayName: String,
        pointsEarned: Long,
        bestStreak: Long,
        won: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val cleanPoints = pointsEarned.coerceIn(0L, 2500L)
            val cleanStreak = bestStreak.coerceIn(0L, 12L)
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName(displayName),
                        "wins" to if (won) 1L else 0L,
                        "matchesPlayed" to 1L,
                        "totalPoints" to cleanPoints,
                        "bestStreak" to cleanStreak,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevWins = (snap.getLong("wins") ?: 0L).coerceAtLeast(0L)
                val prevMatches = (snap.getLong("matchesPlayed") ?: 0L).coerceAtLeast(prevWins)
                val prevPoints = (snap.getLong("totalPoints") ?: 0L).coerceAtLeast(0L)
                val prevBestStreak = (snap.getLong("bestStreak") ?: 0L).coerceAtLeast(0L)
                val nextMatches = prevMatches + 1L
                val nextWins = (prevWins + if (won) 1L else 0L).coerceAtMost(nextMatches)
                docRef.update(
                    mapOf(
                        "wins" to nextWins,
                        "matchesPlayed" to nextMatches,
                        "totalPoints" to (prevPoints + cleanPoints).coerceAtMost(100_000_000L),
                        "bestStreak" to maxOf(prevBestStreak, cleanStreak),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyRooms(userId: String): Flow<List<ChallengeRoom>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "challenge_rooms"
        // Matches firestore.rules: allow list: if isSignedIn() && request.auth.uid in existing().playerUids;
        emitAll(
            db.collection(path)
                .whereArrayContains("playerUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { it.toChallengeRoomSafe() }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String, userId: String): Flow<ChallengeRoom?> = flow {
        val code = sanitizeRoomCode(roomCode)
        require(isValidRoomCodeFormat(code)) { "Invalid room code" }
        val path = "challenge_rooms/$code"
        emitAll(
            db.collection("challenge_rooms").document(code)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null else snapshot.toChallengeRoomSafe()
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun createRoom(
        title: String,
        hostName: String,
        mode: ChallengeMode,
        level: CefrLevel,
        language: AppLanguage,
        questionCount: Int
    ): Result<String> {
        var docPath = "challenge_rooms"
        return try {
            val uid = requireUserId()
            val cleanHost = safeName(hostName)
            val cleanTitle = title.trim().ifBlank {
                when (language) {
                    AppLanguage.ARABIC -> "تحدي $cleanHost"
                    AppLanguage.FRENCH -> "Défi de $cleanHost"
                    AppLanguage.ENGLISH -> "$cleanHost's Challenge"
                }
            }.take(80)
            val boundedCount = questionCount.coerceIn(3, 12)
            val questions = buildChallengeQuestions(mode, language, boundedCount)
            require(questions.size >= 3) { "Not enough questions to build challenge room" }

            var roomCode = generateChallengeRoomCode()
            var docRef = db.collection("challenge_rooms").document(roomCode)
            docPath = docRef.path

            // Avoid accidental collision
            if (docRef.get().await().exists()) {
                roomCode = generateChallengeRoomCode()
                docRef = db.collection("challenge_rooms").document(roomCode)
                docPath = docRef.path
            }

            val initialHostState = mapOf(
                "uid" to uid,
                "displayName" to cleanHost,
                "score" to 0L,
                "correctCount" to 0L,
                "answeredCount" to 0L,
                "streak" to 0L,
                "bestStreak" to 0L,
                "completed" to false
            )

            val payload = mapOf(
                "hostUid" to uid,
                "hostName" to cleanHost,
                "title" to cleanTitle,
                "mode" to mode.name,
                "level" to level.code,
                "languageCode" to language.code,
                "status" to ChallengeStatus.WAITING.name,
                "questionCount" to questions.size.toLong(),
                "questions" to questions.map { it.toMap() },
                "playerUids" to listOf(uid),
                "playerStates" to mapOf(uid to initialHostState),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, displayName: String): Result<ChallengeRoom> {
        val code = sanitizeRoomCode(rawCode)
        val docPath = "challenge_rooms/$code"
        return try {
            val uid = requireUserId()
            require(isValidRoomCodeFormat(code)) { "Room code must be 6 letters or numbers." }
            val docRef = db.collection("challenge_rooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                throw IllegalStateException("Challenge room $code not found.")
            }
            val room = snap.toChallengeRoomSafe()
                ?: throw IllegalStateException("Unable to read challenge room $code.")
            if (room.parsedStatus == ChallengeStatus.CLOSED && uid !in room.playerUids) {
                throw IllegalStateException("This challenge room has been closed by the host.")
            }
            if (uid !in room.playerUids) {
                if (room.playerUids.size >= 8) {
                    throw IllegalStateException("This room is full (max 8 players).")
                }
                val newPlayerState = mapOf(
                    "uid" to uid,
                    "displayName" to safeName(displayName),
                    "score" to 0L,
                    "correctCount" to 0L,
                    "answeredCount" to 0L,
                    "streak" to 0L,
                    "bestStreak" to 0L,
                    "completed" to false
                )
                docRef.update(
                    mapOf(
                        "playerUids" to FieldValue.arrayUnion(uid),
                        "playerStates.$uid" to newPlayerState,
                        "status" to ChallengeStatus.ACTIVE.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val refreshed = docRef.get().await().toChallengeRoomSafe() ?: room
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitPlayerProgress(
        roomCode: String,
        displayName: String,
        score: Long,
        correctCount: Long,
        answeredCount: Long,
        streak: Long,
        bestStreak: Long,
        completed: Boolean
    ): Result<Unit> {
        val code = sanitizeRoomCode(roomCode)
        val docPath = "challenge_rooms/$code"
        return try {
            val uid = requireUserId()
            require(isValidRoomCodeFormat(code)) { "Invalid room code" }
            val safeAnswered = answeredCount.coerceIn(0L, 12L)
            val safeCorrect = correctCount.coerceIn(0L, safeAnswered)
            val safeBestStreak = bestStreak.coerceIn(0L, 12L)
            val safeStreak = streak.coerceIn(0L, safeBestStreak)
            val stateMap = buildMap<String, Any> {
                put("uid", uid)
                put("displayName", safeName(displayName))
                put("score", score.coerceIn(0L, 2500L))
                put("correctCount", safeCorrect)
                put("answeredCount", safeAnswered)
                put("streak", safeStreak)
                put("bestStreak", safeBestStreak)
                put("completed", completed)
                if (completed) {
                    put("finishedAt", FieldValue.serverTimestamp())
                }
            }
            db.collection("challenge_rooms").document(code)
                .update(
                    mapOf(
                        "playerStates.$uid" to stateMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun closeRoom(roomCode: String): Result<Unit> {
        val code = sanitizeRoomCode(roomCode)
        val docPath = "challenge_rooms/$code"
        return try {
            requireUserId()
            require(isValidRoomCodeFormat(code)) { "Invalid room code" }
            db.collection("challenge_rooms").document(code)
                .update(
                    mapOf(
                        "status" to ChallengeStatus.CLOSED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoom(roomCode: String): Result<Unit> {
        val code = sanitizeRoomCode(roomCode)
        val docPath = "challenge_rooms/$code"
        return try {
            requireUserId()
            require(isValidRoomCodeFormat(code)) { "Invalid room code" }
            db.collection("challenge_rooms").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toChallengeRoomSafe(): ChallengeRoom? {
        val data = data ?: return null
        val rawQuestions = (data["questions"] as? List<*>) ?: emptyList<Any>()
        val questions = rawQuestions.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val opts = (map["options"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
            ChallengeQuestion(
                prompt = map["prompt"]?.toString().orEmpty(),
                germanWord = map["germanWord"]?.toString().orEmpty(),
                options = opts,
                correctIndex = (map["correctIndex"] as? Number)?.toLong() ?: 0L,
                explanation = map["explanation"]?.toString().orEmpty()
            )
        }
        val rawUids = (data["playerUids"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
        val rawStates = (data["playerStates"] as? Map<*, *>) ?: emptyMap<String, Any>()
        val states = buildMap {
            rawStates.forEach { (k, v) ->
                val uidKey = k?.toString() ?: return@forEach
                val entry = v as? Map<*, *> ?: return@forEach
                put(
                    uidKey,
                    ChallengePlayerState(
                        uid = entry["uid"]?.toString() ?: uidKey,
                        displayName = entry["displayName"]?.toString() ?: "Player",
                        score = (entry["score"] as? Number)?.toLong() ?: 0L,
                        correctCount = (entry["correctCount"] as? Number)?.toLong() ?: 0L,
                        answeredCount = (entry["answeredCount"] as? Number)?.toLong() ?: 0L,
                        streak = (entry["streak"] as? Number)?.toLong() ?: 0L,
                        bestStreak = (entry["bestStreak"] as? Number)?.toLong() ?: 0L,
                        completed = (entry["completed"] as? Boolean) ?: false,
                        finishedAt = entry["finishedAt"] as? Timestamp
                    )
                )
            }
        }
        return ChallengeRoom(
            id = id,
            hostUid = data["hostUid"]?.toString().orEmpty(),
            hostName = data["hostName"]?.toString() ?: "Host",
            title = data["title"]?.toString() ?: "Challenge",
            mode = data["mode"]?.toString() ?: ChallengeMode.MIXED_BLITZ.name,
            level = data["level"]?.toString() ?: CefrLevel.A1.code,
            languageCode = data["languageCode"]?.toString() ?: AppLanguage.ENGLISH.code,
            status = data["status"]?.toString() ?: ChallengeStatus.WAITING.name,
            questionCount = (data["questionCount"] as? Number)?.toLong() ?: questions.size.toLong(),
            questions = questions,
            playerUids = rawUids,
            playerStates = states,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
