package com.rojasdev.apprecconproject.data.repository

import com.rojasdev.apprecconproject.data.local.dao.RecolectoresDao
import com.rojasdev.apprecconproject.data.local.mapper.newCollectorEntity
import com.rojasdev.apprecconproject.data.local.mapper.toDomain
import com.rojasdev.apprecconproject.domain.model.CollectionEntry
import com.rojasdev.apprecconproject.domain.model.Collector
import com.rojasdev.apprecconproject.domain.model.CollectorTotal
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import javax.inject.Inject

class CollectorRepositoryImpl @Inject constructor(
    private val recolectoresDao: RecolectoresDao
) : CollectorRepository {
    override suspend fun getCollectors(): List<Collector> = recolectoresDao.getAllRecolector().map { it.toDomain() }

    override suspend fun getCollector(id: Int): Collector? = recolectoresDao.getCollector(id)?.toDomain()

    override suspend fun addCollector(name: String) {
        recolectoresDao.add(newCollectorEntity(name, "active"))
    }

    override suspend fun renameCollector(id: Int, name: String) = recolectoresDao.updateCollectorName(id, name)

    override suspend fun deleteCollector(id: Int) = recolectoresDao.deleteCollectorId(id)

    override suspend fun markPaid(id: Int) = recolectoresDao.updateCollectorState(id)

    override suspend fun getPendingCollections(id: Int): List<CollectionEntry> =
        recolectoresDao.getCollectorAndCollection("active", id).map { it.toDomain() }

    override suspend fun getPaidCollections(): List<CollectionEntry> =
        recolectoresDao.getPaidCollections().map { it.toDomain() }

    override suspend fun getCollectorsWithTotal(): List<CollectorTotal> {
        val result = mutableListOf<CollectorTotal>()
        for (id in recolectoresDao.getIDCollectors()) {
            val total = recolectoresDao.getCollectorAndCollectionTotal(id.toInt())
            if (total.isNotEmpty() && total[0].name_recolector != null) {
                result.add(total[0].toDomain())
            }
        }
        return result
    }
}
