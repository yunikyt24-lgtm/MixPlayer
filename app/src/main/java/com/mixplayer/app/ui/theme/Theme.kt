package com.mixplayer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF6E2E),      // VLC-inspired warm orange accent
    onPrimary = Color(0xFF0D0F14),
    secondary = Color(0xFF2EA8FF),    // MX-inspired cool blue accent
    background = Color(0xFF0D0F14),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF161A22),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF222834),
    onSurfaceVariant = Color(0xFFA7B0C0)
)

@Composable
fun MixPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
