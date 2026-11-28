package com.rojasdev.apprecconproject.ui.configuration

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.BackupCheck
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.domain.model.ThemeMode
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import com.rojasdev.apprecconproject.domain.repository.BackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** Native review advisory R3-vm-coverage: the Ajustes › Datos flows of ConfigurationViewModel (S1, S2). */
@RunWith(AndroidJUnit4::class)
class ConfigurationViewModelTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun deletingIsRefusedWhileSomeoneIsOwedMoney() = runOnMain {
        val backup = FakeBackup(canDelete = false)
        val vm = ConfigurationViewModel(context, FakePreferences(), backup)
        var allowed = false

        vm.requestDeleteAll { allowed = true }

        assertEquals(R.string.settings_delete_blocked, vm.awaitMessage())
        assertFalse(allowed)
        assertEquals(0, backup.deleteCalls)
    }

    @Test
    fun deletingWhenNothingIsOwedEndsInTheFirstRun() = runOnMain {
        val backup = FakeBackup(canDelete = true)
        val vm = ConfigurationViewModel(context, FakePreferences(), backup)
        var allowed = false
        vm.requestDeleteAll { allowed = true }
        withTimeout(TIMEOUT) { while (!allowed) kotlinx.coroutines.delay(20) }

        vm.deleteAll()

        assertTrue(withTimeout(TIMEOUT) { vm.uiState.first { it.dataDeleted } }.dataDeleted)
        assertEquals(1, backup.deleteCalls)
    }

    @Test
    fun aPaymentDuringTheCountdownStopsTheDelete() = runOnMain {
        val backup = FakeBackup(canDelete = false) // something became unpaid while the countdown ran
        val vm = ConfigurationViewModel(context, FakePreferences(), backup)

        vm.deleteAll()

        assertEquals(R.string.settings_delete_blocked, vm.awaitMessage())
        assertEquals(0, backup.deleteCalls)
        assertFalse(vm.uiState.value.dataDeleted)
    }

    @Test
    fun aFailedDeleteSaysSoAndDoesNotLeaveTheScreen() = runOnMain {
        val vm = ConfigurationViewModel(context, FakePreferences(), FakeBackup(canDelete = true, deleteFails = true))

        vm.deleteAll()

        assertEquals(R.string.settings_delete_failed, vm.awaitMessage())
        assertFalse(vm.uiState.value.dataDeleted)
    }

    @Test
    fun restoreResultsBecomeTheMatchingNotice() = runOnMain {
        val expected = mapOf(
            BackupCheck.VALID to R.string.settings_restore_done,
            BackupCheck.NOT_RECCON to R.string.settings_restore_invalid,
            BackupCheck.DAMAGED to R.string.settings_restore_damaged,
            BackupCheck.NEWER_VERSION to R.string.settings_restore_newer
        )
        val file = File(context.cacheDir, "vm-restore.db").apply { writeText("backup bytes") }
        try {
            expected.forEach { (check, notice) ->
                val backup = FakeBackup(canDelete = true, restoreResult = check)
                val vm = ConfigurationViewModel(context, FakePreferences(), backup)

                vm.restoreBackup(Uri.fromFile(file))

                assertEquals(check.name, notice, vm.awaitMessage())
                assertEquals("backup bytes", backup.restoredBytes)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun aFileThatCannotBeReadIsAFailedRestore() = runOnMain {
        val vm = ConfigurationViewModel(context, FakePreferences(), FakeBackup(canDelete = true))

        vm.restoreBackup(Uri.fromFile(File(context.cacheDir, "missing-${System.nanoTime()}.db")))

        assertEquals(R.string.settings_restore_failed, vm.awaitMessage())
    }

    private suspend fun ConfigurationViewModel.awaitMessage(): Int? =
        withTimeout(TIMEOUT) { uiState.first { it.message != null } }.message

    /** viewModelScope runs on the main thread; the assertions wait on the StateFlow from there too. */
    private fun runOnMain(block: suspend () -> Unit) = runBlocking { withContext(Dispatchers.Main) { block() } }

    private class FakeBackup(
        private val canDelete: Boolean,
        private val deleteFails: Boolean = false,
        private val restoreResult: BackupCheck = BackupCheck.VALID
    ) : BackupRepository {
        var deleteCalls = 0
        var restoredBytes: String? = null
        override suspend fun exportTo(out: OutputStream) = Unit
        override suspend fun restoreFrom(input: InputStream): BackupCheck {
            restoredBytes = input.use { it.readBytes().decodeToString() }
            return restoreResult
        }
        override suspend fun canDeleteAll() = canDelete
        override suspend fun deleteAll() {
            deleteCalls++
            if (deleteFails) error("disk full")
        }
    }

    private class FakePreferences : AppPreferencesRepository {
        override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
        override fun setThemeMode(mode: ThemeMode) { themeMode.value = mode }
        override val lastBackupMillis = MutableStateFlow<Long?>(null)
        override fun setLastBackupMillis(millis: Long) { lastBackupMillis.value = millis }
        override val collectorAvatars = MutableStateFlow<Map<Int, CollectorAvatar>>(emptyMap())
        override fun setCollectorAvatar(collectorId: Int, avatar: CollectorAvatar) { collectorAvatars.value += collectorId to avatar }
        override fun clearCollectorAvatar(collectorId: Int) { collectorAvatars.value -= collectorId }
        override fun clearCollectorAvatars() { collectorAvatars.value = emptyMap() }
    }

    private companion object {
        /** atLeast() keeps the loading coco for 2 s; leave room for slow emulators. */
        const val TIMEOUT = 15_000L
    }
}
