package com.example.biblia

import com.example.biblia.domain.votd.VotdReference
import com.example.biblia.domain.votd.VotdReferenceParser
import org.junit.Assert.assertEquals
import org.junit.Test

class VotdReferenceParserTest {

    @Test
    fun parsesValidLinesAndSkipsNoise() {
        val refs = VotdReferenceParser.parse(
            listOf(
                "# a comment",
                "",
                "43 3 16",
                "  1  1  1   # inline note",
                "too few",
                "1 2 3 4",
                "0 1 1",
                "67 1 1",
                "1 0 1",
                "1 1 0",
                "not 1 1",
            ),
        )
        assertEquals(
            listOf(VotdReference(43, 3, 16), VotdReference(1, 1, 1)),
            refs,
        )
    }

    @Test
    fun emptyInputGivesEmptyRotation() {
        assertEquals(emptyList<VotdReference>(), VotdReferenceParser.parse(emptyList()))
    }
}
