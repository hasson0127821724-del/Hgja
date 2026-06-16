package com.nfcpay.app.network

import android.content.Context
import android.util.Log
import com.nfcpay.app.BuildConfig
import com.nfcpay.app.data.local.TokenStore
import com.nfcpay.app.network.api.NfcPayApiService
import com.nfcpay.app.network.interceptor.AuthInterceptor
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

// ─────────────────────────────────────────────────────────────────────────────
// NetworkModule – builds and holds the singleton Retrofit + OkHttp client
// In a DI setup (Hilt/Koin), each function becomes a @Provides/@Single
// ─────────────────────────────────────────────────────────────────────────────

object NetworkModule {

    private val json = Json {
        ignoreUnknownKeys = true       // safe to add server fields without app update
        isLenient          = true
        encodeDefaults     = true
        coerceInputValues  = true
    }

    fun provideTokenStore(context: Context): TokenStore = TokenStore(context)

    fun provideOkHttpClient(tokenStore: TokenStore): OkHttpClient {
        val logging = HttpLoggingInterceptor { message ->
            Log.d("OkHttp", message)
        }.apply {
            level = if (BuildConfig.DEBUG)
                HttpLoggingInterceptor.Level.BODY
            else
                HttpLoggingInterceptor.Level.NONE
        }

        return OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore))
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun provideRetrofit(client: OkHttpClient): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    fun provideApiService(retrofit: Retrofit): NfcPayApiService =
        retrofit.create(NfcPayApiService::class.java)

    // ── Convenience factory for use without DI ────────────────────────────────
    fun create(context: Context): NfcPayApiService {
        val tokenStore = provideTokenStore(context)
        val client     = provideOkHttpClient(tokenStore)
        val retrofit   = provideRetrofit(client)
        return provideApiService(retrofit)
    }
}
