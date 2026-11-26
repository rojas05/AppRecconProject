package com.rojasdev.apprecconproject.data.repository

import android.content.Context
import androidx.sqlite.db.SimpleSQLiteQuery
import com.rojasdev.apprecconproject.data.local.AppDataBase
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import com.rojasdev.apprecconproject.domain.repository.BackupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDataBase,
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
}
