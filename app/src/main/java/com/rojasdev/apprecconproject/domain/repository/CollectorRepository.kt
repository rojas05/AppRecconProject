package com.rojasdev.apprecconproject.domain.repository

import kotlinx.coroutines.flow.Flow
import com.rojasdev.apprecconproject.domain.model.CollectionEntry
import com.rojasdev.apprecconproject.domain.model.Collector
import com.rojasdev.apprecconproject.domain.model.CollectorTotal

interface CollectorRepository {
    suspend fun getCollectors(): List<Collector>
    suspend fun getCollector(id: Int): Collector?
    /** Returns the id of the new collector. */
    suspend fun addCollector(name: String): Int
    suspend fun renameCollector(id: Int, name: String)
    suspend fun deleteCollector(id: Int)
    /** Marks the collector as paid (legacy behaviour: the collector leaves the active list). */
    suspend fun getPendingCollections(id: Int): List<CollectionEntry>
    suspend fun getPaidCollections(): List<CollectionEntry>
    /** Active collectors with unpaid collections, with what each is owed. */
    suspend fun getCollectorsWithTotal(): List<CollectorTotal>

    // Flow reads: re-emit whenever the stored data changes.
    fun observeCollectors(): Flow<List<Collector>>
    fun observeCollector(id: Int): Flow<Collector?>
    fun observePendingCollections(id: Int): Flow<List<CollectionEntry>>
    fun observePaidCollections(): Flow<List<CollectionEntry>>
    fun observeCollectorsWithTotal(): Flow<List<CollectorTotal>>
}
