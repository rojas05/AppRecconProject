package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Small app-level preferences: the chosen theme and the date of the last backup. */
interface AppPreferencesRepository {
    val themeMode: StateFlow<ThemeMode>
    fun setThemeMode(mode: ThemeMode)

    /** Epoch millis of the last exported backup, null if none. */
    val lastBackupMillis: StateFlow<Long?>
    fun setLastBackupMillis(millis: Long)
}
