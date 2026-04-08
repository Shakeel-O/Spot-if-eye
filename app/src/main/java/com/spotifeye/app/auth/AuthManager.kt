package com.spotifeye.app.auth

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.spotifeye.app.BuildConfig
import com.spotifeye.app.data.api.SpotifyAuthApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authApi: SpotifyAuthApi
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "spotify_auth_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val refreshMutex = Mutex()
    private var codeVerifier: String? = null

    private val _isAuthenticated = MutableStateFlow(getAccessToken() != null)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    val clientId: String get() = BuildConfig.SPOTIFY_CLIENT_ID
    val redirectUri: String get() = BuildConfig.SPOTIFY_REDIRECT_URI

    fun buildAuthorizationUrl(): Uri {
        codeVerifier = generateCodeVerifier()
        val codeChallenge = generateCodeChallenge(codeVerifier!!)
        val state = generateRandomString(16)

        prefs.edit().putString(KEY_AUTH_STATE, state).apply()

        return Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("scope", SCOPES)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("state", state)
            .build()
    }

    suspend fun handleAuthRedirect(uri: Uri): Boolean {
        val code = uri.getQueryParameter("code") ?: return false
        val state = uri.getQueryParameter("state")
        val savedState = prefs.getString(KEY_AUTH_STATE, null)

        if (state != savedState) return false

        val verifier = codeVerifier ?: return false
        codeVerifier = null

        return try {
            val response = authApi.exchangeCode(
                code = code,
                redirectUri = redirectUri,
                clientId = clientId,
                codeVerifier = verifier
            )
            saveTokens(response.accessToken, response.refreshToken, response.expiresIn)
            _isAuthenticated.value = true
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    fun needsRefresh(): Boolean {
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0)
        return System.currentTimeMillis() > expiresAt - REFRESH_BUFFER_MS
    }

    suspend fun ensureValidToken() {
        if (!needsRefresh()) return
        refreshMutex.withLock {
            if (!needsRefresh()) return
            refreshAccessToken()
        }
    }

    private suspend fun refreshAccessToken(): Boolean {
        val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return false
        return try {
            val response = authApi.refreshToken(
                refreshToken = refreshToken,
                clientId = clientId
            )
            saveTokens(
                response.accessToken,
                response.refreshToken ?: refreshToken,
                response.expiresIn
            )
            true
        } catch (e: Exception) {
            _isAuthenticated.value = false
            false
        }
    }

    suspend fun forceRefresh(): Boolean {
        return refreshMutex.withLock { refreshAccessToken() }
    }

    fun logout() {
        prefs.edit().clear().apply()
        _isAuthenticated.value = false
    }

    private fun saveTokens(accessToken: String, refreshToken: String?, expiresIn: Int) {
        val expiresAt = System.currentTimeMillis() + (expiresIn * 1000L)
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putLong(KEY_EXPIRES_AT, expiresAt)
            .apply()
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(64)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            .take(128)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateRandomString(length: Int): String {
        val bytes = ByteArray(length)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            .take(length)
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_AUTH_STATE = "auth_state"
        private const val REFRESH_BUFFER_MS = 300_000L // 5 minutes
        private const val SCOPES = "streaming user-read-email user-read-private user-read-playback-state user-modify-playback-state"
    }
}
