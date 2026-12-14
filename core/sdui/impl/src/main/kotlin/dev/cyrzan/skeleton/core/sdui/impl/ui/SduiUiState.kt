package dev.cyrzan.skeleton.core.sdui.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import dev.cyrzan.skeleton.core.sdui.api.SduiBlock
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.actions.SduiActionRuntime
import dev.cyrzan.skeleton.core.sdui.impl.actions.rememberActionDispatcher
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.SduiSectionUi

/** The state hosts get: mapped, validated sections per placement, drawn with their actions. */
@Immutable
internal class SduiUiState(
    private val sections: Map<String, List<SduiSectionUi>>,
    private val runtime: SduiActionRuntime?,
) : SduiPlacementsState {

    override fun blocks(placementId: String): List<SduiBlock> = sections[placementId].orEmpty()

    @Composable
    override fun Render(block: SduiBlock, modifier: Modifier) {
        // Blocks handed out by this state are always sections; anything else is not ours to draw.
        val section = block as? SduiSectionUi ?: return
        val dispatcher = runtime?.let { rememberActionDispatcher(it) }
        SduiSectionRenderer(section = section, onAction = { dispatcher?.dispatch(it) }, modifier = modifier)
    }
}
