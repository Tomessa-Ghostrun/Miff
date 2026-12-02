package com.tomessa.miff.domain.premfin

import com.tomessa.miff.domain.subscription.SubscriptionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** When the banner shows and when a closed one comes back (ticket docs/tickets/prem-fin-v2.md, sections 6.1 and 7; criteria FA2 and FA4). */
class PremFinBannerRulesTest {
    private val day = PremFinDefaults.DAY_MILLIS
    private val now = 1_800_000_000_000L
    private val ending = PremFinPhase.Ending(now + 20 * day, SubscriptionSource.GOOGLE_PLAY)
    private val excess = PremFinExcess("mA", listOf(RemovedMiff("mB", true)), listOf("p1"), listOf("p4"))
    private val none = PremFinExcess("mA", emptyList(), listOf("p1"), emptyList())

    @Test
    fun noPhase_noBanner() {
        assertFalse(PremFinBannerRules.isVisible(null, excess, null, now))
    }

    @Test
    fun nothingToDelete_noBanner() {
        assertFalse(PremFinBannerRules.isVisible(ending, none, null, now))
    }

    @Test
    fun neverClosed_showsTheBanner() {
        assertTrue(PremFinBannerRules.isVisible(ending, excess, null, now))
    }

    @Test
    fun closed_staysClosedFor7Days_thenComesBack() {
        val closed = PremFinBannerRules.dismissalOf(ending, excess, now)
        assertFalse(PremFinBannerRules.isVisible(ending, excess, closed, now + 1))
        assertFalse(PremFinBannerRules.isVisible(ending, excess, closed, now + 7 * day - 1))
        assertTrue(PremFinBannerRules.isVisible(ending, excess, closed, now + 7 * day))
        assertEquals(7, PremFinDefaults.BANNER_REAPPEAR_DAYS)
    }

    @Test
    fun closed_comesBackEarlier_whenTheWordingChanges() {
        val closed = PremFinBannerRules.dismissalOf(ending, excess, now)
        val hold = PremFinPhase.PaymentHold(SubscriptionSource.GOOGLE_PLAY)
        assertTrue(PremFinBannerRules.isVisible(hold, excess, closed, now + day))
        val ended = PremFinPhase.Ended(now + 5 * day, SubscriptionSource.GOOGLE_PLAY)
        assertTrue(PremFinBannerRules.isVisible(ended, excess, closed, now + day))
    }

    @Test
    fun closed_comesBackEarlier_whenTheDateItShowedChanges() {
        val closed = PremFinBannerRules.dismissalOf(ending, excess, now)
        val moved = PremFinPhase.Ending(now + 25 * day, SubscriptionSource.GOOGLE_PLAY)
        assertTrue(PremFinBannerRules.isVisible(moved, excess, closed, now + day))
    }

    @Test
    fun closed_comesBackEarlier_whenTheDateDisappears() {
        val ended = PremFinPhase.Ended(now + 3 * day, SubscriptionSource.GOOGLE_PLAY)
        val closed = PremFinBannerRules.dismissalOf(ended, excess, now)
        // The date passed: the wording without a date is a new phase.
        val noDate = PremFinPhase.Ended(null, SubscriptionSource.GOOGLE_PLAY)
        assertTrue(PremFinBannerRules.isVisible(noDate, excess, closed, now + day))
    }

    @Test
    fun closed_comesBackEarlier_whenTheListChanges() {
        val closed = PremFinBannerRules.dismissalOf(ending, excess, now)
        val longer = excess.copy(removedPlaceIds = listOf("p4", "p5"))
        assertTrue(PremFinBannerRules.isVisible(ending, longer, closed, now + day))
        val otherMiff = excess.copy(removedMiffs = listOf(RemovedMiff("mC", true)))
        assertTrue(PremFinBannerRules.isVisible(ending, otherMiff, closed, now + day))
    }

    @Test
    fun theSameListInAnotherOrder_isTheSameList() {
        val a =
            PremFinExcess(
                "mA",
                listOf(RemovedMiff("mB", true), RemovedMiff("mC", false)),
                emptyList(),
                listOf("p5", "p4"),
            )
        val b =
            PremFinExcess(
                "mA",
                listOf(RemovedMiff("mC", false), RemovedMiff("mB", true)),
                emptyList(),
                listOf("p4", "p5"),
            )
        assertEquals(a.signature(), b.signature())
        assertNotEquals(a.signature(), a.copy(keptMiffId = "mB").signature())
        assertNotEquals(
            a.signature(),
            PremFinExcess(
                "mA",
                listOf(RemovedMiff("mB", false), RemovedMiff("mC", false)),
                emptyList(),
                listOf("p5", "p4"),
            ).signature(),
        )
    }

    @Test
    fun theSignatureIsOnlyAFingerprint_noIdentifierIsInIt() {
        val signature = excess.signature()
        assertTrue(Regex("^[0-9a-f]{16}$").matches(signature))
    }

    @Test
    fun aClockThatWentBack_neverHidesTheBannerLongerThanTheDelay() {
        val closed = PremFinBannerRules.dismissalOf(ending, excess, now)
        assertTrue(PremFinBannerRules.isVisible(ending, excess, closed, now - 30 * day))
    }

    @Test
    fun whatIsKeptWhenTheBannerIsClosed_isFourValuesAndNoName() {
        val closed = PremFinBannerRules.dismissalOf(ending, excess, now)
        assertEquals(now, closed.atMillis)
        assertEquals(PremFinVariant.DATE, closed.variant)
        assertEquals(ending.dateMillis, closed.dateMillis)
        assertEquals(excess.signature(), closed.signature)
    }
}
