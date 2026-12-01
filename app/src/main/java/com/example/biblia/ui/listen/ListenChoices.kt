@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.biblia.ui.listen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.biblia.R
import com.example.biblia.domain.tts.AnnounceStyle
import com.example.biblia.domain.tts.Announcer
import com.example.biblia.domain.tts.ChapterAnnounce
import com.example.biblia.domain.tts.StartAnnounce
import com.example.biblia.domain.tts.StopPoint
import com.example.biblia.domain.tts.TtsPrefs
import com.example.biblia.domain.tts.VerseAnnounce
import java.util.Locale

/*
 * Listen choices shared by Settings > Pakinggan and the player's quick
 * settings. Each one takes the saved prefs and reports a change to them.
 */

internal typealias OnTtsChange = ((TtsPrefs) -> TtsPrefs) -> Unit

/** A title and wrapping chips, exactly one selected ([selected] may match none). */
@Composable
internal fun <T> ChoiceChips(title: String, options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (value, label) ->
                FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) })
            }
        }
    }
}

@Composable
internal fun SpeedSlider(prefs: TtsPrefs, onChange: OnTtsChange) {
    ValueSlider(
        label = stringResource(R.string.listen_speed),
        value = prefs.rate,
        range = TtsPrefs.MIN_RATE..TtsPrefs.MAX_RATE,
        steps = 14, // 0.05 increments
        format = { String.format(Locale.US, "%.2f×", it) },
        onChange = { rate -> onChange { it.copy(rate = rate) } },
    )
}

/** The announcement style, what it sounds like and, for Custom, its three parts. */
@Composable
internal fun AnnounceChoices(prefs: TtsPrefs, language: String, onChange: OnTtsChange) {
    ChoiceChips(
        title = stringResource(R.string.announce_title),
        options = listOf(
            AnnounceStyle.TEXT_ONLY to stringResource(R.string.announce_text_only),
            AnnounceStyle.NUMBERS to stringResource(R.string.announce_numbers),
            AnnounceStyle.GUIDED to stringResource(R.string.announce_guided),
            AnnounceStyle.FULL to stringResource(R.string.announce_full),
            AnnounceStyle.CUSTOM to stringResource(R.string.announce_custom),
        ),
        selected = prefs.announce,
        onSelect = { style -> onChange { it.copy(announce = style) } },
    )
    if (prefs.announce == AnnounceStyle.CUSTOM) CustomAnnounce(prefs, onChange)
    AnnounceExample(prefs, language)
}

@Composable
private fun CustomAnnounce(prefs: TtsPrefs, onChange: OnTtsChange) {
    val none = stringResource(R.string.announce_none)
    val bookAndChapter = stringResource(R.string.announce_book_chapter)
    val reference = stringResource(R.string.announce_reference)
    ChoiceChips(
        title = stringResource(R.string.announce_at_start),
        options = listOf(
            StartAnnounce.NONE to none,
            StartAnnounce.CHAPTER to bookAndChapter,
            StartAnnounce.REFERENCE to reference,
        ),
        selected = prefs.custom.start,
        onSelect = { v -> onChange { it.copy(custom = it.custom.copy(start = v)) } },
    )
    ChoiceChips(
        title = stringResource(R.string.announce_at_chapter),
        options = listOf(
            ChapterAnnounce.NONE to none,
            ChapterAnnounce.CHAPTER to stringResource(R.string.announce_chapter),
            ChapterAnnounce.BOOK_AND_CHAPTER to bookAndChapter,
        ),
        selected = prefs.custom.chapter,
        onSelect = { v -> onChange { it.copy(custom = it.custom.copy(chapter = v)) } },
    )
    ChoiceChips(
        title = stringResource(R.string.announce_at_verse),
        options = listOf(
            VerseAnnounce.NONE to none,
            VerseAnnounce.NUMBER to stringResource(R.string.announce_number),
            VerseAnnounce.VERSE to stringResource(R.string.announce_verse_number),
            VerseAnnounce.REFERENCE to reference,
        ),
        selected = prefs.custom.verse,
        onSelect = { v -> onChange { it.copy(custom = it.custom.copy(verse = v)) } },
    )
}

/** The exact words for a start, the next verse and a new chapter, in the Bible's language. */
@Composable
private fun AnnounceExample(prefs: TtsPrefs, language: String) {
    val examples = remember(prefs.parts, language) { Announcer.examples(prefs.parts, language) }
    val labels = listOf(R.string.announce_at_start, R.string.announce_at_next, R.string.announce_at_chapter)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            labels.zip(examples).forEach { (label, example) ->
                Text(
                    text = stringResource(label) + ": " +
                        if (example.isEmpty()) stringResource(R.string.announce_text_only) else "“$example”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun StopPointChoices(prefs: TtsPrefs, onChange: OnTtsChange) {
    ChoiceChips(
        title = stringResource(R.string.stop_title),
        options = listOf(
            StopPoint.NEVER to stringResource(R.string.stop_never),
            StopPoint.CHAPTER to stringResource(R.string.stop_chapter),
            StopPoint.BOOK to stringResource(R.string.stop_book),
            StopPoint.REPEAT_CHAPTER to stringResource(R.string.stop_repeat),
        ),
        selected = prefs.stopAt,
        onSelect = { v -> onChange { it.copy(stopAt = v) } },
    )
}

/** Labelled slider that persists only when the drag ends. */
@Composable
internal fun ValueSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
) {
    var current by remember(value) { mutableFloatStateOf(value) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                text = format(current),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = current,
            onValueChange = { current = it },
            valueRange = range,
            steps = steps,
            onValueChangeFinished = { onChange(current) },
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}
