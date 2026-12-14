package dev.cyrzan.skeleton.core.sdui.impl.ui.action

import dev.cyrzan.skeleton.core.analytics.Analytics
import dev.cyrzan.skeleton.core.analytics.AnalyticsEvent
import dev.cyrzan.skeleton.core.analytics.pseudonymous
import dev.cyrzan.skeleton.core.navigation.Navigator
import dev.cyrzan.skeleton.core.navigation.OpenLinkResult
import dev.cyrzan.skeleton.core.sdui.impl.SduiHostBindings
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SduiAction

/** An action that could not do what it said – for monitoring. Never contains the URL itself. */
internal sealed interface ActionIssue {
    /** Not an app link: nothing happens – SDUI never falls back to a browser for `navigate`. */
    data object LinkUnsupported : ActionIssue

    /** A deep link guard said no. Not opened anywhere else. */
    data object LinkBlocked : ActionIssue

    /** No app can open it (no browser, dialer, mail app). */
    data object ExternalFailed : ActionIssue
}

/**
 * Runs actions through the app's own infrastructure: deep links (with their validation and guards),
 * the app's web page screen, other apps, analytics. Never navigates by itself.
 *
 * @param openExternally opens a URL in another app; `false` when nothing could.
 */
internal class SduiActionDispatcher(
    private val navigator: Navigator,
    private val bindings: SduiHostBindings,
    private val analytics: Analytics,
    private val openExternally: (String) -> Boolean,
    private val onIssue: (ActionIssue) -> Unit,
) {

    fun dispatch(action: SduiAction) {
        when (action) {
            is SduiAction.Navigate -> when (navigator.openLink(action.deeplink)) {
                // A redirect (e.g. to login first) is Opened as well – the link resumes after it.
                OpenLinkResult.Opened -> Unit
                OpenLinkResult.Blocked -> onIssue(ActionIssue.LinkBlocked)
                OpenLinkResult.Unsupported -> onIssue(ActionIssue.LinkUnsupported)
            }
            is SduiAction.OpenWebView -> navigator.navigate(bindings.webPage(action.url, action.title))
            is SduiAction.OpenExternal -> if (!openExternally(action.url)) onIssue(ActionIssue.ExternalFailed)
            is SduiAction.TrackEvent -> analytics.track(
                AnalyticsEvent(
                    name = action.name,
                    // Server-defined values: never assumed anonymous, so they need consent.
                    params = action.params.map { (key, value) -> pseudonymous(key, value) },
                ),
            )
            is SduiAction.Composite -> action.actions.forEach(::dispatch)
        }
    }
}
