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
        val xml = sheetXml(
            XSheet(
                "S",
                listOf(listOf(XCell("Hola & <adios>", XStyle.Title)), listOf(null, XCell(12.5, XStyle.Kg), XCell(3))),
                widths = listOf(10.0),
                merges = listOf("A1:C1")
            )
        )
        assertTrue(xml.contains("<c r=\"A1\" s=\"${XStyle.Title.ordinal}\" t=\"inlineStr\"><is><t xml:space=\"preserve\">Hola &amp; &lt;adios&gt;</t></is></c>"))
        assertTrue(xml.contains("<c r=\"B2\" s=\"${XStyle.Kg.ordinal}\"><v>12.5</v></c>"))
        assertTrue(xml.contains("<c r=\"C2\" s=\"0\"><v>3</v></c>"))
        assertTrue(xml.contains("<mergeCell ref=\"A1:C1\"/>"))
        assertTrue(xml.contains("<col min=\"1\" max=\"1\" width=\"10.0\" customWidth=\"1\"/>"))
    }

    @Test
    fun largeNumbersAreNotWrittenInScientificNotation() {
        val xml = sheetXml(XSheet("S", listOf(listOf(XCell(12_345_678.0)))))
        assertTrue(xml.contains("<v>12345678</v>"))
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
