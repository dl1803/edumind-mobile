package com.edumind.app.ui.ai.summary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.model.response.LectureSummary
import com.edumind.app.repository.NoteRepository
import com.edumind.app.repository.SummaryRepository
import com.edumind.app.ui.navigation.Screen
import com.edumind.app.util.AppException
import com.edumind.app.util.NetworkException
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
private const val QUOTA_EXCEEDED_DEFAULT_MESSAGE = "Bạn đã sử dụng hết hạn mức tóm tắt AI hôm nay."
private const val QUOTA_EXCEEDED_ERROR_CODE = "AI_QUOTA_EXCEEDED"
private const val RATE_LIMITED_HTTP_CODE = 429
private val NOT_READY_ERROR_CODES = setOf("TRANSCRIPT_TOO_SHORT", "SUMMARY_TOO_SHORT")

@HiltViewModel
class SummaryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SummaryRepository,
    private val noteRepository: NoteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SummaryUiState>(SummaryUiState.Empty)
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    private val _selectedScope = MutableStateFlow("full")
    val selectedScope: StateFlow<String> = _selectedScope.asStateFlow()

    private val _selectedChapterId = MutableStateFlow<String?>(null)
    val selectedChapterId: StateFlow<String?> = _selectedChapterId.asStateFlow()

    private var currentLessonId = savedStateHandle.get<String>(Screen.ARG_LESSON_ID).orEmpty()
    private var loadJob: Job? = null
    private var stateBeforeGenerate: SummaryUiState.Success? = null
    private var lastAttemptForceRegenerate = false

    init {
        loadCached()
    }

    fun initLessonId(lessonId: String) {
        if (lessonId.isBlank() || lessonId == currentLessonId) return
        loadJob?.cancel()
        currentLessonId = lessonId
        _selectedScope.value = "full"
        _selectedChapterId.value = null
        stateBeforeGenerate = null
        lastAttemptForceRegenerate = false
        _uiState.value = SummaryUiState.Empty
        loadCached()
    }

    fun onSelectScope(scope: String, chapterId: String? = null) {
        if (_selectedScope.value == scope && _selectedChapterId.value == chapterId) return
        loadJob?.cancel()
        _selectedScope.value = scope
        _selectedChapterId.value = chapterId
        stateBeforeGenerate = null
        lastAttemptForceRegenerate = false
        _uiState.value = SummaryUiState.Empty
        loadCached()
    }

    fun onGenerate(forceRegenerate: Boolean = false) {
        val current = _uiState.value
        if (currentLessonId.isBlank() || current is SummaryUiState.Loading) return
        loadJob?.cancel()
        stateBeforeGenerate = current as? SummaryUiState.Success
        _uiState.value = SummaryUiState.Loading
        val lessonId = currentLessonId
        val scope = _selectedScope.value
        val chapterId = _selectedChapterId.value
        val shouldForce = forceRegenerate || stateBeforeGenerate != null
        lastAttemptForceRegenerate = shouldForce
        loadJob = viewModelScope.launch {
            repository.generateSummary(
                lessonId = lessonId,
                scope = scope,
                chapterId = chapterId,
                forceRegenerate = shouldForce
            ).fold(
                onSuccess = {
                    lastAttemptForceRegenerate = false
                    _uiState.value = it.toUiState()
                },
                onFailure = { _uiState.value = it.toFailureState() }
            )
        }
    }

    fun onRegenerate() = onGenerate(forceRegenerate = true)

    fun saveSectionsToNotes(items: List<Pair<String, Float>>) {
        if (currentLessonId.isBlank() || items.isEmpty()) return
        val lessonId = currentLessonId
        viewModelScope.launch {
            items.forEach { (content, timestampSeconds) ->
                noteRepository.createNote(
                    lessonId = lessonId,
                    content = content,
                    timestampSeconds = timestampSeconds
                )
            }
        }
    }

    fun onCancel() {
        if (_uiState.value !is SummaryUiState.Loading) return
        loadJob?.cancel()
        _uiState.value = stateBeforeGenerate ?: SummaryUiState.Empty
        stateBeforeGenerate = null
        lastAttemptForceRegenerate = false
    }

    fun onRetry() = onGenerate(forceRegenerate = lastAttemptForceRegenerate)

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
        val scope = _selectedScope.value
        val chapterId = _selectedChapterId.value
        loadJob = viewModelScope.launch {
            repository.getSummary(lessonId, scope, chapterId).getOrNull()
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
        when {
            this is AppException && errorCode == QUOTA_EXCEEDED_ERROR_CODE ->
                SummaryUiState.QuotaExceeded(message.ifBlank { QUOTA_EXCEEDED_DEFAULT_MESSAGE })
            this is AppException && errorCode in NOT_READY_ERROR_CODES ->
                SummaryUiState.NotReady(message.ifBlank { NOT_READY_DEFAULT_MESSAGE })
            this is AppException && httpCode == RATE_LIMITED_HTTP_CODE ->
                SummaryUiState.Error(message.ifBlank { GENERATE_ERROR_MESSAGE })
            this is NetworkException ->
                SummaryUiState.Error(message)
            else ->
                SummaryUiState.Error(GENERATE_ERROR_MESSAGE)
        }
}

