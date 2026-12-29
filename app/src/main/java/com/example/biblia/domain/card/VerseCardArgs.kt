package com.example.biblia.domain.card

/** Route arguments of the verse card screen: one chapter and its selected verses. */
data class VerseCardArgs(val book: Int, val chapter: Int, val verses: List<Int>)

/**
 * Parses the route's raw strings ("43", "3", "16,17") into [VerseCardArgs];
 * null when anything is missing or out of range. Pure, unit-tested.
 */
fun parseVerseCardArgs(book: String?, chapter: String?, verses: String?): VerseCardArgs? {
    val b = book?.toIntOrNull() ?: return null
    val c = chapter?.toIntOrNull() ?: return null
    if (b !in 1..66 || c < 1) return null
    val list = verses.orEmpty()
        .split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..200 }
        .distinct()
        .sorted()
    if (list.isEmpty()) return null
    return VerseCardArgs(b, c, list)
}

/** Route path segment for a verse list: "16,17". */
fun verseCardVersesArg(verses: Collection<Int>): String =
    verses.distinct().sorted().joinToString(",")
