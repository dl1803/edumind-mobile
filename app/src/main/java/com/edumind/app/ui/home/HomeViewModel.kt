package com.edumind.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.local.datastore.AppPreferences
import com.edumind.app.data.local.prefs.TokenManager
import com.edumind.app.data.model.response.FeaturedCourse
import com.edumind.app.repository.HomeRepository
import com.edumind.app.repository.NotificationRepository
import com.edumind.app.repository.ProfileRepository
import com.edumind.app.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val homeRepository: HomeRepository,
    private val notificationRepository: NotificationRepository,
    private val profileRepository: ProfileRepository,
    private val progressRepository: ProgressRepository,
    private val appPreferences: AppPreferences,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isGuest = !tokenManager.isLoggedIn()))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeAuthState()
        observeUnreadCount()
        observeUserProfile()
        loadHomeData()
    }

    private fun observeAuthState() {
        viewModelScope.launch {
            tokenManager.isLoggedInFlow
                .drop(1)
                .collect { isLoggedIn ->
                    _uiState.update { state ->
                        if (isLoggedIn) {
                            state.copy(isGuest = false)
                        } else {
                            state.copy(
                                isGuest = true,
                                continueLearningItems = emptyList(),
                                unreadNotificationCount = 0,
                                userDisplayName = "",
                                userAvatarUrl = null,
                                streakDays = 0
                            )
                        }
                    }
                    loadHomeData()
                }
        }
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            notificationRepository.unreadCount.collect { count ->
                if (tokenManager.isLoggedIn()) {
                    _uiState.update { it.copy(unreadNotificationCount = count) }
                }
            }
        }
    }

    private fun observeUserProfile() {
        viewModelScope.launch {
            combine(appPreferences.userFullName, appPreferences.userAvatarUrl) { name, avatar ->
                name.orEmpty() to avatar
            }.collect { (name, avatar) ->
                if (tokenManager.isLoggedIn()) {
                    _uiState.update { it.copy(userDisplayName = name, userAvatarUrl = avatar) }
                }
            }
        }
    }

    fun refreshUnreadCount() {
        if (!tokenManager.isLoggedIn()) return
        viewModelScope.launch { notificationRepository.refreshUnreadCount() }
    }

    fun loadHomeData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isGuest = !tokenManager.isLoggedIn(), errorMessage = null) }
            fetchDataInternal()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, isGuest = !tokenManager.isLoggedIn(), errorMessage = null) }
            fetchDataInternal()
        }
    }

    private suspend fun fetchDataInternal() = coroutineScope {
        try {
            val isLoggedIn = tokenManager.isLoggedIn()

            // Luồng công khai cho cả Khách vãng lai và Học viên đã đăng nhập
            val featuredDeferred = async { homeRepository.getFeaturedCourses() }
            val recommendedDeferred = async { homeRepository.getRecommendedCourses() }
            val newCoursesDeferred = async { homeRepository.getNewCourses(page = 1) }

            // Chỉ tải dữ liệu cá nhân khi đã có phiên đăng nhập hợp lệ
            val continueDeferred = if (isLoggedIn) async { homeRepository.getContinueLearningItems() } else null
            val unreadDeferred = if (isLoggedIn) async { notificationRepository.refreshUnreadCount() } else null
            val profileDeferred = if (isLoggedIn) async { profileRepository.getProfile() } else null
            val progressDeferred = if (isLoggedIn) async { progressRepository.getProgressOverview() } else null

            val featuredResult = featuredDeferred.await()
            val recommendedResult = recommendedDeferred.await()
            val newCoursesResult = newCoursesDeferred.await()
            val continueResult = continueDeferred?.await()
            unreadDeferred?.await()
            profileDeferred?.await()
            val progressResult = progressDeferred?.await()

            // Chỉ kiểm tra lỗi trên các phân đoạn cốt lõi của trang chủ:
            val primaryFailure = listOf(featuredResult, recommendedResult, newCoursesResult)
                .firstOrNull { it.isFailure }

            if (primaryFailure != null && _uiState.value.featuredCourses.isEmpty()) {
                val errorMsg = primaryFailure.exceptionOrNull()?.localizedMessage
                    ?: "Không thể tải dữ liệu trang chủ. Vui lòng thử lại."
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isGuest = !isLoggedIn,
                        errorMessage = errorMsg
                    )
                }
            } else {
                _uiState.update { state ->
                    val fetchedNew = newCoursesResult.getOrDefault(state.newCourses)
                    val fetchedFeatured = featuredResult.getOrDefault(state.featuredCourses)
                    val resolvedFeatured = fetchedFeatured.ifEmpty {
                        fetchedNew.take(3).map { course ->
                            FeaturedCourse(
                                id = course.id,
                                title = course.title,
                                subtitle = course.instructorName.orEmpty(),
                                bannerUrl = course.thumbnailUrl.orEmpty(),
                                priceVnd = course.priceVnd,
                                rating = course.rating,
                                reviewCount = course.reviewCount,
                                badgeText = "Mới ra mắt",
                                hasAiAssistant = true
                            )
                        }
                    }
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isGuest = !isLoggedIn,
                        featuredCourses = resolvedFeatured,
                        continueLearningItems = if (isLoggedIn) {
                            continueResult?.getOrDefault(state.continueLearningItems) ?: state.continueLearningItems
                        } else {
                            emptyList()
                        },
                        recommendedCourses = recommendedResult.getOrDefault(state.recommendedCourses),
                        newCourses = fetchedNew,
                        unreadNotificationCount = if (isLoggedIn) state.unreadNotificationCount else 0,
                        streakDays = if (isLoggedIn) {
                            progressResult?.getOrNull()?.streakDays ?: state.streakDays
                        } else {
                            0
                        },
                        errorMessage = null
                    )
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = e.localizedMessage ?: "Đã có lỗi xảy ra"
                )
            }
        }
    }
}
