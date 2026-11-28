package com.rojasdev.apprecconproject.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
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

    override fun observeDailyData(date: String): Flow<DailyAnalyticsData> = combine(
        recolectoresDao.observeDailyCollections("$date%"),
        recolectoresDao.observeDailyWork("$date%"),
        recollectionDao.observeTotalKgDate("$date%"),
        workDao.observeTotalWorkDate("$date%")
    ) { collections, work, totalColl, totalWor ->
        DailyAnalyticsData(
            collectionRecords = collections.filter { it.name_recolector != null }.map { it.toDomain() },
            workRecords = work.filter { it.name_recolector != null }.map { it.toDomain() },
            totalKg = totalColl.Cantidad,
            totalCollectionMoney = totalColl.result,
            totalWorkDays = totalWor.Cantidad,
            totalWorkMoney = totalWor.result
        )
    }

    override fun observeDatesWithCollection() = recollectionDao.observeDateCollection().map { l -> l.map { it.substring(0, 10) } }

    override fun observeDatesWithWork() = workDao.observeDateWork().map { l -> l.map { it.substring(0, 10) } }

    override fun observeKgOn(date: String) = recollectionDao.observeTotalKgDate("$date%").map { it.Cantidad }

    override fun observeLaborOn(date: String) =
        workDao.observeTotalWorkDate("$date%").map { LaborTotals(it.Cantidad.toInt(), it.result) }

    override fun observePendingPayment() =
        settingDao.observeTotalCollectionActive().map { it.firstOrNull()?.total ?: 0.0 }
}
