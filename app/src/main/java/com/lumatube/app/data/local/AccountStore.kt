package com.lumatube.app.data.local

import android.content.Context
import android.webkit.CookieManager
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.accountDataStore by preferencesDataStore(name = "lumatube_account")

@Immutable
data class GoogleAccountSession(
    val isSignedIn: Boolean = false,
    val displayName: String = "",
    val handle: String = "",
    val avatarUrl: String = "",
    val youtubeCookie: String = "",
    val isSyncing: Boolean = false,
    val authExpired: Boolean = false,
    val lastSyncSummary: String = "",
    val lastSyncAtMs: Long = 0L
)

class AccountStore(private val context: Context) {

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val HANDLE = stringPreferencesKey("account_handle")
        val AVATAR_URL = stringPreferencesKey("account_avatar_url")
        val YOUTUBE_COOKIE = stringPreferencesKey("youtube_cookie")
        val LAST_SYNC_SUMMARY = stringPreferencesKey("last_sync_summary")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val AUTH_EXPIRED = booleanPreferencesKey("auth_expired")
    }

    @Volatile
    var cachedCookie: String = ""
        private set

    @Volatile
    var isSyncingNow: Boolean = false

    val session: Flow<GoogleAccountSession> = context.accountDataStore.data.map { prefs ->
        val cookie = prefs[Keys.YOUTUBE_COOKIE].orEmpty()
        cachedCookie = cookie
        GoogleAccountSession(
            isSignedIn = cookie.isNotBlank(),
            displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
            handle = prefs[Keys.HANDLE].orEmpty(),
            avatarUrl = prefs[Keys.AVATAR_URL].orEmpty(),
            youtubeCookie = cookie,
            isSyncing = isSyncingNow,
            authExpired = prefs[Keys.AUTH_EXPIRED] ?: false,
            lastSyncSummary = prefs[Keys.LAST_SYNC_SUMMARY].orEmpty(),
            lastSyncAtMs = prefs[Keys.LAST_SYNC_AT] ?: 0L
        )
    }

    suspend fun saveSession(displayName: String, cookie: String) {
        cachedCookie = cookie
        context.accountDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.ifBlank { "Google Account" }
            prefs[Keys.YOUTUBE_COOKIE] = cookie
            prefs[Keys.AUTH_EXPIRED] = false
        }
    }

    suspend fun updateProfile(displayName: String, handle: String, avatarUrl: String) {
        context.accountDataStore.edit { prefs ->
            if (displayName.isNotBlank()) prefs[Keys.DISPLAY_NAME] = displayName
            if (handle.isNotBlank()) prefs[Keys.HANDLE] = handle
            if (avatarUrl.isNotBlank()) prefs[Keys.AVATAR_URL] = avatarUrl
        }
    }

    suspend fun updateSyncResult(summary: String, authExpired: Boolean = false) {
        context.accountDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_SUMMARY] = summary
            prefs[Keys.LAST_SYNC_AT] = System.currentTimeMillis()
            prefs[Keys.AUTH_EXPIRED] = authExpired
        }
    }

    suspend fun signOut() {
        cachedCookie = ""
        isSyncingNow = false
        context.accountDataStore.edit { prefs ->
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.HANDLE)
            prefs.remove(Keys.AVATAR_URL)
            prefs.remove(Keys.YOUTUBE_COOKIE)
            prefs.remove(Keys.LAST_SYNC_SUMMARY)
            prefs.remove(Keys.LAST_SYNC_AT)
            prefs.remove(Keys.AUTH_EXPIRED)
        }
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
    }
}
