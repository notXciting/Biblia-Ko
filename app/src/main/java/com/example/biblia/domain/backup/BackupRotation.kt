package com.example.biblia.domain.backup

/** One file in the backup folder; [id] is its document URI. */
data class BackupFile(val id: String, val name: String)

/** The backup folder. Every call throws when the folder or file can't be used. */
interface BackupFiles {
    fun list(): List<BackupFile>
    fun create(name: String): BackupFile
    fun write(id: String, text: String)
    fun read(id: String): String
    fun delete(id: String)
}

/**
 * Safe overwriting: an old backup is removed only AFTER the new one is written
 * and read back intact. A failed save removes its own partial file and leaves
 * every older backup alone.
 */
object BackupRotation {

    fun save(files: BackupFiles, installId: String, name: String, text: String, keep: Int): BackupFile {
        val saved = files.create(name)
        try {
            files.write(saved.id, text)
            check(files.read(saved.id) == text) { "The backup was not saved correctly" }
        } catch (e: Exception) {
            runCatching { files.delete(saved.id) }
            throw e
        }
        // The new backup is safe: failing to clean up is not a failed backup.
        runCatching { prune(files, installId, saved, keep) }
        return saved
    }

    /**
     * Keeps [saved] (even if the clock makes it look old) and the newest
     * readable ones up to [keep]. A damaged file doesn't count as a backup.
     */
    private fun prune(files: BackupFiles, installId: String, saved: BackupFile, keep: Int) {
        var kept = 1
        files.list()
            .filter { it.id != saved.id && AutoBackupRules.isOwn(it.name, installId) }
            .sortedByDescending { it.name }
            .forEach { file ->
                if (kept >= keep) {
                    runCatching { files.delete(file.id) }
                } else if (runCatching { BackupCodec.decode(files.read(file.id)) }.isSuccess) {
                    kept++
                }
            }
    }
}
