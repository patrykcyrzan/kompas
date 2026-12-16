package dev.cyrzan.skeleton.core.sdui.impl.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.cyrzan.skeleton.core.data.repository.SessionRepository
import dev.cyrzan.skeleton.core.sdui.api.SduiPlacementsController
import dev.cyrzan.skeleton.core.sdui.impl.controller.SduiPlacementsControllerFactory
import dev.cyrzan.skeleton.core.sdui.impl.controller.SduiStateFactory
import dev.cyrzan.skeleton.core.sdui.impl.controller.SectionsState
import dev.cyrzan.skeleton.core.sdui.impl.data.DefaultSduiRepository
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.SduiRemoteDataSource
import dev.cyrzan.skeleton.core.sdui.impl.domain.SduiRepository
import java.util.Locale
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface SduiModule {

    /** What hosts inject into their ViewModels. */
    @Binds
    fun bindControllerFactory(impl: SduiPlacementsControllerFactory): SduiPlacementsController.Factory

    companion object {

        @Provides
        @Singleton
        fun provideSduiRepository(remote: SduiRemoteDataSource, session: SessionRepository): SduiRepository =
            DefaultSduiRepository(
                fetcher = remote,
                userId = { session.userId.value },
                language = { Locale.getDefault().toLanguageTag() },
            )

        @Provides
        fun provideStateFactory(): SduiStateFactory = SduiStateFactory(::SectionsState)
    }
}
