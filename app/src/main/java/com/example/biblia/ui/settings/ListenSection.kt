package com.example.biblia.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.biblia.R
import com.example.biblia.domain.tts.TtsPrefs
import com.example.biblia.domain.tts.TtsVoice
import com.example.biblia.domain.tts.VoiceStatus
import com.example.biblia.ui.listen.AnnounceChoices
import com.example.biblia.ui.listen.OnTtsChange
import com.example.biblia.ui.listen.SpeedSlider
import com.example.biblia.ui.listen.StopPointChoices
import com.example.biblia.ui.listen.ValueSlider
import java.util.Locale

/**
 * "Listen" settings: speed, pitch, a voice per language, a test button, what
 * to announce and where to stop. Voices are re-checked on every resume, so returning from the
 * voice installer updates the list.
 */
@Composable
fun ListenSection(
    prefs: TtsPrefs,
    languages: List<String>,
    voices: Map<String, List<TtsVoice>>,
    status: Map<String, VoiceStatus>,
    onRefresh: () -> Unit,
    onVoiceHelp: (language: String, status: VoiceStatus) -> Unit,
    onChange: OnTtsChange,
    onVoice: (language: String, voiceName: String?) -> Unit,
    onTest: () -> Unit,
    /** Language of the Bible in use (announcement example and sample). */
    language: String,
    /** Speaks a sample of the chosen announcements. */
    onSample: () -> Unit,
    /** False on the Listen page, whose header already says "Pakinggan". */
    showTitle: Boolean = true,
) {
    LifecycleResumeEffect(Unit) {
        onRefresh()
        onPauseOrDispose { }
    }
    Column(Modifier.fillMaxWidth()) {
        if (showTitle) SectionTitle(stringResource(R.string.settings_listen))
        Text(
            text = stringResource(R.string.listen_settings_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        VoiceStatusRows(languages = languages, status = status, onHelp = onVoiceHelp)
        SpeedSlider(prefs, onChange)
        ValueSlider(
            label = stringResource(R.string.listen_pitch),
            value = prefs.pitch,
            range = TtsPrefs.MIN_PITCH..TtsPrefs.MAX_PITCH,
            steps = 9,
            format = { String.format(Locale.US, "%.2f", it) },
            onChange = { pitch -> onChange { it.copy(pitch = pitch) } },
        )
        languages.forEach { language ->
            VoicePickerRow(
                language = language,
                selected = prefs.voices[language],
                voices = voices[language].orEmpty(),
                status = status[language],
                onSelect = { onVoice(language, it) },
            )
        }
        FilledTonalButton(onClick = onTest, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.listen_test_voice))
        }
        Spacer(Modifier.height(8.dp))
        AnnounceChoices(prefs, language, onChange)
        OutlinedButton(onClick = onSample, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.announce_sample))
        }
        Spacer(Modifier.height(8.dp))
        StopPointChoices(prefs, onChange)
        Text(
            text = stringResource(R.string.stop_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
