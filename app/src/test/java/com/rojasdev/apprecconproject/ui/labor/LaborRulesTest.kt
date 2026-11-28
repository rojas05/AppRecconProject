package com.rojasdev.apprecconproject.ui.labor

import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.groupByDay
import com.rojasdev.apprecconproject.domain.model.laborPaidWeeks
import com.rojasdev.apprecconproject.domain.model.laborAmount
import com.rojasdev.apprecconproject.domain.model.laborTotals
import com.rojasdev.apprecconproject.domain.model.laborWorkerGroups
import com.rojasdev.apprecconproject.domain.model.payRows
import com.rojasdev.apprecconproject.domain.model.stepDays
import org.junit.Assert.assertEquals
import org.junit.Test

class LaborRulesTest {
    private fun row(id: Int, worker: Int, name: String, days: Int, price: Int, date: String, activity: String = "Desyerbe") =
        LaborRow(id, worker, name, activity, days, price, "active", date, 1)

    private val rows = listOf(
        row(1, 1, "Jairo", 3, 50_000, "2026-11-24 08:00:00"),
        row(2, 2, "Luz", 2, 50_000, "2026-11-24 09:00:00", "Abonado"),
        row(3, 1, "Jairo", 1, 55_000, "2026-11-20 09:00:00", "Fumigación")
    )

    @Test fun `amount is days times the activity price`() = assertEquals(150_000.0, laborAmount(3, 50_000), 0.0)

    @Test fun `stepper never goes below one or above 99`() {
        assertEquals(1, stepDays(1, -1))
        assertEquals(4, stepDays(3, 1))
        assertEquals(99, stepDays(99, 1))
    }

    @Test fun `totals add days and money`() {
        val t = laborTotals(rows)
        assertEquals(6, t.days)
        assertEquals(305_000.0, t.amount, 0.0)
    }

    @Test fun `days are grouped newest first`() {
        val groups = groupByDay(rows)
        assertEquals(listOf("2026-11-24", "2026-11-20"), groups.map { it.first })
        assertEquals(2, groups[0].second.size)
    }

    @Test fun `pay list sums pending jornales per worker`() {
        val pay = payRows(rows)
        assertEquals(listOf("Jairo", "Luz"), pay.map { it.name })
        assertEquals(4, pay[0].days)
        assertEquals(205_000.0, pay[0].total, 0.0)
    }

    @Test fun `paid jornales group by week then by worker`() {
        val weeks = laborPaidWeeks(rows)
        assertEquals(2, weeks.size)
        assertEquals("2026-11-23", weeks[0].start)
        assertEquals(2, weeks[0].items.size)
        assertEquals(1, weeks[1].items.size)
    }

    @Test fun `pending rows are grouped per worker, most recent jornal first`() {
        val groups = laborWorkerGroups(rows)
        assertEquals(listOf("Luz", "Jairo"), groups.map { it.name })
        val jairo = groups[1]
        assertEquals(1, jairo.workerId)
        assertEquals(4, jairo.days)
        assertEquals(205_000.0, jairo.total, 0.0)
        assertEquals(listOf(1, 3), jairo.rows.map { it.id })
    }

    @Test fun `a worker with the newest jornal comes first`() {
        val more = rows + row(4, 1, "Jairo", 1, 50_000, "2026-11-26 10:00:00")
        assertEquals(listOf("Jairo", "Luz"), laborWorkerGroups(more).map { it.name })
    }

    @Test fun `workers without pending jornales are listed after the others, by name`() {
        val groups = laborWorkerGroups(rows, workers = mapOf(1 to "Jairo", 2 to "Luz", 9 to "Ana", 7 to "Pedro"))
        assertEquals(listOf("Luz", "Jairo", "Ana", "Pedro"), groups.map { it.name })
        val ana = groups[2]
        assertEquals(0, ana.days)
        assertEquals(0.0, ana.total, 0.0)
        assertEquals(emptyList<Int>(), ana.rows.map { it.id })
    }
}
