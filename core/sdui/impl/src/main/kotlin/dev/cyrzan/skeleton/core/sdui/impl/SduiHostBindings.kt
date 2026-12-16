package dev.cyrzan.skeleton.core.sdui.impl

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
}
