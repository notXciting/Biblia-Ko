package com.example.biblia.data.votd

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.biblia.R
import com.example.biblia.domain.votd.VerseOfDay
import com.example.biblia.ui.votd.VerseOfDayActionActivity

/** The optional daily verse notification. */
object VerseOfDayNotification {

    const val CHANNEL_ID = "verse_of_day"
    const val DAILY_ID = 4101
    const val TEST_ID = 4102

    fun ensureChannel(context: Context, localeTag: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val localized = localizedContext(context, localeTag)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.votd_title),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = localized.getString(R.string.votd_notification_channel_desc)
        }
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission") // canPost() checks POST_NOTIFICATIONS and the app-level switch.
    fun show(context: Context, verse: VerseOfDay, id: Int = DAILY_ID) {
        if (!canPost(context)) return
        ensureChannel(context, verse.uiLocaleTag)
        val localized = localizedContext(context, verse.uiLocaleTag)
        val text = verse.shareText()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPending = PendingIntent.getActivity(
            context,
            id * 10,
            VerseOfDayIntents.openIntent(context),
            flags,
        )
        val copyPending = PendingIntent.getActivity(
            context,
            id * 10 + 1,
            VerseOfDayActionActivity.copyIntent(context, text, verse.uiLocaleTag),
            flags,
        )
        val sharePending = PendingIntent.getActivity(
            context,
            id * 10 + 2,
            VerseOfDayActionActivity.shareIntent(context, text, verse.uiLocaleTag),
            flags,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_verse_of_day)
            .setContentTitle(localized.getString(R.string.votd_title))
            .setContentText("“${verse.text}”")
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openPending)
            .addAction(
                NotificationCompat.Action(
                    R.drawable.ic_action_copy,
                    localized.getString(R.string.action_copy),
                    copyPending,
                ),
            )
            .addAction(
                NotificationCompat.Action(
                    R.drawable.ic_action_share,
                    localized.getString(R.string.action_share),
                    sharePending,
                ),
            )
            .addAction(
                NotificationCompat.Action(
                    R.drawable.ic_action_open,
                    localized.getString(R.string.action_open),
                    openPending,
                ),
            )
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    fun cancel(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(DAILY_ID)
        manager.cancel(TEST_ID)
    }
}
