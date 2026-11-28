package com.rojasdev.apprecconproject.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DestinationsTest {
    @Test fun `report reminder extra opens Informes on Crear informe`() {
        assertEquals(Reports(ReportsTab.Create), destinationForExtra("analytics"))
    }

    @Test fun `Informes opens on the calendar unless a tab is asked`() {
        assertEquals(ReportsTab.Calendar, Reports().tab)
        assertNotEquals(Reports(ReportsTab.Create), Reports())
    }

    @Test fun `unknown or missing extra is ignored`() {
        assertNull(destinationForExtra("nope"))
        assertNull(destinationForExtra(null))
    }

    @Test fun `argument destinations keep their fields`() {
        val r = ReceiptRoute("jornal", 7, "2026-11-23")
        assertEquals(Triple("jornal", 7, "2026-11-23"), Triple(r.kind, r.id, r.weekStart))
        assertEquals(3, CollectorDetail(3).id)
    }

    @Test fun `first run setup is its own destination`() {
        assertEquals(PriceSetup, PriceSetup)
        assertNotEquals(PriceSetup as Any, Welcome as Any)
    }

    @Test fun `report viewer keeps its path`() {
        assertEquals("/data/informes/a.pdf", ReportViewer("/data/informes/a.pdf").path)
        assertNotEquals(ReportViewer("a"), ReportViewer("b"))
    }
}
