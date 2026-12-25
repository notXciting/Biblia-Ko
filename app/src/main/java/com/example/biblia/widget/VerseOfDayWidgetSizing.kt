package com.example.biblia.widget

/** A verse text, its chosen size and the lines available at that size. */
data class FittedWidgetVerse(
    val text: String,
    val sizeSp: Float,
    val maxLines: Int,
    val truncated: Boolean,
)

/**
 * Glance Text does not support auto-sizing, so this estimates the largest
 * readable size from the verse length, the available dp and the system
 * font scale. If even the minimum does not fit, it returns an ellipsized
 * string. Kept pure so the short/long/font-scale cases are JVM-tested.
 */
object VerseOfDayWidgetSizing {

    const val MIN_SIZE_SP = 12f
    const val SMALL_MAX_SIZE_SP = 20f
    const val WIDE_MAX_SIZE_SP = 26f
    private const val STEP_SP = 0.5f
    private const val LINE_HEIGHT_FACTOR = 1.25f
    private const val AVERAGE_CHAR_WIDTH_FACTOR = 0.58f

    /**
     * The provider flag is not reliable after a launcher rebind, so the layout
     * is chosen from the actual widget footprint. A 2×2 stays compact; a 4×2
     * and any wide resize use the left-aligned wide layout.
     */
    fun isWide(widthDp: Float, heightDp: Float): Boolean =
        widthDp >= 200f || widthDp > heightDp * 1.5f

    fun fit(
        text: String,
        widthDp: Float,
        heightDp: Float,
        fontScale: Float,
        wide: Boolean,
    ): FittedWidgetVerse {
        val width = widthDp.coerceAtLeast(1f)
        val height = heightDp.coerceAtLeast(1f)
        val scale = fontScale.coerceIn(0.5f, 3f)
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
