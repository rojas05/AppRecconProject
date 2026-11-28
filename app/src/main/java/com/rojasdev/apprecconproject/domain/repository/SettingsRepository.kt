package com.rojasdev.apprecconproject.domain.repository

import kotlinx.coroutines.flow.Flow
import com.rojasdev.apprecconproject.domain.model.PriceSetting

interface SettingsRepository {
    suspend fun getActivePrice(aliment: String): PriceSetting?
    suspend fun getActiveWorkPrices(): List<PriceSetting>
    suspend fun getArchivedPrices(): List<PriceSetting>
    suspend fun getWorkPriceCount(): Int
    /** Archives [current] (none on first run) and stores [newCost] as the active price with the same name. */
    suspend fun updatePrice(current: PriceSetting, newCost: Int)
    suspend fun addWorkPrice(activityName: String, cost: Int)

    fun observeActivePrice(aliment: String): Flow<PriceSetting?>
    fun observeActiveWorkPrices(): Flow<List<PriceSetting>>
    fun observeArchivedPrices(): Flow<List<PriceSetting>>
    fun observeWorkPriceCount(): Flow<Int>
}
