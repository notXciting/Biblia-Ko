package com.example.biblia.data.votd

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.biblia.widget.VerseOfDayWidgets

/** Refreshes both widgets at midnight, then schedules the next midnight. */
class VotdWidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        runCatching { VerseOfDayWidgets.updateAll(applicationContext) }
        VotdWidgetRefreshScheduler.scheduleFollowing(applicationContext)
        return Result.success()
    }
}
