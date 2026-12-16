// The SDUI engine: contract (DTO + parser), data (network, cache, kill switch), ui (mapper + renderer),
// actions and Hilt wiring. Only :app depends on it – hosts see :core:sdui:api.
//
// Never depends on another feature's api: navigation goes through deep links (Navigator.openLink),
// and what only the app knows (the web page key, trusted hosts) is bound by :app.
plugins {
    alias(libs.plugins.skeleton.android.library)
    alias(libs.plugins.skeleton.android.compose)
    alias(libs.plugins.skeleton.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    sourceSets {
        // The golden fixtures (contract/sdui/fixtures) as assets of the debug build – previewed by SduiDebugActivity.
        getByName("debug").assets.srcDir(rootProject.file("contract/sdui/fixtures"))
    }
}

dependencies {
    api(projects.core.sdui.api)
    // NavKey in the bindings :app provides (SduiHostBindings).
    api(projects.core.navigation)

    implementation(projects.core.designsystem)
    implementation(projects.core.network)
    implementation(projects.core.analytics)
    implementation(projects.core.data)
    implementation(projects.core.webview)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // SduiDebugActivity (src/debug).
    debugImplementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.serialization.json)
    // Banner images. Network over OkHttp (registered by the artifact itself).
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    testImplementation(libs.kotlinx.coroutines.test)
}

// Files the unit tests read (SduiArchitectureTest, the golden fixtures, the JSON Schema) – handed over by Gradle, so tests never guess
// the working directory or walk the tree with "../". Declared as inputs: tests rerun when they change.
val sduiApiBuildFile = rootProject.file("core/sdui/api/build.gradle.kts")
val sduiMainSources = file("src/main/kotlin/dev/cyrzan/skeleton/core/sdui/impl")
val sduiFixtures = rootProject.file("contract/sdui/fixtures")
val sduiSchema = rootProject.file("contract/sdui/placements.schema.json")
tasks.withType<Test>().configureEach {
    inputs.file(sduiApiBuildFile).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(sduiFixtures).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(sduiSchema).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("sdui.fixturesDir", sduiFixtures.path)
    systemProperty("sdui.schemaFile", sduiSchema.path)
    systemProperty("sdui.implBuildFile", file("build.gradle.kts").path)
    systemProperty("sdui.implSources", sduiMainSources.path)
    systemProperty("sdui.apiBuildFile", sduiApiBuildFile.path)
}
