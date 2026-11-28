package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Small app-level preferences: the chosen theme and the date of the last backup. */
interface AppPreferencesRepository {
    val themeMode: StateFlow<ThemeMode>
    fun setThemeMode(mode: ThemeMode)

    /** Epoch millis of the last exported backup, null if none. */
    val lastBackupMillis: StateFlow<Long?>
    fun setLastBackupMillis(millis: Long)

    /** Avatar the user chose for each collector id (local only; absent = none chosen). */
    val collectorAvatars: StateFlow<Map<Int, CollectorAvatar>>
    fun setCollectorAvatar(collectorId: Int, avatar: CollectorAvatar)
    fun clearCollectorAvatar(collectorId: Int)
    /** Forgets every chosen avatar: after a reset or a restore the collector ids no longer match. */
    fun clearCollectorAvatars()
}
