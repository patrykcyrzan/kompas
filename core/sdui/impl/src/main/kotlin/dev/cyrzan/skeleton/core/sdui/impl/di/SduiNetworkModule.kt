package dev.cyrzan.skeleton.core.sdui.impl.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.SduiHeadersInterceptor
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.SduiRemoteDataSource
import dev.cyrzan.skeleton.core.sdui.impl.data.remote.SduiService
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object SduiNetworkModule {

    /** A slot must never hold its screen up: after this the request is abandoned and the slot collapses. */
    private const val CALL_TIMEOUT_SECONDS = 3L

    @Provides
    @Singleton
    fun provideSduiService(@ApplicationContext context: Context, retrofit: Retrofit, client: OkHttpClient): SduiService {
        val headers = SduiHeadersInterceptor(
            appVersion = context.appVersion(),
            // The app's language: with a per-app language set, the default locale follows it.
            language = { Locale.getDefault().toLanguageTag() },
        )
        // The app's client (base URL, debug tools, mocks) with SDUI's own timeout and headers.
        val sduiClient = client.newBuilder()
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .apply { interceptors().add(0, headers) }
            .build()
        return retrofit.newBuilder().client(sduiClient).build().create(SduiService::class.java)
    }

    @Provides
    fun provideSduiRemoteDataSource(service: SduiService): SduiRemoteDataSource =
        SduiRemoteDataSource(service, parsingDispatcher = Dispatchers.Default)

    private fun Context.appVersion(): String =
        packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
}
