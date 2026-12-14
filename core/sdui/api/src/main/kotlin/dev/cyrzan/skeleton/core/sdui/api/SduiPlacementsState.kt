package dev.cyrzan.skeleton.core.sdui.api

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier

/**
 * What the slots of a screen show right now. Opaque: hosts list [blocks] and hand each back to [Render].
 *
 * A new instance is emitted on every change, so it can be passed straight into composables.
 */
@Stable
interface SduiPlacementsState {

    /** Blocks of one slot, in order. Empty when the slot has nothing to show. */
    fun blocks(placementId: String): List<SduiBlock>

    /** Draws [block] with its own actions, analytics and accessibility. */
    @Composable
    fun Render(block: SduiBlock, modifier: Modifier)

    companion object {
        /** Nothing in any slot – the initial state, and enough for `@Preview` and tests. */
        val Empty: SduiPlacementsState = EmptyPlacementsState
    }
}

/** One server-driven section. Only what a lazy list needs to key and recycle it. */
interface SduiBlock {

    /** Stable and unique within its slot (the section id from the server). */
    val key: String

    /** The component type – blocks of the same type reuse each other's compositions in lazy lists. */
    val contentType: String
}

private object EmptyPlacementsState : SduiPlacementsState {

    override fun blocks(placementId: String): List<SduiBlock> = emptyList()

    @Composable
    override fun Render(block: SduiBlock, modifier: Modifier) = Unit
}
