package com.rojasdev.apprecconproject.data.repository

import kotlinx.coroutines.flow.map
import com.rojasdev.apprecconproject.data.local.dao.SettingDao
import com.rojasdev.apprecconproject.data.local.mapper.toDomain
import com.rojasdev.apprecconproject.data.local.mapper.toEntity
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import javax.inject.Inject

class SettingsRepositoryImpl @Inject constructor(
    private val settingDao: SettingDao
) : SettingsRepository {
    override suspend fun getActivePrice(aliment: String): PriceSetting? =
        settingDao.getAliment(aliment).firstOrNull()?.toDomain()

    override suspend fun getActiveWorkPrices(): List<PriceSetting> =
        settingDao.getPriceWork().map { it.toDomain() }

    override suspend fun getArchivedPrices(): List<PriceSetting> =
        settingDao.getAlimentArchived().map { it.toDomain() }

    override suspend fun getWorkPriceCount(): Int = settingDao.getPriceWorkCount()

    override suspend fun updatePrice(current: PriceSetting, newCost: Int) {
        current.id?.let { settingDao.updateConfig(it, "archived") }
        settingDao.insertConfig(PriceSetting(null, current.name, newCost, "active", nowString()).toEntity())
    }

    override suspend fun addWorkPrice(activityName: String, cost: Int) {
        settingDao.insertConfig(PriceSetting(null, activityName, cost, "active", nowString()).toEntity())
    }

    override fun observeActivePrice(aliment: String) = settingDao.observeAliment(aliment).map { l -> l.firstOrNull()?.toDomain() }

    override fun observeActiveWorkPrices() = settingDao.observePriceWork().map { l -> l.map { it.toDomain() } }

    override fun observeArchivedPrices() = settingDao.observeAlimentArchived().map { l -> l.map { it.toDomain() } }

    override fun observeWorkPriceCount() = settingDao.observePriceWorkCount()
}
