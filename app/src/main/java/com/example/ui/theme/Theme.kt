package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BroadcastColorScheme = darkColorScheme(
    primary = TurfEmerald,
    onPrimary = StadiumObsidian,
    primaryContainer = TurfEmeraldDark,
    onPrimaryContainer = FloodlightWhite,
    secondary = BroadcastGold,
    onSecondary = StadiumObsidian,
    secondaryContainer = StadiumSurfaceHigh,
    onSecondaryContainer = BroadcastGoldSoft,
    tertiary = SkyCyan,
    onTertiary = StadiumObsidian,
    background = StadiumObsidian,
    onBackground = FloodlightWhite,
    surface = StadiumSlate,
    onSurface = FloodlightWhite,
    surfaceVariant = StadiumSurfaceHigh,
    onSurfaceVariant = MutedMist,
    error = SeamCrimson,
    onError = FloodlightWhite,
    outline = StadiumBorder
)

val BroadcastShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun StrikeCricketTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BroadcastColorScheme,
        typography = Typography,
        shapes = BroadcastShapes,
        content = content
    )
}
