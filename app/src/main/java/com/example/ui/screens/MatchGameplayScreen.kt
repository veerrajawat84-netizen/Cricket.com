package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.gl.CricketGlSurface
import com.example.core.model.CommentaryLanguage
import com.example.core.model.DeliveryType
import com.example.core.model.GraphicsSettings
import com.example.core.model.MatchPhase
import com.example.core.model.MatchState
import com.example.core.model.ShotType
import com.example.ui.theme.BroadcastGold
import com.example.ui.theme.FloodlightWhite
import com.example.ui.theme.MutedMist
import com.example.ui.theme.SeamCrimson
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumGlass
import com.example.ui.theme.StadiumGlassStrong
import com.example.ui.theme.StadiumObsidian
import com.example.ui.theme.StadiumSurfaceHigh
import com.example.ui.theme.TurfEmerald
import kotlin.math.abs

@Composable
fun MatchGameplayScreen(
    matchState: MatchState,
    settings: GraphicsSettings,
    onSwipeShot: (Float, Float) -> Unit,
    onQuickShot: (ShotType) -> Unit,
    onToggleLoft: () -> Unit,
    onRequestRun: () -> Unit,
    onSelectDelivery: (DeliveryType) -> Unit,
    onUpdateAim: (Float, Float) -> Unit,
    onBowlDelivery: (Float) -> Unit,
    onProceedToToss: () -> Unit,
    onPerformToss: (Boolean, Boolean?) -> Unit,
    onTriggerDrs: () -> Unit,
    onDismissDrs: () -> Unit,
    onTogglePause: () -> Unit,
    onStartReplay: () -> Unit,
    onSetReplaySpeed: (Float) -> Unit,
    onScrubReplay: (Float) -> Unit,
    onExitReplay: () -> Unit,
    onNextInnings: () -> Unit,
    onCycleCamera: () -> Unit,
    onCycleCommentary: () -> Unit,
    onQuitToHub: () -> Unit
) {
    BackHandler {
        if (matchState.phase == MatchPhase.REPLAY) onExitReplay()
        else onTogglePause()
    }

    val meterAnim = rememberInfiniteTransition(label = "bowlMeter")
    val meterValue by meterAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "meter"
    )

    Box(modifier = Modifier.fillMaxSize().background(StadiumObsidian)) {
        // Full-bleed Native OpenGL ES 3.0 3D Cricket Stadium
        CricketGlSurface(
            modifier = Modifier.fillMaxSize(),
            matchState = matchState,
            graphicsSettings = settings,
            onSwipeShot = onSwipeShot
        )

        // Subtle broadcast top vignette for legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .background(Brush.verticalGradient(listOf(Color(0xAA0A111F), Color.Transparent)))
        )

        // Safe-area HUD Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Top bar: Commentary ticker + Speed badge + Camera + Replay + Pause
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Live Commentary Pill
                if (settings.commentaryLanguage != CommentaryLanguage.OFF) {
                    Surface(
                        modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = StadiumGlass,
                        border = BorderStroke(1.dp, StadiumBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = "Commentary", tint = BroadcastGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (settings.commentaryLanguage == CommentaryLanguage.HINDI) matchState.commentaryHi else matchState.commentaryEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FloodlightWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                // Right top action controls
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = StadiumGlass, border = BorderStroke(1.dp, StadiumBorder)) {
                        Text(
                            "${matchState.ballSpeedKmh.toInt()} KM/H",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan
                        )
                    }
                    IconButton(
                        onClick = onCycleCamera,
                        modifier = Modifier.testTag("camera_toggle_btn").background(StadiumGlass, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera angle", tint = FloodlightWhite)
                    }
                    if (matchState.replayFrameCount > 10 && matchState.phase != MatchPhase.REPLAY) {
                        IconButton(
                            onClick = onStartReplay,
                            modifier = Modifier.testTag("instant_replay_btn").background(StadiumGlass, RoundedCornerShape(8.dp))
                        ) {
                            Icon(Icons.Default.Replay, contentDescription = "Instant replay", tint = BroadcastGold)
                        }
                    }
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("pause_match_btn").background(StadiumGlass, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause match", tint = FloodlightWhite)
                    }
                }
            }

            // Animated Shot/Outcome Banner (Center-Top)
            AnimatedVisibility(
                visible = matchState.lastBannerText.isNotEmpty() && matchState.phase in listOf(
                    MatchPhase.FIELDING, MatchPhase.BALL_OUTCOME, MatchPhase.DRS_REVIEW
                ),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (matchState.lastBannerText.contains("OUT")) SeamCrimson else StadiumGlassStrong,
                    border = BorderStroke(1.5.dp, BroadcastGold)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(matchState.lastBannerText, style = MaterialTheme.typography.headlineLarge, color = FloodlightWhite)
                        if (matchState.lastBannerSub.isNotEmpty()) {
                            Text(matchState.lastBannerSub, style = MaterialTheme.typography.labelMedium, color = BroadcastGold)
                        }
                    }
                }
            }

            // Intro Overlay
            if (matchState.phase == MatchPhase.INTRO) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(18.dp),
                    color = StadiumGlassStrong,
                    border = BorderStroke(1.5.dp, TurfEmerald)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${matchState.format.label} • ${matchState.stadiumName.uppercase()}", style = MaterialTheme.typography.labelMedium, color = BroadcastGold)
                        Spacer(Modifier.height(6.dp))
                        Text("${matchState.userTeam.name}  VS  ${matchState.opponentTeam.name}", style = MaterialTheme.typography.displayMedium, color = FloodlightWhite)
                        Text("${matchState.timeOfDay.label} • ${matchState.pitchType.label} Pitch", style = MaterialTheme.typography.bodyMedium, color = MutedMist)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onProceedToToss,
                            modifier = Modifier.testTag("skip_intro_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                        ) {
                            Text("PROCEED TO COIN TOSS", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Toss Overlay
            if (matchState.phase == MatchPhase.TOSS) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(18.dp),
                    color = StadiumGlassStrong,
                    border = BorderStroke(1.5.dp, BroadcastGold)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("COIN TOSS", style = MaterialTheme.typography.displayMedium, color = BroadcastGold)
                        Text("Call the coin & choose your opening move", style = MaterialTheme.typography.bodyMedium, color = MutedMist)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPerformToss(true, true) },
                                modifier = Modifier.testTag("toss_heads_bat_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                            ) { Text("HEADS • BAT") }
                            Button(
                                onClick = { onPerformToss(true, false) },
                                modifier = Modifier.testTag("toss_heads_bowl_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = StadiumObsidian)
                            ) { Text("HEADS • BOWL") }
                            OutlinedButton(
                                onClick = { onPerformToss(false, true) },
                                modifier = Modifier.testTag("toss_tails_bat_btn")
                            ) { Text("TAILS • BAT", color = FloodlightWhite) }
                        }
                    }
                }
            }

            // Batting Controls (Bottom Right + hint)
            if (matchState.isUserBatting && matchState.phase in listOf(MatchPhase.BOWL_RUNUP, MatchPhase.BALL_IN_FLIGHT, MatchPhase.FIELDING)) {
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 58.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (matchState.phase == MatchPhase.FIELDING) {
                        Button(
                            onClick = onRequestRun,
                            modifier = Modifier.testTag("run_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastGold, contentColor = StadiumObsidian)
                        ) {
                            Text("RUN +1 (${matchState.runAttemptCount})", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Surface(shape = RoundedCornerShape(8.dp), color = StadiumGlass, border = BorderStroke(1.dp, StadiumBorder)) {
                            Text(
                                "SWIPE ANYWHERE TO PLAY SHOT",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = TurfEmerald
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillChip(if (matchState.loftMode) "LOFT ON" else "GROUND", selected = matchState.loftMode, onClick = onToggleLoft)
                            PillChip("COVER", selected = false) { onQuickShot(ShotType.COVER_DRIVE) }
                            PillChip("PULL", selected = false) { onQuickShot(ShotType.PULL) }
                            PillChip("DEFEND", selected = false) { onQuickShot(ShotType.DEFENCE) }
                        }
                    }
                }
            }

            // Bowling Controls (Delivery selector + pitch reticle pad + release accuracy meter)
            if (!matchState.isUserBatting && matchState.phase == MatchPhase.DELIVERY_AIM) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 58.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Mini draggable pitch bounce pad
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("AIM PITCH", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 76.dp, height = 108.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFCBB182).copy(alpha = 0.85f))
                                .pointerInput(Unit) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        val nx = (change.position.x / size.width) * 2f - 1f
                                        val nz = (change.position.y / size.height) * 12f - 9.5f
                                        onUpdateAim(nx * 1.1f, nz)
                                    }
                                }
                        ) {
                            val dotX = ((matchState.aimX / 1.1f + 1f) * 0.5f).coerceIn(0.08f, 0.92f)
                            val dotY = ((matchState.aimZ + 9.5f) / 12f).coerceIn(0.08f, 0.92f)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = (dotX * 62).dp,
                                        top = (dotY * 94).dp
                                    )
                            ) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(TurfEmerald))
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(DeliveryType.entries) { d ->
                                PillChip(d.label, selected = matchState.selectedDelivery == d) { onSelectDelivery(d) }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Release accuracy bar
                            Box(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(StadiumSurfaceHigh)
                            ) {
                                // Sweet spot green zone in center
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(34.dp)
                                        .align(Alignment.Center)
                                        .background(TurfEmerald.copy(alpha = 0.55f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(6.dp)
                                        .padding(start = 0.dp)
                                        .align(Alignment.CenterStart)
                                        .background(BroadcastGold)
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(start = (meterValue * 112).dp)
                                        .width(8.dp)
                                        .fillMaxHeight()
                                        .background(FloodlightWhite)
                                )
                            }
                            Button(
                                onClick = {
                                    val acc = 1f - (abs(meterValue - 0.5f) * 1.8f).coerceIn(0f, 0.72f)
                                    onBowlDelivery(acc)
                                },
                                modifier = Modifier.testTag("bowl_release_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                            ) {
                                Text("BOWL", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // DRS Appeal Action Button
            if (matchState.canAppealLbw && matchState.phase == MatchPhase.BALL_OUTCOME) {
                Button(
                    onClick = onTriggerDrs,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 62.dp).testTag("drs_review_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SeamCrimson, contentColor = FloodlightWhite)
                ) {
                    Text("DRS REVIEW (${matchState.drsData.remainingReviews})", style = MaterialTheme.typography.labelLarge)
                }
            }

            // DRS Hawk-Eye Verdict Card
            if (matchState.phase == MatchPhase.DRS_REVIEW) {
                Surface(
                    modifier = Modifier.align(Alignment.CenterEnd).width(240.dp).padding(bottom = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = StadiumGlassStrong,
                    border = BorderStroke(1.5.dp, if (matchState.drsData.verdictOut) SeamCrimson else TurfEmerald)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("HAWK-EYE DRS", style = MaterialTheme.typography.titleLarge, color = BroadcastGold)
                        DrsRow("Pitching", if (matchState.drsData.pitchedInLine) "IN LINE" else "OUTSIDE", matchState.drsData.pitchedInLine)
                        DrsRow("Impact", if (matchState.drsData.impactInLine) "IN LINE" else "OUTSIDE", matchState.drsData.impactInLine)
                        DrsRow("Wickets", if (matchState.drsData.hittingStumps) "HITTING" else "MISSING", matchState.drsData.hittingStumps)
                        Button(
                            onClick = onDismissDrs,
                            modifier = Modifier.fillMaxWidth().testTag("drs_continue_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                        ) { Text("CONTINUE") }
                    }
                }
            }

            // Instant Replay Slow-Motion Bar
            if (matchState.phase == MatchPhase.REPLAY) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 58.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = StadiumGlassStrong,
                    border = BorderStroke(1.dp, BroadcastGold)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SlowMotionVideo, contentDescription = "Replay mode", tint = BroadcastGold)
                        Text("REPLAY ${matchState.replaySpeed}x", style = MaterialTheme.typography.labelLarge, color = BroadcastGold)
                        Slider(
                            value = if (matchState.replayFrameCount > 1) matchState.replayFrameIndex.toFloat() / (matchState.replayFrameCount - 1) else 0f,
                            onValueChange = onScrubReplay,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = BroadcastGold, activeTrackColor = BroadcastGold)
                        )
                        PillChip("0.25x", selected = matchState.replaySpeed == 0.25f) { onSetReplaySpeed(0.25f) }
                        PillChip("0.5x", selected = matchState.replaySpeed == 0.5f) { onSetReplaySpeed(0.5f) }
                        PillChip("1x", selected = matchState.replaySpeed == 1f) { onSetReplaySpeed(1f) }
                        IconButton(onClick = onExitReplay) {
                            Icon(Icons.Default.Close, contentDescription = "Exit replay", tint = FloodlightWhite)
                        }
                    }
                }
            }

            // Bottom Broadcast Scoreboard Strip
            matchState.activeInnings?.let { inv ->
                val striker = inv.batters.getOrNull(inv.strikerIdx)
                val nonStriker = inv.batters.getOrNull(inv.nonStrikerIdx)
                val bowler = inv.bowlers.getOrNull(inv.currentBowlerIdx)

                Surface(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    shape = RoundedCornerShape(12.dp),
                    color = StadiumGlassStrong,
                    border = BorderStroke(1.dp, StadiumBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(width = 6.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(inv.battingTeam.primaryColorHex))
                            )
                            Column {
                                Text(
                                    "${inv.battingTeam.shortCode} ${inv.runs}/${inv.wickets}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = FloodlightWhite
                                )
                                Text(
                                    "OV ${inv.oversText}/${matchState.totalOvers} • CRR ${"%.1f".format(inv.crr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedMist
                                )
                            }
                            if (inv.targetRuns != null) {
                                Surface(shape = RoundedCornerShape(6.dp), color = BroadcastGold.copy(alpha = 0.2f)) {
                                    Text(
                                        "TGT ${inv.targetRuns} • RRR ${"%.1f".format(inv.rrr(matchState.totalOvers))}",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BroadcastGold
                                    )
                                }
                            }
                        }

                        // Active Batters & Bowler
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(
                                    "${striker?.player?.name?.substringAfterLast(' ')}*  ${striker?.runs ?: 0}(${striker?.balls ?: 0})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TurfEmerald
                                )
                                Text(
                                    "${nonStriker?.player?.name?.substringAfterLast(' ')}   ${nonStriker?.runs ?: 0}(${nonStriker?.balls ?: 0})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedMist
                                )
                            }
                            Column {
                                Text(
                                    "${bowler?.player?.name?.substringAfterLast(' ')}  ${bowler?.wickets ?: 0}/${bowler?.runsConceded ?: 0}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkyCyan
                                )
                                Text("(${bowler?.oversText ?: "0.0"})", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                            }
                        }

                        // Last 6 ball pills
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            inv.recentBalls.forEach { b ->
                                val bg = when {
                                    b.isWicket -> SeamCrimson
                                    b.runs == 6 -> BroadcastGold
                                    b.runs == 4 -> TurfEmerald
                                    else -> StadiumSurfaceHigh
                                }
                                Box(
                                    modifier = Modifier.size(26.dp).clip(CircleShape).background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        b.pillText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (b.runs == 4 || b.runs == 6) StadiumObsidian else FloodlightWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Innings Break Overlay
            if (matchState.phase == MatchPhase.INNINGS_BREAK) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(18.dp),
                    color = StadiumGlassStrong,
                    border = BorderStroke(1.5.dp, BroadcastGold)
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("INNINGS BREAK", style = MaterialTheme.typography.displayMedium, color = BroadcastGold)
                        matchState.activeInnings?.let { inv ->
                            Text("${inv.battingTeam.name}: ${inv.runs}/${inv.wickets} (${inv.oversText})", style = MaterialTheme.typography.headlineMedium, color = FloodlightWhite)
                            Text("Target to win: ${inv.runs + 1}", style = MaterialTheme.typography.bodyLarge, color = TurfEmerald)
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onNextInnings,
                            modifier = Modifier.testTag("start_next_innings_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                        ) {
                            Icon(Icons.Default.FastForward, contentDescription = "Next innings")
                            Spacer(Modifier.width(6.dp))
                            Text("START CHASE")
                        }
                    }
                }
            }

            // Match Over Summary + Scorecard + Highlights
            if (matchState.phase == MatchPhase.MATCH_OVER) {
                MatchOverModal(matchState = matchState, onQuitToHub = onQuitToHub)
            }

            // Pause Menu
            if (matchState.isPaused) {
                Surface(
                    modifier = Modifier.align(Alignment.Center).width(320.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = StadiumGlassStrong,
                    border = BorderStroke(1.5.dp, StadiumBorder)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MATCH PAUSED", style = MaterialTheme.typography.headlineLarge, color = FloodlightWhite)
                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier.fillMaxWidth().testTag("resume_match_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume")
                            Spacer(Modifier.width(6.dp))
                            Text("RESUME")
                        }
                        OutlinedButton(onClick = { onTogglePause(); onCycleCommentary() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Commentary: ${settings.commentaryLanguage.label}", color = FloodlightWhite)
                        }
                        OutlinedButton(onClick = { onTogglePause(); onCycleCamera() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Camera: ${settings.cameraMode.label}", color = FloodlightWhite)
                        }
                        OutlinedButton(onClick = onQuitToHub, modifier = Modifier.fillMaxWidth().testTag("quit_to_hub_btn")) {
                            Text("QUIT TO HOME HUB", color = SeamCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrsRow(label: String, value: String, red: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedMist)
        Text(value, style = MaterialTheme.typography.labelLarge, color = if (red) SeamCrimson else TurfEmerald)
    }
}

@Composable
private fun MatchOverModal(matchState: MatchState, onQuitToHub: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val allHighlights = matchState.inningsList.flatMap { it.allBalls }.filter { it.isWicket || it.runs >= 4 }

    Box(modifier = Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.86f).fillMaxHeight(0.84f),
            shape = RoundedCornerShape(18.dp),
            color = StadiumGlassStrong,
            border = BorderStroke(1.5.dp, BroadcastGold)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(matchState.resultSummary.uppercase(), style = MaterialTheme.typography.headlineLarge, color = BroadcastGold)
                        Text("Player of the Match: ${matchState.playerOfTheMatch}", style = MaterialTheme.typography.bodyMedium, color = TurfEmerald)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip("Scorecard", selected = tab == 0) { tab = 0 }
                        PillChip("Highlights (${allHighlights.size})", selected = tab == 1) { tab = 1 }
                        Button(
                            onClick = onQuitToHub,
                            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                        ) { Text("HOME") }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (tab == 0) {
                    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchState.inningsList.forEach { inv ->
                            item {
                                Text("${inv.battingTeam.name}: ${inv.runs}/${inv.wickets} (${inv.oversText})", style = MaterialTheme.typography.titleLarge, color = FloodlightWhite)
                            }
                            items(inv.batters.filter { it.balls > 0 || it.isOut }) { b ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${b.player.name} (${b.outText})", style = MaterialTheme.typography.bodyMedium, color = MutedMist)
                                    Text("${b.runs} (${b.balls})  4s:${b.fours}  6s:${b.sixes}", style = MaterialTheme.typography.labelMedium, color = FloodlightWhite)
                                }
                            }
                        }
                    }
                } else {
                    if (allHighlights.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No boundaries or wickets recorded this match.", color = MutedMist)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allHighlights) { h ->
                                Surface(shape = RoundedCornerShape(8.dp), color = StadiumSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${h.overNumber}.${h.ballInOver}  ${h.commentaryEn}", style = MaterialTheme.typography.bodyMedium, color = FloodlightWhite, modifier = Modifier.weight(1f))
                                        Text(h.pillText, style = MaterialTheme.typography.titleLarge, color = if (h.isWicket) SeamCrimson else BroadcastGold)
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
