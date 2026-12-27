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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.DefaultTeams
import com.example.core.gl.CricketGlSurface
import com.example.core.model.BatWood
import com.example.core.model.BattingHand
import com.example.core.model.BowlingStyle
import com.example.core.model.CricketPlayer
import com.example.core.model.CricketTeam
import com.example.core.model.GraphicsSettings
import com.example.core.model.HairStyle
import com.example.ui.theme.BroadcastGold
import com.example.ui.theme.FloodlightWhite
import com.example.ui.theme.MutedMist
import com.example.ui.theme.SeamCrimson
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumGlass
import com.example.ui.theme.StadiumObsidian
import com.example.ui.theme.StadiumSurfaceHigh
import com.example.ui.theme.TurfEmerald

@Composable
fun CustomizationScreen(
    heroPlayer: CricketPlayer,
    customTeams: List<CricketTeam>,
    settings: GraphicsSettings,
    onSavePlayer: (CricketPlayer) -> Unit,
    onCreateTeam: (name: String, code: String, primary: Long, secondary: Long, accent: Long, stadium: String, squad: List<String>) -> Unit,
    onDeleteTeam: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var tab by remember { mutableIntStateOf(0) }
    var draft by remember(heroPlayer) { mutableStateOf(heroPlayer) }
    var turntableAngle by remember { mutableFloatStateOf(0.25f) }
    var savedBanner by remember { mutableStateOf(false) }

    // Team builder state
    var teamName by remember { mutableStateOf("Apex Strikers") }
    var teamCode by remember { mutableStateOf("APX") }
    var teamPrimary by remember { mutableStateOf(0xFF0EA5E9L) }
    var teamStadium by remember { mutableStateOf(DefaultTeams.stadiums.first()) }

    val skinTones = listOf(0xFFF1C7A8L, 0xFFE0AC86L, 0xFFC68652L, 0xFF9C5F38L, 0xFF6B3E26L)
    val hairColors = listOf(0xFF151210L, 0xFF3E2723L, 0xFF795548L, 0xFFC59B56L, 0xFF94A3B8L)
    val kitColors = listOf(0xFF1D4ED8L, 0xFF15803DL, 0xFFDC2626L, 0xFFF59E0BL, 0xFF7C3AEDL, 0xFF0EA5E9L)
    val shoeColors = listOf(0xFFF8FAFC, 0xFF22C55EL, 0xFFF59E0BL, 0xFFEF4444L, 0xFF1E293BL)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("customize_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FloodlightWhite)
                }
                Text("PLAYER & TEAM STUDIO", style = MaterialTheme.typography.headlineLarge, color = FloodlightWhite)
                Spacer(Modifier.width(14.dp))
                PillChip("Player 3D", selected = tab == 0) { tab = 0 }
                Spacer(Modifier.width(6.dp))
                PillChip("Custom Teams (${customTeams.size})", selected = tab == 1) { tab = 1 }
            }
            if (tab == 0) {
                Button(
                    onClick = {
                        onSavePlayer(draft)
                        savedBanner = true
                    },
                    modifier = Modifier.testTag("save_player_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Save player")
                    Spacer(Modifier.width(4.dp))
                    Text(if (savedBanner) "SAVED" else "SAVE PLAYER")
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (tab == 0) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Live 3D Player Turntable
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(StadiumGlass)
                ) {
                    CricketGlSurface(
                        modifier = Modifier.fillMaxSize(),
                        matchState = null,
                        graphicsSettings = settings,
                        isCustomizationPreview = true,
                        previewPlayer = draft,
                        previewTeamPrimaryHex = draft.appearance.jerseyAccentHex,
                        previewTeamSecondaryHex = 0xFF0F172AL,
                        previewTurntableAngle = turntableAngle,
                        onTurntableDrag = { delta -> turntableAngle += delta }
                    )
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = StadiumGlass,
                        border = BorderStroke(1.dp, StadiumBorder)
                    ) {
                        Text(
                            "DRAG TO ROTATE 3D MODEL",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastGold
                        )
                    }
                }

                // Controls panel
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it.take(28)); savedBanner = false },
                        label = { Text("Player Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("player_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BattingHand.entries.forEach { hand ->
                            PillChip(hand.label, selected = draft.battingHand == hand) {
                                draft = draft.copy(battingHand = hand); savedBanner = false
                            }
                        }
                        BowlingStyle.entries.forEach { bs ->
                            PillChip(bs.label, selected = draft.bowlingStyle == bs) {
                                draft = draft.copy(bowlingStyle = bs); savedBanner = false
                            }
                        }
                    }

                    ColorSwatchRow("SKIN TONE", skinTones, draft.appearance.skinToneHex) { c ->
                        draft = draft.copy(appearance = draft.appearance.copy(skinToneHex = c)); savedBanner = false
                    }
                    ColorSwatchRow("HAIR COLOR", hairColors, draft.appearance.hairColorHex) { c ->
                        draft = draft.copy(appearance = draft.appearance.copy(hairColorHex = c)); savedBanner = false
                    }
                    Column {
                        Text("HAIRSTYLE", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HairStyle.entries) { hs ->
                                PillChip(hs.label, selected = draft.appearance.hairStyle == hs) {
                                    draft = draft.copy(appearance = draft.appearance.copy(hairStyle = hs)); savedBanner = false
                                }
                            }
                        }
                    }
                    ColorSwatchRow("KIT COLOR", kitColors, draft.appearance.jerseyAccentHex) { c ->
                        draft = draft.copy(appearance = draft.appearance.copy(jerseyAccentHex = c)); savedBanner = false
                    }
                    Column {
                        Text("CRICKET BAT", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BatWood.entries) { bw ->
                                PillChip(bw.label, selected = draft.appearance.batWood == bw) {
                                    draft = draft.copy(appearance = draft.appearance.copy(batWood = bw)); savedBanner = false
                                }
                            }
                        }
                    }
                    ColorSwatchRow("SHOES", shoeColors, draft.appearance.shoeColorHex) { c ->
                        draft = draft.copy(appearance = draft.appearance.copy(shoeColorHex = c)); savedBanner = false
                    }
                    ColorSwatchRow("GLOVES", shoeColors, draft.appearance.gloveColorHex) { c ->
                        draft = draft.copy(appearance = draft.appearance.copy(gloveColorHex = c)); savedBanner = false
                    }
                }
            }
        } else {
            // Custom Team Builder
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(0.5f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CREATE NEW TEAM", style = MaterialTheme.typography.titleLarge, color = TurfEmerald)
                    OutlinedTextField(
                        value = teamName,
                        onValueChange = { teamName = it.take(24) },
                        label = { Text("Team Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = teamCode,
                        onValueChange = { teamCode = it.uppercase().take(3) },
                        label = { Text("Short Code (3 letters)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ColorSwatchRow("PRIMARY KIT", kitColors, teamPrimary) { teamPrimary = it }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DefaultTeams.stadiums) { st ->
                            PillChip(st, selected = teamStadium == st) { teamStadium = st }
                        }
                    }
                    Button(
                        onClick = {
                            val defaultSquad = (1..11).map { "${teamCode.ifBlank { "XI" }} Player $it" }
                            onCreateTeam(teamName, teamCode, teamPrimary, 0xFF0F172AL, 0xFFF59E0BL, teamStadium, defaultSquad)
                        },
                        modifier = Modifier.testTag("create_team_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = StadiumObsidian)
                    ) { Text("SAVE CUSTOM TEAM") }
                }
                Column(modifier = Modifier.weight(0.5f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SAVED TEAMS", style = MaterialTheme.typography.titleLarge, color = BroadcastGold)
                    if (customTeams.isEmpty()) {
                        Text("No custom teams created yet. Build your franchise XI!", color = MutedMist)
                    } else {
                        customTeams.forEach { t ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StadiumSurfaceHigh,
                                border = BorderStroke(1.dp, StadiumBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(Color(t.primaryColorHex)))
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text("${t.name} (${t.shortCode})", style = MaterialTheme.typography.titleMedium, color = FloodlightWhite)
                                            Text(t.stadiumName, style = MaterialTheme.typography.bodyMedium, color = MutedMist)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteTeam(t.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete custom team", tint = SeamCrimson)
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
private fun ColorSwatchRow(title: String, palette: List<Long>, selected: Long, onSelect: (Long) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MutedMist)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.forEach { hex ->
                val isSel = hex == selected
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSel) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(TurfEmerald))
                    }
                }
            }
        }
    }
}
