package dev.cyrzan.skeleton.core.sdui.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import dev.cyrzan.skeleton.core.sdui.api.SduiBlock
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.Section

/** The state hosts get: the domain sections of each placement, handed out as opaque blocks. */
@Immutable
internal class SduiUiState(
    sections: Map<String, List<Section>>,
) : SduiPlacementsState {

    private val blocks: Map<String, List<SectionBlock>> = sections.mapValues { (_, list) -> list.map(::SectionBlock) }

    override fun blocks(placementId: String): List<SduiBlock> = blocks[placementId].orEmpty()

    /** Actions are wired with SDUI-10; until then a tap does nothing. */
    @Composable
    override fun Render(block: SduiBlock, modifier: Modifier) {
        // Blocks handed out by this state are always sections; anything else is not ours to draw.
        val section = (block as? SectionBlock)?.section ?: return
        SduiSectionRenderer(section = section, onAction = {}, modifier = modifier)
    }
}

/** A domain [Section] as a lazy list item – the ui/ side of the boundary, so the domain stays free of the api module. */
@Immutable
internal class SectionBlock(val section: Section) : SduiBlock {
    override val key: String get() = section.id
    override val contentType: String get() = section.type
}
