package com.example.biblia.data.repository

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.biblia.data.BibleVersionRegistry
import com.example.biblia.domain.tts.AnnounceParts
import com.example.biblia.domain.tts.AnnounceStyle
import com.example.biblia.domain.tts.TtsPrefs

/** How [SettingsRepository] stores the Listen preferences. */
internal object TtsPrefsStore {

    private val RATE = floatPreferencesKey("tts_rate")
    private val PITCH = floatPreferencesKey("tts_pitch")
    private val STYLE = stringPreferencesKey("tts_announce_style")
    private val START = stringPreferencesKey("tts_announce_start")
    private val CHAPTER = stringPreferencesKey("tts_announce_chapter")
    private val VERSE = stringPreferencesKey("tts_announce_verse")
    private val STOP_AT = stringPreferencesKey("tts_stop_at")

    /** The old verse-number switch: only read, until a style has been saved. */
    private val LEGACY_NUMBERS = booleanPreferencesKey("tts_speak_numbers")

    private val LANGUAGES = BibleVersionRegistry.all.map { it.language }.distinct()

    fun voice(language: String) = stringPreferencesKey("tts_voice_" + language)

    fun read(p: Preferences): TtsPrefs {
        val d = TtsPrefs()
        return TtsPrefs(
            rate = (p[RATE] ?: d.rate).coerceIn(TtsPrefs.MIN_RATE, TtsPrefs.MAX_RATE),
            pitch = (p[PITCH] ?: d.pitch).coerceIn(TtsPrefs.MIN_PITCH, TtsPrefs.MAX_PITCH),
            voices = LANGUAGES.mapNotNull { lang -> p[voice(lang)]?.let { lang to it } }.toMap(),
            announce = enumOr(p[STYLE], AnnounceStyle.fromLegacy(p[LEGACY_NUMBERS])),
            custom = AnnounceParts(
                start = enumOr(p[START], d.custom.start),
                chapter = enumOr(p[CHAPTER], d.custom.chapter),
                verse = enumOr(p[VERSE], d.custom.verse),
            ),
            stopAt = enumOr(p[STOP_AT], d.stopAt),
        )
    }

    /** Everything except voices, which are set one language at a time. */
    fun write(p: MutablePreferences, value: TtsPrefs) {
        p[RATE] = value.rate.coerceIn(TtsPrefs.MIN_RATE, TtsPrefs.MAX_RATE)
        p[PITCH] = value.pitch.coerceIn(TtsPrefs.MIN_PITCH, TtsPrefs.MAX_PITCH)
        p[STYLE] = value.announce.name
        p[START] = value.custom.start.name
        p[CHAPTER] = value.custom.chapter.name
        p[VERSE] = value.custom.verse.name
        p[STOP_AT] = value.stopAt.name
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
