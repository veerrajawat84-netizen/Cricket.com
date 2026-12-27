package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.cloud.CloudRepository
import com.example.core.cloud.LeaderboardEntry
import com.example.core.cloud.OnlineRoom
import com.example.core.cloud.UserCloudProfile
import com.example.core.model.CricketPlayer
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class OnlineViewModel(
    private val uid: String,
    private val repo: CloudRepository
) : ViewModel() {

    val profileState: StateFlow<CloudUiState<UserCloudProfile?>> = repo.observeProfile(uid)
        .map<UserCloudProfile?, CloudUiState<UserCloudProfile?>> { CloudUiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError(err, "Unable to load cloud profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val myRoomsState: StateFlow<CloudUiState<List<OnlineRoom>>> = repo.observeMyRooms(uid)
        .map<List<OnlineRoom>, CloudUiState<List<OnlineRoom>>> { CloudUiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError(err, "Unable to load rooms")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val leaderboardState: StateFlow<CloudUiState<List<LeaderboardEntry>>> = repo.observeLeaderboard(uid)
        .map<List<LeaderboardEntry>, CloudUiState<List<LeaderboardEntry>>> { CloudUiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError(err, "Unable to load leaderboard")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    private val _activeRoom = MutableStateFlow<OnlineRoom?>(null)
    val activeRoom: StateFlow<OnlineRoom?> = _activeRoom.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var roomJob: Job? = null

    fun createRoom(hostName: String, format: String, overs: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val res = repo.createRoom(hostName, format, overs)
            _isBusy.value = false
            res.onSuccess { code ->
                _statusMessage.value = "Room created! Share code: $code"
                watchRoom(code)
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Failed to create room"
            }
        }
    }

    fun joinRoom(roomCode: String, guestName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val code = roomCode.trim().uppercase()
            val res = repo.joinRoom(code, guestName)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Joined room $code!"
                watchRoom(code)
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Failed to join room"
            }
        }
    }

    fun watchRoom(roomCode: String) {
        roomJob?.cancel()
        roomJob = viewModelScope.launch {
            repo.observeRoom(roomCode)
                .catch { err ->
                    val unwrapped = unwrapFirestoreError(err, "Room sync lost")
                    _statusMessage.value = unwrapped.message
                }
                .collect { room ->
                    _activeRoom.value = room
                }
        }
    }

    fun playBall() {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.playOnlineBall(room)
            _isBusy.value = false
            res.onSuccess { summary -> _statusMessage.value = summary }
                .onFailure { err -> _statusMessage.value = err.message ?: "Could not play delivery" }
        }
    }

    fun syncCareer(displayName: String, hero: CricketPlayer, preferredTeam: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.syncCareerProfile(
                displayName = displayName,
                playerName = hero.name,
                careerRuns = hero.stats.runs.toLong(),
                careerWickets = hero.stats.wickets.toLong(),
                matchesPlayed = hero.stats.matches.toLong(),
                playerLevel = hero.stats.level.toLong(),
                xp = hero.stats.xp.toLong(),
                preferredTeam = preferredTeam
            )
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Career synced to cloud!" },
                onFailure = { it.message ?: "Cloud sync failed" }
            )
        }
    }

    fun leaveRoom() {
        roomJob?.cancel()
        _activeRoom.value = null
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    private fun unwrapFirestoreError(error: Throwable, fallback: String): CloudUiState.Error {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        return CloudUiState.Error(root.message ?: fallback)
    }
}
