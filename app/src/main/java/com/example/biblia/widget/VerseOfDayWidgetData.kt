package com.example.biblia.widget

import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.votd.VerseOfDay
import com.example.biblia.domain.votd.WidgetTheme

/** Everything a widget composition needs, resolved once per update. */
data class VerseOfDayWidgetData(
    val verse: VerseOfDay?,
    val settings: AppSettings,
    val title: String,
    val unavailable: String,
    val widgetTheme: WidgetTheme,
)
