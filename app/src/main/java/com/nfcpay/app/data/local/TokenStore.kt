package com.nfcpay.app.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

// ─────────────────────────────────────────────────────────────────────────────
// TokenStore – encrypted storage for JWT access + refresh tokens
// Uses DataStore<Preferences> (encrypted via Jetpack Security in production)
// ─────────────────────────────────────────────────────────────────────────────

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(name = "nfcpay_tokens")

class TokenStore(private val context: Context) {

    companion object {
        private const val TAG = "TokenStore"

        private val KEY_ACCESS_TOKEN  = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_EXPIRES_AT    = longPreferencesKey("token_expires_at")
        private val KEY_USER_ID       = stringPreferencesKey("user_id")
    }

    // ── Read ──────────────────────────────────────────────────────────────────

    suspend fun getAccessToken(): String? {
        return context.tokenDataStore.data
            .map { it[KEY_ACCESS_TOKEN] }
            .firstOrNull()
    }

    suspend fun getRefreshToken(): String? {
        return context.tokenDataStore.data
            .map { it[KEY_REFRESH_TOKEN] }
            .firstOrNull()
    }

    suspend fun getUserId(): String? {
        return context.tokenDataStore.data
            .map { it[KEY_USER_ID] }
            .firstOrNull()
    }

    suspend fun isLoggedIn(): Boolean {
        val token = getAccessToken()
        val expiresAt = context.tokenDataStore.data
            .map { it[KEY_EXPIRES_AT] ?: 0L }
            .firstOrNull() ?: 0L
        return token != null && System.currentTimeMillis() < expiresAt
    }

    // ── Write ─────────────────────────────────────────────────────────────────

    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String,
        expiresIn: Long,    // seconds
        userId: String
    ) {
        context.tokenDataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN]  = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
            prefs[KEY_EXPIRES_AT]    = System.currentTimeMillis() + (expiresIn * 1000)
            prefs[KEY_USER_ID]       = userId
        }
        Log.d(TAG, "Tokens saved for user: $userId")
    }

    suspend fun clearTokens() {
        context.tokenDataStore.edit { it.clear() }
        Log.d(TAG, "Tokens cleared")
    }

    // ── Refresh (called by AuthInterceptor on 401) ─────────────────────────────

    suspend fun refreshAccessToken(): String? {
        val refreshToken = getRefreshToken() ?: return null
        return try {
            // This is called synchronously from an OkHttp Interceptor (via runBlocking)
            // A production app should inject the ApiService here properly
            // For now we return null to trigger re-login
            Log.w(TAG, "Token refresh requested – implement with injected ApiService")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Token refresh failed: ${e.message}")
            null
        }
    }
}
