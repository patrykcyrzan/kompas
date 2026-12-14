package dev.cyrzan.skeleton.core.sdui.impl.killswitch

import kotlinx.coroutines.flow.StateFlow

/** What the kill switch currently allows. */
internal data class SduiSwitch(
    val enabled: Boolean = true,
    val disabledPlacements: Set<String> = emptySet(),
) {
    fun allows(placementId: String): Boolean = enabled && placementId !in disabledPlacements
}

internal interface SduiKillSwitch {
    val state: StateFlow<SduiSwitch>
}
