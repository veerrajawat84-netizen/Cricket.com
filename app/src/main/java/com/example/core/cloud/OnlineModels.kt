package com.example.core.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val playerName: String = "",
    val careerRuns: Long = 0L,
    val careerWickets: Long = 0L,
    val matchesPlayed: Long = 0L,
    val playerLevel: Long = 1L,
    val xp: Long = 0L,
    val preferredTeam: String = "IND",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val guestUid: String = "",
    val guestName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "WAITING", // WAITING, ACTIVE, FINISHED
    val format: String = "T20",
    val overs: Long = 2L,
    val turnUid: String = "",
    val hostScore: Long = 0L,
    val hostWickets: Long = 0L,
    val guestScore: Long = 0L,
    val guestWickets: Long = 0L,
    val ballsPlayed: Long = 0L,
    val lastBallSummary: String = "Waiting for opponent...",
    val winnerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val rating: Long = 1000L,
    val runs: Long = 0L,
    val wickets: Long = 0L,
    val level: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
