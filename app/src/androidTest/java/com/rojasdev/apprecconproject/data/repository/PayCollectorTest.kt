package com.rojasdev.apprecconproject.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rojasdev.apprecconproject.data.local.AppDataBase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Paying a collector archives the collector and its pending collections together. */
@RunWith(AndroidJUnit4::class)
class PayCollectorTest {

    private lateinit var db: AppDataBase

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDataBase::class.java).build()
        db.openHelper.writableDatabase.apply {
            execSQL("INSERT INTO Recolectores (name_recolector, estado_recolector) VALUES ('Ana', 'active')")
            execSQL("INSERT INTO Configuracion (Alimentacion, Precio, Estado, Fecha) VALUES ('yes', 1500, 'active', '2026-01-01 08:00:00')")
            execSQL("INSERT INTO Recoleccion (Cantidad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (12.5, '2026-01-02 09:00:00', 'active', 1, 1)")
            execSQL("INSERT INTO Recoleccion (Cantidad, Fecha, Estado, Fk_recolector, Fk_Configuracion) VALUES (8.0, '2026-01-03 09:00:00', 'active', 1, 1)")
        }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun payCollectorArchivesCollectorAndCollections() = runBlocking {
        val repository = RecollectionRepositoryImpl(db, db.RecollectionDao(), db.RecolectoresDao())

        repository.payCollector(1)

        val sql = db.openHelper.readableDatabase
        sql.query("SELECT estado_recolector FROM Recolectores WHERE PK_ID_Recolector = 1").use {
            it.moveToFirst(); assertEquals("archive", it.getString(0))
        }
        sql.query("SELECT COUNT(*) FROM Recoleccion WHERE Estado = 'archive' AND Fk_recolector = 1").use {
            it.moveToFirst(); assertEquals(2, it.getInt(0))
        }
        assertEquals(emptyList<Long>(), repository.getPendingCollectorIds())
    }
}
