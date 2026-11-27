package com.rojasdev.apprecconproject.data.export

import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.CollectionEntry
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File

/** The workbook of PlantillaExcel, built without an Android Context: strings come from the real res/values files. */
class XlsxReportTest {
    private val strings: Map<Int, String> by lazy {
        val byName = File("src/main/res/values").listFiles { f -> f.name.startsWith("strings") }!!
            .flatMap { f -> Regex("<string name=\"(\\w+)\">(.*?)</string>").findAll(f.readText()).map { it.groupValues[1] to it.groupValues[2] } }
            .toMap()
        R.string::class.java.fields.mapNotNull { f ->
            byName[f.name]?.let { f.getInt(null) to it.replace("\\'", "'").replace("&amp;", "&") }
        }.toMap()
    }

    private val texts = XlsxTexts(
        str = { id, args -> String.format(strings.getValue(id), *args) },
        periodLabel = "23 al 29 de noviembre de 2026",
        shortLabels = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"),
        feeding = { if (it == "yes") "Con alimentación" else "Sin alimentación" }
    )

    private fun collection(id: Int, name: String, kg: Double, price: Double, feeding: String, date: String, status: String = "active") =
        CollectionEntry(id, name.length, name, kg, kg * price, price, feeding, date, status)

    private val report = Report(
        ReportPeriod(ReportKind.Weekly, "2026-11-23", "2026-11-29"),
        "2026-11-26 16:15:00",
        listOf(
            collection(1, "Rosa", 10.0, 700.0, "yes", "2026-11-23"),
            collection(2, "Rosa", 5.0, 700.0, "yes", "2026-11-24"),
            collection(3, "Jairo", 8.0, 900.0, "no", "2026-11-23", "archive")
        ),
        listOf(
            LaborRow(1, 1, "Luis", "Poda", 2, 50_000, "active", "2026-11-23", 1),
            LaborRow(2, 1, "Luis", "Poda", 1, 50_000, "active", "2026-11-25", 1)
        )
    )

    private val png = byteArrayOf(9, 9, 9)
    private val sheets = buildReportSheets(texts, report, logoPng = png, stampPng = byteArrayOf(7, 7))
    private fun XSheet.text(r: Int, c: Int) = rows[r].getOrNull(c)?.value
    private fun XSheet.style(r: Int, c: Int) = rows[r][c]!!.style

    @Test
    fun theTitleReadsLikeTheBoardInsteadOfTheOldRawDates() {
        val main = sheets[0]
        assertEquals("Reporte semanal del 23 al 29 de noviembre de 2026", main.text(0, 2))
        assertEquals(XStyle.Title, main.style(0, 2))
        assertEquals("C1:M1", main.merges.first()) // up to the cell kept for the farm name
        assertNull(main.rows[0].getOrNull(13)) // farm name is out of scope: empty, no placeholder
    }

    @Test
    fun theWordmarkIsRedAndBoldAndTheStripesAreCellFills() {
        val main = sheets[0]
        assertEquals("Reccon", main.text(0, 1))
        assertEquals("A60E18", main.style(0, 1).font.color)
        assertTrue(main.style(0, 1).font.bold)
        val stripe = main.rows[1]
        assertEquals(listOf("A60E18", "A60E18"), stripe.take(2).map { it!!.style.fill })
        assertTrue(stripe.drop(2).all { it!!.style.fill == "065C19" })
        assertEquals(14, stripe.size)
        assertTrue(main.rowHeights.getValue(1) < 10.0)
    }

