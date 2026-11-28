package com.rojasdev.apprecconproject.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rojasdev.apprecconproject.data.local.AppDataBase
import com.rojasdev.apprecconproject.domain.model.BackupCheck
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.domain.model.ThemeMode
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** S1 «Eliminar todo» and S2 «Restaurar copia» against real Room and SQLite (odd/tasks/data-reset-restore-legacy-free.md). */
@RunWith(AndroidJUnit4::class)
class BackupRestoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDataBase
    private lateinit var prefs: FakePreferences
    private lateinit var repository: BackupRepositoryImpl
    private val files = mutableListOf<File>()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AppDataBase::class.java).build()
        prefs = FakePreferences()
        repository = BackupRepositoryImpl(context, db, db.RecollectionDao(), db.WorkDao(), prefs)
        db.openHelper.writableDatabase.execSQL("INSERT INTO Recolectores (name_recolector, estado_recolector) VALUES ('Viejo', 'active')")
        prefs.setCollectorAvatar(1, CollectorAvatar.MALE)
    }

    @After
    fun tearDown() {
        db.close()
        files.forEach { context.deleteDatabase(it.name); it.delete() }
    }

    @Test
    fun restoreReplacesAllDataAndSkipsOrphanRows() = runBlocking {
        val backup = roomBackup("backup-full.db") {
            execSQL("INSERT INTO Recolectores (name_recolector, estado_recolector) VALUES ('Ana', 'active')")
            execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES ('yes', 1500, 'active', '2026-01-01 08:00:00')")
            execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES ('Desyerbar', 50000, 'active', '2026-01-01 08:00:00')")
            execSQL("INSERT INTO Recoleccion (Cantidad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (12.5, '2026-01-02 09:00:00', 'active', 1, 1)")
            execSQL("INSERT INTO WorkEntity (cantidad, actividad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (2, 'Desyerbar', '2026-01-02 09:00:00', 'active', 1, 2)")
            // Orphan jornal of a collector that no longer exists, as the legacy «Eliminar todo» left them.
            execSQL("PRAGMA foreign_keys = OFF")
            execSQL("INSERT INTO WorkEntity (cantidad, actividad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (1, 'Desyerbar', '2025-12-01 09:00:00', 'archive', 99, 2)")
        }

        assertEquals(BackupCheck.VALID, repository.restoreFrom(backup.inputStream()))

        assertEquals(listOf("Ana"), strings("SELECT name_recolector FROM Recolectores"))
        assertEquals(2, count("Configuracion"))
        assertEquals(1, count("Recoleccion"))
        assertEquals(listOf("1"), strings("SELECT Fk_recolector FROM WorkEntity"))
        assertEquals(emptyMap<Int, CollectorAvatar>(), prefs.collectorAvatars.value)
    }

    @Test
    fun aFileThatIsNotADatabaseChangesNothing() = runBlocking {
        val junk = File(context.cacheDir, "junk.db").apply { writeText("not a database") }.also { files += it }

        assertEquals(BackupCheck.NOT_RECCON, repository.restoreFrom(junk.inputStream()))

        assertEquals(listOf("Viejo"), strings("SELECT name_recolector FROM Recolectores"))
        assertEquals(1, prefs.collectorAvatars.value.size)
    }

    @Test
    fun aBackupFromANewerAppChangesNothing() = runBlocking {
        val backup = roomBackup("backup-newer.db") { execSQL("PRAGMA user_version = 3") }

        assertEquals(BackupCheck.NEWER_VERSION, repository.restoreFrom(backup.inputStream()))

        assertEquals(listOf("Viejo"), strings("SELECT name_recolector FROM Recolectores"))
    }

    @Test
    fun aLegacyBackupWithoutTheJornalesTableRestores() = runBlocking {
        val file = context.getDatabasePath("backup-v1.db").also { it.parentFile?.mkdirs(); files += it }
        SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL("CREATE TABLE Recolectores (PK_ID_Recolector INTEGER PRIMARY KEY AUTOINCREMENT, name_recolector TEXT NOT NULL, estado_recolector TEXT NOT NULL)")
            it.execSQL("CREATE TABLE Configuracion (PK_ID_Configuracion INTEGER PRIMARY KEY AUTOINCREMENT, Alimentacion TEXT NOT NULL, Precio INTEGER NOT NULL, Estado TEXT NOT NULL, Fecha TEXT NOT NULL)")
            it.execSQL("CREATE TABLE Recoleccion (PK_ID_Recoleccion INTEGER PRIMARY KEY AUTOINCREMENT, Cantidad REAL NOT NULL, Fecha TEXT NOT NULL, Estado TEXT, Fk_recolector INTEGER NOT NULL, Fk_Configuracion INTEGER NOT NULL)")
            it.execSQL("INSERT INTO Recolectores (name_recolector, estado_recolector) VALUES ('Luis', 'active')")
            it.execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES ('no', 1000, 'active', '2024-01-01 08:00:00')")
            it.execSQL("INSERT INTO Recoleccion (Cantidad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (30.0, '2024-01-02 09:00:00', 'archive', 1, 1)")
            it.version = 1
        }

        assertEquals(BackupCheck.VALID, repository.restoreFrom(file.inputStream()))

        assertEquals(listOf("Luis"), strings("SELECT name_recolector FROM Recolectores"))
        assertEquals(1, count("Recoleccion"))
        assertEquals(0, count("WorkEntity"))
    }

    @Test
    fun aRowThatFailsMidwayRollsTheWholeRestoreBack() = runBlocking {
        // Verifier probe: Configuracion without its NOT NULL constraint, holding a NULL the live schema refuses.
        val file = context.getDatabasePath("backup-bad-row.db").also { it.parentFile?.mkdirs(); files += it }
        SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL("CREATE TABLE Recolectores (PK_ID_Recolector INTEGER PRIMARY KEY AUTOINCREMENT, name_recolector TEXT NOT NULL, estado_recolector TEXT NOT NULL)")
            it.execSQL("CREATE TABLE Configuracion (PK_ID_Configuracion INTEGER PRIMARY KEY AUTOINCREMENT, Alimentacion TEXT, Precio INTEGER NOT NULL, Estado TEXT NOT NULL, Fecha TEXT NOT NULL)")
            it.execSQL("CREATE TABLE Recoleccion (PK_ID_Recoleccion INTEGER PRIMARY KEY AUTOINCREMENT, Cantidad REAL NOT NULL, Fecha TEXT NOT NULL, Estado TEXT, Fk_recolector INTEGER NOT NULL, Fk_Configuracion INTEGER NOT NULL)")
            it.execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES (NULL, 1000, 'active', '2024-01-01 08:00:00')")
            it.version = 2
        }

        val failed = runCatching { repository.restoreFrom(file.inputStream()) }.isFailure

        assertTrue(failed)
        assertEquals(listOf("Viejo"), strings("SELECT name_recolector FROM Recolectores"))
        assertEquals(1, prefs.collectorAvatars.value.size)
    }

    @Test
    fun deleteAllEmptiesEveryTableAndRestartsIds() = runBlocking {
        db.openHelper.writableDatabase.apply {
            execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES ('yes', 1500, 'active', '2026-01-01 08:00:00')")
            execSQL("INSERT INTO Recoleccion (Cantidad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (5.0, '2026-01-02 09:00:00', 'archive', 1, 1)")
            execSQL("INSERT INTO WorkEntity (cantidad, actividad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (1, 'x', '2026-01-02 09:00:00', 'archive', 1, 1)")
        }

        repository.deleteAll()

        listOf("Configuracion", "Recolectores", "Recoleccion", "WorkEntity").forEach { assertEquals(it, 0, count(it)) }
        db.openHelper.writableDatabase.execSQL("INSERT INTO Recolectores (name_recolector, estado_recolector) VALUES ('Nuevo', 'active')")
        assertEquals(listOf("1"), strings("SELECT PK_ID_Recolector FROM Recolectores"))
        assertEquals(emptyMap<Int, CollectorAvatar>(), prefs.collectorAvatars.value)
    }

    @Test
    fun deletingIsBlockedWhileSomeoneIsOwedMoney() = runBlocking {
        val sql = db.openHelper.writableDatabase
        sql.execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES ('yes', 1500, 'active', '2026-01-01 08:00:00')")
        assertTrue(repository.canDeleteAll())

        sql.execSQL("INSERT INTO WorkEntity (cantidad, actividad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (1, 'x', '2026-01-02 09:00:00', 'active', 1, 1)")
        assertFalse(repository.canDeleteAll())

        sql.execSQL("UPDATE WorkEntity SET Estado = 'archive'")
        sql.execSQL("INSERT INTO Recoleccion (Cantidad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (5.0, '2026-01-02 09:00:00', 'active', 1, 1)")
        assertFalse(repository.canDeleteAll())
    }

    /** A real file database with the current Room schema, filled by [fill] and closed (so its WAL is merged). */
    private fun roomBackup(name: String, fill: androidx.sqlite.db.SupportSQLiteDatabase.() -> Unit): File {
        val source = Room.databaseBuilder(context, AppDataBase::class.java, name).build()
        source.openHelper.writableDatabase.fill()
        source.close()
        return context.getDatabasePath(name).also { files += it }
    }

    private fun strings(sql: String): List<String> = db.openHelper.readableDatabase.query(sql).use { c ->
        generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList()
    }

    private fun count(table: String): Int = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use { it.moveToFirst(); it.getInt(0) }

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
}
