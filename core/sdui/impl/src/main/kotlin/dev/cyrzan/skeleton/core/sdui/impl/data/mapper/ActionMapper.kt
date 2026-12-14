package dev.cyrzan.skeleton.core.sdui.impl.data.mapper

import dev.cyrzan.skeleton.core.sdui.impl.data.contract.ActionDto
import dev.cyrzan.skeleton.core.sdui.impl.domain.model.SduiAction
import java.net.URI
import java.net.URISyntaxException

/**
 * Maps actions as sent to actions that may run; `null` = drop whatever would trigger it.
 *
 * The one place where server actions are checked against the app's rules – what passes here is safe to run:
 * - `navigate`: any app link – the deep link resolver validates it and its guards decide (as for every link),
 * - `open_webview`: https and a host on the app's WebView allowlist,
 * - `open_external`: only `https`, `tel` and `mailto` (never `intent:`, `file:`, `javascript:` ...),
 * - `track_event`: an `sdui_` name, so content can never fake or overwrite the app's own events.
 *
 * @param webViewHosts hosts `open_webview` may show (subdomains included).
 */
internal class ActionMapper(webViewHosts: Set<String> = emptySet()) {

    private val webViewHosts = webViewHosts.map { it.lowercase() }

    fun map(action: ActionDto?): SduiAction? = when (action) {
        null, is ActionDto.Unknown -> null
        is ActionDto.Navigate -> action.deeplink.trim().takeIf { it.isNotEmpty() && it.length <= MAX_URL }?.let(SduiAction::Navigate)
        is ActionDto.OpenWebView -> action.url.takeIf(::isAllowedWebPage)
            ?.let { SduiAction.OpenWebView(it, action.title?.trim()?.takeIf(String::isNotEmpty)) }
        is ActionDto.OpenExternal -> action.url.takeIf(::isAllowedExternal)?.let(SduiAction::OpenExternal)
        is ActionDto.TrackEvent -> mapTrackEvent(action)
        is ActionDto.Composite -> {
            val actions = action.actions.take(MAX_COMPOSITE).mapNotNull(::map)
            // Only tracking left = a tap that visibly does nothing: not an action.
            if (actions.all { it is SduiAction.TrackEvent }) null else SduiAction.Composite(actions)
        }
    }

    private fun mapTrackEvent(action: ActionDto.TrackEvent): SduiAction.TrackEvent? {
        if (!action.name.matches(EVENT_NAME)) return null
        val params = action.params.entries
            .filter { (key, value) -> key.matches(PARAM_KEY) && value.length <= MAX_PARAM_VALUE }
            .take(MAX_PARAMS)
            .associate { it.key to it.value }
        return SduiAction.TrackEvent(action.name, params)
    }

    private fun isAllowedWebPage(url: String): Boolean {
        val uri = url.toUriOrNull() ?: return false
        if (uri.scheme?.lowercase() != "https" || uri.userInfo != null) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        return webViewHosts.any { host == it || host.endsWith(".$it") }
    }

    private fun isAllowedExternal(url: String): Boolean {
        val uri = url.toUriOrNull() ?: return false
        return when (uri.scheme?.lowercase()) {
            "https" -> uri.host != null && uri.userInfo == null
            "tel", "mailto" -> !uri.schemeSpecificPart.isNullOrBlank()
            else -> false
        }
    }

    private fun String.toUriOrNull(): URI? = if (length > MAX_URL) null else try {
        URI(this)
    } catch (e: URISyntaxException) {
        null
    }

    private companion object {
        val EVENT_NAME = Regex("sdui_[a-z0-9_]{1,34}")
        val PARAM_KEY = Regex("[a-z][a-z0-9_]{0,39}")
        const val MAX_PARAMS = 10
        const val MAX_PARAM_VALUE = 100
        const val MAX_COMPOSITE = 5
        const val MAX_URL = 2048
    }
}
