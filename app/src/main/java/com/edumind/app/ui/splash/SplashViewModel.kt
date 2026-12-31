package com.edumind.app.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.local.datastore.AppPreferences
import com.edumind.app.data.local.prefs.TokenManager
import com.edumind.app.repository.AuthRepository
import com.edumind.app.util.AppException
import com.edumind.app.util.NetworkException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SplashDestination {
    data object Home : SplashDestination
    data object Onboarding : SplashDestination
    data object Login : SplashDestination
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val tokenManager: TokenManager,
    private val appPreferences: AppPreferences,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _destination = MutableSharedFlow<SplashDestination>(replay = 1)
    val destination: SharedFlow<SplashDestination> = _destination.asSharedFlow()

    fun checkInitialRoute() {
        viewModelScope.launch {
            val hasToken = tokenManager.isLoggedIn()

            if (hasToken) {
                val refreshResult = authRepository.refreshToken()
                val failure = refreshResult.exceptionOrNull()
                if (refreshResult.isSuccess || failure is NetworkException) {
                    _destination.emit(SplashDestination.Home)
                } else if (failure is AppException && (failure.httpCode == 401 || failure.httpCode == 403)) {
                    tokenManager.clearTokens()
                    _destination.emit(SplashDestination.Login)
                } else if (failure != null && failure.message == "No refresh token") {
                    tokenManager.clearTokens()
                    _destination.emit(SplashDestination.Login)
                } else {
                    _destination.emit(SplashDestination.Home)
                }
            } else {
                val hasSeenOnboarding = appPreferences.hasSeenOnboarding.first()
                if (hasSeenOnboarding) {
                    _destination.emit(SplashDestination.Login)
                } else {
                    _destination.emit(SplashDestination.Onboarding)
                }
            }
        }
    }
}
