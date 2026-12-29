package com.mixplayer.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.mixplayer.app.data.VideoItem
import com.mixplayer.app.data.VideoRepository
import com.mixplayer.app.data.rememberPlayerPreferences
import com.mixplayer.app.ui.HomeDashboardScreen
import com.mixplayer.app.ui.SettingsScreen
import com.mixplayer.app.ui.VideoLibraryScreen
import com.mixplayer.app.ui.VideoPlayerScreen
import com.mixplayer.app.ui.theme.MixPlayerTheme
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    LIBRARY("Library", Icons.Default.VideoLibrary),
    FOLDERS("Folders", Icons.Default.Folder),
    SETTINGS("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    private var isVideoActive = false
    private var isVideoPlaying = false
    private var autoPipEnabled = true
    private val inPipModeState = mutableStateOf(false)

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoActive && isVideoPlaying && autoPipEnabled) {
            enterPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipModeState.value = isInPictureInPictureMode
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val externalUri: Uri? = if (intent?.action == Intent.ACTION_VIEW) intent.data else null
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        setContent {
            val prefs = rememberPlayerPreferences(this)
            autoPipEnabled = prefs.autoPip

            MixPlayerTheme(accentPreset = prefs.accentPreset) {
                val scope = rememberCoroutineScope()
                var hasPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(this, permission) ==
                            PackageManager.PERMISSION_GRANTED
                    )
                }
                var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
                var isLoading by remember { mutableStateOf(false) }
                var activeTab by remember { mutableStateOf(AppTab.HOME) }
                var activeVideoId by remember { mutableLongStateOf(-1L) }
                var activeUri by remember { mutableStateOf(externalUri) }
                var activeTitle by remember {
                    mutableStateOf(externalUri?.lastPathSegment ?: "Video")
                }

                isVideoActive = activeUri != null

                fun loadAllVideos() {
                    if (!hasPermission) return
                    scope.launch {
                        isLoading = true
                        videos = VideoRepository.loadVideos(this@MainActivity)
                        isLoading = false
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasPermission = granted
                    if (granted) loadAllVideos()
                }

                LaunchedEffect(hasPermission) {
                    if (hasPermission) loadAllVideos()
                }

                val publicVideos = remember(videos, prefs.vaultVideoIds) {
                    videos.filter { !prefs.vaultVideoIds.contains(it.id) }
                }

                if (activeUri != null) {
                    BackHandler {
                        activeUri = null
                    }
                    VideoPlayerScreen(
                        videoId = activeVideoId,
                        videoUri = activeUri!!,
                        title = activeTitle,
                        prefs = prefs,
                        isInPipMode = inPipModeState.value,
                        onEnterPip = { enterPipMode() },
                        onPlayingChanged = { playing -> isVideoPlaying = playing },
                        onVideoEnded = {
                            val list = if (prefs.vaultVideoIds.contains(activeVideoId)) {
                                videos.filter { prefs.vaultVideoIds.contains(it.id) }
                            } else {
                                publicVideos
                            }
                            val idx = list.indexOfFirst { it.id == activeVideoId }
                            if (idx >= 0 && idx + 1 < list.size) {
                                val next = list[idx + 1]
                                activeVideoId = next.id
                                activeUri = next.uri
                                activeTitle = next.title
                            }
                        },
                        onBack = { activeUri = null }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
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
                                    isLoading = isLoading,
                                    hasPermission = hasPermission,
                                    prefs = prefs,
                                    onRequestPermission = { permissionLauncher.launch(permission) },
                                    onVideoClick = { video ->
                                        activeVideoId = video.id
                                        activeUri = video.uri
                                        activeTitle = video.title
                                    },
                                    onOpenLibrary = { activeTab = AppTab.LIBRARY }
                                )

                                AppTab.LIBRARY -> VideoLibraryScreen(
                                    videos = publicVideos,
                                    isLoading = isLoading,
                                    foldersMode = false,
                                    prefs = prefs,
                                    onRefresh = { loadAllVideos() },
                                    onVideoClick = { video ->
                                        activeVideoId = video.id
                                        activeUri = video.uri
                                        activeTitle = video.title
                                    }
                                )

                                AppTab.FOLDERS -> VideoLibraryScreen(
                                    videos = publicVideos,
                                    isLoading = isLoading,
                                    foldersMode = true,
                                    prefs = prefs,
                                    onRefresh = { loadAllVideos() },
                                    onVideoClick = { video ->
                                        activeVideoId = video.id
                                        activeUri = video.uri
                                        activeTitle = video.title
                                    }
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    allVideos = videos,
                                    onPlayVideo = { video ->
                                        activeVideoId = video.id
                                        activeUri = video.uri
                                        activeTitle = video.title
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
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomNav(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(26.dp)),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xE6111318),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val tint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "navTint"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                    label = "navBg"
                )
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(bgColor)
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = tint
                    )
                }
            }
        }
    }
}
