package com.tomessa.miff.domain.premfin

import com.tomessa.miff.domain.subscription.EntitlementDocument
import com.tomessa.miff.domain.subscription.SubscriptionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Where the Miff+ of the account stands, line by line of the tables of sections 5 and 7 of the ticket docs/tickets/prem-fin-v2.md (criterion FA2). The phase is read from the RAW document:
 * the banner never announces a deletion the server will not make.
 */
class PremFinPhaseTest {
    private val day = PremFinDefaults.DAY_MILLIS
    private val now = 1_800_000_000_000L

    private fun store(
        state: String?,
        end: Long?,
        active: Boolean? = true,
        willRenew: Boolean? = null,
        source: String = "google_play",
    ) = EntitlementDocument(
        active = active,
        expiresAtMillis = end,
        source = source,
        state = state,
        willRenew = willRenew,
    )

    private fun manual(
        end: Long?,
        active: Boolean? = true,
    ) = EntitlementDocument(active = active, expiresAtMillis = end, source = "manual")

    private fun phase(document: EntitlementDocument?) = premFinPhase(document, now)

    // ---- no banner ----------------------------------------------------------------------------------------------------------------------

    @Test
    fun noDocument_neverHadMiffPlus_saysNothing() {
        assertNull(phase(null))
    }

    @Test
    fun aSubscriptionThatRenews_saysNothing() {
        assertNull(phase(store("active", now + 10 * day, willRenew = true)))
        assertNull(phase(store("trial", now + 3 * day, willRenew = true)))
        assertNull(phase(store("active", now + 10 * day, willRenew = null)))
    }

    @Test
    fun cancelledAt20Days_showsTheDateVariant() {
        val end = now + 20 * day
        val phase = phase(store("canceled", end, willRenew = false))
        assertEquals(PremFinPhase.Ending(end, SubscriptionSource.GOOGLE_PLAY), phase)
        assertEquals(PremFinVariant.DATE, phase?.variant)
        assertEquals(PremFinAction.STAY, phase?.action)
        assertEquals(end, phase?.dateMillis)
    }

    @Test
    fun cancelledAt200Days_saysNothing() {
        assertNull(phase(store("canceled", now + 200 * day, willRenew = false)))
    }

    @Test
    fun theWindowIs30DaysIncluded() {
        assertEquals(30, PremFinDefaults.BANNER_WINDOW_DAYS)
        assertEquals(PremFinVariant.DATE, phase(store("canceled", now + 30 * day))?.variant)
        assertNull(phase(store("canceled", now + 30 * day + 1)))
    }

    @Test
    fun aCancelledTrial_orAnActiveDocumentThatDoesNotRenew_countsAsCancelled() {
        assertEquals(PremFinVariant.DATE, phase(store("trial", now + 4 * day, willRenew = false))?.variant)
        assertEquals(PremFinVariant.DATE, phase(store("active", now + 4 * day, willRenew = false))?.variant)
    }

    @Test
    fun gracePeriod_saysNothing() {
        assertNull(phase(store("grace", now + 3 * day)))
    }

    @Test
    fun onHold_showsThePaymentVariant_withoutDate() {
        val phase = phase(store("on_hold", now - day, active = false))
        assertEquals(PremFinPhase.PaymentHold(SubscriptionSource.GOOGLE_PLAY), phase)
        assertEquals(PremFinVariant.PAYMENT, phase?.variant)
        assertEquals(PremFinAction.UPDATE_PAYMENT, phase?.action)
        assertNull(phase?.dateMillis)
    }

    @Test
    fun confirmedEnd_showsTheEndedVariant_withTheDateOfTheDeletion() {
        val end = now - 2 * day
        val phase = phase(store("expired", end, active = false))
        val purge = end + PremFinDefaults.PURGE_DELAY_DAYS * day
        assertEquals(PremFinPhase.Ended(purge, SubscriptionSource.GOOGLE_PLAY), phase)
        assertEquals(PremFinVariant.ENDED, phase?.variant)
        assertEquals(PremFinAction.RESUME, phase?.action)
        assertEquals(purge, phase?.dateMillis)
    }

    @Test
    fun confirmedEnd_whenTheDateHasPassed_showsNoDate_neverAPastDate() {
        val phase = phase(store("expired", now - 20 * day, active = false))
        assertEquals(PremFinVariant.ENDED_NO_DATE, phase?.variant)
        assertNull(phase?.dateMillis)
    }

    @Test
    fun anEndWithNoDateAtAll_isNotAnEndTheServerActsOn_saysNothing() {
        assertNull(phase(store("revoked", null, active = false)))
    }

    @Test
    fun theDateOfTheDeletion_followsTheLaterOfTheEndAndTheLastWrite_likeTheServer() {
        // A payment suspension that lasted: the document was last written after its date, and the server counts from there.
        val end = now - 10 * day
        val written = now - 2 * day
        val doc = store("expired", end, active = false).copy(updatedAtMillis = written)
        assertEquals(written + 7 * day, phase(doc)?.dateMillis)
        // A write older than the date changes nothing.
        val recent = now - day
        assertEquals(
            recent + 7 * day,
            phase(
                store("expired", recent, active = false).copy(
                    updatedAtMillis =
                        now - 30 * day,
                ),
            )?.dateMillis,
        )
    }

    @Test
    fun aRefund_isTreatedLikeTheEnd() {
        assertEquals(PremFinVariant.ENDED, phase(store("revoked", now, active = false))?.variant)
    }

    @Test
    fun anActiveDocumentWithAPastDate_isNotAnEndTheServerConfirmed_saysNothing() {
        assertNull(phase(store("active", now - 5 * day, active = true)))
        assertNull(phase(store("canceled", now - 5 * day, active = true)))
    }

    @Test
    fun aDocumentThatContradictsItself_orHasNoKnownState_saysNothing() {
        assertNull(phase(store("expired", now + 10 * day)))
        assertNull(phase(store(null, now + 10 * day)))
        assertNull(phase(store("something-new", now + 10 * day)))
        assertNull(phase(store("canceled", null)))
    }

    @Test
    fun anUnknownSource_saysNothing() {
        assertNull(phase(store("expired", now - day, active = false, source = "other_store")))
    }

    // ---- manual access ------------------------------------------------------------------------------------------------------------------

    @Test
    fun manualAccessEndingIn10Days_showsTheDateVariant_withNoButton() {
        val end = now + 10 * day
        val phase = phase(manual(end))
        assertEquals(PremFinPhase.Ending(end, null), phase)
        assertEquals(PremFinAction.NONE, phase?.action)
    }

    @Test
    fun manualAccessEndingInAYear_saysNothing() {
        assertNull(phase(manual(now + 365 * day)))
    }

    @Test
    fun manualAccessOver_showsTheEndedVariant_withNoButton() {
        val end = now - day
        val phase = phase(manual(end))
        assertEquals(PremFinVariant.ENDED, phase?.variant)
        assertEquals(end + 7 * day, phase?.dateMillis)
        assertEquals(PremFinAction.NONE, phase?.action)
        // Long over: no date.
        assertEquals(PremFinVariant.ENDED_NO_DATE, phase(manual(now - 30 * day))?.variant)
    }

    @Test
    fun manualAccessWithoutDate_saysNothing() {
        assertNull(phase(manual(null)))
    }

    @Test
    fun theConstantsAreTheOnesOfTheTicket() {
        assertEquals(7, PremFinDefaults.PURGE_DELAY_DAYS)
        assertEquals(30, PremFinDefaults.BANNER_WINDOW_DAYS)
        assertEquals(7, PremFinDefaults.BANNER_REAPPEAR_DAYS)
    }
}
