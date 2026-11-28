package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.BackupCheck
import java.io.InputStream
import java.io.OutputStream

/** Whole-database operations of Ajustes › Datos: backup, restore and «Eliminar todo». */
interface BackupRepository {
    /** Writes a consistent copy of the database to [out] and records the backup date. */
    suspend fun exportTo(out: OutputStream)

    /**
     * Replaces every stored record with the backup read from [input], in one transaction: when the file is not a
     * valid Reccon backup (the returned check is not VALID) or anything fails, the current data is left untouched.
     */
    suspend fun restoreFrom(input: InputStream): BackupCheck

    /** True when nothing is left to pay (legacy rule before deleting everything). */
    suspend fun canDeleteAll(): Boolean

    /** Deletes collectors, workers, collections, jornales and prices in one transaction. */
    suspend fun deleteAll()
}
