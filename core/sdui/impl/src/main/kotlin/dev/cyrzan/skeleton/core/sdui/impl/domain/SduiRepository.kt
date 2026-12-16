package dev.cyrzan.skeleton.core.sdui.impl.domain

/** Placements as the rest of the engine sees them – domain models only, no DTOs, no network. */
internal interface SduiRepository {

    /** All [placementIds] from the cache, or `null` if any of them is missing. */
    fun cached(placementIds: List<String>): PlacementsResult.Loaded?

    /** One request for all [placementIds]. Never throws (except cancellation). */
    suspend fun fetch(placementIds: List<String>): PlacementsResult
}
