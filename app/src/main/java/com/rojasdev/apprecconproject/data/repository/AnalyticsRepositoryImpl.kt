package com.rojasdev.apprecconproject.data.repository

import com.rojasdev.apprecconproject.data.local.mapper.toDomain
import com.rojasdev.apprecconproject.domain.model.DailyAnalyticsData
import com.rojasdev.apprecconproject.domain.model.DailyCollection
import com.rojasdev.apprecconproject.domain.model.DailyLabor
import com.rojasdev.apprecconproject.domain.repository.AnalyticsRepository
import com.rojasdev.apprecconproject.domain.model.LaborTotals
import com.rojasdev.apprecconproject.data.local.dao.RecolectoresDao
import com.rojasdev.apprecconproject.data.local.dao.RecollectionDao
import com.rojasdev.apprecconproject.data.local.dao.SettingDao
import com.rojasdev.apprecconproject.data.local.dao.WorkDao
import javax.inject.Inject

class AnalyticsRepositoryImpl @Inject constructor(
    private val recolectoresDao: RecolectoresDao,
    private val recollectionDao: RecollectionDao,
    private val workDao: WorkDao,
    private val settingDao: SettingDao
) : AnalyticsRepository {

    override suspend fun getDailyData(date: String): DailyAnalyticsData {
        val collectionRecords = mutableListOf<DailyCollection>()
        val workRecords = mutableListOf<DailyLabor>()
        
        val allIds = recolectoresDao.getAll()
        for (id in allIds) {
            val coll = recolectoresDao.getAllCollectorAndCollectionId("$date%", id.toInt())
            if (coll.isNotEmpty() && coll[0].name_recolector != null) {
                collectionRecords.add(coll[0].toDomain())
            }
            
            val work = recolectoresDao.getAllCollectorAndWorkId("$date%", id.toInt())
            if (work.isNotEmpty() && work[0].name_recolector != null) {
                workRecords.add(work[0].toDomain())
            }
        }

        val totalColl = recollectionDao.getTotalKgDate("$date%")
        val totalWor = workDao.getTotalWorkDate("$date%")

        return DailyAnalyticsData(
            collectionRecords = collectionRecords,
            workRecords = workRecords,
            totalKg = totalColl.Cantidad,
            totalCollectionMoney = totalColl.result,
            totalWorkDays = totalWor.Cantidad,
            totalWorkMoney = totalWor.result
        )
    }

    override suspend fun getDatesWithCollection(): List<String> {
        return recollectionDao.getDateCollection().map { it.substring(0, 10) }
    }

    override suspend fun getDatesWithWork(): List<String> {
        return workDao.getDateWork().map { it.substring(0, 10) }
    }

    override suspend fun getKgOn(date: String): Double =
        recollectionDao.getTotalKgDate("$date%").Cantidad

    override suspend fun getLaborOn(date: String): LaborTotals =
        workDao.getTotalWorkDate("$date%").let { LaborTotals(it.Cantidad.toInt(), it.result) }

    override suspend fun getPendingPayment(): Double =
        settingDao.getTotalCollectionActive().firstOrNull()?.total ?: 0.0
}
