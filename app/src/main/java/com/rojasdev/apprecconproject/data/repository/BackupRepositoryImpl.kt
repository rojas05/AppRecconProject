package com.rojasdev.apprecconproject.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rojasdev.apprecconproject.data.local.AppDataBase
import com.rojasdev.apprecconproject.data.local.dao.RecollectionDao
import com.rojasdev.apprecconproject.data.local.dao.WorkDao
import com.rojasdev.apprecconproject.domain.model.BackupCheck
import com.rojasdev.apprecconproject.domain.model.RECCON_TABLES
import com.rojasdev.apprecconproject.domain.model.canDeleteAll
import com.rojasdev.apprecconproject.domain.model.checkBackup
import com.rojasdev.apprecconproject.domain.model.sharedColumns
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import com.rojasdev.apprecconproject.domain.repository.BackupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDataBase,
    private val recollectionDao: RecollectionDao,
    private val workDao: WorkDao,
    private val preferences: AppPreferencesRepository
) : BackupRepository {

    /**
     * Room runs in WAL mode, so recent writes may live only in the "-wal" file. A TRUNCATE
     * checkpoint moves them into the main file and empties the WAL; the main file is then a
     * complete, self-contained database that opens without "-wal"/"-shm".
     * (ponytail: a write landing between checkpoint and copy is not included; fine for a manual backup.)
     */
    override suspend fun exportTo(out: OutputStream) = withContext(Dispatchers.IO) {
        database.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(TRUNCATE)")).use { it.moveToFirst() }
        context.getDatabasePath(database.openHelper.databaseName).inputStream().use { it.copyTo(out) }
        out.flush()
        preferences.setLastBackupMillis(System.currentTimeMillis())
    }

    /**
     * The backup is copied to a private temp file and opened read-only beside the live database; its rows are then
     * copied in one Room transaction. Swapping the database file under the open Room singleton is avoided on purpose:
     * a failure here rolls back and the screens' Flows refresh by themselves on commit.
     */
    override suspend fun restoreFrom(input: InputStream): BackupCheck = withContext(Dispatchers.IO) {
        val temp = File.createTempFile("restore", ".db", context.cacheDir)
        try {
            input.use { source -> temp.outputStream().use { source.copyTo(it) } }
            // SQLite opens lazily: a file that is not a database only fails on its first query.
            val backup = try {
                SQLiteDatabase.openDatabase(temp.path, null, SQLiteDatabase.OPEN_READONLY)
            } catch (e: SQLiteException) {
                return@withContext BackupCheck.NOT_RECCON
            }
            backup.use { source ->
                val tables = try {
                    source.strings("SELECT name FROM sqlite_master WHERE type = 'table'").toSet()
                } catch (e: SQLiteException) {
                    return@withContext BackupCheck.NOT_RECCON
                }
                val integrity = try {
                    source.strings("PRAGMA integrity_check").firstOrNull().orEmpty()
                } catch (e: SQLiteException) {
                    "" // unreadable pages: reported as damaged by checkBackup
                }
                val check = checkBackup(tables, source.version, integrity)
                if (check != BackupCheck.VALID) return@withContext check
                database.withTransaction {
                    val target = database.openHelper.writableDatabase
                    wipe(target)
                    RECCON_TABLES.filter { it in tables }.forEach { copyTable(source, target, it) }
                }
            }
            preferences.clearCollectorAvatars()
            BackupCheck.VALID
        } finally {
            // Opening the copy may leave SQLite side files next to it.
            listOf("", "-wal", "-shm", "-journal").forEach { File(temp.path + it).delete() }
        }
    }

    override suspend fun canDeleteAll(): Boolean =
        canDeleteAll(recollectionDao.getFkIdCollectors().size, workDao.getFkIdCollectors().size)

    override suspend fun deleteAll() {
        database.withTransaction { wipe(database.openHelper.writableDatabase) }
        preferences.clearCollectorAvatars()
    }

    /** Empties the Reccon tables, children first, and restarts their ids. */
    private fun wipe(db: SupportSQLiteDatabase) {
        RECCON_TABLES.reversed().forEach { db.execSQL("DELETE FROM $it") }
        val hasSequence = db.query("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'sqlite_sequence'").use { it.moveToFirst() }
        if (hasSequence) db.execSQL("DELETE FROM sqlite_sequence WHERE name IN (${RECCON_TABLES.joinToString { "'$it'" }})")
    }

    /**
     * Copies [table] from the backup, column by column (a legacy backup may lack newer columns). Collections and
     * jornales whose collector or price is gone are skipped: the legacy «Eliminar todo» left such orphan jornales,
     * and inserting them would break the foreign keys.
     */
    private fun copyTable(source: SQLiteDatabase, target: SupportSQLiteDatabase, table: String) {
        val columns = sharedColumns(target.columns(table), source.columns(table))
        if (columns.isEmpty()) return
        val orphanFilter = if (table in CHILD_TABLES) {
            " WHERE Fk_recolector IN (SELECT PK_ID_Recolector FROM Recolectores)" +
                " AND Fk_Configuracion IN (SELECT PK_ID_Configuracion FROM Configuracion)"
        } else ""
        source.rawQuery("SELECT ${columns.joinToString { "\"$it\"" }} FROM $table$orphanFilter", null).use { rows ->
            while (rows.moveToNext()) {
                val values = ContentValues(columns.size)
                columns.forEachIndexed { i, name -> values.putColumn(name, rows, i) }
                target.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
            }
        }
    }

    private companion object {
        val CHILD_TABLES = setOf("Recoleccion", "WorkEntity")
    }
}

private fun ContentValues.putColumn(name: String, row: Cursor, index: Int) = when (row.getType(index)) {
    Cursor.FIELD_TYPE_NULL -> putNull(name)
    Cursor.FIELD_TYPE_INTEGER -> put(name, row.getLong(index))
    Cursor.FIELD_TYPE_FLOAT -> put(name, row.getDouble(index))
    Cursor.FIELD_TYPE_BLOB -> put(name, row.getBlob(index))
    else -> put(name, row.getString(index))
}

private fun SQLiteDatabase.strings(sql: String): List<String> =
    rawQuery(sql, null).use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }

private fun SQLiteDatabase.columns(table: String): List<String> =
    rawQuery("PRAGMA table_info(\"$table\")", null).use { c -> generateSequence { if (c.moveToNext()) c.getString(1) else null }.toList() }

private fun SupportSQLiteDatabase.columns(table: String): List<String> =
    query("PRAGMA table_info(\"$table\")").use { c -> generateSequence { if (c.moveToNext()) c.getString(1) else null }.toList() }
