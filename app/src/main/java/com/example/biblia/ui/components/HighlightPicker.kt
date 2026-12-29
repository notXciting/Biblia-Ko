package com.example.biblia.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatColorReset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.biblia.R
import com.example.biblia.domain.model.HighlightColor
import com.example.biblia.ui.theme.icon
import com.example.biblia.ui.theme.nameRes

/**
 * The five highlighter colors plus the "remove highlight" button, shared by
 * the reader's verse panel and the Verse of the Day color sheet.
 */
@Composable
internal fun HighlightPickerRow(
    active: HighlightColor?,
    anyHighlighted: Boolean,
    onHighlight: (HighlightColor) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        HighlightColor.entries.forEach { color ->
            Swatch(color, selected = color == active, onClick = { onHighlight(color) })
        }
        AnimatedVisibility(visible = anyHighlighted, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline), CircleShape)
                    .clickable(onClick = onRemove),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FormatColorReset,
                    contentDescription = stringResource(R.string.verse_action_remove_highlight),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun Swatch(color: HighlightColor, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.12f else 1f, label = "swatch")
    // The colour's own symbol stays visible; selection adds the ring and size.
    val description = stringResource(color.nameRes)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color(color.argb))
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = description
                this.selected = selected
            },
    ) {
        Icon(
            imageVector = color.icon,
            contentDescription = null,
            tint = Color(0xFF3A3328),
            modifier = Modifier.size(18.dp),
        )
    }
}
