package dev.cyrzan.skeleton.core.sdui.impl.controller

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import dev.cyrzan.skeleton.core.sdui.api.SduiBlock
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.domain.Placement

/**
 * Placeholder until the mapper and components exist (SDUI-8/9): exposes the parsed sections as blocks
 * and draws nothing. Hosts are not wired to slots yet, so nothing visible depends on it.
 */
@Immutable
internal class SectionsState(placements: Map<String, Placement>) : SduiPlacementsState {

    private val blocks: Map<String, List<SduiBlock>> = placements.mapValues { (_, placement) ->
        placement.sections.map { SectionBlock(key = it.id, contentType = it.type) }
    }

    override fun blocks(placementId: String): List<SduiBlock> = blocks[placementId].orEmpty()

    @Composable
    override fun Render(block: SduiBlock, modifier: Modifier) = Unit

    private class SectionBlock(override val key: String, override val contentType: String) : SduiBlock
}
