package com.example.biblia

import com.example.biblia.domain.backup.AutoBackupConfig
import com.example.biblia.domain.backup.AutoBackupRules
import com.example.biblia.domain.backup.BackupCodec
import com.example.biblia.domain.backup.BackupData
import com.example.biblia.domain.backup.BackupFile
import com.example.biblia.domain.backup.BackupFiles
import com.example.biblia.domain.backup.BackupFrequency
import com.example.biblia.domain.backup.BackupRotation
import com.example.biblia.domain.backup.HighlightBackup
import com.example.biblia.domain.backup.NoteBackup
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.TimeZone

class AutoBackupTest {

    private val manila = TimeZone.getTimeZone("Asia/Manila")
    private val hour = 3_600_000L
    private val midnight = 1_764_000_000_000L.let { it - (it + 8 * hour) % (24 * hour) } // 00:00 in Manila
    private val data = BackupData(
        5, "4.1.0", AppSettings(),
        listOf(HighlightBackup(43, 3, 16, "YELLOW", 100), HighlightBackup(1, 1, 1, "BLUE", 90)),
        listOf(NoteBackup(43, 3, setOf(16, 17), "a", 50, 60), NoteBackup(1, 1, setOf(1), "b", 51, 61)),
    )
    private val valid = BackupCodec.encode(data)

    private fun config(frequency: BackupFrequency, lastAt: Long) =
        AutoBackupConfig(frequency = frequency, folder = "content://tree", lastAt = lastAt)

    private fun due(frequency: BackupFrequency, lastAt: Long, now: Long) =
        AutoBackupRules.isDue(config(frequency, lastAt), now, manila)

    @Test
    fun scheduleUsesCalendarDays() {
        val lateEvening = midnight + 23 * hour
        assertFalse(due(BackupFrequency.DAILY, midnight + hour, lateEvening))
        assertTrue(due(BackupFrequency.DAILY, lateEvening, lateEvening + 2 * hour)) // a new day, only 2 hours later
        assertFalse(due(BackupFrequency.WEEKLY, midnight, midnight + 6 * 24 * hour))
        assertTrue(due(BackupFrequency.WEEKLY, midnight, midnight + 7 * 24 * hour))
        assertFalse(due(BackupFrequency.MONTHLY, midnight, midnight + 29 * 24 * hour))
        assertTrue(due(BackupFrequency.MONTHLY, midnight, midnight + 30 * 24 * hour))
        assertTrue(due(BackupFrequency.ON_CHANGE, midnight, midnight + 1))
    }

    @Test
    fun offOrNoFolderNeverRunsButFirstBackupAndClockChangeDo() {
        assertFalse(due(BackupFrequency.OFF, 0, midnight))
        assertFalse(AutoBackupRules.isDue(AutoBackupConfig(frequency = BackupFrequency.DAILY), midnight, manila))
        assertTrue(due(BackupFrequency.MONTHLY, 0, midnight))
        assertTrue(due(BackupFrequency.MONTHLY, midnight + hour, midnight))
        assertTrue(AutoBackupConfig(frequency = BackupFrequency.DAILY).needsAttention)
        assertFalse(AutoBackupConfig().needsAttention)
    }

    @Test
    fun fingerprintChangesOnlyWithTheContent() {
        val same = data.copy(
            exportedAt = 999, appVersion = "9", highlights = data.highlights.reversed(), notes = data.notes.reversed(),
        )
        val original = AutoBackupRules.fingerprint(data)
        assertEquals(original, AutoBackupRules.fingerprint(same))
        assertNotEquals(original, AutoBackupRules.fingerprint(data.copy(notes = data.notes.take(1))))
        assertNotEquals(original, AutoBackupRules.fingerprint(data.copy(settings = AppSettings(themeMode = ThemeMode.PAPER))))
        assertTrue(AutoBackupRules.isEmpty(data.copy(highlights = emptyList(), notes = emptyList())))
        assertFalse(AutoBackupRules.isEmpty(data.copy(highlights = emptyList())))
    }

    @Test
    fun onlyThisInstallsAutomaticBackupsAreItsOwn() {
        val name = AutoBackupRules.fileName("1a2b3c4d", midnight + hour, manila)
        assertTrue(name, Regex("""BibliaKo-auto-1a2b3c4d-\d{8}-010000\.json""").matches(name))
        assertTrue(AutoBackupRules.isOwn(name, "1a2b3c4d"))
        assertFalse(AutoBackupRules.isOwn(name, "ffffffff"))
        assertFalse(AutoBackupRules.isOwn("BibliaKo-backup-2026-11-30.json", "1a2b3c4d"))
        assertFalse(AutoBackupRules.isOwn(name.replace(".json", " (copy).json"), "1a2b3c4d"))
        assertTrue(AutoBackupRules.isCandidate(name))
        assertTrue(AutoBackupRules.isCandidate("BibliaKo-backup-2026-11-30.json"))
        assertFalse(AutoBackupRules.isCandidate("vacation.json"))
    }

    /** In-memory folder (id = name) that can fail or cut off writes. */
    private inner class FakeFolder(vararg names: String) : BackupFiles {
        val files = names.associateWith { valid }.toMutableMap()
        var failWrite = false
        var truncate = false
        var failList = false

        override fun list() = if (failList) throw IOException("list") else files.keys.map { BackupFile(it, it) }
        override fun create(name: String) = BackupFile(name, name).also { files[name] = "" }
        override fun write(id: String, text: String) {
            files[id] = text.take(10)
            if (failWrite) throw IOException("storage full")
            if (!truncate) files[id] = text
        }
        override fun read(id: String) = files.getValue(id)
        override fun delete(id: String) { files.remove(id) }
    }

    private fun own(day: Int) = "BibliaKo-auto-me-202611%02d-080000.json".format(day)

    private fun save(folder: FakeFolder, day: Int, keep: Int) = BackupRotation.save(folder, "me", own(day), valid, keep)

    @Test
    fun keepsTheNewestAndNeverTouchesOtherFiles() {
        val others = arrayOf("BibliaKo-auto-old-20250101-080000.json", "BibliaKo-backup-2025-01-01.json", "photo.jpg")
        val folder = FakeFolder(own(1), own(2), own(3), *others)
        save(folder, 4, keep = 3)
        assertEquals(setOf(own(2), own(3), own(4), *others), folder.files.keys)
        save(folder, 5, keep = 1)
        assertEquals(setOf(own(5), *others), folder.files.keys)
    }

    @Test
    fun failedOrIncompleteSaveKeepsEveryOldBackup() {
        val breaks = listOf<(FakeFolder) -> Unit>({ it.failWrite = true }, { it.truncate = true })
        for (breakIt in breaks) {
            val folder = FakeFolder(own(1)).also(breakIt)
            assertTrue(runCatching { save(folder, 2, keep = 1) }.isFailure)
            assertEquals(mapOf(own(1) to valid), folder.files)
        }
    }

    @Test
    fun newBackupSurvivesAWrongClockAndDamagedFilesDoNotCount() {
        val clock = FakeFolder(own(20), own(21))
        save(clock, 1, keep = 2) // the clock went back: the new file looks oldest
        assertEquals(setOf(own(1), own(21)), clock.files.keys)

        val damaged = FakeFolder(own(1), own(2))
        damaged.files[own(2)] = valid.take(20)
        save(damaged, 3, keep = 2)
        assertTrue("the good backup is kept", own(1) in damaged.files)

        val cleanup = FakeFolder(own(1)).apply { failList = true }
        assertEquals(own(2), save(cleanup, 2, keep = 1).id) // still a successful backup
    }
}
