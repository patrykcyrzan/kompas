package dev.cyrzan.skeleton.core.sdui.impl.data

import dev.cyrzan.skeleton.core.sdui.impl.contract.SectionDto
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.FailureReason
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.PlacementsFetcher
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.RemoteResult
import dev.cyrzan.skeleton.core.sdui.impl.monitoring.SduiMonitor

/** What one placement shows, with the experiments of the response it came from (for analytics). */
internal data class Placement(
    val sections: List<SectionDto>,
    val experiments: List<String>,
)

internal sealed interface PlacementsResult {
    /** Every requested placement; one the response did not mention is empty. */
    data class Loaded(val placements: Map<String, Placement>, val fromCache: Boolean) : PlacementsResult
    data class Failed(val reason: FailureReason) : PlacementsResult
}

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
internal class SduiRepository(
    private val fetcher: PlacementsFetcher,
    private val userId: () -> String?,
    private val language: () -> String,
    private val monitor: SduiMonitor = SduiMonitor.None,
) {

    private val lock = Any()
    private val cache = mutableMapOf<CacheKey, Placement>()
    private var cacheOwner: String? = null

    /** All [placementIds] from the cache, or `null` if any of them is missing. */
    fun cached(placementIds: List<String>): PlacementsResult.Loaded? = synchronized(lock) {
        dropCacheOfOtherUser()
        val hits = placementIds.associateWith { cache[key(it)] ?: return null }
        PlacementsResult.Loaded(hits, fromCache = true)
    }

    suspend fun fetch(placementIds: List<String>): PlacementsResult {
        val requestedBy = userId()
        return when (val result = fetcher.fetch(placementIds)) {
            is RemoteResult.Failure -> PlacementsResult.Failed(result.reason)
            is RemoteResult.Success -> {
                val response = result.response
                monitor.onParseIssues(response.issues)
                val placements = placementIds.associateWith { id ->
                    Placement(sections = response.placements[id].orEmpty(), experiments = response.experiments)
                }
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
