package com.rojasdev.apprecconproject.ui.configuration

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconTest {
    private val default = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
    private val enabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    private val disabled = PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    @Test
    fun `nobody has chosen an icon so red is the launcher icon`() {
        assertEquals(AppIcon.RED, AppIcon.resolve { default })
    }

    @Test
    fun `an explicit yellow choice is kept`() {
        val states = mapOf(AppIcon.YELLOW to enabled, AppIcon.RED to disabled, AppIcon.INK to disabled)
        assertEquals(AppIcon.YELLOW, AppIcon.resolve { states.getValue(it) })
    }

    @Test
    fun `an explicit ink choice is kept`() {
        val states = mapOf(AppIcon.YELLOW to disabled, AppIcon.RED to disabled, AppIcon.INK to enabled)
        assertEquals(AppIcon.INK, AppIcon.resolve { states.getValue(it) })
    }

    @Test
    fun `red keeps the old launcher component so home-screen shortcuts survive the update`() {
        assertEquals(".MainActivity", AppIcon.RED.alias)
        assertEquals(AppIcon.RED, AppIcon.DEFAULT)
    }
}
