package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ReportRepository {
    /** The report of the period ([ReportKind]) that contains [today]; re-emits when collections or jornales change. */
    fun observeReport(kind: ReportKind, today: LocalDate = LocalDate.now()): Flow<Report>
}
