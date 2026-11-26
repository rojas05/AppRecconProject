package com.rojasdev.apprecconproject.data.repository

import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.legacy.data.dao.RecolectoresDao
import com.rojasdev.apprecconproject.legacy.data.dao.SettingDao
import com.rojasdev.apprecconproject.legacy.data.dao.WorkDao
import com.rojasdev.apprecconproject.legacy.data.entities.RecolectoresEntity
import com.rojasdev.apprecconproject.legacy.data.entities.SettingEntity
import com.rojasdev.apprecconproject.legacy.data.entities.WorkEntity
import javax.inject.Inject

/** Jornales: workers are collectors with state 'work-active'; jornal state 'active' = unpaid, 'archive' = paid. */
interface LaborRepository {
    suspend fun getWorkers(): List<RecolectoresEntity>
    suspend fun addWorker(name: String)
    suspend fun deleteWorker(id: Int)
    suspend fun getPendingWorkerIds(): List<Long>
    /** Active work prices; each one is an activity (its name lives in the `feeding` column). */
    suspend fun getActivities(): List<SettingEntity>
    suspend fun getRows(paid: Boolean): List<LaborRow>
    suspend fun addJornal(workerId: Int, days: Int, activity: SettingEntity, date: String)
    suspend fun updateJornal(id: Int, days: Int, activity: SettingEntity)
    /** Legacy order: worker first, then its jornales. */
    suspend fun payWorker(id: Int)
}

class LaborRepositoryImpl @Inject constructor(
    private val recolectoresDao: RecolectoresDao,
    private val workDao: WorkDao,
    private val settingDao: SettingDao
) : LaborRepository {
    override suspend fun getWorkers() = recolectoresDao.getAllWorkMen()

    override suspend fun addWorker(name: String) = recolectoresDao.add(RecolectoresEntity(null, name, "work-active"))

    override suspend fun deleteWorker(id: Int) = recolectoresDao.deleteCollectorId(id)

    override suspend fun getPendingWorkerIds() = workDao.getFkIdCollectors()

    override suspend fun getActivities() = settingDao.getPriceWorkState("active")

    override suspend fun getRows(paid: Boolean) = workDao.getLaborRows(if (paid) "archive" else "active")

    override suspend fun addJornal(workerId: Int, days: Int, activity: SettingEntity, date: String) =
        workDao.insert(WorkEntity(null, days, activity.feeding, date, "active", workerId, activity.Id!!))

    override suspend fun updateJornal(id: Int, days: Int, activity: SettingEntity) =
        workDao.updateLabor(id, days, activity.Id!!, activity.feeding)

    override suspend fun payWorker(id: Int) {
        recolectoresDao.updateCollectorState(id)
        workDao.updateWorkState(id)
    }
}
