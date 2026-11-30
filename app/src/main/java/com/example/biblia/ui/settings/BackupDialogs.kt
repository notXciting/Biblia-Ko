package com.example.biblia.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.biblia.R
import com.example.biblia.domain.backup.BackupData
import com.example.biblia.ui.KeepAppLocale

/** What the file contains, and that importing only adds (nothing is deleted). */
@Composable
internal fun ImportConfirmDialog(data: BackupData, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.SettingsBackupRestore, contentDescription = null) },
        title = { KeepAppLocale { Text(stringResource(R.string.backup_import_title)) } },
        text = {
            KeepAppLocale {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Only mention settings when the file has them (they are optional in the format).
                    Text(
                        stringResource(
                            if (data.settings != null) R.string.backup_import_contents else R.string.backup_import_contents_no_settings,
                            data.highlights.size, data.notes.size,
                        ),
                    )
                    if (data.exportedAt > 0) {
                        Text(
                            stringResource(R.string.backup_import_date, formatBackupTime(data.exportedAt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(
                            if (data.settings != null) R.string.backup_import_merge_note else R.string.backup_import_merge_note_no_settings,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            KeepAppLocale { TextButton(onClick = onConfirm) { Text(stringResource(R.string.backup_import_confirm)) } }
        },
        dismissButton = {
            KeepAppLocale { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
        },
    )
}

@Composable
internal fun backupMessageText(message: BackupMessage): String = when (message) {
    is BackupMessage.Exported -> stringResource(R.string.backup_exported, message.highlights, message.notes)
    is BackupMessage.Imported -> stringResource(
        if (message.result.settingsApplied) R.string.backup_imported else R.string.backup_imported_no_settings,
        message.result.highlightsAdded, message.result.notesAdded,
    )
    BackupMessage.Undone -> stringResource(R.string.backup_undone)
    BackupMessage.NotABackup -> stringResource(R.string.backup_not_a_backup)
    BackupMessage.Failed -> stringResource(R.string.backup_failed)
}

/** The last import, with "Undo" (asks first). Shown until it is undone or replaced by a newer import. */
@Composable
internal fun UndoImportCard(importedAt: Long, enabled: Boolean, onUndo: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val time = formatBackupTime(importedAt)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Text(
                text = stringResource(R.string.backup_undo_last, time),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { confirm = true }, enabled = enabled) { Text(stringResource(R.string.backup_undo)) }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { KeepAppLocale { Text(stringResource(R.string.backup_undo_title)) } },
            text = { KeepAppLocale { Text(stringResource(R.string.backup_undo_text, time)) } },
            confirmButton = {
                KeepAppLocale {
                    TextButton(onClick = {
                        confirm = false
                        onUndo()
                    }) { Text(stringResource(R.string.backup_undo)) }
                }
            },
            dismissButton = {
                KeepAppLocale { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.action_cancel)) } }
            },
        )
    }
}
