package com.lumatube.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumatube.app.data.local.GoogleAccountSession
import com.lumatube.app.data.model.QualityPreset
import com.lumatube.app.data.model.SponsorCategory
import com.lumatube.app.data.model.StartupTab
import androidx.compose.ui.unit.sp
import com.lumatube.app.core.common.AppLanguage
import com.lumatube.app.core.common.LocaleHelper
import com.lumatube.app.core.media.SubtitlePreset
import com.lumatube.app.data.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubPageScaffold(
    title: String,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        content = content
    )
}

@Composable
fun AppearanceSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    SubPageScaffold(title = "Appearance & Themes", onBack = onBack) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp, bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Live Theme Preview Card
            item {
                Surface(
                    shape = RoundedCornerShape(settings.cornerRadiusDp.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape((settings.cornerRadiusDp - 4).coerceAtLeast(6).dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Live Theme Preview • ${settings.themeMode.label}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    "Primary",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    "Surface",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                val ctx = LocalContext.current
                SubCard("Language") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries, key = { it.name }) { lang ->
                            FilterChip(
                                selected = false,
                                onClick = { LocaleHelper.applyLanguage(ctx, lang.tag) },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                }
            }

            item {
                SubCard("Theme Presets") {
                    val rows = ThemeMode.entries.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { mode ->
                                    val selected = settings.themeMode == mode
                                    Surface(
                                        onClick = { viewModel.setThemeMode(mode) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                width = if (selected) 2.dp else 0.dp,
                                                color = if (selected) Color(mode.previewAccent) else Color.Transparent,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(mode.previewBg))
                                                    .border(2.dp, Color(mode.previewAccent), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color(mode.previewAccent),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            Text(mode.label, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (settings.themeMode == ThemeMode.CUSTOM) {
                        Spacer(Modifier.height(14.dp))
                        Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        val accents = listOf(0xFF22D3EE, 0xFFFF4D6D, 0xFF4DA3FF, 0xFF34D399, 0xFFA78BFA, 0xFFF472B6, 0xFFFB923C, 0xFFFACC15, 0xFF818CF8, 0xFF2DD4BF)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(accents) { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (settings.customAccentHex == hex) 3.dp else 0.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                        .clickable { viewModel.setCustomAccent(hex) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val bgs = listOf(
                            Triple("OLED", 0xFF000000, true),
                            Triple("Charcoal", 0xFF121216, true),
                            Triple("Slate", 0xFF0F172A, true),
                            Triple("Light", 0xFFFAFAFC, false)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            bgs.forEach { (label, hex, isDark) ->
                                Surface(
                                    onClick = { viewModel.setCustomBackground(hex, isDark) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(hex),
                                    modifier = Modifier.border(
                                        width = if (settings.customBgHex == hex) 2.dp else 1.dp,
                                        color = if (settings.customBgHex == hex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                ) {
                                    Text(
                                        label,
                                        color = if (isDark) Color.White else Color.Black,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SubCard("Layout & Visuals") {
                    SubSwitchRow("Dynamic Color (Material You)", "Use wallpaper palette on Android 12+", settings.dynamicColor, viewModel::setDynamicColor)
                    SubSwitchRow("Ambient player glow", "Soft color halo beneath the video player", settings.ambientMode, viewModel::setAmbientMode)
                    SubSwitchRow("Compact video cards", "Denser rows on the Home feed", settings.compactCards, viewModel::setCompactCards)
                    SubSwitchRow("Haptic feedback", "Subtle vibration on seek & hold 2×", settings.hapticFeedback, viewModel::setHapticFeedback)
                    Spacer(Modifier.height(8.dp))
                    Text("Card corner radius", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8, 12, 16, 22).forEach { dp ->
                            FilterChip(
                                selected = settings.cornerRadiusDp == dp,
                                onClick = { viewModel.setCornerRadiusDp(dp) },
                                label = { Text("${dp}dp") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Font scale", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.9f to "Small", 1.0f to "Default", 1.1f to "Large").forEach { (scale, label) ->
                            FilterChip(
                                selected = settings.fontScale == scale,
                                onClick = { viewModel.setFontScale(scale) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var qualityDialogTarget by remember { mutableStateOf<String?>(null) }
    var showSpeedDialog by remember { mutableStateOf(false) }

    SubPageScaffold(title = "Player & Gestures", onBack = onBack) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp, bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                SubCard("Quality & Speed") {
                    SubValueRow("Wi-Fi quality", settings.wifiQuality.label) { qualityDialogTarget = "wifi" }
                    SubValueRow("Mobile data quality", settings.mobileQuality.label) { qualityDialogTarget = "mobile" }
                    SubValueRow("Default speed", "${settings.defaultPlaybackSpeed}×") { showSpeedDialog = true }
                    SubSwitchRow("Pitch correction", "Keep voice pitch natural at high speeds", settings.pitchCorrection, viewModel::setPitchCorrection)
                    SubSwitchRow("Stats for Nerds", "Show technical stream info in player", settings.statsForNerds, viewModel::setStatsForNerds)
                }
            }
            item {
                SubCard("Gestures & Playback") {
                    Text("Double-tap seek interval", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { sec ->
                            FilterChip(
                                selected = settings.doubleTapSeekSeconds == sec,
                                onClick = { viewModel.setDoubleTapSeekSeconds(sec) },
                                label = { Text("${sec}s") }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SubSwitchRow("Hold for 2× speed", "Press and hold the video to fast-forward at 2×", settings.longPress2xSpeed, viewModel::setLongPress2xSpeed)
                    SubSwitchRow("Edge swipe brightness & volume", "Left edge = brightness, right edge = volume, center = drag to Home", settings.swipeBrightnessVolume, viewModel::setSwipeBrightnessVolume)
                    SubSwitchRow("Auto-play next video", "Play next item in Up Next automatically", settings.autoPlayNext, viewModel::setAutoPlayNext)
                    SubSwitchRow("Background playback", "Keep audio playing when leaving the app", settings.backgroundPlayback, viewModel::setBackgroundPlayback)
                    SubSwitchRow("Picture-in-Picture (PiP)", "Shrink video into a floating window on Home", settings.pipEnabled, viewModel::setPipEnabled)
                    SubSwitchRow("Loudness boost", "Gentle audio amplifier for quiet videos and podcasts", settings.loudnessBoostEnabled, viewModel::setLoudnessBoostEnabled)
                }
            }
            item {
                val activePreset = remember(settings.subtitlePreset) {
                    runCatching { SubtitlePreset.valueOf(settings.subtitlePreset) }
                        .getOrDefault(SubtitlePreset.CLASSIC_WHITE)
                }
                SubCard("Subtitles / CC Style") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(76.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF10131A))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(activePreset.backgroundColor))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Preview · ${activePreset.label}",
                                color = Color(activePreset.foregroundColor),
                                fontSize = activePreset.fontSizeSp.coerceIn(13f, 20f).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SubtitlePreset.entries, key = { it.name }) { preset ->
                            FilterChip(
                                selected = activePreset == preset,
                                onClick = { viewModel.setSubtitlePreset(preset.name) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (qualityDialogTarget != null) {
        val isWifi = qualityDialogTarget == "wifi"
        val current = if (isWifi) settings.wifiQuality else settings.mobileQuality
        AlertDialog(
            onDismissRequest = { qualityDialogTarget = null },
            title = { Text(if (isWifi) "Wi-Fi quality" else "Mobile data quality") },
            text = {
                Column {
                    QualityPreset.entries.forEach { preset ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (isWifi) viewModel.setWifiQuality(preset) else viewModel.setMobileQuality(preset)
                                qualityDialogTarget = null
                            }.padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = current == preset, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(preset.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { qualityDialogTarget = null }) { Text("Close") } }
        )
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Default playback speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.setDefaultPlaybackSpeed(spd)
                                showSpeedDialog = false
                            }.padding(vertical = 6.dp)
                        ) {
                            RadioButton(selected = settings.defaultPlaybackSpeed == spd, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text("${spd}×")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
fun ContentSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var keywordInput by remember { mutableStateOf("") }
    var channelInput by remember { mutableStateOf("") }

    SubPageScaffold(title = "Content, Filters & SponsorBlock", onBack = onBack) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp, bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                SubCard("Startup Feed") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StartupTab.entries) { tab ->
                            FilterChip(
                                selected = settings.startupTab == tab,
                                onClick = { viewModel.setStartupTab(tab) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
            item {
                SubCard("Focus & Community Enhancements") {
                    SubSwitchRow(
                        title = "DeArrow (Anti-Clickbait)",
                        subtitle = "Replace clickbait titles & thumbnails with clean community alternatives",
                        checked = settings.deArrowEnabled,
                        onCheckedChange = viewModel::setDeArrowEnabled
                    )
                    SubSwitchRow(
                        title = "Focus / Study Mode",
                        subtitle = "Hide Up Next recommendations on the Watch Screen for distraction-free viewing",
                        checked = settings.focusModeEnabled,
                        onCheckedChange = viewModel::setFocusModeEnabled
                    )
                }
            }
            item {
                SubCard("Muted Keywords") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = keywordInput,
                            onValueChange = { keywordInput = it },
                            placeholder = { Text("e.g. reaction, prank") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (keywordInput.isNotBlank()) {
                                viewModel.addMutedKeyword(keywordInput)
                                keywordInput = ""
                            }
                        }) { Text("Mute") }
                    }
                    if (settings.mutedKeywords.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(settings.mutedKeywords.sorted()) { kw ->
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.removeMutedKeyword(kw) },
                                    label = { Text("$kw ×") }
                                )
                            }
                        }
                    }
                }
            }
            item {
                SubCard("Muted Channels") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = channelInput,
                            onValueChange = { channelInput = it },
                            placeholder = { Text("Channel name to hide") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (channelInput.isNotBlank()) {
                                viewModel.addMutedChannel(channelInput)
                                channelInput = ""
                            }
                        }) { Text("Mute") }
                    }
                    if (settings.mutedChannels.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(settings.mutedChannels.sorted()) { ch ->
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.removeMutedChannel(ch) },
                                    label = { Text("$ch ×") }
                                )
                            }
                        }
                    }
                }
            }
            item {
                SubCard("SponsorBlock") {
                    SubSwitchRow("Enable SponsorBlock", "Skip or highlight sponsored segments", settings.sponsorBlockEnabled, viewModel::setSponsorBlockEnabled)
                    if (settings.sponsorBlockEnabled) {
                        SubSwitchRow("Auto-skip segments", "Off = show manual Skip button", settings.sponsorBlockAutoSkip, viewModel::setSponsorBlockAutoSkip)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
                        SponsorCategory.entries.forEach { cat ->
                            SubSwitchRow(cat.label, null, settings.enabledSponsorCategories.contains(cat.key)) { enabled ->
                                viewModel.toggleSponsorCategory(cat.key, enabled)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountSettingsScreen(
    accountSession: GoogleAccountSession,
    onOpenLogin: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    SubPageScaffold(title = "Account & Sync", onBack = onBack) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp, bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                SubCard("Google / YouTube Account") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (accountSession.isSignedIn) accountSession.displayName.ifBlank { "Google Account" } else "Not signed in",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    !accountSession.isSignedIn -> "Sign in to load real YouTube recommendations and import History, Liked Videos, Watch Later & Subscriptions."
                                    accountSession.authExpired -> "Session expired — please sign in again."
                                    accountSession.lastSyncSummary.isNotBlank() -> accountSession.lastSyncSummary
                                    else -> "Ready to sync"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (accountSession.authExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (accountSession.isSignedIn) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = onSyncNow, enabled = !accountSession.isSyncing) {
                                if (accountSession.isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (accountSession.isSyncing) "Syncing…" else "Sync Now")
                            }
                            if (accountSession.authExpired) {
                                TextButton(onClick = onOpenLogin) { Text("Re-authenticate") }
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = onSignOut) {
                                Text("Sign out", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    } else {
                        Button(onClick = onOpenLogin) {
                            Text("Sign in with Google")
                        }
                    }
                }
            }
            item {
                SubCard("Privacy") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Session cookies stay strictly inside Android's local app sandbox and are only sent to youtube.com. Signing out wipes them immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BackupSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                viewModel.generateBackupJson().onSuccess { json ->
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    }
                    viewModel.showMessage("Backup exported.")
                }.onFailure { viewModel.showMessage("Export failed: ${it.localizedMessage}") }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!raw.isNullOrBlank()) viewModel.restoreFromJson(raw)
            }
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!raw.isNullOrBlank()) viewModel.restoreSubscriptionsCsv(raw)
            }
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    SubPageScaffold(title = "Storage & Backup", onBack = onBack, snackbarHostState = snackbarHostState) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp, bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                SubCard("Subscriptions & Backup") {
                    SubActionRow(Icons.Rounded.OpenInBrowser, "Export from Google Takeout", "Download subscriptions.csv") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://takeout.google.com/settings/takeout/custom/youtube")))
                        }
                    }
                    SubActionRow(Icons.Rounded.AccountCircle, "Import subscriptions.csv", "Add channels to your library") {
                        csvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*"))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
                    SubActionRow(Icons.Rounded.Upload, "Export Library (JSON)", "Save playlists, history & subs") {
                        exportLauncher.launch("lumatube_backup.json")
                    }
                    SubActionRow(Icons.Rounded.Download, "Import Library (JSON)", "Restore from a JSON backup") {
                        importLauncher.launch(arrayOf("application/json"))
                    }
                }
            }
            item {
                SubCard("Clear Local History") {
                    SubActionRow(Icons.Rounded.DeleteOutline, "Clear watch history", null, MaterialTheme.colorScheme.error) {
                        viewModel.clearWatchHistory()
                    }
                    SubActionRow(Icons.Rounded.DeleteOutline, "Clear search history", null, MaterialTheme.colorScheme.error) {
                        viewModel.clearSearchHistory()
                    }
                }
            }
        }
    }
}

@Composable
fun AboutSettingsScreen(
    accountSession: GoogleAccountSession = GoogleAccountSession(),
    accountStore: com.lumatube.app.data.local.AccountStore? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    SubPageScaffold(title = "About LumaTube", onBack = onBack) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp, bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(Color(0xFFFF2E63), Color(0xFFFF8C42))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "LumaTube",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "v1.2.0 • Release",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "An open-source, ad-free Android YouTube client focused on privacy, real recommendations, and fluid Material 3 playback.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            item {
                SubCard("What's New in v1.2.0") {
                    Text(
                        text = "• Fixed WebView login cookie capture (matches User-Agent & waits for onPageFinished with SID + SAPISID)\n" +
                            "• Live INNERTUBE_API_KEY & clientVersion extraction with multi-variant SAPISIDHASH / 1PHASH / 3PHASH headers\n" +
                            "• Distraction-free experience: Shorts removed across feeds & navigation (links open as standard videos)\n" +
                            "• Working Like/Dislike pills & scrollable Description sheet with clickable timestamps\n" +
                            "• Expressive Material 3 Settings, Library summary grid & rich About page",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SubCard("Links & Updates") {
                    SubActionRow(Icons.Rounded.OpenInBrowser, "Check for Updates", "Open GitHub Releases page") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Apurvajha1/LumaTube/releases")))
                        }
                    }
                    SubActionRow(Icons.Rounded.OpenInBrowser, "GitHub Repository", "Source code & documentation") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Apurvajha1/LumaTube")))
                        }
                    }
                    SubActionRow(Icons.Rounded.BugReport, "Report a Bug or Feature", "Open a GitHub issue") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Apurvajha1/LumaTube/issues/new")))
                        }
                    }
                    SubActionRow(Icons.Rounded.ContentCopy, "Copy Diagnostic Info", "Safe status & device details (no secrets)") {
                        val cookie = accountStore?.cachedCookie.orEmpty()
                        val hasSapisid = cookie.contains("SAPISID=") ||
                            cookie.contains("__Secure-1PAPISID=") ||
                            cookie.contains("__Secure-3PAPISID=")
                        val info = buildString {
                            appendLine("LumaTube v1.2.0 (code 12)")
                            appendLine("Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                            appendLine("signedIn: ${accountSession.isSignedIn}")
                            appendLine("cookiePresent: ${cookie.isNotBlank()}")
                            appendLine("sapisidPresent: $hasSapisid")
                            appendLine("authExpired: ${accountSession.authExpired}")
                            appendLine("handle: ${accountSession.handle.ifBlank { "(none)" }}")
                            append("lastSyncStatus: ${accountSession.lastSyncSummary.ifBlank { "(never)" }}")
                        }
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("LumaTube Diagnostic Info", info))
                        Toast.makeText(context, "Diagnostic info copied", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            item {
                SubCard("Privacy & Open-Source Credits") {
                    SubActionRow(Icons.Rounded.Security, "Local-First Privacy", "YouTube session cookies stay only on this device. No analytics or tracking servers.") {}
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Built with Kotlin, Jetpack Compose, Material 3, AndroidX Media3/ExoPlayer, NewPipeExtractor, Room, DataStore, OkHttp, Coil & SponsorBlock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SubCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            content()
        }
    }
}

@Composable
private fun SubSwitchRow(title: String, subtitle: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SubValueRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
            Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun SubActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
