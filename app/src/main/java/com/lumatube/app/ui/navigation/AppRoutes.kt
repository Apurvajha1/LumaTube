package com.lumatube.app.ui.navigation

import android.net.Uri

object AppRoutes {
    const val HOME = "home"
    const val SHORTS = "shorts"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_PLAYER = "settings/player"
    const val SETTINGS_CONTENT = "settings/content"
    const val SETTINGS_ACCOUNT = "settings/account"
    const val SETTINGS_BACKUP = "settings/backup"
    const val SETTINGS_ABOUT = "settings/about"
    const val GOOGLE_LOGIN = "google_login"
    const val CHANNEL = "channel/{channelUrl}"

    fun channel(channelUrl: String): String = "channel/${Uri.encode(channelUrl)}"
}
