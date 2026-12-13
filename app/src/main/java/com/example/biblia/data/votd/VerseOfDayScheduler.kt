package com.example.biblia.data.votd

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.biblia.domain.votd.VotdCalendar
import com.example.biblia.domain.votd.VotdConfig
import java.util.concurrent.TimeUnit

/**
 * Schedules one daily work request. A self-rescheduling one-time request is
 * used instead of PeriodicWork because it keeps the user's chosen time instead
 * of drifting. WorkManager itself is inexact (a few minutes of slack).
 */
object VerseOfDayScheduler {

    const val WORK_NAME = "verse_of_day_daily"

    /** App-start safety net: never replace a notification that is already pending. */
    fun ensure(context: Context, config: VotdConfig) {
        if (config.enabled) enqueue(context, config.hour, config.minute, ExistingWorkPolicy.KEEP)
    }

    fun enable(context: Context, hour: Int, minute: Int) =
        enqueue(context, hour, minute, ExistingWorkPolicy.REPLACE)

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** From inside the worker: append so the running request isn't cancelled by itself. */
    fun scheduleFollowing(context: Context, hour: Int, minute: Int) =
        enqueue(context, hour, minute, ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enqueue(context: Context, hour: Int, minute: Int, policy: ExistingWorkPolicy) {
        val delay = VotdCalendar.nextDelayMillis(hour, minute)
        val request = OneTimeWorkRequestBuilder<VerseOfDayWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_NAME)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }
}
