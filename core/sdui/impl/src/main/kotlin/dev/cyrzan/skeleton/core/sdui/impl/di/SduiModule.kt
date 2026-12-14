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
import dev.cyrzan.skeleton.core.sdui.impl.actions.ActionMapper
import dev.cyrzan.skeleton.core.sdui.impl.actions.SduiActionRuntime
import dev.cyrzan.skeleton.core.sdui.impl.ui.SduiUiState
import dev.cyrzan.skeleton.core.sdui.impl.ui.mapper.SduiMapper
import dev.cyrzan.skeleton.core.sdui.impl.controller.SduiPlacementsControllerFactory
import dev.cyrzan.skeleton.core.sdui.impl.controller.SduiStateFactory
import dev.cyrzan.skeleton.core.sdui.impl.data.SduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.SduiRemoteDataSource
import dev.cyrzan.skeleton.core.sdui.impl.killswitch.PrefsSduiKillSwitch
import dev.cyrzan.skeleton.core.sdui.impl.killswitch.SduiKillSwitch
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
        fun provideSduiRepository(remote: SduiRemoteDataSource, session: SessionRepository): SduiRepository =
            SduiRepository(
                fetcher = remote,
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
        fun provideStateFactory(mapper: SduiMapper, runtime: SduiActionRuntime): SduiStateFactory =
            SduiStateFactory { placements, impressions ->
                SduiUiState(mapper.map(placements).sections, runtime, impressions)
            }
    }
}
