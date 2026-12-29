package com.example.biblia.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.biblia.data.BibleVersionRegistry
import com.example.biblia.domain.model.AccentColor
import com.example.biblia.domain.card.CardAspect
import com.example.biblia.domain.card.CardLayout
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTextSize
import com.example.biblia.domain.card.CardTheme
import com.example.biblia.domain.card.VerseCardStyle
import com.example.biblia.domain.model.AppIcon
import com.example.biblia.domain.model.AppLanguage
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.BarSize
import com.example.biblia.domain.model.CrossRefFont
import com.example.biblia.domain.model.LineSpacing
import com.example.biblia.domain.model.NoteSort
import com.example.biblia.domain.model.ReadingFont
import com.example.biblia.domain.model.SearchScope
import com.example.biblia.domain.model.ThemeMode
import com.example.biblia.domain.model.UiScale
import com.example.biblia.domain.model.VerseLayout
import com.example.biblia.domain.model.ViewMode
import com.example.biblia.domain.tts.TtsPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal val Context.settingsStore by preferencesDataStore(name = "bible_settings")

/** All user preferences, persisted with Preferences DataStore. */
class SettingsRepository(private val context: Context) {

    /** Automatic backup: kept on this phone only, so outside [AppSettings]. */
    val autoBackup = AutoBackupSettings(context)

