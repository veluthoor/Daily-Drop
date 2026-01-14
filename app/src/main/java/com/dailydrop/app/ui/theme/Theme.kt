package com.dailydrop.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Poop-themed color palette - playful browns and yellows!
private val PoopBrown = Color(0xFF8B4513)        // Rich chocolate brown
private val GoldenYellow = Color(0xFFFFD700)     // Bright golden yellow
private val AmberOrange = Color(0xFFFFA500)      // Warm amber accent
private val CreamBackground = Color(0xFFFFF8DC)  // Soft cream background
private val TanSurface = Color(0xFFD2B48C)       // Light tan for surfaces
private val DarkBrown = Color(0xFF654321)        // Dark brown for contrast
private val LightYellow = Color(0xFFFFF9E6)      // Very light yellow

private val LightColorScheme = lightColorScheme(
    primary = PoopBrown,
    onPrimary = Color.White,
    primaryContainer = TanSurface,
    onPrimaryContainer = DarkBrown,

    secondary = GoldenYellow,
    onSecondary = DarkBrown,
    secondaryContainer = LightYellow,
    onSecondaryContainer = DarkBrown,

    tertiary = AmberOrange,
    onTertiary = Color.White,

    background = CreamBackground,
    onBackground = DarkBrown,

    surface = TanSurface,
    onSurface = DarkBrown,

    surfaceVariant = LightYellow,
    onSurfaceVariant = PoopBrown,

    outline = PoopBrown,
)

@Composable
fun DailyDropTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
