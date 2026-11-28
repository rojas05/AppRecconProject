package com.rojasdev.apprecconproject.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rojasdev.apprecconproject.data.local.entity.WorkEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * v1 -> v2 (adds WorkEntity). There is no exported schema 1, so the v1 file is built by hand with the
 * v1 tables (the v2 ones minus WorkEntity); Room validates the migrated schema when it opens the file.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "migration-test-v1-v2.db"

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun createVersion1() {
        context.deleteDatabase(dbName)
        val db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(dbName), null)
        db.execSQL("CREATE TABLE IF NOT EXISTS `Recolectores` (`PK_ID_Recolector` INTEGER PRIMARY KEY AUTOINCREMENT, `name_recolector` TEXT NOT NULL, `estado_recolector` TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `Configuracion` (`PK_ID_Configuracion` INTEGER PRIMARY KEY AUTOINCREMENT, `Alimentacion` TEXT NOT NULL, `Precio` INTEGER NOT NULL, `Estado` TEXT NOT NULL, `Fecha` TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `Recoleccion` (`PK_ID_Recoleccion` INTEGER PRIMARY KEY AUTOINCREMENT, `Cantidad` REAL NOT NULL, `Fecha` TEXT NOT NULL, `Estado` TEXT, `Fk_recolector` INTEGER NOT NULL, `Fk_Configuracion` INTEGER NOT NULL, FOREIGN KEY(`Fk_recolector`) REFERENCES `Recolectores`(`PK_ID_Recolector`) ON UPDATE NO ACTION ON DELETE NO ACTION , FOREIGN KEY(`Fk_Configuracion`) REFERENCES `Configuracion`(`PK_ID_Configuracion`) ON UPDATE NO ACTION ON DELETE NO ACTION )")
        db.execSQL("INSERT INTO Recolectores (name_recolector, estado_recolector) VALUES ('Ana', 'active')")
        db.execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES ('yes', 1500, 'active', '2026-01-01 08:00:00')")
        db.execSQL("INSERT INTO Recoleccion (Cantidad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (12.5, '2026-01-02 09:00:00', 'active', 1, 1)")
        db.version = 1
        db.close()
    }

    @Test
    fun migrate1To2KeepsDataAndCreatesWorkEntity() = runBlocking {
        createVersion1()

        val db = Room.databaseBuilder(context, AppDataBase::class.java, dbName)
            .addMigrations(MIGRATION_1_2)
            .build()
        try {
            val collectors = db.RecolectoresDao().getAllRecolector()
            assertEquals(listOf("Ana"), collectors.map { it.name })

            val prices = db.SettingDao().getAliment("yes")
            assertEquals(listOf(1500), prices.map { it.cost })

            val collections = db.RecolectoresDao().getCollectorAndCollection("active", 1)
            assertEquals(listOf(12.5), collections.map { it.Cantidad })

            // The new table exists and accepts a row.
            db.WorkDao().insert(WorkEntity(null, 2, "Poda", "2026-01-03 07:00:00", "active", 1, 1))
            assertEquals(listOf("2026-01-03 07:00:00"), db.WorkDao().getDateWork())
        } finally {
            db.close()
        }
    }
}
