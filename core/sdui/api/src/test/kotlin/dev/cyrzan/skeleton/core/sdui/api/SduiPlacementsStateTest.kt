package dev.cyrzan.skeleton.core.sdui.api

import org.junit.Assert.assertTrue
import org.junit.Test

class SduiPlacementsStateTest {

    @Test
    fun `empty state has no blocks in any slot`() {
        assertTrue(SduiPlacementsState.Empty.blocks("home_top_banner").isEmpty())
        assertTrue(SduiPlacementsState.Empty.blocks("anything").isEmpty())
    }
}
