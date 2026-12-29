package com.example.biblia.ui.card

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.biblia.data.BibleVersionRegistry
import com.example.biblia.data.catalog.BookCatalog
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.card.CardAspect
import com.example.biblia.domain.card.CardLayout
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTextSize
import com.example.biblia.domain.card.CardTheme
import com.example.biblia.domain.card.VerseCardArgs
import com.example.biblia.domain.card.VerseCardData
import com.example.biblia.domain.card.VerseCardStyle
import com.example.biblia.domain.model.ReadingFont
import com.example.biblia.domain.model.VerseSpans
import com.example.biblia.domain.reference.ReferenceFormatter
import kotlinx.coroutines.launch

/**
 * Verse card: loads the selected verses from the current version (combined
 * verses included) and remembers the last-used look through settings.
 */
class VerseCardViewModel(
    private val container: AppContainer,
    private val versionId: String,
    private val args: VerseCardArgs,
) : ViewModel() {

    /** Verse text + reference + version short name; null until loaded. */
    var data by mutableStateOf<VerseCardData?>(null)
        private set

    /** True when the chapter/verses can't be loaded (nothing to draw). */
    var failed by mutableStateOf(false)
        private set

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            failed = false
            val content = runCatching {
                container.bibleRepository.getChapter(versionId, args.book, args.chapter)
            }.getOrNull()
            val picked = content?.verses?.filter { it.verse in args.verses && !it.isEmpty }.orEmpty()
            if (content == null || picked.isEmpty()) {
                data = null
                failed = true
                return@launch
            }
            val covered = VerseSpans.covered(picked.map { it.verse }, content.spanEnds)
            data = VerseCardData(
                text = picked.joinToString(" ") { it.text },
                reference = ReferenceFormatter.format(BookCatalog.book(args.book).displayName, args.chapter, covered),
                version = BibleVersionRegistry.byId(versionId).shortName,
            )
        }
    }

    /** A theme brings along its signature texture. */
    fun setTheme(style: VerseCardStyle, theme: CardTheme) =
        persist(style.copy(theme = theme, texture = theme.defaultTexture))

    fun setLayout(style: VerseCardStyle, layout: CardLayout) = persist(style.copy(layout = layout))

    fun setAspect(style: VerseCardStyle, aspect: CardAspect) = persist(style.copy(aspect = aspect))

    fun setFont(style: VerseCardStyle, font: ReadingFont) = persist(style.copy(font = font))

    fun setTexture(style: VerseCardStyle, texture: CardTexture) = persist(style.copy(texture = texture))

    fun setShowVersion(style: VerseCardStyle, show: Boolean) = persist(style.copy(showVersion = show))

    fun setTextSize(style: VerseCardStyle, size: CardTextSize) = persist(style.copy(textSize = size))

    private fun persist(style: VerseCardStyle) {
        viewModelScope.launch { runCatching { container.settingsRepository.setCardStyle(style) } }
    }
}
