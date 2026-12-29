package com.example.biblia.widget

import kotlin.math.max

/** A verse text, its chosen size and the lines available at that size. */
data class FittedWidgetVerse(
    val text: String,
    val sizeSp: Float,
    val maxLines: Int,
    val truncated: Boolean,
)

/**
 * How one widget draws at its actual footprint. Both widget providers use the
 * same adaptive composition, so a 2×2 resized wide gets the wide editorial
 * layout and a 4×2 resized short drops its header to keep the verse large.
 */
data class WidgetLayoutSpec(
    val wide: Boolean,
    /** Accent ornament + "TALATA NG ARAW" title shown when there is room. */
    val header: Boolean,
    /** Large translucent closing quote in the bottom corner (wide only). */
    val watermark: Boolean,
    /** Vertical accent rail beside the verse (wide editorial layout). */
    val rail: Boolean,
)

/**
 * Geometry and text fitting of the Verse of the Day widget. Glance has no
 * auto-sizing text, so every measurement is derived here from the real widget
 * footprint ([androidx.glance.LocalSize]) and the system font scale, and the
 * composable renders those exact numbers.
 *
 * Two compositions share one spec:
 * - **Wide (4×2)**: one meta row at the top — accent dash + title on the left,
 *   reference pill on the right — then the verse beside a left accent rail.
 *   Putting the title and the pill on the same row frees ~20dp of height for
 *   the verse, which is the difference between a 12sp and an 17sp verse on a
 *   320×120dp widget.
 * - **Compact (2×2)**: centered accent dash + title, verse, reference pill.
 *
 * The header (and the quote watermark with it) is dropped whenever keeping it
 * would leave the verse less than two lines at the smallest readable size, or
 * would squeeze the pill below a usable width. The verse and the reference
 * are therefore never clipped off the card.
 */
object VerseOfDayWidgetSizing {

    const val MIN_SIZE_SP = 12f
    const val SMALL_MAX_SIZE_SP = 20f
    const val WIDE_MAX_SIZE_SP = 26f
    private const val STEP_SP = 0.5f
    private const val LINE_HEIGHT_FACTOR = 1.35f
    private const val AVERAGE_CHAR_WIDTH_FACTOR = 0.58f
    /** Bold UPPERCASE title glyphs average wider than mixed-case body text. */
    private const val TITLE_CHAR_WIDTH_FACTOR = 0.68f
    /** Conservative title length ("VERSE OF THE DAY" / "TALATA NG ARAW"). */
    private const val TYPICAL_TITLE_CHARS = 16f
    /** Keeps at least two lines of the smallest size when the header is shown. */
    private const val COMFORTABLE_LINES = 2f
    /** Narrowest a reference pill may get before the wide header is dropped. */
    private const val MIN_PILL_WIDTH_DP = 56f

    // Card geometry (dp / sp at fontScale 1). Shared by sizing and the widget UI.
    const val RING_DP = 1f
    const val SMALL_PADDING_DP = 10f
    const val WIDE_PADDING_DP = 11f
    const val SMALL_TITLE_SP = 9f
    const val WIDE_TITLE_SP = 9.5f
    const val SMALL_REFERENCE_SP = 10.5f
    const val WIDE_REFERENCE_SP = 11f
    const val DASH_HEIGHT_DP = 3f
    const val DASH_GAP_DP = 3f
    const val HEADER_GAP_DP = 4f
    const val FOOTER_GAP_DP = 4f
    const val PILL_HORIZONTAL_PADDING_DP = 9f
    const val SMALL_PILL_HORIZONTAL_PADDING_DP = 7f
    const val PILL_VERTICAL_PADDING_DP = 2f
    const val PILL_DOT_DP = 4f
    const val PILL_DOT_GAP_DP = 5f
    const val TITLE_GAP_DP = 8f
    const val RAIL_WIDTH_DP = 3f
    const val RAIL_GAP_DP = 10f

    /**
     * The provider flag is not reliable after a launcher rebind, so the layout
     * is chosen from the actual widget footprint. A 2×2 stays compact; a 4×2
     * and any wide resize use the left-aligned wide layout.
     */
    fun isWide(widthDp: Float, heightDp: Float): Boolean =
        widthDp >= 200f || widthDp > heightDp * 1.5f

    fun contentPaddingDp(wide: Boolean): Float = if (wide) WIDE_PADDING_DP else SMALL_PADDING_DP

    /**
     * Vertical padding. A widget squashed shorter than 100dp (below the
     * launcher's minimum resize) trims its top and bottom air proportionally so
     * the verse still gets a readable line instead of losing it to the padding.
     */
    fun verticalPaddingDp(wide: Boolean, heightDp: Float): Float {
        val base = contentPaddingDp(wide)
        return if (heightDp >= 100f) base else (base * (heightDp / 100f)).coerceAtLeast(5f)
    }

