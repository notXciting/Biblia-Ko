package com.example.biblia.domain.backup

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** How often the app backs up by itself; [days] = calendar days between backups. */
enum class BackupFrequency(val days: Int) { OFF(0), ON_CHANGE(0), DAILY(1), WEEKLY(7), MONTHLY(30) }

/** Why the last automatic backup failed (shown until one succeeds). */
enum class AutoBackupProblem { FOLDER, WRITE }

/**
 * Automatic backup on THIS phone. Deliberately not part of AppSettings or the
 * backup file: the folder only exists here, and importing an older file must
 * never switch automatic backup off.
 */
data class AutoBackupConfig(
    val frequency: BackupFrequency = BackupFrequency.OFF,
    val keep: Int = DEFAULT_KEEP,
    /** Tree URI from the system folder picker, and its name for display. */
    val folder: String? = null,
    val folderName: String = "",
    val lastAt: Long = 0,
    /** Content and file of the last backup, to skip it when nothing changed. */
    val lastFingerprint: String? = null,
    val lastFile: String? = null,
    val problem: AutoBackupProblem? = null,
) {
    val enabled: Boolean get() = frequency != BackupFrequency.OFF
    val needsAttention: Boolean get() = enabled && (folder == null || problem != null)

    companion object {
        const val DEFAULT_KEEP = 3
        val KEEP_CHOICES = listOf(1, 3, 5)
    }
}

object AutoBackupRules {

    private const val DAY_MS = 86_400_000L

    /** Calendar days, not exact hours, so "daily" doesn't drift later each day. */
    fun isDue(config: AutoBackupConfig, now: Long, zone: TimeZone = TimeZone.getDefault()): Boolean {
        if (!config.enabled || config.folder == null) return false
        // First backup, or the phone's clock was moved back.
        if (config.lastAt <= 0 || now < config.lastAt) return true
        return localDay(now, zone) - localDay(config.lastAt, zone) >= config.frequency.days
    }

    private fun localDay(time: Long, zone: TimeZone): Long = (time + zone.getOffset(time)) / DAY_MS

    /** An empty app (e.g. just reinstalled) has nothing worth backing up. */
    fun isEmpty(data: BackupData): Boolean = data.highlights.isEmpty() && data.notes.isEmpty()

    /** Same content = same fingerprint, whatever the export time, app version or row order. */
    fun fingerprint(data: BackupData): String {
        val stable = data.copy(
            exportedAt = 0,
            appVersion = "",
            highlights = data.highlights.sortedWith(compareBy({ it.book }, { it.chapter }, { it.verse })),
            notes = data.notes.sortedWith(
                compareBy({ it.book }, { it.chapter }, { it.verses.sorted().joinToString() }, { it.createdAt }, { it.text }),
            ),
        )
        val digest = MessageDigest.getInstance("SHA-256").digest(BackupCodec.encode(stable).toByteArray())
        return digest.joinToString("") { "%02x".format(Locale.US, it) }
    }

    /** "BibliaKo-auto-1a2b3c4d-20261130-141500.json"; the name sorts by time. */
    fun fileName(installId: String, now: Long, zone: TimeZone = TimeZone.getDefault()): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).apply { timeZone = zone }.format(Date(now))
        return ownPrefix(installId) + stamp + ".json"
    }

    /** Only files this install wrote; never exports, or backups from another install or phone. */
    fun isOwn(name: String, installId: String): Boolean {
        val prefix = ownPrefix(installId)
        return name.startsWith(prefix) && STAMP.matches(name.removePrefix(prefix))
    }

    /** Files the restore list should look at: automatic backups and manual exports. */
    fun isCandidate(name: String): Boolean = name.startsWith("BibliaKo-") && name.endsWith(".json", ignoreCase = true)

    private val STAMP = Regex("""\d{8}-\d{6}\.json""")

    private fun ownPrefix(installId: String) = "BibliaKo-auto-$installId-"
}
