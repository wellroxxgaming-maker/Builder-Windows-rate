package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MintCinnamonScheme = darkColorScheme(
    primary = MintEmerald,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF182611),
    onPrimaryContainer = Color.White,
    secondary = Color.White,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1E2229),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFD4D4D8),
    onTertiary = Color.Black,
    background = ObsidianBase,
    onBackground = TextPrimary,
    surface = GraphiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonPanel,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = BroadcastCoral,
    onError = Color.White
)

private val PureMonochromeScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF1F2329),
    onPrimaryContainer = Color.White,
    secondary = MintEmerald,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF182611),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFA1A1AA),
    onTertiary = Color.Black,
    background = ObsidianBase,
    onBackground = TextPrimary,
    surface = GraphiteSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonPanel,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = BroadcastCoral,
    onError = Color.White
)

val WellRoxxShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun WellRoxxTheme(
    useWindowsCyanAccent: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (useWindowsCyanAccent) PureMonochromeScheme else MintCinnamonScheme

    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = WellRoxxShapes,
        content = content
    )
}
