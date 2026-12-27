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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.data.MatchRecordEntity
import com.example.core.engine.TournamentBracket
import com.example.core.model.CricketPlayer
import com.example.core.model.GameMode
import com.example.ui.theme.BroadcastGold
import com.example.ui.theme.FloodlightWhite
import com.example.ui.theme.MutedMist
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumGlass
import com.example.ui.theme.StadiumObsidian
import com.example.ui.theme.StadiumSurfaceHigh
import com.example.ui.theme.TurfEmerald

@Composable
fun CareerTournamentScreen(
    initialMode: GameMode,
    heroPlayer: CricketPlayer,
    tournament: TournamentBracket?,
    matchRecords: List<MatchRecordEntity>,
    onUpgradeAttribute: (String) -> Unit,
    onSimulateFixture: () -> Unit,
    onPlayTournamentMatch: () -> Unit,
    onResetTournament: (GameMode) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var tab by remember(initialMode) {
        mutableIntStateOf(if (initialMode == GameMode.CAREER) 0 else 1)
    }
    val trophyPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_trophy_arena_1798354742547) else null

    Box(modifier = Modifier.fillMaxSize().background(StadiumObsidian)) {
        AsyncImage(
            model = R.drawable.img_trophy_arena_1798354742547,
            contentDescription = "Championship trophy arena",
            placeholder = trophyPainter,
            error = trophyPainter,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Color(0xEB0A111F), Color(0xDC0A111F), Color(0xEB0A111F))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("career_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FloodlightWhite)
                    }
                    Text(
                        if (tab == 0) "CAREER & STATS" else (tournament?.title?.uppercase() ?: "TOURNAMENT HUB"),
                        style = MaterialTheme.typography.headlineLarge,
                        color = FloodlightWhite
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip("Career Mode", selected = tab == 0) { tab = 0 }
                    PillChip("League & Cup", selected = tab == 1) { tab = 1 }
                    PillChip("History (${matchRecords.size})", selected = tab == 2) { tab = 2 }
                }
            }

            Spacer(Modifier.height(10.dp))

            when (tab) {
                0 -> {
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Left: Player stats card
                        Surface(
                            modifier = Modifier.weight(0.48f).fillMaxHeight(),
                            shape = RoundedCornerShape(14.dp),
                            color = StadiumGlass,
                            border = BorderStroke(1.dp, BroadcastGold.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("${heroPlayer.name}  •  LVL ${heroPlayer.stats.level}", style = MaterialTheme.typography.headlineMedium, color = BroadcastGold)
                                Text("${heroPlayer.role.label} • ${heroPlayer.battingHand.label} • ${heroPlayer.bowlingStyle.label}", style = MaterialTheme.typography.bodyMedium, color = MutedMist)
                                Spacer(Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatTile("RUNS", "${heroPlayer.stats.runs}", TurfEmerald)
                                    StatTile("WKTS", "${heroPlayer.stats.wickets}", SkyCyan)
                                    StatTile("SR", "%.1f".format(heroPlayer.stats.strikeRate), BroadcastGold)
                                    StatTile("BEST", "${heroPlayer.stats.highScore}", FloodlightWhite)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatTile("MATCHES", "${heroPlayer.stats.matches}", FloodlightWhite)
                                    StatTile("4s / 6s", "${heroPlayer.stats.fours}/${heroPlayer.stats.sixes}", TurfEmerald)
                                    StatTile("ECON", "%.1f".format(heroPlayer.stats.economy), SkyCyan)
                                    StatTile("XP", "${heroPlayer.stats.xp}", BroadcastGold)
                                }
                            }
                        }

                        // Right: Attribute Upgrades
                        Surface(
                            modifier = Modifier.weight(0.52f).fillMaxHeight(),
                            shape = RoundedCornerShape(14.dp),
                            color = StadiumGlass,
                            border = BorderStroke(1.dp, StadiumBorder)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("UPGRADE ATTRIBUTES (80 XP EACH)", style = MaterialTheme.typography.titleLarge, color = TurfEmerald)
                                UpgradeRow("Batting Timing", heroPlayer.battingRating, heroPlayer.stats.xp >= 80) { onUpgradeAttribute("batting") }
                                UpgradeRow("Shot Power", heroPlayer.powerRating, heroPlayer.stats.xp >= 80) { onUpgradeAttribute("power") }
                                UpgradeRow("Swing & Spin", heroPlayer.bowlingRating, heroPlayer.stats.xp >= 80) { onUpgradeAttribute("bowling") }
                                UpgradeRow("Fielding Agility", heroPlayer.fieldingRating, heroPlayer.stats.xp >= 80) { onUpgradeAttribute("fielding") }
                            }
                        }
                    }
                }
                1 -> {
                    if (tournament == null) {
                        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text("Choose a league or knockout cup to begin", style = MaterialTheme.typography.headlineMedium, color = FloodlightWhite)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { onResetTournament(GameMode.IPL_MODE) }) { Text("Start IPL League") }
                                Button(onClick = { onResetTournament(GameMode.WORLD_CUP) }) { Text("Start World Cup") }
                                Button(onClick = { onResetTournament(GameMode.TOURNAMENT) }) { Text("Start Knockout") }
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Points Table
                            Surface(
                                modifier = Modifier.weight(0.52f).fillMaxHeight(),
                                shape = RoundedCornerShape(14.dp),
                                color = StadiumGlass,
                                border = BorderStroke(1.dp, StadiumBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("POINTS TABLE", style = MaterialTheme.typography.titleLarge, color = BroadcastGold)
                                        Text("P   W   L   PTS   NRR", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                                    }
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(tournament.standings) { r ->
                                            Surface(shape = RoundedCornerShape(8.dp), color = StadiumSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("${r.shortCode}  ${r.teamName}", style = MaterialTheme.typography.bodyMedium, color = FloodlightWhite)
                                                    Text(
                                                        "${r.played}   ${r.won}   ${r.lost}    ${r.points}   %+.2f".format(r.nrr),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = TurfEmerald
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (tournament.championName.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text("CHAMPION: ${tournament.championName.uppercase()}", style = MaterialTheme.typography.headlineMedium, color = BroadcastGold)
                                    }
                                }
                            }

                            // Fixtures & actions
                            Column(modifier = Modifier.weight(0.48f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onPlayTournamentMatch,
                                        modifier = Modifier.weight(1f).testTag("play_cup_match_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Play")
                                        Spacer(Modifier.width(4.dp))
                                        Text("PLAY MATCH")
                                    }
                                    OutlinedButton(onClick = onSimulateFixture, modifier = Modifier.testTag("sim_fixture_btn")) {
                                        Text("SIM NEXT", color = BroadcastGold)
                                    }
                                    IconButton(onClick = { onResetTournament(tournament.mode) }) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset tournament", tint = FloodlightWhite)
                                    }
                                }
                                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(tournament.fixtures.take(10), key = { it.id }) { fx ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = StadiumGlass, border = BorderStroke(1.dp, StadiumBorder), modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${fx.teamAShort} vs ${fx.teamBShort}", style = MaterialTheme.typography.labelLarge, color = FloodlightWhite)
                                                Text(
                                                    if (fx.winnerShort.isEmpty()) "Upcoming" else "Won: ${fx.winnerShort} (${fx.scoreSummary})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (fx.winnerShort.isEmpty()) MutedMist else TurfEmerald
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (matchRecords.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Complete a match to build your local history archive.", color = MutedMist)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(matchRecords, key = { it.id }) { rec ->
                                Surface(shape = RoundedCornerShape(12.dp), color = StadiumGlass, border = BorderStroke(1.dp, StadiumBorder), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("${rec.teamA} ${rec.scoreA}  vs  ${rec.teamB} ${rec.scoreB}", style = MaterialTheme.typography.titleLarge, color = FloodlightWhite)
                                            Text("${rec.modeName} • ${rec.formatName} • MVP: ${rec.playerOfMatch}", style = MaterialTheme.typography.bodyMedium, color = MutedMist)
                                        }
                                        Text(rec.resultText, style = MaterialTheme.typography.labelLarge, color = TurfEmerald)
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

@Composable
private fun StatTile(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedMist)
    }
}

@Composable
private fun UpgradeRow(label: String, rating: Int, canAfford: Boolean, onUpgrade: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(label, style = MaterialTheme.typography.titleMedium, color = FloodlightWhite)
            Text("Rating: $rating / 99", style = MaterialTheme.typography.bodyMedium, color = MutedMist)
        }
        Button(
            onClick = onUpgrade,
            enabled = canAfford && rating < 99,
            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
        ) {
            Icon(Icons.Default.Upgrade, contentDescription = "Upgrade")
            Spacer(Modifier.width(4.dp))
            Text("+2")
        }
    }
}