    @Test
    fun weeklyHeadersUseFullDayNamesAndTemplateWidths() {
        val main = sheets[0]
        assertEquals(
            listOf("No.", "Nombre", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo", "Total KG", "Precio por KG", "Total a pagar", "Alimentación", "Estado"),
            main.rows[2].map { it!!.value }
        )
        assertTrue(main.rows[2].all { it!!.style.fill == "065C19" && it.style.font.color == "FFFFFF" && it.style.font.bold })
        assertEquals(XAlign.Right, main.style(2, 9).align) // number headers right-aligned
        assertEquals(6.6, main.widths[0], 0.01)
        assertEquals(26.0, main.widths[1], 0.01) // wide enough for "SUBTOTAL SIN ALIMENTACIÓN"
        assertEquals(14, main.widths.size)
    }

    @Test
    fun bodyRowsAreZebraStripedBorderedAndTheTotalIsPaleYellow() {
        val main = sheets[0]
        assertEquals("Jairo", main.text(3, 1)) // collectorLines sorts by name
        assertEquals("Rosa", main.text(4, 1))
        assertTrue(main.rows[3].all { it!!.style.fill != "F7F3EC" })
        assertTrue(main.rows[4].all { it!!.style.fill == "F7F3EC" })
        assertTrue(main.rows[3].all { it!!.style.border } && main.rows[4].all { it!!.style.border })
        val total = main.rows[7] // two feeding subtotals sit between the lines and the total
        assertEquals("TOTAL GENERAL", total[1]!!.value)
        assertTrue(total.all { it!!.style.fill == "FFF4C7" && it.style.font.bold })
        assertEquals(23.0, total[9]!!.value)
        assertEquals(17_700.0, total[11]!!.value)
    }

    @Test
    fun processedLineEndsWithTheProductName() {
        val last = sheets[0].rows.last()[0]!!.value as String
        assertTrue(last, last.startsWith("Procesado en: 26 de noviembre de 2026, 4:15"))
        assertTrue(last, last.endsWith(" · Recolección y Contabilidad"))
    }

    @Test
    fun laborSheetHasOneColumnPerDayAndBlankZeros() {
        val labor = sheets[1]
        assertEquals("Jornales del 23 al 29 de noviembre de 2026", labor.text(0, 2))
        assertEquals(
            listOf("No.", "Trabajador", "Actividad", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom", "Total jornales", "Valor jornal", "Total a pagar", "Estado"),
            labor.rows[2].map { it!!.value }
        )
        assertTrue(labor.rows[2].all { it!!.style.fill == "FACC15" && it.style.font.color == "0F1C12" })
        val line = labor.rows[3]
        assertEquals(listOf("Luis", "Poda"), listOf(line[1]!!.value, line[2]!!.value))
        assertEquals(listOf<Any?>(2, null, 1, null, null, null, null), line.subList(3, 10).map { it!!.value })
        assertEquals(3, line[10]!!.value)
        assertEquals(50_000, line[11]!!.value)
        assertEquals(150_000.0, line[12]!!.value)
        assertEquals("FFFFFF", labor.style(3, 1).fill ?: "FFFFFF")
        val total = labor.rows[4]
        assertEquals("TOTAL GENERAL", total[1]!!.value)
        assertEquals(listOf<Any?>(2, null, 1, null, null, null, null), total.subList(3, 10).map { it!!.value })
        assertEquals(3, total[10]!!.value)
        assertEquals(150_000.0, total[12]!!.value)
        assertTrue(total.all { it!!.style.fill == "FFF4C7" })
    }

    @Test
    fun feedingSubtotalsSitBeforeTheTotalAndAddUpToIt() {
        val main = sheets[0]
        val yes = main.rows[5]
        val no = main.rows[6]
        assertEquals(listOf("SUBTOTAL CON ALIMENTACIÓN", "SUBTOTAL SIN ALIMENTACIÓN"), listOf(yes[1]!!.value, no[1]!!.value))
        assertEquals(listOf(15.0, 8.0), listOf(yes[9]!!.value, no[9]!!.value))
        assertEquals(listOf(700, 900), listOf(yes[10]!!.value, no[10]!!.value))
        assertEquals(listOf(10_500.0, 7_200.0), listOf(yes[11]!!.value, no[11]!!.value))
        assertEquals(main.rows[7][11]!!.value as Double, (yes[11]!!.value as Double) + (no[11]!!.value as Double), 0.0)
        assertEquals(10.0 + 5.0, yes.subList(2, 9).sumOf { (it!!.value as Double) }, 0.0)
    }

    @Test
    fun everyLineSaysPaidOrPendingAndASingleFeedingHasNoSubtotals() {
        val main = sheets[0]
        // Jairo is fully paid; Rosa still has open collections.
        assertEquals(listOf("Pagado", "Por pagar"), listOf(main.text(3, 13), main.text(4, 13)))
        assertEquals("Por pagar", sheets[1].text(3, 13)) // Luis' jornales are open
        val single = buildReportSheets(texts, report.copy(collections = report.collections.take(2)), null, null)[0]
        assertTrue(single.rows.none { r -> (r.getOrNull(1)?.value as? String)?.startsWith("SUBTOTAL") == true })
    }

    @Test
    fun monthlyAndAnnualSheetsStillCarryTheSameColumns() {
        val monthly = report.copy(period = ReportPeriod(ReportKind.Monthly, "2026-11-01", "2026-11-30"))
        val main = buildReportSheets(texts, monthly, null, null)[0]
        assertEquals("Estado", main.rows[2].last()!!.value)
        assertTrue(main.rows.any { (it.getOrNull(1)?.value as? String)?.startsWith("SUBTOTAL CON") == true })
    }

    @Test
    fun laborZebraUsesTheYellowTint() {
        val twoLines = report.copy(labor = report.labor + LaborRow(3, 2, "Ana", "Riego", 1, 40_000, "active", "2026-11-24", 2))
        val labor = buildReportSheets(texts, twoLines, null, null)[1]
        assertEquals("FFFBEA", labor.style(4, 1).fill) // second body row
    }

    @Test
    fun summarySheetListsConceptValueAndDetail() {
        val sum = sheets[2]
        assertEquals("Resumen de la semana", sum.text(0, 1))
        assertEquals("23 al 29 de noviembre de 2026", sum.text(0, 2))
        assertEquals(XAlign.Right, sum.style(0, 2).align)
        assertEquals(listOf("Concepto", "Valor", "Detalle"), sum.rows[2].map { it!!.value })
        val body = sum.rows.subList(3, 9).map { r -> r.map { it?.value } }
        assertEquals(
            listOf(
                listOf("Kilos recolectados", 23.0, "2 recolectores, lunes a domingo"),
                listOf("Pago de recolección", 17_700.0, "Con y sin alimentación"),
                listOf("Jornales trabajados", 3, "1 actividad"),
                listOf("Pago de jornales", 150_000.0, "Según el precio de cada actividad"),
                listOf("Precio por kilo", "$ 700 / $ 900", "Con alimentación / sin alimentación"),
                listOf("TOTAL GENERAL", 167_700.0, null)
            ),
            body
        )
        assertEquals("F7F3EC", sum.style(4, 0).fill)
        assertEquals(XNum.KgUnit, sum.style(3, 1).num)
        assertTrue(sum.rows[8].all { it!!.style.fill == "FFF4C7" })
    }

    @Test
    fun logoAndStampAreEmbedded() {
        assertEquals(1, sheets[0].images.count { it.png === png })
        val stamp = sheets[0].images.single { it.png !== png }
        assertEquals(-6, stamp.rotationDeg)
        assertTrue(stamp.row >= sheets[0].rows.size - 4) // under the table, beside the processed line
        sheets.forEach { assertEquals(2, it.images.size) }
        assertTrue(buildReportSheets(texts, report, logoPng = null, stampPng = null).all { it.images.isEmpty() })
    }

    @Test
    fun theWholeWorkbookIsWrittenAsOnePackage() {
        val out = ByteArrayOutputStream()
        XlsxWriter.write(sheets, out)
        assertTrue(out.size() > 0)
    }

    /** Set XLSX_SAMPLE_DIR to also get a real workbook (with valid PNGs) to open in Excel, Sheets or LibreOffice. */
    @Test
    fun writesASampleWorkbookWhenAskedTo() {
        val dir = System.getenv("XLSX_SAMPLE_DIR") ?: return
        fun png(color: Int, w: Int, h: Int) = ByteArrayOutputStream().also {
            val img = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB)
            for (x in 0 until w) for (y in 0 until h) img.setRGB(x, y, color)
            javax.imageio.ImageIO.write(img, "png", it)
        }.toByteArray()
        File(dir, "reporte-semanal.xlsx").outputStream().use {
            XlsxWriter.write(buildReportSheets(texts, report, png(0xFF065C19.toInt(), 160, 176), png(0xFFA60E18.toInt(), 218, 272)), it)
        }
    }
}
