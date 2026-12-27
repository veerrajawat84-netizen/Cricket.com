package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.cloud.onGoogleSignInClicked
import com.example.core.cloud.performSignOut
import com.example.core.model.CricketPlayer
import com.example.ui.theme.BroadcastGold
import com.example.ui.theme.FloodlightWhite
import com.example.ui.theme.MutedMist
import com.example.ui.theme.SeamCrimson
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumGlass
import com.example.ui.theme.StadiumObsidian
import com.example.ui.theme.StadiumSurfaceHigh
import com.example.ui.theme.TurfEmerald
import com.example.viewmodel.CloudUiState
import com.example.viewmodel.OnlineViewModel
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnlineMultiplayerScreen(
    currentUser: FirebaseUser?,
    onlineViewModel: OnlineViewModel?,
    heroPlayer: CricketPlayer,
    onAuthChanged: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("online_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FloodlightWhite)
                }
                Text("ONLINE MULTIPLAYER & CLOUD", style = MaterialTheme.typography.headlineLarge, color = FloodlightWhite)
            }
            if (currentUser != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(currentUser.displayName ?: currentUser.email ?: "Signed In", style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
                    IconButton(
                        onClick = { performSignOut(credentialManager, scope) { onAuthChanged() } },
                        modifier = Modifier.testTag("sign_out_btn")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = "Sign out", tint = SeamCrimson)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (currentUser == null || onlineViewModel == null) {
            // Google Sign-In Gate for Online Multiplayer & Cloud Saves
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.width(420.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = StadiumGlass,
                    border = BorderStroke(1.5.dp, SkyCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.SportsCricket, contentDescription = "Multiplayer", tint = SkyCyan, modifier = Modifier.size(44.dp))
                        Text("SIGN IN FOR ONLINE MULTIPLAYER", style = MaterialTheme.typography.headlineMedium, color = FloodlightWhite)
                        Text(
                            "Create live room codes, challenge friends ball-by-ball, back up Career stats, and compete on the global leaderboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedMist
                        )
                        authError?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = SeamCrimson)
                        }
                        Button(
                            onClick = {
                                authLoading = true
                                authError = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        authLoading = false
                                        onAuthChanged()
                                    },
                                    onAuthError = { msg ->
                                        authLoading = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { authLoading = false }
                                )
                            },
                            enabled = !authLoading,
                            modifier = Modifier.fillMaxWidth().testTag("google_sign_in_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                        ) {
                            if (authLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = StadiumObsidian)
                            } else {
                                Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            return
        }

        // Authenticated Online Lobby & Active Room
        val activeRoom by onlineViewModel.activeRoom.collectAsStateWithLifecycle()
        val myRoomsState by onlineViewModel.myRoomsState.collectAsStateWithLifecycle()
        val leaderboardState by onlineViewModel.leaderboardState.collectAsStateWithLifecycle()
        val statusMsg by onlineViewModel.statusMessage.collectAsStateWithLifecycle()
        val isBusy by onlineViewModel.isBusy.collectAsStateWithLifecycle()

        var joinCodeInput by remember { mutableStateOf("") }
        val displayName = currentUser.displayName ?: heroPlayer.name

        statusMsg?.let { msg ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = TurfEmerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text(msg, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.bodyMedium, color = FloodlightWhite)
            }
        }

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Active Room OR Create/Join Controls
            Surface(
                modifier = Modifier.weight(0.55f).fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                color = StadiumGlass,
                border = BorderStroke(1.dp, StadiumBorder)
            ) {
                val room = activeRoom
                if (room != null) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("ROOM ${room.roomCode}", style = MaterialTheme.typography.headlineLarge, color = BroadcastGold)
                                Text(room.status, style = MaterialTheme.typography.labelLarge, color = TurfEmerald)
                            }
                            Text(
                                "${room.hostName}: ${room.hostScore}/${room.hostWickets}   vs   ${room.guestName.ifBlank { "Waiting..." }}: ${room.guestScore}/${room.guestWickets}",
                                style = MaterialTheme.typography.titleLarge,
                                color = FloodlightWhite
                            )
                            Text("Balls played: ${room.ballsPlayed} / ${room.overs * 12}", style = MaterialTheme.typography.bodyMedium, color = MutedMist)
                            Surface(shape = RoundedCornerShape(8.dp), color = StadiumSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                Text(room.lastBallSummary, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodyLarge, color = SkyCyan)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (room.status == "ACTIVE") {
                                Button(
                                    onClick = { onlineViewModel.playBall() },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("online_play_ball_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                                ) { Text("PLAY NEXT BALL") }
                            }
                            OutlinedButton(onClick = { onlineViewModel.leaveRoom() }) {
                                Text("LEAVE", color = FloodlightWhite)
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("LIVE MATCH LOBBY", style = MaterialTheme.typography.titleLarge, color = TurfEmerald)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onlineViewModel.createRoom(displayName, "T20", 2L) },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("create_room_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                            ) { Text("CREATE ROOM (2 OV)") }
                            OutlinedButton(
                                onClick = { onlineViewModel.syncCareer(displayName, heroPlayer, "IND") },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("sync_cloud_btn")
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = "Sync career", tint = BroadcastGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SYNC CAREER", color = BroadcastGold)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = joinCodeInput,
                                onValueChange = { joinCodeInput = it.uppercase().take(6) },
                                label = { Text("6-Char Room Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("room_code_input")
                            )
                            Button(
                                onClick = { onlineViewModel.joinRoom(joinCodeInput, displayName) },
                                enabled = joinCodeInput.length == 6 && !isBusy,
                                modifier = Modifier.testTag("join_room_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = StadiumObsidian)
                            ) { Text("JOIN") }
                        }

                        Text("MY RECENT ROOMS", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        when (val st = myRoomsState) {
                            is CloudUiState.Loading -> Text("Loading rooms...", color = MutedMist)
                            is CloudUiState.Error -> Text(st.message, color = SeamCrimson)
                            is CloudUiState.Success -> {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(st.data, key = { it.roomCode }) { r ->
                                        Surface(
                                            onClick = { onlineViewModel.watchRoom(r.roomCode) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = StadiumSurfaceHigh,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${r.roomCode} • ${r.hostName} vs ${r.guestName.ifBlank { "..." }}", style = MaterialTheme.typography.bodyMedium, color = FloodlightWhite)
                                                Text(r.status, style = MaterialTheme.typography.labelSmall, color = TurfEmerald)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Global Cloud Leaderboard
            Surface(
                modifier = Modifier.weight(0.45f).fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                color = StadiumGlass,
                border = BorderStroke(1.dp, StadiumBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("CLOUD LEADERBOARD", style = MaterialTheme.typography.titleLarge, color = BroadcastGold)
                    Spacer(Modifier.height(6.dp))
                    when (val st = leaderboardState) {
                        is CloudUiState.Loading -> Text("Loading rankings...", color = MutedMist)
                        is CloudUiState.Error -> Text(st.message, color = SeamCrimson)
                        is CloudUiState.Success -> {
                            if (st.data.isEmpty()) {
                                Text("Sync your career to post the first ranking!", color = MutedMist)
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(st.data, key = { it.userId }) { e ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = StadiumSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${e.displayName} (LV ${e.level})", style = MaterialTheme.typography.bodyMedium, color = FloodlightWhite)
                                                Text("${e.rating} PTS", style = MaterialTheme.typography.labelLarge, color = BroadcastGold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
