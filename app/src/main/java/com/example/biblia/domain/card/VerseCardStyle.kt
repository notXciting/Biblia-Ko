package com.example.biblia.domain.card

import com.example.biblia.domain.model.ReadingFont
import androidx.compose.runtime.Immutable

/** Export sizes of a verse card in pixels (width x height). No A4. */
enum class CardAspect(val widthPx: Int, val heightPx: Int) {
    SQUARE(1080, 1080),
    PORTRAIT(1080, 1350),
    STORY(1080, 1920),
    WIDE(1080, 608),
}

/** Faint overlay drawn over the card background. */
enum class CardTexture { NONE, PAPER_GRAIN, LINEN, SPECKLE, VIGNETTE }

/** How the verse, reference and version are placed on the card. */
enum class CardLayout { CENTERED, TOP_LEFT, FRAMED, QUOTE_MARKS }

/**
 * Verse text size adjustment. [MEDIUM] keeps the pure auto-fit. Larger sizes
 * raise the auto-fit ceiling by [scale] and trim the card's padding and gaps
 * so even a verse that already fills the card grows; [SMALL] shrinks the text
 * and gives it more breathing room. The verse always stays auto-fitted so it
 * never pushes the reference or version off the card. Persisted in settings
 * and backups.
 */
enum class CardTextSize(val scale: Float) {
    SMALL(0.8f),
    MEDIUM(1.0f),
    LARGE(1.2f),
    XLARGE(1.4f),
}

/**
 * Background presets for a verse card. Colours are opaque ARGB longs stored in
 * the domain so backups and settings never depend on Compose types.
 * [backgroundBottom] null means a solid [backgroundTop]; otherwise a linear
 * gradient runs from top to bottom at [gradientAngleDeg] (CSS convention: 180
 * = straight down). Every [textColor] is >= 4.5:1 and every [accentColor] (the
 * reference line) >= 3:1 on every colour of the gradient (stops and mixes) —
 * verified in VerseCardStyleTest.
 */
enum class CardTheme(
    val backgroundTop: Long,
    val backgroundBottom: Long?,
    val gradientAngleDeg: Float,
    val textColor: Long,
    val accentColor: Long,
    val defaultTexture: CardTexture,
) {
    PAPER(0xFFF9F1E2, null, 180f, 0xFF2A241C, 0xFF8A2B1C, CardTexture.PAPER_GRAIN),
    IVORY(0xFFFFFCF5, 0xFFF4ECDA, 180f, 0xFF26221C, 0xFF7C5A2A, CardTexture.NONE),
    SAGE(0xFFEDF3E8, 0xFFD9E6D1, 160f, 0xFF1D2A20, 0xFF2F5A39, CardTexture.LINEN),
    SUNRISE(0xFFFFE8C9, 0xFFF8BE93, 135f, 0xFF38241A, 0xFF7E3414, CardTexture.VIGNETTE),
    FOREST(0xFF163023, 0xFF0B1E14, 160f, 0xFFF3F7EF, 0xFFB9D9A9, CardTexture.PAPER_GRAIN),
    OCEAN(0xFF11304A, 0xFF091C2E, 160f, 0xFFEAF5FB, 0xFF93D0EF, CardTexture.SPECKLE),
    BLUSH(0xFFFCEBF1, 0xFFF6D6E1, 180f, 0xFF382430, 0xFF91405F, CardTexture.SPECKLE),
    MIDNIGHT(0xFF15151C, 0xFF07070A, 200f, 0xFFF4F4F7, 0xFFCBF0FF, CardTexture.VIGNETTE);

    /** True when the card has a dark background (light text on it). */
    val isDark: Boolean get() = luminance(textColor) > luminance(backgroundTop)
}

/** The verse text and its reference, ready to draw on a card. */
@Immutable
data class VerseCardData(val text: String, val reference: String, val version: String)

/** Everything the verse-card renderer needs to draw; saved in settings and backups. */
@Immutable
data class VerseCardStyle(
    val theme: CardTheme = CardTheme.PAPER,
    val layout: CardLayout = CardLayout.CENTERED,
    val aspect: CardAspect = CardAspect.SQUARE,
    val font: ReadingFont = ReadingFont.DEFAULT,
    val texture: CardTexture = theme.defaultTexture,
    val showVersion: Boolean = true,
    val textSize: CardTextSize = CardTextSize.MEDIUM,
)

/**
 * Mixes two opaque ARGB colours in sRGB; [t] = 0 gives [a], 1 gives [b].
 * Used by the contrast test to cover the whole gradient, not just its stops.
 */
internal fun mixColor(a: Long, b: Long, t: Float): Long {
    fun channel(shift: Int): Long {
        val ca = (a shr shift) and 0xFF
        val cb = (b shr shift) and 0xFF
        return Math.round((ca * (1.0 - t) + cb * t).toDouble())
    }
    return (0xFFL shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

/** WCAG relative luminance of an opaque 0xAARRGGBB colour. */
internal fun luminance(color: Long): Double {
    fun channel(shift: Int) = ((color shr shift) and 0xFF) / 255.0
    fun lin(c: Double) = if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    return 0.2126 * lin(channel(16)) + 0.7152 * lin(channel(8)) + 0.0722 * lin(channel(0))
}

/** WCAG contrast ratio between two opaque colours (1..21). */
internal fun contrastRatio(a: Long, b: Long): Double {
    val la = luminance(a)
    val lb = luminance(b)
    val hi = maxOf(la, lb)
    val lo = minOf(la, lb)
    return (hi + 0.05) / (lo + 0.05)
}
