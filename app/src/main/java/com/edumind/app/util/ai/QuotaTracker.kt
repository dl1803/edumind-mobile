package com.edumind.app.util.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.edumind.app.util.ClockProvider
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

data class QuotaSnapshot(
    val remaining: Int,
    val dailyLimit: Int
) {
    val canAsk: Boolean
        get() = remaining > 0
}

@Singleton
class QuotaTracker @Inject constructor(
    @Named(QuotaTracker.STORE_NAME) private val dataStore: DataStore<Preferences>,
    private val clock: ClockProvider
) {

    suspend fun canAsk(): Boolean {
        val prefs = readPreferences()
        return readUsed(prefs) < readLimit(prefs)
    }

    suspend fun consume() {
        update { prefs ->
            val used = readUsed(prefs)
            prefs[DATE_KEY] = todayKey()
            prefs[USED_TODAY] = (used + 1).coerceAtMost(readLimit(prefs))
        }
    }

    suspend fun sync(remaining: Int, dailyLimit: Int? = null) {
        update { prefs ->
            val limit = dailyLimit?.takeIf { it > 0 } ?: readLimit(prefs)
            prefs[DAILY_LIMIT] = limit
            prefs[DATE_KEY] = todayKey()
            prefs[USED_TODAY] = (limit - remaining).coerceIn(0, limit)
        }
    }

    suspend fun snapshot(): QuotaSnapshot {
        val prefs = readPreferences()
        val limit = readLimit(prefs)
        val used = readUsed(prefs).coerceIn(0, limit)
        return QuotaSnapshot(
            remaining = (limit - used).coerceAtLeast(0),
            dailyLimit = limit
        )
    }

    suspend fun clear() {
        update { prefs ->
            prefs.remove(USED_TODAY)
            prefs.remove(DATE_KEY)
            prefs.remove(DAILY_LIMIT)
        }
    }

    private suspend fun readPreferences(): Preferences =
        dataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .first()

    private suspend fun update(transform: suspend (MutablePreferences) -> Unit) {
        try {
            dataStore.edit(transform)
        } catch (_: IOException) {
        }
    }

    private fun readLimit(prefs: Preferences): Int =
        prefs[DAILY_LIMIT]?.takeIf { it > 0 } ?: DEFAULT_DAILY_LIMIT

    private fun readUsed(prefs: Preferences): Int =
        if (prefs[DATE_KEY] == todayKey()) prefs[USED_TODAY] ?: 0 else 0

    private fun todayKey(): String =
        Instant.ofEpochMilli(clock.currentTimeMillis()).atZone(ZONE).toLocalDate().toString()

    companion object {
        const val STORE_NAME = "ai_quota"
        const val DEFAULT_DAILY_LIMIT = 50
        private val ZONE: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        private val USED_TODAY = intPreferencesKey("used_today")
        private val DATE_KEY = stringPreferencesKey("date_key")
        private val DAILY_LIMIT = intPreferencesKey("daily_limit")
    }
}
