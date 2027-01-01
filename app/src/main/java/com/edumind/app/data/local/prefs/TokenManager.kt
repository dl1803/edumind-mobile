package com.edumind.app.data.local.prefs

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenManager @Inject constructor(
    private val storage: TokenStorage
) {
    constructor(prefs: SharedPreferences) : this(EncryptedTokenStorage(prefs))

    private val _isLoggedInFlow = MutableStateFlow(isLoggedIn())
    val isLoggedInFlow: StateFlow<Boolean> = _isLoggedInFlow.asStateFlow()

    fun saveTokens(accessToken: String, refreshToken: String) {
        storage.saveTokens(accessToken, refreshToken)
        _isLoggedInFlow.value = isLoggedIn()
    }

    fun getAccessToken(): String? {
        return storage.getAccessToken()
    }

    fun getRefreshToken(): String? {
        return storage.getRefreshToken()
    }

    fun clearTokens() {
        storage.clearTokens()
        _isLoggedInFlow.value = false
    }

    fun isLoggedIn(): Boolean {
        return !getAccessToken().isNullOrBlank()
    }
}