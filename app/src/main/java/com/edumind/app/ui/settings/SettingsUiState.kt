package com.edumind.app.ui.settings

import com.edumind.app.BuildConfig
import com.edumind.app.data.local.datastore.ThemeMode

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultQualityHeight: Int = 0,
    val subtitleEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val versionName: String = BuildConfig.VERSION_NAME,
    val isLoggingOut: Boolean = false
)

val QUALITY_HEIGHT_OPTIONS: List<Int> = listOf(0, 1080, 720, 480, 360)

fun qualityLabel(height: Int): String = if (height <= 0) "Tự động" else "${height}p"

fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Theo hệ thống"
    ThemeMode.LIGHT -> "Sáng"
    ThemeMode.DARK -> "Tối"
}
