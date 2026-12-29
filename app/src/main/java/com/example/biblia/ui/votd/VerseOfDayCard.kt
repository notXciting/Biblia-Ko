package com.example.biblia.ui.votd

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.biblia.R
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.HighlightColor
import com.example.biblia.domain.reference.ReferenceFormatter
import com.example.biblia.domain.votd.VerseOfDay
import com.example.biblia.ui.theme.LocalReadingType
import com.example.biblia.ui.theme.icon
import com.example.biblia.ui.theme.nameRes
import kotlinx.coroutines.launch

/**
 * The verse card. The reader and this page share one highlight record: the
 * border, color dot and heart all show the current [highlightColor].
 */
@Composable
internal fun VerseOfDayCard(
    verse: VerseOfDay,
    settings: AppSettings,
    highlightColor: HighlightColor?,
    onToggleSaved: () -> Unit,
    onPickColor: () -> Unit,
) {
    val reading = LocalReadingType.current
    val fontSize = settings.fontSizeSp + 4f
    val lineHeight = fontSize * settings.lineSpacing.multiplier * reading.lineHeight
    val saved = highlightColor != null
    val accent = highlightColor?.let { Color(it.argb) }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = accent?.let { BorderStroke(2.dp, it) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 22.dp, top = 22.dp, end = 10.dp, bottom = 10.dp)) {
            Text(
                text = verse.text,
                style = TextStyle(
                    fontFamily = reading.family,
                    fontSize = fontSize.sp,
                    lineHeight = lineHeight.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 12.dp),
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ReferenceFormatter.withVersion(verse.reference, verse.versionShortName),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                HighlightDot(highlightColor, onPickColor)
                HeartButton(saved, accent, onToggleSaved)
            }
        }
    }
}

/** 24dp visible color dot in a 48dp touch target. */
@Composable
private fun HighlightDot(color: HighlightColor?, onClick: () -> Unit) {
    val title = stringResource(R.string.votd_highlight_color_title)
    val description = if (color != null) title + ", " + stringResource(color.nameRes) else title
    val fill = color?.let { Color(it.argb) }
        ?: Color(HighlightColor.YELLOW.argb).copy(alpha = 0.25f)
    val ring = if (color != null) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.outline
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(fill)
                .border(1.5.dp, ring, CircleShape),
        ) {
            if (color != null) {
                Icon(
                    imageVector = color.icon,
                    contentDescription = null,
                    tint = Color(0xFF3A3328),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun HeartButton(saved: Boolean, accent: Color?, onToggle: () -> Unit) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    IconButton(
        onClick = {
            scope.launch {
                scale.animateTo(1.25f, tween(90))
                scale.animateTo(1f, tween(90))
            }
            onToggle()
        },
    ) {
        Icon(
            imageVector = if (saved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(if (saved) R.string.cd_votd_remove else R.string.cd_votd_save),
            tint = accent ?: MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
        )
    }
}
