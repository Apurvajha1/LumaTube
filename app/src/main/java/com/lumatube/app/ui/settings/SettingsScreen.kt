package com.lumatube.app.ui.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.ui.navigation.AppRoutes
import com.lumatube.app.ui.theme.LumaGlassBorder
import com.lumatube.app.ui.theme.LumaOrange
import com.lumatube.app.ui.theme.LumaPink

private data class SettingsEntry(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val badge: String?,
    val route: String
)

private fun connectedShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(4.dp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appSettings: AppSettings = AppSettings(),
    isSignedIn: Boolean = false,
    onNavigate: (String) -> Unit,
    bottomPadding: Dp
) {
    var searchQuery by remember { mutableStateOf("") }

    val appearanceEntries = remember(appSettings.themeMode) {
        listOf(
            SettingsEntry(
                icon = Icons.Rounded.Palette,
                tint = Color(0xFFA78BFA),
                title = "Appearance & Language",
                subtitle = "AMOLED, themes, card density & language",
                keywords = "theme amoled dark light dynamic color font language hindi spanish english",
                badge = appSettings.themeMode.name.replace("_", " ").take(8),
                route = AppRoutes.SETTINGS_APPEARANCE
            )
        )
    }

    val playbackEntries = remember(appSettings.defaultPlaybackSpeed, appSettings.sponsorBlockEnabled) {
        listOf(
            SettingsEntry(
                icon = Icons.Rounded.PlayArrow,
                tint = LumaPink,
                title = "Player & Gestures",
                subtitle = "Quality, speed, subtitles, loudness boost & PiP",
                keywords = "video player speed pitch subtitle cc caption equalizer loudness pip gesture",
                badge = "${appSettings.defaultPlaybackSpeed}×",
                route = AppRoutes.SETTINGS_PLAYER
            ),
            SettingsEntry(
                icon = Icons.Rounded.Tune,
                tint = Color(0xFF34D399),
                title = "Content & Privacy",
                subtitle = "Startup feed, SponsorBlock, DeArrow & mute filters",
                keywords = "sponsorblock dearrow focus mute keyword channel privacy filter",
                badge = if (appSettings.sponsorBlockEnabled) "SB ON" else "SB OFF",
                route = AppRoutes.SETTINGS_CONTENT
            )
        )
    }

    val dataEntries = remember(isSignedIn) {
        listOf(
            SettingsEntry(
                icon = Icons.Rounded.AccountCircle,
                tint = LumaPink,
                title = "Google Account",
                subtitle = if (isSignedIn) "Sync history, subscriptions & playlists" else "Optional sign-in to import history & library",
                keywords = "google account login signin sync history subscriptions liked playlists",
                badge = if (isSignedIn) "SYNCED" else "SIGN IN",
                route = AppRoutes.SETTINGS_ACCOUNT
            ),
            SettingsEntry(
                icon = Icons.Rounded.Storage,
                tint = Color(0xFF4DA3FF),
                title = "Backup & Data",
                subtitle = "Import Takeout CSV, JSON backup & clear history",
                keywords = "backup restore export import csv json takeout history storage cache",
                badge = null,
                route = AppRoutes.SETTINGS_BACKUP
            ),
            SettingsEntry(
                icon = Icons.Rounded.Info,
                tint = LumaOrange,
                title = "About LumaTube",
                subtitle = "Changelog, updates, privacy & diagnostic info",
                keywords = "about version update github changelog debug privacy",
                badge = "v1.3.1",
                route = AppRoutes.SETTINGS_ABOUT
            )
        )
    }

    val q = searchQuery.trim().lowercase()
    fun List<SettingsEntry>.filtered() = if (q.isEmpty()) this else filter {
        it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) || it.keywords.contains(q)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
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
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = bottomPadding + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize().animateContentSize()
        ) {
            // Inline Search Settings pill
            item(key = "search_settings") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings…") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = LumaPink.copy(alpha = 0.6f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick-Status Hero Card (shown when not filtering)
            if (q.isEmpty()) {
                item(key = "hero_status") {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, LumaGlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(listOf(LumaPink, LumaOrange))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "100% On-Device",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${appSettings.themeMode.name.replace("_", " ")} • ${if (appSettings.sponsorBlockEnabled) "SB ON" else "SB OFF"} • No Account",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = { onNavigate(AppRoutes.SETTINGS_BACKUP) },
                                shape = CircleShape,
                                color = LumaPink.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, LumaPink.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Backup,
                                        contentDescription = null,
                                        tint = LumaPink,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Backup",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LumaPink,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val aList = appearanceEntries.filtered()
            if (aList.isNotEmpty()) {
                item(key = "group_appearance") {
                    ConnectedSettingsGroup("APPEARANCE & LANGUAGE", aList, onNavigate)
                }
            }

            val pList = playbackEntries.filtered()
            if (pList.isNotEmpty()) {
                item(key = "group_playback") {
                    ConnectedSettingsGroup("PLAYBACK & PRIVACY", pList, onNavigate)
                }
            }

            val dList = dataEntries.filtered()
            if (dList.isNotEmpty()) {
                item(key = "group_data") {
                    ConnectedSettingsGroup("DATA & ABOUT", dList, onNavigate)
                }
            }
        }
    }
}

@Composable
private fun ConnectedSettingsGroup(
    header: String,
    entries: List<SettingsEntry>,
    onNavigate: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 10.dp, bottom = 6.dp)
        )
        entries.forEachIndexed { idx, entry ->
            Surface(
                onClick = { onNavigate(entry.route) },
                shape = connectedShape(idx, entries.size),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(entry.tint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = entry.tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!entry.badge.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = entry.tint.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = entry.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = entry.tint,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
