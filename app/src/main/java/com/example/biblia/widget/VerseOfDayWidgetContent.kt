package com.example.biblia.widget

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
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
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.biblia.data.votd.VerseOfDayIntents
import com.example.biblia.domain.reference.ReferenceFormatter
import com.example.biblia.domain.votd.WidgetTheme

private const val OUTER_PADDING_DP = 12f
private const val PILL_HORIZONTAL_PADDING_DP = 10f
private const val SMALL_REFERENCE_SP = 11f
private const val WIDE_REFERENCE_SP = 12f

@Composable
fun VerseOfDayWidgetContent(data: VerseOfDayWidgetData) {
    val context = LocalContext.current
    val size = LocalSize.current
    val wide = VerseOfDayWidgetSizing.isWide(size.width.value, size.height.value)
    val background = if (data.widgetTheme == WidgetTheme.TRANSPARENT) {
        ColorProvider(Color(0xB3000000))
    } else {
        GlanceTheme.colors.widgetBackground
    }
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(background)
            .cornerRadius(if (wide) 26.dp else 22.dp)
            .clickable(actionStartActivity(VerseOfDayIntents.openIntent(context))),
    ) {
        if (wide) WideContent(data) else SmallContent(data)
    }
}

/** 4×2: anchored header, a full-width centered verse and a bottom reference pill. */
@Composable
private fun WideContent(data: VerseOfDayWidgetData) {
    val context = LocalContext.current
    val size = LocalSize.current
    val fontScale = context.resources.configuration.fontScale
    val verse = data.verse
    val fitted = remember(verse?.text, size, fontScale, true) {
        val availableWidth = (size.width.value - OUTER_PADDING_DP * 2).coerceAtLeast(1f)
        val reserved = OUTER_PADDING_DP * 2 +
            headerHeightDp(fontScale) +
            footerHeightDp(fontScale, wide = true)
        val availableHeight = (size.height.value - reserved).coerceAtLeast(1f)
        verse?.let {
            VerseOfDayWidgetSizing.fit(it.text, availableWidth, availableHeight, fontScale, wide = true)
        }
    }

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(OUTER_PADDING_DP.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        WidgetHeader(data.title, centered = false)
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
        Spacer(GlanceModifier.height(6.dp))
        if (verse != null) {
            ReferencePill(
                fullReference = verse.reference,
                shortReference = verse.shortReference,
                version = verse.versionShortName,
                maxSizeSp = WIDE_REFERENCE_SP,
                availableWidthDp = (size.width.value - OUTER_PADDING_DP * 2 - PILL_HORIZONTAL_PADDING_DP * 2)
                    .coerceAtLeast(1f),
            )
        }
    }
}

/** 2×2: the same anchored header and footer; the full name is preferred. */
@Composable
private fun SmallContent(data: VerseOfDayWidgetData) {
    val context = LocalContext.current
    val size = LocalSize.current
    val fontScale = context.resources.configuration.fontScale
    val verse = data.verse
    val fitted = remember(verse?.text, size, fontScale, false) {
        val availableWidth = (size.width.value - OUTER_PADDING_DP * 2).coerceAtLeast(1f)
        val reserved = OUTER_PADDING_DP * 2 +
            headerHeightDp(fontScale) +
            footerHeightDp(fontScale, wide = false)
        val availableHeight = (size.height.value - reserved).coerceAtLeast(1f)
        verse?.let {
            VerseOfDayWidgetSizing.fit(it.text, availableWidth, availableHeight, fontScale, wide = false)
        }
    }

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(OUTER_PADDING_DP.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WidgetHeader(data.title, centered = true)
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
        Spacer(GlanceModifier.height(6.dp))
        if (verse != null) {
            ReferencePill(
                fullReference = verse.reference,
                shortReference = verse.shortReference,
                version = verse.versionShortName,
                maxSizeSp = SMALL_REFERENCE_SP,
                availableWidthDp = (size.width.value - OUTER_PADDING_DP * 2 - PILL_HORIZONTAL_PADDING_DP * 2)
                    .coerceAtLeast(1f),
            )
        }
    }
}

/** The accent line and title are identical in both widget sizes. */
@Composable
private fun WidgetHeader(title: String, centered: Boolean) {
    Column(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Spacer(
            GlanceModifier
                .width(20.dp)
                .height(2.dp)
                .background(GlanceTheme.colors.primary)
                .cornerRadius(1.dp),
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = title.uppercase(),
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 10.sp,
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
            .padding(horizontal = PILL_HORIZONTAL_PADDING_DP.dp, vertical = 4.dp),
    ) {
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
    return ReferencePresentation(
        text = ellipsize(context, short, smaller, availableWidthDp),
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
    return "$body…"
}

private fun referencePaint(context: Context, sizeSp: Float): Paint {
    val metrics = context.resources.displayMetrics
    return Paint().apply {
        isAntiAlias = true
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, metrics)
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
}

private fun headerHeightDp(fontScale: Float): Float =
    2f + 4f + 10f * fontScale * 1.25f + 6f

private fun footerHeightDp(fontScale: Float, wide: Boolean): Float {
    val referenceSp = if (wide) WIDE_REFERENCE_SP else SMALL_REFERENCE_SP
    return 6f + referenceSp * fontScale * 1.25f + 8f
}
