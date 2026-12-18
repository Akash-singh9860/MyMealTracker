package com.app.mycaloriecounter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = Green80,
    onPrimary = Color(0xFF003826),
    primaryContainer = GreenContainerDark,
    onPrimaryContainer = Color(0xFFBFF2DA),
    secondary = Color(0xFFA9CFBD),
    background = Color(0xFF0D1311),
    onBackground = Color(0xFFE2E9E5),
    surface = Color(0xFF151C19),
    onSurface = Color(0xFFE2E9E5),
    surfaceVariant = Color(0xFF26312D),
    onSurfaceVariant = Color(0xFFB4C2BB),
    surfaceContainerLow = Color(0xFF151C19),
    surfaceContainer = Color(0xFF1B2421),
    surfaceContainerHigh = Color(0xFF212B27),
    outline = Color(0xFF52615A),
    error = Color(0xFFFF8A80),
)

private val LightColorScheme = lightColorScheme(
    primary = Green40,
    onPrimary = Color.White,
    primaryContainer = GreenContainerLight,
    onPrimaryContainer = Color(0xFF00382A),
    secondary = Color(0xFF4A6459),
    background = Color(0xFFF4F7F5),
    onBackground = Color(0xFF161D1A),
    surface = Color.White,
    onSurface = Color(0xFF161D1A),
    surfaceVariant = Color(0xFFE4EBE7),
    onSurfaceVariant = Color(0xFF4A5751),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEEF3F0),
    surfaceContainerHigh = Color(0xFFE8EEEB),
    outline = Color(0xFF9AA8A1),
    error = Color(0xFFC9302C),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MyCalorieCounterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
