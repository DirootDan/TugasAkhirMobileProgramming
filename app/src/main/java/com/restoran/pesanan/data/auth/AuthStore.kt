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

class AuthStore {
    private val _config = MutableStateFlow(AuthConfig())
    val config: StateFlow<AuthConfig> = _config.asStateFlow()

    fun update(baseUrl: String, username: String, password: String) {
        _config.value = AuthConfig(
            baseUrl = baseUrl.trim().ifEmpty { BuildConfig.API_BASE_URL },
            username = username.trim(),
            password = password
        )
    }

    fun clearCredentials() {
        _config.value = _config.value.copy(username = "", password = "")
    }
}
