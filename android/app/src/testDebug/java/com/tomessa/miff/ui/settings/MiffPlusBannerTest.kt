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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
import com.tomessa.miff.ui.theme.colorBgCanvas
import com.tomessa.miff.ui.theme.colorBgGradientEnd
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
    fun theBanner_isTheFirstElement_aboveTheFirstRow_withMoreRoomThanBetweenTwoRows() {
        settings(discover)
        val bar = composeRule.onNodeWithContentDescription(text(R.string.auth_back_a11y)).getUnclippedBoundsInRoot()
        val banner = composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).getUnclippedBoundsInRoot()
        val firstRow = composeRule.onNodeWithText(text(R.string.settings_my_info_title)).getUnclippedBoundsInRoot()
        assertTrue("the banner is under the top bar, not behind it", banner.top >= bar.bottom)
        assertTrue("the banner is above the first row", banner.bottom <= firstRow.top)
        // The room under it is at least the 24 dp of the design fiche (a row only has 8 dp of padding): it is not taken for one more row.
        assertTrue(
            "the first row is set apart from the banner: ${firstRow.top - banner.bottom}",
            (firstRow.top - banner.bottom) >= 23.dp,
        )
        // "À propos et aide" is still the last row of the screen.
        composeRule.onNodeWithText(text(R.string.about_title)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theBanner_isFirstInTheReadingOrder_afterTheBackButton() {
        settings(discover)
        val clickable = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertEquals("the back button comes first", Role.Button, clickable[0].config[SemanticsProperties.Role])
        assertEquals(MIFF_PLUS_BANNER_TAG, clickable[1].config[SemanticsProperties.TestTag])
        assertTrue(
            "then the rows",
            clickable[2].config[SemanticsProperties.Text].any {
                it.text ==
                    text(R.string.settings_my_info_title)
            },
        )
    }

    @Test
    fun theCard_hasTheGradientOfTheOffer_light_atTheTop_greenYellowAtTheBottom_withoutOutlineOrShadow() {
        settings(discover)
        val image = composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).captureToImage().asAndroidBitmap()
        // In the padding zone, away from the rounded corners and from the content: the same two colours as the background of the offer, from the SAME tokens.
        val top = image.getPixel(image.width / 2, 2)
        val bottom = image.getPixel(image.width / 2, image.height - 3)

        fun near(
            actual: Int,
            expected: Color,
            tolerance: Int,
        ): Boolean {
            val e = expected.toArgb()
            return listOf(16, 8, 0).all { shift ->
                kotlin.math.abs(((actual shr shift) and 0xFF) - ((e shr shift) and 0xFF)) <=
                    tolerance
            }
        }
        assertTrue("top is the canvas colour (${Integer.toHexString(top)})", near(top, colorBgCanvas, 6))
        assertTrue(
            "bottom is the end of the gradient (${Integer.toHexString(bottom)})",
            near(bottom, colorBgGradientEnd, 8),
        )
    }

    @Test
    fun theDiscoverVariant_saysDiscover_andNeverAPriceOrANumber() {
        settings(discover)
        composeRule.onNodeWithText(text(R.string.settings_banner_title)).assertIsDisplayed()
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
    fun theBannerAppearsAbove_theRowsMoveDown_withoutOverlap_andKeepTheirOrder() {
        var entry by mutableStateOf<MiffPlusBannerEntry?>(null)
        composeRule.setContent {
            MiffTheme { Box(Modifier.fillMaxSize()) { SettingsScreen({}, {}, {}, {}, {}, {}, banner = entry) } }
        }
        val before = composeRule.onNodeWithText(text(R.string.settings_my_info_title)).getUnclippedBoundsInRoot()
        composeRule.runOnIdle { entry = discover }
        composeRule.waitForIdle()
        val banner = composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).getUnclippedBoundsInRoot()
        val first = composeRule.onNodeWithText(text(R.string.settings_my_info_title)).getUnclippedBoundsInRoot()
        val second = composeRule.onNodeWithText(text(R.string.settings_account_title)).getUnclippedBoundsInRoot()
        assertTrue("the first row went down", first.top > before.top)
        assertTrue("no overlap with the banner", banner.bottom <= first.top)
        assertTrue("same order", first.top < second.top)
    }
}
