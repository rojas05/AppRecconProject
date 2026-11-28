package com.rojasdev.apprecconproject.ui.help

import org.junit.Assert.assertEquals
import org.junit.Test

/** S4 (odd/tasks/data-reset-restore-legacy-free.md): developer credits in Ayuda. */
class CreditsTest {

    @Test
    fun `Juan D Vidal is shown with his GitHub and email`() {
        val shown = DEVELOPERS.filter { it.visible }
        assertEquals(listOf("Juan D. Vidal"), shown.map { it.name })
        assertEquals("JuanD-coder", shown.single().github)
        assertEquals("juandvidal2004@gmail.com", shown.single().email)
        assertEquals(com.rojasdev.apprecconproject.R.drawable.dev_juan_vidal, shown.single().photo)
    }

    @Test
    fun `Cristian is kept in the code but hidden until he confirms his data`() {
        val cristian = DEVELOPERS.single { it.name == "Cristian" }
        assertEquals(false, cristian.visible)
        assertEquals("rojas05", cristian.github)
    }

    @Test
    fun `initials take the first and last words`() {
        assertEquals("JV", initials("Juan D. Vidal"))
        assertEquals("C", initials("Cristian"))
    }
}
