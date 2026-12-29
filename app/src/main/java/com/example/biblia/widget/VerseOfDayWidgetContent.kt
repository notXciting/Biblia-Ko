package com.example.biblia.widget

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.biblia.data.votd.VerseOfDayIntents
import com.example.biblia.domain.model.ThemeMode
import com.example.biblia.domain.reference.ReferenceFormatter
import com.example.biblia.domain.votd.WidgetTheme
import com.example.biblia.ui.theme.ThemePalettes

/**
 * One adaptive card for both the 2×2 and the 4×2 widget. The composition
 * reacts to the real footprint ([LocalSize]) and system font scale, and every
 * number it draws comes from [VerseOfDayWidgetSizing] so the layout matches
 * the fitted verse exactly:
 *
 * - **Editorial wide** (4×2, or any resize wider than 200dp): one meta row —
 *   accent dash + title on the left, reference pill on the right — then the
 *   verse beside a left accent rail. A large translucent closing quote sits in
 *   the bottom corner when there is room.
 * - **Compact centered** (2×2): centered accent dash, title, verse and pill.
 * - On short footprints or large font scales the header (and the quote with
 *   it) is dropped so the verse and reference always keep their room; the
 *   renderer never clips the reference or the version off the card.
 */
@Composable
fun VerseOfDayWidgetContent(data: VerseOfDayWidgetData) {
    val context = LocalContext.current
    val size = LocalSize.current
    val fontScale = context.resources.configuration.fontScale
    val spec = remember(size, fontScale) {
        VerseOfDayWidgetSizing.layoutSpec(size.width.value, size.height.value, fontScale)
    }
    val dark = remember(data.widgetTheme, data.settings.themeMode, size) {
        widgetIsDark(data, isSystemDark(context))
    }
    val accentColor = Color(data.settings.accent.tone(dark))
    val accent = ColorProvider(accentColor)
    val ring = ColorProvider(accentColor.copy(alpha = if (dark) 0.38f else 0.26f))
    val glow = ColorProvider(accentColor.copy(alpha = if (dark) 0.15f else 0.10f))
    val watermark = ColorProvider(accentColor.copy(alpha = if (dark) 0.22f else 0.16f))
    val cardBackground = if (data.widgetTheme == WidgetTheme.TRANSPARENT) {
        ColorProvider(Color(0xB3000000))
    } else {
        GlanceTheme.colors.widgetBackground
    }
    val cornerDp = VerseOfDayWidgetSizing.rootCornerRadiusDp(spec.wide)
    val ringDp = VerseOfDayWidgetSizing.RING_DP
    val glowDp = if (spec.wide) 132f else 78f
    val click = actionStartActivity(VerseOfDayIntents.openIntent(context))

    // Outer box paints the 1dp accent ring; the padded inner box is the card.
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ring)
            .cornerRadius(cornerDp.dp)
            .padding(ringDp.dp),
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(cardBackground)
                .cornerRadius((cornerDp - ringDp).dp)
                .clickable(click),
        ) {
            // Soft accent glow in the top-end corner, clipped by the card's corner radius.
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.TopEnd,
            ) {
                Spacer(
                    GlanceModifier
                        .size(glowDp.dp)
                        .background(glow)
                        .cornerRadius((glowDp / 2f).dp),
                )
            }
            if (spec.watermark) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Text(
                        text = "\u201D",
                        style = TextStyle(
                            color = watermark,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.padding(end = 12.dp),
                    )
                }
            }
            if (spec.wide) {
                WideContent(data, spec, size, fontScale, accent)
            } else {
                SmallContent(data, spec, size, fontScale, accent)
            }
        }
    }
}

/**
 * 4×2 (and wide resizes): the title and the reference pill share the top meta
 * row, so only one row of chrome is paid above the verse. The accent rail runs
 * beside the verse in the remaining height.
 */
