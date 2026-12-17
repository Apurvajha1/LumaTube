package com.lumatube.app

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by appContainer.settingsDataStore.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            pipEnabledSetting = settings.pipEnabled

            LumaTubeTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                customAccentHex = settings.customAccentHex,
                customBgHex = settings.customBgHex,
                customIsDark = settings.customIsDark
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

    private fun enterPipIfPossible() {
        if (!pipEnabledSetting) return
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        runCatching { enterPictureInPictureMode(params) }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val dataUrl = intent?.dataString ?: return
        val videoId = FormatUtils.extractVideoId(dataUrl) ?: return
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
    }
}
