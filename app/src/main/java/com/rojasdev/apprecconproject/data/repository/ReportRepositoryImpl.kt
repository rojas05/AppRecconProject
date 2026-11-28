package com.rojasdev.apprecconproject.data.repository

import com.rojasdev.apprecconproject.data.local.dao.RecollectionDao
import com.rojasdev.apprecconproject.data.local.dao.WorkDao
import com.rojasdev.apprecconproject.data.local.mapper.toDomain
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.model.parseDay
import com.rojasdev.apprecconproject.domain.model.reportPeriod
import com.rojasdev.apprecconproject.domain.model.toIso
import com.rojasdev.apprecconproject.domain.repository.ReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import javax.inject.Inject

class ReportRepositoryImpl @Inject constructor(
    private val recollectionDao: RecollectionDao,
    private val workDao: WorkDao
) : ReportRepository {
    override fun observeReport(kind: ReportKind, today: LocalDate): Flow<Report> {
        val period = reportPeriod(kind, today)
        // Dates are stored as "yyyy-MM-dd HH:mm:ss": everything before the day after the period's last day.
        val endExclusive = parseDay(period.end).plusDays(1).toIso()
        return combine(
            recollectionDao.observeCollectionRows(period.start, endExclusive),
            workDao.observeLaborRowsBetween(period.start, endExclusive)
        ) { collections, labor ->
            Report(period, nowString(), collections.map { it.toDomain() }, labor.map { it.toDomain() })
        }
    }
}
