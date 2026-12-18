package dev.cyrzan.skeleton.core.sdui.impl.analytics

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onVisibilityChanged

/** Visible enough for long enough to count as seen. */
private const val MIN_VISIBLE_FRACTION = 0.5f
private const val MIN_VISIBLE_MS = 500L

/** Calls [onImpression] when at least half of the element has been on screen for 500 ms. */
internal fun Modifier.trackImpression(onImpression: () -> Unit): Modifier =
    onVisibilityChanged(minDurationMs = MIN_VISIBLE_MS, minFractionVisible = MIN_VISIBLE_FRACTION) { visible ->
        if (visible) onImpression()
    }
