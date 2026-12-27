package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.cloud.CloudRepository
import com.example.core.cloud.attemptAutoSignIn
import com.example.core.model.AppScreen
import com.example.core.model.GameMode
import com.example.ui.screens.CareerTournamentScreen
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.GraphicsSettingsScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MatchGameplayScreen
import com.example.ui.screens.OnlineMultiplayerScreen
import com.example.ui.screens.PreMatchSetupScreen
import com.example.ui.theme.StrikeCricketTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.OnlineViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        }
        setContent {
            StrikeCricketTheme {
                Strike3DCricketApp()
            }
        }
    }
}

@Composable
private fun Strike3DCricketApp(
    gameViewModel: GameViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    val screen by gameViewModel.screen.collectAsStateWithLifecycle()
    val selectedMode by gameViewModel.selectedMode.collectAsStateWithLifecycle()
    val matchState by gameViewModel.matchState.collectAsStateWithLifecycle()
    val settings by gameViewModel.settings.collectAsStateWithLifecycle()
    val heroPlayer by gameViewModel.careerPlayer.collectAsStateWithLifecycle()
    val customTeams by gameViewModel.customTeams.collectAsStateWithLifecycle()
    val matchRecords by gameViewModel.matchRecords.collectAsStateWithLifecycle()
    val activeTournament by gameViewModel.activeTournament.collectAsStateWithLifecycle()

    when (screen) {
        AppScreen.LOADING -> LoadingScreen()
        AppScreen.HOME -> HomeHubScreen(
            heroPlayer = heroPlayer,
            settings = settings,
            isSignedIn = currentUser != null,
            userDisplayName = currentUser?.displayName,
            onOpenMode = { gameViewModel.openMode(it) },
            onNavigate = { gameViewModel.navigate(it) },
            onCycleCommentary = { gameViewModel.cycleCommentaryLanguage() }
        )
        AppScreen.PRE_MATCH -> PreMatchSetupScreen(
            mode = selectedMode,
            teams = gameViewModel.allAvailableTeams(),
            onBack = { gameViewModel.navigate(AppScreen.HOME) },
            onStartMatch = { fmt, ov, ut, ot, st, tod, pitch, diff ->
                gameViewModel.startConfiguredMatch(fmt, ov, ut, ot, st, tod, pitch, diff)
            }
        )
        AppScreen.MATCH -> {
            val ms = matchState
            if (ms != null) {
                MatchGameplayScreen(
                    matchState = ms,
                    settings = settings,
                    onSwipeShot = { dx, dy -> gameViewModel.onSwipeShot(dx, dy) },
                    onQuickShot = { gameViewModel.triggerQuickShot(it) },
                    onToggleLoft = { gameViewModel.toggleLoftMode() },
                    onRequestRun = { gameViewModel.requestExtraRun() },
                    onSelectDelivery = { gameViewModel.selectDelivery(it) },
                    onUpdateAim = { x, z -> gameViewModel.updateBowlingAim(x, z) },
                    onBowlDelivery = { gameViewModel.bowlUserDelivery(it) },
                    onProceedToToss = { gameViewModel.proceedToToss() },
                    onPerformToss = { h, b -> gameViewModel.performToss(h, b) },
                    onTriggerDrs = { gameViewModel.triggerDrsReview() },
                    onDismissDrs = { gameViewModel.dismissDrs() },
                    onTogglePause = { gameViewModel.togglePause() },
                    onStartReplay = { gameViewModel.startReplay() },
                    onSetReplaySpeed = { gameViewModel.setReplaySpeed(it) },
                    onScrubReplay = { gameViewModel.scrubReplay(it) },
                    onExitReplay = { gameViewModel.exitReplay() },
                    onNextInnings = { gameViewModel.nextInnings() },
                    onCycleCamera = { gameViewModel.cycleCameraMode() },
                    onCycleCommentary = { gameViewModel.cycleCommentaryLanguage() },
                    onQuitToHub = { gameViewModel.navigate(AppScreen.HOME) }
                )
            } else {
                HomeHubScreen(
                    heroPlayer = heroPlayer,
                    settings = settings,
                    isSignedIn = currentUser != null,
                    userDisplayName = currentUser?.displayName,
                    onOpenMode = { gameViewModel.openMode(it) },
                    onNavigate = { gameViewModel.navigate(it) },
                    onCycleCommentary = { gameViewModel.cycleCommentaryLanguage() }
                )
            }
        }
        AppScreen.CUSTOMIZE -> CustomizationScreen(
            heroPlayer = heroPlayer,
            customTeams = customTeams,
            settings = settings,
            onSavePlayer = { gameViewModel.saveCareerPlayer(it) },
            onCreateTeam = { n, c, p, s, a, st, sq -> gameViewModel.saveCustomTeam(n, c, p, s, a, st, sq) },
            onDeleteTeam = { gameViewModel.deleteCustomTeam(it) },
            onBack = { gameViewModel.navigate(AppScreen.HOME) }
        )
        AppScreen.CAREER_TOURNAMENT -> CareerTournamentScreen(
            initialMode = selectedMode,
            heroPlayer = heroPlayer,
            tournament = activeTournament,
            matchRecords = matchRecords,
            onUpgradeAttribute = { gameViewModel.upgradeCareerAttribute(it) },
            onSimulateFixture = { gameViewModel.simulateNextTournamentFixture() },
            onPlayTournamentMatch = {
                gameViewModel.openMode(GameMode.QUICK_MATCH)
            },
            onResetTournament = { gameViewModel.resetTournament(it) },
            onBack = { gameViewModel.navigate(AppScreen.HOME) }
        )
        AppScreen.GRAPHICS_SETTINGS -> GraphicsSettingsScreen(
            settings = settings,
            onApplyPreset = { gameViewModel.applyGraphicsPreset(it) },
            onUpdateSettings = { gameViewModel.updateSettings(it) },
            onBack = { gameViewModel.navigate(AppScreen.HOME) }
        )
        AppScreen.ONLINE_LOBBY -> {
            val uid = currentUser?.uid
            if (uid != null) {
                key(uid) {
                    val onlineVm: OnlineViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer { OnlineViewModel(uid, CloudRepository(context)) }
                        }
                    )
                    OnlineMultiplayerScreen(
                        currentUser = currentUser,
                        onlineViewModel = onlineVm,
                        heroPlayer = heroPlayer,
                        onAuthChanged = { currentUser = Firebase.auth.currentUser },
                        onBack = { gameViewModel.navigate(AppScreen.HOME) }
                    )
                }
            } else {
                OnlineMultiplayerScreen(
                    currentUser = null,
                    onlineViewModel = null,
                    heroPlayer = heroPlayer,
                    onAuthChanged = { currentUser = Firebase.auth.currentUser },
                    onBack = { gameViewModel.navigate(AppScreen.HOME) }
                )
            }
        }
    }
}
