package dev.qtremors.filion.buildlogic

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import java.nio.file.Files
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FilionAndroidApplicationConventionsPluginTest {
    @Test
    fun `production string check fails for hardcoded feature ui string`() {
        val projectDir = Files.createTempDirectory("filion-build-logic-test")
        projectDir.resolve("settings.gradle.kts").writeText("")
        val catalog = projectDir.resolve("gradle/libs.versions.toml")
        catalog.parent.createDirectories()
        catalog.writeText(
            """
            [versions]
            sample = "1.0"

            [libraries]
            sample = { module = "example:sample", version.ref = "sample" }

            [plugins]
            sample = { id = "example.sample", version.ref = "sample" }
            """.trimIndent()
        )
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("filion.android.application.conventions")
            }
            """.trimIndent()
        )
        val source = projectDir
            .resolve("feature/sample/src/main/java/dev/qtremors/filion/feature/sample/SampleScreen.kt")
        source.parent.createDirectories()
        source.writeText(
            """
            package dev.qtremors.filion.feature.sample

            fun SampleScreen() {
                Text("Hardcoded production string")
            }
            """.trimIndent()
        )

        val result = GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments("checkProductionStrings")
            .buildAndFail()

        assertEquals(TaskOutcome.FAILED, result.task(":checkProductionStrings")?.outcome)
        assertTrue(result.output.contains("Found hardcoded production UI strings:"))
        assertTrue(result.output.contains("feature/sample/src/main/java/dev/qtremors/filion/feature/sample/SampleScreen.kt:4"))
    }

    @Test
    fun `verifyReleaseVersionMetadata fails when versionCode mismatches versionName`() {
        val projectDir = createSampleProject(
            versionName = "0.3.0",
            versionCode = 29,
            changelogContent = "## [0.3.0] - 2026-12-06\n\n- Test entry.\n"
        )

        val result = GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments("verifyReleaseVersionMetadata")
            .buildAndFail()

        assertEquals(TaskOutcome.FAILED, result.task(":verifyReleaseVersionMetadata")?.outcome)
        assertTrue(result.output.contains("versionCode (29) must match versionName (0.3.0 -> 30)."))
    }

    @Test
    fun `verifyReleaseVersionMetadata fails when changelog misses current version`() {
        val projectDir = createSampleProject(
            versionName = "0.3.0",
            versionCode = 30,
            changelogContent = "## [0.2.9] - 2026-12-06\n\n- Older entry.\n"
        )

        val result = GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments("verifyReleaseVersionMetadata")
            .buildAndFail()

        assertEquals(TaskOutcome.FAILED, result.task(":verifyReleaseVersionMetadata")?.outcome)
        assertTrue(result.output.contains("missing a release heading '## [0.3.0]'"))
    }

    @Test
    fun `verifyFilionBuildConventions passes with valid metadata changelog and strings`() {
        val projectDir = createSampleProject(
            versionName = "0.3.0",
            versionCode = 30,
            changelogContent = "## [0.3.0] - 2026-12-06\n\n- Valid release.\n"
        )

        val result = GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments("verifyFilionBuildConventions")
            .build()

        assertEquals(TaskOutcome.SUCCESS, result.task(":verifyFilionBuildConventions")?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(":checkProductionStrings")?.outcome)
    }

    private fun createSampleProject(
        versionName: String,
        versionCode: Int,
        changelogContent: String
    ): java.nio.file.Path {
        val projectDir = Files.createTempDirectory("filion-build-logic-meta-test")
        projectDir.resolve("settings.gradle.kts").writeText("")
        val catalog = projectDir.resolve("gradle/libs.versions.toml")
        catalog.parent.createDirectories()
        catalog.writeText(
            """
            [versions]
            sample = "1.0"

            [libraries]
            sample = { module = "example:sample", version.ref = "sample" }

            [plugins]
            sample = { id = "example.sample", version.ref = "sample" }
            """.trimIndent()
        )
        projectDir.resolve("CHANGELOG.md").writeText(changelogContent)
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("filion.android.application.conventions")
            }
            // versionName = "$versionName"
            // versionCode = $versionCode
            """.trimIndent()
        )
        return projectDir
    }
}
