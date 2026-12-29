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
import java.security.MessageDigest
import java.security.SecureRandom

enum class RepeatModeOption(val label: String) {
    OFF("No Loop"),
    ONE("Loop One"),
    ALL("Loop All")
}

object PinCrypto {
    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, saltHex: String, expectedHash: String): Boolean {
        if (pin.isEmpty() || saltHex.isEmpty() || expectedHash.isEmpty()) return false
        return MessageDigest.isEqual(
            hashPin(pin, saltHex).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}

fun parsePositionsString(raw: String): Map<Long, Long> {
    if (raw.isBlank()) return emptyMap()
    return raw.split(";").mapNotNull { entry ->
        val parts = entry.split(":")
        if (parts.size == 2) {
            val id = parts[0].toLongOrNull()
            val pos = parts[1].toLongOrNull()
            if (id != null && pos != null && pos > 0L) id to pos else null
        } else null
    }.toMap()
}

fun serializePositionsMap(map: Map<Long, Long>): String {
    return map.entries.joinToString(";") { "${it.key}:${it.value}" }
}

class PlayerPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("mixplayer_prefs", Context.MODE_PRIVATE)

    init {
        // Migrate legacy plaintext PIN if present
        val legacyPin = prefs.getString(KEY_VAULT_PIN_LEGACY, "") ?: ""
        if (legacyPin.isNotEmpty() && prefs.getString(KEY_VAULT_HASH, "").isNullOrEmpty()) {
            val salt = PinCrypto.generateSaltHex()
            val hash = PinCrypto.hashPin(legacyPin, salt)
            prefs.edit()
                .putString(KEY_VAULT_SALT, salt)
                .putString(KEY_VAULT_HASH, hash)
                .remove(KEY_VAULT_PIN_LEGACY)
                .apply()
        }
    }

    var accentPreset by mutableStateOf(
        runCatching { AccentPreset.valueOf(prefs.getString(KEY_ACCENT, AccentPreset.ELECTRIC_PURPLE.name)!!) }
            .getOrDefault(AccentPreset.ELECTRIC_PURPLE)
    )
        private set

    var autoResume by mutableStateOf(prefs.getBoolean(KEY_AUTO_RESUME, true))
        private set

    var autoPlayNext by mutableStateOf(prefs.getBoolean(KEY_AUTO_PLAY_NEXT, true))
        private set

    var showWatchPercentOverlay by mutableStateOf(prefs.getBoolean(KEY_SHOW_WATCH_PERCENT, true))
        private set

    var autoPip by mutableStateOf(prefs.getBoolean(KEY_AUTO_PIP, true))
        private set

    var backgroundPlay by mutableStateOf(prefs.getBoolean(KEY_BACKGROUND_PLAY, false))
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

    var gesturePinchZoom by mutableStateOf(prefs.getBoolean(KEY_GESTURE_PINCH_ZOOM, true))
        private set

    var gestureHoldSpeed by mutableStateOf(prefs.getBoolean(KEY_GESTURE_HOLD_SPEED, true))
        private set

    var subtitleScale by mutableFloatStateOf(prefs.getFloat(KEY_SUBTITLE_SCALE, 1.0f))
        private set

    var isGridView by mutableStateOf(prefs.getBoolean(KEY_GRID_VIEW, true))
        private set

    var repeatMode by mutableStateOf(
        runCatching { RepeatModeOption.valueOf(prefs.getString(KEY_REPEAT_MODE, RepeatModeOption.OFF.name)!!) }
            .getOrDefault(RepeatModeOption.OFF)
    )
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

    var positionsMap by mutableStateOf(
        parsePositionsString(prefs.getString(KEY_POSITIONS, "") ?: "")
    )
        private set

    var audioBoostPercent by mutableIntStateOf(prefs.getInt(KEY_AUDIO_BOOST, 100))
        private set

    var hasVaultPin by mutableStateOf(!prefs.getString(KEY_VAULT_HASH, "").isNullOrEmpty())
        private set

    var vaultVideoIds by mutableStateOf(
        prefs.getStringSet(KEY_VAULT_IDS, emptySet())?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
    )
        private set

    var isVaultUnlocked by mutableStateOf(false)
        private set

    fun updateAccent(preset: AccentPreset) {
        accentPreset = preset
        prefs.edit().putString(KEY_ACCENT, preset.name).apply()
    }

    fun updateAutoResume(enabled: Boolean) {
        autoResume = enabled
        prefs.edit().putBoolean(KEY_AUTO_RESUME, enabled).apply()
    }

    fun updateAutoPlayNext(enabled: Boolean) {
        autoPlayNext = enabled
        prefs.edit().putBoolean(KEY_AUTO_PLAY_NEXT, enabled).apply()
    }

    fun updateShowWatchPercentOverlay(enabled: Boolean) {
        showWatchPercentOverlay = enabled
        prefs.edit().putBoolean(KEY_SHOW_WATCH_PERCENT, enabled).apply()
    }

    fun updateAutoPip(enabled: Boolean) {
        autoPip = enabled
        prefs.edit().putBoolean(KEY_AUTO_PIP, enabled).apply()
    }

    fun updateBackgroundPlay(enabled: Boolean) {
        backgroundPlay = enabled
        prefs.edit().putBoolean(KEY_BACKGROUND_PLAY, enabled).apply()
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

    fun updateGesturePinchZoom(enabled: Boolean) {
        gesturePinchZoom = enabled
        prefs.edit().putBoolean(KEY_GESTURE_PINCH_ZOOM, enabled).apply()
    }

    fun updateGestureHoldSpeed(enabled: Boolean) {
        gestureHoldSpeed = enabled
        prefs.edit().putBoolean(KEY_GESTURE_HOLD_SPEED, enabled).apply()
    }

    fun updateSubtitleScale(scale: Float) {
        subtitleScale = scale
        prefs.edit().putFloat(KEY_SUBTITLE_SCALE, scale).apply()
    }

    fun updateGridView(grid: Boolean) {
        isGridView = grid
        prefs.edit().putBoolean(KEY_GRID_VIEW, grid).apply()
    }

    fun cycleRepeatMode() {
        val next = when (repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.OFF
        }
        repeatMode = next
        prefs.edit().putString(KEY_REPEAT_MODE, next.name).apply()
    }

    fun toggleFavourite(videoId: Long) {
        val updated = if (favourites.contains(videoId)) favourites - videoId else favourites + videoId
        favourites = updated
        prefs.edit().putStringSet(KEY_FAVOURITES, updated.map { it.toString() }.toSet()).apply()
    }

    fun markRecentlyPlayed(videoId: Long) {
        if (videoId <= 0L || vaultVideoIds.contains(videoId)) return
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
        prefs.edit().putString(KEY_POSITIONS, serializePositionsMap(updated)).apply()
    }

    fun getPlaybackPosition(videoId: Long): Long = positionsMap[videoId] ?: 0L

    fun clearHistory() {
        recentIds = emptyList()
        positionsMap = emptyMap()
        prefs.edit().remove(KEY_RECENT).remove(KEY_POSITIONS).apply()
    }

    fun updateAudioBoost(percent: Int) {
        val clamped = percent.coerceIn(100, 200)
        audioBoostPercent = clamped
        prefs.edit().putInt(KEY_AUDIO_BOOST, clamped).apply()
    }

    fun saveVaultPin(pin: String) {
        val salt = PinCrypto.generateSaltHex()
        val hash = PinCrypto.hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_VAULT_SALT, salt)
            .putString(KEY_VAULT_HASH, hash)
            .remove(KEY_VAULT_PIN_LEGACY)
            .apply()
        hasVaultPin = true
        isVaultUnlocked = true
    }

    fun verifyVaultPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_VAULT_SALT, "") ?: ""
        val hash = prefs.getString(KEY_VAULT_HASH, "") ?: ""
        return PinCrypto.verifyPin(pin, salt, hash)
    }

    fun unlockVault(pin: String): Boolean {
        return if (verifyVaultPin(pin)) {
            isVaultUnlocked = true
            true
        } else false
    }

    fun changeVaultPin(oldPin: String, newPin: String): Boolean {
        if (!verifyVaultPin(oldPin)) return false
        saveVaultPin(newPin)
        return true
    }

    fun disableVault(pin: String): Boolean {
        if (!verifyVaultPin(pin)) return false
        prefs.edit()
            .remove(KEY_VAULT_SALT)
            .remove(KEY_VAULT_HASH)
            .remove(KEY_VAULT_IDS)
            .apply()
        hasVaultPin = false
        isVaultUnlocked = false
        vaultVideoIds = emptySet()
        return true
    }

    fun lockVault() {
        isVaultUnlocked = false
    }

    fun toggleVaultVideo(videoId: Long) {
        val hiding = !vaultVideoIds.contains(videoId)
        val updated = if (hiding) vaultVideoIds + videoId else vaultVideoIds - videoId
        vaultVideoIds = updated
        prefs.edit().putStringSet(KEY_VAULT_IDS, updated.map { it.toString() }.toSet()).apply()

        // Scrub hidden video from public history & favourites
        if (hiding) {
            val cleanedRecent = recentIds.filter { it != videoId }
            if (cleanedRecent != recentIds) {
                recentIds = cleanedRecent
                prefs.edit().putString(KEY_RECENT, cleanedRecent.joinToString(",")).apply()
            }
            if (favourites.contains(videoId)) {
                val cleanedFavs = favourites - videoId
                favourites = cleanedFavs
                prefs.edit().putStringSet(KEY_FAVOURITES, cleanedFavs.map { it.toString() }.toSet()).apply()
            }
        }
    }

    companion object {
        private const val KEY_ACCENT = "accent_preset"
        private const val KEY_AUTO_RESUME = "auto_resume"
        private const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
        private const val KEY_SHOW_WATCH_PERCENT = "show_watch_percent"
        private const val KEY_AUTO_PIP = "auto_pip"
        private const val KEY_BACKGROUND_PLAY = "background_play"
        private const val KEY_DEFAULT_SPEED = "default_speed"
        private const val KEY_DOUBLE_TAP_SEC = "double_tap_sec"
        private const val KEY_GESTURE_BRIGHTNESS = "gesture_brightness"
        private const val KEY_GESTURE_VOLUME = "gesture_volume"
        private const val KEY_GESTURE_SEEK = "gesture_seek"
        private const val KEY_GESTURE_PINCH_ZOOM = "gesture_pinch_zoom"
        private const val KEY_GESTURE_HOLD_SPEED = "gesture_hold_speed"
        private const val KEY_SUBTITLE_SCALE = "subtitle_scale"
        private const val KEY_GRID_VIEW = "grid_view"
        private const val KEY_REPEAT_MODE = "repeat_mode"
        private const val KEY_FAVOURITES = "favourites"
        private const val KEY_RECENT = "recent_ids"
        private const val KEY_POSITIONS = "positions"
        private const val KEY_AUDIO_BOOST = "audio_boost_percent"
        private const val KEY_VAULT_PIN_LEGACY = "vault_pin"
        private const val KEY_VAULT_SALT = "vault_pin_salt"
        private const val KEY_VAULT_HASH = "vault_pin_hash"
        private const val KEY_VAULT_IDS = "vault_video_ids"
    }
}

@Composable
fun rememberPlayerPreferences(context: Context): PlayerPreferences {
    return remember { PlayerPreferences(context.applicationContext) }
}
