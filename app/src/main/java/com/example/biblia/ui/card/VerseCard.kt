package com.example.biblia.ui.card

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.biblia.R
import com.example.biblia.domain.card.CardAspect
import com.example.biblia.domain.card.CardLayout
import com.example.biblia.domain.card.CardTextSize
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTheme
import com.example.biblia.domain.card.VerseCardData
import com.example.biblia.domain.card.VerseCardStyle
import com.example.biblia.ui.theme.rememberReadingType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Line-height factor of the verse text (multiplied by the typeface's own factor). */
internal const val VERSE_LINE_FACTOR = 1.30f

/**
 * Geometry of one card, all in EXPORT PIXELS (never dp): the same numbers at
 * any phone density, font scale or app UI size. The composable only converts
 * these to dp/sp at the last moment with `px.toDp()` / `px.toSp()`.
 */
internal class CardMetrics(
    val width: Float,
    val height: Float,
    val padX: Float,
    val padY: Float,
    val frameInset: Float,
    val frameStroke: Float,
    val textBoxWidth: Float,
    val referencePx: Float,
    val versionPx: Float,
    val referenceGap: Float,
    val quotePx: Float,
    val quoteGap: Float,
    val accentBarW: Float,
    val accentBarH: Float,
    val accentBarGap: Float,
    val minVersePx: Float,
    val maxVersePx: Float,
)

/**
 * Pure geometry for [layout] at [widthPx] x [heightPx]. [textSize] raises the
 * verse ceiling and trims the surrounding air for larger sizes (and does the
 * reverse for smaller ones), so every verse — even one already filling the
 * card — changes size when the setting changes. Footer and decoration heights
 * are measured separately in [VerseCard] via [verseBoxHeightPx].
 */
internal fun cardMetrics(
    layout: CardLayout,
    widthPx: Float,
    heightPx: Float,
    textSize: CardTextSize = CardTextSize.MEDIUM,
): CardMetrics {
    val scale = textSize.scale
    // Air shrinks faster than the text grows so a box-limited verse still has
    // room to grow; smaller text gets proportionally more breathing room.
    val air = 1f / (scale * sqrt(scale))
    val referencePx = widthPx * 0.036f
    val versionPx = widthPx * 0.026f
    val referenceGap = heightPx * 0.045f * air
    val quotePx = min(widthPx, heightPx) * 0.24f
    val quoteGap = heightPx * 0.015f * air
    val accentBarW = widthPx * 0.07f
    val accentBarH = (widthPx * 0.005f).coerceAtLeast(3f)
    val accentBarGap = heightPx * 0.03f * air
    val frameInset = widthPx * 0.042f
    val frameStroke = (widthPx * 0.0035f).coerceAtLeast(2f)

    var padX = widthPx * 0.11f * air
    var padY = heightPx * 0.11f * air
    when (layout) {
        CardLayout.CENTERED -> Unit
        CardLayout.TOP_LEFT -> {
            padX = widthPx * 0.09f * air
            padY = heightPx * 0.10f * air
        }
        CardLayout.FRAMED -> {
            padX = frameInset + widthPx * 0.085f * air
            padY = frameInset + heightPx * 0.085f * air
        }
        CardLayout.QUOTE_MARKS -> {
            padX = widthPx * 0.10f * air
            padY = heightPx * 0.09f * air
        }
    }
    val textBoxWidth = widthPx - 2f * padX
    return CardMetrics(
        width = widthPx,
        height = heightPx,
        padX = padX,
        padY = padY,
        frameInset = frameInset,
        frameStroke = frameStroke,
        textBoxWidth = textBoxWidth,
        referencePx = referencePx,
        versionPx = versionPx,
        referenceGap = referenceGap,
        quotePx = quotePx,
        quoteGap = quoteGap,
        accentBarW = accentBarW,
        accentBarH = accentBarH,
        accentBarGap = accentBarGap,
        // A low emergency floor (about 13 px on a 1080 card) so even the
        // longest selections shrink to fit instead of pushing the reference
        // and version out of the card.
        minVersePx = widthPx * 0.012f,
        maxVersePx = widthPx * 0.086f * scale,
    )
}

/**
 * Vertical room left for the verse text: the card minus its padding, the
 * layout's decoration (accent bar or opening quote) and the measured footer
 * (reference + version). Never negative.
 */
internal fun verseBoxHeightPx(
    metrics: CardMetrics,
    layout: CardLayout,
    referenceHeightPx: Float,
    versionHeightPx: Float,
    quoteHeightPx: Float = 0f,
): Float {
    val decoration = when (layout) {
        CardLayout.CENTERED, CardLayout.FRAMED -> 0f
        CardLayout.TOP_LEFT -> metrics.accentBarH + metrics.accentBarGap
        CardLayout.QUOTE_MARKS -> quoteHeightPx + metrics.quoteGap
    }
    val footer = referenceHeightPx + versionHeightPx + metrics.referenceGap
    return (metrics.height - 2f * metrics.padY - decoration - footer).coerceAtLeast(1f)
}

/** Solid background or an angled linear gradient (CSS convention: 180 = top to bottom). */
internal fun cardBackground(theme: CardTheme): Brush {
    val bottom = theme.backgroundBottom ?: return SolidColor(Color(theme.backgroundTop))
    return AngledGradientBrush(listOf(Color(theme.backgroundTop), Color(bottom)), theme.gradientAngleDeg)
}

private class AngledGradientBrush(
    private val colors: List<Color>,
    private val angleDeg: Float,
) : ShaderBrush() {

    override fun createShader(size: Size): Shader {
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = sin(rad).toFloat()
        val dy = -cos(rad).toFloat()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
        return LinearGradientShader(
            from = Offset(cx - dx * half, cy - dy * half),
            to = Offset(cx + dx * half, cy + dy * half),
            colors = colors,
        )
    }

    override fun equals(other: Any?): Boolean =
        other is AngledGradientBrush && other.colors == colors && other.angleDeg == angleDeg

    override fun hashCode(): Int = 31 * colors.hashCode() + angleDeg.hashCode()
}

/**
 * Draws one verse card at its EXACT export size ([CardAspect.widthPx] x
 * [CardAspect.heightPx] pixels): every size is computed in pixels and only
 * converted to dp/sp for layout, so the picture is identical at any phone font
 * size and app UI size. The verse font is the largest that fits the measured
 * text area (footer and decoration are measured, never estimated), and the
 * verse is the only weighted child so the reference and version can never be
 * squeezed off the card. When [layer] is given, the card records itself into
 * it so `layer.toImageBitmap()` captures the full-resolution card, not the
 * preview.
 */
@Composable
fun VerseCard(
    data: VerseCardData,
    style: VerseCardStyle,
    modifier: Modifier = Modifier,
    layer: GraphicsLayer? = null,
) {
    val density = LocalDensity.current
    val reading = rememberReadingType(style.font)
    val measurer = rememberTextMeasurer()
    val theme = style.theme
    val aspect = style.aspect
    val widthPx = aspect.widthPx.toFloat()
    val heightPx = aspect.heightPx.toFloat()
    val metrics = remember(style.layout, widthPx, heightPx, style.textSize) {
        cardMetrics(style.layout, widthPx, heightPx, style.textSize)
    }
    val align = if (style.layout == CardLayout.TOP_LEFT || style.layout == CardLayout.QUOTE_MARKS) {
        TextAlign.Start
    } else {
        TextAlign.Center
    }
    val referenceStyle = with(density) {
        TextStyle(
            fontFamily = reading.family,
            fontWeight = FontWeight.SemiBold,
            fontSize = metrics.referencePx.toSp(),
            lineHeight = (metrics.referencePx * 1.45f).toSp(),
            letterSpacing = (metrics.referencePx * 0.04f).toSp(),
            textAlign = align,
        )
    }
    val versionStyle = with(density) {
        TextStyle(
            fontFamily = reading.family,
            fontWeight = FontWeight.Normal,
            fontSize = metrics.versionPx.toSp(),
            lineHeight = (metrics.versionPx * 1.45f).toSp(),
            letterSpacing = (metrics.versionPx * 0.08f).toSp(),
            textAlign = align,
        )
    }
    val quoteStyle = with(density) {
        TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = metrics.quotePx.toSp(),
            lineHeight = metrics.quotePx.toSp(),
        )
    }
    // The footer and the quote glyph are measured with the same styles the
    // composable draws them with, so the verse box never over- or under-counts
    // them on any aspect ratio or layout.
    val boxHeightPx = remember(
        data.reference,
        data.version,
        style.showVersion,
        style.layout,
        metrics,
        referenceStyle,
        versionStyle,
        quoteStyle,
        density,
    ) {
        val referenceH = measureTextHeightPx(measurer, data.reference, referenceStyle, metrics.textBoxWidth, maxLines = 1, softWrap = false)
        val versionH = if (style.showVersion) {
            measureTextHeightPx(measurer, data.version, versionStyle, metrics.textBoxWidth, maxLines = 1, softWrap = false)
        } else {
            0f
        }
        val quoteH = if (style.layout == CardLayout.QUOTE_MARKS) {
            measureTextHeightPx(measurer, "\u201C", quoteStyle, metrics.textBoxWidth, maxLines = 1, softWrap = false)
        } else {
            0f
        }
        verseBoxHeightPx(metrics, style.layout, referenceH, versionH, quoteH)
    }
    val fitted = remember(data.text, metrics, reading, align, density, boxHeightPx) {
        fitVerse(measurer, data.text, reading.family, reading.lineHeight, align, density, metrics, boxHeightPx)
    }
    val verseStyle = with(density) {
        TextStyle(
            fontFamily = reading.family,
            fontWeight = FontWeight.Normal,
            fontSize = fitted.sizePx.toSp(),
            lineHeight = (fitted.sizePx * VERSE_LINE_FACTOR * reading.lineHeight).toSp(),
            textAlign = align,
        )
    }
    val grainBrush = if (style.texture == CardTexture.PAPER_GRAIN) rememberCardGrainBrush() else null
    val recordModifier = if (layer != null) {
        Modifier.drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(recordModifier)
            .background(cardBackground(theme))
            .drawBehind { drawCardTexture(style.texture, theme, grainBrush) },
    ) {
        CardBody(
            data = data,
            style = style,
            metrics = metrics,
            verseStyle = verseStyle,
            verseHeightPx = fitted.heightPx,
            verseMaxLines = fitted.maxLines,
            referenceStyle = referenceStyle,
            versionStyle = versionStyle,
            quoteStyle = quoteStyle,
            density = density,
        )
    }
}

