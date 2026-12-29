package com.mixplayer.app.data

import android.net.Uri

data class VideoItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long,
    val folderName: String,
    val width: Int = 0,
    val height: Int = 0,
    val dateAddedSec: Long = 0L
) {
    val resolutionBadge: String?
        get() {
            val maxDim = maxOf(width, height)
            return when {
                maxDim >= 3800 -> "4K"
                maxDim >= 1900 -> "1080p"
                maxDim >= 1200 -> "720p"
                maxDim >= 640 -> "480p"
                maxDim > 0 -> "SD"
                else -> null
            }
        }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        else -> String.format("%.0f KB", kb)
    }
}
