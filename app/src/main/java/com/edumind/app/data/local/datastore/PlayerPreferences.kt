package com.edumind.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.playerDataStore: DataStore<Preferences> by preferencesDataStore(name = "player_preferences")

enum class SubtitleFontSize(val textSp: Int, val lineHeightSp: Int) {
    SMALL(12, 16),
    MEDIUM(14, 20),
    LARGE(16, 22)
}

@Singleton
class PlayerPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val preferences: Flow<Preferences> = context.playerDataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val subtitleEnabled: Flow<Boolean> = preferences.map { it[SUBTITLE_ENABLED] ?: true }

    val subtitleFontSize: Flow<SubtitleFontSize> = preferences.map { prefs ->
        SubtitleFontSize.entries.firstOrNull { it.name == prefs[SUBTITLE_FONT_SIZE] }
            ?: SubtitleFontSize.MEDIUM
    }

    val defaultQualityHeight: Flow<Int> = preferences.map { it[DEFAULT_QUALITY_HEIGHT] ?: 0 }

    suspend fun setSubtitleEnabled(enabled: Boolean) {
        context.playerDataStore.edit { it[SUBTITLE_ENABLED] = enabled }
    }

    suspend fun setSubtitleFontSize(fontSize: SubtitleFontSize) {
        context.playerDataStore.edit { it[SUBTITLE_FONT_SIZE] = fontSize.name }
    }

    suspend fun setDefaultQualityHeight(height: Int) {
        context.playerDataStore.edit { it[DEFAULT_QUALITY_HEIGHT] = height }
    }

    private companion object {
        val SUBTITLE_ENABLED = booleanPreferencesKey("subtitle_enabled")
        val SUBTITLE_FONT_SIZE = stringPreferencesKey("subtitle_font_size")
        val DEFAULT_QUALITY_HEIGHT = intPreferencesKey("default_quality_height")
    }
}
