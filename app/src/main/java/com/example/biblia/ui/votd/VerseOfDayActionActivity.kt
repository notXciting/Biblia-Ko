package com.example.biblia.ui.votd

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.biblia.R
import com.example.biblia.data.votd.localizedContext

/**
 * Invisible activity behind the notification's Copy and Share actions: a
 * user tap is allowed to start an activity, so the clipboard write and the
 * share chooser work on every supported Android version.
 */
class VerseOfDayActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        val locale = intent.getStringExtra(EXTRA_LOCALE) ?: "fil"
        when (intent.action) {
            ACTION_COPY -> if (text.isNotBlank()) {
                val localized = localizedContext(this, locale)
                val clipboard = getSystemService(ClipboardManager::class.java)
                clipboard?.setPrimaryClip(ClipData.newPlainText(localized.getString(R.string.votd_title), text))
                Toast.makeText(localized, R.string.reader_copied_toast, Toast.LENGTH_SHORT).show()
            }
            ACTION_SHARE -> if (text.isNotBlank()) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(send, null))
            }
        }
        finish()
    }

    companion object {
        private const val ACTION_COPY = "com.example.biblia.action.COPY_VERSE"
        private const val ACTION_SHARE = "com.example.biblia.action.SHARE_VERSE"
        private const val EXTRA_TEXT = "com.example.biblia.extra.VERSE_TEXT"
        private const val EXTRA_LOCALE = "com.example.biblia.extra.VERSE_LOCALE"

        fun copyIntent(context: Context, text: String, localeTag: String): Intent =
            actionIntent(context, ACTION_COPY, text, localeTag)

        fun shareIntent(context: Context, text: String, localeTag: String): Intent =
            actionIntent(context, ACTION_SHARE, text, localeTag)

        private fun actionIntent(context: Context, action: String, text: String, localeTag: String): Intent =
            Intent(context, VerseOfDayActionActivity::class.java).apply {
                this.action = action
                putExtra(EXTRA_TEXT, text)
                putExtra(EXTRA_LOCALE, localeTag)
            }
    }
}
