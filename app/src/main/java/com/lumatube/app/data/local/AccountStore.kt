package com.lumatube.app.data.local

import android.content.Context
import android.webkit.CookieManager
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.accountDataStore by preferencesDataStore(name = "lumatube_account")

@Immutable
data class GoogleAccountSession(
    val isSignedIn: Boolean = false,
    val displayName: String = "",
    val youtubeCookie: String = ""
)

class AccountStore(private val context: Context) {

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val YOUTUBE_COOKIE = stringPreferencesKey("youtube_cookie")
    }

    @Volatile
    var cachedCookie: String = ""
        private set

    val session: Flow<GoogleAccountSession> = context.accountDataStore.data.map { prefs ->
        val cookie = prefs[Keys.YOUTUBE_COOKIE].orEmpty()
        cachedCookie = cookie
        GoogleAccountSession(
            isSignedIn = cookie.isNotBlank(),
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            youtubeCookie = cookie
        )
    }

    suspend fun saveSession(displayName: String, cookie: String) {
        cachedCookie = cookie
        context.accountDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.ifBlank { "Google Account" }
            prefs[Keys.YOUTUBE_COOKIE] = cookie
        }
    }

    suspend fun signOut() {
        cachedCookie = ""
        context.accountDataStore.edit { prefs ->
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.YOUTUBE_COOKIE)
        }
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
    }
}
