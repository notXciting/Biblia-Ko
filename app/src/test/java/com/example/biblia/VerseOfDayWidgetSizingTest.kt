package com.example.biblia

import com.example.biblia.widget.VerseOfDayWidgetSizing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseOfDayWidgetSizingTest {

    @Test
    fun shortVerseUsesTheSmallWidgetMaximum() {
        val fitted = VerseOfDayWidgetSizing.fit(
            text = "Love.",
            widthDp = 200f,
            heightDp = 80f,
            fontScale = 1f,
            wide = false,
        )
        assertEquals(20f, fitted.sizeSp, 0.01f)
        assertFalse(fitted.truncated)
    }

    @Test
    fun wideShortVerseUsesTheWideMaximum() {
        val fitted = VerseOfDayWidgetSizing.fit(
            text = "Love.",
            widthDp = 400f,
            heightDp = 80f,
            fontScale = 1f,
            wide = true,
        )
        assertEquals(26f, fitted.sizeSp, 0.01f)
        assertFalse(fitted.truncated)
    }

    @Test
    fun layoutIsChosenFromTheActualWidgetSize() {
        assertFalse(VerseOfDayWidgetSizing.isWide(110f, 110f))
        assertFalse(VerseOfDayWidgetSizing.isWide(160f, 160f))
        assertTrue(VerseOfDayWidgetSizing.isWide(250f, 110f))
        assertTrue(VerseOfDayWidgetSizing.isWide(220f, 110f))
        assertFalse(VerseOfDayWidgetSizing.isWide(160f, 220f))
    }

    @Test
    fun veryLongVerseFallsBackToMinimumAndEllipsis() {
        val esther = "word ".repeat(120).trim()
        val fitted = VerseOfDayWidgetSizing.fit(
            text = esther,
            widthDp = 86f,
            heightDp = 30f,
            fontScale = 1f,
            wide = false,
        )
        assertEquals(VerseOfDayWidgetSizing.MIN_SIZE_SP, fitted.sizeSp, 0.01f)
        assertTrue(fitted.truncated)
        assertTrue(fitted.text.endsWith("…"))
        assertTrue(fitted.text.length < esther.length)
    }

    @Test
    fun esther89IsTruncatedAtTheMinimumOnTheSmallWidget() {
        val esther89 = "Nang ikadalawampu't tatlong araw ng ikatlong buwan, ipinatawag lahat ang " +
            "mga kalihim ng hari. Ipinasulat ni Mordecai sa kanila ang isang liham tungkol sa " +
            "mga Judio upang ipadala sa mga gobernador at mga tagapangasiwa at mga pinuno ng " +
            "127 lalawigan, mula sa India hanggang Etiopia. Ang utos ay nakasulat sa wikang " +
            "ginagamit sa lugar na padadalhan."
        val fitted = VerseOfDayWidgetSizing.fit(
            text = esther89,
            widthDp = 86f,
            heightDp = 30f,
            fontScale = 1f,
            wide = false,
        )
        assertEquals(VerseOfDayWidgetSizing.MIN_SIZE_SP, fitted.sizeSp, 0.01f)
        assertTrue(fitted.truncated)
        assertTrue(fitted.text.endsWith("…"))
    }

    @Test
    fun largeSystemFontReducesOrTruncatesTheVerse() {
        val fitted = VerseOfDayWidgetSizing.fit(
            text = "God is love, and whoever abides in love abides in God.",
            widthDp = 100f,
            heightDp = 40f,
            fontScale = 2f,
            wide = false,
        )
        assertEquals(VerseOfDayWidgetSizing.MIN_SIZE_SP, fitted.sizeSp, 0.01f)
        assertTrue(fitted.truncated)
        assertTrue(fitted.text.endsWith("…"))
    }

    @Test
    fun smallestWidgetSizeKeepsAShortVerseLarge() {
        val fitted = VerseOfDayWidgetSizing.fit(
            text = "Love.",
            widthDp = 86f,
            heightDp = 30f,
            fontScale = 1f,
            wide = false,
        )
        assertEquals(20f, fitted.sizeSp, 0.01f)
        assertFalse(fitted.truncated)
    }

    @Test
    fun aLargerWidgetFitsMoreTextBeforeTruncating() {
        val text = "Grace and peace to you from God our Father and the Lord Jesus Christ. ".repeat(2)
        val small = VerseOfDayWidgetSizing.fit(text, 86f, 30f, 1f, wide = false)
        val large = VerseOfDayWidgetSizing.fit(text, 226f, 100f, 1f, wide = true)
        assertTrue(small.truncated)
        assertFalse(large.truncated)
    }

    @Test
    fun tinyAvailableSpaceStillReturnsEllipsis() {
        val fitted = VerseOfDayWidgetSizing.fit(
            text = "A verse that cannot fit.",
            widthDp = 10f,
            heightDp = 10f,
            fontScale = 1f,
            wide = false,
        )
        assertEquals(VerseOfDayWidgetSizing.MIN_SIZE_SP, fitted.sizeSp, 0.01f)
        assertTrue(fitted.truncated)
        assertTrue(fitted.text.endsWith("…"))
    }
}
