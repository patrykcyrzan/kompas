package dev.cyrzan.skeleton.core.sdui.impl

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Module rules of the SDUI engine that the compiler does not check. Unit tests run in the module directory,
 * so the sources and build files are read straight from disk.
 */
class SduiArchitectureTest {

    private val moduleDir = File(".").absoluteFile
    private val mainSources = File(moduleDir, "src/main/kotlin/dev/cyrzan/skeleton/core/sdui/impl")

    @Test
    fun `contract package is pure Kotlin`() {
        val contract = File(mainSources, "contract")
        val offenders = contract.kotlinFiles().filter { file ->
            file.readLines().any { it.startsWith("import android.") || it.startsWith("import androidx.") }
        }
        assertTrue("contract/ must not use Android or AndroidX: ${offenders.map { it.name }}", offenders.isEmpty())
    }

    @Test
    fun `impl does not depend on other features`() {
        val buildFile = File(moduleDir, "build.gradle.kts").readText()
        assertTrue(
            "The SDUI engine navigates through deep links, never through another feature's api",
            "projects.feature." !in buildFile,
        )
    }

    @Test
    fun `api stays opaque and light`() {
        val apiBuildFile = File(moduleDir, "../api/build.gradle.kts").readLines()
            .filterNot { it.trimStart().startsWith("//") }
            .joinToString("\n")
        val forbidden = listOf("hilt", "designsystem", "material3", "projects.core.sdui.impl", "projects.feature.")
        val found = forbidden.filter { it in apiBuildFile }
        assertTrue(":core:sdui:api must not depend on $found", found.isEmpty())
    }

    private fun File.kotlinFiles(): List<File> =
        if (exists()) walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() else emptyList()
}
