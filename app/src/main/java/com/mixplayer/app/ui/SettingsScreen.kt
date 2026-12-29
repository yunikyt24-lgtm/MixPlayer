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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mixplayer.app.data.PlayerPreferences
import com.mixplayer.app.data.VideoItem
import com.mixplayer.app.ui.components.ThumbnailCache
import com.mixplayer.app.ui.theme.AccentPreset

@Composable
fun SettingsScreen(
    prefs: PlayerPreferences,
    allVideos: List<VideoItem> = emptyList(),
    onPlayVideo: (VideoItem) -> Unit = {}
) {
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var showVaultPicker by remember { mutableStateOf(false) }
    val speedOptions = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val seekOptions = listOf(5, 10, 15, 30)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Customize playback, theme, gestures & storage",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme Customization
            item {
                SettingsSection(title = "Theme", icon = Icons.Default.Palette) {
                    Text(
                        text = "Accent Color",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = prefs.accentPreset == preset
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(preset.primary)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape
                                    )
                                    .clickable { prefs.updateAccent(preset) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = preset.label,
                                        tint = Color.Black,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = prefs.accentPreset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                        title = "Auto Picture-in-Picture",
                        subtitle = "Enter PiP when leaving the app during playback",
                        checked = prefs.autoPip,
                        onCheckedChange = { prefs.updateAutoPip(it) }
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
                    Slider(
                        value = prefs.subtitleScale,
                        onValueChange = { prefs.updateSubtitleScale(it) },
                        valueRange = 0.7f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Private Vault
            item {
                SettingsSection(
                    title = "Private Vault",
                    icon = if (prefs.isVaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock
                ) {
                    val hasPin = prefs.vaultPin.isNotEmpty()
                    Text(
                        text = if (!hasPin) {
                            "Set a 4-digit PIN to hide private videos from Home, Library, and Folders."
                        } else if (prefs.isVaultUnlocked) {
                            "Vault unlocked • ${prefs.vaultVideoIds.size} hidden video(s)"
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
                                    pinError = null
                                    showPinDialog = true
                                }
                            }
                        )
                        if (prefs.isVaultUnlocked) {
                            ChoiceChipPill(
                                label = "Manage Videos",
                                selected = false,
                                modifier = Modifier.weight(1f),
                                onClick = { showVaultPicker = true }
                            )
                        }
                    }

                    if (prefs.isVaultUnlocked) {
                        val hiddenVideos = allVideos.filter { prefs.vaultVideoIds.contains(it.id) }
                        if (hiddenVideos.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                hiddenVideos.forEach { video ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { onPlayVideo(video) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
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

            // Storage Management
            item {
                SettingsSection(title = "Storage & Data", icon = Icons.Default.Storage) {
                    val cacheMb = String.format("%.1f MB", ThumbnailCache.estimatedSizeMb())
                    SettingsActionRow(
                        title = "Clear Thumbnail Cache",
                        subtitle = "Currently using ~$cacheMb in memory",
                        onClick = {
                            ThumbnailCache.clear()
                            statusMessage = "Thumbnail cache cleared."
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsActionRow(
                        title = "Clear Watch History & Resume Data",
                        subtitle = "${prefs.recentIds.size} recent • ${prefs.positionsMap.size} saved positions",
                        onClick = {
                            prefs.clearHistory()
                            statusMessage = "Watch history & continue-watching cleared."
                        }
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

    if (showPinDialog) {
        val settingNewPin = prefs.vaultPin.isEmpty()
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = if (settingNewPin) "Create 4-Digit PIN" else "Enter Vault PIN",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                        singleLine = true,
                        label = { Text("4-digit PIN") },
                        isError = pinError != null
                    )
                    pinError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pinInput.length != 4) {
                        pinError = "Please enter exactly 4 digits."
                    } else if (settingNewPin) {
                        prefs.saveVaultPin(pinInput)
                        showPinDialog = false
                        statusMessage = "Private Vault PIN created & unlocked."
                    } else if (prefs.unlockVault(pinInput)) {
                        showPinDialog = false
                        statusMessage = "Private Vault unlocked."
                    } else {
                        pinError = "Incorrect PIN. Try again."
                    }
                }) { Text(if (settingNewPin) "Save" else "Unlock") }
            }
        )
    }

    if (showVaultPicker) {
        AlertDialog(
            onDismissRequest = { showVaultPicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Hide / Unhide Videos", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allVideos.size) { index ->
                        val video = allVideos[index]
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
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp)),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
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
                checkedThumbColor = Color.Black,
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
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
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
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
            imageVector = Icons.Default.DeleteSweep,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary
        )
    }
}
