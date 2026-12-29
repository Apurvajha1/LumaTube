package com.lumatube.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.data.model.QualityPreset
import com.lumatube.app.data.model.SponsorCategory
import com.lumatube.app.data.model.StartupTab
import com.lumatube.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "lumatube_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent_hex")
        val CUSTOM_BG = longPreferencesKey("custom_bg_hex")
        val CUSTOM_IS_DARK = booleanPreferencesKey("custom_is_dark")
        val STARTUP_TAB = stringPreferencesKey("startup_tab")
        val COMPACT_CARDS = booleanPreferencesKey("compact_cards")
        val AMBIENT_MODE = booleanPreferencesKey("ambient_mode")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val CORNER_RADIUS = intPreferencesKey("corner_radius_dp")
        val STATS_FOR_NERDS = booleanPreferencesKey("stats_for_nerds")
        val WIFI_QUALITY = intPreferencesKey("wifi_quality")
        val MOBILE_QUALITY = intPreferencesKey("mobile_quality")
        val DEFAULT_SPEED = floatPreferencesKey("default_playback_speed")
        val PITCH_CORRECTION = booleanPreferencesKey("pitch_correction")
        val DOUBLE_TAP_SEEK = intPreferencesKey("double_tap_seek_seconds")
        val SWIPE_BRIGHTNESS_VOLUME = booleanPreferencesKey("swipe_brightness_volume")
        val LONG_PRESS_2X = booleanPreferencesKey("long_press_2x_speed")
        val BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback")
        val PIP_ENABLED = booleanPreferencesKey("pip_enabled")
        val AUTO_ENTER_PIP = booleanPreferencesKey("auto_enter_pip")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val SB_ENABLED = booleanPreferencesKey("sb_enabled")
        val SB_AUTO_SKIP = booleanPreferencesKey("sb_auto_skip")
        val SB_CATEGORIES = stringSetPreferencesKey("sb_categories")
        val DEARROW_ENABLED = booleanPreferencesKey("dearrow_enabled")
        val FOCUS_MODE_ENABLED = booleanPreferencesKey("focus_mode_enabled")
        val MUTED_KEYWORDS = stringSetPreferencesKey("muted_keywords")
        val MUTED_CHANNELS = stringSetPreferencesKey("muted_channels")
        val SUBTITLE_PRESET = stringPreferencesKey("subtitle_preset")
        val LOUDNESS_BOOST = booleanPreferencesKey("loudness_boost_enabled")
        val GOOGLE_COOKIE = stringPreferencesKey("google_session_cookie")
        val ACCOUNT_NAME = stringPreferencesKey("google_account_name")
        val ACCOUNT_HANDLE = stringPreferencesKey("google_account_handle")
        val LAST_SYNC_MS = longPreferencesKey("google_last_sync_ms")
        val ACCOUNT_AVATAR = stringPreferencesKey("google_account_avatar")
        val SYNC_PLAYBACK_HISTORY = booleanPreferencesKey("sync_playback_history")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val defaultCategories = setOf(
            SponsorCategory.SPONSOR.key,
            SponsorCategory.INTRO.key,
            SponsorCategory.OUTRO.key,
            SponsorCategory.SELF_PROMO.key
        )
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.OLED_DARK,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT] ?: 0xFF22D3EE,
            customBgHex = prefs[Keys.CUSTOM_BG] ?: 0xFF000000,
            customIsDark = prefs[Keys.CUSTOM_IS_DARK] ?: true,
            startupTab = prefs[Keys.STARTUP_TAB]
                ?.let { runCatching { StartupTab.valueOf(it) }.getOrNull() }
                ?: StartupTab.FOR_YOU,
            compactCards = prefs[Keys.COMPACT_CARDS] ?: false,
            ambientMode = prefs[Keys.AMBIENT_MODE] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 16,
            statsForNerds = prefs[Keys.STATS_FOR_NERDS] ?: false,
            wifiQuality = QualityPreset.fromHeight(prefs[Keys.WIFI_QUALITY] ?: QualityPreset.P720.heightPx),
            mobileQuality = QualityPreset.fromHeight(prefs[Keys.MOBILE_QUALITY] ?: QualityPreset.P480.heightPx),
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            pitchCorrection = prefs[Keys.PITCH_CORRECTION] ?: true,
            doubleTapSeekSeconds = prefs[Keys.DOUBLE_TAP_SEEK] ?: 10,
            swipeBrightnessVolume = prefs[Keys.SWIPE_BRIGHTNESS_VOLUME] ?: true,
            longPress2xSpeed = prefs[Keys.LONG_PRESS_2X] ?: true,
            backgroundPlayback = prefs[Keys.BACKGROUND_PLAYBACK] ?: true,
            pipEnabled = prefs[Keys.PIP_ENABLED] ?: true,
            autoEnterPip = prefs[Keys.AUTO_ENTER_PIP] ?: false,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            sponsorBlockEnabled = prefs[Keys.SB_ENABLED] ?: true,
            sponsorBlockAutoSkip = prefs[Keys.SB_AUTO_SKIP] ?: true,
            enabledSponsorCategories = prefs[Keys.SB_CATEGORIES] ?: defaultCategories,
            deArrowEnabled = prefs[Keys.DEARROW_ENABLED] ?: false,
            focusModeEnabled = prefs[Keys.FOCUS_MODE_ENABLED] ?: false,
            mutedKeywords = prefs[Keys.MUTED_KEYWORDS] ?: emptySet(),
            mutedChannels = prefs[Keys.MUTED_CHANNELS] ?: emptySet(),
            subtitlePreset = prefs[Keys.SUBTITLE_PRESET] ?: "CLASSIC_WHITE",
            loudnessBoostEnabled = prefs[Keys.LOUDNESS_BOOST] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) { context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name } }
    suspend fun setDynamicColor(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled } }
    suspend fun setCustomAccent(hex: Long) {
        context.settingsDataStore.edit {
            it[Keys.CUSTOM_ACCENT] = hex
            it[Keys.THEME_MODE] = ThemeMode.CUSTOM.name
        }
    }
    suspend fun setCustomBackground(hex: Long, isDark: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.CUSTOM_BG] = hex
            it[Keys.CUSTOM_IS_DARK] = isDark
            it[Keys.THEME_MODE] = ThemeMode.CUSTOM.name
        }
    }
    suspend fun setStartupTab(tab: StartupTab) { context.settingsDataStore.edit { it[Keys.STARTUP_TAB] = tab.name } }
    suspend fun setCompactCards(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.COMPACT_CARDS] = enabled } }
    suspend fun setAmbientMode(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.AMBIENT_MODE] = enabled } }
    suspend fun setHapticFeedback(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled } }
    suspend fun setFontScale(scale: Float) { context.settingsDataStore.edit { it[Keys.FONT_SCALE] = scale } }
    suspend fun setCornerRadiusDp(dp: Int) { context.settingsDataStore.edit { it[Keys.CORNER_RADIUS] = dp } }
    suspend fun setStatsForNerds(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.STATS_FOR_NERDS] = enabled } }
    suspend fun setWifiQuality(preset: QualityPreset) { context.settingsDataStore.edit { it[Keys.WIFI_QUALITY] = preset.heightPx } }
    suspend fun setMobileQuality(preset: QualityPreset) { context.settingsDataStore.edit { it[Keys.MOBILE_QUALITY] = preset.heightPx } }
    suspend fun setDefaultPlaybackSpeed(speed: Float) { context.settingsDataStore.edit { it[Keys.DEFAULT_SPEED] = speed } }
    suspend fun setPitchCorrection(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.PITCH_CORRECTION] = enabled } }
    suspend fun setDoubleTapSeekSeconds(seconds: Int) { context.settingsDataStore.edit { it[Keys.DOUBLE_TAP_SEEK] = seconds } }
    suspend fun setSwipeBrightnessVolume(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.SWIPE_BRIGHTNESS_VOLUME] = enabled } }
    suspend fun setLongPress2xSpeed(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.LONG_PRESS_2X] = enabled } }
    suspend fun setBackgroundPlayback(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.BACKGROUND_PLAYBACK] = enabled } }
    suspend fun setPipEnabled(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.PIP_ENABLED] = enabled } }
    suspend fun setAutoEnterPip(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.AUTO_ENTER_PIP] = enabled } }
    suspend fun setAutoPlayNext(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled } }
    suspend fun setSponsorBlockEnabled(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.SB_ENABLED] = enabled } }
    suspend fun setSponsorBlockAutoSkip(autoSkip: Boolean) { context.settingsDataStore.edit { it[Keys.SB_AUTO_SKIP] = autoSkip } }
    suspend fun setDeArrowEnabled(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.DEARROW_ENABLED] = enabled } }
    suspend fun setFocusModeEnabled(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.FOCUS_MODE_ENABLED] = enabled } }
    suspend fun setSubtitlePreset(presetName: String) { context.settingsDataStore.edit { it[Keys.SUBTITLE_PRESET] = presetName } }
    suspend fun setLoudnessBoostEnabled(enabled: Boolean) { context.settingsDataStore.edit { it[Keys.LOUDNESS_BOOST] = enabled } }

    val googleCookie: Flow<String> = context.settingsDataStore.data.map { it[Keys.GOOGLE_COOKIE].orEmpty() }
    val accountName: Flow<String> = context.settingsDataStore.data.map { it[Keys.ACCOUNT_NAME].orEmpty() }
    val accountHandle: Flow<String> = context.settingsDataStore.data.map { it[Keys.ACCOUNT_HANDLE].orEmpty() }
    val lastSyncMs: Flow<Long> = context.settingsDataStore.data.map { it[Keys.LAST_SYNC_MS] ?: 0L }
    val accountAvatarUrl: Flow<String> = context.settingsDataStore.data.map { it[Keys.ACCOUNT_AVATAR].orEmpty() }
    val syncPlaybackHistory: Flow<Boolean> = context.settingsDataStore.data.map { it[Keys.SYNC_PLAYBACK_HISTORY] ?: true }

    suspend fun saveGoogleSession(cookie: String, name: String = "", handle: String = "", avatarUrl: String = "") {
        context.settingsDataStore.edit {
            it[Keys.GOOGLE_COOKIE] = cookie
            if (name.isNotBlank()) it[Keys.ACCOUNT_NAME] = name
            if (handle.isNotBlank()) it[Keys.ACCOUNT_HANDLE] = handle
            if (avatarUrl.isNotBlank()) it[Keys.ACCOUNT_AVATAR] = avatarUrl
        }
    }

    suspend fun setSyncPlaybackHistory(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SYNC_PLAYBACK_HISTORY] = enabled }
    }

    suspend fun updateLastSyncMs(timestampMs: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_SYNC_MS] = timestampMs }
    }

    suspend fun clearGoogleSession() {
        context.settingsDataStore.edit {
            it.remove(Keys.GOOGLE_COOKIE)
            it.remove(Keys.ACCOUNT_NAME)
            it.remove(Keys.ACCOUNT_HANDLE)
            it.remove(Keys.LAST_SYNC_MS)
            it.remove(Keys.ACCOUNT_AVATAR)
        }
    }
    suspend fun addMutedKeyword(keyword: String) {
        val clean = keyword.trim().lowercase()
        if (clean.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_KEYWORDS]?.toMutableSet() ?: mutableSetOf()
            current.add(clean)
            prefs[Keys.MUTED_KEYWORDS] = current
        }
    }
    suspend fun removeMutedKeyword(keyword: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_KEYWORDS]?.toMutableSet() ?: mutableSetOf()
            current.remove(keyword)
            prefs[Keys.MUTED_KEYWORDS] = current
        }
    }
    suspend fun addMutedChannel(channel: String) {
        val clean = channel.trim().lowercase()
        if (clean.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_CHANNELS]?.toMutableSet() ?: mutableSetOf()
            current.add(clean)
            prefs[Keys.MUTED_CHANNELS] = current
        }
    }
    suspend fun removeMutedChannel(channel: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_CHANNELS]?.toMutableSet() ?: mutableSetOf()
            current.remove(channel)
            prefs[Keys.MUTED_CHANNELS] = current
        }
    }
    suspend fun toggleSponsorCategory(categoryKey: String, enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.SB_CATEGORIES]?.toMutableSet() ?: mutableSetOf(
                SponsorCategory.SPONSOR.key,
                SponsorCategory.INTRO.key,
                SponsorCategory.OUTRO.key,
                SponsorCategory.SELF_PROMO.key
            )
            if (enabled) current.add(categoryKey) else current.remove(categoryKey)
            prefs[Keys.SB_CATEGORIES] = current
        }
    }
}
