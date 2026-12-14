package dev.cyrzan.skeleton.core.sdui.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import dev.cyrzan.skeleton.core.sdui.api.SduiBlock
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.SduiSectionUi

/** The state hosts get: mapped, validated sections per placement. */
@Immutable
internal class SduiUiState(
    private val sections: Map<String, List<SduiSectionUi>>,
) : SduiPlacementsState {

    override fun blocks(placementId: String): List<SduiBlock> = sections[placementId].orEmpty()

    /** Components come with SDUI-9; until then the blocks are listed but draw nothing. */
    @Composable
    override fun Render(block: SduiBlock, modifier: Modifier) = Unit
}
