package com.mixplayer.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pure AMOLED black canvas with dynamic ambient aurora glows matching the active theme palette.
 */
@Composable
fun AmbientAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .background(
                Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(120f, 120f),
                    radius = 840f
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(950f, 1850f),
                    radius = 880f
                )
            ),
        content = content
    )
}

/**
 * Frosted theme-tinted glass card with diagonal luminous rim-light border.
 */
@Composable
fun LuxuryGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    glowAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)

    val borderBrush = if (glowAccent) {
        Brush.linearGradient(
            listOf(primary.copy(alpha = 0.72f), secondary.copy(alpha = 0.62f))
        )
    } else {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.12f),
                secondary.copy(alpha = 0.20f)
            )
        )
    }

    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        modifier = modifier
            .clip(shape)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(clickableModifier),
        shape = shape,
        color = surfaceColor
    ) {
        Column(content = content)
    }
}

/**
 * Neon gradient badge for resolution tags (4K / 1080p / 720p).
 */
@Composable
fun ResolutionGlowBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        ),
        color = Color(0xFF040508),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.horizontalGradient(listOf(secondary, primary)))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * Frosted theme-tinted time badge with tabular numerals so digits never jitter.
 */
@Composable
fun DurationGlassChip(
    text: String,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
    val accentBorder = MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f)
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        ),
        color = Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(surface)
            .border(0.5.dp, accentBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * Gradient linear progress indicator matching active theme colors.
 */
@Composable
fun NeonProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Box(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.16f))
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(primary, secondary)))
            )
        }
    }
}
