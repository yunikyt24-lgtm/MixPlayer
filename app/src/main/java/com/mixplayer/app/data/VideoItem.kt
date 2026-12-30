package com.mixplayer.app.data

import android.net.Uri
import kotlin.math.roundToInt

data class VideoItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long,
    val folderName: String,
    val width: Int = 0,
    val height: Int = 0,
    val dateAddedSec: Long = 0L,
    val mimeType: String = "",
    val relativePath: String = ""
) {
    val resolutionBadge: String?
        get() = computeResolutionBadge(width, height)
}

fun computeResolutionBadge(width: Int, height: Int): String? {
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

fun computeWatchedPercent(positionMs: Long, durationMs: Long): Int {
    if (durationMs <= 0L || positionMs <= 0L) return 0
    return ((positionMs.toDouble() / durationMs.toDouble()) * 100.0)
        .roundToInt()
        .coerceIn(0, 100)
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

fun formatRemaining(durationMs: Long, positionMs: Long): String {
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)
    val mins = ((remaining + 59_999L) / 60_000L).toInt()
    return if (mins >= 60) {
        val h = mins / 60
        val m = mins % 60
        "${h}h ${m}m left"
    } else {
        "${mins.coerceAtLeast(1)}m left"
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

fun extractSharedStreamUrl(rawText: String?): String? {
    if (rawText.isNullOrBlank()) return null
    val match = Regex("""(https?|rtsp)://[^\s<>"]+""", RegexOption.IGNORE_CASE).find(rawText)
    return match?.value?.trimEnd('.', ',', ')', ']', ';')
}