    fun rootCornerRadiusDp(wide: Boolean): Float = if (wide) 28f else 24f

    fun titleSizeSp(wide: Boolean): Float = if (wide) WIDE_TITLE_SP else SMALL_TITLE_SP

    fun referenceSizeSp(wide: Boolean): Float = if (wide) WIDE_REFERENCE_SP else SMALL_REFERENCE_SP

    fun dashWidthDp(wide: Boolean): Float = if (wide) 22f else 18f

    /** Horizontal padding inside the reference pill (the compact one is tighter). */
    fun pillHorizontalPaddingDp(compact: Boolean): Float =
        if (compact) SMALL_PILL_HORIZONTAL_PADDING_DP else PILL_HORIZONTAL_PADDING_DP

    /** Ornament (dash + gap) + one title line. */
    fun headerHeightDp(wide: Boolean, fontScale: Float): Float =
        DASH_HEIGHT_DP + DASH_GAP_DP + titleSizeSp(wide) * scale(fontScale) * LINE_HEIGHT_FACTOR

    /** Reference pill: vertical padding + one text line. */
    fun footerHeightDp(wide: Boolean, fontScale: Float): Float =
        PILL_VERTICAL_PADDING_DP * 2f + referenceSizeSp(wide) * scale(fontScale) * LINE_HEIGHT_FACTOR

    /** Two lines of the smallest size: the least room the verse should keep. */
    fun comfortableVerseHeightDp(fontScale: Float): Float =
        COMFORTABLE_LINES * MIN_SIZE_SP * scale(fontScale) * LINE_HEIGHT_FACTOR

    /** Estimated width of the bold uppercase title at the system font scale. */
    fun titleWidthDp(title: String, wide: Boolean, fontScale: Float): Float =
        title.length * titleSizeSp(wide) * scale(fontScale) * TITLE_CHAR_WIDTH_FACTOR

    /** Inner height available to the content (inside the 1dp ring and padding). */
    fun innerHeightDp(heightDp: Float, spec: WidgetLayoutSpec): Float =
        (heightDp - 2f * (RING_DP + verticalPaddingDp(spec.wide, heightDp))).coerceAtLeast(1f)

    private fun innerWidthDp(widthDp: Float, wide: Boolean): Float =
        (widthDp - 2f * (RING_DP + contentPaddingDp(wide))).coerceAtLeast(1f)

    /** Inner width available to the content (inside the 1dp ring and card padding). */
    fun innerWidthDp(widthDp: Float, spec: WidgetLayoutSpec): Float =
        innerWidthDp(widthDp, spec.wide)

    /** Width left for the verse text after the accent rail (wide layout). */
    fun verseWidthDp(widthDp: Float, spec: WidgetLayoutSpec): Float {
        val rail = if (spec.rail) RAIL_WIDTH_DP + RAIL_GAP_DP else 0f
        return (innerWidthDp(widthDp, spec) - rail).coerceAtLeast(1f)
    }

    /**
     * Width left for the reference text inside the pill. The wide pill adds a
     * decorative dot and shares its row with the title ([titleWidthDp]); the
     * compact pill is dotless with tighter padding so a numbered reference
     * ("1 Cor 16:14") still fits on a 2×2 widget.
     */
    fun referenceWidthDp(
        widthDp: Float,
        spec: WidgetLayoutSpec,
        titleWidthDp: Float = 0f,
    ): Float {
        val overhead = pillHorizontalPaddingDp(compact = !spec.wide) * 2f +
            (if (spec.wide) PILL_DOT_DP + PILL_DOT_GAP_DP else 0f)
        val sharing = if (spec.wide && spec.header) titleWidthDp + TITLE_GAP_DP else 0f
        return (innerWidthDp(widthDp, spec) - overhead - sharing).coerceAtLeast(1f)
    }

    /**
     * Height left for the verse once the chrome is reserved. In the wide
     * layout the title and the pill share ONE meta row, so only the taller of
     * the two is subtracted; on the compact widget the title is above the
     * verse and the pill below it, so both are subtracted.
     */
    fun verseHeightDp(heightDp: Float, fontScale: Float, spec: WidgetLayoutSpec): Float {
        val inner = innerHeightDp(heightDp, spec)
        val header = headerHeightDp(spec.wide, fontScale)
        val footer = footerHeightDp(spec.wide, fontScale)
        val verse = if (spec.wide) {
            val row = if (spec.header) max(header, footer) else footer
            inner - row - (if (spec.header) HEADER_GAP_DP else FOOTER_GAP_DP)
        } else {
            var h = inner - footer - FOOTER_GAP_DP
            if (spec.header) h -= header + HEADER_GAP_DP
            h
        }
        return verse.coerceAtLeast(1f)
    }

