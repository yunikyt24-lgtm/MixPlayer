package com.mixplayer.app.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
}
