package com.example.biblia.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

/** Refreshes every Verse of the Day widget instance on the home screen. */
object VerseOfDayWidgets {

    suspend fun updateAll(context: Context) {
        runCatching { VerseOfDayWidgetSmall().updateAll(context) }
        runCatching { VerseOfDayWidgetWide().updateAll(context) }
    }
}
