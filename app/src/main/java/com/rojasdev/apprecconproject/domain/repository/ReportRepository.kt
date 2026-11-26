package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

interface ReportRepository {
    /** The report of the period ([ReportKind]) that contains [today]; re-emits when collections or jornales change. */
    fun observeReport(kind: ReportKind, today: Calendar = Calendar.getInstance()): Flow<Report>
}
