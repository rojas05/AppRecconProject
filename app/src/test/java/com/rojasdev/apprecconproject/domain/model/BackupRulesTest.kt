package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRulesTest {

    private val current = setOf("Configuracion", "Recolectores", "Recoleccion", "WorkEntity", "room_master_table")

    @Test
    fun `a backup of this app version is valid`() {
        assertEquals(BackupCheck.VALID, checkBackup(current, version = 2, integrity = "ok"))
    }

    @Test
    fun `a legacy backup without the jornales table is valid`() {
        assertEquals(BackupCheck.VALID, checkBackup(setOf("Configuracion", "Recolectores", "Recoleccion"), version = 1, integrity = "ok"))
    }

    @Test
    fun `a database without the Reccon tables is not a Reccon backup`() {
        assertEquals(BackupCheck.NOT_RECCON, checkBackup(setOf("contacts"), version = 2, integrity = "ok"))
        assertEquals(BackupCheck.NOT_RECCON, checkBackup(setOf("Recolectores", "Recoleccion"), version = 2, integrity = "ok"))
    }

    @Test
    fun `a damaged file is refused`() {
        assertEquals(BackupCheck.DAMAGED, checkBackup(current, version = 2, integrity = "*** in database main *** Page 3 is never used"))
    }

    @Test
    fun `a backup from a newer app is refused`() {
        assertEquals(BackupCheck.NEWER_VERSION, checkBackup(current, version = DB_SCHEMA_VERSION + 1, integrity = "ok"))
    }

    @Test
    fun `rows are inserted parents first and deleted children first`() {
        assertEquals(listOf("Configuracion", "Recolectores", "Recoleccion", "WorkEntity"), RECCON_TABLES)
        assertEquals(listOf("WorkEntity", "Recoleccion", "Recolectores", "Configuracion"), RECCON_TABLES.reversed())
    }

    @Test
    fun `only columns both databases share are copied, in the target order`() {
        assertEquals(listOf("a", "c"), sharedColumns(target = listOf("a", "b", "c"), source = listOf("c", "a", "z")))
    }

    @Test
    fun `everything can be deleted only when nothing is left to pay`() {
        assertTrue(canDeleteAll(unpaidRecollections = 0, unpaidJornales = 0))
        assertFalse(canDeleteAll(unpaidRecollections = 1, unpaidJornales = 0))
        assertFalse(canDeleteAll(unpaidRecollections = 0, unpaidJornales = 2))
    }
}
