package dev.cyrzan.skeleton.core.sdui.impl

import java.io.File

/**
 * The contract shared with the backend (`contract/sdui` at the repo root): golden fixtures and the JSON Schema.
 * Their locations are handed over by Gradle (`sdui.fixturesDir`, `sdui.schemaFile`, see this module's `build.gradle.kts`).
 */
internal object Fixtures {
    private val dir = File(gradleProperty("sdui.fixturesDir"))

    fun read(name: String): String = File(dir, "$name.json").readText()

    fun schema(): String = File(gradleProperty("sdui.schemaFile")).readText()

    private fun gradleProperty(name: String): String =
        requireNotNull(System.getProperty(name)) { "$name is set by Gradle – run the tests through Gradle" }
}
