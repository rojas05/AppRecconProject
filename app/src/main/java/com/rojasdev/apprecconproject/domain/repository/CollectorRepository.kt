package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.CollectionEntry
import com.rojasdev.apprecconproject.domain.model.Collector
import com.rojasdev.apprecconproject.domain.model.CollectorTotal

interface CollectorRepository {
    suspend fun getCollectors(): List<Collector>
    suspend fun getCollector(id: Int): Collector?
    suspend fun addCollector(name: String)
    suspend fun renameCollector(id: Int, name: String)
    suspend fun deleteCollector(id: Int)
    /** Marks the collector as paid (legacy behaviour: the collector leaves the active list). */
    suspend fun markPaid(id: Int)
    suspend fun getPendingCollections(id: Int): List<CollectionEntry>
    suspend fun getPaidCollections(): List<CollectionEntry>
    /** Active collectors with unpaid collections, with what each is owed. */
    suspend fun getCollectorsWithTotal(): List<CollectorTotal>
}
