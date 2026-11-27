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
    val exporting: Boolean = false
)

/** V10: theme, backup and the message of the last action (prices live in [PricesViewModel]). */
@HiltViewModel
class ConfigurationViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: AppPreferencesRepository,
    private val backup: BackupRepository
) : ViewModel() {

    private val message = MutableStateFlow<Int?>(null)
    private val exporting = MutableStateFlow(false)

    val uiState: StateFlow<ConfigurationUiState> = combine(
        preferences.themeMode, preferences.lastBackupMillis, message, exporting
    ) { theme, last, msg, busy ->
        ConfigurationUiState(theme, last?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toIso() }, msg, busy)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfigurationUiState(preferences.themeMode.value))

    fun setTheme(mode: ThemeMode) = preferences.setThemeMode(mode)

    fun messageShown() {
        message.value = null
    }

    /** Copies the database to the document the user picked with SAF. */
    fun exportBackup(destination: Uri?) {
        if (destination == null) return
        viewModelScope.launch {
            exporting.value = true
            message.value = try {
                atLeast {
                    val out = context.contentResolver.openOutputStream(destination, "w") ?: error("no stream")
                    out.use { backup.exportTo(it) }
                }
                R.string.settings_backup_done
            } catch (e: Exception) {
                R.string.settings_backup_failed
            }
            exporting.value = false
        }
    }
}
