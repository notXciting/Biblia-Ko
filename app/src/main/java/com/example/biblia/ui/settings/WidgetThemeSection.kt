@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.biblia.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.biblia.R
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.votd.VotdConfig
import com.example.biblia.domain.votd.WidgetTheme
import com.example.biblia.widget.VerseOfDayWidgets
import kotlinx.coroutines.launch

/** Appearance > widget colors: follow the app, dark, or a translucent card. */
@Composable
internal fun WidgetThemeSection(container: AppContainer) {
    val config by container.settingsRepository.votd.config
        .collectAsStateWithLifecycle(initialValue = VotdConfig())

    SectionTitle(stringResource(R.string.widget_theme_title))
    Text(
        text = stringResource(R.string.widget_theme_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        WidgetTheme.entries.forEach { theme ->
            FilterChip(
                selected = config.widgetTheme == theme,
                onClick = {
                    container.applicationScope.launch {
                        container.settingsRepository.votd.setWidgetTheme(theme)
                        VerseOfDayWidgets.updateAll(container.appContext)
                    }
                },
                label = { Text(stringResource(widgetThemeLabel(theme))) },
            )
        }
    }
}

private fun widgetThemeLabel(theme: WidgetTheme): Int = when (theme) {
    WidgetTheme.FOLLOW_APP -> R.string.widget_theme_follow
    WidgetTheme.DARK -> R.string.widget_theme_dark
    WidgetTheme.TRANSPARENT -> R.string.widget_theme_transparent
}
