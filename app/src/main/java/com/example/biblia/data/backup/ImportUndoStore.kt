package com.example.biblia.data.backup

import android.content.Context
import android.util.AtomicFile
import com.example.biblia.domain.backup.ImportUndo
import java.io.File

/** The undo copy of the last import, in app-private storage. Call on IO. */
class ImportUndoStore(context: Context) {

    private val file = AtomicFile(File(context.noBackupFilesDir, "import_undo.json"))

    fun load(): ImportUndo? =
        runCatching { file.readFully().toString(Charsets.UTF_8) }.getOrNull()?.let(ImportUndo::decode)

    /** All or nothing: a failed write keeps the previous copy and throws. */
    fun save(undo: ImportUndo) {
        val out = file.startWrite()
        try {
            out.write(undo.encode().toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    fun clear() = file.delete()
}
