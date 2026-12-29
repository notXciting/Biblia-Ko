package com.example.biblia.domain.crossref

/** How the references browser orders its rows. */
enum class CrossRefSort { TOP_VOTES, CANON }

/** Which testament the source verse belongs to; ALL = every book. */
enum class TestamentFilter { ALL, OLD, NEW }

/**
 * What the references browser shows: the source-verse universe narrowed by
 * testament, source book, votes and (from the verse panel) one exact verse.
 */
data class CrossRefFilter(
    val testament: TestamentFilter = TestamentFilter.ALL,
    val sourceBook: Int? = null,
    val minVotes: Int = 0,
    val sourceKey: Int? = null,
)

/**
 * Where the last loaded page ended. Paging is keyset-based (never OFFSET):
 * the sort order plus [id] is a total order, so a page boundary never repeats
 * or skips a row, and a deep page costs the same as the first.
 */
data class CrossRefCursor(val votes: Int, val sourceKey: Int, val id: Long)

/**
 * SQL for one page of the references browser, over the `cross_refs` table
 * (`id, sourceKey, toBook, toChapter, toVerse, toEndChapter, toEndVerse, votes`).
 * The source verse key packs book/chapter/verse ([CrossRefParser.key]), so
 * testament and source-book filters are plain integer ranges on `sourceKey`.
 * Pure Kotlin, unit-tested.
 */
object CrossRefQuery {

    /** Book b starts at b * 1_000_000; a book's keys are [start, next book's start). */
    const val BOOK_STRIDE = 1_000_000

    private const val OT_FROM = 1 * BOOK_STRIDE
    private const val OT_TO = 40 * BOOK_STRIDE
    private const val NT_FROM = 40 * BOOK_STRIDE
    private const val NT_TO = 67 * BOOK_STRIDE

    private const val ORDER_TOP_VOTES = "votes DESC, id ASC"
    private const val ORDER_CANON = "sourceKey ASC, id ASC"

    /** "SELECT * FROM cross_refs ... ORDER BY ... LIMIT ?" and its bind arguments. */
    fun pageSql(filter: CrossRefFilter, sort: CrossRefSort, after: CrossRefCursor?, limit: Int): Pair<String, List<Any>> {
        val conditions = ArrayList<String>()
        val args = ArrayList<Any>()

        when (filter.testament) {
            TestamentFilter.ALL -> Unit
            TestamentFilter.OLD -> {
                conditions += "sourceKey >= ? AND sourceKey < ?"
                args += OT_FROM
                args += OT_TO
            }
            TestamentFilter.NEW -> {
                conditions += "sourceKey >= ? AND sourceKey < ?"
                args += NT_FROM
                args += NT_TO
            }
        }
        filter.sourceBook?.let { book ->
            conditions += "sourceKey >= ? AND sourceKey < ?"
            args += book * BOOK_STRIDE
            args += (book + 1) * BOOK_STRIDE
        }
        filter.sourceKey?.let { key ->
            conditions += "sourceKey = ?"
            args += key
        }
        if (filter.minVotes > 0) {
            conditions += "votes >= ?"
            args += filter.minVotes
        }
        if (after != null) {
            when (sort) {
                CrossRefSort.TOP_VOTES -> {
                    conditions += "(votes < ? OR (votes = ? AND id > ?))"
                    args += after.votes
                    args += after.votes
                    args += after.id
                }
                CrossRefSort.CANON -> {
                    conditions += "(sourceKey > ? OR (sourceKey = ? AND id > ?))"
                    args += after.sourceKey
                    args += after.sourceKey
                    args += after.id
                }
            }
        }

        val where = if (conditions.isEmpty()) "" else " WHERE " + conditions.joinToString(" AND ")
        val order = when (sort) {
            CrossRefSort.TOP_VOTES -> ORDER_TOP_VOTES
            CrossRefSort.CANON -> ORDER_CANON
        }
        args += limit
        return "SELECT * FROM cross_refs$where ORDER BY $order LIMIT ?" to args
    }
}
