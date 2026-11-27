package com.rojasdev.apprecconproject.data.local.dao

import androidx.room.Dao
import kotlinx.coroutines.flow.Flow
import androidx.room.Insert
import androidx.room.Query
import com.rojasdev.apprecconproject.data.local.model.CollectionRowRecord
import com.rojasdev.apprecconproject.data.local.model.CollectorKgRecord
import com.rojasdev.apprecconproject.data.local.entity.RecollectionEntity
import com.rojasdev.apprecconproject.data.local.model.totalCollection

@Dao
interface RecollectionDao {

    @Insert
    suspend fun addRecollection(recoleccion: RecollectionEntity)

    @Query("SELECT Fecha FROM Recoleccion")
    suspend fun getDateCollection(): List<String>

    @Query("SELECT Fk_recolector FROM Recoleccion  WHERE Estado == 'active'")
    suspend fun getFkIdCollectors(): List<Long>

    @Query("UPDATE Recoleccion SET Cantidad = :kg, Fecha = :date,  Fk_Configuracion = :feed WHERE PK_ID_Recoleccion = :idCollection AND Fk_recolector = :idCollector")
    suspend fun updateCollection(idCollection: Int, date: String, idCollector: Int, kg: Double, feed: Int)

    @Query("UPDATE recoleccion SET estado = 'archive' WHERE Fk_recolector = :id")
    suspend fun updateCollectionState(id: Int)

    @Query("SELECT Fk_recolector AS collectorId, SUM(Cantidad) AS kg FROM Recoleccion WHERE Fecha LIKE :dates GROUP BY Fk_recolector")
    suspend fun getKgByCollector(dates: String): List<CollectorKgRecord>

    @Query("Delete FROM recoleccion")
    suspend fun delete()

    @Query(
        "SELECT sum(re.Cantidad) AS Cantidad, " +
                "sum(re.Cantidad * con.Precio) AS result " +
                "FROM Recoleccion re " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Fecha LIKE :dates "
    )
    suspend fun getTotalKgDate(dates: String): totalCollection

    // ---- Flow reads (same SQL as the suspend queries above; re-emit when a table changes) ----

    @Query("SELECT Fecha FROM Recoleccion")
    fun observeDateCollection(): Flow<List<String>>

    @Query("SELECT Fk_recolector FROM Recoleccion  WHERE Estado == 'active'")
    fun observeFkIdCollectors(): Flow<List<Long>>

    @Query("SELECT Fk_recolector AS collectorId, SUM(Cantidad) AS kg FROM Recoleccion WHERE Fecha LIKE :dates GROUP BY Fk_recolector")
    fun observeKgByCollector(dates: String): Flow<List<CollectorKgRecord>>

    @Query(
        "SELECT sum(re.Cantidad) AS Cantidad, " +
                "sum(re.Cantidad * con.Precio) AS result " +
                "FROM Recoleccion re " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Fecha LIKE :dates "
    )
    fun observeTotalKgDate(dates: String): Flow<totalCollection>

    /** Every collection (paid or not) of the report period, with its collector and the price it was registered with. */
    @Query(
        "SELECT re.PK_ID_Recoleccion AS id, re.Fk_recolector AS collectorId, r.name_recolector AS collectorName, " +
                "re.Cantidad AS kg, con.Precio AS price, con.Alimentacion AS feeding, re.Fecha AS date, re.Estado AS status " +
                "FROM Recoleccion re " +
                "INNER JOIN recolectores r ON r.PK_ID_Recolector = re.Fk_recolector " +
                "INNER JOIN Configuracion con ON re.Fk_Configuracion = con.PK_ID_Configuracion " +
                "WHERE re.Fecha >= :start AND re.Fecha < :endExclusive ORDER BY re.Fecha"
    )
    fun observeCollectionRows(start: String, endExclusive: String): Flow<List<CollectionRowRecord>>
}
