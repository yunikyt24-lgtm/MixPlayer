package com.mixplayer.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.mixplayer.app.data.formatRemaining
import com.mixplayer.app.ui.components.AmbientAuroraBackground
import com.mixplayer.app.ui.components.DurationGlassChip
import com.mixplayer.app.ui.components.LuxuryGlassCard
import com.mixplayer.app.ui.components.NeonProgressBar
import com.mixplayer.app.ui.components.ResolutionGlowBadge
import com.mixplayer.app.ui.components.VideoThumbnail
import com.mixplayer.app.ui.theme.LocalIsLightTheme

private enum class HomeFilter(val label: String) {
    ALL("All"),
    HD_4K("4K / HD"),
    FAVOURITES("Favourites"),
    SHORT_CLIPS("Short (<5m)")
}

@Composable
fun HomeDashboardScreen(
    videos: List<VideoItem>,
    isLoading: Boolean,
    hasAccess: Boolean,
    hasPartialAccess: Boolean,
    prefs: PlayerPreferences,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onStreamUrl: (url: String, title: String) -> Unit,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onOpenLibrary: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(HomeFilter.ALL) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var streamUrlInput by remember { mutableStateOf("") }
    var streamTitleInput by remember { mutableStateOf("") }

    val videoMap = remember(videos) { videos.associateBy { it.id } }

    val hdCount = remember(videos) {
        videos.count { maxOf(it.width, it.height) >= 1200 }
    }

    val continueWatching = remember(videos, prefs.positionsMap, prefs.recentIds) {
        val ordered = prefs.recentIds.mapNotNull { videoMap[it] }
        val inProgress = ordered.filter { prefs.getPlaybackPosition(it.id) > 1_500L }
        inProgress.ifEmpty { videos.filter { prefs.getPlaybackPosition(it.id) > 1_500L } }
    }

    val recentlyPlayed = remember(videos, prefs.recentIds) {
        prefs.recentIds.mapNotNull { videoMap[it] }.take(12)
    }

    val favourites = remember(videos, prefs.favourites) {
        videos.filter { prefs.favourites.contains(it.id) }
    }

    val categoryFiltered = remember(videos, activeFilter, prefs.favourites) {
        when (activeFilter) {
            HomeFilter.ALL -> videos
            HomeFilter.HD_4K -> videos.filter { maxOf(it.width, it.height) >= 1200 }
            HomeFilter.FAVOURITES -> videos.filter { prefs.favourites.contains(it.id) }
            HomeFilter.SHORT_CLIPS -> videos.filter { it.durationMs in 1L..300_000L }
        }
    }

    val searchResults = remember(videos, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else videos.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.folderName.contains(searchQuery, ignoreCase = true)
        }
    }

    AmbientAuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Futuristic Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "MIX",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.6.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "PLAYER",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Light,
                                letterSpacing = 1.6.sp
                            ),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                    )
                                )
                        )
                    }
                    Text(
                        text = if (hasAccess) {
                            "${videos.size} VIDEOS • $hdCount HD/4K READY"
                        } else {
                            "NEXT-GEN CINEMA ENGINE"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FuturisticHeaderAction(
                        icon = Icons.Default.FolderOpen,
                        label = "File",
                        onClick = onOpenFilePicker
                    )
                    FuturisticHeaderAction(
                        icon = Icons.Default.Link,
                        label = "Stream",
                        accent = true,
                        onClick = { showStreamDialog = true }
                    )
                }
            }

            if (!hasAccess) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Grant media access to unlock your cinematic video library, or open a local file / network stream above.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRequestPermission,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Allow Access", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenAppSettings,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Settings")
                        }
                    }
                }
            } else {
                if (hasPartialAccess) {
                    LuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        cornerRadius = 12.dp,
                        glowAccent = true,
                        onClick = onRequestPermission
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Limited media access active. Tap to allow more videos.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Manage",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Neon Glass Search Bar
                val isLightTheme = LocalIsLightTheme.current
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search movies, clips, folders...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = if (isLightTheme) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = if (isLightTheme) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = if (isLightTheme) Color(0xFFD5DCEB) else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isLightTheme) 0.98f else 0.90f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isLightTheme) 0.96f else 0.88f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (searchQuery.isNotBlank()) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (searchResults.isEmpty()) {
                            item {
                                Text(
                                    text = "No videos match \"$searchQuery\"",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            items(searchResults, key = { it.id }) { video ->
                                CompactVideoCard(
                                    video = video,
                                    progressFraction = computeProgress(prefs, video),
                                    isFavourite = prefs.favourites.contains(video.id),
                                    onToggleFavourite = { prefs.toggleFavourite(video.id) },
                                    onShareClick = {
                                        VideoRepository.shareMedia(context, video.uri, video.title, video.mimeType)
                                    },
                                    onClick = { onVideoClick(video, searchResults) }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 124.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Filter Pills
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HomeFilter.entries.forEach { filter ->
                                    val selected = filter == activeFilter
                                    val primary = MaterialTheme.colorScheme.primary
                                    val secondary = MaterialTheme.colorScheme.secondary
                                    val unselectedSurface = MaterialTheme.colorScheme.surface.copy(
                                        alpha = if (isLightTheme) 0.96f else 0.90f
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                if (selected) {
                                                    Brush.horizontalGradient(
                                                        if (isLightTheme) {
                                                            listOf(primary, secondary)
                                                        } else {
                                                            listOf(primary.copy(alpha = 0.34f), secondary.copy(alpha = 0.26f))
                                                        }
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(unselectedSurface, unselectedSurface)
                                                    )
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                when {
                                                    selected && isLightTheme -> Color.Transparent
                                                    selected -> secondary.copy(alpha = 0.85f)
                                                    isLightTheme -> Color(0xFFDCE2EF)
                                                    else -> primary.copy(alpha = 0.24f)
                                                },
                                                RoundedCornerShape(20.dp)
                                            )
                                            .clickable { activeFilter = filter }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Cinema Spotlight / Continue Watching (when All filter is active)
                        if (activeFilter == HomeFilter.ALL) {
                            if (continueWatching.isNotEmpty()) {
                                item {
                                    FuturisticSectionHeader(
                                        eyebrow = "PICK UP WHERE YOU LEFT OFF",
                                        title = "Continue Watching"
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(continueWatching, key = { it.id }) { video ->
                                            val savedPos = prefs.getPlaybackPosition(video.id)
                                            val progress = if (video.durationMs > 0L) {
                                                (savedPos.toFloat() / video.durationMs).coerceIn(0f, 1f)
                                            } else 0f
                                            ContinueWatchingCard(
                                                video = video,
                                                savedPosMs = savedPos,
                                                progress = progress,
                                                onShareClick = {
                                                    VideoRepository.shareMedia(context, video.uri, video.title, video.mimeType)
                                                },
                                                onClick = { onVideoClick(video, continueWatching) }
                                            )
                                        }
                                    }
                                }
                            } else if (videos.isNotEmpty()) {
                                item {
                                    val featured = videos.first()
                                    CinemaSpotlightCard(
                                        video = featured,
                                        onShareClick = {
                                            VideoRepository.shareMedia(context, featured.uri, featured.title, featured.mimeType)
                                        },
                                        onClick = { onVideoClick(featured, videos) },
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }

                            if (recentlyPlayed.isNotEmpty()) {
                                item {
                                    FuturisticSectionHeader(
                                        eyebrow = "REPLAY",
                                        title = "Recently Played"
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(recentlyPlayed, key = { it.id }) { video ->
                                            PosterVideoCard(
                                                video = video,
                                                onShareClick = {
                                                    VideoRepository.shareMedia(context, video.uri, video.title, video.mimeType)
                                                },
                                                onClick = { onVideoClick(video, recentlyPlayed) }
                                            )
                                        }
                                    }
                                }
                            }

                            if (favourites.isNotEmpty()) {
                                item {
                                    FuturisticSectionHeader(
                                        eyebrow = "CURATED COLLECTION",
                                        title = "Favourites"
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(favourites, key = { it.id }) { video ->
                                            PosterVideoCard(
                                                video = video,
                                                onShareClick = {
                                                    VideoRepository.shareMedia(context, video.uri, video.title, video.mimeType)
                                                },
                                                onClick = { onVideoClick(video, favourites) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Filtered / Latest Videos Feed
                        item {
                            FuturisticSectionHeader(
                                eyebrow = if (activeFilter == HomeFilter.ALL) "LIBRARY FEED" else "FILTERED RESULTS",
                                title = if (activeFilter == HomeFilter.ALL) "Latest Videos" else activeFilter.label,
                                actionLabel = "See All",
                                onAction = onOpenLibrary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            if (categoryFiltered.isEmpty()) {
                                Text(
                                    text = "No videos in ${activeFilter.label}.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            } else {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val listToShow = if (activeFilter == HomeFilter.ALL) categoryFiltered.take(8) else categoryFiltered
                                    listToShow.forEach { video ->
                                        CompactVideoCard(
                                            video = video,
                                            progressFraction = computeProgress(prefs, video),
                                            isFavourite = prefs.favourites.contains(video.id),
                                            onToggleFavourite = { prefs.toggleFavourite(video.id) },
                                            onShareClick = {
                                                VideoRepository.shareMedia(context, video.uri, video.title, video.mimeType)
                                            },
                                            onClick = { onVideoClick(video, categoryFiltered) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showStreamDialog) {
            StreamUrlDialog(
                url = streamUrlInput,
                title = streamTitleInput,
                onUrlChange = { streamUrlInput = it },
                onTitleChange = { streamTitleInput = it },
                onDismiss = { showStreamDialog = false },
                onPlay = {
                    onStreamUrl(streamUrlInput, streamTitleInput)
                    showStreamDialog = false
                }
            )
        }
    }
}

private fun computeProgress(prefs: PlayerPreferences, video: VideoItem): Float {
    val saved = prefs.getPlaybackPosition(video.id)
    if (saved <= 1_500L || video.durationMs <= 0L) return 0f
    return (saved.toFloat() / video.durationMs).coerceIn(0f, 1f)
}

@Composable
private fun FuturisticHeaderAction(
    icon: ImageVector,
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val border = if (accent) {
        Brush.linearGradient(listOf(primary.copy(alpha = 0.72f), secondary.copy(alpha = 0.72f)))
    } else if (isLight) {
        Brush.linearGradient(listOf(Color(0xFFD5DCEB), Color(0xFFD5DCEB)))
    } else {
        Brush.linearGradient(listOf(primary.copy(alpha = 0.30f), secondary.copy(alpha = 0.18f)))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isLight) 0.96f else 0.90f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, border),
        shadowElevation = if (isLight) 2.dp else 0.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) {
                    if (isLight) primary else secondary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (accent && isLight) primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StreamUrlDialog(
    url: String,
    title: String,
    onUrlChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onPlay: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Play Network Stream", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Supports MP4, MKV, HLS (.m3u8), DASH (.mpd), and RTSP URLs.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = onUrlChange,
                    label = { Text("Stream URL") },
                    placeholder = { Text("https://example.com/video.m3u8") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(
                onClick = onPlay,
                enabled = url.trim().startsWith("http://") ||
                    url.trim().startsWith("https://") ||
                    url.trim().startsWith("rtsp://")
            ) {
                Text("Play")
            }
        }
    )
}

@Composable
private fun FuturisticSectionHeader(
    eyebrow: String,
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun CinemaSpotlightCard(
    video: VideoItem,
    onShareClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LuxuryGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        glowAccent = true,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            VideoThumbnail(uri = video.uri, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.10f),
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SPOTLIGHT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x9905060A))
                        .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
                video.resolutionBadge?.let { badge ->
                    ResolutionGlowBadge(text = badge)
                }
            }

            IconButton(
                onClick = onShareClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0x9905060A))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share video",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${formatDuration(video.durationMs)} • ${formatFileSize(video.sizeBytes)} • ${video.folderName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                val playTint = MaterialTheme.colorScheme.onPrimary
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = playTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "PLAY",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = playTint
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    video: VideoItem,
    savedPosMs: Long,
    progress: Float,
    onShareClick: () -> Unit,
    onClick: () -> Unit
) {
    LuxuryGlassCard(
        modifier = Modifier.width(248.dp),
        cornerRadius = 18.dp,
        glowAccent = true,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        ) {
            VideoThumbnail(uri = video.uri, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            video.resolutionBadge?.let { badge ->
                ResolutionGlowBadge(
                    text = badge,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
            }
            DurationGlassChip(
                text = formatDuration(video.durationMs),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            )
            NeonProgressBar(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatRemaining(video.durationMs, savedPosMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (LocalIsLightTheme.current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(onClick = onShareClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share video",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun PosterVideoCard(
    video: VideoItem,
    onShareClick: () -> Unit,
    onClick: () -> Unit
) {
    LuxuryGlassCard(
        modifier = Modifier.width(160.dp),
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
        ) {
            VideoThumbnail(uri = video.uri, modifier = Modifier.fillMaxSize())
            video.resolutionBadge?.let { badge ->
                ResolutionGlowBadge(
                    text = badge,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
            DurationGlassChip(
                text = formatDuration(video.durationMs),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onShareClick, modifier = Modifier.size(26.dp)) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share video",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun CompactVideoCard(
    video: VideoItem,
    progressFraction: Float = 0f,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 110.dp, height = 68.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                VideoThumbnail(uri = video.uri, modifier = Modifier.fillMaxSize())
                video.resolutionBadge?.let { badge ->
                    ResolutionGlowBadge(
                        text = badge,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    )
                }
                DurationGlassChip(
                    text = formatDuration(video.durationMs),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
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
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 18.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = if (isLight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${video.folderName} • ${formatFileSize(video.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onShareClick != null) {
                IconButton(onClick = onShareClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share video",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(onClick = onToggleFavourite, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Toggle favourite",
                    tint = if (isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (onMoreClick != null) {
                IconButton(onClick = onMoreClick, modifier = Modifier.size(34.dp)) {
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
}
