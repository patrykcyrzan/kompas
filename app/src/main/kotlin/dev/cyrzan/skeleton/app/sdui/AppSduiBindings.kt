package dev.cyrzan.skeleton.app.sdui

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.cyrzan.skeleton.core.sdui.impl.SduiHostBindings
import javax.inject.Inject

/** What the SDUI engine needs from the app – hosts and keys only the app knows. */
internal class AppSduiBindings @Inject constructor() : SduiHostBindings {

    // The SDUI image CDN. picsum.photos serves the images of the debug mocks and fixtures.
    override val imageHosts: Set<String> = setOf("cdn.example.com", "picsum.photos")
}

@Module
@InstallIn(SingletonComponent::class)
internal interface AppSduiModule {

    @Binds
    fun bindSduiHostBindings(impl: AppSduiBindings): SduiHostBindings
}
