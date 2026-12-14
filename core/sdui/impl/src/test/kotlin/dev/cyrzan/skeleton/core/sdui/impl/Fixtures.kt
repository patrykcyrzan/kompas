package dev.cyrzan.skeleton.core.sdui.impl

import java.io.File

/**
 * The golden fixtures shared with the backend (`contract/sdui/fixtures` at the repo root).
 * Unit tests run in the module directory.
 */
internal object Fixtures {
    private val dir = File("../../../contract/sdui/fixtures")

    fun read(name: String): String = File(dir, "$name.json").readText()
}
