package com.example.biblia.ui.settings

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.biblia.data.backup.AutoBackupOutcome
import com.example.biblia.data.backup.BackupListItem
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.backup.AutoBackupConfig
import com.example.biblia.domain.backup.BackupFrequency
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The restore list while it is open. */
sealed interface BackupListState {
    data object Loading : BackupListState
    data object Failed : BackupListState
    data class Loaded(val items: List<BackupListItem>) : BackupListState
}

/** Settings > Backup: automatic backup choices, "Back up now" and the restore list. */
class AutoBackupViewModel(container: AppContainer) : ViewModel() {

    private val manager = container.autoBackup
    private val settings = container.settingsRepository.autoBackup

    /** null until the saved choices have loaded. */
    val config: StateFlow<AutoBackupConfig?> =
        settings.config.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var busy by mutableStateOf(false); private set
    /** Result of "Back up now" (or of choosing a folder), shown once. */
    var outcome by mutableStateOf<AutoBackupOutcome?>(null); private set
    /** null = the restore list is closed. */
    var list by mutableStateOf<BackupListState?>(null); private set

    fun checkFolder() {
        viewModelScope.launch { attempt { manager.checkFolder() } }
    }

    fun setFrequency(value: BackupFrequency) {
        viewModelScope.launch {
            settings.setFrequency(value)
            attempt { manager.runIfDue() }
        }
    }

    fun setKeep(value: Int) { viewModelScope.launch { settings.setKeep(value) } }

    /** Saves the folder and, when automatic backup is on, makes its first backup right away. */
    fun setFolder(uri: Uri?) {
        uri ?: return
        work {
            manager.setFolder(uri)
            manager.runIfDue()
        }
    }

    fun backUpNow() = work { manager.backUpNow() }

    fun openList() {
        list = BackupListState.Loading
        viewModelScope.launch {
            val items = attempt { manager.list() }
            // Closed while it was loading: stay closed.
            if (list != null) list = items?.let { BackupListState.Loaded(it) } ?: BackupListState.Failed
        }
    }

    fun closeList() { list = null }

    fun consumeOutcome() { outcome = null }

    private fun work(block: suspend () -> AutoBackupOutcome?) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                outcome = block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                outcome = AutoBackupOutcome.FAILED
            } finally {
                busy = false
            }
        }
    }

    /** null when [block] fails. */
    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
