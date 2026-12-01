@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.biblia.ui.listen

import android.os.SystemClock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.biblia.R
import com.example.biblia.data.catalog.BookCatalog
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.reference.ReferenceFormatter
import com.example.biblia.domain.tts.SleepTimer
import com.example.biblia.domain.tts.SleepTimerState
import com.example.biblia.domain.tts.TtsController
import com.example.biblia.domain.tts.TtsPrefs
import com.example.biblia.domain.tts.TtsState
import com.example.biblia.domain.tts.TtsStatus
import com.example.biblia.ui.KeepAppLocale
import kotlinx.coroutines.delay

/** The Listen player: the floating [ListenBar] and its quick settings sheet. */
@Composable
fun ListenPlayer(
    visible: Boolean,
    tts: TtsState,
    listen: TtsController,
    settings: AppSettings,
    /** Language of the Bible being read (for the announcement example). */
    language: String,
    onChange: OnTtsChange,
    modifier: Modifier = Modifier,
) {
    val running by listen.sleepTimer.state.collectAsStateWithLifecycle()
    val playing = tts.status == TtsStatus.PLAYING
    val left = rememberMinutesLeft(running)
    // Ran out while paused: there is no verse to finish, so it counts as off.
    val timer = running.takeUnless { left == 0 && !playing }
    val minutesLeft = left.takeIf { timer != null }
    var open by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(visible) { if (!visible) open = false }

    ListenBar(
        visible = visible,
        reference = reference(tts, short = false),
        shortReference = reference(tts, short = true),
        playing = playing,
        sleepMinutesLeft = minutesLeft,
        onOpenSettings = { open = true },
        onPlayPause = { if (playing) listen.pause() else listen.resume() },
        onPrevious = { listen.previous() },
        onNext = { listen.next() },
        onStop = { listen.stop() },
        barSize = settings.barSize,
        modifier = modifier,
    )
    if (open && visible) {
        ListenSheet(
            prefs = settings.tts,
            language = language,
            timer = timer,
            minutesLeft = minutesLeft,
            onChange = onChange,
            onTimer = listen.sleepTimer::set,
            onDismiss = { open = false },
        )
    }
}

private fun reference(tts: TtsState, short: Boolean): String {
    if (tts.verse <= 0) return ""
    val book = BookCatalog.book(tts.book)
    return ReferenceFormatter.format(
        if (short) book.displayShortName else book.displayName, tts.chapter, (tts.verse..tts.verseEnd).toList(),
    )
}

/** Whole minutes left on [timer], or null when it's off. */
@Composable
private fun rememberMinutesLeft(timer: SleepTimerState?): Int? {
    if (timer == null) return null
    var left by remember(timer) { mutableIntStateOf(timer.minutesLeft(SystemClock.elapsedRealtime())) }
    LaunchedEffect(timer) {
        while (true) {
            left = timer.minutesLeft(SystemClock.elapsedRealtime())
            delay(1_000)
        }
    }
    return left
}

@Composable
private fun ListenSheet(
    prefs: TtsPrefs,
    language: String,
    timer: SleepTimerState?,
    minutesLeft: Int?,
    onChange: OnTtsChange,
    onTimer: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        KeepAppLocale {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
            ) {
                Text(
                    text = stringResource(R.string.listen_quick_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Hint(stringResource(R.string.listen_next_verse_hint))
                SpeedSlider(prefs, onChange)
                val off = stringResource(R.string.sleep_off)
                ChoiceChips(
                    title = stringResource(R.string.sleep_title),
                    options = listOf<Pair<Int?, String>>(null to off) +
                        SleepTimer.CHOICES.map { it to stringResource(R.string.sleep_minutes, it) },
                    selected = timer?.minutes,
                    onSelect = onTimer,
                )
                Hint(
                    when (minutesLeft) {
                        null -> stringResource(R.string.sleep_hint)
                        0 -> stringResource(R.string.sleep_finishing)
                        else -> stringResource(R.string.sleep_left, minutesLeft)
                    },
                )
                StopPointChoices(prefs, onChange)
                AnnounceChoices(prefs, language, onChange)
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
