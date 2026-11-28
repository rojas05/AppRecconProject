package com.rojasdev.apprecconproject.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile

class XlsxWriterTest {
    @Test
    fun columnNamesAndReferences() {
        assertEquals("A1", cellRef(0, 0))
        assertEquals("Z10", cellRef(25, 9))
        assertEquals("AA1", cellRef(26, 0))
        assertEquals("AB3", cellRef(27, 2))
        assertEquals("AZ1", cellRef(51, 0))
        assertEquals("BA1", cellRef(52, 0))
    }

    @Test
    fun xmlIsEscapedAndControlCharsDropped() {
        assertEquals("a &amp; b &lt;c&gt; &quot;d&quot; &apos;e&apos;", escapeXml("a & b <c> \"d\" 'e'"))
        assertEquals("ab", escapeXml("a\u0001b"))
    }

    @Test
    fun sheetNamesAreSafeForExcel() {
        assertEquals("a b c", safeSheetName("a/b:c"))
        assertEquals(31, safeSheetName("x".repeat(40)).length)
    }

    @Test
    fun sheetXmlHasTypedCellsMergesAndWidths() {
        val table = XStyleTable()
        val xml = sheetXml(
            XSheet(
                "S",
                listOf(listOf(XCell("Hola & <adios>", XStyle.Title)), listOf(null, XCell(12.5, XStyle.Kg), XCell(3))),
                widths = listOf(10.0),
                merges = listOf("A1:C1")
            ),
            table
        )
        assertTrue(xml.contains("<c r=\"A1\" s=\"${table.index(XStyle.Title)}\" t=\"inlineStr\"><is><t xml:space=\"preserve\">Hola &amp; &lt;adios&gt;</t></is></c>"))
        assertTrue(xml.contains("<c r=\"B2\" s=\"${table.index(XStyle.Kg)}\"><v>12.5</v></c>"))
        assertTrue(xml.contains("<c r=\"C2\" s=\"0\"><v>3</v></c>"))
        assertTrue(xml.contains("<mergeCell ref=\"A1:C1\"/>"))
        assertTrue(xml.contains("<col min=\"1\" max=\"1\" width=\"10.0\" customWidth=\"1\"/>"))
    }

    @Test
    fun largeNumbersAreNotWrittenInScientificNotation() {
        val xml = sheetXml(XSheet("S", listOf(listOf(XCell(12_345_678.0)))))
        assertTrue(xml.contains("<v>12345678</v>"))
    }

    private fun unzip(bytes: ByteArray): Map<String, String> {
        val file = File.createTempFile("xlsx-test", ".xlsx")
        try {
            file.writeBytes(bytes)
            ZipFile(file).use { zip -> return zip.entries().toList().associate { it.name to zip.getInputStream(it).readBytes().decodeToString() } }
        } finally {
            file.delete()
        }
    }

    private fun write(vararg sheets: XSheet): Map<String, String> =
        unzip(ByteArrayOutputStream().also { XlsxWriter.write(sheets.toList(), it) }.toByteArray())

    @Test
    fun stylesCarryFillsBordersFontsAndStayInRange() {
        val zebra = XStyle(fill = "F7F3EC", border = true)
        val total = XStyle(font = XFont(bold = true, color = "0F172A"), fill = "FFF4C7", num = XNum.Money, border = true)
        val parts = write(XSheet("S", listOf(listOf(XCell("a", zebra), XCell(5, total)), listOf(XCell("b", XStyle.Normal)))))
        val styles = parts.getValue("xl/styles.xml")
        assertTrue(styles.contains("<fgColor rgb=\"FFF7F3EC\"/>"))
        assertTrue(styles.contains("<fgColor rgb=\"FFFFF4C7\"/>"))
        assertTrue(styles.contains("<color rgb=\"FFE3E3E3\"/>"))
        assertTrue(styles.contains("<name val=\"Calibri\"/>"))
        val count = Regex("<cellXfs count=\"(\\d+)\"").find(styles)!!.groupValues[1].toInt()
        val used = Regex(" s=\"(\\d+)\"").findAll(parts.getValue("xl/worksheets/sheet1.xml")).map { it.groupValues[1].toInt() }.toList()
        assertTrue(used.isNotEmpty() && used.all { it < count })
        assertEquals(0, used.last()) // the plain style is the default xf
    }

