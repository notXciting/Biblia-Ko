package com.example.biblia.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent

class VerseOfDayWidgetWide : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        provideContent {
            VerseOfDayWidgetTheme(
                data.settings.themeMode,
                data.settings.accent,
                isSystemDark(context),
                data.widgetTheme,
            ) {
                VerseOfDayWidgetContent(data, wide = true)
            }
        }
    }
}

class VerseOfDayWidgetWideReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VerseOfDayWidgetWide()
}
