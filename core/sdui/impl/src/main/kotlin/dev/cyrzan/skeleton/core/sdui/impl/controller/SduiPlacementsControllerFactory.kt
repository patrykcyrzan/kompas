package dev.cyrzan.skeleton.core.sdui.impl.controller

import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsController
import dev.cyrzan.skeleton.core.sdui.impl.data.SduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.killswitch.SduiKillSwitch
import dev.cyrzan.skeleton.core.sdui.impl.monitoring.SduiMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

internal class SduiPlacementsControllerFactory @Inject constructor(
    private val repository: SduiRepository,
    private val stateFactory: SduiStateFactory,
    private val killSwitch: SduiKillSwitch,
    private val monitor: SduiMonitor,
) : SduiPlacementsController.Factory {

    override fun create(scope: CoroutineScope, placementIds: List<String>): SduiPlacementsController =
        DefaultSduiPlacementsController(
            scope = scope,
            placementIds = placementIds.distinct(),
            repository = repository,
            killSwitch = killSwitch.state,
            stateFactory = stateFactory,
            mappingDispatcher = Dispatchers.Default,
            monitor = monitor,
        )
}
