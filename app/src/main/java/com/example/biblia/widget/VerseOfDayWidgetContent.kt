package com.example.biblia.widget

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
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
import com.example.biblia.domain.votd.WidgetTheme

@Composable
fun VerseOfDayWidgetContent(data: VerseOfDayWidgetData, wide: Boolean) {
    val context = LocalContext.current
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

/** 4×2: a large quotation mark and a centered, readable verse block. */
@Composable
private fun WideContent(data: VerseOfDayWidgetData) {
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "“",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 32.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Spacer(GlanceModifier.width(10.dp))
        Column(
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = data.title.uppercase(),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(4.dp))
            val verse = data.verse
            if (verse == null) {
                Text(
                    text = data.unavailable,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Serif,
                    ),
                    maxLines = 3,
                )
            } else {
                Text(
                    text = verse.text,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 18.sp,
                        fontFamily = FontFamily.Serif,
                    ),
                    maxLines = 3,
                )
                Spacer(GlanceModifier.height(6.dp))
                ReferencePill(
                    fullReference = verse.reference,
                    shortReference = verse.shortReference,
                    version = verse.versionShortName,
                    size = 11.sp,
                    reservedWidthDp = 78,
                )
            }
        }
    }
}

/** 2×2: compact, centered label + verse + reference pill. */
@Composable
private fun SmallContent(data: VerseOfDayWidgetData) {
    Box(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(
                GlanceModifier
                    .width(20.dp)
                    .height(2.dp)
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(1.dp),
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = data.title.uppercase(),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(3.dp))
            val verse = data.verse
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
                )
            } else {
                Text(
                    text = verse.text,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Serif,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 3,
                )
                Spacer(GlanceModifier.height(6.dp))
                ReferencePill(
                    fullReference = verse.reference,
                    shortReference = verse.shortReference,
                    version = verse.versionShortName,
                    size = 10.sp,
                    reservedWidthDp = 36,
                )
            }
        }
    }
}

/**
 * Uses the full book name unless it would not fit the available width; then
 * falls back to the short form. The widget size comes from [LocalSize].
 */
@Composable
private fun ReferencePill(
    fullReference: String,
    shortReference: String,
    version: String,
    size: TextUnit,
    reservedWidthDp: Int,
) {
    val context = LocalContext.current
    val available = LocalSize.current.width - reservedWidthDp.dp
    val text = remember(fullReference, shortReference, version, size, available, context) {
        val full = "$fullReference · $version"
        if (fits(context, full, size, available)) full else "$shortReference · $version"
    }
    Box(
        modifier = GlanceModifier
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(50.dp)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = size,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

private fun fits(context: Context, text: String, size: TextUnit, available: Dp): Boolean {
    if (available.value <= 0f) return false
    val metrics = context.resources.displayMetrics
    val paint = Paint().apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size.value, metrics)
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    // One dp of slack: prefer the full book name when it is borderline.
    return paint.measureText(text) <= available.value * metrics.density + metrics.density
}
