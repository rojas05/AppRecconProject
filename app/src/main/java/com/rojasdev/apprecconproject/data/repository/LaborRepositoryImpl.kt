package com.rojasdev.apprecconproject.data.repository

import androidx.room.withTransaction
import com.rojasdev.apprecconproject.data.local.AppDataBase
import kotlinx.coroutines.flow.map
import com.rojasdev.apprecconproject.data.local.dao.RecolectoresDao
import com.rojasdev.apprecconproject.data.local.dao.SettingDao
import com.rojasdev.apprecconproject.data.local.dao.WorkDao
import com.rojasdev.apprecconproject.data.local.mapper.newCollectorEntity
import com.rojasdev.apprecconproject.data.local.mapper.toDomain
import com.rojasdev.apprecconproject.data.local.mapper.toEntity
import com.rojasdev.apprecconproject.domain.model.Collector
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.NewLabor
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.repository.LaborRepository
import javax.inject.Inject

class LaborRepositoryImpl @Inject constructor(
    private val database: AppDataBase,
    private val recolectoresDao: RecolectoresDao,
    private val workDao: WorkDao,
    private val settingDao: SettingDao
) : LaborRepository {
    override suspend fun getWorkers(): List<Collector> = recolectoresDao.getAllWorkMen().map { it.toDomain() }

    override suspend fun addWorker(name: String) = recolectoresDao.add(newCollectorEntity(name, "work-active"))

    override suspend fun deleteWorker(id: Int) = recolectoresDao.deleteCollectorId(id)

    override suspend fun renameWorker(id: Int, name: String) = recolectoresDao.updateCollectorName(id, name)

    override suspend fun getPendingWorkerIds(): List<Long> = workDao.getFkIdCollectors()

    override suspend fun getActivities(): List<PriceSetting> =
        settingDao.getPriceWorkState("active").map { it.toDomain() }

    override suspend fun getRows(paid: Boolean): List<LaborRow> =
        workDao.getLaborRows(if (paid) "archive" else "active").map { it.toDomain() }

    override suspend fun addJornal(labor: NewLabor) = workDao.insert(labor.toEntity())

    override suspend fun updateJornal(id: Int, days: Int, activity: PriceSetting) =
        workDao.updateLabor(id, days, activity.id!!, activity.name)

    override suspend fun payWorker(id: Int) = database.withTransaction {
        recolectoresDao.updateCollectorState(id)
        workDao.updateWorkState(id)
    }

    override fun observeWorkers() = recolectoresDao.observeAllWorkMen().map { l -> l.map { it.toDomain() } }

    override fun observePendingWorkerIds() = workDao.observeFkIdCollectors()

    override fun observeActivities() = settingDao.observePriceWork().map { l -> l.map { it.toDomain() } }

    override fun observeRows(paid: Boolean) =
        workDao.observeLaborRows(if (paid) "archive" else "active").map { l -> l.map { it.toDomain() } }
}
