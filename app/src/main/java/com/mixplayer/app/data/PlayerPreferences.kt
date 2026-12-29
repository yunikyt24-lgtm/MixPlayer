package com.mixplayer.app.data

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mixplayer.app.ui.theme.AccentPreset

class PlayerPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("mixplayer_prefs", Context.MODE_PRIVATE)

    var accentPreset by mutableStateOf(
        runCatching { AccentPreset.valueOf(prefs.getString(KEY_ACCENT, AccentPreset.ELECTRIC_PURPLE.name)!!) }
            .getOrDefault(AccentPreset.ELECTRIC_PURPLE)
    )
        private set

    var autoResume by mutableStateOf(prefs.getBoolean(KEY_AUTO_RESUME, true))
        private set

    var autoPip by mutableStateOf(prefs.getBoolean(KEY_AUTO_PIP, true))
        private set

    var defaultSpeed by mutableFloatStateOf(prefs.getFloat(KEY_DEFAULT_SPEED, 1.0f))
        private set

    var doubleTapSeekSec by mutableIntStateOf(prefs.getInt(KEY_DOUBLE_TAP_SEC, 10))
        private set

    var gestureBrightness by mutableStateOf(prefs.getBoolean(KEY_GESTURE_BRIGHTNESS, true))
        private set

    var gestureVolume by mutableStateOf(prefs.getBoolean(KEY_GESTURE_VOLUME, true))
        private set

    var gestureSeek by mutableStateOf(prefs.getBoolean(KEY_GESTURE_SEEK, true))
        private set

    var subtitleScale by mutableFloatStateOf(prefs.getFloat(KEY_SUBTITLE_SCALE, 1.0f))
        private set

    var isGridView by mutableStateOf(prefs.getBoolean(KEY_GRID_VIEW, true))
        private set

    var favourites by mutableStateOf(
        prefs.getStringSet(KEY_FAVOURITES, emptySet())?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    )
        private set

    var recentIds by mutableStateOf(
        prefs.getString(KEY_RECENT, "")
            ?.split(",")
            ?.mapNotNull { it.toLongOrNull() }
            ?: emptyList()
    )
        private set

    var positionsMap by mutableStateOf(loadPositions())
        private set

    private fun loadPositions(): Map<Long, Long> {
        val raw = prefs.getString(KEY_POSITIONS, "") ?: return emptyMap()
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = parts[0].toLongOrNull()
                val pos = parts[1].toLongOrNull()
                if (id != null && pos != null) id to pos else null
            } else null
        }.toMap()
    }

    private fun savePositions(map: Map<Long, Long>) {
        val serialized = map.entries.joinToString(";") { "${it.key}:${it.value}" }
        prefs.edit().putString(KEY_POSITIONS, serialized).apply()
    }

    fun updateAccent(preset: AccentPreset) {
        accentPreset = preset
        prefs.edit().putString(KEY_ACCENT, preset.name).apply()
    }

    fun updateAutoResume(enabled: Boolean) {
        autoResume = enabled
        prefs.edit().putBoolean(KEY_AUTO_RESUME, enabled).apply()
    }

    fun updateAutoPip(enabled: Boolean) {
        autoPip = enabled
        prefs.edit().putBoolean(KEY_AUTO_PIP, enabled).apply()
    }

    fun updateDefaultSpeed(speed: Float) {
        defaultSpeed = speed
        prefs.edit().putFloat(KEY_DEFAULT_SPEED, speed).apply()
    }

    fun updateDoubleTapSeekSec(sec: Int) {
        doubleTapSeekSec = sec
        prefs.edit().putInt(KEY_DOUBLE_TAP_SEC, sec).apply()
    }

    fun updateGestureBrightness(enabled: Boolean) {
        gestureBrightness = enabled
        prefs.edit().putBoolean(KEY_GESTURE_BRIGHTNESS, enabled).apply()
    }

    fun updateGestureVolume(enabled: Boolean) {
        gestureVolume = enabled
        prefs.edit().putBoolean(KEY_GESTURE_VOLUME, enabled).apply()
    }

    fun updateGestureSeek(enabled: Boolean) {
        gestureSeek = enabled
        prefs.edit().putBoolean(KEY_GESTURE_SEEK, enabled).apply()
    }

    fun updateSubtitleScale(scale: Float) {
        subtitleScale = scale
        prefs.edit().putFloat(KEY_SUBTITLE_SCALE, scale).apply()
    }

    fun updateGridView(grid: Boolean) {
        isGridView = grid
        prefs.edit().putBoolean(KEY_GRID_VIEW, grid).apply()
    }

    fun toggleFavourite(videoId: Long) {
        val updated = if (favourites.contains(videoId)) favourites - videoId else favourites + videoId
        favourites = updated
        prefs.edit().putStringSet(KEY_FAVOURITES, updated.map { it.toString() }.toSet()).apply()
    }

    fun markRecentlyPlayed(videoId: Long) {
        val updated = (listOf(videoId) + recentIds.filter { it != videoId }).take(30)
        recentIds = updated
        prefs.edit().putString(KEY_RECENT, updated.joinToString(",")).apply()
    }

    fun savePlaybackPosition(videoId: Long, positionMs: Long, durationMs: Long) {
        if (videoId <= 0L) return
        val updated = positionsMap.toMutableMap()
        if (durationMs > 0L && positionMs >= durationMs - 3_000L) {
            updated.remove(videoId)
        } else if (positionMs > 1_500L) {
            updated[videoId] = positionMs
        }
        positionsMap = updated
        savePositions(updated)
    }

    fun getPlaybackPosition(videoId: Long): Long = positionsMap[videoId] ?: 0L

    fun clearHistory() {
        recentIds = emptyList()
        positionsMap = emptyMap()
        prefs.edit().remove(KEY_RECENT).remove(KEY_POSITIONS).apply()
    }

    var audioBoostPercent by mutableIntStateOf(prefs.getInt(KEY_AUDIO_BOOST, 100))
        private set

    var vaultPin by mutableStateOf(prefs.getString(KEY_VAULT_PIN, "") ?: "")
        private set

    var vaultVideoIds by mutableStateOf(
        prefs.getStringSet(KEY_VAULT_IDS, emptySet())?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    )
        private set

    var isVaultUnlocked by mutableStateOf(false)
        private set

    fun updateAudioBoost(percent: Int) {
        val clamped = percent.coerceIn(100, 200)
        audioBoostPercent = clamped
        prefs.edit().putInt(KEY_AUDIO_BOOST, clamped).apply()
    }

    fun saveVaultPin(pin: String) {
        vaultPin = pin
        prefs.edit().putString(KEY_VAULT_PIN, pin).apply()
        isVaultUnlocked = pin.isNotEmpty()
    }

    fun unlockVault(pin: String): Boolean {
        return if (vaultPin.isNotEmpty() && vaultPin == pin) {
            isVaultUnlocked = true
            true
        } else false
    }

    fun lockVault() {
        isVaultUnlocked = false
    }

    fun toggleVaultVideo(videoId: Long) {
        val updated = if (vaultVideoIds.contains(videoId)) vaultVideoIds - videoId else vaultVideoIds + videoId
        vaultVideoIds = updated
        prefs.edit().putStringSet(KEY_VAULT_IDS, updated.map { it.toString() }.toSet()).apply()
    }

    companion object {
        private const val KEY_ACCENT = "accent_preset"
        private const val KEY_AUTO_RESUME = "auto_resume"
        private const val KEY_AUTO_PIP = "auto_pip"
        private const val KEY_DEFAULT_SPEED = "default_speed"
        private const val KEY_DOUBLE_TAP_SEC = "double_tap_sec"
        private const val KEY_GESTURE_BRIGHTNESS = "gesture_brightness"
        private const val KEY_GESTURE_VOLUME = "gesture_volume"
        private const val KEY_GESTURE_SEEK = "gesture_seek"
        private const val KEY_SUBTITLE_SCALE = "subtitle_scale"
        private const val KEY_GRID_VIEW = "grid_view"
        private const val KEY_FAVOURITES = "favourites"
        private const val KEY_RECENT = "recent_ids"
        private const val KEY_POSITIONS = "positions"
        private const val KEY_AUDIO_BOOST = "audio_boost_percent"
        private const val KEY_VAULT_PIN = "vault_pin"
        private const val KEY_VAULT_IDS = "vault_video_ids"
    }
}

@Composable
fun rememberPlayerPreferences(context: Context): PlayerPreferences {
    return remember { PlayerPreferences(context.applicationContext) }
}
