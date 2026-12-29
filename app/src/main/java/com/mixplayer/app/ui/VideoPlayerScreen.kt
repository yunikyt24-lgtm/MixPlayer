package com.mixplayer.app.ui

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mixplayer.app.data.formatDuration
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GestureMode { NONE, BRIGHTNESS, VOLUME, SEEK }

private val RESIZE_MODES = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
    AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch",
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom"
)

private val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoUri: Uri,
    title: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    val exoPlayer = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }

    var resizeIndex by remember { mutableIntStateOf(0) }
    var speedIndex by remember { mutableIntStateOf(2) } // 1.0x default

    // Gesture overlay state
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var gestureMode by remember { mutableStateOf(GestureMode.NONE) }
    var brightnessLevel by remember { mutableFloatStateOf(0.5f) }
    var volumeLevel by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
        )
    }
    var seekPreviewMs by remember { mutableLongStateOf(0L) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }

    // Keep brightness initialized from window
    LaunchedEffect(activity) {
        val current = activity?.window?.attributes?.screenBrightness ?: -1f
        brightnessLevel = if (current in 0f..1f) current else 0.5f
    }

    // Track player state & release on exit
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Poll playback position
    LaunchedEffect(exoPlayer) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(durationMs)
            delay(250L)
        }
    }

    // Auto-hide controls after 3.5 seconds while playing
    LaunchedEffect(controlsVisible, isPlaying, isLocked) {
        if (controlsVisible && isPlaying && !isLocked) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Auto-clear double tap hint
    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(700L)
            doubleTapHint = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(isLocked, containerSize, durationMs) {
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) return@detectTapGestures
                        val halfWidth = containerSize.width / 2f
                        if (offset.x < halfWidth) {
                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            positionMs = target
                            doubleTapHint = "-10s"
                        } else {
                            val target = (exoPlayer.currentPosition + 10_000L)
                                .coerceAtMost(durationMs.coerceAtLeast(0L))
                            exoPlayer.seekTo(target)
                            positionMs = target
                            doubleTapHint = "+10s"
                        }
                    }
                )
            }
            .pointerInput(isLocked, containerSize, durationMs) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (isLocked || containerSize.width == 0) {
                            gestureMode = GestureMode.NONE
                            return@detectDragGestures
                        }
                        gestureMode = GestureMode.NONE
                        seekPreviewMs = exoPlayer.currentPosition
                        volumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            .toFloat() / maxVolume
                        // Capture start x in closure via drag delta check below
                        if (startOffset.x < 0f) return@detectDragGestures
                    },
                    onDragEnd = {
                        if (gestureMode == GestureMode.SEEK && !isLocked) {
                            exoPlayer.seekTo(seekPreviewMs)
                            positionMs = seekPreviewMs
                        }
                        gestureMode = GestureMode.NONE
                    },
                    onDragCancel = {
                        gestureMode = GestureMode.NONE
                    },
                    onDrag = { change, dragAmount ->
                        if (isLocked || containerSize.width == 0 || containerSize.height == 0) {
                            return@detectDragGestures
                        }
                        change.consume()

                        if (gestureMode == GestureMode.NONE) {
                            gestureMode = if (abs(dragAmount.x) > abs(dragAmount.y)) {
                                GestureMode.SEEK
                            } else if (change.position.x < containerSize.width / 2f) {
                                GestureMode.BRIGHTNESS
                            } else {
                                GestureMode.VOLUME
                            }
                        }

                        when (gestureMode) {
                            GestureMode.BRIGHTNESS -> {
                                val delta = -dragAmount.y / containerSize.height.toFloat()
                                brightnessLevel = (brightnessLevel + delta * 1.4f).coerceIn(0.01f, 1f)
                                activity?.window?.let { window ->
                                    val attrs = window.attributes
                                    attrs.screenBrightness = brightnessLevel
                                    window.attributes = attrs
                                }
                            }

                            GestureMode.VOLUME -> {
                                val delta = -dragAmount.y / containerSize.height.toFloat()
                                volumeLevel = (volumeLevel + delta * 1.4f).coerceIn(0f, 1f)
                                val newVol = (volumeLevel * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                            }

                            GestureMode.SEEK -> {
                                val seekDeltaMs = (dragAmount.x / containerSize.width.toFloat()) * 120_000f
                                seekPreviewMs = (seekPreviewMs + seekDeltaMs.toLong())
                                    .coerceIn(0L, durationMs.coerceAtLeast(0L))
                            }

                            GestureMode.NONE -> Unit
                        }
                    }
                )
            }
    ) {
        // Media3 PlayerView
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = RESIZE_MODES[resizeIndex].first
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.resizeMode = RESIZE_MODES[resizeIndex].first
            }
        )

        // Gesture HUD overlay (Brightness / Volume / Seek)
        if (gestureMode != GestureMode.NONE) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (gestureMode) {
                        GestureMode.BRIGHTNESS -> {
                            Icon(
                                imageVector = Icons.Default.BrightnessHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { brightnessLevel },
                                modifier = Modifier.width(120.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${(brightnessLevel * 100).roundToInt()}%",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        GestureMode.VOLUME -> {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { volumeLevel },
                                modifier = Modifier.width(120.dp),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${(volumeLevel * 100).roundToInt()}%",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        GestureMode.SEEK -> {
                            Text(
                                text = formatDuration(seekPreviewMs),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "/ ${formatDuration(durationMs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }

                        GestureMode.NONE -> Unit
                    }
                }
            }
        }

        // Double tap ±10s indicator
        doubleTapHint?.let { hint ->
            Surface(
                modifier = Modifier
                    .align(if (hint.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 40.dp),
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (hint.startsWith("-")) Icons.Default.FastRewind else Icons.Default.FastForward,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = hint, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Lock button when screen is locked
        AnimatedVisibility(
            visible = controlsVisible && isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(28.dp)
            ) {
                IconButton(onClick = { isLocked = false }) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Unlock screen",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Full controls overlay (when unlocked)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        speedIndex = (speedIndex + 1) % PLAYBACK_SPEEDS.size
                        exoPlayer.setPlaybackSpeed(PLAYBACK_SPEEDS[speedIndex])
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = "Playback speed",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${PLAYBACK_SPEEDS[speedIndex]}x",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    IconButton(onClick = {
                        resizeIndex = (resizeIndex + 1) % RESIZE_MODES.size
                    }) {
                        Icon(
                            imageVector = Icons.Default.AspectRatio,
                            contentDescription = "Aspect ratio",
                            tint = Color.White
                        )
                    }
                }

                // Bottom bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatDuration(positionMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = if (durationMs > 0L) positionMs.toFloat() / durationMs else 0f,
                            onValueChange = { fraction ->
                                val target = (fraction * durationMs).toLong()
                                positionMs = target
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(positionMs)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text(
                            text = formatDuration(durationMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { isLocked = true }) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = "Lock screen",
                                tint = Color.White
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }) {
                                Icon(
                                    imageVector = Icons.Default.FastRewind,
                                    contentDescription = "Rewind 10 seconds",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            IconButton(onClick = {
                                val target = (exoPlayer.currentPosition + 10_000L)
                                    .coerceAtMost(durationMs.coerceAtLeast(0L))
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }) {
                                Icon(
                                    imageVector = Icons.Default.FastForward,
                                    contentDescription = "Forward 10 seconds",
                                    tint = Color.White
                                )
                            }
                        }

                        Text(
                            text = RESIZE_MODES[resizeIndex].second,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
