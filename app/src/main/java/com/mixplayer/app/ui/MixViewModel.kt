package com.mixplayer.app.ui

import android.app.Application
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mixplayer.app.data.RepeatModeOption
import com.mixplayer.app.data.VideoItem
import com.mixplayer.app.data.VideoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MixViewModel(application: Application) : AndroidViewModel(application) {
    var videos by mutableStateOf<List<VideoItem>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var hasFullPermission by mutableStateOf(false)
        private set

    var hasPartialPermission by mutableStateOf(false)
        private set

    val hasAnyMediaAccess: Boolean
        get() = hasFullPermission || hasPartialPermission

    var activeVideoId by mutableLongStateOf(-1L)
        private set

    var activeUri by mutableStateOf<Uri?>(null)
        private set

    var activeTitle by mutableStateOf("Video")
        private set

    var activeQueue by mutableStateOf<List<VideoItem>>(emptyList())
        private set

    var isPlayingVaultVideo by mutableStateOf(false)
        private set

    var playbackNonce by mutableLongStateOf(0L)
        private set

    fun updatePermissionState(full: Boolean, partial: Boolean) {
        val hadAccess = hasAnyMediaAccess
        hasFullPermission = full
        hasPartialPermission = partial
        if (hasAnyMediaAccess && (!hadAccess || videos.isEmpty())) {
            loadVideos()
        }
    }

    fun loadVideos() {
        if (!hasAnyMediaAccess) return
        viewModelScope.launch {
            isLoading = true
            videos = VideoRepository.loadVideos(getApplication())
            isLoading = false
        }
    }

    fun playVideo(video: VideoItem, queue: List<VideoItem>, isVault: Boolean = false) {
        activeQueue = queue
        activeVideoId = video.id
        activeUri = video.uri
        activeTitle = video.title
        isPlayingVaultVideo = isVault
        playbackNonce++
    }

    fun openExternalUri(uri: Uri) {
        activeQueue = emptyList()
        activeVideoId = -1L
        activeUri = uri
        isPlayingVaultVideo = false
        activeTitle = uri.lastPathSegment ?: "Video"
        playbackNonce++
        viewModelScope.launch {
            activeTitle = VideoRepository.resolveDisplayName(getApplication(), uri)
        }
    }

    fun openStreamUrl(rawUrl: String, customTitle: String = "") {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val uri = Uri.parse(trimmed)
        activeQueue = emptyList()
        activeVideoId = -1L
        activeUri = uri
        isPlayingVaultVideo = false
        activeTitle = customTitle.trim().ifEmpty {
            uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: uri.host ?: "Network Stream"
        }
        playbackNonce++
    }

    fun hasNext(repeatMode: RepeatModeOption): Boolean {
        if (activeQueue.isEmpty()) return false
        val idx = activeQueue.indexOfFirst { it.id == activeVideoId }
        if (idx < 0) return false
        return idx + 1 < activeQueue.size || repeatMode == RepeatModeOption.ALL
    }

    fun hasPrevious(repeatMode: RepeatModeOption): Boolean {
        if (activeQueue.isEmpty()) return false
        val idx = activeQueue.indexOfFirst { it.id == activeVideoId }
        if (idx < 0) return false
        return idx > 0 || repeatMode == RepeatModeOption.ALL
    }

    fun playNext(repeatMode: RepeatModeOption = RepeatModeOption.OFF): Boolean {
        if (activeQueue.isEmpty()) return false
        val idx = activeQueue.indexOfFirst { it.id == activeVideoId }
        if (idx < 0) return false
        val nextIndex = when {
            idx + 1 < activeQueue.size -> idx + 1
            repeatMode == RepeatModeOption.ALL -> 0
            else -> return false
        }
        val next = activeQueue[nextIndex]
        activeVideoId = next.id
        activeUri = next.uri
        activeTitle = next.title
        playbackNonce++
        return true
    }

    fun playPrevious(repeatMode: RepeatModeOption = RepeatModeOption.OFF): Boolean {
        if (activeQueue.isEmpty()) return false
        val idx = activeQueue.indexOfFirst { it.id == activeVideoId }
        if (idx < 0) return false
        val prevIndex = when {
            idx > 0 -> idx - 1
            repeatMode == RepeatModeOption.ALL -> activeQueue.lastIndex
            else -> return false
        }
        val prev = activeQueue[prevIndex]
        activeVideoId = prev.id
        activeUri = prev.uri
        activeTitle = prev.title
        playbackNonce++
        return true
    }

    fun closePlayer() {
        activeUri = null
        activeVideoId = -1L
        isPlayingVaultVideo = false
    }

    fun requestDeleteVideo(
        video: VideoItem,
        onNeedConfirmation: (IntentSender) -> Unit,
        onDeleted: () -> Unit
    ) {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = MediaStore.createDeleteRequest(ctx.contentResolver, listOf(video.uri))
            onNeedConfirmation(pendingIntent.intentSender)
        } else {
            viewModelScope.launch {
                val deleted = withContext(Dispatchers.IO) {
                    runCatching { ctx.contentResolver.delete(video.uri, null, null) > 0 }.getOrDefault(false)
                }
                if (deleted) {
                    loadVideos()
                    onDeleted()
                }
            }
        }
    }
}
