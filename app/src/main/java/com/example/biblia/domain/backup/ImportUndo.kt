package com.example.biblia.domain.backup

import com.example.biblia.domain.model.AppSettings
import org.json.JSONObject

/**
 * Saved just before an import: [before] is a full copy of the user's data, and
 * [added] is exactly what that import is about to write.
 */
data class ImportUndo(val importedAt: Long, val before: BackupData, val added: BackupData) {

    /** What to change to undo the import. */
    data class Plan(
        val highlightsToRestore: List<HighlightBackup>,
        val highlightsToDelete: List<HighlightBackup>,
        val notesToDelete: Set<NoteBackup>,
        val settings: AppSettings?,
    )

    /**
     * Touches only imported items that are still as imported. Anything the
     * user added or edited since (it has a new updatedAt) is kept.
     */
    fun plan(highlights: List<HighlightBackup>, notes: List<NoteBackup>): Plan {
        val now = highlights.toSet()
        val old = before.highlights.associateBy { Triple(it.book, it.chapter, it.verse) }
        val (replaced, new) = added.highlights.filter { it in now }
            .partition { Triple(it.book, it.chapter, it.verse) in old }
        return Plan(
            highlightsToRestore = replaced.map { old.getValue(Triple(it.book, it.chapter, it.verse)) },
            highlightsToDelete = new,
            notesToDelete = added.notes.toSet().intersect(notes.toSet()),
            settings = if (added.settings != null) before.settings else null,
        )
    }

    fun encode(): String = JSONObject()
        .put("importedAt", importedAt)
        .put("before", BackupCodec.encode(before))
        .put("added", BackupCodec.encode(added))
        .toString()

    companion object {
        /** Null when [raw] isn't a readable undo file. */
        fun decode(raw: String): ImportUndo? = runCatching {
            val o = JSONObject(raw)
            ImportUndo(
                importedAt = o.getLong("importedAt"),
                before = BackupCodec.decode(o.getString("before")),
                added = BackupCodec.decode(o.getString("added")),
            )
        }.getOrNull()

        /** True when an import would change nothing, so an earlier undo stays available. */
        fun isNoOp(before: BackupData, added: BackupData): Boolean {
            if (added.highlights.isNotEmpty() || added.notes.isNotEmpty()) return false
            val restored = added.settings ?: return true
            val blank = BackupData(0, "", null, emptyList(), emptyList())
            return AutoBackupRules.fingerprint(blank.copy(settings = restored)) ==
                AutoBackupRules.fingerprint(blank.copy(settings = before.settings))
        }
    }
}
