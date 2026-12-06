package com.restoran.pesanan.data.auth

import com.restoran.pesanan.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Credentials

data class AuthConfig(
    val baseUrl: String = BuildConfig.API_BASE_URL,
    val username: String = "",
    val password: String = ""
) {
    val isLoggedIn: Boolean
        get() = username.isNotBlank() && password.isNotBlank()

    fun normalizedBaseUrl(): String {
        val trimmed = baseUrl.trim()
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    fun basicAuthHeader(): String = Credentials.basic(username, password)
}
