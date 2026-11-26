package com.rojasdev.apprecconproject.data.repository

import kotlinx.coroutines.flow.map
import com.rojasdev.apprecconproject.data.local.dao.RecollectionDao
import com.rojasdev.apprecconproject.data.local.mapper.toDomain
import com.rojasdev.apprecconproject.data.local.mapper.toEntity
import com.rojasdev.apprecconproject.domain.model.CollectorKg
import com.rojasdev.apprecconproject.domain.model.NewCollection
import com.rojasdev.apprecconproject.domain.repository.RecollectionRepository
import javax.inject.Inject

class RecollectionRepositoryImpl @Inject constructor(
    private val recollectionDao: RecollectionDao
) : RecollectionRepository {
    override suspend fun addRecollection(collection: NewCollection) {
        recollectionDao.addRecollection(collection.toEntity())
    }

    override suspend fun updateCollection(idCollection: Int, date: String, idCollector: Int, kg: Double, feed: Int) {
        recollectionDao.updateCollection(idCollection, date, idCollector, kg, feed)
    }

    override suspend fun archiveCollection(idCollector: Int) {
        recollectionDao.updateCollectionState(idCollector)
    }

    override suspend fun getPendingCollectorIds(): List<Long> = recollectionDao.getFkIdCollectors()

    override suspend fun getKgByCollector(datePrefix: String): List<CollectorKg> =
        recollectionDao.getKgByCollector("$datePrefix%").map { it.toDomain() }

    override fun observePendingCollectorIds() = recollectionDao.observeFkIdCollectors()

    override fun observeKgByCollector(datePrefix: String) =
        recollectionDao.observeKgByCollector("$datePrefix%").map { l -> l.map { it.toDomain() } }
}
