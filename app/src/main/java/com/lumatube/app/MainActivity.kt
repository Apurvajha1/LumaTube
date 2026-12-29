package com.lumatube.app

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.ui.navigation.LumaTubeAppRoot
import com.lumatube.app.ui.theme.LumaTubeTheme
import com.lumatube.app.util.FormatUtils

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { (application as LumaTubeApp).container }
    private var pipEnabledSetting: Boolean = true
    private var autoEnterPipSetting: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by appContainer.settingsDataStore.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            pipEnabledSetting = settings.pipEnabled
            autoEnterPipSetting = settings.autoEnterPip
            val playerState by appContainer.playerController.state.collectAsStateWithLifecycle()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pipEnabledSetting) {
                runCatching { setPictureInPictureParams(buildPipParams(playerState.isPlaying)) }
            }

            LumaTubeTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                customAccentHex = settings.customAccentHex,
                customBgHex = settings.customBgHex,
                customIsDark = settings.customIsDark,
                fontScale = settings.fontScale,
                cornerRadiusDp = settings.cornerRadiusDp
            ) {
                LumaTubeAppRoot(
                    container = appContainer,
                    onEnterPip = { enterPipIfPossible() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (pipEnabledSetting && appContainer.playerController.state.value.isPlaying) {
            enterPipIfPossible()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        appContainer.playerController.setPipMode(isInPictureInPictureMode)
    }

    private fun buildPipParams(isPlaying: Boolean): PictureInPictureParams {
        val ratio = (16f / 9f).coerceIn(1f / 2.39f, 2.39f)
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational((ratio * 1000).toInt(), 1000))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnterPipSetting && isPlaying)
        }
        return builder.build()
    }

    private fun enterPipIfPossible() {
        if (!pipEnabledSetting) return
        runCatching { enterPictureInPictureMode(buildPipParams(appContainer.playerController.state.value.isPlaying)) }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val rawInput = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            Intent.ACTION_VIEW -> intent.dataString.orEmpty()
            else -> intent.dataString.orEmpty()
        }
        if (rawInput.isBlank()) return

        // Extract first URL even when shared with surrounding text
        val extractedUrl = Regex("https?://\\S+").find(rawInput)?.value ?: rawInput.trim()

        // Any /shorts/<id>, /watch?v=<id>, youtu.be/<id>, /live/<id>, or music.youtube.com/watch?v=<id>
        // opens cleanly as a standard video in LumaTube's normal Video Player
        val videoId = FormatUtils.extractVideoId(extractedUrl) ?: FormatUtils.extractVideoId(rawInput)
        if (videoId != null) {
            val startSeconds = extractStartSeconds(extractedUrl)
            appContainer.playerController.playVideo(
                VideoItem(
                    id = videoId,
                    title = "Loading video...",
                    channelName = "",
                    channelUrl = "",
                    channelAvatarUrl = null,
                    thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                    durationSeconds = 0L,
                    viewCount = -1L,
                    uploadDateText = ""
                ),
                expand = true
            )
            if (startSeconds > 0L) {
                appContainer.playerController.seekTo(startSeconds * 1000L)
            }
        }
    }

    private fun extractStartSeconds(url: String): Long {
        val raw = Regex("[?&](?:t|start)=([0-9hmsHMS]+)").find(url)?.groupValues?.get(1) ?: return 0L
        raw.toLongOrNull()?.let { return it }
        var total = 0L
        Regex("([0-9]+)([hmsHMS])").findAll(raw).forEach { m ->
            val v = m.groupValues[1].toLongOrNull() ?: 0L
            when (m.groupValues[2].lowercase()) {
                "h" -> total += v * 3600L
                "m" -> total += v * 60L
                "s" -> total += v
            }
        }
        return total
    }
}