    @Test
    fun rowHeightsAreWritten() {
        val xml = write(XSheet("S", listOf(listOf(XCell("a")), listOf(XCell("b"))), rowHeights = mapOf(0 to 46.0))).getValue("xl/worksheets/sheet1.xml")
        assertTrue(xml.contains("<row r=\"1\" ht=\"46.0\" customHeight=\"1\">"))
        assertTrue(xml.contains("<row r=\"2\">"))
    }

    @Test
    fun imagesBecomeADrawingWithItsRelationshipsAndContentTypes() {
        val png = byteArrayOf(1, 2, 3)
        val parts = write(
            XSheet("A", listOf(listOf(XCell("a"))), images = listOf(XImage(png, col = 0, row = 0, widthPx = 40, heightPx = 44), XImage(png, col = 3, row = 5, widthPx = 109, heightPx = 136, rotationDeg = -6))),
            XSheet("B", listOf(listOf(XCell("b"))))
        )
        assertEquals(
            setOf(
                "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/styles.xml",
                "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml", "xl/worksheets/_rels/sheet1.xml.rels",
                "xl/drawings/drawing1.xml", "xl/drawings/_rels/drawing1.xml.rels", "xl/media/image1.png"
            ),
            parts.keys
        )
        val types = parts.getValue("[Content_Types].xml")
        assertTrue(types.contains("<Default Extension=\"png\" ContentType=\"image/png\"/>"))
        assertTrue(types.contains("<Override PartName=\"/xl/drawings/drawing1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.drawing+xml\"/>"))
        val sheet = parts.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""))
        assertTrue(sheet.contains("<drawing r:id=\"rId1\"/>"))
        assertTrue(!parts.getValue("xl/worksheets/sheet2.xml").contains("<drawing"))
        assertTrue(parts.getValue("xl/worksheets/_rels/sheet1.xml.rels").contains("Id=\"rId1\"") && parts.getValue("xl/worksheets/_rels/sheet1.xml.rels").contains("Target=\"../drawings/drawing1.xml\""))
        val rels = parts.getValue("xl/drawings/_rels/drawing1.xml.rels")
        assertEquals(2, Regex("Target=\"\\.\\./media/image1\\.png\"").findAll(rels).count()) // identical bytes share one media part
        val drawing = parts.getValue("xl/drawings/drawing1.xml")
        assertTrue(drawing.contains("<xdr:col>3</xdr:col>") && drawing.contains("<xdr:row>5</xdr:row>"))
        assertTrue(drawing.contains("<xdr:ext cx=\"${109 * 9525}\" cy=\"${136 * 9525}\"/>"))
        assertTrue(drawing.contains("rot=\"21240000\""))
        assertEquals(2, Regex("<a:blip r:embed=\"rId\\d\"/>").findAll(drawing).count())
    }

    @Test
    fun writesAValidZipWithTheWorkbookParts() {
        val out = ByteArrayOutputStream()
        XlsxWriter.write(listOf(XSheet("Semanal", listOf(listOf(XCell("a")))), XSheet("Resumen", emptyList())), out)
        val file = File.createTempFile("xlsx-test", ".xlsx")
        try {
            file.writeBytes(out.toByteArray())
            ZipFile(file).use { zip ->
                val names = zip.entries().toList().map { it.name }.toSet()
                assertEquals(
                    setOf(
                        "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels",
                        "xl/styles.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml"
                    ),
                    names
                )
                val wb = zip.getInputStream(zip.getEntry("xl/workbook.xml")).readBytes().decodeToString()
                assertTrue(wb.contains("<sheet name=\"Semanal\" sheetId=\"1\" r:id=\"rId1\"/>"))
                assertTrue(wb.contains("<sheet name=\"Resumen\" sheetId=\"2\" r:id=\"rId2\"/>"))
            }
        } finally {
            file.delete()
        }
    }
}
