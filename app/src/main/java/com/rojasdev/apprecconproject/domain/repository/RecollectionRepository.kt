package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.CollectorKg
import com.rojasdev.apprecconproject.domain.model.NewCollection

interface RecollectionRepository {
    suspend fun addRecollection(collection: NewCollection)
    suspend fun updateCollection(idCollection: Int, date: String, idCollector: Int, kg: Double, feed: Int)
    suspend fun archiveCollection(idCollector: Int)
    /** Ids of collectors that still have unpaid collections. */
    suspend fun getPendingCollectorIds(): List<Long>
    /** Kilos per collector for dates starting with [datePrefix] ("yyyy-MM-dd"). */
    suspend fun getKgByCollector(datePrefix: String): List<CollectorKg>
}
