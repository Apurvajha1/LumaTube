package com.lumatube.app.ui.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import com.lumatube.app.core.media.NativeDspBridge
import androidx.compose.foundation.layout.height
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import com.lumatube.app.ui.motion.tactilePress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.ui.navigation.AppRoutes

private data class SettingsEntry(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val route: String,
    val accent: Color,
    val badge: String? = null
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
    accountName: String = "",
    accountHandle: String = "",
    accountAvatarUrl: String = "",
    onNavigate: (String) -> Unit,
    bottomPadding: Dp
) {
    var searchQuery by remember { mutableStateOf("") }

    val dspBadge = remember { if (NativeDspBridge.isAvailable) "C++ DSP On" else "Kotlin DSP" }
    val qualityBadge = appSettings.wifiQuality.label

    val appearanceEntries = remember {
        listOf(
            SettingsEntry(
                icon = Icons.Rounded.Palette,
                title = "Appearance & Language",
                subtitle = "Themes, card density and app language",
                keywords = "theme amoled dark light dynamic color font language hindi spanish english",
                route = AppRoutes.SETTINGS_APPEARANCE,
                accent = Color(0xFFB388FF)
            )
        )
    }

    val playbackEntries = remember(dspBadge, qualityBadge) {
        listOf(
            SettingsEntry(
                icon = Icons.Rounded.PlayArrow,
                title = "Player & Gestures",
                subtitle = "Quality, speed, subtitles and PiP",
                keywords = "video player speed pitch subtitle cc caption equalizer loudness pip gesture dsp",
                route = AppRoutes.SETTINGS_PLAYER,
                accent = Color(0xFFFF2E63),
                badge = qualityBadge
            ),
            SettingsEntry(
                icon = Icons.Rounded.Tune,
                title = "Content & Privacy",
                subtitle = "SponsorBlock, DeArrow and mute filters",
                keywords = "sponsorblock dearrow focus mute keyword channel privacy filter",
                route = AppRoutes.SETTINGS_CONTENT,
                accent = Color(0xFF2ED573),
                badge = if (appSettings.sponsorBlockEnabled) "SB On" else null
            )
        )
    }

    val dataEntries = remember(dspBadge) {
        listOf(
            SettingsEntry(
                icon = Icons.Rounded.Storage,
                title = "Backup & Data",
                subtitle = "Takeout CSV, JSON export and history",
                keywords = "backup restore export import csv json takeout history storage cache",
                route = AppRoutes.SETTINGS_BACKUP,
                accent = Color(0xFF4DA3FF)
            ),
            SettingsEntry(
                icon = Icons.Rounded.Info,
                title = "About LumaTube",
                subtitle = "Version 1.3.7 Beta, changelog and updates",
                keywords = "about version update github changelog debug privacy dsp",
                route = AppRoutes.SETTINGS_ABOUT,
                accent = Color(0xFFFF9F43),
                badge = dspBadge
            )
        )
    }

    val q = searchQuery.trim().lowercase()
    fun List<SettingsEntry>.filtered() = if (q.isEmpty()) this else filter {
        it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) || it.keywords.contains(q)
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        fontWeight = FontWeight.Bold
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = bottomPadding + 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .animateContentSize()
        ) {
            item(key = "search_settings") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (q.isEmpty()) {
                item(key = "account_card") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onNavigate(AppRoutes.SETTINGS_ACCOUNT) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            if (isSignedIn && accountAvatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = accountAvatarUrl,
                                    contentDescription = "Profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSignedIn) {
                                        accountName.ifBlank { "Google Account" }
                                    } else {
                                        "Sign in with Google"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        !isSignedIn -> "Sync history, subscriptions and playlists"
                                        accountHandle.isNotBlank() -> accountHandle
                                        else -> "Manage sync and account"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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

            val aList = appearanceEntries.filtered()
            if (aList.isNotEmpty()) {
                item(key = "group_appearance") {
                    CleanSettingsGroup("DISPLAY", aList, onNavigate)
                }
            }

            val pList = playbackEntries.filtered()
            if (pList.isNotEmpty()) {
                item(key = "group_playback") {
                    CleanSettingsGroup("PLAYBACK & PRIVACY", pList, onNavigate)
                }
            }

            val dList = dataEntries.filtered()
            if (dList.isNotEmpty()) {
                item(key = "group_data") {
                    CleanSettingsGroup("DATA & ABOUT", dList, onNavigate)
                }
            }
        }
    }
}

@Composable
private fun CleanSettingsGroup(
    header: String,
    entries: List<SettingsEntry>,
    onNavigate: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
        )
        entries.forEachIndexed { idx, entry ->
            val rowInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = { onNavigate(entry.route) },
                interactionSource = rowInteraction,
                shape = connectedShape(idx, entries.size),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(rowInteraction, pressedScale = 0.98f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(entry.accent.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = entry.accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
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
                    Spacer(Modifier.width(8.dp))
                    entry.badge?.let { badgeText ->
                        Surface(
                            shape = CircleShape,
                            color = entry.accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = entry.accent,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
