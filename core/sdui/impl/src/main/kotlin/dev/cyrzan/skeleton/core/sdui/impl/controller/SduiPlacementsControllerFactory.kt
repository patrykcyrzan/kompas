package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsController
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

internal class SduiPlacementsControllerFactory @Inject constructor(
    private val repository: SduiRepository,
    private val stateFactory: SduiStateFactory,
) : SduiPlacementsController.Factory {

    override fun create(scope: CoroutineScope, placementIds: List<String>): SduiPlacementsController =
        DefaultSduiPlacementsController(
            scope = scope,
            placementIds = placementIds.distinct(),
            repository = repository,
            stateFactory = stateFactory,
            mappingDispatcher = Dispatchers.Default,
        )
}
