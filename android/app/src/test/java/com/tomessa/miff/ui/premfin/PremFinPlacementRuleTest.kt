package com.tomessa.miff.ui.premfin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Where the banner of the end of the subscription is drawn, and what the PREM-FIN code is allowed to do, checked on the SOURCE so that a later change cannot break it unnoticed
 * (ticket docs/tickets/prem-fin-v2.md; criteria FA3, FA10 and the rule "the server deletes, the app writes nothing").
 */
class PremFinPlacementRuleTest {
    private val main = File("src/main/java/com/tomessa/miff")

    private fun text(path: String) = File(main, path).readText()

    private fun code(file: File) =
        file
            .readLines()
            .filter {
                val line = it.trimStart()
                !line.startsWith("*") && !line.startsWith("//") && !line.startsWith("/*")
            }.joinToString("\n")

    @Test
    fun onTheProfile_theBannerIsUnderTheCountdown_andAboveMesMiffs() {
        val source = text("ui/profile/ProfileTabScreen.kt")
        val countdown = source.indexOf("countdownContent()")
        val banner = source.indexOf("premFinBanner()")
        val carousel = source.indexOf("MiffCarouselSection(miffs, carousel, onOpenMiff)")
        assertTrue(countdown in 1 until banner)
        assertTrue("the banner must come before \"Mes Miffs\"", banner < carousel)
    }

    @Test
    fun onTheFeed_theBannerIsTheFirstItem_aboveTheBubble() {
        val source = text("ui/feed/FeedScreen.kt")
        val banner = source.indexOf("item(key = \"prem-fin-banner\")")
        val offline = source.indexOf("feed_offline_note")
        val bubble = source.indexOf("item(key = \"bubble\")")
        assertTrue(banner in 1 until offline)
        assertTrue(offline < bubble)
    }

    @Test
    fun theBanner_isGivenToTheFeedAndTheProfileOnly_neverTheUpdateOrTheSettings() {
        val shell = code(File(main, "ui/main/MainShell.kt"))
        assertEquals(
            "exactly the Feed and the Profile receive it",
            2,
            Regex("""premFinBanner = premFinBanner""").findAll(shell).count(),
        )
        val updateBlock =
            shell
                .substringAfter(
                    "MainTab.UPDATE -> {",
                ).substringBefore("private const val CONFIRMATION_MILLIS")
        assertFalse(
            "the Update never shows the banner",
            "premFinBanner" in updateBlock || "PremFinBanner" in updateBlock,
        )
        val settings =
            File(
                main,
                "ui/settings",
            ).walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { code(it) }
        assertFalse("the Settings never show the banner", "PremFin" in settings || "premFin" in settings)
    }

    @Test
    fun theBanner_givesWayToAnAlert_ofDanger() {
        val shell = code(File(main, "ui/main/MainShell.kt"))
        assertTrue("alertActive" in shell.substringAfter("premFinBannerPhase(").substringBefore(")\n"))
        val routes = code(File(main, "ui/premfin/PremFinRoutes.kt"))
        assertTrue("if (alertShown || !state.bannerVisible) return null" in routes)
    }

    @Test
    fun thePremFinCode_neverWritesNeverDeletesAndCallsNoFunction() {
        val files =
            listOf("data/premfin", "domain/premfin", "ui/premfin")
                .flatMap { File(main, it).walkTopDown().filter { f -> f.isFile && f.extension == "kt" }.toList() }
        assertTrue(files.size >= 10)
        val forbidden =
            listOf(
                Regex("""\.set\("""),
                Regex("""\.update\("""),
                Regex("""\.delete\("""),
                Regex("""\.add\("""),
                Regex("""runTransaction"""),
                Regex("""\.batch\("""),
                Regex("""commit\("""),
                Regex("""httpsCallable"""),
                Regex("""FirebaseFunctions"""),
                Regex("""FirebaseAnalytics"""),
                Regex("""AnalyticsTracker"""),
                Regex("""logEvent"""),
            )
        files.forEach { file ->
            val source = code(file)
            forbidden.forEach { pattern ->
                // `mutableState.update { ... }` is the state of a flow, not a database write.
                val offenders =
                    pattern.findAll(source).filter { m ->
                        !(
                            pattern.pattern == """\.update\(""" &&
                                source.substring(m.range.last + 1).startsWith("{")
                        )
                    }
                assertFalse("${file.name} uses ${pattern.pattern}", offenders.any())
            }
        }
    }

    @Test
    fun theStoreOfTheDataFolder_usesNoWriteNoBatchNoCallable_atAll() {
        // The explicit list of the review: nothing in data/premfin writes, deletes, adds, batches or calls a function of the server.
        val data =
            File(main, "data/premfin")
                .walkTopDown()
                .filter {
                    it.isFile && it.extension == "kt"
                }.joinToString("\n") { code(it) }
        listOf(
            ".set(",
            ".update(",
            ".delete(",
            ".add(",
            "getHttpsCallable",
            ".batch(",
            "httpsCallable",
            "runTransaction",
        ).forEach {
            assertFalse("data/premfin uses $it", it in data)
        }
    }
}
