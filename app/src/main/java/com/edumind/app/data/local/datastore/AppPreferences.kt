package com.edumind.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "edumind_preferences")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        // Khóa lưu trạng thái đã xem qua màn hình Onboarding hay chưa
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
        val USER_FULL_NAME = stringPreferencesKey("user_full_name")
        val USER_AVATAR_URL = stringPreferencesKey("user_avatar_url")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    /**
     * Flow quan sát cờ has_seen_onboarding. Mặc định là false (người dùng mới tải app).
     */
    val hasSeenOnboarding: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[HAS_SEEN_ONBOARDING] ?: false
    }

    /**
     * Đánh dấu người dùng đã hoàn thành hoặc bấm bỏ qua Onboarding.
     */
    suspend fun setSeenOnboarding(hasSeen: Boolean = true) {
        context.dataStore.edit { preferences ->
            preferences[HAS_SEEN_ONBOARDING] = hasSeen
        }
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { preferences ->
        ThemeMode.entries.firstOrNull { it.name == preferences[THEME_MODE] } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[THEME_MODE] = mode.name
        }
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[NOTIFICATIONS_ENABLED] ?: true
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED] = enabled
        }
    }

    val userFullName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_FULL_NAME]
    }

    val userAvatarUrl: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_AVATAR_URL]
    }

    suspend fun saveUserProfile(fullName: String, avatarUrl: String?) {
        context.dataStore.edit { preferences ->
            preferences[USER_FULL_NAME] = fullName
            if (avatarUrl.isNullOrBlank()) {
                preferences.remove(USER_AVATAR_URL)
            } else {
                preferences[USER_AVATAR_URL] = avatarUrl
            }
        }
    }

    suspend fun clearUserProfile() {
        context.dataStore.edit { preferences ->
            preferences.remove(USER_FULL_NAME)
            preferences.remove(USER_AVATAR_URL)
        }
    }
}
