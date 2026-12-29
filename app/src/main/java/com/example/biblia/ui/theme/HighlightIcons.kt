package com.example.biblia.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.biblia.R
import com.example.biblia.domain.model.HighlightColor

/**
 * A symbol for each highlighter colour (sun, leaf, drop, heart, sparkle) so a
 * colour can be told apart without relying on hue alone. UI-only mapping:
 * [HighlightColor] stays a plain domain enum.
 */
val HighlightColor.icon: ImageVector
    get() = when (this) {
        HighlightColor.YELLOW -> Icons.Outlined.WbSunny
        HighlightColor.GREEN -> Icons.Outlined.Eco
        HighlightColor.BLUE -> Icons.Outlined.WaterDrop
        HighlightColor.PINK -> Icons.Outlined.FavoriteBorder
        HighlightColor.PURPLE -> Icons.Outlined.AutoAwesome
    }

/** Name of the colour, read out by TalkBack on every swatch. */
val HighlightColor.nameRes: Int
    get() = when (this) {
        HighlightColor.YELLOW -> R.string.highlight_color_yellow
        HighlightColor.GREEN -> R.string.highlight_color_green
        HighlightColor.BLUE -> R.string.highlight_color_blue
        HighlightColor.PINK -> R.string.highlight_color_pink
        HighlightColor.PURPLE -> R.string.highlight_color_purple
    }