/** Height (in export pixels) the given text occupies on one line at [style]. */
private fun measureTextHeightPx(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    maxWidthPx: Float,
    maxLines: Int,
    softWrap: Boolean,
): Float {
    val result = measurer.measure(
        text = AnnotatedString(text),
        style = style,
        overflow = TextOverflow.Ellipsis,
        softWrap = softWrap,
        maxLines = maxLines,
        constraints = Constraints(maxWidth = maxWidthPx.toInt().coerceAtLeast(1)),
    )
    return result.size.height.toFloat()
}

/** The chosen verse size, the height it occupies and its line budget (export pixels). */
internal data class FittedVerse(val sizePx: Float, val heightPx: Float, val maxLines: Int)

/**
 * Largest verse font (in export pixels) whose layout fits the measured text
 * box, together with the exact height that text will take. The height is used
 * as a fixed layout height for the verse, so it can never grow past the box
 * and push the reference and version off the card.
 */
internal fun fitVerse(
    measurer: TextMeasurer,
    text: String,
    family: FontFamily,
    lineHeightFactor: Float,
    align: TextAlign,
    density: Density,
    metrics: CardMetrics,
    boxHeightPx: Float,
): FittedVerse {
    val height = boxHeightPx.coerceAtLeast(1f)
    val maxWidth = metrics.textBoxWidth.toInt().coerceAtLeast(1)
    val annotated = AnnotatedString(text)
    fun styleFor(px: Float): TextStyle = with(density) {
        TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = px.toSp(),
            lineHeight = (px * VERSE_LINE_FACTOR * lineHeightFactor).toSp(),
            textAlign = align,
        )
    }
    fun fits(px: Float): Boolean {
        val result = measurer.measure(
            text = annotated,
            style = styleFor(px),
            constraints = Constraints(maxWidth = maxWidth, maxHeight = height.toInt().coerceAtLeast(1)),
        )
        return !result.hasVisualOverflow && result.size.height <= height
    }
    val size = when {
        fits(metrics.maxVersePx) -> metrics.maxVersePx
        !fits(metrics.minVersePx) -> metrics.minVersePx
        else -> {
            var lo = metrics.minVersePx
            var hi = metrics.maxVersePx
            repeat(12) {
                val mid = (lo + hi) / 2f
                if (fits(mid)) lo = mid else hi = mid
            }
            lo
        }
    }
    val natural = measurer.measure(
        text = annotated,
        style = styleFor(size),
        constraints = Constraints(maxWidth = maxWidth),
    ).size.height.toFloat()
    // Whole lines only: a verse too long for the card ends in an ellipsis on a
    // complete line instead of being sliced mid-glyph at the bottom.
    val lineHeight = size * VERSE_LINE_FACTOR * lineHeightFactor
    val maxLines = (height / lineHeight).toInt().coerceAtLeast(1)
    return FittedVerse(sizePx = size, heightPx = min(natural, height), maxLines = maxLines)
}

