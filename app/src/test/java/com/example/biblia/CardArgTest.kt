package com.example.biblia

import com.example.biblia.domain.card.VerseCardArgs
import com.example.biblia.domain.card.parseVerseCardArgs
import com.example.biblia.domain.card.verseCardVersesArg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardArgTest {

    @Test
    fun parsesAValidRoute() {
        assertEquals(VerseCardArgs(43, 3, listOf(16)), parseVerseCardArgs("43", "3", "16"))
        assertEquals(VerseCardArgs(19, 23, listOf(1, 2, 6)), parseVerseCardArgs("19", "23", "6,1,2,1"))
    }

    @Test
    fun rejectsGarbage() {
        assertNull(parseVerseCardArgs(null, "3", "16"))
        assertNull(parseVerseCardArgs("43", null, "16"))
        assertNull(parseVerseCardArgs("0", "3", "16"))
        assertNull(parseVerseCardArgs("67", "3", "16"))
        assertNull(parseVerseCardArgs("43", "0", "16"))
        assertNull(parseVerseCardArgs("43", "x", "16"))
        assertNull(parseVerseCardArgs("43", "3", ""))
        assertNull(parseVerseCardArgs("43", "3", "a,b"))
        assertNull(parseVerseCardArgs("43", "3", "0"))
        assertNull(parseVerseCardArgs("43", "3", "201"))
    }

    @Test
    fun acceptsTheVerseRangeBoundaries() {
        assertEquals(VerseCardArgs(19, 119, listOf(1, 176)), parseVerseCardArgs("19", "119", "176,1"))
        assertEquals(VerseCardArgs(43, 3, listOf(200)), parseVerseCardArgs("43", "3", "200"))
    }

    @Test
    fun versesAreDistinctAndSorted() {
        val args = parseVerseCardArgs("43", "3", "17,16,16,1")!!
        assertEquals(listOf(1, 16, 17), args.verses)
        assertEquals("1,16,17", verseCardVersesArg(listOf(17, 1, 16, 16)))
    }
}
