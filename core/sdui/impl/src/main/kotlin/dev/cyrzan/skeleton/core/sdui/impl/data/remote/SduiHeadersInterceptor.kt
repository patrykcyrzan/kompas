package dev.cyrzan.skeleton.core.sdui.impl.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/** Which components and actions this app supports. Bumped by Mobile with every new component, action or field. */
internal const val SDUI_VERSION = 1

/**
 * Tells the BFF who asks, so it can filter components by [SDUI_VERSION] and localize texts.
 *
 * @param language the app's language (per-app language), not the system's – read on every request.
 */
internal class SduiHeadersInterceptor(
    private val appVersion: String,
    private val language: () -> String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(
        chain.request().newBuilder()
            .header("X-Platform", "android")
            .header("X-App-Version", appVersion)
            .header("X-SDUI-Version", SDUI_VERSION.toString())
            .header("Accept-Language", language())
            .build(),
    )
}
