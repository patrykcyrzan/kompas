package dev.cyrzan.skeleton.core.sdui.impl.monitoring

import dev.cyrzan.skeleton.core.analytics.Analytics
import dev.cyrzan.skeleton.core.analytics.AnalyticsEvent
import dev.cyrzan.skeleton.core.analytics.DataClass
import dev.cyrzan.skeleton.core.sdui.impl.actions.ActionIssue
import dev.cyrzan.skeleton.core.sdui.impl.contract.ParseIssue
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.FailureReason
import dev.cyrzan.skeleton.core.sdui.impl.ui.mapper.MapperIssue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsSduiMonitorTest {

    private val events = mutableListOf<AnalyticsEvent>()
    private val logs = mutableListOf<String>()
    private var nextRandom = 0.0
    private val monitor = AnalyticsSduiMonitor(
        analytics = object : Analytics {
            override fun track(event: AnalyticsEvent) { events += event }
            override fun identify(userId: String?) = Unit
        },
        appVersion = "1.2.3",
        log = { logs += it },
        imageErrorSampling = 0.1,
        random = { nextRandom },
    )

    @Test
    fun `content problems are reported once per process`() {
        val issue = ParseIssue.UnknownComponent("home_top_banner", "video_carousel")
        monitor.onParseIssues(listOf(issue))
        monitor.onParseIssues(listOf(issue))

        val event = events.single()
        assertEquals(AnalyticsSduiMonitor.HEALTH, event.name)
        assertEquals(
            mapOf("kind" to "unknown_component", "detail" to "video_carousel", "placement_id" to "home_top_banner", "app_version" to "1.2.3"),
            event.params.associate { it.key to it.value },
        )
        assertEquals(1, logs.size)
    }

    @Test
    fun `fetch failures are a rate - reported every time`() {
        monitor.onFetchFailed(FailureReason.Timeout)
        monitor.onFetchFailed(FailureReason.Timeout)
        monitor.onFetchFailed(FailureReason.Http(503))

        assertEquals(listOf("fetch_timeout", "fetch_timeout", "fetch_http"), events.map { it.kind() })
        assertEquals("503", events.last().params.first { it.key == "detail" }.value)
    }

    @Test
    fun `unreadable response is a parse problem`() {
        monitor.onFetchFailed(FailureReason.Unreadable(ParseIssue.IncompatibleSchema(2)))
        assertEquals("parse_incompatible_schema", events.single().kind())
    }

    @Test
    fun `mapper and action issues`() {
        monitor.onMapperIssues(listOf(MapperIssue.DeadCta("p", "s"), MapperIssue.DroppedSection("p", "hero_banner", "blank title")))
        monitor.onActionIssue(ActionIssue.LinkBlocked)
        assertEquals(listOf("dead_cta", "dropped_section", "action_link_blocked"), events.map { it.kind() })
    }

    @Test
    fun `image errors are sampled`() {
        nextRandom = 0.5
        monitor.onImageError()
        nextRandom = 0.05
        monitor.onImageError()
        assertEquals(listOf("image_error"), events.map { it.kind() })
    }

    @Test
    fun `time to first content`() {
        monitor.onFirstContent(durationMs = 420, fromCache = true)
        val params = events.single().params.associate { it.key to it.value }
        assertEquals(mapOf("duration_ms" to 420L, "from_cache" to true, "app_version" to "1.2.3"), params)
    }

    @Test
    fun `everything is anonymous and server details are cut to a safe shape`() {
        monitor.onParseIssues(listOf(ParseIssue.UnknownComponent("p", "<script>alert('x')</script> very long type name that goes on")))
        val event = events.single()
        assertTrue(event.params.all { it.dataClass == DataClass.ANONYMOUS })
        val detail = event.params.first { it.key == "detail" }.value as String
        assertTrue(detail.length <= 40)
        assertTrue(detail.none { it in "<>()'/" })
    }

    private fun AnalyticsEvent.kind() = params.first { it.key == "kind" }.value
}
