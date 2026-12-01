package com.example.biblia.domain.tts

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A running timer: the chosen [minutes], and when it ends on the timer's clock. */
data class SleepTimerState(val minutes: Int, val endsAt: Long) {
    /** Whole minutes left, rounded up (0 = time is up). */
    fun minutesLeft(now: Long): Int = ((endsAt - now).coerceAtLeast(0) + 59_999).div(60_000).toInt()
}

/**
 * The Listen sleep timer. Nothing fires when time is up: [TtsController] asks
 * after each verse, so the verse being read is always finished. [now] must
 * keep counting while the phone sleeps. Never saved or backed up.
 */
class SleepTimer(private val now: () -> Long) {

    private val _state = MutableStateFlow<SleepTimerState?>(null)
    val state: StateFlow<SleepTimerState?> = _state

    /** [minutes] null = off. */
    fun set(minutes: Int?) {
        _state.value = minutes?.let { SleepTimerState(it, now() + it * 60_000L) }
    }

    /** True once when time is up, and turns the timer off. */
    fun takeExpired(): Boolean {
        val timer = _state.value ?: return false
        if (now() < timer.endsAt) return false
        _state.value = null
        return true
    }

    companion object {
        val CHOICES = listOf(15, 30, 45, 60)
    }
}
