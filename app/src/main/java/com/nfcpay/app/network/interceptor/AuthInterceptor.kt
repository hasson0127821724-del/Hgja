package com.nfcpay.app.network.interceptor

import android.util.Log
import com.nfcpay.app.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

// ─────────────────────────────────────────────────────────────────────────────
// Auth Interceptor – attaches JWT Bearer token to every request
// Handles 401 by refreshing the token once, then retrying
// ─────────────────────────────────────────────────────────────────────────────

class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {

    companion object {
        private const val TAG = "AuthInterceptor"
        private const val HEADER_AUTH = "Authorization"
        private const val HEADER_ACCEPT = "Accept"
        private const val HEADER_CONTENT = "Content-Type"
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Skip auth header for login / refresh endpoints
        val isAuthEndpoint = originalRequest.url.encodedPath.let {
            it.contains("auth/login") || it.contains("auth/refresh")
        }

        val token = runBlocking { tokenStore.getAccessToken() }

        val request = originalRequest.newBuilder()
            .header(HEADER_ACCEPT, "application/json")
            .header(HEADER_CONTENT, "application/json")
            .apply {
                if (!isAuthEndpoint && token != null) {
                    header(HEADER_AUTH, "Bearer $token")
                }
            }
            .build()

        val response = chain.proceed(request)

        // Auto-refresh on 401
        if (response.code == 401 && !isAuthEndpoint) {
            Log.w(TAG, "Received 401 – attempting token refresh")
            response.close()

            val refreshed = runBlocking { tokenStore.refreshAccessToken() }
            if (refreshed != null) {
                Log.i(TAG, "Token refreshed successfully – retrying request")
                val retryRequest = originalRequest.newBuilder()
                    .header(HEADER_AUTH, "Bearer $refreshed")
                    .header(HEADER_ACCEPT, "application/json")
                    .build()
                return chain.proceed(retryRequest)
            } else {
                Log.e(TAG, "Token refresh failed – user must re-login")
                runBlocking { tokenStore.clearTokens() }
            }
        }

        return response
    }
}
