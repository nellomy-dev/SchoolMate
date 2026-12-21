package com.schoolmate.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SchoolMateColors = darkColorScheme(
    primary = Color(0xFF9B7BFF),
    onPrimary = Color(0xFF1B0B4D),
    primaryContainer = Color(0xFF3B2A8C),
    onPrimaryContainer = Color(0xFFE6DEFF),
    secondary = Color(0xFFC0B4F5),
    onSecondary = Color(0xFF2A2150),
    secondaryContainer = Color(0xFF2B2A52),
    onSecondaryContainer = Color(0xFFE3DFFF),
    tertiary = Color(0xFF7FDBCA),
    background = Color(0xFF0E1224),
    onBackground = Color(0xFFE8EAF6),
    surface = Color(0xFF171B33),
    onSurface = Color(0xFFE8EAF6),
    surfaceVariant = Color(0xFF21264A),
    onSurfaceVariant = Color(0xFFB8BCDB),
    surfaceContainer = Color(0xFF141830),
    surfaceContainerHigh = Color(0xFF1B2040),
    outline = Color(0xFF6C7197),
    outlineVariant = Color(0xFF2C3260),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF3A0A10)
)

private val SchoolMateShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SchoolMateTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SchoolMateColors, shapes = SchoolMateShapes, content = content)
}
