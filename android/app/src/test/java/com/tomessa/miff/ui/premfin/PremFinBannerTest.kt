package com.tomessa.miff.ui.premfin

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.tomessa.miff.domain.premfin.PremFinPhase
import com.tomessa.miff.domain.subscription.SubscriptionSource
import com.tomessa.miff.domain.subscription.formatLongDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** The banner of the end of the subscription: its four wordings, its two gestures, its size (ticket docs/tickets/prem-fin-v2.md; criteria FA2, FA3, FA9). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h800dp-xhdpi", application = android.app.Application::class)
class PremFinBannerTest {
    @get:Rule
    val rule = createComposeRule()

    private val end = 1_800_000_000_000L
    private val date = formatLongDate(end, Locale.US)
    private var opened = 0
    private var closed = 0

    private fun show(phase: PremFinPhase) {
        rule.setContent { PremFinBanner(phase = phase, onOpen = { opened++ }, onClose = { closed++ }) }
    }

    @Test
    fun dateVariant_saysTheDate_andTheFreePlan() {
        show(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule
            .onNodeWithText(
                "After $date, your free plan keeps 1 Miff and 3 trusted places",
                substring = true,
            ).assertIsDisplayed()
        rule.onNodeWithText("See what changes", substring = true).assertIsDisplayed()
    }

    @Test
    fun paymentVariant_hasNoDate() {
        show(PremFinPhase.PaymentHold(SubscriptionSource.GOOGLE_PLAY))
        rule
            .onNodeWithText(
                "If your payment doesn't go through, your free plan will keep only 1 Miff and 3 trusted places",
                substring = true,
            ).assertIsDisplayed()
    }

    @Test
    fun endedVariant_saysTheDateOfTheDeletion() {
        show(PremFinPhase.Ended(end, SubscriptionSource.GOOGLE_PLAY))
        rule
            .onNodeWithText(
                "From $date on, your free plan keeps only 1 Miff and 3 trusted places",
                substring = true,
            ).assertIsDisplayed()
    }

    @Test
    fun endedVariantWithoutDate_saysNoDate() {
        show(PremFinPhase.Ended(null, SubscriptionSource.GOOGLE_PLAY))
        rule
            .onNodeWithText(
                "Your free plan keeps only 1 Miff and 3 trusted places",
                substring = true,
            ).assertIsDisplayed()
    }

    @Test
    fun theBannerIsOneButton_thatReadsTheSentenceAndTheLink() {
        show(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        // One clickable element carries the sentence AND "See what changes" (a screen reader reads them together); the cross is another element.
        rule
            .onNode(
                hasClickAction() and hasText("After $date", substring = true) and
                    hasText("See what changes", substring = true),
            ).assertIsDisplayed()
    }

    @Test
    fun touchingTheBanner_opensTheScreen() {
        show(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule.onNodeWithText("See what changes", substring = true).performClick()
        assertEquals(1, opened)
        assertEquals(0, closed)
    }

    @Test
    fun theCross_closes_andDoesNotOpen() {
        show(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule.onNodeWithContentDescription("Close").performClick()
        assertEquals(1, closed)
        assertEquals(0, opened)
    }

    @Test
    fun theCross_isAtLeast48dp() {
        show(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule.onNodeWithContentDescription("Close").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun theLink_isAtLeast48dpHigh() {
        show(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY))
        rule.onNodeWithText("See what changes").assertHeightIsAtLeast(48.dp)
    }
}
