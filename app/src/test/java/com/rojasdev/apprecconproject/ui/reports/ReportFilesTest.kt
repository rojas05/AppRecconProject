package com.rojasdev.apprecconproject.ui.reports

import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.ReportPeriod
import com.rojasdev.apprecconproject.domain.model.reportFileName
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ReportFilesTest {
    private lateinit var root: File
    private lateinit var informes: File

    @Before fun setUp() {
        root = Files.createTempDirectory("reccon").toFile()
        informes = File(root, "informes").apply { mkdirs() }
    }

    @After fun tearDown() {
        root.deleteRecursively()
    }

    @Test fun `a pdf inside informes resolves`() {
        val f = File(informes, "Informe_Semanal(2026-11-29).pdf").apply { writeText("x") }
        assertEquals(f.canonicalFile, resolveReportFile(informes, f.absolutePath))
    }

    @Test fun `parent traversal is rejected`() {
        File(root, "secret.pdf").writeText("x")
        assertNull(resolveReportFile(informes, informes.absolutePath + "/../secret.pdf"))
    }

    @Test fun `files in other folders are rejected`() {
        val other = File(root, "other.pdf").apply { writeText("x") }
        assertNull(resolveReportFile(informes, other.absolutePath))
    }

    @Test fun `missing files, folders and other extensions are rejected`() {
        assertNull(resolveReportFile(informes, File(informes, "nope.pdf").absolutePath))
        assertNull(resolveReportFile(informes, informes.absolutePath))
        val txt = File(informes, "a.txt").apply { writeText("x") }
        assertNull(resolveReportFile(informes, txt.absolutePath))
    }

    @Test fun `sibling folder with the same prefix is rejected`() {
        val sibling = File(root, "informes2").apply { mkdirs() }
        val f = File(sibling, "a.pdf").apply { writeText("x") }
        assertNull(resolveReportFile(informes, f.absolutePath))
    }

    @Test fun `file names written by the app are parsed back`() {
        for ((kind, ext) in listOf(ReportKind.Weekly to "pdf", ReportKind.Monthly to "xlsx", ReportKind.Annual to "pdf")) {
            val name = reportFileName(ReportPeriod(kind, "2026-01-01", "2026-11-29"), ext)
            val parsed = parseReportFileName(name)
            assertNotNull(name, parsed)
            assertEquals(Triple(kind, LocalDate.of(2026, 11, 29), ext == "xlsx"), Triple(parsed!!.kind, parsed.end, parsed.xlsx))
        }
    }

    @Test fun `unknown names are not parsed`() {
        assertNull(parseReportFileName("foto.pdf"))
        assertNull(parseReportFileName("Informe_Semanal(ayer).pdf"))
    }
}
