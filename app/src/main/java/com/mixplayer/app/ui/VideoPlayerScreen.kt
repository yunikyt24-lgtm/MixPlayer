package com.mixplayer.app.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.sp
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
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mixplayer.app.R
import com.mixplayer.app.audio.GainAudioProcessor
import com.mixplayer.app.data.PlayerPreferences
import com.mixplayer.app.data.RepeatModeOption
import com.mixplayer.app.data.VideoItem
import com.mixplayer.app.data.VideoRepository
import com.mixplayer.app.data.computeWatchedPercent
import com.mixplayer.app.data.formatDuration
import com.mixplayer.app.ui.components.NeonProgressBar
import com.mixplayer.app.ui.components.SleekCinemaSeekBar
import com.mixplayer.app.ui.components.VideoThumbnail
import com.mixplayer.app.ui.theme.LocalIsLightTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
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
    playbackNonce: Long = 0L,
    title: String,
    isVaultVideo: Boolean,
    prefs: PlayerPreferences,
    isInPipMode: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    nextVideo: VideoItem? = null,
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

    // Live-updated references for callbacks inside DisposableEffect
    val currentHasNext by rememberUpdatedState(hasNext)
    val currentNextVideo by rememberUpdatedState(nextVideo)
    val currentIsInPipMode by rememberUpdatedState(isInPipMode)
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPlayingChanged by rememberUpdatedState(onPlayingChanged)
    val currentRepeatMode by rememberUpdatedState(prefs.repeatMode)
    val currentAutoPlayNext by rememberUpdatedState(prefs.autoPlayNext)

    val gainProcessor = remember {
        GainAudioProcessor().apply { boostPercent = prefs.audioBoostPercent }
    }

    // Session-persistent preferences across playlist
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var resizeIndex by remember { mutableIntStateOf(0) }
    var currentSpeed by remember { mutableFloatStateOf(prefs.defaultSpeed) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }

    // Per-video playback state (keyed by videoUri & playbackNonce so it resets cleanly)
    var activePlayer by remember(videoUri, playbackNonce) { mutableStateOf<ExoPlayer?>(null) }
    var isPlaying by remember(videoUri, playbackNonce) { mutableStateOf(true) }
    var durationMs by remember(videoUri, playbackNonce) { mutableLongStateOf(0L) }
    var positionMs by remember(videoUri, playbackNonce) { mutableLongStateOf(0L) }
    var bufferedMs by remember(videoUri, playbackNonce) { mutableLongStateOf(0L) }
    var currentTracks by remember(videoUri, playbackNonce) { mutableStateOf(Tracks.EMPTY) }
    var loopStartMs by remember(videoUri, playbackNonce) { mutableLongStateOf(-1L) }
    var loopEndMs by remember(videoUri, playbackNonce) { mutableLongStateOf(-1L) }
    var zoomScale by remember(videoUri, playbackNonce) { mutableFloatStateOf(1f) }
    var panOffset by remember(videoUri, playbackNonce) { mutableStateOf(Offset.Zero) }
    var externalSubUri by remember(videoUri, playbackNonce) { mutableStateOf<Uri?>(null) }
    var externalSubLabel by remember(videoUri, playbackNonce) { mutableStateOf("External Subtitle") }
    var upNextActive by remember(videoUri, playbackNonce) { mutableStateOf(false) }
    var upNextRemainingMs by remember(videoUri, playbackNonce) { mutableLongStateOf(0L) }
    var upNextDismissed by remember(videoUri, playbackNonce) { mutableStateOf(false) }

    val watchedPercent = remember(positionMs, durationMs) {
        computeWatchedPercent(positionMs, durationMs)
    }

    var isHoldBoosting by remember { mutableStateOf(false) }
    var trackDialog by remember { mutableStateOf(TrackDialogType.NONE) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showBoostDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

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

    LaunchedEffect(externalSubUri) {
        val sub = externalSubUri ?: return@LaunchedEffect
        externalSubLabel = VideoRepository.resolveDisplayName(context, sub)
    }

    // Immersive Fullscreen, FLAG_SECURE for Vault, Brightness & Orientation cleanup
    val isLightTheme by rememberUpdatedState(LocalIsLightTheme.current)
    DisposableEffect(activity, view, isVaultVideo) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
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
                controller.isAppearanceLightStatusBars = isLightTheme
                controller.isAppearanceLightNavigationBars = isLightTheme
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

    // Create & release ExoPlayer per video inside DisposableEffect so old decoder & surface
    // are 100% released BEFORE the new player + new TextureView are initialized.
    DisposableEffect(videoUri, playbackNonce) {
        if (videoId > 0L) {
            prefs.markRecentlyPlayed(videoId)
        }

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(gainProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }

        val player = ExoPlayer.Builder(context, renderersFactory).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
            setPlaybackSpeed(currentSpeed)
        }

        val session = runCatching { MediaSession.Builder(context, player).build() }.getOrNull()

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                currentOnPlayingChanged(playing)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = player.duration.coerceAtLeast(0L)
                if (playbackState == Player.STATE_ENDED) {
                    positionMs = durationMs
                    if (currentRepeatMode == RepeatModeOption.ONE) {
                        player.seekTo(0L)
                        player.play()
                    } else if (currentAutoPlayNext && (currentNextVideo != null || currentHasNext)) {
                        if (currentIsInPipMode || currentNextVideo == null) {
                            currentOnNext()
                        } else if (!upNextDismissed) {
                            upNextRemainingMs = 5_000L
                            upNextActive = true
                        }
                    }
                } else if (playbackState == Player.STATE_READY && player.isPlaying) {
                    upNextActive = false
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }
        }

        player.addListener(listener)

        val item = MediaItem.Builder()
            .setUri(videoUri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
            .build()
        player.setMediaItem(item)
        player.prepare()
        val resumePos = if (prefs.autoResume && videoId > 0L) prefs.getPlaybackPosition(videoId) else 0L
        if (resumePos > 1_500L) {
            player.seekTo(resumePos)
        }
        player.playWhenReady = true

        activePlayer = player

        onDispose {
            if (videoId > 0L) {
                prefs.savePlaybackPosition(videoId, player.currentPosition, player.duration)
            }
            currentOnPlayingChanged(false)
            player.removeListener(listener)
            runCatching { session?.release() }
            player.release()
            activePlayer = null
        }
    }

    // Attach external subtitle onto the active player when picked
    LaunchedEffect(activePlayer, externalSubUri) {
        val player = activePlayer ?: return@LaunchedEffect
        val subUri = externalSubUri ?: return@LaunchedEffect
        val keepPos = player.currentPosition.coerceAtLeast(0L)
        val mime = guessSubtitleMimeType(externalSubLabel.ifBlank { subUri.toString() })
        val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
            .setMimeType(mime)
            .setLabel(externalSubLabel)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val item = MediaItem.Builder()
            .setUri(videoUri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
            .setSubtitleConfigurations(listOf(subConfig))
            .build()
        player.stop()
        player.clearMediaItems()
        player.setMediaItem(item)
        player.prepare()
        if (keepPos > 1_500L) {
            player.seekTo(keepPos)
        }
        player.playWhenReady = true
    }

    // Pause on app background unless in PiP or Background Audio is enabled
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner, activePlayer, prefs.backgroundPlay, isInPipMode) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !isInPipMode && !prefs.backgroundPlay) {
                activePlayer?.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Sync software PCM GainAudioProcessor whenever boost percentage changes
    LaunchedEffect(prefs.audioBoostPercent) {
        gainProcessor.boostPercent = prefs.audioBoostPercent
    }

    // Sleep timer countdown -> auto pause
    LaunchedEffect(sleepRemainingSec > 0, activePlayer) {
        while (sleepRemainingSec > 0) {
            delay(1_000L)
            sleepRemainingSec--
            if (sleepRemainingSec == 0) {
                activePlayer?.pause()
                hudMessage = "Sleep Timer"
            }
        }
    }

    // Listen to PiP RemoteAction broadcasts from MainActivity
    LaunchedEffect(pipCommands, activePlayer) {
        pipCommands.collect { cmd ->
            val player = activePlayer ?: return@collect
            when (cmd) {
                PipControlCommand.TOGGLE_PLAY -> {
                    if (player.isPlaying) player.pause() else player.play()
                }
                PipControlCommand.REWIND -> {
                    val target = (player.currentPosition - doubleTapMs).coerceAtLeast(0L)
                    player.seekTo(target)
                    positionMs = target
                }
                PipControlCommand.FORWARD -> {
                    val target = (player.currentPosition + doubleTapMs)
                        .coerceAtMost(durationMs.coerceAtLeast(0L))
                    player.seekTo(target)
                    positionMs = target
                }
            }
        }
    }

    // Poll position, buffered progress, enforce A-B loop, periodically save progress
    LaunchedEffect(activePlayer, videoId) {
        val player = activePlayer ?: return@LaunchedEffect
        var tick = 0
        while (true) {
            if (!isScrubbing) {
                positionMs = player.currentPosition.coerceAtLeast(0L)
            }
            durationMs = player.duration.coerceAtLeast(durationMs)
            bufferedMs = player.bufferedPosition.coerceAtLeast(0L)
            if (upNextActive && (player.isPlaying || (durationMs > 0L && positionMs < durationMs - 2_000L))) {
                upNextActive = false
            }
            if (upNextDismissed && durationMs > 0L && positionMs < durationMs - 3_000L && player.isPlaying) {
                upNextDismissed = false
            }
            if (loopStartMs >= 0L && loopEndMs > loopStartMs && positionMs >= loopEndMs) {
                player.seekTo(loopStartMs)
                positionMs = loopStartMs
            }
            tick++
            if (tick % 8 == 0 && videoId > 0L && durationMs > 0L) {
                prefs.savePlaybackPosition(videoId, positionMs, durationMs)
            }
            delay(250L)
        }
    }

    // Smooth 5-second Up Next countdown when video finishes
    LaunchedEffect(upNextActive, videoUri, playbackNonce) {
        if (!upNextActive) return@LaunchedEffect
        upNextRemainingMs = 5_000L
        while (upNextRemainingMs > 0L && upNextActive) {
            delay(50L)
            upNextRemainingMs = (upNextRemainingMs - 50L).coerceAtLeast(0L)
        }
        if (upNextActive && currentAutoPlayNext && (currentNextVideo != null || currentHasNext)) {
            upNextActive = false
            currentOnNext()
        }
    }

    LaunchedEffect(
        controlsVisible, isPlaying, isLocked, trackDialog, showBoostDialog,
        showSleepDialog, showSpeedDialog, isInPipMode, isScrubbing
    ) {
        if (controlsVisible && isPlaying && !isLocked && !isScrubbing && trackDialog == TrackDialogType.NONE &&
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
            .clipToBounds()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(
                activePlayer, isLocked, isInPipMode, containerSize,
                durationMs, doubleTapMs, prefs.gestureHoldSpeed, currentSpeed
            ) {
                if (isInPipMode) return@pointerInput
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                    },
                    onDoubleTap = { offset ->
                        val player = activePlayer ?: return@detectTapGestures
                        if (isLocked) return@detectTapGestures
                        val halfWidth = containerSize.width / 2f
                        if (offset.x < halfWidth) {
                            val target = (player.currentPosition - doubleTapMs).coerceAtLeast(0L)
                            player.seekTo(target)
                            positionMs = target
                            hudMessage = "-${prefs.doubleTapSeekSec}s"
                        } else {
                            val target = (player.currentPosition + doubleTapMs)
                                .coerceAtMost(durationMs.coerceAtLeast(0L))
                            player.seekTo(target)
                            positionMs = target
                            hudMessage = "+${prefs.doubleTapSeekSec}s"
                        }
                    },
                    onLongPress = {
                        val player = activePlayer ?: return@detectTapGestures
                        if (!isLocked && prefs.gestureHoldSpeed) {
                            isHoldBoosting = true
                            player.setPlaybackSpeed(2.0f)
                        }
                    },
                    onPress = {
                        try {
                            tryAwaitRelease()
                        } finally {
                            if (isHoldBoosting) {
                                isHoldBoosting = false
                                activePlayer?.setPlaybackSpeed(currentSpeed)
                            }
                        }
                    }
                )
            }
            .pointerInput(
                activePlayer, isLocked, isInPipMode, containerSize, durationMs,
                prefs.gestureBrightness, prefs.gestureVolume, prefs.gestureSeek, prefs.gesturePinchZoom
            ) {
                if (isInPipMode) return@pointerInput
                val touchSlop = viewConfig.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.isConsumed) return@awaitEachGesture
                    var mode = GestureMode.NONE
                    var totalDrag = Offset.Zero
                    var localSeekMs = activePlayer?.currentPosition ?: 0L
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
                            if (change.isConsumed) continue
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
                        activePlayer?.seekTo(localSeekMs)
                        positionMs = localSeekMs
                    }
                    gestureMode = GestureMode.NONE
                }
            }
    ) {
        // Keyed per videoUri + playbackNonce so every video gets a fresh TextureView & SurfaceTexture
        // with native Android View scaling (zero stale frames and zero RenderNode caching).
        key(videoUri, playbackNonce) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.player_texture_view, null) as PlayerView).apply {
                        setKeepContentOnPlayerReset(false)
                        player = activePlayer
                        resizeMode = RESIZE_MODES[resizeIndex].first
                        subtitleView?.setFractionalTextSize(0.0533f * prefs.subtitleScale)
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
                },
                update = { pv ->
                    if (pv.player !== activePlayer) {
                        pv.player = activePlayer
                    }
                    pv.resizeMode = RESIZE_MODES[resizeIndex].first
                    pv.subtitleView?.setFractionalTextSize(0.0533f * prefs.subtitleScale)
                    pv.scaleX = zoomScale
                    pv.scaleY = zoomScale
                    pv.translationX = panOffset.x
                    pv.translationY = panOffset.y
                },
                onRelease = { pv ->
                    pv.player = null
                }
            )
        }

        if (!isInPipMode) {
            if (isHoldBoosting) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 20.dp),
                    color = playerHudSurfaceColor(0.86f),
                    contentColor = Color.White,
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

            if (gestureMode != GestureMode.NONE) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    color = playerHudSurfaceColor(0.86f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                            )
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 26.dp, vertical = 18.dp),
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
                                Spacer(modifier = Modifier.height(10.dp))
                                NeonProgressBar(
                                    progress = brightnessLevel,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${(brightnessLevel * 100).roundToInt()}%",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            GestureMode.VOLUME -> {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                NeonProgressBar(
                                    progress = volumeLevel,
                                    modifier = Modifier
                                        .width(128.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${(volumeLevel * 100).roundToInt()}%",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            GestureMode.SEEK -> {
                                Text(
                                    text = formatDuration(seekPreviewMs),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "/ ${formatDuration(durationMs)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            GestureMode.PINCH_PAN -> {
                                Text(
                                    text = "ZOOM ${(zoomScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            GestureMode.NONE -> Unit
                        }
                    }
                }
            }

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
                    color = playerHudSurfaceColor(0.86f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.50f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hint.startsWith("-") || hint.startsWith("+")) {
                            Icon(
                                imageVector = if (hint.startsWith("-")) Icons.Default.FastRewind else Icons.Default.FastForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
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
                    color = playerHudSurfaceColor(0.86f),
                    contentColor = Color.White,
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                        )
                    )
                ) {
                    IconButton(onClick = { isLocked = false }) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Unlock screen",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !controlsVisible && !upNextActive && prefs.showWatchPercentOverlay && durationMs > 0L,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 12.dp, end = 14.dp)
            ) {
                WatchPercentMiniPill(percent = watchedPercent)
            }

            AnimatedVisibility(
                visible = controlsVisible && !isLocked,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Sleek Floating Top Glass Capsule
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        color = playerHudSurfaceColor(0.72f),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (abs(currentSpeed - 1.0f) > 0.02f || sleepRemainingSec > 0 || prefs.audioBoostPercent > 100) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (abs(currentSpeed - 1.0f) > 0.02f) {
                                            Text(
                                                text = "${currentSpeed}x",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        if (prefs.audioBoostPercent > 100) {
                                            Text(
                                                text = "BOOST ${prefs.audioBoostPercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (sleepRemainingSec > 0) {
                                            Text(
                                                text = "SLEEP ${(sleepRemainingSec + 59) / 60}m",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                            if (zoomScale > 1.02f) {
                                TextButton(onClick = {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }) {
                                    Text("1x", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            IconButton(
                                onClick = {
                                    activePlayer?.pause()
                                    VideoRepository.shareMedia(context, videoUri, title)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share video",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                                    activity?.requestedOrientation = if (isLandscape) {
                                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    } else {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    }
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ScreenRotation,
                                    contentDescription = "Rotate screen",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = onEnterPip, modifier = Modifier.size(38.dp)) {
                                Icon(
                                    imageVector = Icons.Default.PictureInPictureAlt,
                                    contentDescription = "Picture in Picture",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    // Luminous Center Transport Cluster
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
                                val player = activePlayer ?: return@TransportCircleButton
                                val target = (player.currentPosition - doubleTapMs).coerceAtLeast(0L)
                                player.seekTo(target)
                                positionMs = target
                            }
                        )

                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .scale(playButtonScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            Color.Transparent
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.secondary
                                            )
                                        )
                                    )
                                    .clickable {
                                        val player = activePlayer ?: return@clickable
                                        if (player.isPlaying) player.pause() else player.play()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF040508),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        TransportCircleButton(
                            icon = Icons.Default.FastForward,
                            contentDescription = "Forward",
                            onClick = {
                                val player = activePlayer ?: return@TransportCircleButton
                                val target = (player.currentPosition + doubleTapMs)
                                    .coerceAtMost(durationMs.coerceAtLeast(0L))
                                player.seekTo(target)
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

                    // Bottom Sleek Frosted Cockpit Panel
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        color = playerHudSurfaceColor(0.76f),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.34f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
                                )
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            AnimatedVisibility(
                                visible = isScrubbing && durationMs > 0L,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 2.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        color = playerHudSurfaceColor(0.94f),
                                        contentColor = Color.White,
                                        shape = RoundedCornerShape(50),
                                        border = androidx.compose.foundation.BorderStroke(
                                            0.8.dp,
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                                        )
                                    ) {
                                        Text(
                                            text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)} • $watchedPercent%",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            val progressFraction = if (durationMs > 0L) {
                                (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                            } else 0f
                            val bufferedFraction = if (durationMs > 0L) {
                                (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f)
                            } else 0f

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDuration(positionMs),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                                SleekCinemaSeekBar(
                                    progress = progressFraction,
                                    bufferedProgress = bufferedFraction,
                                    onProgressChange = { fraction ->
                                        positionMs = (fraction * durationMs).toLong()
                                    },
                                    onSeekFinished = {
                                        activePlayer?.seekTo(positionMs)
                                    },
                                    onDragStateChange = { dragging ->
                                        isScrubbing = dragging
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                                Text(
                                    text = formatDuration(durationMs),
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                                )
                                if (durationMs > 0L) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                                    )
                                                )
                                            )
                                            .border(
                                                0.75.dp,
                                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.50f),
                                                RoundedCornerShape(50)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "$watchedPercent%",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                                    active = abs(currentSpeed - 1.0f) > 0.02f,
                                    onClick = { showSpeedDialog = true }
                                )
                                ControlPillButton(
                                    icon = Icons.Default.AspectRatio,
                                    label = RESIZE_MODES[resizeIndex].second,
                                    active = resizeIndex != 0,
                                    onClick = {
                                        resizeIndex = (resizeIndex + 1) % RESIZE_MODES.size
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    }
                                )
                                ControlPillButton(
                                    icon = if (prefs.repeatMode == RepeatModeOption.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                    label = prefs.repeatMode.label,
                                    active = prefs.repeatMode != RepeatModeOption.OFF,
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
                                    active = externalSubUri != null,
                                    onClick = { trackDialog = TrackDialogType.SUBTITLE }
                                )
                                ControlPillButton(
                                    icon = Icons.Default.GraphicEq,
                                    label = if (prefs.audioBoostPercent > 100) "Boost ${prefs.audioBoostPercent}%" else "Boost",
                                    active = prefs.audioBoostPercent > 100,
                                    onClick = { showBoostDialog = true }
                                )
                                ControlPillButton(
                                    icon = Icons.Default.Repeat,
                                    label = when {
                                        loopStartMs < 0L -> "A-B Loop"
                                        loopEndMs < 0L -> "Set B"
                                        else -> "A-B On"
                                    },
                                    active = loopStartMs >= 0L,
                                    onClick = {
                                        val player = activePlayer ?: return@ControlPillButton
                                        when {
                                            loopStartMs < 0L -> {
                                                loopStartMs = player.currentPosition
                                                hudMessage = "Loop A Set"
                                            }
                                            loopEndMs < 0L -> {
                                                if (player.currentPosition > loopStartMs + 500L) {
                                                    loopEndMs = player.currentPosition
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
                                    active = sleepRemainingSec > 0,
                                    onClick = { showSleepDialog = true }
                                )
                            }
                        }
                    }
                }
            }

            // Compact Up Next Thumbnail Countdown Card
            val upNextBottomPadding by animateDpAsState(
                targetValue = if (controlsVisible && !isLocked) 114.dp else 18.dp,
                label = "upNextBottomPadding"
            )
            AnimatedVisibility(
                visible = upNextActive && nextVideo != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = upNextBottomPadding)
            ) {
                nextVideo?.let { upcoming ->
                    UpNextCountdownCard(
                        nextVideo = upcoming,
                        remainingMs = upNextRemainingMs,
                        totalMs = 5_000L,
                        onPlayNow = {
                            upNextActive = false
                            onNext()
                        },
                        onCancel = {
                            upNextDismissed = true
                            upNextActive = false
                        }
                    )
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
                                            val player = activePlayer ?: return@clickable
                                            val paramsBuilder = player.trackSelectionParameters.buildUpon()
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
                                            player.trackSelectionParameters = paramsBuilder.build()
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
                    TextButton(onClick = { trackDialog = TrackDialogType.NONE }) { Text("Close") }
                }
            )
        }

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
                                        activePlayer?.setPlaybackSpeed(spd)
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

        if (showBoostDialog) {
            val boostPresets = listOf(100, 125, 150, 175, 200)
            AlertDialog(
                onDismissRequest = { showBoostDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Audio Boost", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Software DSP Gain", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${prefs.audioBoostPercent}%",
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SleekCinemaSeekBar(
                            progress = ((prefs.audioBoostPercent - 100) / 100f).coerceIn(0f, 1f),
                            onProgressChange = { frac ->
                                val pct = (100f + frac * 100f).roundToInt().coerceIn(100, 200)
                                gainProcessor.boostPercent = pct
                                prefs.updateAudioBoost(pct)
                            },
                            onLightSurface = LocalIsLightTheme.current,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            boostPresets.forEach { pct ->
                                val selected = prefs.audioBoostPercent == pct
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            1.dp,
                                            when {
                                                selected -> MaterialTheme.colorScheme.primary
                                                LocalIsLightTheme.current -> Color(0xFFD5DCEB)
                                                else -> Color.White.copy(alpha = 0.08f)
                                            },
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            gainProcessor.boostPercent = pct
                                            prefs.updateAudioBoost(pct)
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Real-time PCM boost with soft-limiter. Use carefully on headphones.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        gainProcessor.boostPercent = 100
                        prefs.updateAudioBoost(100)
                    }) { Text("Reset") }
                },
                confirmButton = {
                    TextButton(onClick = { showBoostDialog = false }) { Text("Done") }
                }
            )
        }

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
private fun playerHudSurfaceColor(alpha: Float): Color {
    return if (LocalIsLightTheme.current) {
        Color(0xFF0E111A).copy(alpha = alpha.coerceAtLeast(0.76f))
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = alpha)
    }
}

@Composable
private fun TransportCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        color = playerHudSurfaceColor(0.78f),
        contentColor = Color.White,
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
        ),
        modifier = Modifier.size(50.dp)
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
    active: Boolean = false,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceTint = playerHudSurfaceColor(0.72f)
    val bgBrush = if (active) {
        Brush.horizontalGradient(listOf(primary.copy(alpha = 0.30f), secondary.copy(alpha = 0.24f)))
    } else {
        Brush.horizontalGradient(listOf(surfaceTint, surfaceTint))
    }
    val borderBrush = if (active) {
        Brush.horizontalGradient(listOf(primary.copy(alpha = 0.8f), secondary.copy(alpha = 0.8f)))
    } else {
        Brush.horizontalGradient(listOf(primary.copy(alpha = 0.28f), secondary.copy(alpha = 0.18f)))
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(0.8.dp, borderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) secondary else Color.White,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.90f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun WatchPercentMiniPill(percent: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val clampedFraction = (percent / 100f).coerceIn(0f, 1f)

    Surface(
        color = playerHudSurfaceColor(0.66f),
        contentColor = Color.White,
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(
            0.75.dp,
            Brush.horizontalGradient(listOf(primary.copy(alpha = 0.45f), secondary.copy(alpha = 0.35f)))
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val strokePx = 2.dp.toPx()
                drawArc(
                    color = Color.White.copy(alpha = 0.22f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx)
                )
                if (clampedFraction > 0f) {
                    drawArc(
                        color = secondary,
                        startAngle = -90f,
                        sweepAngle = 360f * clampedFraction,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = "$percent%",
                color = Color.White.copy(alpha = 0.94f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun UpNextCountdownCard(
    nextVideo: VideoItem,
    remainingMs: Long,
    totalMs: Long,
    onPlayNow: () -> Unit,
    onCancel: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val secondsLeft = ceil(remainingMs / 1000.0).toInt().coerceIn(1, 5)
    val countdownProgress = (remainingMs.toFloat() / totalMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = playerHudSurfaceColor(0.92f),
        contentColor = Color.White,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(primary.copy(alpha = 0.75f), secondary.copy(alpha = 0.75f)))
        ),
        modifier = Modifier
            .widthIn(min = 248.dp, max = 304.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlayNow)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 54.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    VideoThumbnail(uri = nextVideo.uri, modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                    )
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(30.dp)) {
                            val strokePx = 2.5.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.25f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx)
                            )
                            drawArc(
                                color = secondary,
                                startAngle = -90f,
                                sweepAngle = 360f * countdownProgress,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$secondsLeft",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UP NEXT IN ${secondsLeft}s",
                        color = secondary,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = nextVideo.title,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(primary, secondary)))
                                .clickable(onClick = onPlayNow)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play now",
                                tint = Color(0xFF040508),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Play",
                                color = Color(0xFF040508),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onCancel)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel auto-play",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Cancel",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            NeonProgressBar(
                progress = countdownProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }
    }
}
