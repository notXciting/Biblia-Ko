package com.example.biblia.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.biblia.data.AppIconManager
import com.example.biblia.data.BibleVersionRegistry
import com.example.biblia.domain.tts.Announcer
import com.example.biblia.domain.tts.TtsPrefs
import com.example.biblia.domain.tts.TtsVoice
import com.example.biblia.domain.tts.VoiceStatus
import com.example.biblia.data.catalog.BookCatalog
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.model.AccentColor
import com.example.biblia.domain.model.AppIcon
import com.example.biblia.domain.model.AppLanguage
import com.example.biblia.domain.model.BarSize
import com.example.biblia.domain.model.CrossRefFont
import com.example.biblia.domain.model.LineSpacing
import com.example.biblia.domain.model.ThemeMode
import com.example.biblia.domain.model.Verse
import com.example.biblia.domain.model.VerseLayout
import com.example.biblia.domain.reference.ReferenceFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings state holders that write straight to DataStore. Current values are
 * observed reactively by AppRoot (settings flow), so every change applies live
 * to the whole app.
 */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val settingsRepo = container.settingsRepository

    /** Psalm 23:1-2 from the selected version, for the verse-layout preview. */
    var previewVerses by mutableStateOf<List<Verse>>(emptyList()); private set
    var previewReference by mutableStateOf(""); private set

    /** John 3:16 from the selected version: reading-font sample and voice test (null = not loaded yet). */
    var fontPreviewText by mutableStateOf<String?>(null); private set
    var fontPreviewReference by mutableStateOf<String?>(null); private set

    /** Languages that have Bibles, each with its offline voices (Listen settings). */
    val ttsLanguages: List<String> = BibleVersionRegistry.all.map { it.language }.distinct()
    var ttsVoices by mutableStateOf<Map<String, List<TtsVoice>>>(emptyMap()); private set
    var ttsStatus by mutableStateOf<Map<String, VoiceStatus>>(emptyMap()); private set

    /** John 3:16, 3:17 and 4:1 of the current Bible, for the announcement sample. */
    private var sampleTexts: List<String> = emptyList()

    init {
        viewModelScope.launch {
            val versionId = settingsRepo.initial().versionId
            val verses = runCatching { container.chapterCache.get(versionId, PREVIEW_BOOK, PREVIEW_CHAPTER) }
                .getOrNull()?.verses?.filter { it.verse in PREVIEW_VERSES && !it.isEmpty }.orEmpty()
            previewReference = ReferenceFormatter.format(
                BookCatalog.book(PREVIEW_BOOK).displayName, PREVIEW_CHAPTER, verses.map { it.verse },
            )
            previewVerses = verses
            val john316 = runCatching { container.chapterCache.get(versionId, JOHN, 3) }
                .getOrNull()?.verses?.firstOrNull { it.verse == 16 && !it.isEmpty }
            if (john316 != null) {
                fontPreviewReference = ReferenceFormatter.format(BookCatalog.book(JOHN).displayName, 3, listOf(16))
                fontPreviewText = john316.text
            }
            sampleTexts = listOf(3 to 16, 3 to 17, 4 to 1).map { (chapter, verse) ->
                runCatching { container.chapterCache.get(versionId, JOHN, chapter) }
                    .getOrNull()?.verses?.firstOrNull { it.verse == verse }?.text.orEmpty()
            }
        }
    }

    /** Re-checks installed voices (creates the TTS engine on first use). */
    fun refreshVoices() {
        viewModelScope.launch {
            ttsStatus = ttsLanguages.associateWith { container.tts.voiceStatus(it) }
            ttsVoices = ttsLanguages.associateWith { container.tts.voices(it) }
        }
    }

    fun showVoiceHelp(language: String, status: VoiceStatus) = container.tts.showVoiceHelp(language, status)

    fun setPaperGrain(value: Boolean) { viewModelScope.launch { settingsRepo.setPaperGrain(value) } }
    fun setReadingFont(value: com.example.biblia.domain.model.ReadingFont) {
        viewModelScope.launch { settingsRepo.setReadingFont(value) }
    }
    fun setBarSize(value: BarSize) { viewModelScope.launch { settingsRepo.setBarSize(value) } }
    fun setShowCrossRefs(value: Boolean) { viewModelScope.launch { settingsRepo.setShowCrossRefs(value) } }
    fun setCrossRefFont(value: CrossRefFont) { viewModelScope.launch { settingsRepo.setCrossRefFont(value) } }

    fun setUiScale(value: Float) { viewModelScope.launch { settingsRepo.setUiScale(value) } }

    fun updateTts(change: (TtsPrefs) -> TtsPrefs) { viewModelScope.launch { settingsRepo.updateTts(change) } }
    fun setTtsVoice(language: String, voiceName: String?) {
        viewModelScope.launch { settingsRepo.setTtsVoice(language, voiceName) }
    }

    /** Reads John 3:16 of the current Bible in its language's voice. */
    fun testVoice(language: String) {
        val text = listOfNotNull(fontPreviewReference, fontPreviewText).joinToString(". ")
        container.tts.testVoice(language, text.ifBlank { "John 3:16" })
    }

    /** Speaks how [prefs] announces a start, the next verse and a new chapter. */
    fun playAnnounceSample(prefs: TtsPrefs, language: String) {
        container.tts.testVoice(language, Announcer.sample(prefs.parts, language, sampleTexts))
    }

    fun setVerseLayout(value: VerseLayout) {
        viewModelScope.launch { settingsRepo.setVerseLayout(value) }
    }

    fun setAppLanguage(value: AppLanguage) {
        viewModelScope.launch { settingsRepo.setAppLanguage(value) }
    }

    /** Persists the choice, then swaps the launcher alias off the main thread. */
    fun setAppIcon(value: AppIcon) {
        viewModelScope.launch {
            settingsRepo.setAppIcon(value)
            withContext(Dispatchers.IO) { AppIconManager.apply(container.appContext, value) }
        }
    }

    fun setThemeMode(value: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(value) }
    }

    fun setAccent(value: AccentColor) {
        viewModelScope.launch { settingsRepo.setAccent(value) }
    }

    fun setFontSizeSp(value: Float) {
        viewModelScope.launch { settingsRepo.setFontSizeSp(value) }
    }

    fun setLineSpacing(value: LineSpacing) {
        viewModelScope.launch { settingsRepo.setLineSpacing(value) }
    }

    private companion object {
        const val PREVIEW_BOOK = 19 // Psalms
        const val PREVIEW_CHAPTER = 23
        val PREVIEW_VERSES = 1..2
        const val JOHN = 43
    }
}
