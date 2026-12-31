package com.edumind.app.ui.search

import com.edumind.app.data.model.response.CourseSummary

sealed interface SearchUiState {
    data class Idle(
        val keyword: String = "",
        val suggestions: List<CourseSummary> = emptyList(),
        val recentSearches: List<String> = emptyList(),
        val trendingKeywords: List<String> = emptyList()
    ) : SearchUiState

    data object Loading : SearchUiState

    data class Success(
        val keyword: String,
        val courses: List<CourseSummary>
    ) : SearchUiState

    data class Empty(
        val keyword: String,
        val suggestedKeywords: List<String> = emptyList()
    ) : SearchUiState

    data class Error(
        val message: String
    ) : SearchUiState
}