    /** Daily Verse of the Day reminder: device state, outside [AppSettings]. */
    val votd = VotdSettings(context)

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val APP_ICON = stringPreferencesKey("app_icon")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent_color")
        val FONT_SIZE = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = stringPreferencesKey("line_spacing")
        val VERSE_LAYOUT = stringPreferencesKey("verse_layout")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SEARCH_SCOPE = stringPreferencesKey("search_scope")
        val VERSION_ID = stringPreferencesKey("version_id")
        val LAST_BOOK = intPreferencesKey("last_book")
        val LAST_CHAPTER = intPreferencesKey("last_chapter")
        val LAST_VERSE = intPreferencesKey("last_verse")
        val SEARCH_INDEX_FORMAT = intPreferencesKey("search_index_format")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val NOTE_SORT = stringPreferencesKey("note_sort")
        val SHOW_CROSS_REFS = booleanPreferencesKey("show_cross_refs")
        val CROSS_REF_FONT = stringPreferencesKey("cross_ref_font")
        val BAR_SIZE = stringPreferencesKey("bar_size")
        val PAPER_GRAIN = booleanPreferencesKey("paper_grain")
        val READING_FONT = stringPreferencesKey("reading_font")
        val CARD_THEME = stringPreferencesKey("card_theme")
        val CARD_LAYOUT = stringPreferencesKey("card_layout")
        val CARD_ASPECT = stringPreferencesKey("card_aspect")
        val CARD_FONT = stringPreferencesKey("card_font")
        val CARD_TEXTURE = stringPreferencesKey("card_texture")
        val CARD_SHOW_VERSION = booleanPreferencesKey("card_show_version")
        val CARD_TEXT_SIZE = stringPreferencesKey("card_text_size")
        /** One-time replacement of the old 1984 NIV data with the 2011 text. */
        val NIV_2011_MIGRATED = booleanPreferencesKey("niv_2011_migrated")
        /** One-time replacement of the old MBB12 data with the TAGMB'12 text. */
        val MBB12_UPDATED = booleanPreferencesKey("mbb12_updated")
        fun imported(versionId: String) = booleanPreferencesKey("imported_" + versionId)
    }

    /** Reactive settings stream (safe to observe from the UI). */
    val settings: Flow<AppSettings> = context.settingsStore.data.map { p ->
        AppSettings(
            appLanguage = enumOrDefault(p[Keys.APP_LANGUAGE], AppLanguage.FOLLOW_VERSION),
            appIcon = enumOrDefault(p[Keys.APP_ICON], AppIcon.SUNRISE),
            themeMode = enumOrDefault(p[Keys.THEME_MODE], ThemeMode.SYSTEM),
            accent = enumOrDefault(p[Keys.ACCENT], AccentColor.BLUE),
            fontSizeSp = (p[Keys.FONT_SIZE] ?: 18f).coerceIn(12f, 32f),
            lineSpacing = enumOrDefault(p[Keys.LINE_SPACING], LineSpacing.NORMAL),
            verseLayout = enumOrDefault(p[Keys.VERSE_LAYOUT], VerseLayout.PARAGRAPH),
            viewMode = enumOrDefault(p[Keys.VIEW_MODE], ViewMode.LIST),
            searchScope = enumOrDefault(p[Keys.SEARCH_SCOPE], SearchScope.ALL),
            versionId = p[Keys.VERSION_ID] ?: BibleVersionRegistry.default.id,
            book = (p[Keys.LAST_BOOK] ?: 1).coerceIn(1, 66),
            chapter = (p[Keys.LAST_CHAPTER] ?: 1).coerceAtLeast(1),
            verse = (p[Keys.LAST_VERSE] ?: 0).coerceAtLeast(0),
            uiScale = UiScale.clamp(p[Keys.UI_SCALE] ?: UiScale.DEFAULT),
            noteSort = enumOrDefault(p[Keys.NOTE_SORT], NoteSort.RECENT),
            showCrossRefs = p[Keys.SHOW_CROSS_REFS] ?: true,
            crossRefFont = enumOrDefault(p[Keys.CROSS_REF_FONT], CrossRefFont.SERIF_ITALIC),
            barSize = enumOrDefault(p[Keys.BAR_SIZE], BarSize.NORMAL),
            paperGrain = p[Keys.PAPER_GRAIN] ?: false,
            readingFont = enumOrDefault(p[Keys.READING_FONT], ReadingFont.DEFAULT),
            cardTheme = enumOrDefault(p[Keys.CARD_THEME], CardTheme.PAPER),
            cardLayout = enumOrDefault(p[Keys.CARD_LAYOUT], CardLayout.CENTERED),
            cardAspect = enumOrDefault(p[Keys.CARD_ASPECT], CardAspect.SQUARE),
            cardFont = enumOrDefault(p[Keys.CARD_FONT], ReadingFont.DEFAULT),
            cardTexture = enumOrDefault(p[Keys.CARD_TEXTURE], CardTexture.PAPER_GRAIN),
            cardShowVersion = p[Keys.CARD_SHOW_VERSION] ?: true,
            cardTextSize = enumOrDefault(p[Keys.CARD_TEXT_SIZE], CardTextSize.MEDIUM),
            tts = TtsPrefsStore.read(p),
        )
    }

    /** One-shot read used to initialize ViewModels without write/observe loops. */
    suspend fun initial(): AppSettings = settings.first()

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsStore.edit { block(it) }
    }

    suspend fun setAppLanguage(value: AppLanguage) = edit { it[Keys.APP_LANGUAGE] = value.name }
    suspend fun setAppIcon(value: AppIcon) = edit { it[Keys.APP_ICON] = value.name }
    suspend fun setThemeMode(value: ThemeMode) = edit { it[Keys.THEME_MODE] = value.name }
    suspend fun setAccent(value: AccentColor) = edit { it[Keys.ACCENT] = value.name }
    suspend fun setFontSizeSp(value: Float) = edit { it[Keys.FONT_SIZE] = value.coerceIn(12f, 32f) }
    suspend fun setLineSpacing(value: LineSpacing) = edit { it[Keys.LINE_SPACING] = value.name }
    suspend fun setVerseLayout(value: VerseLayout) = edit { it[Keys.VERSE_LAYOUT] = value.name }
    suspend fun setViewMode(value: ViewMode) = edit { it[Keys.VIEW_MODE] = value.name }
    suspend fun setSearchScope(value: SearchScope) = edit { it[Keys.SEARCH_SCOPE] = value.name }
    suspend fun setVersionId(value: String) = edit { it[Keys.VERSION_ID] = value }

    suspend fun setPaperGrain(value: Boolean) = edit { it[Keys.PAPER_GRAIN] = value }
    suspend fun setReadingFont(value: ReadingFont) = edit { it[Keys.READING_FONT] = value.name }

    /** Remembers the last-used verse-card look (one write for all fields). */
    suspend fun setCardStyle(style: VerseCardStyle) = edit {
        it[Keys.CARD_THEME] = style.theme.name
        it[Keys.CARD_LAYOUT] = style.layout.name
        it[Keys.CARD_ASPECT] = style.aspect.name
        it[Keys.CARD_FONT] = style.font.name
        it[Keys.CARD_TEXTURE] = style.texture.name
        it[Keys.CARD_SHOW_VERSION] = style.showVersion
        it[Keys.CARD_TEXT_SIZE] = style.textSize.name
    }
    suspend fun setBarSize(value: BarSize) = edit { it[Keys.BAR_SIZE] = value.name }
    suspend fun setShowCrossRefs(value: Boolean) = edit { it[Keys.SHOW_CROSS_REFS] = value }
    suspend fun setCrossRefFont(value: CrossRefFont) = edit { it[Keys.CROSS_REF_FONT] = value.name }
    suspend fun setNoteSort(value: NoteSort) = edit { it[Keys.NOTE_SORT] = value.name }
    suspend fun setUiScale(value: Float) = edit { it[Keys.UI_SCALE] = UiScale.clamp(value) }

    /** Changes the saved Listen preferences in one step (voices: [setTtsVoice]). */
    suspend fun updateTts(change: (TtsPrefs) -> TtsPrefs) = edit { TtsPrefsStore.write(it, change(TtsPrefsStore.read(it))) }

    /** [voiceName] null = the engine's default voice for that language. */
    suspend fun setTtsVoice(language: String, voiceName: String?) = edit {
        val key = TtsPrefsStore.voice(language)
        if (voiceName == null) it.remove(key) else it[key] = voiceName
    }

    /**
     * Applies preferences from a backup in one write. Device state is kept:
     * the open Bible, reading position, installed versions and index format.
     */
    suspend fun restorePreferences(s: AppSettings) = edit { p ->
        p[Keys.APP_LANGUAGE] = s.appLanguage.name
        p[Keys.APP_ICON] = s.appIcon.name
        p[Keys.THEME_MODE] = s.themeMode.name
        p[Keys.ACCENT] = s.accent.name
        p[Keys.FONT_SIZE] = s.fontSizeSp.coerceIn(12f, 32f)
        p[Keys.LINE_SPACING] = s.lineSpacing.name
        p[Keys.VERSE_LAYOUT] = s.verseLayout.name
        p[Keys.VIEW_MODE] = s.viewMode.name
        p[Keys.SEARCH_SCOPE] = s.searchScope.name
        p[Keys.UI_SCALE] = UiScale.clamp(s.uiScale)
        p[Keys.NOTE_SORT] = s.noteSort.name
        p[Keys.SHOW_CROSS_REFS] = s.showCrossRefs
        p[Keys.CROSS_REF_FONT] = s.crossRefFont.name
        p[Keys.BAR_SIZE] = s.barSize.name
        p[Keys.PAPER_GRAIN] = s.paperGrain
        p[Keys.READING_FONT] = s.readingFont.name
        p[Keys.CARD_THEME] = s.cardTheme.name
        p[Keys.CARD_LAYOUT] = s.cardLayout.name
        p[Keys.CARD_ASPECT] = s.cardAspect.name
        p[Keys.CARD_FONT] = s.cardFont.name
        p[Keys.CARD_TEXTURE] = s.cardTexture.name
        p[Keys.CARD_SHOW_VERSION] = s.cardShowVersion
        p[Keys.CARD_TEXT_SIZE] = s.cardTextSize.name
        TtsPrefsStore.write(p, s.tts)
        // Voice names are per phone: unknown ones fall back to the best offline voice.
        s.tts.voices.forEach { (language, voice) -> p[TtsPrefsStore.voice(language)] = voice }
    }

    /** Persists the last read position (verse == 0 means "no focused verse"). */
    suspend fun setPosition(book: Int, chapter: Int, verse: Int) = edit {
        it[Keys.LAST_BOOK] = book.coerceIn(1, 66)
        it[Keys.LAST_CHAPTER] = chapter.coerceAtLeast(1)
        it[Keys.LAST_VERSE] = verse.coerceAtLeast(0)
    }

    /** Format of the FTS rows on disk (0 = before joined compounds were indexed). */
    suspend fun searchIndexFormat(): Int = context.settingsStore.data.first()[Keys.SEARCH_INDEX_FORMAT] ?: 0
    suspend fun setSearchIndexFormat(value: Int) = edit { it[Keys.SEARCH_INDEX_FORMAT] = value }

    /** Device-state flag: the old NIV data was discarded for the 2011 text. */
    suspend fun isNiv2011Migrated(): Boolean =
        context.settingsStore.data.first()[Keys.NIV_2011_MIGRATED] ?: false
    suspend fun markNiv2011Migrated() = edit { it[Keys.NIV_2011_MIGRATED] = true }

    /** Device-state flag: the old MBB12 data was discarded for the updated text. */
    suspend fun isMbb12Updated(): Boolean =
        context.settingsStore.data.first()[Keys.MBB12_UPDATED] ?: false
    suspend fun markMbb12Updated() = edit { it[Keys.MBB12_UPDATED] = true }

    suspend fun markImported(versionId: String) = edit { it[Keys.imported(versionId)] = true }

    fun isImportedFlow(versionId: String): Flow<Boolean> =
        context.settingsStore.data.map { it[Keys.imported(versionId)] ?: false }

    suspend fun isImported(versionId: String): Boolean = isImportedFlow(versionId).first()

    /** Ids of every registered version that is loaded (imported) on this phone. */
    val loadedVersionIds: Flow<Set<String>> = context.settingsStore.data.map { p ->
        BibleVersionRegistry.all.filter { p[Keys.imported(it.id)] == true }.mapTo(LinkedHashSet()) { it.id }
    }

    /** After an unload: the version must be imported again before it can be read. */
    suspend fun unmarkImported(versionId: String) = edit { it.remove(Keys.imported(versionId)) }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
}
