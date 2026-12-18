package dev.cyrzan.skeleton.core.sdui.impl.analytics

import dev.cyrzan.skeleton.core.analytics.Analytics
import dev.cyrzan.skeleton.core.analytics.AnalyticsEvent
import dev.cyrzan.skeleton.core.analytics.DataClass
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SectionAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SduiTrackerTest {

    private val events = mutableListOf<AnalyticsEvent>()
    private val tracker = SduiTracker(
        object : Analytics {
            override fun track(event: AnalyticsEvent) { events += event }
            override fun identify(userId: String?) = Unit
        },
    )
    private val section = SectionAnalytics(
        placementId = "home_top_banner",
        componentType = "shortcut_row",
        impressionId = "banner_spring",
        experiments = listOf("exp_a:b", "exp_c:d"),
    )

    @Test
    fun `click carries the slot, the section and the tile`() {
        tracker.click(section, sectionId = "sec_quick", itemId = "qa_search")

        val event = events.single()
        assertEquals(SduiTracker.CLICK, event.name)
        assertEquals(
            mapOf(
                "placement_id" to "home_top_banner",
                "component_type" to "shortcut_row",
                "section_id" to "sec_quick",
                "impression_id" to "banner_spring",
                "experiments" to "exp_a:b,exp_c:d",
                "item_id" to "qa_search",
            ),
            event.params.associate { it.key to it.value },
        )
    }

    @Test
    fun `without consent only what the app knows leaves the device`() {
        tracker.impression(section, sectionId = "sec_quick")

        val event = events.single()
        assertEquals(SduiTracker.IMPRESSION, event.name)
        assertEquals(setOf("placement_id", "component_type"), event.anonymized().params.map { it.key }.toSet())
        assertTrue(event.params.filter { it.key !in setOf("placement_id", "component_type") }.all { it.dataClass == DataClass.PSEUDONYMOUS })
    }

    @Test
    fun `impression log counts each key once`() {
        val log = ImpressionLog()
        assertTrue(log.firstTime("a"))
        assertFalse(log.firstTime("a"))
        assertTrue(log.firstTime("b"))
    }
}
