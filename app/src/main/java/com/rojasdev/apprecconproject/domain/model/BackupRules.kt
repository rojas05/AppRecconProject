package com.rojasdev.apprecconproject.domain.model

/** Schema version of the Room database (AppDataBase.version); a backup must not be newer. */
const val DB_SCHEMA_VERSION = 2

/** The Reccon tables, parents before children: insert in this order, delete in reverse. */
val RECCON_TABLES = listOf("Configuracion", "Recolectores", "Recoleccion", "WorkEntity")

/** Tables every Reccon backup has; "WorkEntity" only exists from schema 2 (jornales). */
private val REQUIRED_TABLES = setOf("Configuracion", "Recolectores", "Recoleccion")

enum class BackupCheck { VALID, NOT_RECCON, DAMAGED, NEWER_VERSION }

/** Decides whether a database file may replace the current data. [integrity] is the first row of PRAGMA integrity_check. */
fun checkBackup(tables: Set<String>, version: Int, integrity: String): BackupCheck = when {
    !tables.containsAll(REQUIRED_TABLES) -> BackupCheck.NOT_RECCON
    !integrity.equals("ok", ignoreCase = true) -> BackupCheck.DAMAGED
    version > DB_SCHEMA_VERSION -> BackupCheck.NEWER_VERSION
    else -> BackupCheck.VALID
}

/** Columns to copy from a backup table: those the current table also has, in the current order. */
fun sharedColumns(target: List<String>, source: List<String>): List<String> = target.filter { it in source }

/** Legacy rule (errorDeleteDates), extended to jornales: nothing may be erased while someone is still owed money. */
fun canDeleteAll(unpaidRecollections: Int, unpaidJornales: Int): Boolean = unpaidRecollections == 0 && unpaidJornales == 0
