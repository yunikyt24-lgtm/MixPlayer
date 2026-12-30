package com.mixplayer.app.data

import android.app.Activity
import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

object VideoRepository {
    suspend fun loadVideos(context: Context): List<VideoItem> = withContext(Dispatchers.IO) {
        val videos = mutableListOf<VideoItem>()
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.RELATIVE_PATH
        } else {
            MediaStore.Video.Media.DATA
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
            pathColumn
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
            val pathCol = cursor.getColumnIndex(pathColumn)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "Unknown Video"
                val duration = cursor.getLong(durationCol)
                val size = cursor.getLong(sizeCol)
                val folder = cursor.getString(bucketCol) ?: "Videos"
                val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                val relPath = if (pathCol >= 0) cursor.getString(pathCol) ?: "" else ""
                val contentUri = ContentUris.withAppendedId(collection, id)

                videos.add(
                    VideoItem(
                        id = id,
                        title = name,
                        uri = contentUri,
                        durationMs = duration,
                        sizeBytes = size,
                        folderName = folder,
                        width = width,
                        height = height,
                        dateAddedSec = dateAdded,
                        mimeType = mimeType,
                        relativePath = relPath
                    )
                )
            }
        }
        videos
    }

    suspend fun resolveDisplayName(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        runCatching {
            if (uri.scheme == "http" || uri.scheme == "https" || uri.scheme == "rtsp") {
                return@runCatching uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: uri.host ?: "Network Stream"
            }
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) return@runCatching cursor.getString(idx)
                    }
                }
            uri.lastPathSegment?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: "Video"
    }

    @Suppress("DEPRECATION")
    private fun resolveShareableUri(context: Context, uri: Uri): Uri? {
        if (uri.scheme?.equals("file", ignoreCase = true) != true) return uri
        val path = uri.path ?: return uri
        return runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Video.Media._ID),
                "${MediaStore.Video.Media.DATA} = ?",
                arrayOf(path),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID))
                    ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                } else null
            }
        }.getOrNull() ?: uri
    }

    fun shareMedia(context: Context, uri: Uri, title: String, mimeType: String = "") {
        val scheme = uri.scheme?.lowercase(Locale.ENGLISH)
        val safeTitle = title.ifBlank { "MixPlayer Video" }
        val sendIntent = if (scheme == "http" || scheme == "https" || scheme == "rtsp") {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, safeTitle)
                putExtra(Intent.EXTRA_TEXT, uri.toString())
            }
        } else {
            val shareUri = resolveShareableUri(context, uri) ?: uri
            val resolvedType = mimeType.ifBlank {
                runCatching { context.contentResolver.getType(shareUri) }.getOrNull().orEmpty()
            }.ifBlank { "video/*" }
            Intent(Intent.ACTION_SEND).apply {
                type = resolvedType
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, safeTitle)
                putExtra(Intent.EXTRA_TITLE, safeTitle)
                clipData = ClipData.newUri(context.contentResolver, safeTitle, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val chooser = Intent.createChooser(sendIntent, "Share Video").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "Unable to share this video", Toast.LENGTH_SHORT).show()
        }
    }
}