@Composable
private fun CardBody(
    data: VerseCardData,
    style: VerseCardStyle,
    metrics: CardMetrics,
    verseStyle: TextStyle,
    referenceStyle: TextStyle,
    versionStyle: TextStyle,
    quoteStyle: TextStyle,
    verseHeightPx: Float,
    verseMaxLines: Int,
    density: Density,
) {
    val theme = style.theme
    val textColor = Color(theme.textColor)
    val accent = Color(theme.accentColor)
    with(density) {
        val padX = metrics.padX.toDp()
        val padY = metrics.padY.toDp()
        val refGap = metrics.referenceGap.toDp()
        // Fixed to the measured verse height (never weight): the verse cannot
        // grow into the footer, so the reference and version always stay on
        // the card — in every layout and aspect ratio.
        val verseHeight = verseHeightPx.toDp()
        when (style.layout) {
            CardLayout.CENTERED -> Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = padX, vertical = padY),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = data.text,
                    style = verseStyle,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = verseMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().height(verseHeight),
                )
                Spacer(Modifier.height(refGap))
                ReferenceBlock(data, style, referenceStyle, versionStyle, accent, TextAlign.Center)
            }

            CardLayout.TOP_LEFT -> Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = padX, vertical = padY),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                Box(
                    Modifier
                        .width(metrics.accentBarW.toDp())
                        .height(metrics.accentBarH.toDp())
                        .background(accent, RoundedCornerShape(50)),
                )
                Spacer(Modifier.height(metrics.accentBarGap.toDp()))
                Text(
                    text = data.text,
                    style = verseStyle,
                    color = textColor,
                    textAlign = TextAlign.Start,
                    maxLines = verseMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().height(verseHeight),
                )
                Spacer(Modifier.height(refGap))
                ReferenceBlock(data, style, referenceStyle, versionStyle, accent, TextAlign.Start)
            }

            CardLayout.FRAMED -> Box(
                modifier = Modifier.fillMaxSize().padding(metrics.frameInset.toDp()),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .border(
                            width = metrics.frameStroke.toDp(),
                            color = accent.copy(alpha = 0.55f),
                            shape = RoundedCornerShape((metrics.frameStroke * 4f).toDp()),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = (metrics.padX - metrics.frameInset).toDp(),
                            vertical = (metrics.padY - metrics.frameInset).toDp(),
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = data.text,
                        style = verseStyle,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = verseMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().height(verseHeight),
                    )
                    Spacer(Modifier.height(refGap))
                    ReferenceBlock(data, style, referenceStyle, versionStyle, accent, TextAlign.Center)
                }
            }

            CardLayout.QUOTE_MARKS -> Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = padX, vertical = padY),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = "\u201C",
                    style = quoteStyle,
                    color = accent.copy(alpha = 0.45f),
                )
                Spacer(Modifier.height(metrics.quoteGap.toDp()))
                Text(
                    text = data.text,
                    style = verseStyle,
                    color = textColor,
                    textAlign = TextAlign.Start,
                    maxLines = verseMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().height(verseHeight),
                )
                Spacer(Modifier.height(refGap))
                ReferenceBlock(data, style, referenceStyle, versionStyle, accent, TextAlign.Start)
            }
        }
    }
}

