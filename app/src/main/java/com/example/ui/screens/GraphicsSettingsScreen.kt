package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.CameraMode
import com.example.core.model.CommentaryLanguage
import com.example.core.model.GraphicsPreset
import com.example.core.model.GraphicsSettings
import com.example.ui.theme.BroadcastGold
import com.example.ui.theme.FloodlightWhite
import com.example.ui.theme.MutedMist
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumGlass
import com.example.ui.theme.StadiumObsidian
import com.example.ui.theme.TurfEmerald

@Composable
fun GraphicsSettingsScreen(
    settings: GraphicsSettings,
    onApplyPreset: (GraphicsPreset) -> Unit,
    onUpdateSettings: (GraphicsSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FloodlightWhite)
            }
            Text("GRAPHICS & AUDIO SETTINGS", style = MaterialTheme.typography.headlineLarge, color = FloodlightWhite)
            Spacer(Modifier.width(12.dp))
            Text("Tuned for 6 GB RAM Android devices", style = MaterialTheme.typography.labelMedium, color = TurfEmerald)
        }

        Spacer(Modifier.height(10.dp))

        // Four Graphics Presets
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GraphicsPreset.entries.forEach { preset ->
                val sel = settings.preset == preset
                Surface(
                    onClick = { onApplyPreset(preset) },
                    modifier = Modifier.weight(1f).testTag("gfx_preset_${preset.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) TurfEmerald.copy(alpha = 0.22f) else StadiumGlass,
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) TurfEmerald else StadiumBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(preset.label.uppercase(), style = MaterialTheme.typography.titleLarge, color = if (sel) TurfEmerald else FloodlightWhite)
                        Text("${(preset.resolutionScale * 100).toInt()}% • ${if (preset.targetFps == 0) "Auto" else "${preset.targetFps} FPS"}", style = MaterialTheme.typography.labelSmall, color = MutedMist)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Left: Graphics Controls
            Surface(
                modifier = Modifier.weight(0.54f).fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                color = StadiumGlass,
                border = BorderStroke(1.dp, StadiumBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Resolution Scale", style = MaterialTheme.typography.titleMedium, color = FloodlightWhite)
                        Text("${(settings.resolutionScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = BroadcastGold)
                    }
                    Slider(
                        value = settings.resolutionScale,
                        onValueChange = { onUpdateSettings(settings.copy(resolutionScale = it)) },
                        valueRange = 0.65f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = TurfEmerald, activeTrackColor = TurfEmerald)
                    )

                    OptionGroup("SHADOWS", listOf(0 to "Off", 1 to "Blob", 2 to "Low", 3 to "High"), settings.shadowQuality) {
                        onUpdateSettings(settings.copy(shadowQuality = it))
                    }
                    OptionGroup("CROWD QUALITY", listOf(0 to "Minimal", 1 to "Low", 2 to "Medium", 3 to "High"), settings.crowdQuality) {
                        onUpdateSettings(settings.copy(crowdQuality = it))
                    }
                    OptionGroup("TEXTURE QUALITY", listOf(512 to "512px", 1024 to "1024px", 2048 to "2048px"), settings.textureQuality) {
                        onUpdateSettings(settings.copy(textureQuality = it))
                    }
                    OptionGroup("ANTI-ALIASING", listOf(0 to "Off", 2 to "MSAA 2x", 4 to "MSAA 4x"), settings.antiAliasing) {
                        onUpdateSettings(settings.copy(antiAliasing = it))
                    }
                    OptionGroup("FRAME RATE CAP", listOf(30 to "30 FPS", 45 to "45 FPS", 60 to "60 FPS", 0 to "Auto"), settings.targetFps) {
                        onUpdateSettings(settings.copy(targetFps = it))
                    }
                }
            }

            // Right: Audio, Commentary & Camera
            Surface(
                modifier = Modifier.weight(0.46f).fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                color = StadiumGlass,
                border = BorderStroke(1.dp, StadiumBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OptionGroup(
                        "COMMENTARY LANGUAGE",
                        CommentaryLanguage.entries.map { it to it.label },
                        settings.commentaryLanguage
                    ) { onUpdateSettings(settings.copy(commentaryLanguage = it)) }

                    OptionGroup(
                        "DEFAULT CAMERA",
                        CameraMode.entries.map { it to it.label },
                        settings.cameraMode
                    ) { onUpdateSettings(settings.copy(cameraMode = it)) }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Stadium & Bat SFX", style = MaterialTheme.typography.titleMedium, color = FloodlightWhite)
                        Switch(checked = settings.sfxEnabled, onCheckedChange = { onUpdateSettings(settings.copy(sfxEnabled = it)) })
                    }
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) },
                        colors = SliderDefaults.colors(thumbColor = BroadcastGold, activeTrackColor = BroadcastGold)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Haptic Feedback", style = MaterialTheme.typography.titleMedium, color = FloodlightWhite)
                        Switch(checked = settings.hapticsEnabled, onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> OptionGroup(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MutedMist)
        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, label) ->
                PillChip(label, selected = value == selected) { onSelect(value) }
            }
        }
    }
}
