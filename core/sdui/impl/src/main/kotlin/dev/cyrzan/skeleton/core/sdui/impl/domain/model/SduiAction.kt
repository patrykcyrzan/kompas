package dev.cyrzan.skeleton.core.sdui.impl.domain.model

/**
 * An action that this app version knows how to run. Built only by [ActionMapper] – anything it cannot
 * vouch for never becomes an [SduiAction], so the UI never shows a button that does nothing.
 */
internal sealed interface SduiAction {

    /** An app link. Where and how it opens is the app's navigation's decision. */
    data class Navigate(val deeplink: String) : SduiAction

    data class OpenWebView(val url: String, val title: String?) : SduiAction

    data class OpenExternal(val url: String) : SduiAction

    data class TrackEvent(val name: String, val params: Map<String, String>) : SduiAction

    /** Runs [actions] in order, e.g. track + navigate. */
    data class Composite(val actions: List<SduiAction>) : SduiAction
}
