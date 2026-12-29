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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.mixplayer.app.data.VideoItem
import com.mixplayer.app.data.VideoRepository
import com.mixplayer.app.ui.VideoListScreen
import com.mixplayer.app.ui.VideoPlayerScreen
import com.mixplayer.app.ui.theme.MixPlayerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var isVideoActive = false
    private var isVideoPlaying = false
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
        if (isVideoActive && isVideoPlaying) {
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
            MixPlayerTheme {
                val scope = rememberCoroutineScope()
                var hasPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(this, permission) ==
                            PackageManager.PERMISSION_GRANTED
                    )
                }
                var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
                var isLoading by remember { mutableStateOf(false) }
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

                if (activeUri != null) {
                    BackHandler {
                        activeUri = null
                    }
                    VideoPlayerScreen(
                        videoUri = activeUri!!,
                        title = activeTitle,
                        isInPipMode = inPipModeState.value,
                        onEnterPip = { enterPipMode() },
                        onPlayingChanged = { playing -> isVideoPlaying = playing },
                        onBack = { activeUri = null }
                    )
                } else {
                    VideoListScreen(
                        videos = videos,
                        isLoading = isLoading,
                        hasPermission = hasPermission,
                        onRequestPermission = { permissionLauncher.launch(permission) },
                        onRefresh = { loadAllVideos() },
                        onVideoClick = { video ->
                            activeUri = video.uri
                            activeTitle = video.title
                        }
                    )
                }
            }
        }
    }
}
