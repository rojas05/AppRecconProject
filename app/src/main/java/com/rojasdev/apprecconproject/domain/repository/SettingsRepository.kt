package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.PriceSetting

interface SettingsRepository {
    suspend fun getActivePrice(aliment: String): PriceSetting?
    suspend fun getActiveWorkPrices(): List<PriceSetting>
    suspend fun getArchivedPrices(): List<PriceSetting>
    suspend fun getWorkPriceCount(): Int
    /** Archives [current] (none on first run) and stores [newCost] as the active price with the same name. */
    suspend fun updatePrice(current: PriceSetting, newCost: Int)
    suspend fun addWorkPrice(activityName: String, cost: Int)
}
