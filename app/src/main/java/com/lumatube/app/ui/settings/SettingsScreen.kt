package com.lumatube.app.ui.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumatube.app.data.local.GoogleAccountSession
import com.lumatube.app.data.model.QualityPreset
import com.lumatube.app.data.model.SponsorCategory
import com.lumatube.app.data.model.StartupTab
import com.lumatube.app.data.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    accountSession: GoogleAccountSession = GoogleAccountSession(),
    onOpenGoogleLogin: () -> Unit = {},
    onSignOutGoogle: () -> Unit = {},
    bottomPadding: Dp
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var qualityDialogTarget by remember { mutableStateOf<String?>(null) }
    var showSpeedDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.generateBackupJson()
                result.onSuccess { json ->
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    viewModel.showMessage("Library backup exported successfully.")
                }.onFailure { err ->
                    viewModel.showMessage("Export failed: ${err.localizedMessage}")
                }
            }
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!raw.isNullOrBlank()) viewModel.restoreSubscriptionsCsv(raw)
                else viewModel.showMessage("Selected CSV file was empty.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!raw.isNullOrBlank()) {
                    viewModel.restoreFromJson(raw)
                } else {
                    viewModel.showMessage("Selected file was empty.")
                }
            }
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = bottomPadding + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero Account Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFFFF4D6D), Color(0xFFFF8C42))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (accountSession.isSignedIn) {
                                        accountSession.displayName.ifBlank { "Google Account" }
                                    } else {
                                        "Sign in to YouTube"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (accountSession.isSignedIn) {
                                        "Connected • Powering your personalized Home & Subscriptions feed"
                                    } else {
                                        "Optional • Sync your real YouTube recommendations locally"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (accountSession.isSignedIn) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Active",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF10B981),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = onSignOutGoogle) {
                                    Text("Sign out", color = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                Button(
                                    onClick = onOpenGoogleLogin,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Sign in with Google")
                                }
                                TextButton(
                                    onClick = {
                                        csvImportLauncher.launch(
                                            arrayOf("text/csv", "text/comma-separated-values", "text/*")
                                        )
                                    }
                                ) {
                                    Text("Import CSV")
                                }
                            }
                        }
                    }
                }
            }

            // Appearance & Themes
            item {
                SettingsSection(
                    icon = Icons.Rounded.Palette,
                    title = "Appearance & Themes"
                ) {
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
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                                        },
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
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(mode.previewBg))
                                                    .border(
                                                        width = 2.dp,
                                                        color = Color(mode.previewAccent),
                                                        shape = CircleShape
                                                    ),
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
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (settings.themeMode == ThemeMode.CUSTOM) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Custom Accent & Base",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        val accents = listOf(
                            0xFF22D3EE, 0xFFFF4D6D, 0xFF4DA3FF, 0xFF34D399, 0xFFA78BFA,
                            0xFFF472B6, 0xFFFB923C, 0xFFFACC15, 0xFF818CF8, 0xFF2DD4BF
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(accents) { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (settings.customAccentHex == hex) 3.dp else 0.dp,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            shape = CircleShape
                                        )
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
                                        text = label,
                                        color = if (isDark) Color.White else Color.Black,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow(
                        title = "Dynamic Color (Material You)",
                        subtitle = "Match app accents to your wallpaper on Android 12+",
                        checked = settings.dynamicColor,
                        onCheckedChange = viewModel::setDynamicColor
                    )
                    SwitchRow(
                        title = "Ambient player glow",
                        subtitle = "Soft color halo beneath the video player",
                        checked = settings.ambientMode,
                        onCheckedChange = viewModel::setAmbientMode
                    )
                    SwitchRow(
                        title = "Compact video cards",
                        subtitle = "Show denser thumbnail rows on the Home feed",
                        checked = settings.compactCards,
                        onCheckedChange = viewModel::setCompactCards
                    )
                    SwitchRow(
                        title = "Haptic feedback",
                        subtitle = "Subtle vibration on seek, hold 2×, and gestures",
                        checked = settings.hapticFeedback,
                        onCheckedChange = viewModel::setHapticFeedback
                    )
                }
            }

            // Player & Gestures
            item {
                SettingsSection(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Player & Gestures"
                ) {
                    ValueRow(
                        title = "Default Wi-Fi quality",
                        value = settings.wifiQuality.label,
                        onClick = { qualityDialogTarget = "wifi" }
                    )
                    ValueRow(
                        title = "Default Mobile Data quality",
                        value = settings.mobileQuality.label,
                        onClick = { qualityDialogTarget = "mobile" }
                    )
                    ValueRow(
                        title = "Default playback speed",
                        value = "${settings.defaultPlaybackSpeed}×",
                        onClick = { showSpeedDialog = true }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Double-tap seek interval",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { sec ->
                            FilterChip(
                                selected = settings.doubleTapSeekSeconds == sec,
                                onClick = { viewModel.setDoubleTapSeekSeconds(sec) },
                                label = { Text("${sec}s") },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow(
                        title = "Hold for 2× speed",
                        subtitle = "Press and hold the video to fast-forward at 2×",
                        checked = settings.longPress2xSpeed,
                        onCheckedChange = viewModel::setLongPress2xSpeed
                    )
                    SwitchRow(
                        title = "Edge swipe brightness & volume",
                        subtitle = "Left edge adjusts brightness, right edge volume; center drags down to Home",
                        checked = settings.swipeBrightnessVolume,
                        onCheckedChange = viewModel::setSwipeBrightnessVolume
                    )
                    SwitchRow(
                        title = "Auto-play next video",
                        subtitle = "Automatically play the next item in Up Next",
                        checked = settings.autoPlayNext,
                        onCheckedChange = viewModel::setAutoPlayNext
                    )
                    SwitchRow(
                        title = "Background playback",
                        subtitle = "Keep audio playing when leaving the app or locking screen",
                        checked = settings.backgroundPlayback,
                        onCheckedChange = viewModel::setBackgroundPlayback
                    )
                    SwitchRow(
                        title = "Picture-in-Picture (PiP)",
                        subtitle = "Shrink active video into a floating window on Home",
                        checked = settings.pipEnabled,
                        onCheckedChange = viewModel::setPipEnabled
                    )
                }
            }

            // Feed & Content Filtering
            item {
                SettingsSection(
                    icon = Icons.Rounded.Home,
                    title = "Feed & Startup"
                ) {
                    Text(
                        text = "Startup tab",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StartupTab.entries) { tab ->
                            FilterChip(
                                selected = settings.startupTab == tab,
                                onClick = { viewModel.setStartupTab(tab) },
                                label = { Text(tab.label) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SwitchRow(
                        title = "Hide Shorts",
                        subtitle = "Filter out short videos (60s or less) from Home feeds",
                        checked = settings.hideShorts,
                        onCheckedChange = viewModel::setHideShorts
                    )
                }
            }

            // Ad-Block & SponsorBlock
            item {
                SettingsSection(
                    icon = Icons.Rounded.Shield,
                    title = "Ad-Block & SponsorBlock"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Built-in video ad blocking is always active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SwitchRow(
                        title = "SponsorBlock",
                        subtitle = "Skip or highlight community sponsor & intro segments",
                        checked = settings.sponsorBlockEnabled,
                        onCheckedChange = viewModel::setSponsorBlockEnabled
                    )
                    if (settings.sponsorBlockEnabled) {
                        SwitchRow(
                            title = "Auto-skip segments",
                            subtitle = "Off = show a manual Skip Segment pill",
                            checked = settings.sponsorBlockAutoSkip,
                            onCheckedChange = viewModel::setSponsorBlockAutoSkip
                        )
                        Spacer(Modifier.height(4.dp))
                        SponsorCategory.entries.forEach { category ->
                            SwitchRow(
                                title = category.label,
                                subtitle = null,
                                checked = settings.enabledSponsorCategories.contains(category.key),
                                onCheckedChange = { enabled ->
                                    viewModel.toggleSponsorCategory(category.key, enabled)
                                }
                            )
                        }
                    }
                }
            }

            // Data, Takeout & Backup
            item {
                SettingsSection(
                    icon = Icons.Rounded.Upload,
                    title = "Subscriptions & Backup"
                ) {
                    ActionRow(
                        icon = Icons.Rounded.OpenInBrowser,
                        title = "Export from Google Takeout",
                        subtitle = "Download your YouTube subscriptions.csv",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://takeout.google.com/settings/takeout/custom/youtube"))
                                )
                            }
                        }
                    )
                    ActionRow(
                        icon = Icons.Rounded.AccountCircle,
                        title = "Import subscriptions.csv",
                        subtitle = "Merge channels into your local library",
                        onClick = {
                            csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*"))
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    ActionRow(
                        icon = Icons.Rounded.Upload,
                        title = "Export Library Backup (JSON)",
                        subtitle = "Save subscriptions, playlists, and history",
                        onClick = { exportLauncher.launch("lumatube_backup.json") }
                    )
                    ActionRow(
                        icon = Icons.Rounded.Download,
                        title = "Import Library Backup (JSON)",
                        subtitle = "Restore from a previous backup file",
                        onClick = { importLauncher.launch(arrayOf("application/json")) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    ActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Clear watch history",
                        subtitle = null,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = viewModel::clearWatchHistory
                    )
                    ActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Clear search history",
                        subtitle = null,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = viewModel::clearSearchHistory
                    )
                }
            }

            // About
            item {
                SettingsSection(
                    icon = Icons.Rounded.Info,
                    title = "About"
                ) {
                    Text(
                        text = "LumaTube v1.4.0",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Open-source, ad-free YouTube client built with Kotlin, Jetpack Compose, Material 3, Media3, and NewPipeExtractor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (qualityDialogTarget != null) {
        val isWifi = qualityDialogTarget == "wifi"
        val current = if (isWifi) settings.wifiQuality else settings.mobileQuality
        AlertDialog(
            onDismissRequest = { qualityDialogTarget = null },
            title = { Text(if (isWifi) "Default Wi-Fi quality" else "Default Mobile Data quality") },
            text = {
                Column {
                    QualityPreset.entries.forEach { preset ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isWifi) viewModel.setWifiQuality(preset)
                                    else viewModel.setMobileQuality(preset)
                                    qualityDialogTarget = null
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = current == preset, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(preset.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { qualityDialogTarget = null }) { Text("Close") }
            }
        )
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Default playback speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setDefaultPlaybackSpeed(spd)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = settings.defaultPlaybackSpeed == spd, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text("${spd}×")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ValueRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
