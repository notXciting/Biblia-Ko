package com.example.biblia

import com.example.biblia.data.catalog.BookCatalog
import com.example.biblia.domain.votd.VotdReferenceParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VotdReferencesTest {

    private fun asset(): File =
        listOf(
            File("src/main/assets/votd/verses.txt"),
            File("app/src/main/assets/votd/verses.txt"),
        ).first { it.exists() }

    @Test
    fun coversTheWholeYearWithoutDuplicates() {
        val refs = VotdReferenceParser.parse(asset().readLines())
        assertTrue("Need at least 366 references, found ${refs.size}", refs.size >= 366)
        assertEquals("Duplicate references in the rotation", refs.size, refs.toSet().size)
    }

    @Test
    fun everyReferenceIsInRange() {
        val refs = VotdReferenceParser.parse(asset().readLines())
        refs.forEach { ref ->
            assertTrue("Book out of range: $ref", ref.book in 1..66)
            assertTrue(
                "Chapter ${ref.chapter} out of range for book ${ref.book}",
                ref.chapter in 1..BookCatalog.standardChapterCount(ref.book),
            )
            assertTrue("Verse must be positive: $ref", ref.verse > 0)
        }
    }
}
