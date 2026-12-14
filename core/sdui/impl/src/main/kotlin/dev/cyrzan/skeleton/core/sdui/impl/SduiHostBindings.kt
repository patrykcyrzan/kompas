package dev.cyrzan.skeleton.core.sdui.impl

import androidx.navigation3.runtime.NavKey

/**
 * What only the app knows, bound by `:app` in Hilt. Keeps the SDUI engine free of other features
 * and of hard-coded hosts.
 */
interface SduiHostBindings {

    /**
     * Hosts SDUI images may be loaded from (the CDN), e.g. `cdn.example.com` – also matches subdomains.
     * An image from any other host is dropped: the section stays, without the picture.
     */
    val imageHosts: Set<String>

    /**
     * Hosts `open_webview` may show inside the app – the app's one WebView allowlist. Anything else
     * is not an action (the CTA disappears): a server must not make the app frame an arbitrary page.
     */
    val webViewHosts: Set<String>

    /** The key of the app's in-app web page screen. */
    fun webPage(url: String, title: String?): NavKey
}
