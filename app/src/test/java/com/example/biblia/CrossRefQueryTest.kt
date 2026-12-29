package com.example.biblia

import com.example.biblia.domain.crossref.CrossRefCursor
import com.example.biblia.domain.crossref.CrossRefFilter
import com.example.biblia.domain.crossref.CrossRefQuery
import com.example.biblia.domain.crossref.CrossRefSort
import com.example.biblia.domain.crossref.TestamentFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossRefQueryTest {

    @Test
    fun unfilteredTopVotesStartsAtTheBestVoted() {
        val (sql, args) = CrossRefQuery.pageSql(CrossRefFilter(), CrossRefSort.TOP_VOTES, after = null, limit = 100)
        assertEquals("SELECT * FROM cross_refs ORDER BY votes DESC, id ASC LIMIT ?", sql)
        assertEquals(listOf<Any>(100), args)
    }

    @Test
    fun canonOrdersBySourceVerse() {
        val (sql, args) = CrossRefQuery.pageSql(CrossRefFilter(), CrossRefSort.CANON, after = null, limit = 50)
        assertTrue(sql.endsWith("ORDER BY sourceKey ASC, id ASC LIMIT ?"))
        assertEquals(listOf<Any>(50), args)
    }

    @Test
    fun testamentAndBookAreSourceKeyRanges() {
        val (otSql, otArgs) = CrossRefQuery.pageSql(
            CrossRefFilter(testament = TestamentFilter.OLD, sourceBook = 2),
            CrossRefSort.TOP_VOTES, after = null, limit = 10,
        )
        assertTrue(otSql.contains("sourceKey >= ? AND sourceKey < ?"))
        assertTrue(otSql.contains("sourceKey >= ? AND sourceKey < ?", ignoreCase = true))
        assertEquals(
            listOf<Any>(1_000_000, 40_000_000, 2_000_000, 3_000_000, 10),
            otArgs,
        )

        val (ntSql, ntArgs) = CrossRefQuery.pageSql(
            CrossRefFilter(testament = TestamentFilter.NEW),
            CrossRefSort.TOP_VOTES, after = null, limit = 10,
        )
        assertTrue(ntSql.contains("WHERE sourceKey >= ? AND sourceKey < ? ORDER BY"))
        assertEquals(listOf<Any>(40_000_000, 67_000_000, 10), ntArgs)
    }

    @Test
    fun votesAndFromVerseAreEqualityFilters() {
        val key = 43_003_016
        val (sql, args) = CrossRefQuery.pageSql(
            CrossRefFilter(minVotes = 50, sourceKey = key),
            CrossRefSort.TOP_VOTES, after = null, limit = 100,
        )
        assertTrue(sql.contains("sourceKey = ? AND votes >= ? ORDER BY"))
        assertEquals(listOf<Any>(key, 50, 100), args)
    }

    @Test
    fun topVotesCursorBreaksTiesOnIdOnly() {
        val after = CrossRefCursor(votes = 42, sourceKey = 1_001_001, id = 7)
        val (sql, args) = CrossRefQuery.pageSql(CrossRefFilter(), CrossRefSort.TOP_VOTES, after, limit = 100)
        assertTrue(sql.contains("WHERE (votes < ? OR (votes = ? AND id > ?)) ORDER BY votes DESC, id ASC"))
        assertFalse(sql.contains("sourceKey"))
        assertEquals(listOf<Any>(42, 42, 7L, 100), args)
    }

    @Test
    fun canonCursorBreaksTiesOnIdOnly() {
        val after = CrossRefCursor(votes = 42, sourceKey = 1_001_001, id = 7)
        val (sql, args) = CrossRefQuery.pageSql(CrossRefFilter(), CrossRefSort.CANON, after, limit = 100)
        assertTrue(sql.contains("WHERE (sourceKey > ? OR (sourceKey = ? AND id > ?)) ORDER BY sourceKey ASC, id ASC"))
        assertFalse(sql.contains("votes <"))
        assertEquals(listOf<Any>(1_001_001, 1_001_001, 7L, 100), args)
    }

    @Test
    fun filtersAndCursorCombineInOneWhere() {
        val after = CrossRefCursor(votes = 20, sourceKey = 43_003_016, id = 99)
        val (sql, args) = CrossRefQuery.pageSql(
            CrossRefFilter(testament = TestamentFilter.NEW, sourceBook = 43, minVotes = 10, sourceKey = 43_003_016),
            CrossRefSort.TOP_VOTES, after, limit = 100,
        )
        assertEquals(
            "SELECT * FROM cross_refs WHERE sourceKey >= ? AND sourceKey < ? AND sourceKey >= ? AND sourceKey < ? " +
                "AND sourceKey = ? AND votes >= ? AND (votes < ? OR (votes = ? AND id > ?)) " +
                "ORDER BY votes DESC, id ASC LIMIT ?",
            sql,
        )
        assertEquals(
            listOf<Any>(40_000_000, 67_000_000, 43_000_000, 44_000_000, 43_003_016, 10, 20, 20, 99L, 100),
            args,
        )
    }
}
