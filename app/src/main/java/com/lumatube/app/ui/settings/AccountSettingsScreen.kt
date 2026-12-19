package com.lumatube.app.ui.settings

import android.webkit.CookieManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.lumatube.app.di.AppContainer
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsScreen(
    container: AppContainer,
    onSignInClick: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val cookie by container.settingsDataStore.googleCookie.collectAsStateWithLifecycle(initialValue = "")
    val accountName by container.settingsDataStore.accountName.collectAsStateWithLifecycle(initialValue = "")
    val accountHandle by container.settingsDataStore.accountHandle.collectAsStateWithLifecycle(initialValue = "")
    val accountAvatarUrl by container.settingsDataStore.accountAvatarUrl.collectAsStateWithLifecycle(initialValue = "")
    val lastSyncMs by container.settingsDataStore.lastSyncMs.collectAsStateWithLifecycle(initialValue = 0L)
    val syncPlaybackHistory by container.settingsDataStore.syncPlaybackHistory.collectAsStateWithLifecycle(initialValue = true)

    var isSyncing by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val isSignedIn = cookie.isNotBlank()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Google Account",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    if (isSignedIn && accountAvatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = accountAvatarUrl,
                            contentDescription = "YouTube profile picture",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSignedIn) {
                                accountName.ifBlank { "Google Account Connected" }
                            } else {
                                "Not signed in"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                !isSignedIn -> "Sign in to sync watch history, subscriptions and playlists."
                                accountHandle.isNotBlank() -> accountHandle
                                else -> "Connected to YouTube"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isSignedIn && lastSyncMs > 0L) {
                            Spacer(Modifier.height(4.dp))
                            val formatted = remember(lastSyncMs) {
                                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                    .format(Date(lastSyncMs))
                            }
                            Text(
                                text = "Last synced: $formatted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!isSignedIn) {
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Send watch history to YouTube",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Videos you play also appear in your YouTube history",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = syncPlaybackHistory,
                            onCheckedChange = { enabled ->
                                scope.launch { container.settingsDataStore.setSyncPlaybackHistory(enabled) }
                            }
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isSyncing || isExporting) return@Button
                        isSyncing = true
                        statusMessage = null
                        scope.launch {
                            runCatching {
                                val info = container.innerTubeAuthClient.fetchAccountInfo(cookie)
                                if (info != null) {
                                    container.settingsDataStore.saveGoogleSession(
                                        cookie = cookie,
                                        name = info.name,
                                        handle = info.handle,
                                        avatarUrl = info.avatarUrl
                                    )
                                }
                                val res = container.innerTubeAuthClient.importAllToLibrary(
                                    cookie = cookie,
                                    libraryRepository = container.libraryRepository
                                )
                                container.settingsDataStore.updateLastSyncMs(System.currentTimeMillis())
                                res
                            }.onSuccess { res ->
                                statusMessage = "Imported ${res.historyCount} history, ${res.subscriptionsCount} subs, ${res.watchLaterCount} Watch Later, ${res.likedCount} liked, and ${res.playlistsCount} playlists."
                            }.onFailure { err ->
                                statusMessage = "Sync failed: ${err.message ?: "check connection or sign in again"}"
                            }
                            isSyncing = false
                        }
                    },
                    enabled = !isSyncing && !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Syncing from YouTube…")
                    } else {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sync History, Subs & Playlists", fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (isSyncing || isExporting) return@OutlinedButton
                        isExporting = true
                        statusMessage = null
                        scope.launch {
                            runCatching {
                                container.innerTubeAuthClient.exportLocalPlaylistsToYouTube(
                                    cookie = cookie,
                                    libraryRepository = container.libraryRepository
                                )
                            }.onSuccess { count ->
                                statusMessage = if (count > 0) {
                                    "Exported $count local playlist(s) to your YouTube account as private."
                                } else {
                                    "No non-empty local playlists to export."
                                }
                            }.onFailure { err ->
                                statusMessage = "Export failed: ${err.message ?: "try signing in again"}"
                            }
                            isExporting = false
                        }
                    },
                    enabled = !isSyncing && !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Exporting playlists…")
                    } else {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export Local Playlists to YouTube")
                    }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            container.settingsDataStore.clearGoogleSession()
                            container.setSessionCookie("")
                            runCatching {
                                CookieManager.getInstance().removeAllCookies(null)
                                CookieManager.getInstance().flush()
                            }
                            statusMessage = "Signed out. Local imported data was kept."
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign out")
                }
            }

            statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Your Google session cookie stays on this device in DataStore and is sent only directly to youtube.com for syncing history, subscriptions, and playlists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