@Composable
private fun WideContent(
    data: VerseOfDayWidgetData,
    spec: WidgetLayoutSpec,
    size: DpSize,
    fontScale: Float,
    accent: ColorProvider,
) {
    val verse = data.verse
    val verseWidth = VerseOfDayWidgetSizing.verseWidthDp(size.width.value, spec)
    val verseHeight = VerseOfDayWidgetSizing.verseHeightDp(size.height.value, fontScale, spec)
    val fitted = remember(verse?.text, size, fontScale, spec) {
        verse?.let {
            VerseOfDayWidgetSizing.fit(
                text = it.text,
                widthDp = verseWidth,
                heightDp = verseHeight,
                fontScale = fontScale,
                wide = true,
            )
        }
    }
    val titleWidth = VerseOfDayWidgetSizing.titleWidthDp(data.title.uppercase(), true, fontScale)
    val pillWidth = VerseOfDayWidgetSizing.referenceWidthDp(size.width.value, spec, titleWidth)
    val padX = VerseOfDayWidgetSizing.contentPaddingDp(wide = true)
    val padY = VerseOfDayWidgetSizing.verticalPaddingDp(wide = true, heightDp = size.height.value)
    val railHeightDp = (verseHeight - 2f).coerceAtLeast(8f)

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = padX.dp, vertical = padY.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (spec.header) {
                WidgetHeader(
                    title = data.title,
                    centered = false,
                    titleSp = VerseOfDayWidgetSizing.titleSizeSp(wide = true),
                    dashWidthDp = VerseOfDayWidgetSizing.dashWidthDp(wide = true),
                    accent = accent,
                )
                Spacer(GlanceModifier.width(VerseOfDayWidgetSizing.TITLE_GAP_DP.dp))
                Spacer(GlanceModifier.defaultWeight())
            }
            if (verse != null) {
                ReferencePill(
                    fullReference = verse.reference,
                    shortReference = verse.shortReference,
                    version = verse.versionShortName,
                    maxSizeSp = VerseOfDayWidgetSizing.referenceSizeSp(wide = true),
                    availableWidthDp = pillWidth,
                )
            }
        }
        Spacer(
            GlanceModifier.height(
                (if (spec.header) {
                    VerseOfDayWidgetSizing.HEADER_GAP_DP
                } else {
                    VerseOfDayWidgetSizing.FOOTER_GAP_DP
                }).dp,
            ),
        )
        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (spec.rail) {
                Spacer(
                    GlanceModifier
                        .width(VerseOfDayWidgetSizing.RAIL_WIDTH_DP.dp)
                        .height(railHeightDp.dp)
                        .background(accent)
                        .cornerRadius(2.dp),
                )
                Spacer(GlanceModifier.width(VerseOfDayWidgetSizing.RAIL_GAP_DP.dp))
            }
            Box(
                modifier = GlanceModifier.defaultWeight(),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (verse == null) {
                    Text(
                        text = data.unavailable,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Serif,
                            textAlign = TextAlign.Start,
                        ),
                        maxLines = 3,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                } else if (fitted != null) {
                    Text(
                        text = fitted.text,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = fitted.sizeSp.sp,
                            fontFamily = FontFamily.Serif,
                            textAlign = TextAlign.Start,
                        ),
                        maxLines = fitted.maxLines,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** 2×2: centered accent dash, title, verse and reference pill. */
@Composable
private fun SmallContent(
    data: VerseOfDayWidgetData,
    spec: WidgetLayoutSpec,
    size: DpSize,
    fontScale: Float,
    accent: ColorProvider,
) {
    val verse = data.verse
    val fitted = remember(verse?.text, size, fontScale, spec) {
        verse?.let {
            VerseOfDayWidgetSizing.fit(
                text = it.text,
                widthDp = VerseOfDayWidgetSizing.innerWidthDp(size.width.value, spec),
                heightDp = VerseOfDayWidgetSizing.verseHeightDp(
                    heightDp = size.height.value,
                    fontScale = fontScale,
                    spec = spec,
                ),
                fontScale = fontScale,
                wide = false,
            )
        }
    }
    val padX = VerseOfDayWidgetSizing.contentPaddingDp(wide = false)
    val padY = VerseOfDayWidgetSizing.verticalPaddingDp(wide = false, heightDp = size.height.value)
    val pillWidth = VerseOfDayWidgetSizing.referenceWidthDp(size.width.value, spec)

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = padX.dp, vertical = padY.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (spec.header) {
            WidgetHeader(
                title = data.title,
                centered = true,
                titleSp = VerseOfDayWidgetSizing.titleSizeSp(wide = false),
                dashWidthDp = VerseOfDayWidgetSizing.dashWidthDp(wide = false),
                accent = accent,
            )
            Spacer(GlanceModifier.height(VerseOfDayWidgetSizing.HEADER_GAP_DP.dp))
        }
        Box(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentAlignment = Alignment.Center,
        ) {
            if (verse == null) {
                Text(
                    text = data.unavailable,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 3,
                    modifier = GlanceModifier.fillMaxWidth(),
                )
            } else if (fitted != null) {
                Text(
                    text = fitted.text,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = fitted.sizeSp.sp,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = fitted.maxLines,
                    modifier = GlanceModifier.fillMaxWidth(),
                )
            }
        }
        if (verse != null) {
            Spacer(GlanceModifier.height(VerseOfDayWidgetSizing.FOOTER_GAP_DP.dp))
            ReferencePill(
                fullReference = verse.reference,
                shortReference = verse.shortReference,
                version = verse.versionShortName,
                maxSizeSp = VerseOfDayWidgetSizing.referenceSizeSp(wide = false),
                availableWidthDp = pillWidth,
                compact = true,
            )
        }
    }
}

/** A short accent dash above the bold title. */
@Composable
private fun WidgetHeader(
    title: String,
    centered: Boolean,
    titleSp: Float,
    dashWidthDp: Float,
    accent: ColorProvider,
) {
    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Spacer(
            GlanceModifier
                .width(dashWidthDp.dp)
                .height(VerseOfDayWidgetSizing.DASH_HEIGHT_DP.dp)
                .background(accent)
                .cornerRadius(2.dp),
        )
        Spacer(GlanceModifier.height(VerseOfDayWidgetSizing.DASH_GAP_DP.dp))
        Text(
            text = title.uppercase(),
            style = TextStyle(
                color = accent,
                fontSize = titleSp.sp,
                fontWeight = FontWeight.Bold,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ReferencePill(
    fullReference: String,
    shortReference: String,
    version: String,
    maxSizeSp: Float,
    availableWidthDp: Float,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val presentation = remember(
        fullReference,
        shortReference,
        version,
        maxSizeSp,
        availableWidthDp,
        context,
    ) {
        chooseReference(
            context,
            ReferenceFormatter.withVersion(fullReference, version),
            ReferenceFormatter.withVersion(shortReference, version),
            maxSizeSp,
            availableWidthDp,
        )
    }
    Box(
        modifier = GlanceModifier
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(50.dp)
            .padding(
                horizontal = VerseOfDayWidgetSizing.pillHorizontalPaddingDp(compact).dp,
                vertical = VerseOfDayWidgetSizing.PILL_VERTICAL_PADDING_DP.dp,
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!compact) {
                Spacer(
                    GlanceModifier
                        .size(VerseOfDayWidgetSizing.PILL_DOT_DP.dp)
                        .background(GlanceTheme.colors.primary)
                        .cornerRadius(50.dp),
                )
                Spacer(GlanceModifier.width(VerseOfDayWidgetSizing.PILL_DOT_GAP_DP.dp))
            }
            Text(
                text = presentation.text,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = presentation.sizeSp.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }
}

/** Whether the widget is on a dark card (drives the accent tone and overlays). */
private fun widgetIsDark(data: VerseOfDayWidgetData, systemDark: Boolean): Boolean =
    when (data.widgetTheme) {
        WidgetTheme.DARK, WidgetTheme.TRANSPARENT -> true
        WidgetTheme.FOLLOW_APP -> if (data.settings.themeMode == ThemeMode.SYSTEM) {
            systemDark
        } else {
            ThemePalettes.of(data.settings.themeMode, systemDark).dark
        }
    }

private data class ReferencePresentation(val text: String, val sizeSp: Float)

private fun chooseReference(
    context: Context,
    full: String,
    short: String,
    maxSizeSp: Float,
    availableWidthDp: Float,
): ReferencePresentation {
    if (fits(context, full, maxSizeSp, availableWidthDp)) {
        return ReferencePresentation(full, maxSizeSp)
    }
    if (fits(context, short, maxSizeSp, availableWidthDp)) {
        return ReferencePresentation(short, maxSizeSp)
    }
    val smaller = (maxSizeSp - 1f).coerceAtLeast(9f)
    if (fits(context, short, smaller, availableWidthDp)) {
        return ReferencePresentation(short, smaller)
    }
    // On a narrow footprint the version cannot fit beside the reference: drop
    // the version rather than cutting it mid-name, keeping the verse reference
    // whole.
    val shortNoVersion = short.substringBefore(" \u00B7 ")
    if (shortNoVersion != short) {
        if (fits(context, shortNoVersion, maxSizeSp, availableWidthDp)) {
            return ReferencePresentation(shortNoVersion, maxSizeSp)
        }
        if (fits(context, shortNoVersion, smaller, availableWidthDp)) {
            return ReferencePresentation(shortNoVersion, smaller)
        }
    }
    return ReferencePresentation(
        text = ellipsize(context, shortNoVersion, smaller, availableWidthDp),
        sizeSp = smaller,
    )
}

private fun fits(
    context: Context,
    text: String,
    sizeSp: Float,
    availableWidthDp: Float,
): Boolean {
    if (availableWidthDp <= 0f) return false
    val metrics = context.resources.displayMetrics
    val paint = referencePaint(context, sizeSp)
    return paint.measureText(text) <= availableWidthDp * metrics.density
}

private fun ellipsize(
    context: Context,
    text: String,
    sizeSp: Float,
    availableWidthDp: Float,
): String {
    val paint = referencePaint(context, sizeSp)
    val maxWidthPx = availableWidthDp * context.resources.displayMetrics.density
    val count = paint.breakText(text, true, maxWidthPx, null)
    if (count >= text.length) return text
    val body = text.take((count - 1).coerceAtLeast(0)).trimEnd()
    return "$body\u2026"
}

private fun referencePaint(context: Context, sizeSp: Float): Paint {
    val metrics = context.resources.displayMetrics
    return Paint().apply {
        isAntiAlias = true
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, metrics)
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
}
