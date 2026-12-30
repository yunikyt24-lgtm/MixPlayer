package com.mixplayer.app.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mixplayer.app.data.PlayerPreferences
import com.mixplayer.app.data.VideoItem
import com.mixplayer.app.data.formatDuration
import com.mixplayer.app.ui.components.AmbientAuroraBackground
import com.mixplayer.app.ui.components.LuxuryGlassCard
import com.mixplayer.app.ui.components.SleekCinemaSeekBar
import com.mixplayer.app.ui.components.ThumbnailCache
import com.mixplayer.app.ui.components.VideoThumbnail
import com.mixplayer.app.ui.theme.AccentPreset
import com.mixplayer.app.ui.theme.LocalIsLightTheme

private enum class VaultDialogMode { NONE, CREATE_PIN, UNLOCK, CHANGE_PIN, DISABLE_VAULT }

@Composable
fun SettingsScreen(
    prefs: PlayerPreferences,
    allVideos: List<VideoItem> = emptyList(),
    onOpenAppSettings: () -> Unit = {},
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit = { _, _ -> }
) {
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var vaultDialogMode by remember { mutableStateOf(VaultDialogMode.NONE) }
    var pinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var showVaultPicker by remember { mutableStateOf(false) }
    var vaultSearchQuery by remember { mutableStateOf("") }

    val speedOptions = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val seekOptions = listOf(5, 10, 15, 30)

    AmbientAuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "CONTROL CENTER",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Customize playback, theme, gestures, vault & storage",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 124.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Futuristic Status Banner
                item {
                    LuxuryGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        glowAccent = true
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "MIXENGINE v2.0",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.1.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${allVideos.size} Media • DSP Boost ${prefs.audioBoostPercent}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = when {
                                    !prefs.hasVaultPin -> "NO VAULT"
                                    prefs.isVaultUnlocked -> "UNLOCKED"
                                    else -> "SECURED"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (LocalIsLightTheme.current) Color.White else Color.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.secondary,
                                                MaterialTheme.colorScheme.primary
                                            )
                                        )
                                    )
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Theme Customization (1 Light Theme + 8 Dark Themes)
                item {
                    val isLightTheme = LocalIsLightTheme.current
                    val lightPresets = remember { AccentPreset.entries.filter { it.isLight } }
                    val darkPresets = remember { AccentPreset.entries.filter { !it.isLight } }

                    SettingsSection(title = "Theme & Appearance", icon = Icons.Default.Palette) {
                        Text(
                            text = "Choose Pearl White (Light Mode) or any of the 8 premium Dark themes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Featured Light Theme Card
                        lightPresets.forEach { preset ->
                            val selected = prefs.accentPreset == preset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFFFFFF))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) preset.primary else Color(0xFFD5DCEB),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { prefs.updateAccent(preset) }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(preset.primary, preset.secondary))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Default.Check else Icons.Default.LightMode,
                                        contentDescription = preset.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0D111A)
                                    )
                                    Text(
                                        text = "Crisp daylight white surfaces • High contrast",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF566176)
                                    )
                                }
                                Text(
                                    text = if (selected) "ACTIVE" else "LIGHT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) Color.White else preset.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (selected) preset.primary else preset.primary.copy(alpha = 0.12f)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // 8 Dark Themes Grid (always previewed on dark obsidian swatches)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            darkPresets.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowPresets.forEach { preset ->
                                        val selected = prefs.accentPreset == preset
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (selected) {
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                preset.primary.copy(alpha = 0.28f),
                                                                preset.surfaceVariant
                                                            )
                                                        )
                                                    } else {
                                                        Brush.horizontalGradient(
                                                            listOf(preset.surfaceVariant, preset.surfaceVariant)
                                                        )
                                                    }
                                                )
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = when {
                                                        selected -> preset.primary
                                                        isLightTheme -> Color(0xFF0D111A).copy(alpha = 0.14f)
                                                        else -> Color.White.copy(alpha = 0.10f)
                                                    },
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable { prefs.updateAccent(preset) }
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(listOf(preset.primary, preset.secondary))
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = preset.label,
                                                        tint = Color.Black,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = Color(0xFFF6F8FC),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

            // Playback Customization
            item {
                SettingsSection(title = "Playback", icon = Icons.Default.PlayCircle) {
                    SettingsSwitchRow(
                        title = "Auto Resume",
                        subtitle = "Continue videos from where you left off",
                        checked = prefs.autoResume,
                        onCheckedChange = { prefs.updateAutoResume(it) }
                    )
                    SettingsSwitchRow(
                        title = "Auto-Play Next Video",
                        subtitle = "Show Up Next countdown and play next video automatically",
                        checked = prefs.autoPlayNext,
                        onCheckedChange = { prefs.updateAutoPlayNext(it) }
                    )
                    SettingsSwitchRow(
                        title = "Live Watch % Indicator",
                        subtitle = "Show watched percentage badge while video plays",
                        checked = prefs.showWatchPercentOverlay,
                        onCheckedChange = { prefs.updateShowWatchPercentOverlay(it) }
                    )
                    SettingsSwitchRow(
                        title = "Auto Picture-in-Picture",
                        subtitle = "Enter PiP when leaving the app during playback",
                        checked = prefs.autoPip,
                        onCheckedChange = { prefs.updateAutoPip(it) }
                    )
                    SettingsSwitchRow(
                        title = "Background Audio",
                        subtitle = "Keep audio playing when minimized (if Auto PiP is off)",
                        checked = prefs.backgroundPlay,
                        onCheckedChange = { prefs.updateBackgroundPlay(it) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Default Speed: ${prefs.defaultSpeed}x",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        speedOptions.forEach { spd ->
                            ChoiceChipPill(
                                label = "${spd}x",
                                selected = prefs.defaultSpeed == spd,
                                modifier = Modifier.weight(1f),
                                onClick = { prefs.updateDefaultSpeed(spd) }
                            )
                        }
                    }
                }
            }

            // Gesture Customization
            item {
                SettingsSection(title = "Gestures", icon = Icons.Default.TouchApp) {
                    SettingsSwitchRow(
                        title = "Brightness Swipe",
                        subtitle = "Swipe up/down on left side of player",
                        checked = prefs.gestureBrightness,
                        onCheckedChange = { prefs.updateGestureBrightness(it) }
                    )
                    SettingsSwitchRow(
                        title = "Volume Swipe",
                        subtitle = "Swipe up/down on right side of player",
                        checked = prefs.gestureVolume,
                        onCheckedChange = { prefs.updateGestureVolume(it) }
                    )
                    SettingsSwitchRow(
                        title = "Horizontal Seek Swipe",
                        subtitle = "Swipe left/right to scrub through video",
                        checked = prefs.gestureSeek,
                        onCheckedChange = { prefs.updateGestureSeek(it) }
                    )
                    SettingsSwitchRow(
                        title = "Pinch to Zoom & Pan",
                        subtitle = "Pinch with two fingers to zoom up to 300%",
                        checked = prefs.gesturePinchZoom,
                        onCheckedChange = { prefs.updateGesturePinchZoom(it) }
                    )
                    SettingsSwitchRow(
                        title = "Hold for 2x Speed",
                        subtitle = "Long-press video to play at 2.0x temporarily",
                        checked = prefs.gestureHoldSpeed,
                        onCheckedChange = { prefs.updateGestureHoldSpeed(it) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Double-tap Seek: ${prefs.doubleTapSeekSec}s",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        seekOptions.forEach { sec ->
                            ChoiceChipPill(
                                label = "${sec}s",
                                selected = prefs.doubleTapSeekSec == sec,
                                modifier = Modifier.weight(1f),
                                onClick = { prefs.updateDoubleTapSeekSec(sec) }
                            )
                        }
                    }
                }
            }

            // Subtitle Customization
            item {
                SettingsSection(title = "Subtitles", icon = Icons.Default.Subtitles) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Subtitle Size",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${(prefs.subtitleScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SleekCinemaSeekBar(
                        progress = ((prefs.subtitleScale - 0.7f) / 0.9f).coerceIn(0f, 1f),
                        onProgressChange = { frac ->
                            val scaled = (0.7f + frac * 0.9f).coerceIn(0.7f, 1.6f)
                            prefs.updateSubtitleScale(scaled)
                        },
                        onLightSurface = LocalIsLightTheme.current,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Private Vault
            item {
                SettingsSection(
                    title = "Private Vault",
                    icon = if (prefs.isVaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock
                ) {
                    val hasPin = prefs.hasVaultPin
                    Text(
                        text = if (!hasPin) {
                            "Set a 4-digit PIN (SHA-256 protected) to hide private videos from Home, Library, and Folders."
                        } else if (prefs.isVaultUnlocked) {
                            "Vault unlocked • ${prefs.vaultVideoIds.size} hidden video(s) • Auto-locks on background"
                        } else {
                            "Vault locked • ${prefs.vaultVideoIds.size} hidden video(s)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChoiceChipPill(
                            label = when {
                                !hasPin -> "Set 4-Digit PIN"
                                prefs.isVaultUnlocked -> "Lock Vault"
                                else -> "Unlock Vault"
                            },
                            selected = prefs.isVaultUnlocked,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (prefs.isVaultUnlocked) {
                                    prefs.lockVault()
                                    statusMessage = "Private Vault locked."
                                } else {
                                    pinInput = ""
                                    newPinInput = ""
                                    pinError = null
                                    vaultDialogMode = if (!hasPin) VaultDialogMode.CREATE_PIN else VaultDialogMode.UNLOCK
                                }
                            }
                        )
                        if (prefs.isVaultUnlocked) {
                            ChoiceChipPill(
                                label = "Manage Videos",
                                selected = false,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    vaultSearchQuery = ""
                                    showVaultPicker = true
                                }
                            )
                        }
                    }

                    if (hasPin && prefs.isVaultUnlocked) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChoiceChipPill(
                                label = "Change PIN",
                                selected = false,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pinInput = ""
                                    newPinInput = ""
                                    pinError = null
                                    vaultDialogMode = VaultDialogMode.CHANGE_PIN
                                }
                            )
                            ChoiceChipPill(
                                label = "Remove Vault",
                                selected = false,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pinInput = ""
                                    newPinInput = ""
                                    pinError = null
                                    vaultDialogMode = VaultDialogMode.DISABLE_VAULT
                                }
                            )
                        }

                        val hiddenVideos = allVideos.filter { prefs.vaultVideoIds.contains(it.id) }
                        if (hiddenVideos.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                hiddenVideos.forEach { video ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { onPlayVideo(video, hiddenVideos) }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VideoThumbnail(
                                            uri = video.uri,
                                            modifier = Modifier
                                                .size(width = 64.dp, height = 40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = video.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatDuration(video.durationMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        TextButton(onClick = { prefs.toggleVaultVideo(video.id) }) {
                                            Text("Unhide")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Storage & Permissions Management
            item {
                SettingsSection(title = "Storage & Permissions", icon = Icons.Default.Storage) {
                    val cacheMb = String.format("%.1f MB", ThumbnailCache.estimatedSizeMb())
                    SettingsActionRow(
                        title = "Clear Thumbnail Cache",
                        subtitle = "Currently using ~$cacheMb in memory",
                        icon = Icons.Default.DeleteSweep,
                        onClick = {
                            ThumbnailCache.clear()
                            statusMessage = "Thumbnail cache cleared."
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsActionRow(
                        title = "Clear Watch History & Resume Data",
                        subtitle = "${prefs.recentIds.size} recent • ${prefs.positionsMap.size} saved positions",
                        icon = Icons.Default.DeleteSweep,
                        onClick = {
                            prefs.clearHistory()
                            statusMessage = "Watch history & continue-watching cleared."
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsActionRow(
                        title = "App Permissions",
                        subtitle = "Manage video access in Android Settings",
                        icon = Icons.Default.AdminPanelSettings,
                        onClick = onOpenAppSettings
                    )
                    statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
    }

    // Masked PIN Dialog (Create / Unlock / Change / Disable)
    if (vaultDialogMode != VaultDialogMode.NONE) {
        val titleText = when (vaultDialogMode) {
            VaultDialogMode.CREATE_PIN -> "Create 4-Digit PIN"
            VaultDialogMode.UNLOCK -> "Unlock Private Vault"
            VaultDialogMode.CHANGE_PIN -> "Change Vault PIN"
            VaultDialogMode.DISABLE_VAULT -> "Remove Vault Lock"
            VaultDialogMode.NONE -> ""
        }
        AlertDialog(
            onDismissRequest = { vaultDialogMode = VaultDialogMode.NONE },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(text = titleText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (vaultDialogMode == VaultDialogMode.DISABLE_VAULT) {
                        Text(
                            text = "Enter your current PIN to disable the vault and unhide all videos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = {
                            Text(
                                when (vaultDialogMode) {
                                    VaultDialogMode.CREATE_PIN -> "New 4-digit PIN"
                                    VaultDialogMode.CHANGE_PIN -> "Current 4-digit PIN"
                                    else -> "4-digit PIN"
                                }
                            )
                        },
                        isError = pinError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (vaultDialogMode == VaultDialogMode.CHANGE_PIN) {
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPinInput = it },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            label = { Text("New 4-digit PIN") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    pinError?.let { err ->
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { vaultDialogMode = VaultDialogMode.NONE }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(onClick = {
                    when (vaultDialogMode) {
                        VaultDialogMode.CREATE_PIN -> {
                            if (pinInput.length != 4) {
                                pinError = "Enter exactly 4 digits."
                            } else {
                                prefs.saveVaultPin(pinInput)
                                vaultDialogMode = VaultDialogMode.NONE
                                statusMessage = "Private Vault PIN created & unlocked."
                            }
                        }

                        VaultDialogMode.UNLOCK -> {
                            if (pinInput.length != 4) {
                                pinError = "Enter exactly 4 digits."
                            } else if (prefs.unlockVault(pinInput)) {
                                vaultDialogMode = VaultDialogMode.NONE
                                statusMessage = "Private Vault unlocked."
                            } else {
                                pinError = "Incorrect PIN. Try again."
                            }
                        }

                        VaultDialogMode.CHANGE_PIN -> {
                            if (pinInput.length != 4 || newPinInput.length != 4) {
                                pinError = "Both PINs must be 4 digits."
                            } else if (prefs.changeVaultPin(pinInput, newPinInput)) {
                                vaultDialogMode = VaultDialogMode.NONE
                                statusMessage = "Vault PIN updated."
                            } else {
                                pinError = "Current PIN is incorrect."
                            }
                        }

                        VaultDialogMode.DISABLE_VAULT -> {
                            if (pinInput.length != 4) {
                                pinError = "Enter your 4-digit PIN."
                            } else if (prefs.disableVault(pinInput)) {
                                vaultDialogMode = VaultDialogMode.NONE
                                statusMessage = "Private Vault disabled and all videos restored."
                            } else {
                                pinError = "Incorrect PIN."
                            }
                        }

                        VaultDialogMode.NONE -> Unit
                    }
                }) { Text("Confirm") }
            }
        )
    }

    // Vault Video Picker with Thumbnails & Search
    if (showVaultPicker) {
        val filtered = remember(allVideos, vaultSearchQuery) {
            if (vaultSearchQuery.isBlank()) allVideos
            else allVideos.filter { it.title.contains(vaultSearchQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showVaultPicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Hide / Unhide Videos", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vaultSearchQuery,
                        onValueChange = { vaultSearchQuery = it },
                        placeholder = { Text("Search videos...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (filtered.isEmpty()) {
                        Text(
                            text = "No videos available to manage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filtered, key = { it.id }) { video ->
                                val isHidden = prefs.vaultVideoIds.contains(video.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isHidden) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            else Color.Transparent
                                        )
                                        .clickable { prefs.toggleVaultVideo(video.id) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VideoThumbnail(
                                        uri = video.uri,
                                        modifier = Modifier
                                            .size(width = 48.dp, height = 32.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = video.folderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    if (isHidden) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Hidden",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVaultPicker = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    LuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ChoiceChipPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = if (isLight) 0.14f else 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                1.dp,
                when {
                    selected -> MaterialTheme.colorScheme.primary
                    isLight -> Color(0xFFD5DCEB)
                    else -> Color.White.copy(alpha = 0.08f)
                },
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary
        )
    }
}
