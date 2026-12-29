package com.mixplayer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class AccentPreset(val label: String, val primary: Color, val secondary: Color) {
    ELECTRIC_PURPLE("Electric Purple", Color(0xFF9B5CFF), Color(0xFF00E5FF)),
    CYBER_CYAN("Cyber Cyan", Color(0xFF00E5FF), Color(0xFF9B5CFF)),
    CINEMA_CRIMSON("Cinema Crimson", Color(0xFFFF3B5C), Color(0xFF00D4FF)),
    AURORA_EMERALD("Aurora Emerald", Color(0xFF00E6A8), Color(0xFF7C4DFF))
}

private val LuxuryTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.35.sp
    )
)

@Composable
fun MixPlayerTheme(
    accentPreset: AccentPreset = AccentPreset.ELECTRIC_PURPLE,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentPreset.primary,
        onPrimary = Color(0xFF040407),
        secondary = accentPreset.secondary,
        onSecondary = Color(0xFF040407),
        background = Color(0xFF000000),      // Pure AMOLED black
        onBackground = Color(0xFFF6F8FC),
        surface = Color(0xFF0D0F16),         // Deep obsidian glass surface
        onSurface = Color(0xFFF6F8FC),
        surfaceVariant = Color(0xFF171B26),  // Elevated charcoal
        onSurfaceVariant = Color(0xFF98A2B8)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LuxuryTypography,
        content = content
    )
}
