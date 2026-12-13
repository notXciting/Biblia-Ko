package com.example.biblia.data.votd

import android.content.Context
import com.example.biblia.data.BibleVersionRegistry
import com.example.biblia.data.catalog.BookCatalog
import com.example.biblia.data.repository.ChapterCache
import com.example.biblia.data.repository.SettingsRepository
import com.example.biblia.domain.model.AppLanguage
import com.example.biblia.domain.model.EnglishBookShortNames
import com.example.biblia.domain.model.VerseSpans
import com.example.biblia.domain.reference.ReferenceFormatter
import com.example.biblia.domain.votd.VerseOfDay
import com.example.biblia.domain.votd.VerseOfDaySelector
import com.example.biblia.domain.votd.VotdCalendar
import com.example.biblia.domain.votd.VotdReference

/**
 * Resolves today's curated verse against the currently open Bible. The same
 * date always produces the same verse for the reader page, widget and
 * notification. Verses a translation omits are skipped deterministically.
 */
class VerseOfDayRepository(
    context: Context,
    private val settingsRepository: SettingsRepository,
    private val chapterCache: ChapterCache,
) {

    private val appContext = context.applicationContext
    private val references: List<VotdReference> by lazy { VerseOfDayReferences.load(appContext) }

    suspend fun today(nowMillis: Long = System.currentTimeMillis()): VerseOfDay? =
        forDayIndex(VotdCalendar.dayIndex(nowMillis))

    /** The daily verse for a local-date index (today, yesterday, …). */
    suspend fun forDayIndex(dayIndex: Long): VerseOfDay? {
        val settings = settingsRepository.initial()
        val version = BibleVersionRegistry.byId(settings.versionId)
        if (!settingsRepository.isImported(version.id)) return null
        val refs = references
        if (refs.isEmpty()) return null

        val start = VerseOfDaySelector.indexFor(dayIndex, refs.size)
        val localeTag = when (settings.appLanguage) {
            AppLanguage.TAGALOG -> "fil"
            AppLanguage.ENGLISH -> "en"
            AppLanguage.FOLLOW_VERSION -> version.uiLocaleTag
        }

        for (attempt in refs.indices) {
            val ref = refs[(start + attempt) % refs.size]
            val chapter = runCatching { chapterCache.get(version.id, ref.book, ref.chapter) }
                .getOrNull() ?: continue
            val owner = VerseSpans.ownerOf(ref.verse, chapter.spanEnds)
            val verse = chapter.verses.firstOrNull { it.verse == owner } ?: continue
            if (verse.isEmpty) continue

            val end = VerseSpans.end(owner, chapter.spanEnds)
            val book = BookCatalog.book(ref.book)
            val bookName = if (version.isEnglish) book.englishName else book.tagalogName
            val shortBookName = if (version.isEnglish) EnglishBookShortNames.of(ref.book) else book.abbreviation
            val verses = (owner..end).toList()
            val reference = ReferenceFormatter.format(bookName, ref.chapter, verses)
            val shortReference = ReferenceFormatter.format(shortBookName, ref.chapter, verses)
            return VerseOfDay(
                book = ref.book,
                chapter = ref.chapter,
                verse = owner,
                spanEnd = end,
                text = verse.text,
                reference = reference,
                shortReference = shortReference,
                versionId = version.id,
                versionShortName = version.shortName,
                uiLocaleTag = localeTag,
            )
        }
        return null
    }
}
