package dev.cyrzan.skeleton.core.sdui.api

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier

/**
 * The slot [placementId] as items of the host's `LazyColumn` – never a nested lazy list:
 * ```
 * LazyColumn {
 *     sduiSlotItems(sduiState, placementId = "home_top_banner")
 *     items(uiState.items, key = { it.id }) { ... }
 * }
 * ```
 * Keys are namespaced (`sdui:<placement>:<id>`), so they never collide with the host's own keys.
 * An empty slot adds no items.
 */
fun LazyListScope.sduiSlotItems(state: SduiPlacementsState, placementId: String) {
    items(
        items = state.blocks(placementId),
        key = { block -> "sdui:$placementId:${block.key}" },
        contentType = { block -> "sdui:${block.contentType}" },
    ) { block ->
        state.Render(block, Modifier)
    }
}

/**
 * The slot [placementId] in a regular (non-lazy) layout, e.g. a single banner at the top of a `Column`.
 * Takes no space when the slot is empty.
 */
@Composable
fun SduiSlot(state: SduiPlacementsState, placementId: String, modifier: Modifier = Modifier) {
    val blocks = state.blocks(placementId)
    if (blocks.isEmpty()) return
    Column(modifier) {
        // Keyed like the lazy variant: a block keeps its state when others are added or removed above it.
        blocks.forEach { block -> key(block.key) { state.Render(block, Modifier) } }
    }
}
