package com.example.biblia

import com.example.biblia.data.BibleVersionRegistry
import com.example.biblia.domain.model.Verse
import com.example.biblia.domain.tts.AnnounceCue
import com.example.biblia.domain.tts.AnnounceParts
import com.example.biblia.domain.tts.AnnounceStyle
import com.example.biblia.domain.tts.Announcer
import com.example.biblia.domain.tts.ChapterAnnounce
import com.example.biblia.domain.tts.ChapterTextSource
import com.example.biblia.domain.tts.PlaybackFocus
import com.example.biblia.domain.tts.SleepTimer
import com.example.biblia.domain.tts.StartAnnounce
import com.example.biblia.domain.tts.StopPoint
import com.example.biblia.domain.tts.TtsController
import com.example.biblia.domain.tts.TtsEngine
import com.example.biblia.domain.tts.TtsPrefs
import com.example.biblia.domain.tts.TtsStatus
import com.example.biblia.domain.tts.TtsVoice
import com.example.biblia.domain.tts.VerseAnnounce
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Announcements, stop points and the sleep timer. */
@OptIn(ExperimentalCoroutinesApi::class)
class ListenOptionsTest {

    private val guided = AnnounceStyle.GUIDED.parts!!

    private fun say(
        parts: AnnounceParts, cue: AnnounceCue, language: String, book: Int, chapter: Int, verse: Int, end: Int = verse,
    ) = Announcer.phrase(parts, cue, language, book, chapter, verse, end)

    @Test
    fun everyStyleSaysWhatTheSettingsPromise() {
        fun examples(style: AnnounceStyle) = Announcer.examples(style.parts!!, "Tagalog")
        assertEquals(listOf("", "", ""), examples(AnnounceStyle.TEXT_ONLY))
        assertEquals(listOf("16", "17", "1"), examples(AnnounceStyle.NUMBERS))
        assertEquals(listOf("Juan, kabanata 3, talata 16", "17", "Kabanata 4. 1"), examples(AnnounceStyle.GUIDED))
        assertEquals(
            listOf("Juan, kabanata 3, talata 16", "Juan, kabanata 3, talata 17", "Juan, kabanata 4, talata 1"),
            examples(AnnounceStyle.FULL),
        )
        assertEquals(listOf("John, chapter 3, verse 16", "17", "Chapter 4. 1"), Announcer.examples(guided, "English"))
    }

    @Test
    fun customPartsCombineWithoutRepeating() {
        val parts = AnnounceParts(StartAnnounce.CHAPTER, ChapterAnnounce.BOOK_AND_CHAPTER, VerseAnnounce.VERSE)
        assertEquals(
            listOf("John, chapter 3. verse 16", "verse 17", "John, chapter 4. verse 1"),
            Announcer.examples(parts, "English"),
        )
        // A full reference before each verse already names the book and chapter.
        assertEquals(
            "John, chapter 4, verse 1",
            say(parts.copy(verse = VerseAnnounce.REFERENCE), AnnounceCue.CHAPTER, "English", 43, 4, 1),
        )
    }

    @Test
    fun wordingIsNatural() {
        assertEquals("Unang Samuel, kabanata 2, talata 1", say(guided, AnnounceCue.START, "Tagalog", 9, 2, 1))
        assertEquals("Third John, verse 4", say(guided, AnnounceCue.START, "English", 64, 1, 4))
        assertEquals("Ikatlong Juan", Announcer.bookName(tagalog = true, book = 64))
        assertEquals("Awit 23, talata 1", say(guided, AnnounceCue.START, "Tagalog", 19, 23, 1))
        assertEquals("Psalm 24. 1", say(guided, AnnounceCue.CHAPTER, "English", 19, 24, 1))
        assertEquals("Ruth, chapter 1, verses 1 to 2", say(guided, AnnounceCue.START, "English", 8, 1, 1, 2))
        assertEquals("1 hanggang 2", say(guided, AnnounceCue.NONE, "Tagalog", 8, 1, 1, 2))
        assertEquals("Mga Gawa, kabanata 1. 1", say(guided, AnnounceCue.BOOK, "Tagalog", 44, 1, 1))
        for (book in 1..66) {
            assertFalse(Announcer.bookName(tagalog = true, book = book).first().isDigit())
            assertFalse(Announcer.bookName(tagalog = false, book = book).first().isDigit())
        }
    }

