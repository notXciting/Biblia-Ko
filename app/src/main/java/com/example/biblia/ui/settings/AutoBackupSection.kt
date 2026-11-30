@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.biblia.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.biblia.R
import com.example.biblia.data.backup.AutoBackupOutcome
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.backup.AutoBackupConfig
import com.example.biblia.domain.backup.BackupFrequency

/**
 * Automatic backup: how often, which folder, how many to keep, its status,
 * "Back up now" and the restore list. [onRestore] gets the chosen backup.
 */
@Composable
fun AutoBackupSection(container: AppContainer, restoreEnabled: Boolean, onRestore: (Uri) -> Unit) {
    val vm: AutoBackupViewModel = viewModel(factory = viewModelFactory { initializer { AutoBackupViewModel(container) } })
    val context = LocalContext.current
    val loaded by vm.config.collectAsStateWithLifecycle()
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { vm.setFolder(it) }
    LifecycleResumeEffect(Unit) {
        vm.checkFolder()
        onPauseOrDispose { }
    }

    val outcome = vm.outcome
    val message = outcome?.let { stringResource(outcomeText(it)) }
    LaunchedEffect(outcome) {
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            vm.consumeOutcome()
        }
    }

    val config = loaded ?: return
    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.auto_backup_title))
        Hint(stringResource(R.string.auto_backup_hint))
        ChipRow {
            BackupFrequency.entries.forEach { value ->
                FilterChip(
                    selected = config.frequency == value,
                    onClick = {
                        vm.setFrequency(value)
                        // Turning it on needs a folder: ask for it right away.
                        if (value != BackupFrequency.OFF && config.folder == null) folderPicker.launch(null)
                    },
                    label = { Text(stringResource(frequencyLabel(value))) },
                )
            }
        }
        BackupFolderRow(config, enabled = !vm.busy, onClick = { folderPicker.launch(null) })
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.auto_backup_keep),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Hint(stringResource(R.string.auto_backup_keep_hint))
        ChipRow {
            AutoBackupConfig.KEEP_CHOICES.forEach { count ->
                FilterChip(selected = config.keep == count, onClick = { vm.setKeep(count) }, label = { Text(count.toString()) })
            }
        }
        AutoBackupStatus(config)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val ready = config.folder != null && !vm.busy
            BackupButton(Icons.Outlined.Backup, stringResource(R.string.auto_backup_now), ready, filled = true,
                modifier = Modifier.weight(1f)) { vm.backUpNow() }
            BackupButton(Icons.Outlined.History, stringResource(R.string.backup_restore), ready && restoreEnabled, filled = false,
                modifier = Modifier.weight(1f)) { vm.openList() }
        }
    }

    vm.list?.let { state ->
        BackupListSheet(
            state = state,
            onPick = { item ->
                vm.closeList()
                onRestore(Uri.parse(item.uri))
            },
            onDismiss = vm::closeList,
        )
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) { content() }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

internal fun frequencyLabel(value: BackupFrequency): Int = when (value) {
    BackupFrequency.OFF -> R.string.auto_backup_off
    BackupFrequency.ON_CHANGE -> R.string.auto_backup_on_change
    BackupFrequency.DAILY -> R.string.auto_backup_daily
    BackupFrequency.WEEKLY -> R.string.auto_backup_weekly
    BackupFrequency.MONTHLY -> R.string.auto_backup_monthly
}

private fun outcomeText(outcome: AutoBackupOutcome): Int = when (outcome) {
    AutoBackupOutcome.SAVED -> R.string.auto_backup_saved
    AutoBackupOutcome.UP_TO_DATE -> R.string.auto_backup_up_to_date
    AutoBackupOutcome.NOTHING_TO_SAVE -> R.string.auto_backup_nothing
    AutoBackupOutcome.FAILED -> R.string.auto_backup_failed
}
