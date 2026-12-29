package com.example.biblia

import com.example.biblia.domain.model.HighlightColor
import com.example.biblia.ui.theme.nameRes
import org.junit.Assert.assertEquals
import org.junit.Test

class HighlightIconsTest {

    @Test
    fun everyHighlightColourHasItsOwnName() {
        val names = HighlightColor.entries.map { it.nameRes }
        assertEquals(HighlightColor.entries.size, names.toSet().size)
    }

    @Test
    fun oneColourOneString() {
        assertEquals(R.string.highlight_color_yellow, HighlightColor.YELLOW.nameRes)
        assertEquals(R.string.highlight_color_green, HighlightColor.GREEN.nameRes)
        assertEquals(R.string.highlight_color_blue, HighlightColor.BLUE.nameRes)
        assertEquals(R.string.highlight_color_pink, HighlightColor.PINK.nameRes)
        assertEquals(R.string.highlight_color_purple, HighlightColor.PURPLE.nameRes)
    }
}
