package com.rojasdev.apprecconproject.domain.repository

import kotlinx.coroutines.flow.Flow
import com.rojasdev.apprecconproject.domain.model.CollectorKg
import com.rojasdev.apprecconproject.domain.model.NewCollection

interface RecollectionRepository {
    suspend fun addRecollection(collection: NewCollection)
    suspend fun updateCollection(idCollection: Int, date: String, idCollector: Int, kg: Double, feed: Int)
    /** Pays a collector: archives the collector and its pending collections in one transaction (legacy order). */
    suspend fun payCollector(idCollector: Int)
    /** Ids of collectors that still have unpaid collections. */
    suspend fun getPendingCollectorIds(): List<Long>
    /** Kilos per collector for dates starting with [datePrefix] ("yyyy-MM-dd"). */
    suspend fun getKgByCollector(datePrefix: String): List<CollectorKg>

    fun observePendingCollectorIds(): Flow<List<Long>>
    fun observeKgByCollector(datePrefix: String): Flow<List<CollectorKg>>
}
