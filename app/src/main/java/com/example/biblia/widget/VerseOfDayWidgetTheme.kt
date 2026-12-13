package com.example.biblia.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import com.example.biblia.domain.model.AccentColor
import com.example.biblia.domain.model.ThemeMode
import com.example.biblia.domain.votd.WidgetTheme
import com.example.biblia.ui.theme.ThemePalettes
import com.example.biblia.ui.theme.buildScheme

/**
 * Material 3 colors for the widget. Follow-app follows the app/system theme;
 * Dark and Transparent both use the dark palette so the text stays readable
 * (Transparent adds a translucent card in the content).
 */
@Composable
fun VerseOfDayWidgetTheme(
    themeMode: ThemeMode,
    accent: AccentColor,
    systemDark: Boolean,
    widgetTheme: WidgetTheme,
    content: @Composable () -> Unit,
) {
    val colors = remember(themeMode, accent, systemDark, widgetTheme) {
        when (widgetTheme) {
            WidgetTheme.FOLLOW_APP -> if (themeMode == ThemeMode.SYSTEM) {
                ColorProviders(
                    light = buildScheme(ThemePalettes.LIGHT, accent),
                    dark = buildScheme(ThemePalettes.DARK, accent),
                )
            } else {
                val scheme = buildScheme(ThemePalettes.of(themeMode, systemDark), accent)
                ColorProviders(light = scheme, dark = scheme)
            }
            WidgetTheme.DARK, WidgetTheme.TRANSPARENT -> {
                val scheme = buildScheme(ThemePalettes.DARK, accent)
                ColorProviders(light = scheme, dark = scheme)
            }
        }
    }
    GlanceTheme(colors = colors, content = content)
}
