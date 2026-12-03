package com.tomessa.miff.ui.premfin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The switch `BuildConfig.PREM_FIN` (decision of the PM, 2026-12-03), guarded on the SOURCES like `AlertDangerFlagTest` and `NotifJournalGuardTest`: false in every build that can be distributed,
 * true in debug, a Gradle property to change it, refused in a release unless asked on purpose; switched OFF the container, the screens and the periodic offer do nothing about the end of a
 * subscription (the behaviour of the controller itself, switched off and on, is in `PremFinControllerTest`).
 */
class PremFinFlagTest {
    private fun normalised(file: File): String = file.readText().replace(Regex("\\s+"), " ")

    private val gradle = normalised(File("build.gradle.kts"))
    private val main = File("src/main/java/com/tomessa/miff")

    private fun code(file: File) =
        file
            .readLines()
            .filter {
                val line = it.trimStart()
                !line.startsWith("*") && !line.startsWith("//") && !line.startsWith("/*")
            }.joinToString("\n")

    @Test
    fun theFlagIsFalseByDefault_trueInDebugOnly_withAGradleProperty() {
        assertTrue(
            gradle.contains("""val premFinProperty: String? = providers.gradleProperty("miff.premFin").orNull"""),
        )
        assertTrue(gradle.contains("""buildConfigField("boolean", "PREM_FIN", premFinProperty ?: "false")"""))
        assertTrue(gradle.contains("miff.premFin must be true or false"))
        val debugBlock = gradle.substringAfter("debug {").substringBefore("release {")
        assertTrue(debugBlock.contains("""buildConfigField("boolean", "PREM_FIN", premFinProperty ?: "true")"""))
        val restOfBuildTypes = gradle.substringAfter("release {").substringBefore("compileOptions")
        assertFalse(restOfBuildTypes.contains("""premFinProperty ?: "true""""))
    }

    @Test
    fun aRelease_refusesTrueUnlessAskedOnPurpose() {
        val guard = gradle.substringAfter("val premFinOnInRelease")
        assertTrue(guard.contains("miff.allowPremFinInRelease"))
        assertTrue(
            guard.contains("preReleaseBuild") && guard.contains("preReleaseLikeBuild") &&
                guard.contains("GradleException"),
        )
    }

    @Test
    fun theContainerGivesTheSwitchToTheController() {
        val container = normalised(File(main, "AppContainer.kt"))
        assertTrue(container.contains("enabled = BuildConfig.PREM_FIN"))
    }

    @Test
    fun theScreens_drawNothingAndRegisterNothing_whenSwitchedOff() {
        val shell = code(File(main, "ui/main/MainShell.kt"))
        // The reading (nothing is read), the screen (it is not registered) and the host of the banner (none: no banner, and the periodic offer waits for nothing) are all behind the switch.
        assertTrue(shell.contains("if (BuildConfig.PREM_FIN) PremFinReadings(container)"))
        assertTrue(Regex("""if \(BuildConfig\.PREM_FIN\) \{\s*premFinRoute\(""").containsMatchIn(shell))
        assertTrue(
            Regex(
                """premFin =\s*if \(BuildConfig\.PREM_FIN\) \{[\s\S]*?\} else \{\s*null\s*\}""",
            ).containsMatchIn(shell),
        )
        assertEquals(
            "the three entry points of the function",
            3,
            Regex("""BuildConfig\.PREM_FIN""").findAll(shell).count(),
        )
    }

    @Test
    fun theControllerReadsNothingWhenSwitchedOff() {
        val controller = code(File(main, "data/premfin/PremFinController.kt"))
        assertTrue(controller.contains("private val enabled: Boolean = true"))
        // refresh() leaves before touching the subscription or the store; the "due for an opening" question says no.
        assertTrue(
            controller
                .substringAfter(
                    "suspend fun refresh",
                ).substringBefore("mutex.withLock")
                .contains("if (!enabled) return"),
        )
        assertTrue(controller.substringAfter("fun isDueForOpening").contains("if (!enabled) return false"))
    }

    @Test
    fun theReleaseDocumentationNamesTheFlagAndTheOrderOfTheRelease() {
        val readme = File("../../docs/release/README.md").readText()
        assertTrue(readme.contains("PREM_FIN"))
        assertTrue(readme.contains("purgeExcedents"))
        val checklist = File("../../docs/release/checklist-android.md").readText()
        assertTrue(checklist.contains("PREM_FIN"))
        val androidReadme = File("../README.md").readText()
        assertTrue(androidReadme.contains("BuildConfig.PREM_FIN") && androidReadme.contains("-Pmiff.premFin"))
    }
}
