package com.tomessa.miff.ui.settings

import com.tomessa.miff.data.miff.DirectoryState
import com.tomessa.miff.data.subscription.SubscriptionRepository
import com.tomessa.miff.domain.miff.MiffSummary
import com.tomessa.miff.domain.subscription.EntitlementDocument
import com.tomessa.miff.domain.subscription.MiffPlusBannerVariant
import com.tomessa.miff.domain.subscription.SubscriptionStatus
import com.tomessa.miff.testsupport.FakeEntitlementStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * What the Miff+ banner of the Settings reads (ticket reglages-banniere-miff-plus.md, SB3, SB4, SB7, SB21): NOTHING when the purchase is off, ONE read of the server when it is on,
 * never a loop, never a write; and how the list of Miffs and the status are put together.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MiffPlusBannerViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val store = FakeEntitlementStore()
    private val repository =
        SubscriptionRepository(store, currentUid = { "uid-1" }, nowMillis = { NOW }, timeoutMillis = 8_000L)

    private fun directory(
        premium: Boolean,
        known: Boolean = true,
    ) = DirectoryState.Ready(
        listOf(MiffSummary("A".repeat(20), "Chez nous")),
        "A".repeat(20),
        premium = premium,
        fromCache = !known,
        premiumKnown = known,
    )

    @Test
    fun withThePurchaseOff_nothingIsRead_atAll() =
        runTest(dispatcher) {
            val viewModel = MiffPlusBannerViewModel(repository, purchaseOn = false)
            runCurrent()
            assertEquals(0, store.reads)
            assertNull(viewModel.status.value)
            // The list of Miffs alone decides.
            assertEquals(
                MiffPlusBannerVariant.COMING_SOON,
                miffPlusBannerFor(directory(premium = false), viewModel.status.value, purchaseOn = false),
            )
        }

    @Test
    fun withThePurchaseOn_theServerIsReadOnce_andNeverAgain() =
        runTest(dispatcher) {
            val viewModel = MiffPlusBannerViewModel(repository, purchaseOn = true)
            runCurrent()
            assertEquals(1, store.reads)
            assertEquals(SubscriptionStatus.Free, viewModel.status.value)
            runCurrent()
            assertEquals("never in a loop", 1, store.reads)
            assertEquals(
                MiffPlusBannerVariant.DISCOVER,
                miffPlusBannerFor(directory(premium = false), viewModel.status.value, purchaseOn = true),
            )
        }

    @Test
    fun withThePurchaseOn_aFailedRead_leavesTheBannerOut() =
        runTest(dispatcher) {
            store.failure = IOException("offline")
            val viewModel = MiffPlusBannerViewModel(repository, purchaseOn = true)
            runCurrent()
            assertNull(viewModel.status.value)
            assertNull(miffPlusBannerFor(directory(premium = false), viewModel.status.value, purchaseOn = true))
        }

    @Test
    fun aSuspendedOrRefundedSubscription_hidesTheBanner() =
        runTest(dispatcher) {
            listOf("on_hold", "revoked").forEach { state ->
                store.document = EntitlementDocument(false, NOW - 1, "google_play", state = state)
                val viewModel = MiffPlusBannerViewModel(repository, purchaseOn = true)
                runCurrent()
                assertNull(
                    state,
                    miffPlusBannerFor(directory(premium = false), viewModel.status.value, purchaseOn = true),
                )
            }
        }

    @Test
    fun anExpiredSubscription_seesTheBanner() =
        runTest(dispatcher) {
            store.document = EntitlementDocument(false, NOW - 1, "google_play", state = "expired")
            val viewModel = MiffPlusBannerViewModel(repository, purchaseOn = true)
            runCurrent()
            assertEquals(
                MiffPlusBannerVariant.DISCOVER,
                miffPlusBannerFor(directory(premium = false), viewModel.status.value, purchaseOn = true),
            )
        }

    @Test
    fun thePlanOfTheList_mustBeConfirmedByTheServer_andAPurchaseHidesTheBannerAtOnce() =
        runTest(dispatcher) {
            val viewModel = MiffPlusBannerViewModel(repository, purchaseOn = false)
            runCurrent()
            val off = false
            // Not loaded, unavailable, or a plan that only comes from the cache (offline): no banner (SB3).
            assertNull(miffPlusBannerFor(DirectoryState.Loading, null, off))
            assertNull(miffPlusBannerFor(DirectoryState.Unavailable, null, off))
            assertNull(miffPlusBannerFor(directory(premium = false, known = false), viewModel.status.value, off))
            // Confirmed free: the banner. The list is put right at once when a purchase is confirmed (MiffDirectory.onPremiumGranted): the banner goes with it.
            assertEquals(MiffPlusBannerVariant.COMING_SOON, miffPlusBannerFor(directory(premium = false), null, off))
            assertNull(miffPlusBannerFor(directory(premium = true), null, off))
        }

    private companion object {
        const val NOW = 10_000L
    }
}
