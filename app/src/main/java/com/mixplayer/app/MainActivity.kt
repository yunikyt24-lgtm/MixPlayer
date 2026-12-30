package com.mixplayer.app

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.mixplayer.app.data.PlayerPreferences
import com.mixplayer.app.data.extractSharedStreamUrl
import com.mixplayer.app.data.rememberPlayerPreferences
import com.mixplayer.app.ui.HomeDashboardScreen
import com.mixplayer.app.ui.MixViewModel
import com.mixplayer.app.ui.PipControlCommand
import com.mixplayer.app.ui.SettingsScreen
import com.mixplayer.app.ui.VideoLibraryScreen
import com.mixplayer.app.ui.VideoPlayerScreen
import com.mixplayer.app.ui.theme.LocalIsLightTheme
import com.mixplayer.app.ui.theme.MixPlayerTheme
import kotlinx.coroutines.flow.MutableSharedFlow

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    LIBRARY("Library", Icons.Default.VideoLibrary),
    FOLDERS("Folders", Icons.Default.Folder),
    SETTINGS("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    private val mixViewModel: MixViewModel by viewModels()
    private val inPipModeState = mutableStateOf(false)
    private val pipCommands = MutableSharedFlow<PipControlCommand>(extraBufferCapacity = 8)

    private var isVideoPlaying = false
    private var autoPipEnabled = true
    private var preferencesRef: PlayerPreferences? = null

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_TOGGLE_PLAY -> pipCommands.tryEmit(PipControlCommand.TOGGLE_PLAY)
                ACTION_PIP_REWIND -> pipCommands.tryEmit(PipControlCommand.REWIND)
                ACTION_PIP_FORWARD -> pipCommands.tryEmit(PipControlCommand.FORWARD)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(playing: Boolean): PictureInPictureParams {
        val rewindIntent = PendingIntent.getBroadcast(
            this,
            101,
            Intent(ACTION_PIP_REWIND).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPauseIntent = PendingIntent.getBroadcast(
            this,
            102,
            Intent(ACTION_PIP_TOGGLE_PLAY).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val forwardIntent = PendingIntent.getBroadcast(
            this,
            103,
            Intent(ACTION_PIP_FORWARD).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIcon = Icon.createWithResource(
            this,
            if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
        val actions = listOf(
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_rew),
                "Rewind",
                "Rewind",
                rewindIntent
            ),
            RemoteAction(
                playPauseIcon,
                if (playing) "Pause" else "Play",
                if (playing) "Pause" else "Play",
                playPauseIntent
            ),
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_ff),
                "Forward",
                "Forward",
                forwardIntent
            )
        )

        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(actions)
            .build()
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(buildPipParams(isVideoPlaying))
        }
    }

    private fun updatePipActions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mixViewModel.activeUri != null) {
            runCatching { setPictureInPictureParams(buildPipParams(isVideoPlaying)) }
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.data?.let { uri ->
                    val scheme = uri.scheme?.lowercase()
                    if (scheme == "http" || scheme == "https" || scheme == "rtsp") {
                        mixViewModel.openStreamUrl(uri.toString())
                    } else {
                        mixViewModel.openExternalUri(uri)
                    }
                }
            }
            Intent.ACTION_SEND -> {
                val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (streamUri != null) {
                    mixViewModel.openExternalUri(streamUri)
                } else {
                    val sharedUrl = extractSharedStreamUrl(intent.getStringExtra(Intent.EXTRA_TEXT))
                    if (sharedUrl != null) {
                        val sharedTitle = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
                        mixViewModel.openStreamUrl(sharedUrl, sharedTitle)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (mixViewModel.activeUri != null && isVideoPlaying && autoPipEnabled) {
            enterPipMode()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!inPipModeState.value) {
            preferencesRef?.lockVault()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipModeState.value = isInPictureInPictureMode
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipReceiver) }
        super.onDestroy()
    }

    private fun readPermissionState(): Pair<Boolean, Boolean> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val full = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED
            val partial = !full && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            ) == PackageManager.PERMISSION_GRANTED
            full to partial
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val full = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED
            full to false
        } else {
            val full = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
            full to false
        }
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        startActivity(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_TOGGLE_PLAY)
            addAction(ACTION_PIP_REWIND)
            addAction(ACTION_PIP_FORWARD)
        }
        ContextCompat.registerReceiver(this, pipReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        val permissionsToRequest = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        setContent {
            val prefs = rememberPlayerPreferences(this)
            preferencesRef = prefs
            autoPipEnabled = prefs.autoPip

            MixPlayerTheme(accentPreset = prefs.accentPreset) {
                var activeTab by remember { mutableStateOf(AppTab.HOME) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    val (full, partial) = readPermissionState()
                    mixViewModel.updatePermissionState(full, partial)
                }

                val openFileLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        mixViewModel.openExternalUri(uri)
                    }
                }

                val deleteLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        mixViewModel.loadVideos()
                    }
                }

                LaunchedEffect(Unit) {
                    val (full, partial) = readPermissionState()
                    mixViewModel.updatePermissionState(full, partial)
                }

                val publicVideos = remember(mixViewModel.videos, prefs.vaultVideoIds) {
                    mixViewModel.videos.filter { !prefs.vaultVideoIds.contains(it.id) }
                }

                val activeUri = mixViewModel.activeUri
                if (activeUri != null) {
                    VideoPlayerScreen(
                        videoId = mixViewModel.activeVideoId,
                        videoUri = activeUri,
                        playbackNonce = mixViewModel.playbackNonce,
                        title = mixViewModel.activeTitle,
                        isVaultVideo = mixViewModel.isPlayingVaultVideo,
                        prefs = prefs,
                        isInPipMode = inPipModeState.value,
                        hasNext = mixViewModel.hasNext(prefs.repeatMode),
                        hasPrevious = mixViewModel.hasPrevious(prefs.repeatMode),
                        nextVideo = mixViewModel.peekNext(prefs.repeatMode),
                        pipCommands = pipCommands,
                        onEnterPip = { enterPipMode() },
                        onPlayingChanged = { playing ->
                            isVideoPlaying = playing
                            updatePipActions()
                        },
                        onNext = { mixViewModel.playNext(prefs.repeatMode) },
                        onPrevious = { mixViewModel.playPrevious(prefs.repeatMode) },
                        onBack = { mixViewModel.closePlayer() }
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "tabTransition",
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                                when (tab) {
                                    AppTab.HOME -> HomeDashboardScreen(
                                        videos = publicVideos,
                                        isLoading = mixViewModel.isLoading,
                                        hasAccess = mixViewModel.hasAnyMediaAccess,
                                        hasPartialAccess = mixViewModel.hasPartialPermission,
                                        prefs = prefs,
                                        onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                                        onOpenAppSettings = { openAppSettings() },
                                        onOpenFilePicker = { openFileLauncher.launch(arrayOf("video/*")) },
                                        onStreamUrl = { url, streamTitle -> mixViewModel.openStreamUrl(url, streamTitle) },
                                        onVideoClick = { video, queue -> mixViewModel.playVideo(video, queue) },
                                        onOpenLibrary = { activeTab = AppTab.LIBRARY }
                                    )

                                    AppTab.LIBRARY -> VideoLibraryScreen(
                                        videos = publicVideos,
                                        isLoading = mixViewModel.isLoading,
                                        foldersMode = false,
                                        prefs = prefs,
                                        onRefresh = { mixViewModel.loadVideos() },
                                        onRequestDelete = { video ->
                                            mixViewModel.requestDeleteVideo(
                                                video = video,
                                                onNeedConfirmation = { sender ->
                                                    deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                                },
                                                onDeleted = {}
                                            )
                                        },
                                        onVideoClick = { video, queue -> mixViewModel.playVideo(video, queue) }
                                    )

                                    AppTab.FOLDERS -> VideoLibraryScreen(
                                        videos = publicVideos,
                                        isLoading = mixViewModel.isLoading,
                                        foldersMode = true,
                                        prefs = prefs,
                                        onRefresh = { mixViewModel.loadVideos() },
                                        onRequestDelete = { video ->
                                            mixViewModel.requestDeleteVideo(
                                                video = video,
                                                onNeedConfirmation = { sender ->
                                                    deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                                },
                                                onDeleted = {}
                                            )
                                        },
                                        onVideoClick = { video, queue -> mixViewModel.playVideo(video, queue) }
                                    )

                                    AppTab.SETTINGS -> SettingsScreen(
                                        prefs = prefs,
                                        allVideos = mixViewModel.videos,
                                        onOpenAppSettings = { openAppSettings() },
                                        onPlayVideo = { video, queue ->
                                            mixViewModel.playVideo(video, queue, isVault = true)
                                        }
                                    )
                                }
                            }

                            // Floating Glass Bottom Navigation Bar
                            FloatingBottomNav(
                                activeTab = activeTab,
                                onSelect = { activeTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val ACTION_PIP_TOGGLE_PLAY = "com.mixplayer.app.PIP_TOGGLE_PLAY"
        private const val ACTION_PIP_REWIND = "com.mixplayer.app.PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "com.mixplayer.app.PIP_FORWARD"
    }
}

@Composable
private fun FloatingBottomNav(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = LocalIsLightTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val rimBrush = if (isLight) {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.22f),
                Color(0xFFDCE2EF),
                secondary.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.18f),
                primary.copy(alpha = 0.30f),
                secondary.copy(alpha = 0.26f)
            )
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = if (isLight) 12.dp else 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val tint by animateColorAsState(
                    targetValue = when {
                        selected && isLight -> primary
                        selected -> Color.White
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "navTint"
                )
                val bgColor by animateColorAsState(
                    targetValue = when {
                        selected && isLight -> primary.copy(alpha = 0.12f)
                        selected -> primary.copy(alpha = 0.22f)
                        else -> Color.Transparent
                    },
                    label = "navBg"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(bgColor)
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(primary, secondary)))
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = when {
                            selected && isLight -> primary
                            selected -> secondary
                            else -> tint
                        },
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
