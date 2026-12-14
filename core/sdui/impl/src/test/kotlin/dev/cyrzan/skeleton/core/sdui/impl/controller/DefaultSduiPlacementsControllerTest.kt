package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.data.DefaultSduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.data.FakeFetcher
import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.ActionMapper
import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.SduiMapper
import dev.cyrzan.skeleton.core.sdui.impl.domain.FailureReason
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiSwitch
import dev.cyrzan.skeleton.core.sdui.impl.monitoring.SduiMonitor
import dev.cyrzan.skeleton.core.sdui.impl.ui.SduiUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DefaultSduiPlacementsControllerTest {

    private val fetcher = FakeFetcher()
    private var userId: String? = "user-1"
    private val repository = DefaultSduiRepository(fetcher, SduiMapper(setOf("picsum.photos"), ActionMapper()), userId = { userId }, language = { "pl-PL" })
    private val ids = listOf("home_top_banner", "home_bottom_info")
    private val killSwitch = MutableStateFlow(SduiSwitch())

    @Test
    fun `loads once and exposes blocks per placement`() = runTest {
        val controller = controller()
        assertSame(SduiPlacementsState.Empty, controller.state.value)

        runCurrent()

        val state = controller.state.value
        assertEquals(listOf("sec_hero_spring_2026", "sec_quick_actions"), state.blocks("home_top_banner").map { it.key })
        assertEquals(listOf("hero_banner", "shortcut_row"), state.blocks("home_top_banner").map { it.contentType })
        assertEquals(1, fetcher.calls)
    }

    @Test
    fun `second screen with the same slots is served from the cache`() = runTest {
        controller()
        runCurrent()
        val second = controller()
        runCurrent()

        assertEquals(1, fetcher.calls)
        assertEquals(2, second.state.value.blocks("home_top_banner").size)
    }

    @Test
    fun `refresh skips the cache`() = runTest {
        val controller = controller()
        runCurrent()
        fetcher.fixture = "unknown"
        controller.refresh()
        runCurrent()

        assertEquals(2, fetcher.calls)
        assertEquals(3, controller.state.value.blocks("home_top_banner").size)
    }

    @Test
    fun `failed first load leaves the slots empty`() = runTest {
        fetcher.failure = FailureReason.Timeout
        val controller = controller()
        runCurrent()
        assertSame(SduiPlacementsState.Empty, controller.state.value)
    }

    @Test
    fun `failed refresh keeps what is shown`() = runTest {
        val controller = controller()
        runCurrent()
        val shown = controller.state.value
        fetcher.failure = FailureReason.Network
        controller.refresh()
        runCurrent()
        assertSame(shown, controller.state.value)
    }

    @Test
    fun `after sign-out the cache is not used`() = runTest {
        controller()
        runCurrent()
        userId = null
        controller()
        runCurrent()
        assertEquals(2, fetcher.calls)
    }

    @Test
    fun `disabled SDUI requests nothing and shows nothing`() = runTest {
        killSwitch.value = SduiSwitch(enabled = false)
        val controller = controller()
        runCurrent()
        controller.refresh()
        runCurrent()

        assertEquals(0, fetcher.calls)
        assertSame(SduiPlacementsState.Empty, controller.state.value)
    }

    @Test
    fun `switching off collapses loaded slots at once`() = runTest {
        val controller = controller()
        runCurrent()
        killSwitch.value = SduiSwitch(enabled = false)
        runCurrent()
        assertSame(SduiPlacementsState.Empty, controller.state.value)
    }

    @Test
    fun `a disabled placement collapses alone`() = runTest {
        killSwitch.value = SduiSwitch(disabledPlacements = setOf("home_top_banner"))
        val controller = controller()
        runCurrent()

        assertEquals(emptyList<Any>(), controller.state.value.blocks("home_top_banner"))
        assertEquals(1, controller.state.value.blocks("home_bottom_info").size)
    }

    @Test
    fun `lifting the switch loads the slots`() = runTest {
        killSwitch.value = SduiSwitch(enabled = false)
        val controller = controller()
        runCurrent()
        killSwitch.value = SduiSwitch()
        runCurrent()

        assertEquals(1, fetcher.calls)
        assertEquals(2, controller.state.value.blocks("home_top_banner").size)
    }

    @Test
    fun `time to first content and failures go to monitoring`() = runTest {
        val monitor = RecordingMonitor()
        var now = 1_000L
        fetcher.onFetch = { now += 250 }
        controller(monitor = monitor, clock = { now })
        runCurrent()
        assertEquals(listOf(250L to false), monitor.firstContent)

        fetcher.failure = FailureReason.Timeout
        controller(monitor = monitor, clock = { now }).refresh()
        runCurrent()
        assertEquals(listOf<FailureReason>(FailureReason.Timeout), monitor.failures)
    }

    private class RecordingMonitor : SduiMonitor by SduiMonitor.None {
        val firstContent = mutableListOf<Pair<Long, Boolean>>()
        val failures = mutableListOf<FailureReason>()
        override fun onFirstContent(durationMs: Long, fromCache: Boolean) { firstContent += durationMs to fromCache }
        override fun onFetchFailed(reason: FailureReason) { failures += reason }
    }

    private fun TestScope.controller(
        scope: CoroutineScope = backgroundScope,
        monitor: SduiMonitor = SduiMonitor.None,
        clock: () -> Long = { 0L },
    ) = DefaultSduiPlacementsController(
        scope = scope,
        placementIds = ids,
        repository = repository,
        killSwitch = killSwitch,
        stateFactory = SduiStateFactory { placements, _ -> SduiUiState(placements.mapValues { (_, placement) -> placement.sections }, runtime = null) },
        mappingDispatcher = StandardTestDispatcher(testScheduler),
        monitor = monitor,
        clock = clock,
    )
}
