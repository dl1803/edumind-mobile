package com.edumind.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.local.datastore.AppPreferences
import com.edumind.app.data.local.datastore.PlayerPreferences
import com.edumind.app.data.local.datastore.ThemeMode
import com.edumind.app.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val playerPreferences: PlayerPreferences,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val isLoggingOut = MutableStateFlow(false)

    private val _logoutEvent = MutableSharedFlow<Unit>()
    val logoutEvent: SharedFlow<Unit> = _logoutEvent.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        appPreferences.themeMode,
        appPreferences.notificationsEnabled,
        playerPreferences.defaultQualityHeight,
        playerPreferences.subtitleEnabled,
        isLoggingOut
    ) { theme, notifications, quality, subtitle, loggingOut ->
        SettingsUiState(
            themeMode = theme,
            defaultQualityHeight = quality,
            subtitleEnabled = subtitle,
            notificationsEnabled = notifications,
            isLoggingOut = loggingOut
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { appPreferences.setThemeMode(mode) }
    }

    fun setDefaultQualityHeight(height: Int) {
        viewModelScope.launch { playerPreferences.setDefaultQualityHeight(height) }
    }

    fun setSubtitleEnabled(enabled: Boolean) {
        viewModelScope.launch { playerPreferences.setSubtitleEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setNotificationsEnabled(enabled) }
    }

    fun logout() {
        if (!isLoggingOut.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            profileRepository.logout().fold(
                onSuccess = { _logoutEvent.emit(Unit) },
                onFailure = { isLoggingOut.value = false }
            )
        }
    }
}
