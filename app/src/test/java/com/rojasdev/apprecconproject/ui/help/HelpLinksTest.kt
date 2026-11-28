package com.rojasdev.apprecconproject.ui.help

import org.junit.Assert.assertEquals
import org.junit.Test

class HelpLinksTest {
    @Test
    fun whatsAppUriKeepsLegacyPhoneAndEncodesTheMessage() {
        assertEquals(
            "whatsapp://send?phone=573170157414&text=%C2%A1Holaa%20amigos%20de%20RECCON%21",
            whatsAppUri(SUPPORT_PHONE, "¡Holaa amigos de RECCON!")
        )
    }
}
