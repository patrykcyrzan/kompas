package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsController
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.analytics.ImpressionLog
import dev.cyrzan.skeleton.core.sdui.impl.domain.Placement
import dev.cyrzan.skeleton.core.sdui.impl.domain.PlacementsResult
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiSwitch
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The slots of one host screen. Loads once when created – from the in-memory cache if every slot is
 * there, otherwise with one request – and again on [refresh].
 *
 * A failed first load leaves the slots empty (0 dp). A failed refresh keeps what is shown:
 * a flaky pull-to-refresh must not remove a banner the user is looking at.
 *
 * The kill switch wins over everything: a disabled slot collapses at once, even with content loaded,
 * and while SDUI is disabled as a whole nothing is requested.
 */
internal class DefaultSduiPlacementsController(
    private val scope: CoroutineScope,
    private val placementIds: List<String>,
    private val repository: SduiRepository,
    private val killSwitch: StateFlow<SduiSwitch>,
    private val stateFactory: SduiStateFactory,
    private val mappingDispatcher: CoroutineDispatcher,
) : SduiPlacementsController {

    private val mutableState = MutableStateFlow(SduiPlacementsState.Empty)
    override val state: StateFlow<SduiPlacementsState> = mutableState.asStateFlow()

    /** `null` until something was loaded. */
    private val loaded = MutableStateFlow<Map<String, Placement>?>(null)
    private var loadJob: Job? = null
    private val impressions = ImpressionLog()

    init {
        scope.launch {
            combine(loaded, killSwitch) { placements, switch -> placements?.filterKeys(switch::allows) }
                .collectLatest { visible -> show(visible) }
        }
        // First load as soon as any slot is allowed – right away, or once the kill switch is lifted.
        scope.launch {
            killSwitch.map { switch -> placementIds.any(switch::allows) }
                .distinctUntilChanged()
                .collect { anyAllowed -> if (anyAllowed && loaded.value == null) load(force = false) }
        }
    }

    override fun refresh() {
        if (placementIds.any(killSwitch.value::allows)) load(force = true)
    }

    private fun load(force: Boolean) {
        loadJob?.cancel()
        loadJob = scope.launch {
            val result = (if (force) null else repository.cached(placementIds)) ?: repository.fetch(placementIds)
            when (result) {
                is PlacementsResult.Loaded -> loaded.value = result.placements
                // A failed first load stays `null` = empty slots; a failed refresh keeps what is loaded.
                is PlacementsResult.Failed -> Unit
            }
        }
    }

    private suspend fun show(placements: Map<String, Placement>?) {
        mutableState.value = if (placements.isNullOrEmpty()) {
            SduiPlacementsState.Empty
        } else {
            withContext(mappingDispatcher) { stateFactory.create(placements, impressions) }
        }
    }
}
