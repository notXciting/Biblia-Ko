package com.example.biblia.data.votd

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.biblia.domain.votd.VotdCalendar
import java.util.concurrent.TimeUnit

/**
 * Keeps the home-screen widgets on the current day's verse even when the app
 * is never opened: a self-rescheduling one-time job at local midnight. The
 * widget's daily updatePeriodMillis remains a fallback; WorkManager timing is
 * inexact, so the refresh can land a little after midnight.
 */
object VotdWidgetRefreshScheduler {

    const val WORK_NAME = "verse_of_day_widget_midnight"

    /** App-start safety net: do not replace a refresh that is already pending. */
    fun ensure(context: Context) = enqueue(context, ExistingWorkPolicy.KEEP)

    /** From inside the worker: append so the running request isn't cancelled. */
    fun scheduleFollowing(context: Context) = enqueue(context, ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enqueue(context: Context, policy: ExistingWorkPolicy) {
        val delay = VotdCalendar.nextDelayMillis(0, 0)
        val request = OneTimeWorkRequestBuilder<VotdWidgetRefreshWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }
}
