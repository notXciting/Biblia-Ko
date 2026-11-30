@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.biblia.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.biblia.R
import com.example.biblia.data.backup.BackupListItem
import com.example.biblia.domain.backup.AutoBackupConfig
import com.example.biblia.domain.backup.AutoBackupProblem
import com.example.biblia.ui.KeepAppLocale
import java.text.DateFormat
import java.util.Date

/** The chosen folder (tap to choose or change it). */
@Composable
internal fun BackupFolderRow(config: AutoBackupConfig, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Icon(Icons.Outlined.Folder, contentDescription = null, tint = colors.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (config.folder == null) stringResource(R.string.auto_backup_choose_folder) else config.folderName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(
                        if (config.folder == null) R.string.auto_backup_folder_hint else R.string.auto_backup_change_folder,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

/** The last backup, plus a warning when backups can't be saved. */
@Composable
internal fun AutoBackupStatus(config: AutoBackupConfig) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = if (config.lastAt > 0) stringResource(R.string.auto_backup_last, formatBackupTime(config.lastAt))
            else stringResource(R.string.auto_backup_none_yet),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
        )
        val warning = when {
            config.problem == AutoBackupProblem.FOLDER -> R.string.auto_backup_problem_folder
            config.problem == AutoBackupProblem.WRITE -> R.string.auto_backup_problem_write
            config.needsAttention -> R.string.auto_backup_needs_folder
            else -> null
        }
        if (warning != null) {
            Surface(shape = RoundedCornerShape(12.dp), color = colors.errorContainer, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.onErrorContainer)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(warning), style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                }
            }
        }
    }
}

/** Every readable backup in the folder by date, with what it contains. */
@Composable
internal fun BackupListSheet(state: BackupListState, onPick: (BackupListItem) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        KeepAppLocale {
            Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                Text(
                    text = stringResource(R.string.backup_list_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                when {
                    state is BackupListState.Loaded && state.items.isNotEmpty() -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.items, key = { it.uri }) { item -> BackupRow(item, onClick = { onPick(item) }) }
                    }
                    state is BackupListState.Loading ->
                        CircularProgressIndicator(Modifier.padding(32.dp).align(Alignment.CenterHorizontally))
                    else -> Text(
                        text = stringResource(
                            if (state is BackupListState.Failed) R.string.auto_backup_problem_folder else R.string.backup_list_empty,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupRow(item: BackupListItem, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = colors.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(formatBackupTime(item.exportedAt), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(
                text = stringResource(R.string.backup_list_counts, item.highlights, item.notes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Date and time in the app's UI language (there can be several backups a day). */
@Composable
internal fun formatBackupTime(time: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(time, locale) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(time))
    }
}