    /**
     * Chooses the adaptive presentation from the actual widget size and the
     * system font scale. The header is kept only while the verse still gets
     * two lines of the smallest readable size (and, on the wide layout, the
     * title leaves the reference pill a usable width); otherwise it is dropped
     * so the verse and the reference keep their room.
     */
    fun layoutSpec(widthDp: Float, heightDp: Float, fontScale: Float): WidgetLayoutSpec {
        val wide = isWide(widthDp, heightDp)
        val scale = scale(fontScale)
        val innerHeight = heightDp - 2f * (RING_DP + verticalPaddingDp(wide, heightDp))
        val header = headerHeightDp(wide, scale)
        val footer = footerHeightDp(wide, scale)
        val verseWithHeader = if (wide) {
            innerHeight - max(header, footer) - HEADER_GAP_DP
        } else {
            innerHeight - header - HEADER_GAP_DP - footer - FOOTER_GAP_DP
        }
        val headerFitsHeight = verseWithHeader >= comfortableVerseHeightDp(scale)
        val headerFitsWidth = !wide ||
            innerWidthDp(widthDp, wide) -
            TYPICAL_TITLE_CHARS * titleSizeSp(true) * scale * TITLE_CHAR_WIDTH_FACTOR -
            TITLE_GAP_DP >= MIN_PILL_WIDTH_DP
        val showHeader = headerFitsHeight && headerFitsWidth
        // The translucent closing quote is decoration for the wide editorial
        // card; it is dropped together with the header and at large font scales.
        val watermark = wide && widthDp >= 240f && heightDp >= 100f && showHeader && scale <= 1.15f
        val rail = wide && heightDp >= 88f && widthDp >= 200f
        return WidgetLayoutSpec(
            wide = wide,
            header = showHeader,
            watermark = watermark,
            rail = rail,
        )
    }

    private fun scale(fontScale: Float): Float = fontScale.coerceIn(0.5f, 3f)

    fun fit(
        text: String,
        widthDp: Float,
        heightDp: Float,
        fontScale: Float,
        wide: Boolean,
    ): FittedWidgetVerse {
        val width = widthDp.coerceAtLeast(1f)
        val height = heightDp.coerceAtLeast(1f)
        val scale = scale(fontScale)
        val maxSize = if (wide) WIDE_MAX_SIZE_SP else SMALL_MAX_SIZE_SP
        var size = maxSize
        while (size >= MIN_SIZE_SP) {
            val maxLines = maxLines(height, size, scale)
            val chars = charsPerLine(width, size, scale)
            if (estimateLines(text, chars) <= maxLines) {
                return FittedWidgetVerse(text, size, maxLines, false)
            }
            size -= STEP_SP
        }

        val maxLines = maxLines(height, MIN_SIZE_SP, scale)
        val chars = charsPerLine(width, MIN_SIZE_SP, scale)
        val maxChars = chars * maxLines
        if (text.length <= maxChars) {
            return FittedWidgetVerse(text, MIN_SIZE_SP, maxLines, false)
        }
        return FittedWidgetVerse(
            text = truncate(text, maxChars, chars, maxLines),
            sizeSp = MIN_SIZE_SP,
            maxLines = maxLines,
            truncated = true,
        )
    }

    fun charsPerLine(widthDp: Float, sizeSp: Float, fontScale: Float): Int =
        (widthDp / (sizeSp * fontScale * AVERAGE_CHAR_WIDTH_FACTOR))
            .toInt()
            .coerceAtLeast(1)

    fun lineHeightDp(sizeSp: Float, fontScale: Float): Float =
        sizeSp * fontScale * LINE_HEIGHT_FACTOR

    fun estimateLines(text: String, charsPerLine: Int): Int {
        if (text.isBlank()) return 1
        var lines = 1
        var current = 0
        for (word in text.trim().split(Regex("\\s+"))) {
            val length = word.length
            if (current == 0) {
                current = length
            } else if (current + 1 + length <= charsPerLine) {
                current += 1 + length
            } else {
                lines++
                current = length
            }
            if (current > charsPerLine) {
                val extra = (current - 1) / charsPerLine
                lines += extra
                current -= extra * charsPerLine
            }
        }
        return lines
    }

    private fun maxLines(heightDp: Float, sizeSp: Float, fontScale: Float): Int =
        (heightDp / lineHeightDp(sizeSp, fontScale)).toInt().coerceAtLeast(1)

    private fun truncate(text: String, maxChars: Int, charsPerLine: Int, maxLines: Int): String {
        if (maxChars <= 1) return "…"
        var candidate = text.take(maxChars - 1)
        val lastSpace = candidate.lastIndexOf(' ')
        if (lastSpace >= (maxChars - 1) / 2) candidate = candidate.substring(0, lastSpace)
        candidate = candidate.trimEnd() + "…"
        while (candidate.length > 1 &&
            (candidate.length > maxChars || estimateLines(candidate, charsPerLine) > maxLines)
        ) {
            candidate = candidate.dropLast(1).trimEnd().dropLast(1).trimEnd() + "…"
        }
        return candidate
    }
}
