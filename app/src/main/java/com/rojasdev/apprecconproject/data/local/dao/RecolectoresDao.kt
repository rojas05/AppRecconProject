package com.rojasdev.apprecconproject.data.local.dao

import androidx.room.Dao
import kotlinx.coroutines.flow.Flow
import androidx.room.Insert
import androidx.room.Query
import com.rojasdev.apprecconproject.data.local.model.allCollecionAndCollector
import com.rojasdev.apprecconproject.data.local.model.allWorkAndCollector
import com.rojasdev.apprecconproject.data.local.model.collecionTotalCollector
import com.rojasdev.apprecconproject.data.local.model.collectorCollection
import com.rojasdev.apprecconproject.data.local.entity.RecolectoresEntity

@Dao
interface RecolectoresDao {

    @Insert
    suspend fun add(recolector: RecolectoresEntity)

    @Insert
    suspend fun addReturningId(recolector: RecolectoresEntity): Long

    @Query("UPDATE Recolectores SET  estado_recolector = 'archive' WHERE PK_ID_Recolector = :id")
    suspend fun updateCollectorState(id: Int)

    @Query("UPDATE Recolectores SET  name_recolector = :name WHERE PK_ID_Recolector = :id")
    suspend fun updateCollectorName(id: Int, name: String)

    @Query("Delete FROM recolectores WHERE PK_ID_Recolector LIKE :id")
    suspend fun deleteCollectorId(id: Int)

    @Query("SELECT * FROM recolectores WHERE PK_ID_Recolector = :id")
    suspend fun getCollector(id: Int): RecolectoresEntity?

