package com.mixplayer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AccentPreset(val label: String, val primary: Color, val secondary: Color) {
    ELECTRIC_PURPLE("Electric Purple", Color(0xFF9B5CFF), Color(0xFF00E5FF)),
    CYBER_CYAN("Cyber Cyan", Color(0xFF00E5FF), Color(0xFF9B5CFF)),
    CINEMA_CRIMSON("Cinema Crimson", Color(0xFFFF3B5C), Color(0xFF00D4FF)),
    AURORA_EMERALD("Aurora Emerald", Color(0xFF00E6A8), Color(0xFF7C4DFF))
}

@Composable
fun MixPlayerTheme(
    accentPreset: AccentPreset = AccentPreset.ELECTRIC_PURPLE,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentPreset.primary,
        onPrimary = Color(0xFF050508),
        secondary = accentPreset.secondary,
        onSecondary = Color(0xFF050508),
        background = Color(0xFF000000),      // Pure AMOLED black
        onBackground = Color(0xFFF5F7FA),
        surface = Color(0xFF111318),         // Deep charcoal surface
        onSurface = Color(0xFFF5F7FA),
        surfaceVariant = Color(0xFF1B1F2A),  // Elevated charcoal
        onSurfaceVariant = Color(0xFF9AA3B5)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
