package dev.cyrzan.skeleton.core.sdui.impl

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Module rules of the SDUI engine that the compiler does not check. The files to check are handed over
 * by Gradle (see `build.gradle.kts` of this module) – the test assumes nothing about where it runs.
 */
class SduiArchitectureTest {

    private val mainSources = gradleFile("sdui.implSources")

    @Test
    fun `domain and contract are pure Kotlin`() {
        // domain/: models and rules of the engine; data/contract/: what the backend sends. Neither knows the platform.
        val offenders = PURE_PACKAGES.flatMap { File(mainSources, it).kotlinFiles() }.filter { file ->
            file.readLines().any { it.startsWith("import android.") || it.startsWith("import androidx.") }
        }
        assertTrue("$PURE_PACKAGES must not use Android or AndroidX: ${offenders.map { it.name }}", offenders.isEmpty())
    }

    @Test
    fun `domain does not depend on data or ui`() {
        val offenders = File(mainSources, "domain").kotlinFiles().filter { file ->
            file.readLines().any { line -> OUTER_LAYERS.any { line.startsWith("import $IMPL.$it.") } }
        }
        assertTrue("domain/ must not import ${OUTER_LAYERS}: ${offenders.map { it.name }}", offenders.isEmpty())
    }

    @Test
    fun `impl does not depend on other features`() {
        val buildFile = gradleFile("sdui.implBuildFile").readText()
        assertTrue(
            "The SDUI engine navigates through deep links, never through another feature's api",
            "projects.feature." !in buildFile,
        )
    }

    @Test
    fun `api stays opaque and light`() {
        val apiBuildFile = gradleFile("sdui.apiBuildFile").readLines()
            .filterNot { it.trimStart().startsWith("//") }
            .joinToString("\n")
        val forbidden = listOf("hilt", "designsystem", "material3", "projects.core.sdui.impl", "projects.feature.")
        val found = forbidden.filter { it in apiBuildFile }
        assertTrue(":core:sdui:api must not depend on $found", found.isEmpty())
    }

    private companion object {
        const val IMPL = "dev.cyrzan.skeleton.core.sdui.impl"
        val PURE_PACKAGES = listOf("domain", "data/contract")
        val OUTER_LAYERS = listOf("data", "ui", "controller", "di")
    }

    private fun gradleFile(property: String): File =
        File(requireNotNull(System.getProperty(property)) { "$property is set by Gradle – run the tests through Gradle" })

    private fun File.kotlinFiles(): List<File> =
        if (exists()) walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() else emptyList()
}
