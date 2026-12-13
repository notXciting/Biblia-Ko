package com.example.biblia

import com.example.biblia.domain.votd.VerseOfDay
import org.junit.Assert.assertEquals
import org.junit.Test

class VerseOfDayTest {

    @Test
    fun shareTextPutsTheReferenceOnItsOwnLine() {
        val verse = VerseOfDay(
            book = 46,
            chapter = 16,
            verse = 14,
            spanEnd = 14,
            text = "Do everything in love.",
            reference = "1 Corinto 16:14",
            shortReference = "1 Cor 16:14",
            versionId = "mbb12",
            versionShortName = "MBB12",
            uiLocaleTag = "fil",
        )
        assertEquals("“Do everything in love.”\n1 Corinto 16:14 · MBB12", verse.shareText())
    }
}
