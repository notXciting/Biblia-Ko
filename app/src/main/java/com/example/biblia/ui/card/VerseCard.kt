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
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTheme
import com.example.biblia.domain.card.VerseCardData
import com.example.biblia.domain.card.VerseCardStyle
import com.example.biblia.ui.theme.rememberReadingType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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
    val textBoxHeight: Float,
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

/** Pure geometry for [layout] at [widthPx] x [heightPx]; [showVersion] reserves the version line. */
internal fun cardMetrics(
    layout: CardLayout,
    widthPx: Float,
    heightPx: Float,
    showVersion: Boolean,
): CardMetrics {
    val referencePx = widthPx * 0.036f
    val versionPx = widthPx * 0.026f
    val referenceGap = heightPx * 0.045f
    val versionGap = versionPx * 0.35f
    val refBlock = referencePx * 1.45f + (if (showVersion) versionGap + versionPx * 1.45f else 0f)
    val short = min(widthPx, heightPx)
    val quotePx = short * 0.24f
    val quoteGap = heightPx * 0.015f
    val accentBarW = widthPx * 0.07f
    val accentBarH = (widthPx * 0.005f).coerceAtLeast(3f)
    val accentBarGap = heightPx * 0.03f
    val frameInset = widthPx * 0.042f
    val frameStroke = (widthPx * 0.0035f).coerceAtLeast(2f)

    var padX = widthPx * 0.11f
    var padY = heightPx * 0.11f
    var reserve = 0f
    when (layout) {
        CardLayout.CENTERED -> Unit
        CardLayout.TOP_LEFT -> {
            padX = widthPx * 0.09f
            padY = heightPx * 0.10f
            reserve = accentBarH + accentBarGap
        }
        CardLayout.FRAMED -> {
            padX = frameInset + widthPx * 0.085f
            padY = frameInset + heightPx * 0.085f
        }
        CardLayout.QUOTE_MARKS -> {
            padX = widthPx * 0.10f
            padY = heightPx * 0.09f
            reserve = quotePx * 0.88f + quoteGap
        }
    }
    val textBoxWidth = widthPx - 2f * padX
    val textBoxHeight = (heightPx - 2f * padY - refBlock - referenceGap - reserve)
        .coerceAtLeast(min(widthPx, heightPx) * 0.18f)
    return CardMetrics(
        width = widthPx,
        height = heightPx,
        padX = padX,
        padY = padY,
        frameInset = frameInset,
        frameStroke = frameStroke,
        textBoxWidth = textBoxWidth,
        textBoxHeight = textBoxHeight,
        referencePx = referencePx,
        versionPx = versionPx,
        referenceGap = referenceGap,
        quotePx = quotePx,
        quoteGap = quoteGap,
        accentBarW = accentBarW,
        accentBarH = accentBarH,
        accentBarGap = accentBarGap,
        minVersePx = widthPx * 0.032f,
        maxVersePx = widthPx * 0.086f,
    )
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
 * size and app UI size. The verse font is the largest that fits the padded
 * text area. When [layer] is given, the card records itself into it so
 * `layer.toImageBitmap()` captures the full-resolution card, not the preview.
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
    val metrics = remember(style.layout, widthPx, heightPx, style.showVersion) {
        cardMetrics(style.layout, widthPx, heightPx, style.showVersion)
    }
    val align = if (style.layout == CardLayout.TOP_LEFT || style.layout == CardLayout.QUOTE_MARKS) {
        TextAlign.Start
    } else {
        TextAlign.Center
    }
    val versePx = remember(data.text, metrics, reading, align, density) {
        fitVerseSize(measurer, data.text, reading.family, reading.lineHeight, align, density, metrics)
    }
    val verseStyle = with(density) {
        TextStyle(
            fontFamily = reading.family,
            fontWeight = FontWeight.Normal,
            fontSize = versePx.toSp(),
            lineHeight = (versePx * 1.30f * reading.lineHeight).toSp(),
            textAlign = align,
        )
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
            lineHeight = (metrics.quotePx * 0.88f).toSp(),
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
            referenceStyle = referenceStyle,
            versionStyle = versionStyle,
            quoteStyle = quoteStyle,
            density = density,
        )
    }
}

/** Largest verse font (in export pixels) whose layout fits the padded text box. */
internal fun fitVerseSize(
    measurer: TextMeasurer,
    text: String,
    family: FontFamily,
    lineHeightFactor: Float,
    align: TextAlign,
    density: Density,
    metrics: CardMetrics,
): Float {
    val constraints = Constraints(
        maxWidth = metrics.textBoxWidth.roundToInt().coerceAtLeast(1),
        maxHeight = metrics.textBoxHeight.roundToInt().coerceAtLeast(1),
    )
    val annotated = AnnotatedString(text)
    fun fits(px: Float): Boolean {
        val style = with(density) {
            TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Normal,
                fontSize = px.toSp(),
                lineHeight = (px * 1.30f * lineHeightFactor).toSp(),
                textAlign = align,
            )
        }
        val result = measurer.measure(text = annotated, style = style, constraints = constraints)
        return !result.hasVisualOverflow && result.size.height <= metrics.textBoxHeight
    }
    if (fits(metrics.maxVersePx)) return metrics.maxVersePx
    if (!fits(metrics.minVersePx)) return metrics.minVersePx
    var lo = metrics.minVersePx
    var hi = metrics.maxVersePx
    repeat(12) {
        val mid = (lo + hi) / 2f
        if (fits(mid)) lo = mid else hi = mid
    }
    return lo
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
    density: Density,
) {
    val theme = style.theme
    val textColor = Color(theme.textColor)
    val accent = Color(theme.accentColor)
    with(density) {
        val padX = metrics.padX.toDp()
        val padY = metrics.padY.toDp()
        val refGap = metrics.referenceGap.toDp()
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
                    modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.fillMaxWidth(),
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
