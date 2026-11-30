package com.example.biblia.data.repository

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.biblia.domain.backup.AutoBackupConfig
import com.example.biblia.domain.backup.AutoBackupProblem
import com.example.biblia.domain.backup.BackupFrequency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Automatic backup choices and status, in the same DataStore as the other
 * settings (see [SettingsRepository.autoBackup]). Device state: never exported.
 */
class AutoBackupSettings internal constructor(private val context: Context) {

    private object Keys {
        val FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val KEEP = intPreferencesKey("auto_backup_keep")
        val FOLDER = stringPreferencesKey("auto_backup_folder")
        val FOLDER_NAME = stringPreferencesKey("auto_backup_folder_name")
        val LAST_AT = longPreferencesKey("auto_backup_last_at")
        val LAST_FINGERPRINT = stringPreferencesKey("auto_backup_last_fingerprint")
        val LAST_FILE = stringPreferencesKey("auto_backup_last_file")
        val PROBLEM = stringPreferencesKey("auto_backup_problem")
        val INSTALL_ID = stringPreferencesKey("auto_backup_install_id")
    }

    val config: Flow<AutoBackupConfig> = context.settingsStore.data.map { p ->
        AutoBackupConfig(
            frequency = BackupFrequency.entries.firstOrNull { it.name == p[Keys.FREQUENCY] } ?: BackupFrequency.OFF,
            keep = p[Keys.KEEP]?.takeIf { it in AutoBackupConfig.KEEP_CHOICES } ?: AutoBackupConfig.DEFAULT_KEEP,
            folder = p[Keys.FOLDER],
            folderName = p[Keys.FOLDER_NAME].orEmpty(),
            lastAt = p[Keys.LAST_AT] ?: 0,
            lastFingerprint = p[Keys.LAST_FINGERPRINT],
            lastFile = p[Keys.LAST_FILE],
            problem = AutoBackupProblem.entries.firstOrNull { it.name == p[Keys.PROBLEM] },
        )
    }.distinctUntilChanged()

    suspend fun current(): AutoBackupConfig = config.first()

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.settingsStore.edit { block(it) }
    }

    suspend fun setFrequency(value: BackupFrequency) = edit { it[Keys.FREQUENCY] = value.name }
    suspend fun setKeep(value: Int) = edit { it[Keys.KEEP] = value }

    /** A different folder starts over: its first backup is due right away. */
    suspend fun setFolder(uri: String, name: String) = edit {
        if (it[Keys.FOLDER] != uri) {
            it.remove(Keys.LAST_AT)
            it.remove(Keys.LAST_FINGERPRINT)
            it.remove(Keys.LAST_FILE)
        }
        it[Keys.FOLDER] = uri
        it[Keys.FOLDER_NAME] = name
        it.remove(Keys.PROBLEM)
    }

    suspend fun setSaved(at: Long, fingerprint: String, file: String) = edit {
        it[Keys.LAST_AT] = at
        it[Keys.LAST_FINGERPRINT] = fingerprint
        it[Keys.LAST_FILE] = file
        it.remove(Keys.PROBLEM)
    }

    suspend fun setProblem(value: AutoBackupProblem?) = edit {
        if (value == null) it.remove(Keys.PROBLEM) else it[Keys.PROBLEM] = value.name
    }

    /** Random id in this install's file names, so it only ever deletes its own backups. */
    suspend fun installId(): String {
        edit { if (it[Keys.INSTALL_ID] == null) it[Keys.INSTALL_ID] = UUID.randomUUID().toString().take(8) }
        return context.settingsStore.data.first()[Keys.INSTALL_ID]!!
    }
}
