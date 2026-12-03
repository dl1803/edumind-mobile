package com.edumind.app.ui.ai.summary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.response.LectureSummary
import com.edumind.app.repository.SummaryRepository
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.AppException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val GENERATE_ERROR_MESSAGE = "Không thể tạo bản tóm tắt. Vui lòng thử lại."
private const val NOT_READY_DEFAULT_MESSAGE = "Nội dung bài giảng quá ngắn để tóm tắt."
private val NOT_READY_ERROR_CODES = setOf("TRANSCRIPT_TOO_SHORT", "SUMMARY_TOO_SHORT")

@HiltViewModel
class SummaryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SummaryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SummaryUiState>(SummaryUiState.Empty)
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    private var currentLessonId = savedStateHandle.get<String>(Screen.ARG_LESSON_ID).orEmpty()
    private var loadJob: Job? = null
    private var stateBeforeGenerate: SummaryUiState.Success? = null

    init {
        loadCached()
    }

    fun initLessonId(lessonId: String) {
        if (lessonId.isBlank() || lessonId == currentLessonId) return
        loadJob?.cancel()
        currentLessonId = lessonId
        stateBeforeGenerate = null
        _uiState.value = SummaryUiState.Empty
        loadCached()
    }

    fun onGenerate() {
        val current = _uiState.value
        if (currentLessonId.isBlank() || current is SummaryUiState.Loading) return
        loadJob?.cancel()
        stateBeforeGenerate = current as? SummaryUiState.Success
        _uiState.value = SummaryUiState.Loading
        val lessonId = currentLessonId
        loadJob = viewModelScope.launch {
            repository.generateSummary(lessonId).fold(
                onSuccess = { _uiState.value = it.toUiState() },
                onFailure = { _uiState.value = it.toFailureState() }
            )
        }
    }

    fun onCancel() {
        if (_uiState.value !is SummaryUiState.Loading) return
        loadJob?.cancel()
        _uiState.value = stateBeforeGenerate ?: SummaryUiState.Empty
        stateBeforeGenerate = null
    }

    fun onRetry() = onGenerate()

    fun onToggleSection(sectionId: String) {
        _uiState.update { current ->
            if (current !is SummaryUiState.Success) {
                current
            } else {
                val expanded = current.expandedSectionIds
                current.copy(
                    expandedSectionIds = if (sectionId in expanded) expanded - sectionId else expanded + sectionId
                )
            }
        }
    }

    private fun loadCached() {
        if (currentLessonId.isBlank()) return
        loadJob?.cancel()
        val lessonId = currentLessonId
        loadJob = viewModelScope.launch {
            repository.getSummary(lessonId).getOrNull()
                ?.takeIf { it.hasContent }
                ?.let { _uiState.value = it.toUiState() }
        }
    }

    private fun LectureSummary.toUiState(): SummaryUiState =
        if (hasContent) {
            SummaryUiState.Success(summary = this, expandedSectionIds = sections.map { it.id }.toSet())
        } else {
            SummaryUiState.Empty
        }

    private fun Throwable.toFailureState(): SummaryUiState =
        if (this is AppException && errorCode in NOT_READY_ERROR_CODES) {
            SummaryUiState.NotReady(message.ifBlank { NOT_READY_DEFAULT_MESSAGE })
        } else {
            SummaryUiState.Error(GENERATE_ERROR_MESSAGE)
        }
}