@Composable
private fun ReferenceBlock(
    data: VerseCardData,
    style: VerseCardStyle,
    referenceStyle: TextStyle,
    versionStyle: TextStyle,
    accent: Color,
    align: TextAlign,
) {
    Column(
        horizontalAlignment = if (align == TextAlign.Start) Alignment.Start else Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = data.reference,
            style = referenceStyle,
            color = accent,
            textAlign = align,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        if (style.showVersion) {
            Text(
                text = data.version,
                style = versionStyle,
                color = accent.copy(alpha = 0.82f),
                textAlign = align,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun rememberCardGrainBrush(): ShaderBrush {
    val tile: ImageBitmap = ImageBitmap.imageResource(R.drawable.paper_grain)
    return remember(tile) { ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated)) }
}

/** Procedural/manual texture overlays drawn INSIDE the recorded layer. */
private fun DrawScope.drawCardTexture(texture: CardTexture, theme: CardTheme, grain: ShaderBrush?) {
    val dark = theme.isDark
    when (texture) {
        CardTexture.NONE -> Unit

        CardTexture.PAPER_GRAIN -> if (grain != null) {
            if (dark) drawRect(brush = grain, alpha = 0.10f, blendMode = BlendMode.SrcOver)
            else drawRect(brush = grain, alpha = 0.22f, blendMode = BlendMode.Multiply)
        }

        CardTexture.LINEN -> {
            val ink = Color(theme.textColor)
            val spacing = size.width / 60f
            val stroke = (size.width * 0.0012f).coerceAtLeast(1f)
            var x = spacing
            while (x < size.width) {
                drawLine(ink, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke, alpha = 0.05f)
                x += spacing
            }
            var y = spacing
            while (y < size.height) {
                drawLine(ink, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, alpha = 0.04f)
                y += spacing
            }
        }

        CardTexture.SPECKLE -> {
            val ink = Color(theme.textColor)
            var seed = 0x2F6E2B1
            fun next(): Float {
                seed = seed * 1103515245 + 12345
                return ((seed shr 8) and 0xFFFF) / 65535f
            }
            repeat(220) {
                val fx = next()
                val fy = next()
                val fr = next()
                drawCircle(
                    color = ink,
                    radius = size.width * (0.0012f + fr * 0.0022f),
                    center = Offset(fx * size.width, fy * size.height),
                    alpha = if (dark) 0.03f + fr * 0.05f else 0.04f + fr * 0.09f,
                )
            }
        }

        CardTexture.VIGNETTE -> {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = if (dark) 0.35f else 0.16f)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = max(size.width, size.height) * 0.72f,
                ),
            )
        }
    }
}
