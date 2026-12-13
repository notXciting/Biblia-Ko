package com.example.biblia.data.votd

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.biblia.BibleApplication
import com.example.biblia.domain.votd.VotdCalendar
import com.example.biblia.widget.VerseOfDayWidgets

/** Posts today's verse (when allowed) and schedules the next day's run. */
class VerseOfDayWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BibleApplication ?: return Result.success()
        val container = app.container
        val config = container.settingsRepository.votd.current()
        if (!config.enabled) return Result.success()

        runCatching {
            val verse = container.verseOfDay.today()
            if (verse != null) {
                VerseOfDayNotification.ensureChannel(applicationContext, verse.uiLocaleTag)
                val today = VotdCalendar.dayIndex()
                if (VerseOfDayNotification.canPost(applicationContext) && config.lastNotifiedDay != today) {
                    VerseOfDayNotification.show(applicationContext, verse)
                    container.settingsRepository.votd.setLastNotifiedDay(today)
                }
            }
            VerseOfDayWidgets.updateAll(applicationContext)
        }

        val latest = container.settingsRepository.votd.current()
        if (latest.enabled) {
            VerseOfDayScheduler.scheduleFollowing(applicationContext, latest.hour, latest.minute)
        }
        return Result.success()
    }
}
