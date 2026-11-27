package com.rojasdev.apprecconproject.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DestinationsTest {
    @Test fun `report reminder extra opens the calendar`() {
        assertEquals(Calendar, destinationForExtra("analytics"))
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
}
