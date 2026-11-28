package com.rojasdev.apprecconproject.data.repository

import android.content.Context
import androidx.core.content.edit
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.domain.model.ThemeMode
import com.rojasdev.apprecconproject.domain.model.decodeCollectorAvatars
import com.rojasdev.apprecconproject.domain.model.encodeCollectorAvatars
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppPreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context
) : AppPreferencesRepository {
    private val prefs = context.getSharedPreferences("reccon_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(KEY_THEME, null)))
    override val themeMode: StateFlow<ThemeMode> = _themeMode

    private val _lastBackup = MutableStateFlow(prefs.getLong(KEY_BACKUP, 0L).takeIf { it > 0 })
    override val lastBackupMillis: StateFlow<Long?> = _lastBackup

    private val _avatars = MutableStateFlow(decodeCollectorAvatars(prefs.getString(KEY_AVATARS, null)))
    override val collectorAvatars: StateFlow<Map<Int, CollectorAvatar>> = _avatars

    override fun setCollectorAvatar(collectorId: Int, avatar: CollectorAvatar) = saveAvatars(_avatars.value + (collectorId to avatar))

    override fun clearCollectorAvatar(collectorId: Int) = saveAvatars(_avatars.value - collectorId)

    override fun clearCollectorAvatars() = saveAvatars(emptyMap())

    private fun saveAvatars(map: Map<Int, CollectorAvatar>) {
        prefs.edit { putString(KEY_AVATARS, encodeCollectorAvatars(map)) }
        _avatars.value = map
    }

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.key) }
        _themeMode.value = mode
    }

    override fun setLastBackupMillis(millis: Long) {
        prefs.edit { putLong(KEY_BACKUP, millis) }
        _lastBackup.value = millis
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_AVATARS = "collector_avatars"
        const val KEY_BACKUP = "last_backup_millis"
    }
}
