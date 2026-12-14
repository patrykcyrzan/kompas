package dev.cyrzan.skeleton.core.sdui.impl.ui

import dev.cyrzan.skeleton.core.sdui.impl.domain.model.InfoCard
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SectionAnalytics
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SduiUiStateTest {

    private val card = InfoCard(
        id = "card",
        analytics = SectionAnalytics("home_bottom_info", "info_card", impressionId = null, experiments = emptyList()),
        severity = Severity.Info,
        icon = null,
        title = "T",
        body = "B",
        action = null,
    )

    @Test
    fun `blocks wrap the domain sections of a placement`() {
        val state = SduiUiState(mapOf("home_bottom_info" to listOf(card)), runtime = null)

        val block = state.blocks("home_bottom_info").single()
        assertEquals("card", block.key)
        assertEquals("info_card", block.contentType)
        // Render unwraps it back – a block that is not a SectionBlock is not drawn.
        assertSame(card, (block as SectionBlock).section)
        assertEquals(emptyList<Any>(), state.blocks("other"))
    }
}
