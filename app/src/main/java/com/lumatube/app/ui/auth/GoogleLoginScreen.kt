package com.lumatube.app.ui.auth

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.remote.OkHttpDownloader
import com.lumatube.app.data.repository.AccountSyncManager
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleLoginScreen(
    accountStore: AccountStore,
    accountSyncManager: AccountSyncManager? = null,
    onSignedIn: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var progress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf("") }
    var captured by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Sign in to Google. Cookies stay encrypted on this device.") }

    fun collectMergedCookies(): String {
        val cm = CookieManager.getInstance()
        val domains = listOf(
            "https://www.youtube.com",
            "https://m.youtube.com",
            "https://youtube.com",
            "https://accounts.google.com"
        )
        val merged = LinkedHashMap<String, String>()
        for (domain in domains) {
            val raw = cm.getCookie(domain).orEmpty()
            raw.split(";").forEach { part ->
                val trimmed = part.trim()
                val eq = trimmed.indexOf('=')
                if (eq > 0) {
                    val key = trimmed.substring(0, eq).trim()
                    val value = trimmed.substring(eq + 1).trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        merged[key] = value
                    }
                }
            }
        }
        return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun tryCaptureSession(url: String?, title: String?, force: Boolean = false) {
        if (captured) return
        CookieManager.getInstance().flush()
        val combined = collectMergedCookies()
        val hasSapisid = combined.contains("SAPISID=") ||
            combined.contains("__Secure-3PAPISID=") ||
            combined.contains("__Secure-1PAPISID=")
        val hasSessionId = combined.contains("SID=") ||
            combined.contains("__Secure-1PSID=") ||
            combined.contains("__Secure-3PSID=") ||
            combined.contains("LOGIN_INFO=")
        val activeUrl = url.orEmpty().ifBlank { currentUrl }
        val onYouTube = activeUrl.contains("youtube.com") &&
            !activeUrl.contains("accounts.google.com") &&
            !activeUrl.contains("ServiceLogin")

        if ((hasSapisid && hasSessionId && onYouTube) || (force && hasSapisid && hasSessionId)) {
            captured = true
            statusText = "Session captured! Syncing your YouTube profile & library…"
            CookieManager.getInstance().flush()
            scope.launch {
                val name = title
                    ?.replace(" - YouTube", "", ignoreCase = true)
                    ?.takeIf { it.isNotBlank() && !it.equals("YouTube", true) && !it.contains("Sign in", true) }
                    ?: "Google Account"
                accountStore.saveSession(name, combined)
                accountSyncManager?.let { manager ->
                    launch { manager.syncAll() }
                }
                onSignedIn()
            }
        } else if (force) {
            statusText = if (!hasSapisid) {
                "Sign-in cookies not ready yet — finish logging in on YouTube first."
            } else {
                "Session ID cookie missing — wait a moment on YouTube home, then tap again."
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sign in to YouTube", fontWeight = FontWeight.Bold) },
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
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (currentUrl.contains("youtube.com") && !currentUrl.contains("accounts.google.com")) {
                            "Signed in on YouTube? Tap below to verify cookies and finish."
                        } else {
                            "After signing in, tap Complete Sign-In once YouTube loads."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Button(
                        onClick = { tryCaptureSession(currentUrl, null, force = true) },
                        enabled = !captured,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (captured) "Syncing Account…" else "Complete Sign-In",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            // Match OkHttpDownloader's User-Agent for consistent session cookies & InnerTube auth
                            settings.userAgentString = OkHttpDownloader.DEFAULT_USER_AGENT

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean = false

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: android.graphics.Bitmap?
                                ) {
                                    super.onPageStarted(view, url, favicon)
                                    if (!url.isNullOrBlank()) currentUrl = url
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    // Auto-capture when SPA settles, backed up by the bottom Complete Sign-In button
                                    tryCaptureSession(url, view?.title)
                                }
                            }

                            loadUrl("https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fwww.youtube.com%2F")
                        }
                    },
                    onRelease = { webView ->
                        runCatching {
                            webView.stopLoading()
                            webView.destroy()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
