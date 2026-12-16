package dev.cyrzan.skeleton.core.sdui.impl.data

import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.ActionMapper
import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.SduiMapper
import dev.cyrzan.skeleton.core.sdui.impl.domain.FailureReason
import dev.cyrzan.skeleton.core.sdui.impl.domain.PlacementsResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSduiRepositoryTest {

    private val fetcher = FakeFetcher()
    private var userId: String? = "user-1"
    private var language = "pl-PL"
    private val repository = DefaultSduiRepository(fetcher, SduiMapper(setOf("picsum.photos"), ActionMapper()), userId = { userId }, language = { language })

    private val ids = listOf("home_top_banner", "home_bottom_info")

    @Test
    fun `fetch returns every requested placement and fills the cache`() = runTest {
        val result = repository.fetch(ids + "not_in_response") as PlacementsResult.Loaded

        assertEquals(setOf("home_top_banner", "home_bottom_info", "not_in_response"), result.placements.keys)
        assertEquals(emptyList<Any>(), result.placements.getValue("not_in_response").sections)
        assertEquals(listOf("exp_home_banner:variant_b"), result.placements.getValue("home_top_banner").experiments)

        val cached = repository.cached(ids)
        assertNotNull(cached)
        assertTrue(cached!!.fromCache)
    }

    @Test
    fun `cache hit needs every placement`() = runTest {
        repository.fetch(listOf("home_top_banner"))
        assertNull(repository.cached(ids))
    }

    @Test
    fun `cache is dropped when the user changes`() = runTest {
        repository.fetch(ids)
        userId = null
        assertNull(repository.cached(ids))
        userId = "user-1"
        assertNull(repository.cached(ids))
    }

    @Test
    fun `cache is per language`() = runTest {
        repository.fetch(ids)
        language = "en-US"
        assertNull(repository.cached(ids))
    }

    @Test
    fun `response for a previous user is not cached`() = runTest {
        repository.cached(ids) // the cache belongs to user-1
        fetcher.onFetch = { userId = "user-2" }
        repository.fetch(ids)
        fetcher.onFetch = {}
        assertNull(repository.cached(ids))
    }

    @Test
    fun `failure is passed on and not cached`() = runTest {
        fetcher.failure = FailureReason.Unauthorized
        assertEquals(PlacementsResult.Failed(FailureReason.Unauthorized), repository.fetch(ids))
        assertNull(repository.cached(ids))
    }
}
