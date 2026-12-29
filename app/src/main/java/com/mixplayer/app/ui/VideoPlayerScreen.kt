package com.mixplayer.app.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.provider.Settings
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mixplayer.app.R
import com.mixplayer.app.data.PlayerPreferences
import com.mixplayer.app.data.RepeatModeOption
import com.mixplayer.app.data.VideoRepository
import com.mixplayer.app.data.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class PipControlCommand {
    TOGGLE_PLAY,
    REWIND,
    FORWARD
}

private enum class GestureMode { NONE, BRIGHTNESS, VOLUME, SEEK, PINCH_PAN }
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

private val SPEED_OPTIONS = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f, 4.0f)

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

private fun guessSubtitleMimeType(nameOrUri: String): String {
    val lower = nameOrUri.lowercase(Locale.ENGLISH)
    return when {
        lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        lower.endsWith(".ttml") || lower.endsWith(".xml") -> MimeTypes.APPLICATION_TTML
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoId: Long,
    videoUri: Uri,
    title: String,
    isVaultVideo: Boolean,
    prefs: PlayerPreferences,
    isInPipMode: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    pipCommands: SharedFlow<PipControlCommand>,
    onEnterPip: () -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val viewConfig = LocalViewConfiguration.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    val doubleTapMs = prefs.doubleTapSeekSec * 1000L

    // Single reusable ExoPlayer instance across playlist switches (prevents MediaCodec slot conflict)
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
            setPlaybackSpeed(prefs.defaultSpeed)
        }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }

    var resizeIndex by remember { mutableIntStateOf(0) }
    var currentSpeed by remember { mutableFloatStateOf(prefs.defaultSpeed) }
    var isHoldBoosting by remember { mutableStateOf(false) }
    var trackDialog by remember { mutableStateOf(TrackDialogType.NONE) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var showBoostDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var loopStartMs by remember { mutableLongStateOf(-1L) }
    var loopEndMs by remember { mutableLongStateOf(-1L) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }

    var externalSubUri by remember { mutableStateOf<Uri?>(null) }
    var externalSubLabel by remember { mutableStateOf("External Subtitle") }

    // Pinch-to-zoom & pan state
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val playButtonScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 1.08f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "playButtonScale"
    )

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var gestureMode by remember { mutableStateOf(GestureMode.NONE) }
    var brightnessLevel by remember { mutableFloatStateOf(0.5f) }
    var volumeLevel by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
        )
    }
    var seekPreviewMs by remember { mutableLongStateOf(0L) }
    var hudMessage by remember { mutableStateOf<String?>(null) }

    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri ->
        if (pickedUri != null) {
            externalSubUri = pickedUri
            hudMessage = "Subtitle Loaded"
        }
    }

    // Resolve external subtitle display name
    LaunchedEffect(externalSubUri) {
        val sub = externalSubUri ?: return@LaunchedEffect
        externalSubLabel = VideoRepository.resolveDisplayName(context, sub)
    }

    // Immersive Fullscreen, FLAG_SECURE for Vault, Brightness & Orientation cleanup
    DisposableEffect(activity, view, isVaultVideo) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (isVaultVideo) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
                val attrs = window.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = attrs
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Read accurate system brightness when window brightness is unset (-1f)
    LaunchedEffect(activity) {
        val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
        brightnessLevel = if (windowBrightness in 0f..1f) {
            windowBrightness
        } else {
            val sys = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            }.getOrDefault(128)
            (sys / 255f).coerceIn(0.05f, 1f)
        }
    }

    // Pause on app background unless in PiP or Background Audio is enabled
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner, exoPlayer, prefs.backgroundPlay, isInPipMode) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !isInPipMode && !prefs.backgroundPlay) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var loadedVideoUri by remember { mutableStateOf<Uri?>(null) }

    // Load new video or attach external subtitle cleanly without recreating ExoPlayer
    LaunchedEffect(videoUri, externalSubUri) {
        val isNewVideo = loadedVideoUri != videoUri
        val activeSub = if (isNewVideo) null else externalSubUri

        if (isNewVideo) {
            loadedVideoUri = videoUri
            loopStartMs = -1L
            loopEndMs = -1L
            zoomScale = 1f
            panOffset = Offset.Zero
            if (externalSubUri != null) {
                externalSubUri = null
            }
            if (videoId > 0L) {
                prefs.markRecentlyPlayed(videoId)
            }
        }

        val keepPos = if (!isNewVideo && activeSub != null && exoPlayer.currentMediaItem != null) {
            exoPlayer.currentPosition
        } else {
            if (prefs.autoResume && videoId > 0L) prefs.getPlaybackPosition(videoId) else 0L
        }

        val itemBuilder = MediaItem.Builder()
            .setUri(videoUri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())

        activeSub?.let { subUri ->
            val mime = guessSubtitleMimeType(externalSubLabel.ifBlank { subUri.toString() })
            val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
                .setMimeType(mime)
                .setLabel(externalSubLabel)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            itemBuilder.setSubtitleConfigurations(listOf(subConfig))
        }

        exoPlayer.setMediaItem(itemBuilder.build())
        exoPlayer.prepare()
        if (keepPos > 1_500L) {
            exoPlayer.seekTo(keepPos)
        }
        exoPlayer.playWhenReady = true
    }

    // Apply LoudnessEnhancer audio boost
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
                hudMessage = "Sleep Timer"
            }
        }
    }

    // Listen to PiP RemoteAction broadcasts from MainActivity
    LaunchedEffect(pipCommands, exoPlayer) {
        pipCommands.collect { cmd ->
            when (cmd) {
                PipControlCommand.TOGGLE_PLAY -> {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }
                PipControlCommand.REWIND -> {
                    val target = (exoPlayer.currentPosition - doubleTapMs).coerceAtLeast(0L)
                    exoPlayer.seekTo(target)
                    positionMs = target
                }
                PipControlCommand.FORWARD -> {
                    val target = (exoPlayer.currentPosition + doubleTapMs)
                        .coerceAtMost(durationMs.coerceAtLeast(0L))
                    exoPlayer.seekTo(target)
                    positionMs = target
                }
            }
        }
    }

    // Save progress when switching videoId
    DisposableEffect(videoId) {
        onDispose {
            if (videoId > 0L) {
                prefs.savePlaybackPosition(videoId, exoPlayer.currentPosition, exoPlayer.duration)
            }
        }
    }

    // ExoPlayer listener + MediaSession lifecycle
    DisposableEffect(exoPlayer) {
        val session = runCatching { MediaSession.Builder(context, exoPlayer).build() }.getOrNull()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                onPlayingChanged(playing)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
                if (playbackState == Player.STATE_ENDED) {
                    if (prefs.repeatMode == RepeatModeOption.ONE) {
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    } else if (prefs.autoPlayNext && hasNext) {
                        onNext()
                    }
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
            onPlayingChanged(false)
            exoPlayer.removeListener(listener)
            runCatching { session?.release() }
            exoPlayer.release()
        }
    }

    // Poll position, enforce A-B loop, periodically save progress
    LaunchedEffect(exoPlayer, videoId) {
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

    LaunchedEffect(
        controlsVisible, isPlaying, isLocked, trackDialog, showBoostDialog,
        showSleepDialog, showSpeedDialog, isInPipMode
    ) {
        if (controlsVisible && isPlaying && !isLocked && trackDialog == TrackDialogType.NONE &&
            !showBoostDialog && !showSleepDialog && !showSpeedDialog && !isInPipMode
        ) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(hudMessage) {
        if (hudMessage != null) {
            delay(850L)
            hudMessage = null
        }
    }

    // Lock screen BackHandler protection
    BackHandler {
        when {
            isLocked -> {
                controlsVisible = true
                hudMessage = "Screen Locked"
            }
            else -> onBack()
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
            .pointerInput(isLocked, isInPipMode, containerSize, durationMs, doubleTapMs, prefs.gestureHoldSpeed, currentSpeed) {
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
                            hudMessage = "-${prefs.doubleTapSeekSec}s"
                        } else {
                            val target = (exoPlayer.currentPosition + doubleTapMs)
                                .coerceAtMost(durationMs.coerceAtLeast(0L))
                            exoPlayer.seekTo(target)
                            positionMs = target
                            hudMessage = "+${prefs.doubleTapSeekSec}s"
                        }
                    },
                    onLongPress = {
                        if (!isLocked && prefs.gestureHoldSpeed) {
                            isHoldBoosting = true
                            exoPlayer.setPlaybackSpeed(2.0f)
                        }
                    },
                    onPress = {
                        try {
                            tryAwaitRelease()
                        } finally {
                            if (isHoldBoosting) {
                                isHoldBoosting = false
                                exoPlayer.setPlaybackSpeed(currentSpeed)
                            }
                        }
                    }
                )
            }
            .pointerInput(
                isLocked, isInPipMode, containerSize, durationMs,
                prefs.gestureBrightness, prefs.gestureVolume, prefs.gestureSeek, prefs.gesturePinchZoom
            ) {
                if (isInPipMode) return@pointerInput
                val touchSlop = viewConfig.touchSlop
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var mode = GestureMode.NONE
                    var totalDrag = Offset.Zero
                    var localSeekMs = exoPlayer.currentPosition
                    var localVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        .toFloat() / maxVolume

                    do {
                        val event = awaitPointerEvent()
                        if (isLocked || containerSize.width == 0 || containerSize.height == 0 || isHoldBoosting) {
                            continue
                        }
                        val pressedCount = event.changes.count { it.pressed }

                        if (pressedCount >= 2 && prefs.gesturePinchZoom) {
                            mode = GestureMode.PINCH_PAN
                            gestureMode = GestureMode.PINCH_PAN
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (zoomScale * zoomChange).coerceIn(1f, 3.0f)
                            zoomScale = newScale
                            panOffset = if (newScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                val maxX = (containerSize.width * (newScale - 1f)) / 2f
                                val maxY = (containerSize.height * (newScale - 1f)) / 2f
                                Offset(
                                    x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            }
                            event.changes.forEach { it.consume() }
                        } else if (pressedCount == 1) {
                            val change = event.changes.first()
                            val delta = change.position - change.previousPosition
                            if (delta == Offset.Zero) continue

                            if (zoomScale > 1.02f && mode != GestureMode.SEEK && mode != GestureMode.BRIGHTNESS && mode != GestureMode.VOLUME) {
                                mode = GestureMode.PINCH_PAN
                                gestureMode = GestureMode.PINCH_PAN
                                val maxX = (containerSize.width * (zoomScale - 1f)) / 2f
                                val maxY = (containerSize.height * (zoomScale - 1f)) / 2f
                                panOffset = Offset(
                                    x = (panOffset.x + delta.x).coerceIn(-maxX, maxX),
                                    y = (panOffset.y + delta.y).coerceIn(-maxY, maxY)
                                )
                                change.consume()
                                continue
                            }

                            if (mode == GestureMode.NONE) {
                                totalDrag += delta
                                if (totalDrag.getDistance() > touchSlop) {
                                    mode = if (abs(totalDrag.x) > abs(totalDrag.y)) {
                                        if (prefs.gestureSeek) GestureMode.SEEK else GestureMode.NONE
                                    } else if (change.position.x < containerSize.width / 2f) {
                                        if (prefs.gestureBrightness) GestureMode.BRIGHTNESS else GestureMode.NONE
                                    } else {
                                        if (prefs.gestureVolume) GestureMode.VOLUME else GestureMode.NONE
                                    }
                                    gestureMode = mode
                                }
                            }

                            when (mode) {
                                GestureMode.BRIGHTNESS -> {
                                    change.consume()
                                    val bDelta = -delta.y / containerSize.height.toFloat()
                                    brightnessLevel = (brightnessLevel + bDelta * 1.4f).coerceIn(0.01f, 1f)
                                    activity?.window?.let { window ->
                                        val attrs = window.attributes
                                        attrs.screenBrightness = brightnessLevel
                                        window.attributes = attrs
                                    }
                                }

                                GestureMode.VOLUME -> {
                                    change.consume()
                                    val vDelta = -delta.y / containerSize.height.toFloat()
                                    localVolume = (localVolume + vDelta * 1.4f).coerceIn(0f, 1f)
                                    volumeLevel = localVolume
                                    val newVol = (localVolume * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                                }

                                GestureMode.SEEK -> {
                                    change.consume()
                                    val sDeltaMs = (delta.x / containerSize.width.toFloat()) * 120_000f
                                    localSeekMs = (localSeekMs + sDeltaMs.toLong())
                                        .coerceIn(0L, durationMs.coerceAtLeast(0L))
                                    seekPreviewMs = localSeekMs
                                }

                                GestureMode.PINCH_PAN, GestureMode.NONE -> Unit
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (mode == GestureMode.SEEK && !isLocked && prefs.gestureSeek) {
                        exoPlayer.seekTo(localSeekMs)
                        positionMs = localSeekMs
                    }
                    gestureMode = GestureMode.NONE
                }
            }
    ) {
        // TextureView-backed PlayerView with smooth hardware-accelerated zoom & pan
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                ),
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.player_texture_view, null) as PlayerView).apply {
                    player = exoPlayer
                    resizeMode = RESIZE_MODES[resizeIndex].first
                    subtitleView?.setFractionalTextSize(0.0533f * prefs.subtitleScale)
                }
            },
            update = { view ->
                view.resizeMode = RESIZE_MODES[resizeIndex].first
                view.subtitleView?.setFractionalTextSize(0.0533f * prefs.subtitleScale)
            }
        )

        if (!isInPipMode) {
            // Hold-to-2x Speed Banner
            if (isHoldBoosting) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 20.dp),
                    color = Color(0xCC0A0B10),
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "2.0x Speed",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Gesture HUD overlay (Brightness / Volume / Seek / Pinch Zoom)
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

                            GestureMode.PINCH_PAN -> {
                                Text(
                                    text = "Zoom ${(zoomScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            GestureMode.NONE -> Unit
                        }
                    }
                }
            }

            // Quick status / double-tap hint
            hudMessage?.let { hint ->
                Surface(
                    modifier = Modifier
                        .align(
                            when {
                                hint.startsWith("-") -> Alignment.CenterStart
                                hint.startsWith("+") -> Alignment.CenterEnd
                                else -> Alignment.TopCenter
                            }
                        )
                        .padding(horizontal = 36.dp, vertical = 68.dp),
                    color = Color(0xCC0A0B10),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hint.startsWith("-") || hint.startsWith("+")) {
                            Icon(
                                imageVector = if (hint.startsWith("-")) Icons.Default.FastRewind else Icons.Default.FastForward,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(text = hint, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Locked state unlock icon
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
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    )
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

            // Full controls overlay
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
                        if (zoomScale > 1.02f) {
                            TextButton(onClick = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            }) {
                                Text("1x", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(onClick = {
                            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.ScreenRotation,
                                contentDescription = "Rotate screen",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = onEnterPip) {
                            Icon(
                                imageVector = Icons.Default.PictureInPictureAlt,
                                contentDescription = "Picture in Picture",
                                tint = Color.White
                            )
                        }
                    }

                    // Center transport controls (Previous, Rewind, Play/Pause, Forward, Next)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasPrevious) {
                            TransportCircleButton(
                                icon = Icons.Default.SkipPrevious,
                                contentDescription = "Previous video",
                                onClick = onPrevious
                            )
                        }

                        TransportCircleButton(
                            icon = Icons.Default.FastRewind,
                            contentDescription = "Rewind",
                            onClick = {
                                val target = (exoPlayer.currentPosition - doubleTapMs).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(70.dp)
                                .scale(playButtonScale)
                        ) {
                            IconButton(onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF050508),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        TransportCircleButton(
                            icon = Icons.Default.FastForward,
                            contentDescription = "Forward",
                            onClick = {
                                val target = (exoPlayer.currentPosition + doubleTapMs)
                                    .coerceAtMost(durationMs.coerceAtLeast(0L))
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }
                        )

                        if (hasNext) {
                            TransportCircleButton(
                                icon = Icons.Default.SkipNext,
                                contentDescription = "Next video",
                                onClick = onNext
                            )
                        }
                    }

                    // Bottom bar: Timeline + Scrollable Pills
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
                                label = "${currentSpeed}x",
                                onClick = { showSpeedDialog = true }
                            )
                            ControlPillButton(
                                icon = Icons.Default.AspectRatio,
                                label = RESIZE_MODES[resizeIndex].second,
                                onClick = {
                                    resizeIndex = (resizeIndex + 1) % RESIZE_MODES.size
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                            )
                            ControlPillButton(
                                icon = if (prefs.repeatMode == RepeatModeOption.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                label = prefs.repeatMode.label,
                                onClick = {
                                    prefs.cycleRepeatMode()
                                    hudMessage = prefs.repeatMode.label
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
                                    else -> "A-B On"
                                },
                                onClick = {
                                    when {
                                        loopStartMs < 0L -> {
                                            loopStartMs = exoPlayer.currentPosition
                                            hudMessage = "Loop A Set"
                                        }
                                        loopEndMs < 0L -> {
                                            if (exoPlayer.currentPosition > loopStartMs + 500L) {
                                                loopEndMs = exoPlayer.currentPosition
                                                hudMessage = "A-B Loop Active"
                                            } else {
                                                loopStartMs = -1L
                                                hudMessage = "Loop Cleared"
                                            }
                                        }
                                        else -> {
                                            loopStartMs = -1L
                                            loopEndMs = -1L
                                            hudMessage = "Loop Off"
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

        // Scrollable Audio / Subtitle Track Dialog (+ Load External Subtitle)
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
                    Column(
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isAudio) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
                                    .clickable {
                                        trackDialog = TrackDialogType.NONE
                                        subtitlePickerLauncher.launch(arrayOf("*/*"))
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Load External Subtitle (.srt / .vtt / .ass)",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        if (options.isEmpty()) {
                            Text(
                                text = if (isAudio) "No selectable audio tracks found." else "No embedded subtitle tracks found.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        } else {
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

        // Playback Speed Picker Dialog (0.25x - 4.0x)
        if (showSpeedDialog) {
            AlertDialog(
                onDismissRequest = { showSpeedDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Playback Speed", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SPEED_OPTIONS.forEach { spd ->
                            val selected = abs(currentSpeed - spd) < 0.02f
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        currentSpeed = spd
                                        exoPlayer.setPlaybackSpeed(spd)
                                        showSpeedDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${spd}x",
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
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
                    TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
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
                    TextButton(onClick = { prefs.updateAudioBoost(100) }) { Text("Reset") }
                },
                confirmButton = {
                    TextButton(onClick = { showBoostDialog = false }) { Text("Done") }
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
                                        hudMessage = if (minutes == 0) "Timer Off" else "Sleep ${minutes}m"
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
                    TextButton(onClick = { showSleepDialog = false }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun TransportCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0x99111318),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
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
