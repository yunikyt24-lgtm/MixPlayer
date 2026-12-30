package com.mixplayer.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixplayer.app.ui.theme.LocalIsLightTheme

/**
 * Dynamic ambient canvas: pure AMOLED black on dark themes or soft porcelain pearl on Light theme,
 * accented with subtle aurora glows from the active theme palette.
 */
@Composable
fun AmbientAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .background(
                Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = if (isLight) 0.11f else 0.18f), Color.Transparent),
                    center = Offset(120f, 120f),
                    radius = 840f
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = if (isLight) 0.09f else 0.13f), Color.Transparent),
                    center = Offset(950f, 1850f),
                    radius = 880f
                )
            ),
        content = content
    )
}

/**
 * Frosted theme-tinted glass card with explicit high-contrast contentColor and rim-light border.
 */
@Composable
fun LuxuryGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    glowAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceColor = if (isLight) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
    }

    val borderBrush = if (glowAccent) {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = if (isLight) 0.55f else 0.72f),
                secondary.copy(alpha = if (isLight) 0.45f else 0.62f)
            )
        )
    } else if (isLight) {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.18f),
                Color(0xFFE1E6F0),
                secondary.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.13f),
                secondary.copy(alpha = 0.22f)
            )
        )
    }

    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickableModifier),
        shape = shape,
        color = surfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = if (isLight) 3.dp else 0.dp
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
    val isLight = LocalIsLightTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        ),
        color = if (isLight) Color.White else Color(0xFF040508),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.horizontalGradient(listOf(secondary, primary)))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * Frosted dark overlay time badge for video thumbnails with tabular numerals.
 */
@Composable
fun DurationGlassChip(
    text: String,
    modifier: Modifier = Modifier
) {
    val accentBorder = MaterialTheme.colorScheme.secondary.copy(alpha = 0.40f)
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        ),
        color = Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC090B12))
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
    val isLight = LocalIsLightTheme.current
    val clamped = progress.coerceIn(0f, 1f)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Box(
        modifier = modifier
            .background(
                if (isLight) Color(0xFF0D111A).copy(alpha = 0.14f)
                else Color.White.copy(alpha = 0.16f)
            )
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

/**
 * Ultra-slim Netflix-grade cinema seekbar with theme gradient, optional buffer fill,
 * and glowing orb thumb instead of the chunky Material 3 Slider track.
 */
@Composable
fun SleekCinemaSeekBar(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    onSeekFinished: () -> Unit = {},
    onDragStateChange: (Boolean) -> Unit = {},
    bufferedProgress: Float = 0f,
    onLightSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentOnSeekFinished by rememberUpdatedState(onSeekFinished)
    val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)

    var isDragging by remember { mutableStateOf(false) }

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 5.dp else 3.dp,
        label = "seekTrackHeight"
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 7.5.dp else 5.dp,
        label = "seekThumbRadius"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.36f else 0.16f,
        label = "seekHaloAlpha"
    )

    val clamped = progress.coerceIn(0f, 1f)
    val buffered = bufferedProgress.coerceIn(0f, 1f)
    val inactiveColor = if (onLightSurface) {
        Color(0xFF0D111A).copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }

    Canvas(
        modifier = modifier
            .height(28.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isDragging = true
                    currentOnDragStateChange(true)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    currentOnProgressChange((down.position.x / w).coerceIn(0f, 1f))

                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.pressed) {
                                change.consume()
                                currentOnProgressChange((change.position.x / w).coerceIn(0f, 1f))
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    isDragging = false
                    currentOnDragStateChange(false)
                    currentOnSeekFinished()
                }
            }
    ) {
        val w = size.width
        val cy = size.height / 2f
        val th = trackHeight.toPx()
        val topY = cy - th / 2f
        val corner = CornerRadius(th / 2f, th / 2f)

        // Inactive base rail
        drawRoundRect(
            color = inactiveColor,
            topLeft = Offset(0f, topY),
            size = Size(w, th),
            cornerRadius = corner
        )

        // Buffered track for streaming sources
        if (buffered > clamped) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.34f),
                topLeft = Offset(0f, topY),
                size = Size((w * buffered).coerceIn(th, w), th),
                cornerRadius = corner
            )
        }

        // Active neon gradient fill
        if (clamped > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(primary, secondary)),
                topLeft = Offset(0f, topY),
                size = Size((w * clamped).coerceIn(th, w), th),
                cornerRadius = corner
            )
        }

        // Glowing miniature orb thumb
        val thumbR = thumbRadius.toPx()
        val thumbX = (w * clamped).coerceIn(thumbR * 0.5f, (w - thumbR * 0.5f).coerceAtLeast(thumbR * 0.5f))
        drawCircle(
            color = secondary.copy(alpha = haloAlpha),
            radius = thumbR * 1.95f,
            center = Offset(thumbX, cy)
        )
        drawCircle(
            brush = Brush.linearGradient(listOf(primary, secondary)),
            radius = thumbR,
            center = Offset(thumbX, cy)
        )
        drawCircle(
            color = Color.White,
            radius = thumbR * 0.45f,
            center = Offset(thumbX, cy)
        )
    }
}
