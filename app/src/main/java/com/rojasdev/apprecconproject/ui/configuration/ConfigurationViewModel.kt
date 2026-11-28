package com.rojasdev.apprecconproject.ui.configuration

import com.rojasdev.apprecconproject.ui.common.atLeast
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.toIso
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.ThemeMode
import com.rojasdev.apprecconproject.domain.model.BackupCheck
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import com.rojasdev.apprecconproject.domain.repository.BackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class ConfigurationUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** "yyyy-MM-dd" of the last backup, null if none. */
    val lastBackupDate: String? = null,
    @StringRes val message: Int? = null,
    /** Label of the loading overlay while a backup, restore or delete runs; null when idle. */
    @StringRes val busy: Int? = null,
    /** One-shot: everything was deleted, so the app goes back to the first-run flow. */
    val dataDeleted: Boolean = false
)

/** V10: theme, backup and the message of the last action (prices live in [PricesViewModel]). */
@HiltViewModel
class ConfigurationViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: AppPreferencesRepository,
    private val backup: BackupRepository
) : ViewModel() {

    private val message = MutableStateFlow<Int?>(null)
    private val busy = MutableStateFlow<Int?>(null)
    private val dataDeleted = MutableStateFlow(false)

    val uiState: StateFlow<ConfigurationUiState> = combine(
        preferences.themeMode, preferences.lastBackupMillis, message, busy, dataDeleted
    ) { theme, last, msg, working, deleted ->
        ConfigurationUiState(theme, last?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toIso() }, msg, working, deleted)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfigurationUiState(preferences.themeMode.value))

    fun setTheme(mode: ThemeMode) = preferences.setThemeMode(mode)

    fun messageShown() {
        message.value = null
    }

    /** Copies the database to the document the user picked with SAF. */
    fun exportBackup(destination: Uri?) {
        if (destination == null) return
        viewModelScope.launch {
            busy.value = R.string.settings_backup_saving
            message.value = try {
                atLeast {
                    val out = context.contentResolver.openOutputStream(destination, "w") ?: error("no stream")
                    out.use { backup.exportTo(it) }
                }
                R.string.settings_backup_done
            } catch (e: Exception) {
                R.string.settings_backup_failed
            }
            busy.value = null
        }
    }

    /** Replaces the stored data with the backup the user picked; a refused file leaves everything as it was. */
    fun restoreBackup(source: Uri) {
        viewModelScope.launch {
            busy.value = R.string.settings_restore_working
            message.value = try {
                val check = atLeast {
                    val input = context.contentResolver.openInputStream(source) ?: error("no stream")
                    backup.restoreFrom(input)
                }
                when (check) {
                    BackupCheck.VALID -> R.string.settings_restore_done
                    BackupCheck.NOT_RECCON -> R.string.settings_restore_invalid
                    BackupCheck.DAMAGED -> R.string.settings_restore_damaged
                    BackupCheck.NEWER_VERSION -> R.string.settings_restore_newer
                }
            } catch (e: Exception) {
                R.string.settings_restore_failed
            }
            busy.value = null
        }
    }

    /** First step of «Eliminar todo»: [onAllowed] runs only when nobody is owed money (legacy rule). */
    fun requestDeleteAll(onAllowed: () -> Unit) {
        viewModelScope.launch {
            if (backup.canDeleteAll()) onAllowed() else message.value = R.string.settings_delete_blocked
        }
    }

    /** Runs when the countdown reaches zero. The pending check is repeated: a payment may have changed meanwhile. */
    fun deleteAll() {
        viewModelScope.launch {
            if (!backup.canDeleteAll()) {
                message.value = R.string.settings_delete_blocked
                return@launch
            }
            busy.value = R.string.settings_delete_working
            try {
                atLeast { backup.deleteAll() }
                dataDeleted.value = true
            } catch (e: Exception) {
                message.value = R.string.settings_delete_failed // the transaction rolled back: nothing was deleted
            }
            busy.value = null
        }
    }

    fun deleteStopped() {
        message.value = R.string.settings_delete_stopped
    }
}
