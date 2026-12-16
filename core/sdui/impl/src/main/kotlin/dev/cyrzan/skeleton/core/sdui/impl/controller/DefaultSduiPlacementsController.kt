package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsController
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.domain.Placement
import dev.cyrzan.skeleton.core.sdui.impl.domain.PlacementsResult
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The slots of one host screen. Loads once when created – from the in-memory cache if every slot is
 * there, otherwise with one request – and again on [refresh].
 *
 * A failed first load leaves the slots empty (0 dp). A failed refresh keeps what is shown:
 * a flaky pull-to-refresh must not remove a banner the user is looking at.
 */
internal class DefaultSduiPlacementsController(
    private val scope: CoroutineScope,
    private val placementIds: List<String>,
    private val repository: SduiRepository,
    private val stateFactory: SduiStateFactory,
    private val mappingDispatcher: CoroutineDispatcher,
) : SduiPlacementsController {

    private val mutableState = MutableStateFlow(SduiPlacementsState.Empty)
    override val state: StateFlow<SduiPlacementsState> = mutableState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(force = false)
    }

    override fun refresh() = load(force = true)

    private fun load(force: Boolean) {
        loadJob?.cancel()
        loadJob = scope.launch {
            val result = (if (force) null else repository.cached(placementIds)) ?: repository.fetch(placementIds)
            when (result) {
                is PlacementsResult.Loaded -> show(result.placements)
                is PlacementsResult.Failed -> if (!force) mutableState.value = SduiPlacementsState.Empty
            }
        }
    }

    private suspend fun show(placements: Map<String, Placement>) {
        mutableState.value = withContext(mappingDispatcher) { stateFactory.create(placements) }
    }
}
