package dev.cyrzan.skeleton.core.sdui.impl.ui.action

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.cyrzan.skeleton.core.analytics.Analytics
import dev.cyrzan.skeleton.core.navigation.LocalNavigator
import dev.cyrzan.skeleton.core.sdui.impl.SduiHostBindings
import dev.cyrzan.skeleton.core.sdui.impl.analytics.SduiTracker
import dev.cyrzan.skeleton.core.webview.openExternally
import javax.inject.Inject

/** Singletons the rendered blocks need; the screen-bound parts (navigator, context) come from composition. */
internal class SduiActionRuntime @Inject constructor(
    val bindings: SduiHostBindings,
    val analytics: Analytics,
    val tracker: SduiTracker,
) {

    fun onIssue(issue: ActionIssue) {
        Log.i(TAG, "Action not run: $issue")
    }

    private companion object {
        const val TAG = "Sdui"
    }
}

/**
 * The dispatcher for the screen it is called on. SDUI blocks sit inside other features' screens, so –
 * like the chat button – they navigate with the host's [LocalNavigator] instead of callbacks.
 */
@Composable
internal fun rememberActionDispatcher(runtime: SduiActionRuntime): SduiActionDispatcher {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    return remember(runtime, navigator, context) {
        SduiActionDispatcher(
            navigator = navigator,
            bindings = runtime.bindings,
            analytics = runtime.analytics,
            openExternally = { url -> context.openExternally(Uri.parse(url)) },
            onIssue = runtime::onIssue,
        )
    }
}
