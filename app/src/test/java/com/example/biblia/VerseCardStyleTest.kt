package com.example.biblia

import com.example.biblia.domain.card.CardAspect
import com.example.biblia.domain.card.CardLayout
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTheme
import com.example.biblia.domain.card.VerseCardStyle
import com.example.biblia.domain.card.contrastRatio
import com.example.biblia.domain.card.mixColor
import com.example.biblia.ui.card.CardLabels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contrast and sizing guarantees for the verse-card presets: every text colour
 * stays readable over the whole background (stops and everything mixed between
 * them), every aspect has exactly one 1080px edge, and the defaults line up.
 */
class VerseCardStyleTest {

    private fun backgroundColors(theme: CardTheme): List<Long> {
        val bottom = theme.backgroundBottom ?: return listOf(theme.backgroundTop)
        return (0..10).map { mixColor(theme.backgroundTop, bottom, it / 10f) }
    }

    @Test
    fun verseTextReadableOverEveryBackground() {
        for (theme in CardTheme.entries) {
            for (bg in backgroundColors(theme)) {
                val ratio = contrastRatio(theme.textColor, bg)
                assertTrue("$theme text on ${bg.toString(16)}: $ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun referenceAccentReadableOverEveryBackground() {
        for (theme in CardTheme.entries) {
            for (bg in backgroundColors(theme)) {
                val ratio = contrastRatio(theme.accentColor, bg)
                assertTrue("$theme accent on ${bg.toString(16)}: $ratio", ratio >= 3.0)
            }
        }
    }

    @Test
    fun everyAspectIsAccessibleAtExportSize() {
        for (aspect in CardAspect.entries) {
            val has1080 = aspect.widthPx == 1080 || aspect.heightPx == 1080
            assertTrue("$aspect", has1080)
            val ratio = aspect.widthPx.toFloat() / aspect.heightPx.toFloat()
            val name = when (aspect) {
                CardAspect.SQUARE -> 1f
                CardAspect.PORTRAIT -> 4f / 5f
                CardAspect.STORY -> 9f / 16f
                CardAspect.WIDE -> 16f / 9f
            }
            assertEquals("$aspect ratio", name, ratio, 0.002f)
        }
    }

    @Test
    fun aspectsAreTheFourSocialSizes() {
        assertEquals(
            listOf(1080 to 1080, 1080 to 1350, 1080 to 1920, 1080 to 608),
            CardAspect.entries.map { it.widthPx to it.heightPx },
        )
    }

    @Test
    fun styleDefaultsFollowTheTheme() {
        val style = VerseCardStyle()
        assertEquals(CardTheme.PAPER, style.theme)
        assertEquals(CardLayout.CENTERED, style.layout)
        assertEquals(CardAspect.SQUARE, style.aspect)
        assertEquals(style.theme.defaultTexture, style.texture)
        assertTrue(style.showVersion)
    }

    @Test
    fun everyThemeLaysOutBothDarkAndLightCorrectly() {
        val dark = CardTheme.entries.filter { it.isDark }.toSet()
        assertEquals(
            setOf(CardTheme.FOREST, CardTheme.OCEAN, CardTheme.MIDNIGHT),
            dark,
        )
    }

    @Test
    fun everyThemePresetHasADistinctBackground() {
        val tops = CardTheme.entries.map { it.backgroundTop }.distinct()
        assertEquals(CardTheme.entries.size, tops.size)
        assertTrue(CardTexture.entries.isNotEmpty())
        assertTrue(CardLayout.entries.size == 4)
    }

    @Test
    fun everyPresetHasItsOwnLabel() {
        assertEquals(
            listOf(
                R.string.card_theme_paper, R.string.card_theme_ivory, R.string.card_theme_sage,
                R.string.card_theme_sunrise, R.string.card_theme_forest, R.string.card_theme_ocean,
                R.string.card_theme_blush, R.string.card_theme_midnight,
            ),
            CardTheme.entries.map { CardLabels.theme(it) },
        )
        assertEquals(
            listOf(
                R.string.card_layout_centered, R.string.card_layout_top_left,
                R.string.card_layout_framed, R.string.card_layout_quote,
            ),
            CardLayout.entries.map { CardLabels.layout(it) },
        )
        assertEquals(
            listOf(
                R.string.card_aspect_square, R.string.card_aspect_portrait,
                R.string.card_aspect_story, R.string.card_aspect_wide,
            ),
            CardAspect.entries.map { CardLabels.aspect(it) },
        )
        assertEquals(
            listOf(
                R.string.card_texture_none, R.string.card_texture_paper_grain, R.string.card_texture_linen,
                R.string.card_texture_speckle, R.string.card_texture_vignette,
            ),
            CardTexture.entries.map { CardLabels.texture(it) },
        )
    }
}
