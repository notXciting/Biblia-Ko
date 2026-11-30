package com.example.biblia.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.biblia.BuildConfig
import com.example.biblia.data.AppIconManager
import com.example.biblia.data.repository.SettingsRepository
import com.example.biblia.data.user.HighlightEntity
import com.example.biblia.data.user.NoteEntity
import com.example.biblia.data.user.UserDatabase
import com.example.biblia.domain.backup.BackupCodec
import com.example.biblia.domain.backup.BackupData
import com.example.biblia.domain.backup.BackupMerge
import com.example.biblia.domain.backup.HighlightBackup
import com.example.biblia.domain.backup.ImportResult
import com.example.biblia.domain.backup.ImportUndo
import com.example.biblia.domain.backup.NoteBackup
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.NoteVerses
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Export / import of the user's own data (settings, highlights, notes) as a
 * JSON file the user picks with the system file picker (no permissions).
 */
class BackupRepository(
    private val context: Context,
    private val userDatabase: UserDatabase,
    private val settings: SettingsRepository,
) {

    private val undoStore = ImportUndoStore(context)

    suspend fun export(uri: Uri): BackupData = withContext(Dispatchers.IO) {
        val data = snapshot()
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot write $uri")
        out.bufferedWriter(Charsets.UTF_8).use { it.write(BackupCodec.encode(data)) }
        data
    }

    /** Everything a backup holds, as it is right now. */
    suspend fun snapshot(): BackupData {
        val prefs = settings.initial()
        return userDatabase.withTransaction {
            BackupData(System.currentTimeMillis(), BuildConfig.VERSION_NAME, prefs, currentHighlights(), currentNotes())
        }
    }

    /** Reads and validates a backup file; throws BackupFormatException if it isn't one. */
    suspend fun read(uri: Uri): BackupData = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot read $uri")
        val raw = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
        BackupCodec.decode(raw)
    }

    /**
     * Merges [data] into this phone (see [BackupMerge]); nothing is deleted.
     * The undo copy is saved first: if that fails, nothing is imported.
     */
    suspend fun apply(data: BackupData): ImportResult = withContext(Dispatchers.IO) {
        val before = snapshot()
        val added = data.copy(
            highlights = BackupMerge.highlightsToWrite(before.highlights, data.highlights),
            notes = BackupMerge.notesToAdd(before.notes, data.notes),
        )
        if (!ImportUndo.isNoOp(before, added)) undoStore.save(ImportUndo(System.currentTimeMillis(), before, added))
        userDatabase.withTransaction {
            userDatabase.highlightDao().upsert(added.highlights.map(::toEntity))
            added.notes.forEach { n ->
                userDatabase.noteDao().upsert(
                    NoteEntity(
                        book = n.book, chapter = n.chapter, firstVerse = n.verses.min(),
                        verses = NoteVerses.encode(n.verses), text = n.text,
                        createdAt = n.createdAt, updatedAt = n.updatedAt,
                    )
                )
            }
        }
        data.settings?.let { restoreSettings(it) }
        ImportResult(added.highlights.size, added.notes.size, data.settings != null)
    }

    /** When the import that can be undone happened, or null when there is none. */
    suspend fun undoableImportAt(): Long? = withContext(Dispatchers.IO) { undoStore.load()?.importedAt }

    /** Undoes the last import, keeping anything added or edited since. False when there is none. */
    suspend fun undoImport(): Boolean = withContext(Dispatchers.IO) {
        val undo = undoStore.load() ?: return@withContext false
        val plan = userDatabase.withTransaction {
            val noteRows = userDatabase.noteDao().all().mapNotNull { row -> toBackup(row)?.let { row.id to it } }
            val plan = undo.plan(currentHighlights(), noteRows.map { it.second })
            val highlightDao = userDatabase.highlightDao()
            highlightDao.upsert(plan.highlightsToRestore.map(::toEntity))
            plan.highlightsToDelete.forEach { highlightDao.delete(it.book, it.chapter, listOf(it.verse)) }
            noteRows.filter { it.second in plan.notesToDelete }.forEach { userDatabase.noteDao().delete(it.first) }
            plan
        }
        plan.settings?.let { old ->
            // Restoring only adds voice choices, so remove the ones the import brought in.
            (settings.initial().tts.voices.keys - old.tts.voices.keys).forEach { settings.setTtsVoice(it, null) }
            restoreSettings(old)
        }
        undoStore.clear()
        true
    }

    private suspend fun restoreSettings(value: AppSettings) {
        settings.restorePreferences(value)
        AppIconManager.apply(context, value.appIcon)
    }

    private suspend fun currentHighlights(): List<HighlightBackup> =
        userDatabase.highlightDao().all().map { HighlightBackup(it.book, it.chapter, it.verse, it.color, it.updatedAt) }

    private suspend fun currentNotes(): List<NoteBackup> = userDatabase.noteDao().all().mapNotNull(::toBackup)

    private fun toEntity(h: HighlightBackup) = HighlightEntity(h.book, h.chapter, h.verse, h.color, h.updatedAt)

    private fun toBackup(n: NoteEntity): NoteBackup? {
        val verses = NoteVerses.decode(n.verses)
        return if (verses.isEmpty()) null else NoteBackup(n.book, n.chapter, verses, n.text, n.createdAt, n.updatedAt)
    }
}