    @Test
    fun sampleUsesShortTextsAndSurvivesMissingOnes() {
        val sample = Announcer.sample(guided, "English", listOf("a b c d e f g h i", "next"))
        assertEquals("John, chapter 3, verse 16. a b c d e f g... 17. next... Chapter 4. 1. ", sample)
        assertEquals("", Announcer.sample(AnnounceStyle.TEXT_ONLY.parts!!, "English", emptyList()))
    }

    // --- Controller ---

    private class FakeEngine(val listener: TtsEngine.Listener) : TtsEngine {
        val spoken = mutableListOf<Pair<String, String>>() // id, text
        init { listener.onInit(true) }
        override fun isLanguageAvailable(locale: Locale) = true
        override fun speak(text: String, utteranceId: String, locale: Locale, voiceName: String?, rate: Float, pitch: Float) {
            spoken += utteranceId to text
        }
        override fun stop() = Unit
        override fun voices(): List<TtsVoice>? = null
        override fun shutdown() = Unit
    }

    private class FakeFocus : PlaybackFocus {
        var held = false
        override fun start(listener: PlaybackFocus.Listener): Boolean { held = true; return true }
        override fun stop() { held = false }
    }

    private val mbb = BibleVersionRegistry.byId("mbb12")
    private val kjv = BibleVersionRegistry.byId("kjv")
    private val focus = FakeFocus()
    private var clock = 0L
    private lateinit var engine: FakeEngine

    /** Every chapter has 2 verses, "b:c:v". */
    private fun TestScope.controller(prefs: TtsPrefs = TtsPrefs()) = TtsController(
        { l -> FakeEngine(l).also { engine = it } },
        focus,
        ChapterTextSource { _, b, c -> (1..2).map { Verse(b, c, it, "$b:$c:$it") } },
        this,
        SleepTimer { clock },
    ).apply { updatePrefs(prefs) }

    private fun TestScope.act(block: () -> Unit) { block(); advanceUntilIdle() }

    private fun TestScope.finishVerse() = act { engine.listener.onDone(engine.spoken.last().first) }

    private fun last() = engine.spoken.last().second

    private fun textOnly(stopAt: StopPoint = StopPoint.NEVER) = TtsPrefs(announce = AnnounceStyle.TEXT_ONLY, stopAt = stopAt)

    @Test
    fun guidedReadingAnnouncesStartNumbersChaptersAndBooks() = runTest {
        val tts = controller()
        act { tts.play(kjv, 43, 20, 1) }
        assertEquals("John, chapter 20, verse 1. 43:20:1", last())
        finishVerse()
        assertEquals("2. 43:20:2", last())
        finishVerse()
        assertEquals("Chapter 21. 1. 43:21:1", last())
        finishVerse()
        finishVerse()
        assertEquals("Acts, chapter 1. 1. 44:1:1", last())
    }

    @Test
    fun resumeAndNextDoNotRepeatTheAnnouncementButJumpsDo() = runTest {
        val tts = controller()
        act { tts.play(mbb, 43, 3, 1) }
        act { tts.pause() }
        act { tts.resume() }
        assertEquals("1. 43:3:1", last())
        act { tts.next() }
        assertEquals("2. 43:3:2", last())
        act { tts.play(mbb, 1, 1, 1) }
        assertEquals("Genesis, kabanata 1, talata 1. 1:1:1", last())
        act { tts.onVersionChanged(kjv) }
        assertEquals("1. 1:1:1", last())
        // A chapter entered while paused is announced once reading resumes.
        act { tts.pause() }
        act { tts.next() }
        act { tts.next() }
        act { tts.resume() }
        assertEquals("Chapter 2. 1. 1:2:1", last())
    }

