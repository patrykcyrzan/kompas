package dev.cyrzan.skeleton.core.sdui.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Server-driven slots ("placements") of one host screen, fetched together in one request.
 *
 * Created in the host's ViewModel – it lives as long as the screen:
 * ```
 * val sduiPlacements = sduiPlacementsFactory.create(viewModelScope, listOf("home_top_banner", "home_bottom_info"))
 * ```
 * Hosts never see components or actions: what a block shows and what a tap does is decided inside the SDUI engine.
 */
interface SduiPlacementsController {

    /** Starts with [SduiPlacementsState.Empty]; a slot without data (error, timeout, kill switch) stays empty – 0 dp. */
    val state: StateFlow<SduiPlacementsState>

    /** Fetches the placements again, skipping the cache – e.g. with the host's pull-to-refresh. */
    fun refresh()

    fun interface Factory {

        /**
         * @param scope the host's scope (`viewModelScope`); the request is cancelled with it.
         * @param placementIds every slot of the screen, declared up front – one request for all of them.
         */
        fun create(scope: CoroutineScope, placementIds: List<String>): SduiPlacementsController
    }
}
