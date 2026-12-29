package com.mixplayer.app.ui

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mixplayer.app.data.PlayerPreferences
import com.mixplayer.app.data.formatDuration
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GestureMode { NONE, BRIGHTNESS, VOLUME, SEEK }
private enum class TrackDialogType { NONE, AUDIO, SUBTITLE }

private data class TrackOption(
    val label: String,
    val group: Tracks.Group?,
    val trackIndex: Int,
    val isSelected: Boolean
)

private val RESIZE_MODES = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
    AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch",
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom"
)

private val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

private fun formatTrackLabel(group: Tracks.Group, trackIndex: Int, fallbackPrefix: String): String {
    val format = group.getTrackFormat(trackIndex)
    val label = format.label?.takeIf { it.isNotBlank() }
    val langCode = format.language?.takeIf { it.isNotBlank() && it != "und" }
    val langName = langCode?.let {
        Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH).replaceFirstChar(Char::titlecase)
    }?.takeIf { it.isNotBlank() }

    return when {
        label != null && langName != null && !label.contains(langName, ignoreCase = true) -> "$langName ($label)"
        label != null -> label
        langName != null -> langName
        else -> "$fallbackPrefix ${trackIndex + 1}"
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoId: Long,
    videoUri: Uri,
    title: String,
    prefs: PlayerPreferences,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    onVideoEnded: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    val initialSpeedIdx = remember {
        PLAYBACK_SPEEDS.indexOfFirst { abs(it - prefs.defaultSpeed) < 0.05f }.takeIf { it >= 0 } ?: 2
    }
    val doubleTapMs = prefs.doubleTapSeekSec * 1000L

    val exoPlayer = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            setPlaybackSpeed(PLAYBACK_SPEEDS[initialSpeedIdx])
            prepare()
            if (prefs.autoResume && videoId > 0L) {
                val saved = prefs.getPlaybackPosition(videoId)
                if (saved > 1_500L) seekTo(saved)
            }
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }

    var resizeIndex by remember { mutableIntStateOf(0) }
    var speedIndex by remember { mutableIntStateOf(initialSpeedIdx) }
    var trackDialog by remember { mutableStateOf(TrackDialogType.NONE) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var showBoostDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var loopStartMs by remember { mutableLongStateOf(-1L) }
    var loopEndMs by remember { mutableLongStateOf(-1L) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }

    val playButtonScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 1.08f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "playButtonScale"
    )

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

    LaunchedEffect(videoId) {
        if (videoId > 0L) {
            prefs.markRecentlyPlayed(videoId)
        }
    }

    LaunchedEffect(activity) {
        val current = activity?.window?.attributes?.screenBrightness ?: -1f
        brightnessLevel = if (current in 0f..1f) current else 0.5f
    }

    // Apply LoudnessEnhancer audio boost (100% = 0 mB, 200% = +1200 mB)
    LaunchedEffect(prefs.audioBoostPercent, loudnessEnhancer) {
        val enhancer = loudnessEnhancer ?: return@LaunchedEffect
        val gainMb = ((prefs.audioBoostPercent - 100) * 12).coerceIn(0, 1200)
        runCatching {
            enhancer.setTargetGain(gainMb)
            enhancer.enabled = gainMb > 0
        }
    }

    // Sleep timer countdown -> auto pause
    LaunchedEffect(sleepRemainingSec > 0) {
        while (sleepRemainingSec > 0) {
            delay(1_000L)
            sleepRemainingSec--
            if (sleepRemainingSec == 0) {
                exoPlayer.pause()
                doubleTapHint = "Sleep Timer"
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                onPlayingChanged(playing)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                if (playbackState == Player.STATE_ENDED) {
                    onVideoEnded()
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId > 0) {
                    runCatching {
                        loudnessEnhancer?.release()
                        loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                            val gainMb = ((prefs.audioBoostPercent - 100) * 12).coerceIn(0, 1200)
                            setTargetGain(gainMb)
                            enabled = gainMb > 0
                        }
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
            prefs.savePlaybackPosition(videoId, exoPlayer.currentPosition, exoPlayer.duration)
            onPlayingChanged(false)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Poll position, enforce A-B loop, and periodically save continue-watching progress
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(durationMs)
            if (loopStartMs >= 0L && loopEndMs > loopStartMs && positionMs >= loopEndMs) {
                exoPlayer.seekTo(loopStartMs)
                positionMs = loopStartMs
            }
            tick++
            if (tick % 8 == 0 && videoId > 0L && durationMs > 0L) {
                prefs.savePlaybackPosition(videoId, positionMs, durationMs)
            }
            delay(250L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, isLocked, trackDialog, showBoostDialog, showSleepDialog, isInPipMode) {
        if (controlsVisible && isPlaying && !isLocked && trackDialog == TrackDialogType.NONE &&
            !showBoostDialog && !showSleepDialog && !isInPipMode
        ) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(700L)
            doubleTapHint = null
        }
    }

    val audioTracks = remember(currentTracks) {
        buildList {
            for (group in currentTracks.groups) {
                if (group.type == C.TRACK_TYPE_AUDIO) {
                    for (i in 0 until group.length) {
                        if (group.isTrackSupported(i)) {
                            add(
                                TrackOption(
                                    label = formatTrackLabel(group, i, "Audio Track"),
                                    group = group,
                                    trackIndex = i,
                                    isSelected = group.isTrackSelected(i)
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    val subtitleTracks = remember(currentTracks) {
        buildList {
            val anySelected = currentTracks.groups.any { group ->
                group.type == C.TRACK_TYPE_TEXT &&
                    (0 until group.length).any { group.isTrackSelected(it) }
            }
            add(
                TrackOption(
                    label = "Off (Subtitles disabled)",
                    group = null,
                    trackIndex = -1,
                    isSelected = !anySelected
                )
            )
            for (group in currentTracks.groups) {
                if (group.type == C.TRACK_TYPE_TEXT) {
                    for (i in 0 until group.length) {
                        if (group.isTrackSupported(i)) {
                            add(
                                TrackOption(
                                    label = formatTrackLabel(group, i, "Subtitle"),
                                    group = group,
                                    trackIndex = i,
                                    isSelected = group.isTrackSelected(i)
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(isLocked, isInPipMode, containerSize, durationMs, doubleTapMs) {
                if (isInPipMode) return@pointerInput
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) return@detectTapGestures
                        val halfWidth = containerSize.width / 2f
                        if (offset.x < halfWidth) {
                            val target = (exoPlayer.currentPosition - doubleTapMs).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            positionMs = target
                            doubleTapHint = "-${prefs.doubleTapSeekSec}s"
                        } else {
                            val target = (exoPlayer.currentPosition + doubleTapMs)
                                .coerceAtMost(durationMs.coerceAtLeast(0L))
                            exoPlayer.seekTo(target)
                            positionMs = target
                            doubleTapHint = "+${prefs.doubleTapSeekSec}s"
                        }
                    }
                )
            }
            .pointerInput(
                isLocked, isInPipMode, containerSize, durationMs,
                prefs.gestureBrightness, prefs.gestureVolume, prefs.gestureSeek
            ) {
                if (isInPipMode) return@pointerInput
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
                        if (startOffset.x < 0f) return@detectDragGestures
                    },
                    onDragEnd = {
                        if (gestureMode == GestureMode.SEEK && !isLocked && prefs.gestureSeek) {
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
                                if (prefs.gestureSeek) GestureMode.SEEK else GestureMode.NONE
                            } else if (change.position.x < containerSize.width / 2f) {
                                if (prefs.gestureBrightness) GestureMode.BRIGHTNESS else GestureMode.NONE
                            } else {
                                if (prefs.gestureVolume) GestureMode.VOLUME else GestureMode.NONE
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
        // Media3 PlayerView with subtitle scale
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = RESIZE_MODES[resizeIndex].first
                    subtitleView?.setFractionalTextSize(0.0533f * prefs.subtitleScale)
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.resizeMode = RESIZE_MODES[resizeIndex].first
                view.subtitleView?.setFractionalTextSize(0.0533f * prefs.subtitleScale)
            }
        )

        if (!isInPipMode) {
            if (gestureMode != GestureMode.NONE) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color(0xCC0A0B10),
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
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
                                    modifier = Modifier.size(30.dp)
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
                                    modifier = Modifier.size(30.dp)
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

            doubleTapHint?.let { hint ->
                Surface(
                    modifier = Modifier
                        .align(if (hint.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 36.dp),
                    color = Color(0xBF0A0B10),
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

            AnimatedVisibility(
                visible = controlsVisible && isLocked,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 20.dp)
                    .displayCutoutPadding()
            ) {
                Surface(
                    color = Color(0xBF0A0B10),
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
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

            AnimatedVisibility(
                visible = controlsVisible && !isLocked,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent)
                                )
                            )
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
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
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onEnterPip) {
                            Icon(
                                imageVector = Icons.Default.PictureInPictureAlt,
                                contentDescription = "Picture in Picture",
                                tint = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0x99111318),
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(54.dp)
                        ) {
                            IconButton(onClick = {
                                val target = (exoPlayer.currentPosition - doubleTapMs).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }) {
                                Icon(
                                    imageVector = Icons.Default.FastRewind,
                                    contentDescription = "Rewind",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(72.dp)
                                .scale(playButtonScale)
                        ) {
                            IconButton(onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF050508),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Surface(
                            color = Color(0x99111318),
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(54.dp)
                        ) {
                            IconButton(onClick = {
                                val target = (exoPlayer.currentPosition + doubleTapMs)
                                    .coerceAtMost(durationMs.coerceAtLeast(0L))
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }) {
                                Icon(
                                    imageVector = Icons.Default.FastForward,
                                    contentDescription = "Forward",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))
                                )
                            )
                            .navigationBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDuration(positionMs),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Slider(
                                value = if (durationMs > 0L) positionMs.toFloat() / durationMs else 0f,
                                onValueChange = { fraction ->
                                    positionMs = (fraction * durationMs).toLong()
                                },
                                onValueChangeFinished = {
                                    exoPlayer.seekTo(positionMs)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                )
                            )
                            Text(
                                text = formatDuration(durationMs),
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ControlPillButton(
                                icon = Icons.Default.LockOpen,
                                label = "Lock",
                                onClick = { isLocked = true }
                            )
                            ControlPillButton(
                                icon = Icons.Default.Speed,
                                label = "${PLAYBACK_SPEEDS[speedIndex]}x",
                                onClick = {
                                    speedIndex = (speedIndex + 1) % PLAYBACK_SPEEDS.size
                                    exoPlayer.setPlaybackSpeed(PLAYBACK_SPEEDS[speedIndex])
                                }
                            )
                            ControlPillButton(
                                icon = Icons.Default.AspectRatio,
                                label = RESIZE_MODES[resizeIndex].second,
                                onClick = {
                                    resizeIndex = (resizeIndex + 1) % RESIZE_MODES.size
                                }
                            )
                            ControlPillButton(
                                icon = Icons.Default.Audiotrack,
                                label = "Audio",
                                onClick = { trackDialog = TrackDialogType.AUDIO }
                            )
                            ControlPillButton(
                                icon = Icons.Default.ClosedCaption,
                                label = "Subtitles",
                                onClick = { trackDialog = TrackDialogType.SUBTITLE }
                            )
                            ControlPillButton(
                                icon = Icons.Default.GraphicEq,
                                label = if (prefs.audioBoostPercent > 100) "Boost ${prefs.audioBoostPercent}%" else "Boost",
                                onClick = { showBoostDialog = true }
                            )
                            ControlPillButton(
                                icon = Icons.Default.Repeat,
                                label = when {
                                    loopStartMs < 0L -> "A-B Loop"
                                    loopEndMs < 0L -> "Set B"
                                    else -> "Loop On"
                                },
                                onClick = {
                                    when {
                                        loopStartMs < 0L -> {
                                            loopStartMs = exoPlayer.currentPosition
                                            doubleTapHint = "Loop A Set"
                                        }
                                        loopEndMs < 0L -> {
                                            if (exoPlayer.currentPosition > loopStartMs + 500L) {
                                                loopEndMs = exoPlayer.currentPosition
                                                doubleTapHint = "A-B Loop On"
                                            } else {
                                                loopStartMs = -1L
                                                doubleTapHint = "Loop Cleared"
                                            }
                                        }
                                        else -> {
                                            loopStartMs = -1L
                                            loopEndMs = -1L
                                            doubleTapHint = "Loop Off"
                                        }
                                    }
                                }
                            )
                            ControlPillButton(
                                icon = Icons.Default.Bedtime,
                                label = if (sleepRemainingSec > 0) "${(sleepRemainingSec + 59) / 60}m" else "Sleep",
                                onClick = { showSleepDialog = true }
                            )
                        }
                    }
                }
            }
        }

        if (trackDialog != TrackDialogType.NONE) {
            val isAudio = trackDialog == TrackDialogType.AUDIO
            val options = if (isAudio) audioTracks else subtitleTracks

            AlertDialog(
                onDismissRequest = { trackDialog = TrackDialogType.NONE },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = if (isAudio) "Audio Language" else "Subtitles",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    if (options.isEmpty()) {
                        Text(
                            text = if (isAudio) "Koi extra audio track available nahi hai." else "Koi subtitle track nahi mila.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            options.forEach { option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (option.isSelected) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable {
                                            val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
                                            if (isAudio && option.group != null) {
                                                paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                                paramsBuilder.setOverrideForType(
                                                    TrackSelectionOverride(
                                                        option.group.mediaTrackGroup,
                                                        listOf(option.trackIndex)
                                                    )
                                                )
                                            } else if (!isAudio) {
                                                if (option.group == null) {
                                                    paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                } else {
                                                    paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    paramsBuilder.setOverrideForType(
                                                        TrackSelectionOverride(
                                                            option.group.mediaTrackGroup,
                                                            listOf(option.trackIndex)
                                                        )
                                                    )
                                                }
                                            }
                                            exoPlayer.trackSelectionParameters = paramsBuilder.build()
                                            trackDialog = TrackDialogType.NONE
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = option.label,
                                        color = if (option.isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = if (option.isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (option.isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { trackDialog = TrackDialogType.NONE }) {
                        Text("Close")
                    }
                }
            )
        }

        // Audio Boost dialog (100% - 200%)
        if (showBoostDialog) {
            AlertDialog(
                onDismissRequest = { showBoostDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Audio Boost", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Volume Boost", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${prefs.audioBoostPercent}%",
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = prefs.audioBoostPercent.toFloat(),
                            onValueChange = { prefs.updateAudioBoost(it.roundToInt()) },
                            valueRange = 100f..200f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text(
                            text = "Use carefully on headphones at high boost.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { prefs.updateAudioBoost(100) }) {
                        Text("Reset")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showBoostDialog = false }) {
                        Text("Done")
                    }
                }
            )
        }

        // Sleep Timer dialog
        if (showSleepDialog) {
            val presets = listOf(0 to "Off", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")
            AlertDialog(
                onDismissRequest = { showSleepDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Sleep Timer", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { (minutes, label) ->
                            val selected = if (minutes == 0) sleepRemainingSec == 0 else (sleepRemainingSec + 59) / 60 == minutes
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        sleepRemainingSec = minutes * 60
                                        showSleepDialog = false
                                        doubleTapHint = if (minutes == 0) "Timer Off" else "Sleep ${minutes}m"
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSleepDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@Composable
private fun ControlPillButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xA6111318))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
