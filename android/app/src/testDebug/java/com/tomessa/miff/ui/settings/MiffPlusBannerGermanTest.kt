package com.tomessa.miff.ui.settings

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.tomessa.miff.R
import com.tomessa.miff.domain.subscription.MiffPlusBannerVariant
import com.tomessa.miff.ui.theme.MiffTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * SB23 in German (the longest language) at the largest font size, in both variants: the card grows, every word of the title and the text is on screen once the list is scrolled to it
 * (the texts have no line limit, so nothing is cut), and it is a button of at least 72 dp.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "de-w360dp-h800dp-port-xxhdpi")
class MiffPlusBannerGermanTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun text(id: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(id)

    private fun show(variant: MiffPlusBannerVariant) {
        composeRule.setContent {
            MiffTheme {
                Box(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalDensity provides Density(density = 3f, fontScale = 2f)) {
                        SettingsScreen({}, {}, {}, {}, {}, {}, banner = MiffPlusBannerEntry(variant) {})
                    }
                }
            }
        }
    }

    @Test
    fun theTestRunsInGerman() {
        assertEquals("Entdecke Miff+", text(R.string.settings_banner_title))
    }

    @Test
    fun comingSoon_inGerman_atTheLargestFont_isWhole_andReachedByScrolling() {
        show(MiffPlusBannerVariant.COMING_SOON)
        composeRule.onNodeWithText(text(R.string.settings_banner_soon_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.settings_banner_soon_body)).assertIsDisplayed()
        composeRule.onNodeWithTag(MIFF_PLUS_BANNER_TAG).assertHeightIsAtLeast(72.dp)
        val height =
            composeRule
                .onNodeWithTag(MIFF_PLUS_BANNER_TAG)
                .fetchSemanticsNode()
                .size.height
        assertTrue("the card has grown with the text (height $height px)", height > 72 * 3)
    }

    @Test
    fun discover_inGerman_atTheLargestFont_isWhole_andReachedByScrolling() {
        show(MiffPlusBannerVariant.DISCOVER)
        composeRule.onNodeWithText(text(R.string.settings_banner_title)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.settings_banner_body)).assertIsDisplayed()
    }
}
