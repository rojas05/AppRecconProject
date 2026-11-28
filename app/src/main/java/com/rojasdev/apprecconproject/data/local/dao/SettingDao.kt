package com.rojasdev.apprecconproject.data.local.dao

import androidx.room.Dao
import kotlinx.coroutines.flow.Flow
import androidx.room.Insert
import androidx.room.Query
import com.rojasdev.apprecconproject.data.local.entity.SettingEntity
import com.rojasdev.apprecconproject.data.local.model.totalWeekPdf

@Dao
interface SettingDao {

    @Insert
    suspend fun insertConfig(config: SettingEntity)

    @Query("UPDATE configuracion SET Estado = :status WHERE PK_ID_Configuracion == :id")
    suspend fun updateConfig(id: Int?, status: String)

    @Query("SELECT * FROM configuracion WHERE Estado == 'active' AND Alimentacion == :aliment")
    suspend fun getAliment(aliment: String): List<SettingEntity>

    @Query("SELECT * FROM configuracion WHERE Estado == 'active' AND Alimentacion != 'yes' " +
           "AND Alimentacion != 'no'")
    suspend fun getPriceWork(): List<SettingEntity>

    @Query("SELECT COUNT(*) FROM configuracion WHERE Estado == 'active' AND Alimentacion != 'yes' AND Alimentacion != 'no'")
    suspend fun getPriceWorkCount(): Int

    @Query("SELECT * FROM configuracion WHERE Estado == 'archived' ORDER BY PK_ID_Configuracion DESC")
    suspend fun getAlimentArchived(): List<SettingEntity>

    @Query("SELECT * FROM configuracion WHERE Estado == :state AND Alimentacion != 'yes' AND Alimentacion != 'no'")
    suspend fun getPriceWorkState(state: String): List<SettingEntity>

    @Query(
        "SELECT con.Precio, sum(re.Cantidad) as cantidad, sum(re.Cantidad * con.Precio) as total " +
                "FROM configuracion con  " +
                "INNER JOIN Recoleccion re ON con.PK_ID_Configuracion = re.Fk_Configuracion " +
                "WHERE re.Estado == 'active'"
    )
    suspend fun getTotalCollectionActive(): List<totalWeekPdf>

    @Query("Delete FROM Configuracion")
    suspend fun delete()

    // ---- Flow reads (same SQL as the suspend queries above; re-emit when a table changes) ----

    @Query("SELECT * FROM configuracion WHERE Estado == 'active' AND Alimentacion == :aliment")
    fun observeAliment(aliment: String): Flow<List<SettingEntity>>

    @Query("SELECT * FROM configuracion WHERE Estado == 'active' AND Alimentacion != 'yes' " +
           "AND Alimentacion != 'no'")
    fun observePriceWork(): Flow<List<SettingEntity>>

    @Query("SELECT COUNT(*) FROM configuracion WHERE Estado == 'active' AND Alimentacion != 'yes' AND Alimentacion != 'no'")
    fun observePriceWorkCount(): Flow<Int>

    @Query("SELECT * FROM configuracion WHERE Estado == 'archived' ORDER BY PK_ID_Configuracion DESC")
    fun observeAlimentArchived(): Flow<List<SettingEntity>>

    @Query(
        "SELECT con.Precio, sum(re.Cantidad) as cantidad, sum(re.Cantidad * con.Precio) as total " +
                "FROM configuracion con  " +
                "INNER JOIN Recoleccion re ON con.PK_ID_Configuracion = re.Fk_Configuracion " +
                "WHERE re.Estado == 'active'"
    )
    fun observeTotalCollectionActive(): Flow<List<totalWeekPdf>>
}
