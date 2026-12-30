package com.mixplayer.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixplayer.app.data.PlayerPreferences
import com.mixplayer.app.data.VideoItem
import com.mixplayer.app.data.VideoRepository
import com.mixplayer.app.data.formatDuration
import com.mixplayer.app.data.formatFileSize
import com.mixplayer.app.ui.components.AmbientAuroraBackground
import com.mixplayer.app.ui.components.DurationGlassChip
import com.mixplayer.app.ui.components.LuxuryGlassCard
import com.mixplayer.app.ui.components.NeonProgressBar
import com.mixplayer.app.ui.components.ResolutionGlowBadge
import com.mixplayer.app.ui.components.VideoThumbnail
import com.mixplayer.app.ui.theme.LocalIsLightTheme

private enum class SortOption(val label: String) {
    NEWEST("Newest"),
    NAME("Name (A–Z)"),
    DURATION("Duration"),
    SIZE("File Size")
}

private data class FolderGroup(
    val name: String,
    val videos: List<VideoItem>,
    val totalSizeBytes: Long
)

@Composable
fun VideoLibraryScreen(
    videos: List<VideoItem>,
    isLoading: Boolean,
    foldersMode: Boolean,
    prefs: PlayerPreferences,
    onRefresh: () -> Unit,
    onRequestDelete: (VideoItem) -> Unit,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit
) {
    val context = LocalContext.current
    var selectedFolder by remember(foldersMode) { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(SortOption.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<VideoItem?>(null) }
    var infoTarget by remember { mutableStateOf<VideoItem?>(null) }

    val folders = remember(videos) {
        videos.groupBy { it.folderName }
            .map { (name, items) ->
                FolderGroup(
                    name = name,
                    videos = items,
                    totalSizeBytes = items.sumOf { it.sizeBytes }
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val displayedVideos = remember(videos, selectedFolder, sortOption) {
        val base = if (selectedFolder != null) {
            videos.filter { it.folderName == selectedFolder }
        } else videos

        when (sortOption) {
            SortOption.NEWEST -> base.sortedByDescending { it.dateAddedSec }
            SortOption.NAME -> base.sortedBy { it.title.lowercase() }
            SortOption.DURATION -> base.sortedByDescending { it.durationMs }
            SortOption.SIZE -> base.sortedByDescending { it.sizeBytes }
        }
    }

    if (selectedFolder != null) {
        BackHandler { selectedFolder = null }
    }

    AmbientAuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Futuristic Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedFolder != null) {
                    GlassIconCircle(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to folders",
                        onClick = { selectedFolder = null }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (foldersMode && selectedFolder == null) "STORAGE" else "MEDIA COLLECTION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = selectedFolder ?: if (foldersMode) "Folders" else "Video Library",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (foldersMode && selectedFolder == null) {
                            "${folders.size} folders • ${videos.size} videos"
                        } else {
                            "${displayedVideos.size} videos • ${sortOption.label}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!foldersMode || selectedFolder != null) {
                        Box {
                            GlassIconCircle(
                                icon = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort videos",
                                onClick = { showSortMenu = true }
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                color = if (option == sortOption) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            sortOption = option
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        GlassIconCircle(
                            icon = if (prefs.isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                            contentDescription = "Toggle Grid/List",
                            onClick = { prefs.updateGridView(!prefs.isGridView) }
                        )
                    }
                    GlassIconCircle(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        onClick = onRefresh
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (foldersMode && selectedFolder == null) {
                if (folders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No video folders found.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 124.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(folders, key = { it.name }) { folder ->
                            FolderLuxuryCard(
                                folder = folder,
                                onClick = { selectedFolder = folder.name }
                            )
                        }
                    }
                }
            } else if (displayedVideos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No videos found.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (prefs.isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 164.dp),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 124.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedVideos, key = { it.id }) { video ->
                        val saved = prefs.getPlaybackPosition(video.id)
                        val progress = if (saved > 1_500L && video.durationMs > 0L) {
                            (saved.toFloat() / video.durationMs).coerceIn(0f, 1f)
                        } else 0f
                        VideoGridCard(
                            video = video,
                            progressFraction = progress,
                            isFavourite = prefs.favourites.contains(video.id),
                            onToggleFavourite = { prefs.toggleFavourite(video.id) },
                            onShareClick = {
                                VideoRepository.shareMedia(context, video.uri, video.title, video.mimeType)
                            },
                            onMoreClick = { actionTarget = video },
                            onClick = { onVideoClick(video, displayedVideos) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayedVideos, key = { it.id }) { video ->
                        val saved = prefs.getPlaybackPosition(video.id)
                        val progress = if (saved > 1_500L && video.durationMs > 0L) {
                            (saved.toFloat() / video.durationMs).coerceIn(0f, 1f)
                        } else 0f
                        CompactVideoCard(
                            video = video,
                            progressFraction = progress,
                            isFavourite = prefs.favourites.contains(video.id),
                            onToggleFavourite = { prefs.toggleFavourite(video.id) },
                            onShareClick = {
                                VideoRepository.shareMedia(context, video.uri, video.title, video.mimeType)
                            },
                            onMoreClick = { actionTarget = video },
                            onClick = { onVideoClick(video, displayedVideos) }
                        )
                    }
                }
            }
        }
    }

    actionTarget?.let { target ->
        val isFav = prefs.favourites.contains(target.id)
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = target.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ActionSheetItem(
                        icon = Icons.Default.PlayArrow,
                        label = "Play Video",
                        onClick = {
                            actionTarget = null
                            onVideoClick(target, displayedVideos)
                        }
                    )
                    ActionSheetItem(
                        icon = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        label = if (isFav) "Remove from Favourites" else "Add to Favourites",
                        onClick = {
                            prefs.toggleFavourite(target.id)
                            actionTarget = null
                        }
                    )
                    if (prefs.hasVaultPin) {
                        ActionSheetItem(
                            icon = Icons.Default.Lock,
                            label = "Hide in Private Vault",
                            onClick = {
                                prefs.toggleVaultVideo(target.id)
                                actionTarget = null
                            }
                        )
                    }
                    ActionSheetItem(
                        icon = Icons.Default.Share,
                        label = "Share Video",
                        onClick = {
                            VideoRepository.shareMedia(context, target.uri, target.title, target.mimeType)
                            actionTarget = null
                        }
                    )
                    ActionSheetItem(
                        icon = Icons.Default.Info,
                        label = "Media Info",
                        onClick = {
                            infoTarget = target
                            actionTarget = null
                        }
                    )
                    ActionSheetItem(
                        icon = Icons.Default.DeleteOutline,
                        label = "Delete from Device",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            actionTarget = null
                            onRequestDelete(target)
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTarget = null }) { Text("Close") }
            }
        )
    }

    infoTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Media Info", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoLine("Title", target.title)
                    InfoLine("Folder", target.folderName)
                    InfoLine("Duration", formatDuration(target.durationMs))
                    InfoLine("File Size", formatFileSize(target.sizeBytes))
                    if (target.width > 0 && target.height > 0) {
                        InfoLine("Resolution", "${target.width} × ${target.height} (${target.resolutionBadge ?: "SD"})")
                    }
                    if (target.mimeType.isNotBlank()) {
                        InfoLine("Format", target.mimeType)
                    }
                    if (target.relativePath.isNotBlank()) {
                        InfoLine("Location", target.relativePath)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoTarget = null }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun GlassIconCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isLight) 0.96f else 0.90f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (isLight) Color(0xFFDCE2EF) else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        ),
        shadowElevation = if (isLight) 2.dp else 0.dp,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ActionSheetItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = tint, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun FolderLuxuryCard(
    folder: FolderGroup,
    onClick: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = if (isLight) 0.14f else 0.25f),
                                secondary.copy(alpha = if (isLight) 0.12f else 0.18f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = if (isLight) 0.32f else 0.48f),
                                secondary.copy(alpha = if (isLight) 0.26f else 0.38f)
                            )
                        ),
                        RoundedCornerShape(15.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = if (isLight) primary else Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${folder.videos.size} ${if (folder.videos.size == 1) "video" else "videos"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLight) primary else secondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                (if (isLight) primary else secondary).copy(alpha = if (isLight) 0.10f else 0.14f)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                    Text(
                        text = formatFileSize(folder.totalSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VideoGridCard(
    video: VideoItem,
    progressFraction: Float,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onShareClick: () -> Unit,
    onMoreClick: () -> Unit,
    onClick: () -> Unit
) {
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        ) {
            VideoThumbnail(uri = video.uri, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                        )
                    )
            )
            video.resolutionBadge?.let { badge ->
                ResolutionGlowBadge(
                    text = badge,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                )
            }
            IconButton(
                onClick = onToggleFavourite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(32.dp)
            ) {
                Icon(
                    imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favourite",
                    tint = if (isFavourite) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            DurationGlassChip(
                text = formatDuration(video.durationMs),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(7.dp)
            )
            if (progressFraction > 0.01f) {
                NeonProgressBar(
                    progress = progressFraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 11.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = formatFileSize(video.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onShareClick, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share video",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = onMoreClick, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More actions",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
