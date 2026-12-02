package com.tomessa.miff.ui.settings

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.tomessa.miff.R
import com.tomessa.miff.domain.subscription.MiffPlusBannerVariant
import com.tomessa.miff.ui.theme.MiffTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Miff+ banner at the bottom of the Settings on the JVM (Robolectric, no phone): ticket reglages-banniere-miff-plus.md, criteria SB1, SB8, SB11 (one display per tap is the
 * navigation's `launchSingleTop`, checked in `MiffPlusBannerWiringTest`), SB13, SB22, SB23. The VISIBILITY rule itself is `MiffPlusBannerRulesTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "en-w360dp-h800dp-port-xxhdpi")
class MiffPlusBannerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun text(id: Int): String = context().getString(id)

    private fun settings(
        banner: MiffPlusBannerEntry?,
        fontScale: Float? = null,
    ) {
        composeRule.setContent {
            MiffTheme {
                Box(Modifier.fillMaxSize()) {
                    val content =
                        @Composable {
                            SettingsScreen({}, {}, {}, {}, {}, {}, banner = banner)
                        }
                    if (fontScale == null) {
                        content()
                    } else {
                        CompositionLocalProvider(
                            LocalDensity provides Density(density = 3f, fontScale = fontScale),
                        ) { content() }
                    }
                }
            }
        }
    }

    private val discover = MiffPlusBannerEntry(MiffPlusBannerVariant.DISCOVER) {}

    @Test
    fun theBanner_isTheLastElement_underAboutAndHelp_withMoreRoomThanBetweenTwoRows() {
        settings(discover)
        composeRule.onNodeWithText(text(R.string.about_title)).performScrollTo()
        val about = composeRule.onNodeWithText(text(R.string.about_title)).getUnclippedBoundsInRoot()
        composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).performScrollTo()
        val banner = composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).getUnclippedBoundsInRoot()
        assertTrue("the banner comes after the last line", banner.top >= about.bottom)
        // The room under the last row is at least the 32 dp of the design fiche (a row only has 8 dp of padding): it is not taken for one more row.
        assertTrue(
            "the banner is set apart from the last row: ${banner.top - about.bottom}",
            (banner.top - about.bottom) >= 31.dp,
        )
    }

    @Test
    fun theDiscoverVariant_saysDiscover_andNeverAPriceOrANumber() {
        settings(discover)
        composeRule.onNodeWithText(text(R.string.settings_banner_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.settings_banner_body)).assertIsDisplayed()
        composeRule.onAllNodesWithText(text(R.string.settings_banner_soon_title)).assertCountEquals(0)
        listOf(text(R.string.settings_banner_title), text(R.string.settings_banner_body)).forEach {
            assertFalse("no digit, no currency in: $it", Regex("""[0-9€$£%]""").containsMatchIn(it))
        }
    }

    @Test
    fun theComingSoonVariant_saysItIsNotOpenYet() {
        settings(MiffPlusBannerEntry(MiffPlusBannerVariant.COMING_SOON) {})
        composeRule.onNodeWithText(text(R.string.settings_banner_soon_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.settings_banner_soon_body)).assertIsDisplayed()
        composeRule.onAllNodesWithText(text(R.string.settings_banner_title)).assertCountEquals(0)
    }

    @Test
    fun noBannerGiven_nothingIsDrawn_andNothingIsReserved() {
        settings(null)
        composeRule.onAllNodes(hasTestTag(MIFF_PLUS_BANNER_TAG)).assertCountEquals(0)
        composeRule.onAllNodesWithText("Miff+", substring = true).assertCountEquals(0)
    }

    @Test
    fun aTap_opensTheOffer_once_perTap() {
        var opened = 0
        settings(MiffPlusBannerEntry(MiffPlusBannerVariant.DISCOVER) { opened++ })
        composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun theCard_isOneButton_namedByItsTitleAndText_withAnActionLabel_andNoCloseButton() {
        settings(discover)
        composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).performScrollTo()
        val node = composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).assertHasClickAction().fetchSemanticsNode()
        assertEquals(Role.Button, node.config[SemanticsProperties.Role])
        assertEquals(text(R.string.settings_banner_action_a11y), node.config[SemanticsActions.OnClick].label)
        // One element: the title and the text are merged into it (read as "title, text"), nothing else is focusable inside.
        val merged = node.config[SemanticsProperties.Text].joinToString(" ") { it.text }
        assertTrue(
            merged.contains(text(R.string.settings_banner_title)) &&
                merged.contains(text(R.string.settings_banner_body)),
        )
        composeRule.onAllNodes(hasClickAction() and hasText(text(R.string.settings_banner_title))).assertCountEquals(1)
        // Not closable: nothing named "close", "dismiss", "later" in the card.
        composeRule.onAllNodesWithText("Close", substring = true, ignoreCase = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Later", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test
    fun theCard_isAtLeast48dpHigh_andWide() {
        settings(discover)
        composeRule
            .onNodeWithTag(MIFF_PLUS_BANNER_TAG)
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun withTheLargestFont_theCardGrows_nothingIsCut_andItIsReachedByScrolling() {
        settings(MiffPlusBannerEntry(MiffPlusBannerVariant.COMING_SOON) {}, fontScale = 2f)
        composeRule.onNodeWithText(text(R.string.settings_banner_soon_title)).performScrollTo().assertIsDisplayed()
        // The whole sentence is there as ONE text (no ellipsis: the text has no line limit), and the card is higher than at the normal size.
        composeRule.onNodeWithText(text(R.string.settings_banner_soon_body)).assertIsDisplayed()
        composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).assertHeightIsAtLeast(72.dp)
    }

    @Test
    fun whenTheRightIsConfirmed_theBannerGoesAway_withoutRelaunchingTheScreen() {
        // The entry given by the host turns null as soon as the plan of the list says "Miff+" (a purchase put it right at once).
        var entry by mutableStateOf<MiffPlusBannerEntry?>(discover)
        composeRule.setContent {
            MiffTheme { Box(Modifier.fillMaxSize()) { SettingsScreen({}, {}, {}, {}, {}, {}, banner = entry) } }
        }
        composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle { entry = null }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasTestTag(MIFF_PLUS_BANNER_TAG)).fetchSemanticsNodes().isEmpty()
        }
        // The rows are still there, in the same order.
        composeRule.onNodeWithText(text(R.string.about_title)).assertExists()
    }

    @Test
    fun theBannerAppearsLater_withoutMovingTheRowsAbove() {
        var entry by mutableStateOf<MiffPlusBannerEntry?>(null)
        composeRule.setContent {
            MiffTheme { Box(Modifier.fillMaxSize()) { SettingsScreen({}, {}, {}, {}, {}, {}, banner = entry) } }
        }
        val before = composeRule.onNodeWithText(text(R.string.settings_account_title)).getUnclippedBoundsInRoot()
        composeRule.runOnIdle { entry = discover }
        composeRule.waitForIdle()
        val after = composeRule.onNodeWithText(text(R.string.settings_account_title)).getUnclippedBoundsInRoot()
        assertEquals("nothing above the banner moves when it appears", before, after)
    }
}
