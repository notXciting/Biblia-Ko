package com.example.biblia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The badge's minimum size in dp for a size given in sp: 1sp of box is
 * fontScale dp, the same way sp text becomes dp at that font scale. So the
 * box grows exactly like its label ("MBB12" widens the badge instead of
 * wrapping when the phone or app font is large).
 */
internal fun badgeMinDp(sp: Float, fontScale: Float): Float = sp * fontScale

/**
 * A version abbreviation badge ("MBB12") that never wraps: its minimum size
 * follows the label at any font scale ([minWidthSp]/[minHeightSp] are sp, so
 * the proportions match the default 56x40 dp badge at fontScale 1) and it
 * still widens if a short name is longer than that minimum.
 */
@Composable
fun VersionBadge(
    shortName: String,
    textStyle: TextStyle,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    minWidthSp: Float = 56f,
    minHeightSp: Float = 40f,
    cornerRadius: Dp = 10.dp,
) {
    val fontScale = LocalDensity.current.fontScale
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(
                minWidth = badgeMinDp(minWidthSp, fontScale).dp,
                minHeight = badgeMinDp(minHeightSp, fontScale).dp,
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = shortName,
            style = textStyle,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}
