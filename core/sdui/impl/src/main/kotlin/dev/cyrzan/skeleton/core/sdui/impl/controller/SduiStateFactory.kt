package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.analytics.ImpressionLog
import dev.cyrzan.skeleton.core.sdui.impl.domain.Placement

/** Turns loaded placements into what hosts render. Runs off the main thread. */
internal fun interface SduiStateFactory {

    /** @param impressions shared by every state of one host screen – a section counts as seen once. */
    fun create(placements: Map<String, Placement>, impressions: ImpressionLog): SduiPlacementsState
}
