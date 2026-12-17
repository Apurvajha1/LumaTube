package com.lumatube.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.data.model.QualityPreset
import com.lumatube.app.data.model.SponsorCategory
import com.lumatube.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "lumatube_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val WIFI_QUALITY = intPreferencesKey("wifi_quality")
        val MOBILE_QUALITY = intPreferencesKey("mobile_quality")
        val BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback")
        val PIP_ENABLED = booleanPreferencesKey("pip_enabled")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val SB_ENABLED = booleanPreferencesKey("sb_enabled")
        val SB_AUTO_SKIP = booleanPreferencesKey("sb_auto_skip")
        val SB_CATEGORIES = stringSetPreferencesKey("sb_categories")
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
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            wifiQuality = QualityPreset.fromHeight(prefs[Keys.WIFI_QUALITY] ?: QualityPreset.P1080.heightPx),
            mobileQuality = QualityPreset.fromHeight(prefs[Keys.MOBILE_QUALITY] ?: QualityPreset.P480.heightPx),
            backgroundPlayback = prefs[Keys.BACKGROUND_PLAYBACK] ?: true,
            pipEnabled = prefs[Keys.PIP_ENABLED] ?: true,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            sponsorBlockEnabled = prefs[Keys.SB_ENABLED] ?: true,
            sponsorBlockAutoSkip = prefs[Keys.SB_AUTO_SKIP] ?: true,
            enabledSponsorCategories = prefs[Keys.SB_CATEGORIES] ?: defaultCategories
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setWifiQuality(preset: QualityPreset) {
        context.settingsDataStore.edit { it[Keys.WIFI_QUALITY] = preset.heightPx }
    }

    suspend fun setMobileQuality(preset: QualityPreset) {
        context.settingsDataStore.edit { it[Keys.MOBILE_QUALITY] = preset.heightPx }
    }

    suspend fun setBackgroundPlayback(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BACKGROUND_PLAYBACK] = enabled }
    }

    suspend fun setPipEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PIP_ENABLED] = enabled }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setSponsorBlockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SB_ENABLED] = enabled }
    }

    suspend fun setSponsorBlockAutoSkip(autoSkip: Boolean) {
        context.settingsDataStore.edit { it[Keys.SB_AUTO_SKIP] = autoSkip }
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
