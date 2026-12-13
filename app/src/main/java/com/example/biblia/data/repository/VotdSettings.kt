package com.example.biblia.data.repository

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.biblia.domain.votd.VotdConfig
import com.example.biblia.domain.votd.WidgetTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Daily Verse of the Day reminder choices, in the same DataStore as the other
 * settings (see [SettingsRepository.votd]). Device state: never exported.
 */
class VotdSettings internal constructor(private val context: Context) {

    private object Keys {
        val ENABLED = booleanPreferencesKey("votd_reminder_enabled")
        val HOUR = intPreferencesKey("votd_reminder_hour")
        val MINUTE = intPreferencesKey("votd_reminder_minute")
        val LAST_NOTIFIED_DAY = longPreferencesKey("votd_last_notified_day")
        val WIDGET_THEME = stringPreferencesKey("votd_widget_theme")
    }

    val config: Flow<VotdConfig> = context.settingsStore.data.map { p ->
        VotdConfig(
            enabled = p[Keys.ENABLED] ?: false,
            hour = (p[Keys.HOUR] ?: 7).coerceIn(0, 23),
            minute = (p[Keys.MINUTE] ?: 0).coerceIn(0, 59),
            lastNotifiedDay = p[Keys.LAST_NOTIFIED_DAY] ?: 0L,
            widgetTheme = WidgetTheme.entries.firstOrNull { it.name == p[Keys.WIDGET_THEME] }
                ?: WidgetTheme.FOLLOW_APP,
        )
    }.distinctUntilChanged()

    suspend fun current(): VotdConfig = config.first()

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.settingsStore.edit { block(it) }
    }

    suspend fun setEnabled(value: Boolean) = edit { it[Keys.ENABLED] = value }

    suspend fun setTime(hour: Int, minute: Int) = edit {
        it[Keys.HOUR] = hour.coerceIn(0, 23)
        it[Keys.MINUTE] = minute.coerceIn(0, 59)
    }

    suspend fun setLastNotifiedDay(day: Long) = edit { it[Keys.LAST_NOTIFIED_DAY] = day }

    suspend fun setWidgetTheme(value: WidgetTheme) = edit { it[Keys.WIDGET_THEME] = value.name }
}
