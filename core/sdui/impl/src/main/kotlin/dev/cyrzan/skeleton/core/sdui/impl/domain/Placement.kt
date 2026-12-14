package dev.cyrzan.skeleton.core.sdui.impl.domain

import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Section

/** What one placement shows, with the experiments of the response it came from (for analytics). */
internal data class Placement(
    val sections: List<Section>,
    val experiments: List<String>,
)

internal sealed interface PlacementsResult {
    /** Every requested placement; one the response did not mention is empty. */
    data class Loaded(val placements: Map<String, Placement>, val fromCache: Boolean) : PlacementsResult
    data class Failed(val reason: FailureReason) : PlacementsResult
}