    @Test
    fun endOfChapterPausesAndResumeContinuesWithTheNext() = runTest {
        val tts = controller(textOnly(StopPoint.CHAPTER))
        act { tts.play(mbb, 1, 1, 1) }
        finishVerse()
        assertEquals("1:1:2", last()) // not yet the end
        finishVerse()
        assertEquals(TtsStatus.PAUSED, tts.state.value.status)
        assertEquals(2, tts.state.value.verse) // the place is kept
        assertFalse(focus.held)
        assertEquals(2, engine.spoken.size)
        act { tts.resume() }
        assertEquals("1:2:1", last())
    }

    @Test
    fun movingAfterAStopForgetsIt() = runTest {
        val tts = controller(textOnly(StopPoint.CHAPTER))
        act { tts.play(mbb, 1, 1, 2) }
        finishVerse()
        act { tts.previous() }
        act { tts.resume() }
        assertEquals("1:1:1", last())
        // Switching versions after a stop still continues instead of repeating.
        finishVerse()
        finishVerse()
        act { tts.onVersionChanged(kjv) }
        act { tts.resume() }
        assertEquals("1:2:1", last())
    }

    @Test
    fun endOfBookAndRepeatChapter() = runTest {
        val tts = controller(textOnly(StopPoint.BOOK))
        act { tts.play(mbb, 1, 49, 2) }
        finishVerse()
        assertEquals("1:50:1", last())
        finishVerse()
        finishVerse()
        assertEquals(TtsStatus.PAUSED, tts.state.value.status)
        act { tts.resume() }
        assertEquals("2:1:1", last())

        tts.updatePrefs(TtsPrefs(stopAt = StopPoint.REPEAT_CHAPTER))
        act { tts.play(kjv, 43, 3, 2) }
        finishVerse()
        assertEquals("Chapter 3. 1. 43:3:1", last())
        act { tts.next() }
        act { tts.next() } // next still leaves the repeated chapter
        assertEquals("Chapter 4. 1. 43:4:1", last())
    }

    @Test
    fun resumingAfterTheVeryLastChapterStops() = runTest {
        val tts = controller(textOnly(StopPoint.CHAPTER))
        act { tts.play(mbb, 66, 22, 2) }
        finishVerse()
        assertEquals(TtsStatus.PAUSED, tts.state.value.status)
        act { tts.resume() }
        assertEquals(TtsStatus.IDLE, tts.state.value.status)
        assertFalse(focus.held)
    }

    @Test
    fun sleepTimerFinishesTheVerseThenPausesOnce() = runTest {
        val tts = controller(textOnly())
        act { tts.play(mbb, 1, 1, 1) }
        tts.sleepTimer.set(15)
        clock = 14 * 60_000L + 1
        assertEquals(1, tts.sleepTimer.state.value!!.minutesLeft(clock))
        finishVerse()
        assertEquals("1:1:2", last())
        clock = 15 * 60_000L
        assertEquals(0, tts.sleepTimer.state.value!!.minutesLeft(clock))
        assertEquals(TtsStatus.PLAYING, tts.state.value.status) // never cuts a verse off
        finishVerse()
        assertEquals(TtsStatus.PAUSED, tts.state.value.status)
        assertNull(tts.sleepTimer.state.value)
        act { tts.resume() }
        assertEquals("1:2:1", last())
        finishVerse()
        assertEquals(TtsStatus.PLAYING, tts.state.value.status)
    }

    @Test
    fun timerThatEndsWhilePausedDoesNotStopTheNextVerse() = runTest {
        val tts = controller(textOnly())
        act { tts.play(mbb, 1, 1, 1) }
        tts.sleepTimer.set(15)
        act { tts.pause() }
        clock = 20 * 60_000L
        act { tts.resume() }
        assertEquals("1:1:1", last()) // paused mid-verse: that verse is read again
        finishVerse()
        assertEquals(TtsStatus.PLAYING, tts.state.value.status)
        // A jump keeps a running timer; stopping turns it off.
        tts.sleepTimer.set(30)
        act { tts.play(mbb, 2, 1, 1) }
        assertTrue(tts.sleepTimer.state.value != null)
        act { tts.stop() }
        assertNull(tts.sleepTimer.state.value)
    }
}
