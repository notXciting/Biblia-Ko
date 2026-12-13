package com.example.biblia.data.votd

import android.content.Context
import android.content.Intent
import com.example.biblia.MainActivity

/** One explicit intent shared by the notification and the widgets. */
object VerseOfDayIntents {

    const val EXTRA_OPEN = "com.example.biblia.extra.OPEN_VERSE_OF_DAY"

    fun openIntent(context: Context): Intent = Intent(context, MainActivity::class.java).apply {
        putExtra(EXTRA_OPEN, true)
        addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP,
        )
    }
}
