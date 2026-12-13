package com.example.biblia.domain.votd

/**
 * Parses the Verse of the Day asset: one `book chapter verse` line per entry.
 * Blank lines and text after `#` are ignored. Malformed or out-of-range lines
 * are skipped rather than failing the whole rotation.
 */
object VotdReferenceParser {

    fun parse(lines: List<String>): List<VotdReference> = lines.mapNotNull { line ->
        val content = line.substringBefore('#').trim()
        if (content.isEmpty()) return@mapNotNull null
        val parts = content.split(Regex("\\s+"))
        if (parts.size != 3) return@mapNotNull null
        val book = parts[0].toIntOrNull() ?: return@mapNotNull null
        val chapter = parts[1].toIntOrNull() ?: return@mapNotNull null
        val verse = parts[2].toIntOrNull() ?: return@mapNotNull null
        if (book !in 1..66 || chapter < 1 || verse < 1) return@mapNotNull null
        VotdReference(book, chapter, verse)
    }
}
