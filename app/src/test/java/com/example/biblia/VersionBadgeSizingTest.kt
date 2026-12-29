package com.example.biblia

import com.example.biblia.ui.components.badgeMinDp
import org.junit.Assert.assertEquals
import org.junit.Test

class VersionBadgeSizingTest {

    @Test
    fun badgeMinimumFollowsFontScaleLikeItsLabel() {
        assertEquals(56f, badgeMinDp(56f, 1f), 0.001f)
        assertEquals(40f, badgeMinDp(40f, 1f), 0.001f)
        // Phone display size 200%: the badge doubles with the text.
        assertEquals(112f, badgeMinDp(56f, 2f), 0.001f)
        assertEquals(80f, badgeMinDp(40f, 2f), 0.001f)
        // App UI size 130% would scale sp to 130% => 52 * 1.3 = 67.6 dp.
        assertEquals(67.6f, badgeMinDp(52f, 1.3f), 0.001f)
        assertEquals(33.8f, badgeMinDp(26f, 1.3f), 0.001f)
        // Combined phone 200% and app 130% (sp becomes 2.6x dp).
        assertEquals(145.6f, badgeMinDp(56f, 2.6f), 0.001f)
    }

    @Test
    fun smallFontScaleShrinksTheMinimumNoSmallerThanZero() {
        assertEquals(28f, badgeMinDp(56f, 0.5f), 0.001f)
        assertEquals(0f, badgeMinDp(0f, 2f), 0.001f)
    }
}
