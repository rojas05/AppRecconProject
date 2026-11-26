package com.rojasdev.apprecconproject.data.local.dao

import androidx.room.Dao
import kotlinx.coroutines.flow.Flow
import androidx.room.Insert
import androidx.room.Query
import com.rojasdev.apprecconproject.data.local.model.LaborRowRecord
import com.rojasdev.apprecconproject.data.local.model.totalCollection
import com.rojasdev.apprecconproject.data.local.model.workSettings
import com.rojasdev.apprecconproject.data.local.entity.WorkEntity

@Dao
interface WorkDao {
    @Query("SELECT Fecha FROM WorkEntity")
    suspend fun getDateWork(): List<String>

    @Insert
    suspend fun insert(config: WorkEntity)

    @Query("SELECT Fk_recolector FROM WorkEntity WHERE Estado == 'active' ")
    suspend fun getFkIdCollectors(): List<Long>

    @Query(
        "SELECT wor.PK_ID_Trabajo, wor.Fk_recolector, wor.actividad, " +
                "wor.Estado, wor.Fecha, wor.cantidad, wor.Fk_Configuracion, con.Precio as Precio FROM WorkEntity wor" +
                " INNER JOIN configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion" +
                " WHERE Fk_recolector == :men"
    )
    suspend fun getWorkIdMen(men: Int): List<workSettings>

    @Query("SELECT sum(cantidad) FROM WorkEntity WHERE Estado == 'active' AND  Fk_recolector == :men")
    suspend fun getTotalDayWork(men: Int): Int

    @Query(
        "SELECT sum(wor.cantidad * con.Precio ) FROM WorkEntity wor" +
                " INNER JOIN configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion" +
                " WHERE Fk_recolector == :men"
    )
    suspend fun getTotalMoney(men: Int): Int

    @Query(
        "UPDATE WorkEntity SET Cantidad = :cantidad, Fecha = :date, Fk_Configuracion = :feed, " +
                "actividad = :activity WHERE PK_ID_Trabajo = :idWork AND Fk_recolector = :idCollector"
    )
    suspend fun updateWork(idWork: Int, date: String, idCollector: Int, cantidad: Int, activity: String, feed: Int)

    @Query("UPDATE workentity SET estado = 'archive' WHERE Fk_recolector = :id")
    suspend fun updateWorkState(id: Int)

    @Query(
        "SELECT sum(wor.cantidad) AS Cantidad, " +
                "sum(wor.cantidad * con.Precio) AS result " +
                "FROM WorkEntity wor " +
                "INNER JOIN Configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE wor.Fecha LIKE :dates "
    )
    suspend fun getTotalWorkDate(dates: String): totalCollection

    @Query(
        "SELECT wor.PK_ID_Trabajo, wor.Fk_recolector, r.name_recolector, wor.actividad, wor.cantidad, " +
                "con.Precio AS Precio, wor.Estado, wor.Fecha, wor.Fk_Configuracion " +
                "FROM WorkEntity wor " +
                "INNER JOIN recolectores r ON wor.Fk_recolector = r.PK_ID_Recolector " +
                "INNER JOIN configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE wor.Estado == :state ORDER BY wor.Fecha DESC"
    )
    suspend fun getLaborRows(state: String): List<LaborRowRecord>

    @Query("UPDATE WorkEntity SET Cantidad = :days, Fk_Configuracion = :setting, actividad = :activity WHERE PK_ID_Trabajo = :id")
    suspend fun updateLabor(id: Int, days: Int, setting: Int, activity: String)

    // ---- Flow reads (same SQL as the suspend queries above; re-emit when a table changes) ----

    @Query("SELECT Fecha FROM WorkEntity")
    fun observeDateWork(): Flow<List<String>>

    @Query("SELECT Fk_recolector FROM WorkEntity WHERE Estado == 'active' ")
    fun observeFkIdCollectors(): Flow<List<Long>>

    @Query(
        "SELECT sum(wor.cantidad) AS Cantidad, " +
                "sum(wor.cantidad * con.Precio) AS result " +
                "FROM WorkEntity wor " +
                "INNER JOIN Configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE wor.Fecha LIKE :dates "
    )
    fun observeTotalWorkDate(dates: String): Flow<totalCollection>

    @Query(
        "SELECT wor.PK_ID_Trabajo, wor.Fk_recolector, r.name_recolector, wor.actividad, wor.cantidad, " +
                "con.Precio AS Precio, wor.Estado, wor.Fecha, wor.Fk_Configuracion " +
                "FROM WorkEntity wor " +
                "INNER JOIN recolectores r ON wor.Fk_recolector = r.PK_ID_Recolector " +
                "INNER JOIN configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE wor.Estado == :state ORDER BY wor.Fecha DESC"
    )
    fun observeLaborRows(state: String): Flow<List<LaborRowRecord>>

    /** Every jornal (paid or not) of the report period. */
    @Query(
        "SELECT wor.PK_ID_Trabajo, wor.Fk_recolector, r.name_recolector, wor.actividad, wor.cantidad, " +
                "con.Precio AS Precio, wor.Estado, wor.Fecha, wor.Fk_Configuracion " +
                "FROM WorkEntity wor " +
                "INNER JOIN recolectores r ON wor.Fk_recolector = r.PK_ID_Recolector " +
                "INNER JOIN configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE wor.Fecha >= :start AND wor.Fecha < :endExclusive ORDER BY wor.Fecha"
    )
    fun observeLaborRowsBetween(start: String, endExclusive: String): Flow<List<LaborRowRecord>>
}