    @Query("Delete FROM recolectores")
    suspend fun delete()

    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, re.PK_ID_Recoleccion, re.Cantidad, " +
                "con.Precio * re.Cantidad AS result, con.Precio, " +
                "re.Estado, con.Alimentacion, re.Fecha, re.Fk_Configuracion " +
                "FROM recolectores r " +
                "INNER JOIN Recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Estado == 'archive' ORDER BY re.Fecha DESC"
    )
    suspend fun getPaidCollections(): List<collectorCollection>

    @Query("SELECT * FROM recolectores WHERE estado_recolector == 'active'")
    suspend fun getAllRecolector(): List<RecolectoresEntity>

    @Query("SELECT * FROM recolectores WHERE estado_recolector == 'work-active'")
    suspend fun getAllWorkMen(): List<RecolectoresEntity>

    @Query("SELECT PK_ID_Recolector FROM recolectores WHERE estado_recolector == 'active'")
    suspend fun getIDCollectors(): List<Long>

    @Query("SELECT PK_ID_Recolector FROM recolectores")
    suspend fun getAll(): List<Long>

    @Query(
        "SELECT r.PK_ID_Recolector ,r.name_recolector, sum(re.Cantidad) " +
                "AS kg_collection, sum(re.Cantidad * c.Precio) AS price_total " +
                "FROM recolectores r " +
                "INNER JOIN recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN configuracion c ON re.Fk_Configuracion = c.PK_ID_Configuracion " +
                "WHERE re.Fk_recolector == :collector AND re.Estado == 'active'"
    )
    suspend fun getCollectorAndCollectionTotal(collector: Int): List<collecionTotalCollector>

    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, re.PK_ID_Recoleccion, re.Cantidad, " +
                "con.Precio * re.Cantidad AS result, con.Precio, " +
                "re.Estado, con.Alimentacion, re.Fecha, re.Fk_Configuracion " +
                "FROM recolectores r " +
                "INNER JOIN Recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Estado == :state AND re.Fk_recolector LIKE :id  ORDER BY re.Fecha DESC"
    )
    suspend fun getCollectorAndCollection(state: String, id: Int): List<collectorCollection>

    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, re.PK_ID_Recoleccion, SUM(re.Cantidad) AS Cantidad, " +
                "SUM(re.Cantidad * con.Precio) AS result, con.Precio, " +
                "re.Estado, con.Alimentacion, re.Fecha, re.Fk_Configuracion " +
                "FROM recolectores r " +
                "INNER JOIN Recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Fecha LIKE :dates AND r.PK_ID_Recolector == :id " +
                "ORDER BY re.Fecha DESC"
    )
    suspend fun getAllCollectorAndCollectionId(dates: String, id: Int): List<allCollecionAndCollector>

    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, wor.PK_ID_Trabajo, wor.Cantidad AS cantidad, " +
                "wor.cantidad * con.Precio AS result, con.Precio, " +
                "wor.Fecha, wor.Fk_Configuracion, wor.actividad " +
                "FROM recolectores r " +
                "INNER JOIN WorkEntity wor ON r.PK_ID_Recolector = wor.Fk_recolector " +
                "INNER JOIN Configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE wor.Fecha LIKE :dates AND r.PK_ID_Recolector == :id " +
                "ORDER BY wor.Fecha DESC"
    )
    suspend fun getAllCollectorAndWorkId(dates: String, id: Int): List<allWorkAndCollector>

    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, re.PK_ID_Recoleccion, sum(re.Cantidad) AS Cantidad, " +
                "sum(re.Cantidad * con.Precio) AS result, con.Precio, " +
                "re.Estado, con.Alimentacion, re.Fecha,  re.Fk_Configuracion " +
                "FROM recolectores r " +
                "INNER JOIN Recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Fecha LIKE :dates ORDER BY re.Fecha DESC"
    )
    suspend fun getTotalKgDate(dates: String): List<allCollecionAndCollector>


    //<-------------------------------- CONSULTAS PARA PFD ---------------------------------------->

    //*PDF-MENSUAL

    //->Recoleccion

    //->Jornales

    //->Jornales

    // ---- Flow reads (same SQL as the suspend queries above; re-emit when a table changes) ----

    @Query("SELECT * FROM recolectores WHERE estado_recolector == 'active'")
    fun observeAllRecolector(): Flow<List<RecolectoresEntity>>

    @Query("SELECT * FROM recolectores WHERE estado_recolector == 'work-active'")
    fun observeAllWorkMen(): Flow<List<RecolectoresEntity>>

    @Query("SELECT * FROM recolectores WHERE PK_ID_Recolector = :id")
    fun observeCollector(id: Int): Flow<RecolectoresEntity?>

    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, re.PK_ID_Recoleccion, re.Cantidad, " +
                "con.Precio * re.Cantidad AS result, con.Precio, " +
                "re.Estado, con.Alimentacion, re.Fecha, re.Fk_Configuracion " +
                "FROM recolectores r " +
                "INNER JOIN Recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Estado == 'archive' ORDER BY re.Fecha DESC"
    )
    fun observePaidCollections(): Flow<List<collectorCollection>>

    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, re.PK_ID_Recoleccion, re.Cantidad, " +
                "con.Precio * re.Cantidad AS result, con.Precio, " +
                "re.Estado, con.Alimentacion, re.Fecha, re.Fk_Configuracion " +
                "FROM recolectores r " +
                "INNER JOIN Recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Estado == :state AND re.Fk_recolector LIKE :id  ORDER BY re.Fecha DESC"
    )
    fun observeCollectorAndCollection(state: String, id: Int): Flow<List<collectorCollection>>

    /** One row per active collector with unpaid collections (same totals as [getCollectorAndCollectionTotal]). */
    @Query(
        "SELECT r.PK_ID_Recolector ,r.name_recolector, sum(re.Cantidad) " +
                "AS kg_collection, sum(re.Cantidad * c.Precio) AS price_total " +
                "FROM recolectores r " +
                "INNER JOIN recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN configuracion c ON re.Fk_Configuracion = c.PK_ID_Configuracion " +
                "WHERE r.estado_recolector == 'active' AND re.Estado == 'active' " +
                "GROUP BY r.PK_ID_Recolector ORDER BY r.PK_ID_Recolector"
    )
    fun observeCollectorsWithTotal(): Flow<List<collecionTotalCollector>>

    /** Every collection of the day, one row each (oldest first), so price, feeding and time are the record's own. */
    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, re.PK_ID_Recoleccion, re.Cantidad AS Cantidad, " +
                "re.Cantidad * con.Precio AS result, con.Precio, " +
                "re.Estado, con.Alimentacion, re.Fecha, re.Fk_Configuracion " +
                "FROM recolectores r " +
                "INNER JOIN Recoleccion re ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Fecha LIKE :dates " +
                "ORDER BY re.Fecha, re.PK_ID_Recoleccion"
    )
    fun observeDailyCollections(dates: String): Flow<List<allCollecionAndCollector>>

    /** Every jornal entry of the day, one row each (oldest first). */
    @Query(
        "SELECT r.PK_ID_Recolector, r.name_recolector, wor.PK_ID_Trabajo, wor.Cantidad AS cantidad, " +
                "wor.cantidad * con.Precio AS result, con.Precio, " +
                "wor.Fecha, wor.Fk_Configuracion, wor.actividad " +
                "FROM recolectores r " +
                "INNER JOIN WorkEntity wor ON r.PK_ID_Recolector = wor.Fk_recolector " +
                "INNER JOIN Configuracion con ON wor.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE wor.Fecha LIKE :dates " +
                "ORDER BY wor.Fecha, wor.PK_ID_Trabajo"
    )
    fun observeDailyWork(dates: String): Flow<List<allWorkAndCollector>>
}
