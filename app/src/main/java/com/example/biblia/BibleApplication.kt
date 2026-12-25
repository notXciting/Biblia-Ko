package com.example.biblia

import android.app.Application
import com.example.biblia.data.AppIconManager
import com.example.biblia.data.BibleVersionRegistry
import com.example.biblia.data.votd.VerseOfDayNotification
import com.example.biblia.data.votd.VerseOfDayScheduler
import com.example.biblia.data.votd.VotdWidgetRefreshScheduler
import com.example.biblia.di.AppContainer
import com.example.biblia.ui.uiLocaleTag
import com.example.biblia.widget.VerseOfDayWidgets
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Application entry point owning the manual DI container. */
class BibleApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        warmUp()
    }

    /**
     * Opens Room and loads the last-read chapter into the shared cache on IO
     * while the activity is still inflating, so the reader's first frame
     * already has text. Skipped silently before the first import.
     */
    private fun warmUp() {
        val c = container
        c.applicationScope.launch {
            // One-time: replace the old 1984 NIV rows with the 2011 text.
            runCatching { migrateNiv2011IfNeeded(c) }
            // One-time: replace the old MBB12 rows with the updated TAGMB'12 text.
            runCatching { migrateMbb12IfNeeded(c) }
            runCatching {
                val s = c.settingsRepository.initial()
                // Keep the launcher alias in sync with the saved icon choice.
                AppIconManager.apply(this@BibleApplication, s.appIcon)
                if (c.settingsRepository.isImported(s.versionId)) {
                    c.chapterCache.get(s.versionId, s.book, s.chapter.coerceAtLeast(1))
                }
                VerseOfDayNotification.ensureChannel(this@BibleApplication, uiLocaleTag(s))
                VerseOfDayScheduler.ensure(this@BibleApplication, c.settingsRepository.votd.current())
                VerseOfDayWidgets.updateAll(this@BibleApplication)
            }
            // Always keep the midnight widget refresh scheduled, even if the
            // settings/import warmup above failed.
            runCatching { VotdWidgetRefreshScheduler.ensure(this@BibleApplication) }
        }
        // Keep home-screen widgets in step with the open Bible, accent and theme.
        c.applicationScope.launch {
            c.settingsRepository.settings
                .map { listOf(it.versionId, it.accent.name, it.themeMode.name, it.appLanguage.name) }
                .distinctUntilChanged()
                .collect { VerseOfDayWidgets.updateAll(this@BibleApplication) }
        }
        // The widget color option is device state (VotdSettings), not AppSettings.
        c.applicationScope.launch {
            c.settingsRepository.votd.config
                .map { it.widgetTheme }
                .distinctUntilChanged()
                .collect { VerseOfDayWidgets.updateAll(this@BibleApplication) }
        }
    }

    private suspend fun migrateNiv2011IfNeeded(c: AppContainer) {
        if (c.settingsRepository.isNiv2011Migrated()) return
        val hadNiv = c.settingsRepository.isImported("niv")
        if (hadNiv) c.versionLibrary.discard("niv")
        c.settingsRepository.markNiv2011Migrated()
        // Keep NIV in the loaded set; the new asset is imported on first use.
        if (hadNiv) c.importer.ensureImportedAsync(BibleVersionRegistry.byId("niv"))
    }

    private suspend fun migrateMbb12IfNeeded(c: AppContainer) {
        if (c.settingsRepository.isMbb12Updated()) return
        val hadMbb = c.settingsRepository.isImported("mbb12")
        if (hadMbb) c.versionLibrary.discard("mbb12")
        c.settingsRepository.markMbb12Updated()
        // Keep MBB12 in the loaded set; the new asset is imported on first use.
        if (hadMbb) c.importer.ensureImportedAsync(BibleVersionRegistry.byId("mbb12"))
    }
}
