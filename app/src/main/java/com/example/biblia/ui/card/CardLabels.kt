package com.example.biblia.ui.card

import androidx.annotation.StringRes
import com.example.biblia.R
import com.example.biblia.domain.card.CardAspect
import com.example.biblia.domain.card.CardLayout
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTextSize
import com.example.biblia.domain.card.CardTheme

/**
 * String resources for every verse-card preset. Kept as plain functions so a
 * unit test can require a label for each enum value in both directions.
 */
object CardLabels {

    @StringRes
    fun theme(theme: CardTheme): Int = when (theme) {
        CardTheme.PAPER -> R.string.card_theme_paper
        CardTheme.IVORY -> R.string.card_theme_ivory
        CardTheme.SAGE -> R.string.card_theme_sage
        CardTheme.SUNRISE -> R.string.card_theme_sunrise
        CardTheme.FOREST -> R.string.card_theme_forest
        CardTheme.OCEAN -> R.string.card_theme_ocean
        CardTheme.BLUSH -> R.string.card_theme_blush
        CardTheme.MIDNIGHT -> R.string.card_theme_midnight
    }

    @StringRes
    fun layout(layout: CardLayout): Int = when (layout) {
        CardLayout.CENTERED -> R.string.card_layout_centered
        CardLayout.TOP_LEFT -> R.string.card_layout_top_left
        CardLayout.FRAMED -> R.string.card_layout_framed
        CardLayout.QUOTE_MARKS -> R.string.card_layout_quote
    }

    @StringRes
    fun aspect(aspect: CardAspect): Int = when (aspect) {
        CardAspect.SQUARE -> R.string.card_aspect_square
        CardAspect.PORTRAIT -> R.string.card_aspect_portrait
        CardAspect.STORY -> R.string.card_aspect_story
        CardAspect.WIDE -> R.string.card_aspect_wide
    }

    @StringRes
    fun texture(texture: CardTexture): Int = when (texture) {
        CardTexture.NONE -> R.string.card_texture_none
        CardTexture.PAPER_GRAIN -> R.string.card_texture_paper_grain
        CardTexture.LINEN -> R.string.card_texture_linen
        CardTexture.SPECKLE -> R.string.card_texture_speckle
        CardTexture.VIGNETTE -> R.string.card_texture_vignette
    }

    @StringRes
    fun textSize(size: CardTextSize): Int = when (size) {
        CardTextSize.SMALL -> R.string.card_size_small
        CardTextSize.MEDIUM -> R.string.card_size_medium
        CardTextSize.LARGE -> R.string.card_size_large
        CardTextSize.XLARGE -> R.string.card_size_xlarge
    }
}
