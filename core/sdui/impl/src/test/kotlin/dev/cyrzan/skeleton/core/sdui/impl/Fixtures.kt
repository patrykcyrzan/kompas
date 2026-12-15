package dev.cyrzan.skeleton.core.sdui.impl

import java.io.File

/**
 * The golden fixtures shared with the backend (`contract/sdui/fixtures` at the repo root).
 * Their directory is handed over by Gradle (`sdui.fixturesDir`, see this module's `build.gradle.kts`).
 */
internal object Fixtures {
    private val dir = File(
        requireNotNull(System.getProperty("sdui.fixturesDir")) { "sdui.fixturesDir is set by Gradle – run the tests through Gradle" },
    )

    fun read(name: String): String = File(dir, "$name.json").readText()
}
