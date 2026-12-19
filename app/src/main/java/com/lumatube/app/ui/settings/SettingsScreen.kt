package com.lumatube.app.ui.settings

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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.lumatube.app.data.local.GoogleAccountSession
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.ui.navigation.AppRoutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    accountSession: GoogleAccountSession,
    appSettings: AppSettings = AppSettings(),
    onNavigate: (String) -> Unit,
    bottomPadding: Dp
) {
    Scaffold(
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
                top = innerPadding.calculateTopPadding() + 6.dp,
                bottom = bottomPadding + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Expressive Account Hero Card
            item {
                Surface(
                    onClick = { onNavigate(AppRoutes.SETTINGS_ACCOUNT) },
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFFFF2E63), Color(0xFFFF8C42))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (accountSession.isSignedIn && accountSession.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = accountSession.avatarUrl,
                                    contentDescription = accountSession.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (accountSession.isSignedIn) {
                                        accountSession.displayName.ifBlank { "Google Account" }
                                    } else {
                                        "Account & Sync"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(
                                    label = when {
                                        accountSession.authExpired -> "Expired"
                                        accountSession.isSignedIn -> "Signed In"
                                        else -> "Guest"
                                    },
                                    tint = when {
                                        accountSession.authExpired -> MaterialTheme.colorScheme.error
                                        accountSession.isSignedIn -> Color(0xFF10B981)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    !accountSession.isSignedIn -> "Sign in for real YouTube recommendations & history sync"
                                    accountSession.authExpired -> "Tap to re-login & refresh session cookies"
                                    accountSession.isSyncing -> "Syncing your YouTube library…"
                                    accountSession.handle.isNotBlank() && accountSession.lastSyncSummary.isNotBlank() ->
                                        "${accountSession.handle} • ${accountSession.lastSyncSummary}"
                                    accountSession.handle.isNotBlank() -> accountSession.handle
                                    accountSession.lastSyncSummary.isNotBlank() -> accountSession.lastSyncSummary
                                    else -> "Connected • Tap to manage sync"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (accountSession.authExpired) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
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

            // Grouped Personalization & Playback Card
            item {
                SettingsGroupHeader("Personalization & Playback")
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsRowTile(
                            icon = Icons.Rounded.Palette,
                            iconTint = Color(0xFFA78BFA),
                            title = "Appearance & Themes",
                            subtitle = "OLED Black, palettes, card density & fonts",
                            badge = appSettings.themeMode.name.replace("_", " ").take(8),
                            onClick = { onNavigate(AppRoutes.SETTINGS_APPEARANCE) }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsRowTile(
                            icon = Icons.Rounded.PlayArrow,
                            iconTint = Color(0xFFFF4D6D),
                            title = "Player & Gestures",
                            subtitle = "Quality, speed (up to 3×), gestures, PiP & stats",
                            badge = "${appSettings.defaultPlaybackSpeed}×",
                            onClick = { onNavigate(AppRoutes.SETTINGS_PLAYER) }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsRowTile(
                            icon = Icons.Rounded.Tune,
                            iconTint = Color(0xFF34D399),
                            title = "Content, Shorts & SponsorBlock",
                            subtitle = "Show/hide Shorts tab, startup feed & auto-skip",
                            badge = if (appSettings.showShorts) "Shorts ON" else "Shorts OFF",
                            onClick = { onNavigate(AppRoutes.SETTINGS_CONTENT) }
                        )
                    }
                }
            }

            // Grouped Data & App Card
            item {
                SettingsGroupHeader("Data & Info")
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsRowTile(
                            icon = Icons.Rounded.Storage,
                            iconTint = Color(0xFF4DA3FF),
                            title = "Storage & Backup",
                            subtitle = "Import Takeout CSV, JSON backup & clear history",
                            onClick = { onNavigate(AppRoutes.SETTINGS_BACKUP) }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsRowTile(
                            icon = Icons.Rounded.Info,
                            iconTint = Color(0xFFFB923C),
                            title = "About LumaTube",
                            subtitle = "Changelog, credits, privacy & debug info",
                            badge = "v1.1.0",
                            onClick = { onNavigate(AppRoutes.SETTINGS_ABOUT) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
    )
}

@Composable
private fun StatusPill(label: String, tint: Color) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.16f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SettingsRowTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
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
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!badge.isNullOrBlank()) {
                StatusPill(label = badge, tint = iconTint)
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
