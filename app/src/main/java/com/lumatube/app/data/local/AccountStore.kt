package com.lumatube.app.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.webkit.CookieManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Immutable
data class GoogleAccountSession(
    val isSignedIn: Boolean = false,
    val displayName: String = "",
    val handle: String = "",
    val avatarUrl: String = "",
    val youtubeCookie: String = "",
    val visitorData: String = "",
    val dataSyncId: String = "",
    val authUser: String = "0",
    val isSyncing: Boolean = false,
    val authExpired: Boolean = false,
    val lastSyncSummary: String = "",
    val lastSyncAtMs: Long = 0L
)

/**
 * Hardware-backed encrypted account session store using Android Keystore (AES-256-GCM).
 * Zero external crypto dependencies; keeps @Volatile in-memory copies so OkHttp requests
 * never block on disk reads.
 */
class AccountStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    var cachedCookie: String = ""
        private set

    @Volatile
    var cachedVisitorData: String = ""
        private set

    @Volatile
    var cachedDataSyncId: String = ""
        private set

    @Volatile
    var cachedAuthUser: String = "0"
        private set

    @Volatile
    var isSyncingNow: Boolean = false
        private set

    private val _session = MutableStateFlow(loadInitialSession())
    val session: Flow<GoogleAccountSession> = _session.asStateFlow()

    private fun loadInitialSession(): GoogleAccountSession {
        val cookie = decrypt(prefs.getString(KEY_YOUTUBE_COOKIE, null))
        val visitor = decrypt(prefs.getString(KEY_VISITOR_DATA, null))
        val dataSyncId = decrypt(prefs.getString(KEY_DATA_SYNC_ID, null))
        val authUser = prefs.getString(KEY_AUTH_USER, "0").orEmpty().ifBlank { "0" }
        cachedCookie = cookie
        cachedVisitorData = visitor
        cachedDataSyncId = dataSyncId
        cachedAuthUser = authUser
        return GoogleAccountSession(
            isSignedIn = cookie.isNotBlank(),
            displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
            handle = prefs.getString(KEY_HANDLE, "").orEmpty(),
            avatarUrl = prefs.getString(KEY_AVATAR_URL, "").orEmpty(),
            youtubeCookie = cookie,
            visitorData = visitor,
            dataSyncId = dataSyncId,
            authUser = authUser,
            isSyncing = false,
            authExpired = prefs.getBoolean(KEY_AUTH_EXPIRED, false),
            lastSyncSummary = prefs.getString(KEY_LAST_SYNC_SUMMARY, "").orEmpty(),
            lastSyncAtMs = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        )
    }

    suspend fun saveSession(
        displayName: String,
        cookie: String,
        authUser: String = "0",
        visitorData: String = cachedVisitorData,
        dataSyncId: String = cachedDataSyncId
    ) = withContext(Dispatchers.IO) {
        val resolvedName = displayName.ifBlank { "Google Account" }
        val resolvedAuthUser = authUser.ifBlank { "0" }
        cachedCookie = cookie
        cachedAuthUser = resolvedAuthUser
        if (visitorData.isNotBlank()) cachedVisitorData = visitorData
        if (dataSyncId.isNotBlank()) cachedDataSyncId = dataSyncId

        prefs.edit()
            .putString(KEY_DISPLAY_NAME, resolvedName)
            .putString(KEY_YOUTUBE_COOKIE, encrypt(cookie))
            .putString(KEY_AUTH_USER, resolvedAuthUser)
            .putString(KEY_VISITOR_DATA, encrypt(cachedVisitorData))
            .putString(KEY_DATA_SYNC_ID, encrypt(cachedDataSyncId))
            .putBoolean(KEY_AUTH_EXPIRED, false)
            .apply()

        _session.value = _session.value.copy(
            isSignedIn = cookie.isNotBlank(),
            displayName = resolvedName,
            youtubeCookie = cookie,
            authUser = resolvedAuthUser,
            visitorData = cachedVisitorData,
            dataSyncId = cachedDataSyncId,
            authExpired = false
        )
    }

    fun saveClientTokens(visitorData: String? = null, dataSyncId: String? = null) {
        val editor = prefs.edit()
        var changed = false
        if (!visitorData.isNullOrBlank() && visitorData != cachedVisitorData) {
            cachedVisitorData = visitorData
            editor.putString(KEY_VISITOR_DATA, encrypt(visitorData))
            changed = true
        }
        if (!dataSyncId.isNullOrBlank() && dataSyncId != cachedDataSyncId) {
            cachedDataSyncId = dataSyncId
            editor.putString(KEY_DATA_SYNC_ID, encrypt(dataSyncId))
            changed = true
        }
        if (changed) {
            editor.apply()
            _session.value = _session.value.copy(
                visitorData = cachedVisitorData,
                dataSyncId = cachedDataSyncId
            )
        }
    }

    fun setSyncing(syncing: Boolean) {
        isSyncingNow = syncing
        _session.value = _session.value.copy(isSyncing = syncing)
    }

    suspend fun updateProfile(displayName: String, handle: String, avatarUrl: String) =
        withContext(Dispatchers.IO) {
            val editor = prefs.edit()
            if (displayName.isNotBlank()) editor.putString(KEY_DISPLAY_NAME, displayName)
            if (handle.isNotBlank()) editor.putString(KEY_HANDLE, handle)
            if (avatarUrl.isNotBlank()) editor.putString(KEY_AVATAR_URL, avatarUrl)
            editor.apply()
            _session.value = _session.value.copy(
                displayName = displayName.ifBlank { _session.value.displayName },
                handle = handle.ifBlank { _session.value.handle },
                avatarUrl = avatarUrl.ifBlank { _session.value.avatarUrl }
            )
        }

    suspend fun updateSyncResult(summary: String, authExpired: Boolean = false) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            prefs.edit()
                .putString(KEY_LAST_SYNC_SUMMARY, summary)
                .putLong(KEY_LAST_SYNC_AT, now)
                .putBoolean(KEY_AUTH_EXPIRED, authExpired)
                .apply()
            _session.value = _session.value.copy(
                lastSyncSummary = summary,
                lastSyncAtMs = now,
                authExpired = authExpired
            )
        }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        cachedCookie = ""
        cachedVisitorData = ""
        cachedDataSyncId = ""
        cachedAuthUser = "0"
        isSyncingNow = false
        prefs.edit().clear().apply()
        _session.value = GoogleAccountSession()
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            gen.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            gen.generateKey()
        }
    }.getOrNull()

    private fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        return runCatching {
            val key = getOrCreateSecretKey() ?: return plain
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            ENC_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrElse { plain }
    }

    private fun decrypt(stored: String?): String {
        if (stored.isNullOrEmpty()) return ""
        if (!stored.startsWith(ENC_PREFIX)) return stored
        return runCatching {
            val key = getOrCreateSecretKey() ?: return ""
            val combined = Base64.decode(stored.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LEN) return ""
            val iv = combined.copyOfRange(0, GCM_IV_LEN)
            val ciphertext = combined.copyOfRange(GCM_IV_LEN, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }

    companion object {
        private const val PREFS_NAME = "lumatube_account_encrypted"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "lumatube_session_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LEN = 12
        private const val ENC_PREFIX = "enc:v1:"

        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_HANDLE = "account_handle"
        private const val KEY_AVATAR_URL = "account_avatar_url"
        private const val KEY_YOUTUBE_COOKIE = "youtube_cookie"
        private const val KEY_VISITOR_DATA = "visitor_data"
        private const val KEY_DATA_SYNC_ID = "data_sync_id"
        private const val KEY_AUTH_USER = "auth_user"
        private const val KEY_LAST_SYNC_SUMMARY = "last_sync_summary"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_AUTH_EXPIRED = "auth_expired"
    }
}
