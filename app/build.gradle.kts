plugins {
    alias(libs.plugins.skeleton.android.application)
    alias(libs.plugins.skeleton.android.compose)
    alias(libs.plugins.skeleton.hilt)
    // The global config response (config/AppConfigDto).
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dev.cyrzan.skeleton.app"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "dev.cyrzan.skeleton"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.navigation)
    implementation(projects.core.deeplink)
    implementation(projects.core.data)
    implementation(projects.core.network)
    implementation(projects.core.analytics)
    implementation(projects.core.startup)
    // The SDUI engine; features only see :core:sdui:api.
    implementation(projects.core.sdui.impl)

    // Tab roots and the deep link hierarchy (which tab a screen belongs to) are app-level decisions.
    implementation(projects.feature.home.api)
    implementation(projects.feature.details.api)
    implementation(projects.feature.settings.api)
    implementation(projects.feature.orders.api)
    implementation(projects.feature.profile.api)
    implementation(projects.feature.auth.api)
    implementation(projects.feature.search.api)
    implementation(projects.feature.support.api)
    implementation(projects.feature.pdfviewer.api)
    implementation(projects.feature.webpage.api)
    // MainActivity provides LocalChatButton to every screen.
    implementation(projects.feature.chat.api)
    // Its screens (XML) still live here, in :app – the "monolith".
    implementation(projects.feature.legacy.api)

    // impl modules are wired in purely through Hilt multibindings (Set<EntryProviderInstaller>).
    implementation(projects.feature.home.impl)
    implementation(projects.feature.details.impl)
    implementation(projects.feature.settings.impl)
    implementation(projects.feature.orders.impl)
    implementation(projects.feature.profile.impl)
    implementation(projects.feature.auth.impl)
    implementation(projects.feature.search.impl)
    implementation(projects.feature.support.impl)
    implementation(projects.feature.pdfviewer.impl)
    implementation(projects.feature.webpage.impl)
    implementation(projects.feature.invoices.impl)
    implementation(projects.feature.chat.impl)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.process)

    // Only src/debug references Chucker, so release needs no library-no-op.
    debugImplementation(libs.chucker)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
