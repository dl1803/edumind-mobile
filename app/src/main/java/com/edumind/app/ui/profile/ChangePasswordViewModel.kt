package com.edumind.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.repository.ProfileRepository
import com.edumind.app.util.AppException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChangePasswordViewModel @Inject constructor(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    fun onCurrentPasswordChange(value: String) {
        _uiState.update { it.copy(currentPassword = value, currentPasswordError = null, errorMessage = null) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, newPasswordError = null, errorMessage = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun toggleCurrentPasswordVisibility() {
        _uiState.update { it.copy(isCurrentPasswordVisible = !it.isCurrentPasswordVisible) }
    }

    fun toggleNewPasswordVisibility() {
        _uiState.update { it.copy(isNewPasswordVisible = !it.isNewPasswordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun changePassword() {
        val state = _uiState.value
        if (!state.isSaveEnabled) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, currentPasswordError = null, newPasswordError = null, errorMessage = null) }
            profileRepository.changePassword(
                currentPassword = state.currentPassword,
                newPassword = state.newPassword
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSuccess = true,
                            currentPassword = "",
                            newPassword = "",
                            confirmPassword = "",
                            currentPasswordError = null,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    val appError = error as? AppException
                    val message = error.localizedMessage ?: "Đổi mật khẩu thất bại. Vui lòng thử lại."
                    val currentError = if (appError?.errorCode == "WRONG_CURRENT_PASSWORD") {
                        message
                    } else {
                        appError?.fieldErrors?.get("current_password")
                    }
                    val newError = if (
                        appError?.errorCode == "PASSWORD_TOO_WEAK" ||
                        appError?.errorCode == "SAME_AS_OLD_PASSWORD"
                    ) {
                        message
                    } else {
                        appError?.fieldErrors?.get("new_password")
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentPasswordError = currentError,
                            newPasswordError = newError,
                            errorMessage = if (currentError == null && newError == null) message else null
                        )
                    }
                }
            )
        }
    }

    fun resetSuccess() {
        _uiState.update { it.copy(isSuccess = false) }
    }
}
