package com.example.biblia

import com.example.biblia.widget.VerseOfDayWidgetSizing
import kotlin.math.max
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
        assertTrue(fitted.text.endsWith("\u2026"))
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
        assertTrue(fitted.text.endsWith("\u2026"))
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
        assertTrue(fitted.text.endsWith("\u2026"))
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
        val spec = VerseOfDayWidgetSizing.layoutSpec(320f, 130f, 1f)
        val large = VerseOfDayWidgetSizing.fit(
            text = text,
            widthDp = VerseOfDayWidgetSizing.verseWidthDp(320f, spec),
            heightDp = VerseOfDayWidgetSizing.verseHeightDp(130f, 1f, spec),
            fontScale = 1f,
            wide = true,
        )
        assertTrue(small.truncated)
        assertFalse(large.truncated)
        assertTrue(large.sizeSp > small.sizeSp)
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
        assertTrue(fitted.text.endsWith("\u2026"))
    }

    // --- Adaptive layouts: both providers share one size-aware composition. ---

    @Test
    fun compactFootprintGetsCenteredLayoutWithoutRail() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(widthDp = 160f, heightDp = 160f, fontScale = 1f)
        assertFalse(spec.wide)
        assertTrue(spec.header)
        // The translucent quote only decorates the wide editorial card.
        assertFalse(spec.watermark)
        assertFalse(spec.rail)
    }

    @Test
    fun wideFootprintGetsEditorialLayoutWithRail() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(widthDp = 320f, heightDp = 120f, fontScale = 1f)
        assertTrue(spec.wide)
        assertTrue(spec.header)
        assertTrue(spec.watermark)
        assertTrue(spec.rail)
    }

    @Test
    fun veryShortFootprintDropsTheHeaderToKeepTheVerse() {
        // A 4x2 squashed by the launcher: header hidden, reference still reserved.
        val spec = VerseOfDayWidgetSizing.layoutSpec(widthDp = 250f, heightDp = 58f, fontScale = 1f)
        assertTrue(spec.wide)
        assertFalse(spec.header)
        assertFalse(spec.watermark)
        assertFalse(spec.rail)
        val height = VerseOfDayWidgetSizing.verseHeightDp(58f, 1f, spec)
        assertTrue("verse keeps room: $height", height >= 12f)
    }

    @Test
    fun largeSystemFontDropsTheHeaderInsteadOfClipping() {
        val normal = VerseOfDayWidgetSizing.layoutSpec(160f, 160f, fontScale = 1f)
        val large = VerseOfDayWidgetSizing.layoutSpec(160f, 160f, fontScale = 2.4f)
        assertTrue(normal.header)
        assertFalse(large.header)
        val verse = VerseOfDayWidgetSizing.verseHeightDp(160f, 2.4f, large)
        assertTrue("verse keeps two lines: $verse", verse >= VerseOfDayWidgetSizing.comfortableVerseHeightDp(2.4f))
    }

    @Test
    fun watermarkDropsAtLargeFontScaleInsteadOfOverflowingTheCard() {
        val normal = VerseOfDayWidgetSizing.layoutSpec(320f, 120f, fontScale = 1f)
        val large = VerseOfDayWidgetSizing.layoutSpec(320f, 120f, fontScale = 1.6f)
        assertTrue(normal.watermark)
        assertFalse(large.watermark)
        assertTrue(VerseOfDayWidgetSizing.verseHeightDp(120f, 1.6f, large) > VerseOfDayWidgetSizing.comfortableVerseHeightDp(1.6f))
    }

    @Test
    fun wideHeaderDropsWhenTheTitleLeavesNoRoomForThePill() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(200f, 140f, fontScale = 1.6f)
        assertTrue(spec.wide)
        assertFalse(spec.header)
        assertFalse(spec.watermark)
    }

    @Test
    fun minimumResizeStillReservesTheReferencePill() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(110f, 110f, fontScale = 1f)
        val height = VerseOfDayWidgetSizing.verseHeightDp(110f, 1f, spec)
        assertTrue(height >= 8f)
        assertTrue(VerseOfDayWidgetSizing.referenceWidthDp(110f, spec) >= 20f)
    }

    @Test
    fun compactReservedHeightsUseTheWholeInnerCard() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(160f, 160f, fontScale = 1f)
        val inner = 160f - 2f * (
            VerseOfDayWidgetSizing.RING_DP +
                VerseOfDayWidgetSizing.verticalPaddingDp(spec.wide, 160f)
            )
        val used = VerseOfDayWidgetSizing.headerHeightDp(spec.wide, 1f) +
            VerseOfDayWidgetSizing.HEADER_GAP_DP +
            VerseOfDayWidgetSizing.verseHeightDp(160f, 1f, spec) +
            VerseOfDayWidgetSizing.FOOTER_GAP_DP +
            VerseOfDayWidgetSizing.footerHeightDp(spec.wide, 1f)
        assertEquals(inner, used, 0.01f)
    }

    @Test
    fun wideTitleAndPillShareOneMetaRow() {
        // Title and pill sit on ONE row, so the verse only pays for the taller
        // of the two, not for a header plus a footer.
        val spec = VerseOfDayWidgetSizing.layoutSpec(320f, 130f, fontScale = 1f)
        val inner = 130f - 2f * (
            VerseOfDayWidgetSizing.RING_DP +
                VerseOfDayWidgetSizing.verticalPaddingDp(spec.wide, 130f)
            )
        val row = max(
            VerseOfDayWidgetSizing.headerHeightDp(spec.wide, 1f),
            VerseOfDayWidgetSizing.footerHeightDp(spec.wide, 1f),
        )
        val used = row + VerseOfDayWidgetSizing.HEADER_GAP_DP + VerseOfDayWidgetSizing.verseHeightDp(130f, 1f, spec)
        assertEquals(inner, used, 0.01f)
        // The verse keeps clearly more height than a stacked header+footer would leave.
        val stacked = VerseOfDayWidgetSizing.headerHeightDp(spec.wide, 1f) +
            VerseOfDayWidgetSizing.HEADER_GAP_DP +
            VerseOfDayWidgetSizing.footerHeightDp(spec.wide, 1f) +
            VerseOfDayWidgetSizing.FOOTER_GAP_DP
        assertTrue(VerseOfDayWidgetSizing.verseHeightDp(130f, 1f, spec) > inner - stacked)
    }

    @Test
    fun wideVerseWidthLeavesRoomForTheRail() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(320f, 120f, fontScale = 1f)
        val inner = VerseOfDayWidgetSizing.innerWidthDp(320f, spec)
        val verse = VerseOfDayWidgetSizing.verseWidthDp(320f, spec)
        assertTrue(spec.rail)
        assertEquals(
            verse,
            inner - VerseOfDayWidgetSizing.RAIL_WIDTH_DP - VerseOfDayWidgetSizing.RAIL_GAP_DP,
            0.01f,
        )
    }

    @Test
    fun wideHeaderLeavesThePillItsOwnRoom() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(250f, 110f, fontScale = 1f)
        val titleWidth = VerseOfDayWidgetSizing.titleWidthDp("TALATA NG ARAW", wide = true, fontScale = 1f)
        val pill = VerseOfDayWidgetSizing.referenceWidthDp(250f, spec, titleWidth)
        assertTrue("pill keeps room for a reference: $pill", pill >= 80f)
        val overhead = VerseOfDayWidgetSizing.pillHorizontalPaddingDp(compact = false) * 2f +
            VerseOfDayWidgetSizing.PILL_DOT_DP + VerseOfDayWidgetSizing.PILL_DOT_GAP_DP
        assertEquals(
            VerseOfDayWidgetSizing.innerWidthDp(250f, spec),
            titleWidth + VerseOfDayWidgetSizing.TITLE_GAP_DP + overhead + pill,
            0.01f,
        )
    }

    @Test
    fun wideVerseWithHeaderStillFitsADailyVerse() {
        val spec = VerseOfDayWidgetSizing.layoutSpec(320f, 120f, fontScale = 1f)
        val text = "Ang Diyos ay pag-ibig, at ang nananatili sa pag-ibig ay nananatili sa Diyos."
        val fitted = VerseOfDayWidgetSizing.fit(
            text = text,
            widthDp = VerseOfDayWidgetSizing.verseWidthDp(320f, spec),
            heightDp = VerseOfDayWidgetSizing.verseHeightDp(120f, 1f, spec),
            fontScale = 1f,
            wide = true,
        )
        assertFalse(fitted.truncated)
        assertTrue("daily verse stays readable: ${fitted.sizeSp}", fitted.sizeSp >= 16f)
    }
}
