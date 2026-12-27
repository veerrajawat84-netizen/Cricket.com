package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.DefaultTeams
import com.example.core.model.CricketTeam
import com.example.core.model.Difficulty
import com.example.core.model.GameMode
import com.example.core.model.MatchFormat
import com.example.core.model.PitchType
import com.example.core.model.TimeOfDay
import com.example.ui.theme.BroadcastGold
import com.example.ui.theme.FloodlightWhite
import com.example.ui.theme.MutedMist
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumGlass
import com.example.ui.theme.StadiumObsidian
import com.example.ui.theme.StadiumSurfaceHigh
import com.example.ui.theme.TurfEmerald

@Composable
fun PreMatchSetupScreen(
    mode: GameMode,
    teams: List<CricketTeam>,
    onBack: () -> Unit,
    onStartMatch: (
        format: MatchFormat,
        overs: Int,
        userTeam: CricketTeam,
        opponentTeam: CricketTeam,
        stadium: String,
        timeOfDay: TimeOfDay,
        pitchType: PitchType,
        difficulty: Difficulty
    ) -> Unit
) {
    BackHandler { onBack() }

    var format by remember { mutableStateOf(MatchFormat.T20) }
    var overs by remember { mutableIntStateOf(2) }
    var userTeam by remember { mutableStateOf(teams.first()) }
    var oppTeam by remember { mutableStateOf(teams.getOrElse(1) { teams.first() }) }
    var stadium by remember { mutableStateOf(DefaultTeams.stadiums.first()) }
    var timeOfDay by remember { mutableStateOf(TimeOfDay.NIGHT) }
    var pitchType by remember { mutableStateOf(PitchType.FLAT_BATTING) }
    var difficulty by remember { mutableStateOf(Difficulty.PRO) }

    val overOptions = when (format) {
        MatchFormat.T20 -> listOf(2, 5, 10, 20)
        MatchFormat.ODI -> listOf(5, 10, 20, 50)
        MatchFormat.TEST -> listOf(5, 10, 20, 90)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("prematch_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to hub", tint = FloodlightWhite)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    "${mode.label.uppercase()} SETUP",
                    style = MaterialTheme.typography.headlineLarge,
                    color = FloodlightWhite
                )
            }
            Button(
                onClick = { onStartMatch(format, overs, userTeam, oppTeam, stadium, timeOfDay, pitchType, difficulty) },
                modifier = Modifier.testTag("kickoff_match_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Start match")
                Spacer(Modifier.width(6.dp))
                Text("ENTER STADIUM", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Teams
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("YOUR TEAM", style = MaterialTheme.typography.labelLarge, color = TurfEmerald)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(teams, key = { "u_${it.id}" }) { t ->
                        TeamChip(t, selected = userTeam.id == t.id) {
                            userTeam = t
                            if (oppTeam.id == t.id) oppTeam = teams.firstOrNull { it.id != t.id } ?: t
                        }
                    }
                }

                Text("OPPONENT", style = MaterialTheme.typography.labelLarge, color = BroadcastGold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(teams.filter { it.id != userTeam.id }, key = { "o_${it.id}" }) { t ->
                        TeamChip(t, selected = oppTeam.id == t.id) { oppTeam = t }
                    }
                }

                // Matchup summary banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StadiumGlass,
                    border = BorderStroke(1.dp, StadiumBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(userTeam.name, style = MaterialTheme.typography.titleLarge, color = Color(userTeam.primaryColorHex))
                            Text(userTeam.shortCode, style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        }
                        Text("VS", style = MaterialTheme.typography.headlineMedium, color = BroadcastGold)
                        Column(horizontalAlignment = Alignment.End) {
                            Text(oppTeam.name, style = MaterialTheme.typography.titleLarge, color = Color(oppTeam.primaryColorHex))
                            Text(oppTeam.shortCode, style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        }
                    }
                }
            }

            // Right: Format, Overs, Time of Day, Pitch, Difficulty, Stadium
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectorRow("FORMAT", MatchFormat.entries, format, { it.label }) { f ->
                    format = f
                    overs = if (f == MatchFormat.T20) 2 else 5
                }
                SelectorRow("OVERS", overOptions, overs, { "$it ov" }) { overs = it }
                SelectorRow("TIME OF DAY", TimeOfDay.entries, timeOfDay, { it.label }) { timeOfDay = it }
                SelectorRow("PITCH", PitchType.entries, pitchType, { it.label }) { pitchType = it }
                SelectorRow("DIFFICULTY", Difficulty.entries, difficulty, { it.label }) { difficulty = it }
                Column {
                    Text("STADIUM", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DefaultTeams.stadiums) { st ->
                            PillChip(st, selected = stadium == st) { stadium = st }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamChip(team: CricketTeam, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(team.primaryColorHex).copy(alpha = 0.28f) else StadiumSurfaceHigh,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) TurfEmerald else StadiumBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(team.shortCode, style = MaterialTheme.typography.titleLarge, color = FloodlightWhite)
            Text(team.name, style = MaterialTheme.typography.bodyMedium, color = MutedMist)
        }
    }
}

@Composable
private fun <T> SelectorRow(
    title: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MutedMist)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(items) { item ->
                PillChip(labelOf(item), selected = item == selected) { onSelect(item) }
            }
        }
    }
}

@Composable
fun PillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) TurfEmerald else StadiumSurfaceHigh,
        border = BorderStroke(1.dp, if (selected) TurfEmerald else StadiumBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) StadiumObsidian else FloodlightWhite
            )
        }
    }
}
