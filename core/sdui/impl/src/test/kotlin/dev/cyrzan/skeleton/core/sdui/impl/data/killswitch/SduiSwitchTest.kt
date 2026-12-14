package dev.cyrzan.skeleton.core.sdui.impl.data.killswitch

import dev.cyrzan.skeleton.core.sdui.impl.SduiConfig
import dev.cyrzan.skeleton.core.sdui.impl.data.killswitch.toSwitch
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiSwitch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SduiSwitchTest {

    @Test
    fun `no config switches nothing off`() {
        assertEquals(SduiSwitch(enabled = true, disabledPlacements = emptySet()), null.toSwitch())
    }

    @Test
    fun `global switch-off disables every placement`() {
        val switch = SduiConfig(enabled = false, disabledPlacements = emptySet()).toSwitch()
        assertFalse(switch.allows("home_top_banner"))
        assertFalse(switch.allows("anything"))
    }

    @Test
    fun `single placements can be disabled`() {
        val switch = SduiConfig(enabled = true, disabledPlacements = setOf("home_top_banner")).toSwitch()
        assertFalse(switch.allows("home_top_banner"))
        assertTrue(switch.allows("home_bottom_info"))
    }
}
