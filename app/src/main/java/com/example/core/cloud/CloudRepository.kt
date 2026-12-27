package com.example.core.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class CloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before using cloud features.")
    }

    fun observeProfile(uid: String): Flow<UserCloudProfile?> = flow {
        require(uid.isNotBlank()) { "Blank UID" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserCloudProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMyRooms(uid: String): Flow<List<OnlineRoom>> = flow {
        require(uid.isNotBlank()) { "Blank UID" }
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereArrayContains("participantUids", uid)
                .limit(15)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<OnlineRoom?> = flow {
        val uid = requireUserId()
        val path = "matches/$roomCode"
        emitAll(
            db.collection("matches").document(roomCode)
                .snapshots()
                .map { snap ->
                    snap.toObject(OnlineRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeLeaderboard(uid: String): Flow<List<LeaderboardEntry>> = flow {
        require(uid.isNotBlank()) { "Blank UID" }
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("rating", 0L)
                .orderBy("rating", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun syncCareerProfile(
        displayName: String,
        playerName: String,
        careerRuns: Long,
        careerWickets: Long,
        matchesPlayed: Long,
        playerLevel: Long,
        xp: Long,
        preferredTeam: String
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanDisplay = displayName.trim().ifBlank { "Striker" }.take(40)
            val cleanPlayer = playerName.trim().ifBlank { "Captain" }.take(40)
            val cleanTeam = preferredTeam.trim().ifBlank { "IND" }.take(10)
            val docRef = db.collection("users").document(uid)
            path = docRef.path

            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanDisplay,
                        "playerName" to cleanPlayer,
                        "careerRuns" to careerRuns.coerceAtLeast(0L),
                        "careerWickets" to careerWickets.coerceAtLeast(0L),
                        "matchesPlayed" to matchesPlayed.coerceAtLeast(0L),
                        "playerLevel" to playerLevel.coerceIn(1L, 99L),
                        "xp" to xp.coerceAtLeast(0L),
                        "preferredTeam" to cleanTeam,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanDisplay,
                        "playerName" to cleanPlayer,
                        "careerRuns" to careerRuns.coerceAtLeast(0L),
                        "careerWickets" to careerWickets.coerceAtLeast(0L),
                        "matchesPlayed" to matchesPlayed.coerceAtLeast(0L),
                        "playerLevel" to playerLevel.coerceIn(1L, 99L),
                        "xp" to xp.coerceAtLeast(0L),
                        "preferredTeam" to cleanTeam,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update leaderboard entry atomically
            val rating = 1000L + careerRuns + careerWickets * 25L + matchesPlayed * 10L
            db.collection("leaderboard").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanDisplay,
                    "rating" to rating,
                    "runs" to careerRuns.coerceAtLeast(0L),
                    "wickets" to careerWickets.coerceAtLeast(0L),
                    "level" to playerLevel.coerceIn(1L, 99L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createRoom(hostName: String, format: String, overs: Long): Result<String> {
        var path = "matches"
        return try {
            val uid = requireUserId()
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val code = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
            val docRef = db.collection("matches").document(code)
            path = docRef.path
            val safeHost = hostName.trim().ifBlank { "Host" }.take(32)
            val safeFormat = if (format in listOf("T20", "ODI", "TEST")) format else "T20"

            docRef.set(
                mapOf(
                    "roomCode" to code,
                    "hostUid" to uid,
                    "hostName" to safeHost,
                    "guestUid" to "",
                    "guestName" to "",
                    "participantUids" to listOf(uid),
                    "status" to "WAITING",
                    "format" to safeFormat,
                    "overs" to overs.coerceIn(1L, 20L),
                    "turnUid" to uid,
                    "hostScore" to 0L,
                    "hostWickets" to 0L,
                    "guestScore" to 0L,
                    "guestWickets" to 0L,
                    "ballsPlayed" to 0L,
                    "lastBallSummary" to "Room created! Share code $code",
                    "winnerUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(roomCode: String, guestName: String): Result<Unit> {
        val code = roomCode.trim().uppercase()
        var path = "matches/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[A-Z0-9]{6}$"))) { "Enter a valid 6-character room code" }
            val docRef = db.collection("matches").document(code)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Room $code not found"))
            }
            val hostUid = snap.getString("hostUid").orEmpty()
            val status = snap.getString("status").orEmpty()
            if (hostUid == uid) return Result.success(Unit)
            if (status != "WAITING") {
                return Result.failure(IllegalStateException("Room $code is already active or finished"))
            }
            val safeGuest = guestName.trim().ifBlank { "Challenger" }.take(32)
            docRef.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to safeGuest,
                    "participantUids" to listOf(hostUid, uid),
                    "status" to "ACTIVE",
                    "lastBallSummary" to "$safeGuest joined! Match started!",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun playOnlineBall(room: OnlineRoom): Result<String> {
        var path = "matches/${room.roomCode}"
        return try {
            val uid = requireUserId()
            if (room.status != "ACTIVE") {
                return Result.failure(IllegalStateException("Match is not active"))
            }
            val isHost = uid == room.hostUid
            val runsOptions = listOf(0L, 1L, 2L, 4L, 6L, 0L, 1L, 4L)
            val roll = Random.nextInt(100)
            val isWicket = roll < 14
            val runsScored = if (isWicket) 0L else runsOptions.random()
            val newBalls = room.ballsPlayed + 1L
            val newHostScore = room.hostScore + if (isHost) runsScored else 0L
            val newHostWkts = room.hostWickets + if (isHost && isWicket) 1L else 0L
            val newGuestScore = room.guestScore + if (!isHost) runsScored else 0L
            val newGuestWkts = room.guestWickets + if (!isHost && isWicket) 1L else 0L
            val maxBalls = room.overs * 6L * 2L
            val isFinished = newBalls >= maxBalls
            val winnerUid = if (isFinished) {
                when {
                    newHostScore > newGuestScore -> room.hostUid
                    newGuestScore > newHostScore -> room.guestUid
                    else -> "TIE"
                }
            } else ""
            val actor = if (isHost) room.hostName else room.guestName
            val summary = when {
                isWicket -> "$actor lost a wicket!"
                runsScored == 6L -> "$actor smashed a HUGE SIX!"
                runsScored == 4L -> "$actor drilled a FOUR!"
                runsScored == 0L -> "$actor played a dot ball."
                else -> "$actor ran $runsScored run(s)."
            }
            val nextTurnUid = if (isHost && room.guestUid.isNotBlank()) room.guestUid else room.hostUid

            val docRef = db.collection("matches").document(room.roomCode)
            path = docRef.path
            docRef.update(
                mapOf(
                    "hostScore" to newHostScore,
                    "hostWickets" to newHostWkts,
                    "guestScore" to newGuestScore,
                    "guestWickets" to newGuestWkts,
                    "ballsPlayed" to newBalls,
                    "turnUid" to nextTurnUid,
                    "status" to if (isFinished) "FINISHED" else "ACTIVE",
                    "winnerUid" to winnerUid,
                    "lastBallSummary" to summary,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logIfActive(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val logTarget = fsError ?: error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(logTarget, op, path)
        }
    }
}
