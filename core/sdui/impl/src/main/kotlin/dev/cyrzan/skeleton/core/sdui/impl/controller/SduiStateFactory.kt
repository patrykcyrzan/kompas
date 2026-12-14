package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.domain.Placement

/** Turns loaded placements into what hosts render. Runs off the main thread. */
internal fun interface SduiStateFactory {
    fun create(placements: Map<String, Placement>): SduiPlacementsState
}
