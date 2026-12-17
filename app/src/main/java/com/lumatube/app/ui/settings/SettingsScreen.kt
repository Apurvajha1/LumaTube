package com.lumatube.app.ui.settings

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
import com.lumatube.app.data.local.GoogleAccountSession
import com.lumatube.app.ui.navigation.AppRoutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    accountSession: GoogleAccountSession,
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
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = bottomPadding + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Clean Account Hero Card
            item {
                Surface(
                    onClick = { onNavigate(AppRoutes.SETTINGS_ACCOUNT) },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFFFF2E63), Color(0xFFFF8C42))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (accountSession.isSignedIn) {
                                    accountSession.displayName.ifBlank { "Google Account" }
                                } else {
                                    "Account & Sync"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    !accountSession.isSignedIn -> "Sign in for real YouTube recommendations & history sync"
                                    accountSession.authExpired -> "Session expired • Tap to sign in again"
                                    accountSession.isSyncing -> "Syncing your YouTube library…"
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
                        if (accountSession.isSignedIn && !accountSession.authExpired) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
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

            item { Spacer(Modifier.height(2.dp)) }

            item {
                SettingsHubTile(
                    icon = Icons.Rounded.Palette,
                    iconTint = Color(0xFFA78BFA),
                    title = "Appearance & Themes",
                    subtitle = "OLED Black, 9 palettes, Custom Theme Builder, density & fonts",
                    onClick = { onNavigate(AppRoutes.SETTINGS_APPEARANCE) }
                )
            }

            item {
                SettingsHubTile(
                    icon = Icons.Rounded.PlayArrow,
                    iconTint = Color(0xFFFF4D6D),
                    title = "Player & Gestures",
                    subtitle = "Quality, speed (up to 3×), pitch, gestures, PiP & Stats for Nerds",
                    onClick = { onNavigate(AppRoutes.SETTINGS_PLAYER) }
                )
            }

            item {
                SettingsHubTile(
                    icon = Icons.Rounded.Tune,
                    iconTint = Color(0xFF34D399),
                    title = "Content, Shorts & SponsorBlock",
                    subtitle = "Show/hide Shorts tab, startup tab & sponsor skip rules",
                    onClick = { onNavigate(AppRoutes.SETTINGS_CONTENT) }
                )
            }

            item {
                SettingsHubTile(
                    icon = Icons.Rounded.Storage,
                    iconTint = Color(0xFF4DA3FF),
                    title = "Storage & Backup",
                    subtitle = "Import Takeout CSV, JSON backup/restore & clear history",
                    onClick = { onNavigate(AppRoutes.SETTINGS_BACKUP) }
                )
            }

            item {
                SettingsHubTile(
                    icon = Icons.Rounded.Info,
                    iconTint = Color(0xFFFB923C),
                    title = "About LumaTube",
                    subtitle = "Version 1.5.0 • Open-source GPL-3.0",
                    onClick = { onNavigate(AppRoutes.SETTINGS_ABOUT) }
                )
            }
        }
    }
}

@Composable
private fun SettingsHubTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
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
                    .clip(RoundedCornerShape(13.dp))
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
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
