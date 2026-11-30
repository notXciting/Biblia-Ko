package com.example.biblia

import com.example.biblia.domain.backup.BackupData
import com.example.biblia.domain.backup.HighlightBackup
import com.example.biblia.domain.backup.ImportUndo
import com.example.biblia.domain.backup.NoteBackup
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportUndoTest {

    private val oldMark = HighlightBackup(43, 3, 16, "YELLOW", 100)
    private val oldNote = NoteBackup(1, 1, setOf(1), "mine", 10, 10)
    private val recolored = HighlightBackup(43, 3, 16, "BLUE", 200)
    private val newMark = HighlightBackup(1, 1, 1, "GREEN", 200)
    private val newNote = NoteBackup(43, 3, setOf(16, 17), "imported", 20, 20)

    private val before = BackupData(1, "4.1.0", AppSettings(themeMode = ThemeMode.PAPER), listOf(oldMark), listOf(oldNote))
    private val added = BackupData(2, "4.0.0", AppSettings(themeMode = ThemeMode.DARK), listOf(recolored, newMark), listOf(newNote))
    private val undo = ImportUndo(500, before, added)

    @Test
    fun undoReversesExactlyWhatTheImportDid() {
        // Through the saved file, as in the app.
        val loaded = ImportUndo.decode(undo.encode())!!
        assertEquals(500L, loaded.importedAt)
        val plan = loaded.plan(listOf(recolored, newMark), listOf(oldNote, newNote))
        assertEquals(listOf(oldMark), plan.highlightsToRestore)
        assertEquals(listOf(newMark), plan.highlightsToDelete)
        assertEquals(setOf(newNote), plan.notesToDelete)
        assertEquals(ThemeMode.PAPER, plan.settings!!.themeMode)
    }

    @Test
    fun laterChangesAreKept() {
        val plan = undo.plan(
            highlights = listOf(recolored.copy(color = "PINK", updatedAt = 900), HighlightBackup(2, 2, 2, "BLUE", 900)),
            notes = listOf(oldNote, newNote.copy(text = "edited", updatedAt = 900), NoteBackup(2, 2, setOf(2), "later", 900, 900)),
        )
        assertTrue(plan.highlightsToRestore.isEmpty())
        assertTrue(plan.highlightsToDelete.isEmpty())
        assertTrue(plan.notesToDelete.isEmpty())
        assertNull(undo.copy(added = added.copy(settings = null)).plan(emptyList(), emptyList()).settings)
    }

    @Test
    fun importingTheSameFileAgainKeepsTheEarlierUndo() {
        val nothing = added.copy(highlights = emptyList(), notes = emptyList())
        assertTrue(ImportUndo.isNoOp(before.copy(settings = added.settings), nothing))
        assertTrue(ImportUndo.isNoOp(before, nothing.copy(settings = null)))
        assertFalse(ImportUndo.isNoOp(before, nothing)) // would change the settings
        assertFalse(ImportUndo.isNoOp(before, added))
    }

    @Test
    fun damagedUndoFileIsIgnored() {
        assertNull(ImportUndo.decode(""))
        assertNull(ImportUndo.decode(undo.encode().dropLast(30)))
    }
}
