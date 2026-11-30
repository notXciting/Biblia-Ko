package com.example.biblia.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.biblia.BuildConfig
import com.example.biblia.data.repository.AutoBackupSettings
import com.example.biblia.domain.backup.AutoBackupConfig
import com.example.biblia.domain.backup.AutoBackupProblem
import com.example.biblia.domain.backup.AutoBackupRules
import com.example.biblia.domain.backup.BackupCodec
import com.example.biblia.domain.backup.BackupRotation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class AutoBackupOutcome { SAVED, UP_TO_DATE, NOTHING_TO_SAVE, FAILED }

/** One readable backup in the folder, for the restore list. */
data class BackupListItem(val uri: String, val exportedAt: Long, val highlights: Int, val notes: Int)

/**
 * Automatic backup to a folder the user chose. User data only changes while
 * the app is in use, so checking when it opens and closes is enough: no
 * background service or permission. A missed backup runs at the next check.
 */
class AutoBackupManager(
    private val context: Context,
    private val settings: AutoBackupSettings,
    private val repo: BackupRepository,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()

    /** Waits so it never competes with startup. */
    fun onAppOpened() = checkAfter(OPEN_DELAY_MS)

    /** Waits for a note's last autosave (0.8 s after typing) to be written first. */
    fun onAppLeft() = checkAfter(LEAVE_DELAY_MS)

    private fun checkAfter(delayMs: Long) {
        scope.launch {
            delay(delayMs)
            runCatching { runIfDue() }
        }
    }

    /** Null when no backup is due. */
    suspend fun runIfDue(): AutoBackupOutcome? = locked { config ->
        if (AutoBackupRules.isDue(config, System.currentTimeMillis())) backUp(config) else null
    }

    suspend fun backUpNow(): AutoBackupOutcome = locked { backUp(it) }

    /** Keeps access to [uri] across restarts and drops the previous folder's. */
    suspend fun setFolder(uri: Uri): Unit = locked { old ->
        val access = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, access)
        settings.setFolder(uri.toString(), SafBackupFolder(context, uri).displayName())
        old.folder?.takeIf { it != uri.toString() }?.let {
            runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(it), access) }
        }
    }

    /** Updates the folder warning (called when the Backup page is shown). */
    suspend fun checkFolder(): Unit = locked { config ->
        val folder = config.folder
        if (folder != null) {
            val usable = SafBackupFolder(context, Uri.parse(folder)).isUsable()
            if (!usable) settings.setProblem(AutoBackupProblem.FOLDER)
            else if (config.problem == AutoBackupProblem.FOLDER) settings.setProblem(null)
        }
    }

    /** Readable backups in the folder, newest first. Damaged or unrelated files are left out. */
    suspend fun list(): List<BackupListItem> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(settings.current().folder ?: error("No backup folder"))
        val folder = SafBackupFolder(context, uri)
        check(folder.isUsable()) { "Backup folder unavailable" }
        folder.list()
            .filter { AutoBackupRules.isCandidate(it.name) }
            .mapNotNull { file ->
                runCatching { BackupCodec.decode(folder.read(file.id)) }.getOrNull()
                    ?.let { BackupListItem(file.id, it.exportedAt, it.highlights.size, it.notes.size) }
            }
            .sortedByDescending { it.exportedAt }
    }

    private suspend fun backUp(config: AutoBackupConfig): AutoBackupOutcome {
        val folder = SafBackupFolder(context, Uri.parse(config.folder ?: return AutoBackupOutcome.FAILED))
        return try {
            val data = repo.snapshot()
            val fingerprint = AutoBackupRules.fingerprint(data)
            when {
                !folder.isUsable() -> fail(AutoBackupProblem.FOLDER)
                AutoBackupRules.isEmpty(data) -> AutoBackupOutcome.NOTHING_TO_SAVE
                // Unchanged, and that backup is still there (the user may have deleted it).
                fingerprint == config.lastFingerprint && folder.list().any { it.id == config.lastFile } -> {
                    if (config.problem != null) settings.setProblem(null)
                    AutoBackupOutcome.UP_TO_DATE
                }
                else -> {
                    val installId = settings.installId()
                    val name = AutoBackupRules.fileName(installId, data.exportedAt)
                    val saved = BackupRotation.save(folder, installId, name, BackupCodec.encode(data), config.keep)
                    settings.setSaved(data.exportedAt, fingerprint, saved.id)
                    AutoBackupOutcome.SAVED
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.w("AUTO_BACKUP", "Backup failed", e)
            fail(if (folder.isUsable()) AutoBackupProblem.WRITE else AutoBackupProblem.FOLDER)
        }
    }

    private suspend fun fail(problem: AutoBackupProblem): AutoBackupOutcome {
        settings.setProblem(problem)
        return AutoBackupOutcome.FAILED
    }

    /** One operation at a time, on IO, with the settings as they are once it's our turn. */
    private suspend fun <T> locked(block: suspend (AutoBackupConfig) -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock { block(settings.current()) }
    }

    private companion object {
        const val OPEN_DELAY_MS = 3_000L
        const val LEAVE_DELAY_MS = 1_500L
    }
}
