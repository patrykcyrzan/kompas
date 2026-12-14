package dev.cyrzan.skeleton.app.sdui

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import androidx.navigation3.runtime.NavKey
import dev.cyrzan.skeleton.core.sdui.impl.SduiHostBindings
import dev.cyrzan.skeleton.feature.webpage.api.WebPageNavKey
import javax.inject.Inject

/** What the SDUI engine needs from the app – hosts and keys only the app knows. */
internal class AppSduiBindings @Inject constructor() : SduiHostBindings {

    // The SDUI image CDN. picsum.photos serves the images of the debug mocks and fixtures.
    override val imageHosts: Set<String> = setOf("cdn.example.com", "picsum.photos")

    // The same trusted hosts as the web page screen's own links (feature/webpage: TRUSTED_HOSTS).
    override val webViewHosts: Set<String> = setOf("example.com")

    override fun webPage(url: String, title: String?): NavKey = WebPageNavKey(url = url, title = title)
}

@Module
@InstallIn(SingletonComponent::class)
internal interface AppSduiModule {

    @Binds
    fun bindSduiHostBindings(impl: AppSduiBindings): SduiHostBindings
}
