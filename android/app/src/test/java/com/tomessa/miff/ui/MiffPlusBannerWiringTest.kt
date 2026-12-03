package com.tomessa.miff.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Where the Miff+ banner of the Settings is wired (ticket reglages-banniere-miff-plus.md, criteria SB5, SB11, SB16, SB20, SB21), checked on the SOURCE like `SubscriptionWiringRuleTest`:
 * the graph needs the whole container and a NavController, which the screen tests cannot build.
 */
class MiffPlusBannerWiringTest {
    private val main = File("src/main/java/com/tomessa/miff")

    private fun code(path: String): String =
        File(main, path)
            .readText()
            .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
            .lines()
            .joinToString("\n") { it.substringBefore("//") }

    private val shell get() = code("ui/main/MainShell.kt")

    private fun routeBlock(route: String): String {
        val start = shell.indexOf("composable<$route>")
        assertTrue("composable<$route> not found", start >= 0)
        val next = shell.indexOf("composable<", start + 1)
        return shell.substring(start, if (next < 0) shell.length else next)
    }

    @Test
    fun onlyTheFullSettingsRouteGivesABanner_theRestrictedListNever() {
        // One single place builds the entry, and it is in the route of the full Settings.
        assertEquals(1, Regex("""MiffPlusBannerEntry\(""").findAll(shell).count())
        assertTrue(Regex("""MiffPlusBannerEntry\(""").containsMatchIn(routeBlock("SettingsRoute")))
        // The restricted list is the OTHER call of SettingsScreen(...): it never receives a banner.
        val calls = Regex("""SettingsScreen\(""").findAll(shell).map { it.range.first }.toList()
        assertEquals("the full route and the restricted list", 2, calls.size)
        val restricted = shell.substring(calls.last()).substringBefore("\n    }\n")
        assertTrue("that is the restricted call", "onOpenMyInfo = null" in restricted)
        assertFalse("the restricted list never gets a banner", "banner" in restricted)
    }

    @Test
    fun aTapOpensTheExistingOffer_withTheReasonAbonnement_andNothingElse() {
        val block = routeBlock("SettingsRoute")
        // Same route, same reason as the line "Abonnement": the close cross after 3 s, `paywall_shown`/`paywall_dismissed` with trigger `subscription`, and the periodic counter
        // reset (`onDisplayed`) all come with it; the single top navigation gives one display for two quick taps. The tap itself is `NavController.openMiffPlusOffer()`, pressed for
        // real in `PeriodicPaywallEntryTest` (the real banner, the real offer route).
        assertTrue(
            Regex(
                """MiffPlusBannerEntry\(variant\)\s*\{\s*navController\.openMiffPlusOffer\(\)\s*\}""",
            ).containsMatchIn(block),
        )
        val helper = code("ui/settings/MiffPlusBanner.kt")
        assertTrue(
            Regex(
                """navigate\(PlacePaywallRoute\.of\(PaywallReason\.SUBSCRIPTION\)\)\s*\{\s*launchSingleTop\s*=\s*true\s*\}""",
            ).containsMatchIn(helper),
        )
        assertFalse("no analytics call of its own", Regex("""(?i)analytics|tracker|track\(""").containsMatchIn(block))
        assertFalse(
            "no periodic rule touched from the Settings",
            block.contains("periodicPaywall") || block.contains("PeriodicPaywall"),
        )
    }

    @Test
    fun theBannerFollowsThePurchaseSwitch_andReadsNothingWhenItIsOff() {
        val block = routeBlock("SettingsRoute")
        assertTrue(
            Regex(
                """MiffPlusBannerViewModel\(\s*container\.subscriptionRepository\s*,\s*BuildConfig\.PREMIUM_PURCHASE\s*,?\s*\)""",
            ).containsMatchIn(block),
        )
        assertTrue(
            Regex(
                """miffPlusBannerFor\(\s*bannerDirectory\s*,\s*bannerStatus\s*,\s*BuildConfig\.PREMIUM_PURCHASE\s*\)""",
            ).containsMatchIn(block),
        )
        // The view model reads only when the purchase is on.
        val viewModel = code("ui/settings/MiffPlusBannerViewModel.kt")
        assertTrue(Regex("""if \(purchaseOn\)\s*\{\s*viewModelScope\.launch""").containsMatchIn(viewModel))
    }

    @Test
    fun theCardUsesTheTokensOfTheOffer_notCopiedValues() {
        // Decision of the PM, 2026-12-02: the same background gradient and the same headline gradient as the offer, from the SAME definitions.
        val card = code("ui/settings/MiffPlusBanner.kt")
        assertTrue(card.contains(".background(GradientPaywallBackground)"))
        assertTrue(card.contains("style = textTitleBold24Gradient"))
        val paywall = code("ui/paywall/PaywallScreen.kt")
        assertTrue(
            "the offer uses the same background token",
            paywall.contains(".background(GradientPaywallBackground)"),
        )
        assertTrue("the offer uses the same headline style", paywall.contains("style = textTitleBold24Gradient"))
        // No colour, brush or shadow written by hand in the card; no outline but the focus ring.
        assertFalse(Regex("""Color\(0x|Brush\.|miffShadow|ShadowDefault""").containsMatchIn(card))
        assertEquals("one border only: the focus ring", 1, Regex("""\.border\(""").findAll(card).count())
    }

    @Test
    fun theBannerIsTheFirstElement_ofTheScrollingContent() {
        val list = code("ui/settings/SettingsScreens.kt")
        val body = list.substring(list.indexOf("SettingsScaffold(title = stringResource(R.string.settings_title)"))
        assertTrue(body.substringAfter("onBack = onBack) {").trimStart().startsWith("MiffPlusBannerSlot(banner)"))
    }

    @Test
    fun theBannerHasNoSwitchOfItsOwn_noRemoteSetting_noEvent() {
        val rule = code("domain/subscription/MiffPlusBanner.kt")
        assertTrue("const val ENABLED = true" in rule)
        assertFalse(Regex("""(?i)remoteconfig|BuildConfig""").containsMatchIn(rule))
        val gradle = File("build.gradle.kts").readText()
        assertFalse("the banner adds no build switch", gradle.contains("MIFF_PLUS_BANNER"))
        val analytics = code("domain/analytics/AnalyticsEvent.kt")
        assertFalse("no event for the banner", Regex("""(?i)banner""").containsMatchIn(analytics))
    }
}
