package com.edumind.app.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.local.datastore.AppPreferences
import com.edumind.app.repository.NotificationRepository
import com.edumind.app.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

data class ProgressHeaderState(
    val userDisplayName: String = "",
    val userAvatarUrl: String? = null,
    val unreadNotificationCount: Int = 0
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val progressRepository: ProgressRepository,
    private val notificationRepository: NotificationRepository,
    private val appPreferences: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProgressUiState>(ProgressUiState.Loading)
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    private val _headerState = MutableStateFlow(ProgressHeaderState())
    val headerState: StateFlow<ProgressHeaderState> = _headerState.asStateFlow()

    init {
        observeUnreadCount()
        observeUserProfile()
        loadProgress()
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            notificationRepository.unreadCount.collect { count ->
                _headerState.update { it.copy(unreadNotificationCount = count) }
            }
        }
    }

    private fun observeUserProfile() {
        viewModelScope.launch {
            combine(appPreferences.userFullName, appPreferences.userAvatarUrl) { name, avatar ->
                name.orEmpty() to avatar
            }.collect { (name, avatar) ->
                _headerState.update { it.copy(userDisplayName = name, userAvatarUrl = avatar) }
            }
        }
    }

    fun refreshUnreadCount() {
        viewModelScope.launch {
            notificationRepository.refreshUnreadCount()
        }
    }

    fun loadProgress() {
        refreshUnreadCount()
        viewModelScope.launch {
            if (_uiState.value !is ProgressUiState.Success) {
                _uiState.value = ProgressUiState.Loading
            }
            progressRepository.getProgressOverview().fold(
                onSuccess = { response ->
                    if (response.courses.isEmpty() && response.totalHoursWatched == 0f) {
                        _uiState.value = ProgressUiState.Empty
                    } else {
                        val totalCompletedLessons = response.courses.sumOf { it.completedLessons }
                        val totalAllLessons = response.courses.sumOf { it.totalLessons }
                        val overall = when {
                            totalAllLessons > 0 -> (totalCompletedLessons * 100f / totalAllLessons).roundToInt()
                            response.courses.isNotEmpty() -> response.courses.map { it.progressPercent }.average().roundToInt()
                            else -> 0
                        }

                        _uiState.value = ProgressUiState.Success(
                            data = response,
                            overallPercent = overall.coerceIn(0, 100)
                        )
                    }
                },
                onFailure = { error ->
                    if (_uiState.value !is ProgressUiState.Success) {
                        _uiState.value = ProgressUiState.Error(
                            message = error.localizedMessage ?: "Đã xảy ra lỗi khi tải tiến độ học tập."
                        )
                    }
                }
            )
        }
    }

    fun retry() {
        _uiState.value = ProgressUiState.Loading
        loadProgress()
    }

    fun toggleGoalSheet(show: Boolean) {
        _uiState.update { current ->
            if (current is ProgressUiState.Success) {
                current.copy(isGoalSheetVisible = show, goalErrorMessage = null)
            } else current
        }
    }

    fun updateDailyGoal(newMinutes: Int) {
        val current = _uiState.value as? ProgressUiState.Success ?: return
        if (newMinutes !in 15..240) {
            _uiState.value = current.copy(goalErrorMessage = "Mục tiêu học tập phải từ 15 đến 240 phút mỗi ngày.")
            return
        }
        if (newMinutes == current.data.dailyGoalMinutes) {
            toggleGoalSheet(false)
            return
        }
        viewModelScope.launch {
            progressRepository.updateDailyGoal(newMinutes).fold(
                onSuccess = {
                    toggleGoalSheet(false)
                    loadProgress()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        if (state is ProgressUiState.Success) {
                            state.copy(
                                goalErrorMessage = error.message?.takeIf { it.isNotBlank() }
                                    ?: "Không thể cập nhật mục tiêu học tập."
                            )
                        } else state
                    }
                }
            )
        }
    }
}
