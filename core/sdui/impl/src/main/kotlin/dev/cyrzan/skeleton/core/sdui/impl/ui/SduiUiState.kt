package dev.cyrzan.skeleton.core.sdui.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import dev.cyrzan.skeleton.core.sdui.api.SduiBlock
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsState
import dev.cyrzan.skeleton.core.sdui.impl.actions.SduiActionRuntime
import dev.cyrzan.skeleton.core.sdui.impl.actions.rememberActionDispatcher
import dev.cyrzan.skeleton.core.sdui.impl.analytics.ImpressionLog
import dev.cyrzan.skeleton.core.sdui.impl.analytics.trackImpression
import dev.cyrzan.skeleton.core.sdui.impl.ui.model.SduiSectionUi

/**
 * The state hosts get: mapped, validated sections per placement, drawn with their actions and analytics.
 *
 * @param runtime `null` draws without actions and analytics (tests, previews).
 */
@Immutable
internal class SduiUiState(
    private val sections: Map<String, List<SduiSectionUi>>,
    private val runtime: SduiActionRuntime?,
    private val impressions: ImpressionLog = ImpressionLog(),
) : SduiPlacementsState {

    override fun blocks(placementId: String): List<SduiBlock> = sections[placementId].orEmpty()

    @Composable
    override fun Render(block: SduiBlock, modifier: Modifier) {
        // Blocks handed out by this state are always sections; anything else is not ours to draw.
        val section = block as? SduiSectionUi ?: return
        if (runtime == null) {
            SduiSectionRenderer(section = section, onAction = { _, _ -> }, onImageError = {}, modifier = modifier)
            return
        }
        val dispatcher = rememberActionDispatcher(runtime)
        val impressionKey = "${section.analytics.placementId}:${section.id}:${section.analytics.impressionId}"
        SduiSectionRenderer(
            section = section,
            onAction = { action, itemId ->
                runtime.tracker.click(section.analytics, section.id, itemId)
                dispatcher.dispatch(action)
            },
            onImageError = runtime.monitor::onImageError,
            modifier = modifier.trackImpression {
                if (impressions.firstTime(impressionKey)) runtime.tracker.impression(section.analytics, section.id)
            },
        )
    }
}
