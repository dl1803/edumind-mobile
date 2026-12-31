package com.edumind.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.local.datastore.AppPreferences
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val homeRepository: HomeRepository,
    private val notificationRepository: NotificationRepository,
    private val profileRepository: ProfileRepository,
    private val progressRepository: ProgressRepository,
    private val appPreferences: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeUnreadCount()
        observeUserProfile()
        loadHomeData()
    }

    private fun observeUnreadCount() {
        viewModelScope.launch {
            notificationRepository.unreadCount.collect { count ->
                _uiState.update { it.copy(unreadNotificationCount = count) }
            }
        }
    }

    private fun observeUserProfile() {
        viewModelScope.launch {
            combine(appPreferences.userFullName, appPreferences.userAvatarUrl) { name, avatar ->
                name.orEmpty() to avatar
            }.collect { (name, avatar) ->
                _uiState.update { it.copy(userDisplayName = name, userAvatarUrl = avatar) }
            }
        }
    }

    fun refreshUnreadCount() {
        viewModelScope.launch { notificationRepository.refreshUnreadCount() }
    }

    fun loadHomeData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            fetchDataInternal()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            fetchDataInternal()
        }
    }

    private suspend fun fetchDataInternal() = coroutineScope {
        try {
            // Tải song song 5 luồng độc lập
            val featuredDeferred = async { homeRepository.getFeaturedCourses() }
            val continueDeferred = async { homeRepository.getContinueLearningItems() }
            val recommendedDeferred = async { homeRepository.getRecommendedCourses() }
            val newCoursesDeferred = async { homeRepository.getNewCourses(page = 1) }
            val unreadDeferred = async { notificationRepository.refreshUnreadCount() }
            val profileDeferred = async { profileRepository.getProfile() }
            val progressDeferred = async { progressRepository.getProgressOverview() }

            val featuredResult = featuredDeferred.await()
            val continueResult = continueDeferred.await()
            val recommendedResult = recommendedDeferred.await()
            val newCoursesResult = newCoursesDeferred.await()
            unreadDeferred.await()
            profileDeferred.await()
            val progressResult = progressDeferred.await()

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
                        featuredCourses = resolvedFeatured,
                        continueLearningItems = continueResult.getOrDefault(state.continueLearningItems),
                        recommendedCourses = recommendedResult.getOrDefault(state.recommendedCourses),
                        newCourses = fetchedNew,
                        streakDays = progressResult.getOrNull()?.streakDays ?: state.streakDays,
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
