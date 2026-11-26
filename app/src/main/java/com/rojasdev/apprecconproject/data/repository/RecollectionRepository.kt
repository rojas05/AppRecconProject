package com.rojasdev.apprecconproject.data.repository

import com.rojasdev.apprecconproject.domain.model.CollectorKg
import com.rojasdev.apprecconproject.legacy.data.dao.RecollectionDao
import com.rojasdev.apprecconproject.legacy.data.entities.RecollectionEntity
import javax.inject.Inject

interface RecollectionRepository {
    suspend fun addRecollection(recollection: RecollectionEntity)
    suspend fun updateCollection(idCollection: Int, date: String, idCollector: Int, kg: Double, feed: Int)
    suspend fun archiveCollection(idCollector: Int)
    /** Ids of collectors that still have unpaid collections. */
    suspend fun getPendingCollectorIds(): List<Long>
    /** Kilos per collector for dates starting with [datePrefix] ("yyyy-MM-dd"). */
    suspend fun getKgByCollector(datePrefix: String): List<CollectorKg>
}

class RecollectionRepositoryImpl @Inject constructor(
    private val recollectionDao: RecollectionDao
) : RecollectionRepository {
    override suspend fun addRecollection(recollection: RecollectionEntity) {
        recollectionDao.addRecollection(recollection)
    }

    override suspend fun updateCollection(idCollection: Int, date: String, idCollector: Int, kg: Double, feed: Int) {
        recollectionDao.updateCollection(idCollection, date, idCollector, kg, feed)
    }

    override suspend fun archiveCollection(idCollector: Int) {
        recollectionDao.updateCollectionState(idCollector)
    }

    override suspend fun getPendingCollectorIds(): List<Long> = recollectionDao.getFkIdCollectors()

    override suspend fun getKgByCollector(datePrefix: String): List<CollectorKg> =
        recollectionDao.getKgByCollector("$datePrefix%")
}
