package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.data.DefaultSduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.data.FakeFetcher
import dev.cyrzan.skeleton.core.sdui.impl.domain.FailureReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DefaultSduiPlacementsControllerTest {

    private val fetcher = FakeFetcher()
    private var userId: String? = "user-1"
    private val repository = DefaultSduiRepository(fetcher, userId = { userId }, language = { "pl-PL" })
    private val ids = listOf("home_top_banner", "home_bottom_info")

    @Test
    fun `loads once and exposes blocks per placement`() = runTest {
        val controller = controller()
        assertSame(SduiPlacementsState.Empty, controller.state.value)

        advanceUntilIdle()

        val state = controller.state.value
        assertEquals(listOf("sec_hero_spring_2026", "sec_quick_actions"), state.blocks("home_top_banner").map { it.key })
        assertEquals(listOf("hero_banner", "shortcut_row"), state.blocks("home_top_banner").map { it.contentType })
        assertEquals(1, fetcher.calls)
    }

    @Test
    fun `second screen with the same slots is served from the cache`() = runTest {
        controller()
        advanceUntilIdle()
        val second = controller()
        advanceUntilIdle()

        assertEquals(1, fetcher.calls)
        assertEquals(2, second.state.value.blocks("home_top_banner").size)
    }

    @Test
    fun `refresh skips the cache`() = runTest {
        val controller = controller()
        advanceUntilIdle()
        fetcher.fixture = "unknown"
        controller.refresh()
        advanceUntilIdle()

        assertEquals(2, fetcher.calls)
        assertEquals(3, controller.state.value.blocks("home_top_banner").size)
    }

    @Test
    fun `failed first load leaves the slots empty`() = runTest {
        fetcher.failure = FailureReason.Timeout
        val controller = controller()
        advanceUntilIdle()
        assertSame(SduiPlacementsState.Empty, controller.state.value)
    }

    @Test
    fun `failed refresh keeps what is shown`() = runTest {
        val controller = controller()
        advanceUntilIdle()
        val shown = controller.state.value
        fetcher.failure = FailureReason.Network
        controller.refresh()
        advanceUntilIdle()
        assertSame(shown, controller.state.value)
    }

    @Test
    fun `after sign-out the cache is not used`() = runTest {
        controller()
        advanceUntilIdle()
        userId = null
        controller()
        advanceUntilIdle()
        assertEquals(2, fetcher.calls)
    }

    private fun TestScope.controller(scope: CoroutineScope = this) = DefaultSduiPlacementsController(
        scope = scope,
        placementIds = ids,
        repository = repository,
        stateFactory = SduiStateFactory(::SectionsState),
        mappingDispatcher = StandardTestDispatcher(testScheduler),
    )
}
