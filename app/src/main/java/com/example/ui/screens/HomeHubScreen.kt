package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.AppScreen
import com.example.core.model.CommentaryLanguage
import com.example.core.model.CricketPlayer
import com.example.core.model.GameMode
import com.example.core.model.GraphicsSettings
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
fun LoadingScreen() {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_stadium_hero_1798354742443) else null
    val inf = rememberInfiniteTransition(label = "boot")
    val pulse by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(modifier = Modifier.fillMaxSize().background(StadiumObsidian)) {
        AsyncImage(
            model = R.drawable.img_stadium_hero_1798354742443,
            contentDescription = "Stadium hero backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x990A111F), Color(0xCC0A111F), StadiumObsidian)
                    )
                )
        )
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = TurfEmerald.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.6f))
            ) {
                Text(
                    "NATIVE 3D ENGINE • GLES 3.0",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = TurfEmerald
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "STRIKE 3D CRICKET",
                style = MaterialTheme.typography.displayLarge,
                color = FloodlightWhite
            )
            Text(
                "Initializing Stadium Lighting, Pitch Physics & Audio",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedMist
            )
            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(
                progress = { pulse },
                modifier = Modifier.width(260.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = BroadcastGold,
                trackColor = StadiumSurfaceHigh
            )
        }
    }
}

private data class HubTile(
    val mode: GameMode,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun HomeHubScreen(
    heroPlayer: CricketPlayer,
    settings: GraphicsSettings,
    isSignedIn: Boolean,
    userDisplayName: String?,
    onOpenMode: (GameMode) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onCycleCommentary: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_stadium_hero_1798354742443) else null
    val tiles = listOf(
        HubTile(GameMode.QUICK_MATCH, "T20 • ODI • Test", Icons.Default.SportsCricket, TurfEmerald),
        HubTile(GameMode.ONLINE, "Live Rooms • PvP", Icons.Default.Wifi, Color(0xFF38BDF8)),
        HubTile(GameMode.IPL_MODE, "Franchise League", Icons.Default.EmojiEvents, BroadcastGold),
        HubTile(GameMode.WORLD_CUP, "Global Cup Bracket", Icons.Default.Public, Color(0xFFA78BFA)),
        HubTile(GameMode.TOURNAMENT, "Knockout Series", Icons.Default.Groups, Color(0xFFF97316)),
        HubTile(GameMode.CAREER, "Stats & XP Upgrades", Icons.Default.Star, Color(0xFFFACC15)),
        HubTile(GameMode.PRACTICE, "Net Timing Session", Icons.Default.SportsCricket, Color(0xFF2DD4BF)),
        HubTile(GameMode.OFFLINE, "Local AI Match", Icons.Default.WifiOff, Color(0xFF94A3B8))
    )

    Box(modifier = Modifier.fillMaxSize().background(StadiumObsidian)) {
        AsyncImage(
            model = R.drawable.img_stadium_hero_1798354742443,
            contentDescription = "Night cricket stadium hero",
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xF00A111F), Color(0xCC0A111F), Color(0x990A111F))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top broadcast strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(TurfEmerald, BroadcastGold))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.SportsCricket,
                            contentDescription = "App emblem",
                            tint = StadiumObsidian,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "STRIKE 3D CRICKET",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FloodlightWhite
                        )
                        Text(
                            "${heroPlayer.name} • LV ${heroPlayer.stats.level} • ${settings.preset.label.uppercase()} GFX",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedMist
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Commentary toggle chip
                    Surface(
                        modifier = Modifier
                            .testTag("commentary_toggle_btn")
                            .clickable(onClick = onCycleCommentary),
                        shape = RoundedCornerShape(10.dp),
                        color = StadiumGlass,
                        border = BorderStroke(1.dp, StadiumBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.RecordVoiceOver,
                                contentDescription = "Commentary language",
                                tint = if (settings.commentaryLanguage == CommentaryLanguage.OFF) MutedMist else BroadcastGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                settings.commentaryLanguage.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = FloodlightWhite
                            )
                        }
                    }

                    // Customize player button
                    Surface(
                        modifier = Modifier
                            .testTag("customize_nav_btn")
                            .clickable { onNavigate(AppScreen.CUSTOMIZE) },
                        shape = RoundedCornerShape(10.dp),
                        color = StadiumGlass,
                        border = BorderStroke(1.dp, StadiumBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Brush, contentDescription = "Customize player", tint = TurfEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Customize", style = MaterialTheme.typography.labelMedium, color = FloodlightWhite)
                        }
                    }

                    // Cloud account badge
                    Surface(
                        modifier = Modifier
                            .testTag("online_account_btn")
                            .clickable { onNavigate(AppScreen.ONLINE_LOBBY) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSignedIn) TurfEmerald.copy(alpha = 0.22f) else StadiumGlass,
                        border = BorderStroke(1.dp, if (isSignedIn) TurfEmerald else StadiumBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "Account status",
                                tint = if (isSignedIn) TurfEmerald else MutedMist,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isSignedIn) (userDisplayName?.substringBefore(' ') ?: "Cloud") else "Sign In",
                                style = MaterialTheme.typography.labelMedium,
                                color = FloodlightWhite,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = { onNavigate(AppScreen.GRAPHICS_SETTINGS) },
                        modifier = Modifier
                            .testTag("settings_nav_btn")
                            .background(StadiumGlass, RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Graphics and audio settings", tint = FloodlightWhite)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Main asymmetric split: Left featured Play Now + career card, Right 4x2 game mode grid
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Featured Quick Match card
                Surface(
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .testTag("featured_play_card")
                        .clickable { onOpenMode(GameMode.QUICK_MATCH) },
                    shape = RoundedCornerShape(16.dp),
                    color = StadiumGlass,
                    border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.65f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val sunsetPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_cricket_sunset_1798354742583) else null
                        AsyncImage(
                            model = R.drawable.img_cricket_sunset_1798354742583,
                            contentDescription = "Featured match banner",
                            placeholder = sunsetPainter,
                            error = sunsetPainter,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x440A111F), Color(0xCC0A111F), Color(0xF50A111F))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SeamCrimson
                            ) {
                                Text(
                                    "LIVE MATCH • 3D BROADCAST",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FloodlightWhite
                                )
                            }
                            Column {
                                Text(
                                    "PLAY NOW",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = FloodlightWhite
                                )
                                Text(
                                    "Swipe batting, swing & spin bowling, DRS Hawk-Eye & Hindi/English commentary.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TurfEmerald
                                ) {
                                    Text(
                                        "START QUICK MATCH",
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StadiumObsidian
                                    )
                                }
                            }
                        }
                    }
                }

                // Game Mode Grid (4 x 2 in landscape)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(0.64f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(tiles, key = { it.mode.name }) { tile ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .testTag("mode_tile_${tile.mode.name.lowercase()}")
                                .clickable { onOpenMode(tile.mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = StadiumGlass,
                            border = BorderStroke(1.dp, StadiumBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tile.accent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tile.icon, contentDescription = tile.mode.label, tint = tile.accent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tile.mode.label,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FloodlightWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        tile.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedMist,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = tile.accent.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        tile.mode.badge,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tile.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
