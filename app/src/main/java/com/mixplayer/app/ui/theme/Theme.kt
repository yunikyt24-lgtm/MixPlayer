package com.mixplayer.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val LocalIsLightTheme = compositionLocalOf { false }

enum class AccentPreset(
    val label: String,
    val primary: Color,
    val secondary: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val background: Color = Color(0xFF000000),
    val isLight: Boolean = false
) {
    ELECTRIC_PURPLE(
        label = "Electric Purple",
        primary = Color(0xFF9B5CFF),
        secondary = Color(0xFF00E5FF),
        surface = Color(0xFF0E0B18),
        surfaceVariant = Color(0xFF19142B)
    ),
    CYBER_CYAN(
        label = "Cyber Cyan",
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFF8B5CF6),
        surface = Color(0xFF081218),
        surfaceVariant = Color(0xFF10202A)
    ),
    CINEMA_CRIMSON(
        label = "Cinema Crimson",
        primary = Color(0xFFFF3B5C),
        secondary = Color(0xFFFF9E5C),
        surface = Color(0xFF160A0F),
        surfaceVariant = Color(0xFF241119)
    ),
    AURORA_EMERALD(
        label = "Aurora Emerald",
        primary = Color(0xFF00E6A8),
        secondary = Color(0xFF38BDF8),
        surface = Color(0xFF071310),
        surfaceVariant = Color(0xFF0F221D)
    ),
    IMPERIAL_GOLD(
        label = "Imperial Gold",
        primary = Color(0xFFF5C451),
        secondary = Color(0xFFFF9F43),
        surface = Color(0xFF141008),
        surfaceVariant = Color(0xFF221B0E)
    ),
    SOLAR_AMBER(
        label = "Solar Amber",
        primary = Color(0xFFFF7A1A),
        secondary = Color(0xFFFFD166),
        surface = Color(0xFF160D08),
        surfaceVariant = Color(0xFF26170F)
    ),
    ROYAL_COBALT(
        label = "Royal Cobalt",
        primary = Color(0xFF4D8BFF),
        secondary = Color(0xFF38F2FF),
        surface = Color(0xFF080E1B),
        surfaceVariant = Color(0xFF111C31)
    ),
    VELVET_ROSE(
        label = "Velvet Rose",
        primary = Color(0xFFFF5CA8),
        secondary = Color(0xFFC084FC),
        surface = Color(0xFF150A14),
        surfaceVariant = Color(0xFF241223)
    ),
    PEARL_WHITE(
        label = "Pearl White",
        primary = Color(0xFF5B3DF5),
        secondary = Color(0xFF008ECC),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEEF1F8),
        background = Color(0xFFF4F6FB),
        isLight = true
    )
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
    val isLight = accentPreset.isLight
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLight
                controller.isAppearanceLightNavigationBars = isLight
            }
        }
    }

    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            background = accentPreset.background,
            onBackground = Color(0xFF0D111A),
            surface = accentPreset.surface,
            onSurface = Color(0xFF0D111A),
            surfaceVariant = accentPreset.surfaceVariant,
            onSurfaceVariant = Color(0xFF566176),
            outline = Color(0xFFD5DCEB)
        )
    } else {
        darkColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color(0xFF040407),
            secondary = accentPreset.secondary,
            onSecondary = Color(0xFF040407),
            background = accentPreset.background,
            onBackground = Color(0xFFF6F8FC),
            surface = accentPreset.surface,
            onSurface = Color(0xFFF6F8FC),
            surfaceVariant = accentPreset.surfaceVariant,
            onSurfaceVariant = Color(0xFFA6B0C6),
            outline = Color(0xFF282E42)
        )
    }

    CompositionLocalProvider(LocalIsLightTheme provides isLight) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuxuryTypography,
            content = content
        )
    }
}
