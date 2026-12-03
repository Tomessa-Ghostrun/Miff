package com.tomessa.miff.domain.paywall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The periodic offer and the banner of the end of the subscription (ticket docs/tickets/prem-fin-v2.md, 9.12; criterion FA11): the offer never comes in a session where the banner was shown, and
 * waits while the end of the subscription is being read; the next session is not affected. The rest of the rules is in [PeriodicPaywallRulesTest].
 */
class PeriodicPaywallPremFinTest {
    private class Clock(
        var now: Long = 1_000_000L,
    ) : MonotonicClock {
        override fun nowMillis(): Long = now
    }

    private class MemoryStore(
        var value: Int = 10,
    ) : PeriodicPaywallCounterStore {
        override fun read() = value

        override fun write(count: Int) {
            value = count
        }

        override fun clear() {
            value = 0
        }
    }

    private val clock = Clock()
    private val store = MemoryStore()
    private val rules = PeriodicPaywallRules(store, clock, openingsBetween = 10)

    private fun calm(premFinReading: Boolean = false) =
        PeriodicPaywallSituation(
            miffPlus = false,
            tabsInFront = true,
            updateScreenOpen = false,
            keyboardOpen = false,
            messageOpen = false,
            ownAlertInProgress = false,
            lovedOneAlertUnseen = false,
            premFinReading = premFinReading,
        )

    private fun PeriodicPaywallRules.coldStartAndTap() {
        onForeground()
        onShellShown()
        onTouch(pressed = true)
        onActivation()
        onTouch(pressed = false)
        clock.now += PeriodicPaywallDefaults.QUIET_AFTER_TOUCH_MILLIS
    }

    @Test
    fun withoutTheBanner_theOfferComesAsBefore() {
        rules.coldStartAndTap()
        assertEquals(PeriodicPaywallDecision.Show, rules.evaluate(calm()))
    }

    @Test
    fun aBannerShownInTheSession_keepsTheOfferAway_forTheWholeSession() {
        rules.coldStartAndTap()
        rules.onBannerShown()
        assertEquals(PeriodicPaywallDecision.No, rules.evaluate(calm()))
        clock.now += 60_000L
        assertEquals(PeriodicPaywallDecision.No, rules.evaluate(calm()))
    }

    @Test
    fun theCounterIsLeftAlone_theOfferIsOnlyPostponed() {
        rules.coldStartAndTap()
        rules.onBannerShown()
        rules.evaluate(calm())
        assertEquals(10, store.value)
    }

    @Test
    fun theNextSession_isNotAffected() {
        rules.coldStartAndTap()
        rules.onBannerShown()
        rules.onBackground()
        clock.now += PeriodicPaywallDefaults.BACKGROUND_MILLIS
        rules.onForeground()
        rules.onTouch(pressed = true)
        rules.onActivation()
        rules.onTouch(pressed = false)
        clock.now += PeriodicPaywallDefaults.QUIET_AFTER_TOUCH_MILLIS
        assertEquals(PeriodicPaywallDecision.Show, rules.evaluate(calm()))
    }

    @Test
    fun whileTheEndOfTheSubscriptionIsBeingRead_theOfferWaits() {
        rules.coldStartAndTap()
        assertEquals(PeriodicPaywallDecision.No, rules.evaluate(calm(premFinReading = true)))
        assertTrue(calm(premFinReading = true).forbidden)
        assertEquals(PeriodicPaywallDecision.Show, rules.evaluate(calm(premFinReading = false)))
    }

    @Test
    fun signOut_forgetsTheBannerOfThePreviousPerson() {
        rules.coldStartAndTap()
        rules.onBannerShown()
        rules.clear()
        store.value = 10
        rules.coldStartAndTap()
        assertEquals(PeriodicPaywallDecision.Show, rules.evaluate(calm()))
    }
}
