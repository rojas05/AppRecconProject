package com.rojasdev.apprecconproject.domain.repository

import kotlinx.coroutines.flow.Flow
import com.rojasdev.apprecconproject.domain.model.Collector
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.NewLabor
import com.rojasdev.apprecconproject.domain.model.PriceSetting

/** Jornales: workers are collectors with state 'work-active'; jornal state 'active' = unpaid, 'archive' = paid. */
interface LaborRepository {
    suspend fun getWorkers(): List<Collector>
    suspend fun addWorker(name: String)
    suspend fun deleteWorker(id: Int)
    suspend fun renameWorker(id: Int, name: String)
    suspend fun getPendingWorkerIds(): List<Long>
    /** Active work prices; each one is an activity. */
    suspend fun getActivities(): List<PriceSetting>
    suspend fun getRows(paid: Boolean): List<LaborRow>
    suspend fun addJornal(labor: NewLabor)
    suspend fun updateJornal(id: Int, days: Int, activity: PriceSetting)
    /** Legacy order: worker first, then its jornales. */
    suspend fun payWorker(id: Int)

    fun observeWorkers(): Flow<List<Collector>>
    fun observePendingWorkerIds(): Flow<List<Long>>
    fun observeActivities(): Flow<List<PriceSetting>>
    fun observeRows(paid: Boolean): Flow<List<LaborRow>>
}
