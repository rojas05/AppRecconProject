package com.rojasdev.apprecconproject.data.repository

import com.rojasdev.apprecconproject.legacy.data.dao.RecolectoresDao
import com.rojasdev.apprecconproject.legacy.data.dataModel.collectorCollection
import com.rojasdev.apprecconproject.legacy.data.entities.RecolectoresEntity
import javax.inject.Inject

interface CollectorRepository {
    suspend fun getCollectors(): List<RecolectoresEntity>
    suspend fun getCollector(id: Int): RecolectoresEntity?
    suspend fun addCollector(name: String)
    suspend fun renameCollector(id: Int, name: String)
    suspend fun deleteCollector(id: Int)
    /** Marks the collector as paid (legacy behaviour: the collector leaves the active list). */
    suspend fun markPaid(id: Int)
    suspend fun getPendingCollections(id: Int): List<collectorCollection>
    suspend fun getPaidCollections(): List<collectorCollection>
}

class CollectorRepositoryImpl @Inject constructor(
    private val recolectoresDao: RecolectoresDao
) : CollectorRepository {
    override suspend fun getCollectors(): List<RecolectoresEntity> = recolectoresDao.getAllRecolector()

    override suspend fun getCollector(id: Int): RecolectoresEntity? = recolectoresDao.getCollector(id)

    override suspend fun addCollector(name: String) {
        recolectoresDao.add(RecolectoresEntity(null, name, "active"))
    }

    override suspend fun renameCollector(id: Int, name: String) = recolectoresDao.updateCollectorName(id, name)

    override suspend fun deleteCollector(id: Int) = recolectoresDao.deleteCollectorId(id)

    override suspend fun markPaid(id: Int) = recolectoresDao.updateCollectorState(id)

    override suspend fun getPendingCollections(id: Int): List<collectorCollection> =
        recolectoresDao.getCollectorAndCollection("active", id)

    override suspend fun getPaidCollections(): List<collectorCollection> = recolectoresDao.getPaidCollections()
}
