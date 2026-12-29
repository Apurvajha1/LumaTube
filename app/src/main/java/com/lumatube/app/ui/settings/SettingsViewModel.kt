package com.lumatube.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.local.SettingsDataStore
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.data.model.QualityPreset
import com.lumatube.app.data.model.StartupTab
import com.lumatube.app.data.model.ThemeMode
import com.lumatube.app.data.repository.BackupManager
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val backupManager: BackupManager,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsDataStore.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppSettings()
    )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { settingsDataStore.setThemeMode(mode) } }
    fun setCustomAccent(hex: Long) { viewModelScope.launch { settingsDataStore.setCustomAccent(hex) } }
    fun setCustomBackground(hex: Long, isDark: Boolean) { viewModelScope.launch { settingsDataStore.setCustomBackground(hex, isDark) } }
    fun setStartupTab(tab: StartupTab) { viewModelScope.launch { settingsDataStore.setStartupTab(tab) } }
    fun setCompactCards(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setCompactCards(enabled) } }
    fun setAmbientMode(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setAmbientMode(enabled) } }
    fun setHapticFeedback(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setHapticFeedback(enabled) } }
    fun setFontScale(scale: Float) { viewModelScope.launch { settingsDataStore.setFontScale(scale) } }
    fun setCornerRadiusDp(dp: Int) { viewModelScope.launch { settingsDataStore.setCornerRadiusDp(dp) } }
    fun setStatsForNerds(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setStatsForNerds(enabled) } }
    fun setDefaultPlaybackSpeed(speed: Float) { viewModelScope.launch { settingsDataStore.setDefaultPlaybackSpeed(speed) } }
    fun setPitchCorrection(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setPitchCorrection(enabled) } }
    fun setDoubleTapSeekSeconds(seconds: Int) { viewModelScope.launch { settingsDataStore.setDoubleTapSeekSeconds(seconds) } }
    fun setSwipeBrightnessVolume(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setSwipeBrightnessVolume(enabled) } }
    fun setLongPress2xSpeed(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setLongPress2xSpeed(enabled) } }
    fun setDynamicColor(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setDynamicColor(enabled) } }
    fun setWifiQuality(preset: QualityPreset) { viewModelScope.launch { settingsDataStore.setWifiQuality(preset) } }
    fun setMobileQuality(preset: QualityPreset) { viewModelScope.launch { settingsDataStore.setMobileQuality(preset) } }
    fun setBackgroundPlayback(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setBackgroundPlayback(enabled) } }
    fun setPipEnabled(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setPipEnabled(enabled) } }
    fun setAutoEnterPip(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setAutoEnterPip(enabled) } }
    fun setAutoPlayNext(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setAutoPlayNext(enabled) } }
    fun setSponsorBlockEnabled(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setSponsorBlockEnabled(enabled) } }
    fun setSponsorBlockAutoSkip(autoSkip: Boolean) { viewModelScope.launch { settingsDataStore.setSponsorBlockAutoSkip(autoSkip) } }
    fun toggleSponsorCategory(key: String, enabled: Boolean) { viewModelScope.launch { settingsDataStore.toggleSponsorCategory(key, enabled) } }
    fun setDeArrowEnabled(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setDeArrowEnabled(enabled) } }
    fun setFocusModeEnabled(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setFocusModeEnabled(enabled) } }
    fun setSubtitlePreset(presetName: String) { viewModelScope.launch { settingsDataStore.setSubtitlePreset(presetName) } }
    fun setLoudnessBoostEnabled(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setLoudnessBoostEnabled(enabled) } }
    fun addMutedKeyword(keyword: String) { viewModelScope.launch { settingsDataStore.addMutedKeyword(keyword) } }
    fun removeMutedKeyword(keyword: String) { viewModelScope.launch { settingsDataStore.removeMutedKeyword(keyword) } }
    fun addMutedChannel(channel: String) { viewModelScope.launch { settingsDataStore.addMutedChannel(channel) } }
    fun removeMutedChannel(channel: String) { viewModelScope.launch { settingsDataStore.removeMutedChannel(channel) } }

    fun restoreSubscriptionsCsv(rawCsv: String) {
        viewModelScope.launch {
            backupManager.importSubscriptionsCsv(rawCsv)
                .onSuccess { msg -> _statusMessage.value = msg }
                .onFailure { err -> _statusMessage.value = "CSV import failed: ${err.localizedMessage}" }
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            libraryRepository.clearHistory()
            _statusMessage.value = "Watch history cleared."
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            libraryRepository.clearSearchHistory()
            _statusMessage.value = "Search history cleared."
        }
    }

    suspend fun generateBackupJson(): Result<String> = backupManager.exportToJson()

    fun restoreFromJson(rawJson: String) {
        viewModelScope.launch {
            backupManager.importFromJson(rawJson)
                .onSuccess { msg -> _statusMessage.value = msg }
                .onFailure { err -> _statusMessage.value = "Import failed: ${err.localizedMessage}" }
        }
    }

    fun showMessage(msg: String) { _statusMessage.value = msg }
    fun clearMessage() { _statusMessage.value = null }

    class Factory(
        private val settingsDataStore: SettingsDataStore,
        private val backupManager: BackupManager,
        private val libraryRepository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(settingsDataStore, backupManager, libraryRepository) as T
    }
}
