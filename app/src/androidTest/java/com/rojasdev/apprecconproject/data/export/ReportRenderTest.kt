package com.rojasdev.apprecconproject.data.export

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rojasdev.apprecconproject.domain.model.CollectionEntry
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.collectionReceipt
import com.rojasdev.apprecconproject.domain.model.laborReceipt
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.reportPeriod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * Generates every document the app exports from sample data, on a real device.
 * The files stay in filesDir/render so they can be pulled and inspected:
 * `adb exec-out run-as com.rojasdev.apprecconproject cat files/render/<name>`.
 */
@RunWith(AndroidJUnit4::class)
class ReportRenderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val exporter = ReportExporterImpl(context)
    private val dir = File(context.filesDir, "render").apply { mkdirs() }

    private val names = listOf("Ana María Rojas", "Carlos Pérez", "Luz Dary Gómez", "Jhon Fredy Ruiz", "Marta Lucía Ospina", "Wilson Cárdenas")

    /** Six collectors picking every day of 2026; the price changes from 650/850 to 700/900 on 3 November. */
    private val collections: List<CollectionEntry> = buildList {
        var id = 1
        var day = LocalDate.of(2026, 1, 1)
        while (day.year == 2026) {
            names.forEachIndexed { i, name ->
                if ((day.dayOfYear + i) % 4 != 0) {
                    val feeding = if (i % 3 == 0) "no" else "yes"
                    val newPrice = day >= LocalDate.of(2026, 11, 3)
                    val price = if (feeding == "yes") (if (newPrice) 700.0 else 650.0) else (if (newPrice) 900.0 else 850.0)
                    val kg = 35.0 + (day.dayOfMonth * 7 + i * 13) % 50 + 0.5 * (i % 2)
                    add(CollectionEntry(id++, i + 1, name, kg, kg * price, price, feeding, "$day 09:30:00", if (day < LocalDate.of(2026, 11, 20) || id % 3 != 0) "archive" else "active"))
                }
            }
            day = day.plusDays(1)
        }
    }

    private val labor: List<LaborRow> = buildList {
        val jobs = listOf(Triple("Desyerbe", "Jairo Mena", 50_000), Triple("Abonado", "Luis Ángel Toro", 55_000), Triple("Fumigación", "Jairo Mena", 60_000), Triple("Poda", "Rubén Darío Silva", 50_000))
        var id = 1
        var day = LocalDate.of(2026, 1, 5)
        while (day.year == 2026) {
            jobs.forEachIndexed { i, (activity, worker, price) ->
                if ((day.dayOfYear + i) % 3 == 0) add(LaborRow(id++, i + 1, worker, activity, 1 + (day.dayOfMonth + i) % 2, price, if (day < LocalDate.of(2026, 11, 20) || id % 2 == 0) "archive" else "active", "$day 07:00:00", 1))
            }
            day = day.plusDays(1)
        }
    }

    /** One collector weighing four times every day of the week: the per-day history needs a second page. */
    private fun longWeek(start: String): List<CollectionEntry> {
        val monday = LocalDate.parse(start)
        return (0L..6L).flatMap { d ->
            (0..3).map { n ->
                val feeding = if (n % 2 == 0) "yes" else "no"
                val price = if (feeding == "yes") 700.0 else 900.0
                val kg = 12.0 + n * 3 + d
                CollectionEntry((d * 4 + n).toInt() + 1, 1, names[0], kg, kg * price, price, feeding, "${monday.plusDays(d)} %02d:15:00".format(7 + n * 2))
            }
        }
    }

    private fun report(kind: ReportKind): Report {
        val period = reportPeriod(kind, LocalDate.of(2026, 11, 25))
        fun inPeriod(date: String) = date.take(10) >= period.start && date.take(10) <= period.end
        return Report(period, "2026-11-29 16:15:00", collections.filter { inPeriod(it.date) }, labor.filter { inPeriod(it.date) })
    }

    private fun write(name: String, block: suspend (java.io.OutputStream) -> Unit): File {
        val file = File(dir, name)
        file.outputStream().use { runBlocking { block(it) } }
        return file
    }

    private fun assertStartsWith(file: File, magic: String) =
        assertArrayEquals(file.name, magic.toByteArray(), file.readBytes().copyOf(magic.length))

    @Test
    fun exportsEveryDocument() {
        ReportKind.entries.forEach { kind ->
            val r = report(kind)
            assertStartsWith(write("informe_${kind.name.lowercase()}.pdf") { exporter.exportPdf(r, it) }, "%PDF")
            assertStartsWith(write("informe_${kind.name.lowercase()}.xlsx") { exporter.exportXlsx(r, it) }, "PK")
        }
        val week = report(ReportKind.Weekly)
        val receipts = mapOf(
            "comprobante_recoleccion.pdf" to collectionReceipt(week.collections, 1, week.period.start, week.generatedAt),
            "comprobante_jornales.pdf" to laborReceipt(week.labor, 1, week.period.start, week.generatedAt),
            "comprobante_recoleccion_largo.pdf" to collectionReceipt(longWeek(week.period.start), 1, week.period.start, week.generatedAt)
        )
        receipts.forEach { (name, receipt) ->
            assertStartsWith(write(name) { exporter.exportReceiptPdf(requireNotNull(receipt) { name }, it) }, "%PDF")
        }
    }
}
