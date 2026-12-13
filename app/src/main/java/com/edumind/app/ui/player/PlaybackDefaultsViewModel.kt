package com.edumind.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edumind.app.data.local.datastore.PlayerPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class PlaybackDefaultsViewModel @Inject constructor(
    playerPreferences: PlayerPreferences
) : ViewModel() {

    val defaultQualityHeight: StateFlow<Int> = playerPreferences.defaultQualityHeight
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private var activeLessonId: String? = null
    private var qualityChosen = false

    fun applyDefaultQuality(
        lessonId: String,
        options: List<QualityOption>,
        selectedQuality: QualityOption?,
        setQuality: (QualityOption?) -> Unit
    ) {
        val lessonChanged = activeLessonId != lessonId
        if (lessonChanged) {
            activeLessonId = lessonId
            qualityChosen = false
        }
        if (qualityChosen) return

        val height = defaultQualityHeight.value
        val match = options.firstOrNull { it.height == height && height > 0 }
        if (match != null) {
            qualityChosen = true
            setQuality(match)
        } else if (lessonChanged && selectedQuality != null) {
            setQuality(null)
        }
    }

    fun markQualityChosen(lessonId: String) {
        activeLessonId = lessonId
        qualityChosen = true
    }
}
