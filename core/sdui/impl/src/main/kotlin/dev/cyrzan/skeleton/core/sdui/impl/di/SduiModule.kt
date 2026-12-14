package dev.cyrzan.skeleton.core.sdui.impl.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.cyrzan.skeleton.core.data.repository.SessionRepository
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsController
import dev.cyrzan.skeleton.core.sdui.impl.SduiConfigurator
import dev.cyrzan.skeleton.core.sdui.impl.SduiHostBindings
import dev.cyrzan.skeleton.core.sdui.impl.controller.SduiPlacementsControllerFactory
import dev.cyrzan.skeleton.core.sdui.impl.controller.SduiStateFactory
import dev.cyrzan.skeleton.core.sdui.impl.data.DefaultSduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.data.killswitch.PrefsSduiKillSwitch
import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.ActionMapper
import dev.cyrzan.skeleton.core.sdui.impl.data.mapper.SduiMapper
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.SduiRemoteDataSource
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiKillSwitch
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.ui.SduiUiState
import dev.cyrzan.skeleton.core.sdui.impl.ui.action.SduiActionRuntime
import java.util.Locale
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface SduiModule {

    /** What hosts inject into their ViewModels. */
    @Binds
    fun bindControllerFactory(impl: SduiPlacementsControllerFactory): SduiPlacementsController.Factory

    @Binds
    fun bindKillSwitch(impl: PrefsSduiKillSwitch): SduiKillSwitch

    /** What :app calls with the SDUI part of its config response. */
    @Binds
    fun bindConfigurator(impl: PrefsSduiKillSwitch): SduiConfigurator

    companion object {

        @Provides
        @Singleton
        fun provideSduiRepository(remote: SduiRemoteDataSource, session: SessionRepository, mapper: SduiMapper): SduiRepository =
            DefaultSduiRepository(
                fetcher = remote,
                mapper = mapper,
                userId = { session.userId.value },
                language = { Locale.getDefault().toLanguageTag() },
            )

        @Provides
        @Singleton
        fun provideMapper(bindings: SduiHostBindings): SduiMapper = SduiMapper(
            imageHosts = bindings.imageHosts,
            actionMapper = ActionMapper(webViewHosts = bindings.webViewHosts),
        )

        @Provides
        fun provideStateFactory(runtime: SduiActionRuntime): SduiStateFactory = SduiStateFactory { placements, impressions ->
            SduiUiState(placements.mapValues { (_, placement) -> placement.sections }, runtime, impressions)
        }
    }
}
