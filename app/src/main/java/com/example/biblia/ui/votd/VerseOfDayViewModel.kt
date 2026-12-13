package com.example.biblia.ui.votd

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.biblia.data.votd.VerseOfDayNotification
import com.example.biblia.data.votd.VerseOfDayScheduler
import com.example.biblia.di.AppContainer
import com.example.biblia.di.openInReader
import com.example.biblia.domain.model.HighlightColor
import com.example.biblia.domain.votd.VerseOfDay
import com.example.biblia.domain.votd.VotdCalendar
import com.example.biblia.domain.votd.VotdConfig
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The daily verse (with day browsing), opening it, saving it, and the reminder choices. */
class VerseOfDayViewModel(private val container: AppContainer) : ViewModel() {

    var verse by mutableStateOf<VerseOfDay?>(null); private set
    var loading by mutableStateOf(true); private set
    var dayIndex by mutableLongStateOf(VotdCalendar.dayIndex()); private set
    private var jumping = false
    private var loadJob: Job? = null

    val isToday: Boolean get() = dayIndex >= VotdCalendar.dayIndex()

    val reminder: StateFlow<VotdConfig> =
        container.settingsRepository.votd.config
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VotdConfig())

    fun load() {
        loadJob?.cancel()
        loading = true
        loadJob = viewModelScope.launch {
            val result = runCatching { container.verseOfDay.forDayIndex(dayIndex) }.getOrNull()
            if (isActive) {
                verse = result
                loading = false
            }
        }
    }

    fun previousDay() {
        dayIndex -= 1
    }

    fun nextDay() {
        val today = VotdCalendar.dayIndex()
        if (dayIndex < today) dayIndex = (dayIndex + 1).coerceAtMost(today)
    }

    /**
     * Saves/changes the same highlight the reader uses. [saved] false removes
     * the highlight; otherwise [color] (default yellow) is applied.
     */
    fun setSaved(verse: VerseOfDay, saved: Boolean, color: HighlightColor = HighlightColor.YELLOW) {
        val verses = (verse.verse..verse.spanEnd).toSet()
        viewModelScope.launch {
            if (saved) {
                container.highlightRepository.set(verse.book, verse.chapter, verses, color)
            } else {
                container.highlightRepository.clear(verse.book, verse.chapter, verses)
            }
        }
    }

    /** Jumps to the displayed verse, then lets the screen pop back to the reader. */
    fun openInBible(onReady: () -> Unit) {
        val current = verse ?: return
        if (jumping) return
        jumping = true
        viewModelScope.launch {
            runCatching {
                container.openInReader(current.versionId, current.book, current.chapter, current.verse)
            }
            onReady()
            jumping = false
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.votd.setEnabled(enabled)
            val config = container.settingsRepository.votd.current()
            if (enabled) {
                VerseOfDayNotification.ensureChannel(
                    container.appContext,
                    verse?.uiLocaleTag ?: "fil",
                )
                VerseOfDayScheduler.enable(container.appContext, config.hour, config.minute)
            } else {
                VerseOfDayScheduler.disable(container.appContext)
                VerseOfDayNotification.cancel(container.appContext)
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            container.settingsRepository.votd.setTime(hour, minute)
            if (container.settingsRepository.votd.current().enabled) {
                VerseOfDayScheduler.enable(container.appContext, hour, minute)
            }
        }
    }

    /** The test always posts today's verse, not the day currently being browsed. */
    fun testNotification() {
        viewModelScope.launch {
            val current = container.verseOfDay.today() ?: return@launch
            VerseOfDayNotification.ensureChannel(container.appContext, current.uiLocaleTag)
            VerseOfDayNotification.show(container.appContext, current, VerseOfDayNotification.TEST_ID)
        }
    }
}
