package com.troika.philipsremote.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.troika.philipsremote.data.UiSettings

@Composable
fun AppTheme(s: UiSettings, content: @Composable () -> Unit) {
    val classic = s.design == 1
    val dark = classic || when (s.theme) { 0 -> true; 1 -> false; else -> isSystemInDarkTheme() }
    val accent = Color(s.accent)
    val primary = if (dark) accent else lerp(accent, Color.Black, 0.3f)
    val onPrimary = if (primary.luminance() > 0.5f) Color.Black else Color.White
    val scheme = when {
        classic -> darkColorScheme(
            primary = primary, onPrimary = onPrimary,
            background = Color(0xFF0A0A0B), onBackground = Color(0xFFEDEDED),
            surface = Color(0xFF141416), onSurface = Color(0xFFEDEDED),
            surfaceVariant = Color(0xFF232327), onSurfaceVariant = Color(0xFFB8B8BD),
            secondaryContainer = Color(0xFF2A2A2F), onSecondaryContainer = Color.White,
            outline = Color(0xFF3A3A40),
        )
        dark -> darkColorScheme(
            primary = primary, onPrimary = onPrimary,
            background = Color(0xFF111318), surface = Color(0xFF111318),
            surfaceVariant = Color(0xFF23262E), onSurfaceVariant = Color(0xFFC4C7D0),
        )
        else -> lightColorScheme(primary = primary, onPrimary = onPrimary)
    }
    val shapes = if (classic) Shapes(
        small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(14.dp),
    ) else Shapes(
        small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp),
    )
    MaterialTheme(colorScheme = scheme, shapes = shapes, content = content)
}
