package com.nfcpay.app.network

import retrofit2.Response

// ─────────────────────────────────────────────────────────────────────────────
// NetworkResult – type-safe wrapper for every API call
// ─────────────────────────────────────────────────────────────────────────────

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T)           : NetworkResult<T>()
    data class Error(val message: String,
                     val code: Int = 0)          : NetworkResult<Nothing>()
    object Loading                               : NetworkResult<Nothing>()
}

// ── Safe API call wrapper ─────────────────────────────────────────────────────
// Wraps a suspend Retrofit call into a NetworkResult, handling all exceptions
suspend fun <T> safeApiCall(apiCall: suspend () -> Response<com.nfcpay.app.network.api.ApiResponse<T>>): NetworkResult<T> {
    return try {
        val response = apiCall()
        when {
            response.isSuccessful && response.body()?.success == true -> {
                val data = response.body()?.data
                if (data != null) {
                    NetworkResult.Success(data)
                } else {
                    NetworkResult.Error("Empty response body", response.code())
                }
            }
            response.isSuccessful -> {
                NetworkResult.Error(
                    response.body()?.message ?: "Request failed",
                    response.body()?.code ?: response.code()
                )
            }
            response.code() == 401 -> NetworkResult.Error("Session expired. Please log in again.", 401)
            response.code() == 403 -> NetworkResult.Error("Access denied.", 403)
            response.code() == 404 -> NetworkResult.Error("Resource not found.", 404)
            response.code() == 422 -> NetworkResult.Error("Invalid request data.", 422)
            response.code() == 429 -> NetworkResult.Error("Too many requests. Please slow down.", 429)
            response.code() >= 500 -> NetworkResult.Error("Server error. Please try again later.", response.code())
            else                   -> NetworkResult.Error("Unexpected error (${response.code()})", response.code())
        }
    } catch (e: java.net.UnknownHostException) {
        NetworkResult.Error("No internet connection. Check your network.")
    } catch (e: java.net.SocketTimeoutException) {
        NetworkResult.Error("Connection timed out. Please try again.")
    } catch (e: java.io.IOException) {
        NetworkResult.Error("Network error: ${e.message}")
    } catch (e: Exception) {
        NetworkResult.Error("Unexpected error: ${e.message}")
    }
}
