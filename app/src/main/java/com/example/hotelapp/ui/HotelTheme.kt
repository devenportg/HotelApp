package com.example.hotelapp.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HotelPalette = lightColorScheme(
    primary = Color(0xFF31594B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDEAE2),
    onPrimaryContainer = Color(0xFF19372D),
    secondary = Color(0xFF8A6840),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0E5D4),
    onSecondaryContainer = Color(0xFF3A2B18),
    tertiary = Color(0xFF526A62),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F5F1),
    onBackground = Color(0xFF202923),
    surface = Color(0xFFFFFEFC),
    onSurface = Color(0xFF202923),
    surfaceVariant = Color(0xFFE9ECE7),
    onSurfaceVariant = Color(0xFF4B5750),
    outline = Color(0xFF9DAAA0),
    outlineVariant = Color(0xFFD7DDD7),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
)

private val HotelShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
)

@Composable
fun HotelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HotelPalette,
        shapes = HotelShapes,
        content = content,
    )
}
