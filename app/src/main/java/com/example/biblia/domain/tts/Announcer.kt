package com.example.biblia.domain.tts

import com.example.biblia.data.catalog.BookCatalog

/** Said when reading starts or jumps. CHAPTER = book and chapter, REFERENCE = with the verse. */
enum class StartAnnounce { NONE, CHAPTER, REFERENCE }

/** Said when a chapter begins. A new book always adds its name (unless NONE). */
enum class ChapterAnnounce { NONE, CHAPTER, BOOK_AND_CHAPTER }

/** Said before each verse: nothing, "17", "verse 17" or the whole reference. */
enum class VerseAnnounce { NONE, NUMBER, VERSE, REFERENCE }

data class AnnounceParts(val start: StartAnnounce, val chapter: ChapterAnnounce, val verse: VerseAnnounce)

/** Ready-made announcement styles; CUSTOM uses the user's own [AnnounceParts]. */
enum class AnnounceStyle(val parts: AnnounceParts?) {
    TEXT_ONLY(AnnounceParts(StartAnnounce.NONE, ChapterAnnounce.NONE, VerseAnnounce.NONE)),
    NUMBERS(AnnounceParts(StartAnnounce.NONE, ChapterAnnounce.NONE, VerseAnnounce.NUMBER)),
    GUIDED(AnnounceParts(StartAnnounce.REFERENCE, ChapterAnnounce.CHAPTER, VerseAnnounce.NUMBER)),
    FULL(AnnounceParts(StartAnnounce.REFERENCE, ChapterAnnounce.NONE, VerseAnnounce.REFERENCE)),
    CUSTOM(null);

    companion object {
        val DEFAULT = GUIDED

        /** From the old "read verse numbers" switch; null = it was never used. */
        fun fromLegacy(speakNumbers: Boolean?): AnnounceStyle = when (speakNumbers) {
            true -> NUMBERS
            false -> TEXT_ONLY
            null -> DEFAULT
        }
    }
}

/** Where reading stops by itself (it pauses there, and play continues). */
enum class StopPoint { NEVER, CHAPTER, BOOK, REPEAT_CHAPTER }

/** Why the next verse may need more than its usual announcement; later ones win. */
enum class AnnounceCue { NONE, CHAPTER, BOOK, START }

/**
 * The words spoken before a verse, in the language of the Bible being read.
 * Worded for the ear: "First Samuel" / "Unang Samuel" (not "1 Samuel"),
 * "Psalm 23" / "Awit 23", "verses 1 to 2", and no chapter for one-chapter books.
 */
object Announcer {

    private const val PSALMS = 19

    /** What to say before this verse ("" = nothing). [end] is the last number of a combined verse. */
    fun phrase(
        parts: AnnounceParts,
        cue: AnnounceCue,
        language: String,
        book: Int,
        chapter: Int,
        verse: Int,
        end: Int = verse,
    ): String {
        val tagalog = language == "Tagalog"
        val numbers = if (end > verse) "$verse ${if (tagalog) "hanggang" else "to"} $end" else "$verse"
        val verseWord = if (tagalog) "talata" else if (end > verse) "verses" else "verse"
        val place = place(tagalog, book, chapter)
        val reference = "$place, $verseWord $numbers"
        // A full reference already says the book and chapter: never say them twice.
        if (parts.verse == VerseAnnounce.REFERENCE) return reference
        val opening = when (cue) {
            AnnounceCue.NONE -> ""
            AnnounceCue.START -> when (parts.start) {
                StartAnnounce.NONE -> ""
                StartAnnounce.CHAPTER -> place
                StartAnnounce.REFERENCE -> return reference
            }
            AnnounceCue.CHAPTER, AnnounceCue.BOOK -> when {
                parts.chapter == ChapterAnnounce.NONE -> ""
                cue == AnnounceCue.BOOK || parts.chapter == ChapterAnnounce.BOOK_AND_CHAPTER -> place
                else -> chapterOnly(tagalog, book, chapter)
            }
        }
        val each = when (parts.verse) {
            VerseAnnounce.NUMBER -> numbers
            VerseAnnounce.VERSE -> "$verseWord $numbers"
            else -> ""
        }
        return listOf(opening, each).filter { it.isNotEmpty() }.joinToString(". ")
    }

    /** The announcement, a pause, then the verse. */
    fun join(phrase: String, text: String): String = if (phrase.isEmpty()) text else "$phrase. $text"

    /** "Unang Samuel" / "First Samuel". */
    fun bookName(tagalog: Boolean, book: Int): String {
        val info = BookCatalog.book(book)
        val name = if (tagalog) info.tagalogName else info.englishName
        val ordinals = if (tagalog) listOf("Unang", "Ikalawang", "Ikatlong") else listOf("First", "Second", "Third")
        val number = name.substringBefore(' ').toIntOrNull() ?: return name
        return ordinals[number - 1] + " " + name.substringAfter(' ')
    }

    /** "Juan, kabanata 3"; "Awit 23"; "Judas" (only one chapter). */
    private fun place(tagalog: Boolean, book: Int, chapter: Int): String = when {
        book == PSALMS || BookCatalog.standardChapterCount(book) == 1 -> chapterOnly(tagalog, book, chapter)
        else -> bookName(tagalog, book) + if (tagalog) ", kabanata $chapter" else ", chapter $chapter"
    }

    private fun chapterOnly(tagalog: Boolean, book: Int, chapter: Int): String = when {
        book == PSALMS -> if (tagalog) "Awit $chapter" else "Psalm $chapter"
        BookCatalog.standardChapterCount(book) == 1 -> bookName(tagalog, book)
        else -> if (tagalog) "Kabanata $chapter" else "Chapter $chapter"
    }

    /** John 3:16, 3:17 and 4:1: the start, the next verse and a new chapter. */
    fun examples(parts: AnnounceParts, language: String): List<String> = listOf(
        phrase(parts, AnnounceCue.START, language, 43, 3, 16),
        phrase(parts, AnnounceCue.NONE, language, 43, 3, 17),
        phrase(parts, AnnounceCue.CHAPTER, language, 43, 4, 1),
    )

    /** [examples] spoken with the first words of each verse, so the sample stays short. */
    fun sample(parts: AnnounceParts, language: String, texts: List<String>): String =
        examples(parts, language).mapIndexed { i, phrase ->
            join(phrase, texts.getOrElse(i) { "" }.split(' ').take(SAMPLE_WORDS).joinToString(" "))
        }.filter { it.isNotBlank() }.joinToString("... ")

    private const val SAMPLE_WORDS = 7
}
