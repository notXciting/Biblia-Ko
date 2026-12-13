package com.example.biblia.widget

import android.content.Context
import android.content.res.Configuration
import com.example.biblia.BibleApplication
import com.example.biblia.R
import com.example.biblia.data.votd.localizedContext
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.votd.VotdConfig
import com.example.biblia.ui.uiLocaleTag

internal suspend fun loadWidgetData(context: Context): VerseOfDayWidgetData {
    val container = (context.applicationContext as? BibleApplication)?.container
    val settings = runCatching { container?.settingsRepository?.initial() }.getOrNull() ?: AppSettings()
    val votd = runCatching { container?.settingsRepository?.votd?.current() }.getOrNull() ?: VotdConfig()
    val verse = runCatching { container?.verseOfDay?.today() }.getOrNull()
    val localized = localizedContext(context, uiLocaleTag(settings))
    return VerseOfDayWidgetData(
        verse = verse,
        settings = settings,
        title = localized.getString(R.string.votd_title),
        unavailable = localized.getString(R.string.votd_widget_unavailable),
        widgetTheme = votd.widgetTheme,
    )
}

internal fun isSystemDark(context: Context): Boolean =
    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
