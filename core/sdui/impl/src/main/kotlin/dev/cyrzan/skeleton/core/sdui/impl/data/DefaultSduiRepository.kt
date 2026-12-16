package dev.cyrzan.skeleton.core.sdui.impl.data

import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.SduiMapper
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.PlacementsFetcher
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.RemoteResult
import dev.cyrzan.skeleton.core.sdui.impl.domain.Placement
import dev.cyrzan.skeleton.core.sdui.impl.domain.PlacementsResult
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.monitoring.SduiMonitor

/**
 * Placements with a light in-memory cache for the life of the process: coming back to a screen shows
 * its slots at once instead of making the banner "jump" in after a request. No disk cache in MVP.
 *
 * The cache is per user and language – one account never sees another's personalized slots, and a
 * language change never flashes texts in the old one. It is dropped as soon as the user changes
 * (sign-out, another account).
 *
 * @param userId the signed-in user, `null` when signed out.
 * @param language the app's language, as sent in `Accept-Language`.
 */
internal class DefaultSduiRepository(
    private val fetcher: PlacementsFetcher,
    /** DTO -> domain, once per response: the cache keeps domain models. */
    private val mapper: SduiMapper,
    private val userId: () -> String?,
    private val language: () -> String,
    private val monitor: SduiMonitor = SduiMonitor.None,
) : SduiRepository {

    private val lock = Any()
    private val cache = mutableMapOf<CacheKey, Placement>()
    private var cacheOwner: String? = null

    override fun cached(placementIds: List<String>): PlacementsResult.Loaded? = synchronized(lock) {
        dropCacheOfOtherUser()
        val hits = placementIds.associateWith { cache[key(it)] ?: return null }
        PlacementsResult.Loaded(hits, fromCache = true)
    }

    override suspend fun fetch(placementIds: List<String>): PlacementsResult {
        val requestedBy = userId()
        return when (val result = fetcher.fetch(placementIds)) {
            is RemoteResult.Failure -> PlacementsResult.Failed(result.reason)
            is RemoteResult.Success -> {
                val response = result.response
                monitor.onParseIssues(response.issues)
                val mapped = mapper.map(
                    sections = placementIds.associateWith { id -> response.placements[id].orEmpty() },
                    experiments = response.experiments,
                )
                monitor.onMapperIssues(mapped.issues)
                val placements = mapped.placements
                synchronized(lock) {
                    dropCacheOfOtherUser()
                    // The user changed while the request was running: the response belongs to the previous one.
                    if (requestedBy == cacheOwner) placements.forEach { (id, placement) -> cache[key(id)] = placement }
                }
                PlacementsResult.Loaded(placements, fromCache = false)
            }
        }
    }

    fun clear() = synchronized(lock) { cache.clear() }

    private fun dropCacheOfOtherUser() {
        val current = userId()
        if (current != cacheOwner) {
            cache.clear()
            cacheOwner = current
        }
    }

    private fun key(placementId: String) = CacheKey(placementId, cacheOwner, language())

    private data class CacheKey(val placementId: String, val userId: String?, val language: String)
}
