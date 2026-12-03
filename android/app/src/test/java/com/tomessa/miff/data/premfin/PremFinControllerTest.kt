package com.tomessa.miff.data.premfin

import com.tomessa.miff.data.subscription.SubscriptionRepository
import com.tomessa.miff.data.subscription.SubscriptionStore
import com.tomessa.miff.domain.premfin.PremFinDefaults
import com.tomessa.miff.domain.premfin.PremFinDismissal
import com.tomessa.miff.domain.premfin.PremFinDismissalStore
import com.tomessa.miff.domain.premfin.PremFinPlaceData
import com.tomessa.miff.domain.premfin.PremFinVariant
import com.tomessa.miff.domain.subscription.EntitlementDocument
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * The reading of the end of the subscription (ticket docs/tickets/prem-fin-v2.md; criteria FA2, FA4, FA7, FA10), with fakes: what is read and when (cost), what is shown when the server
 * cannot be reached, what a closed banner remembers.
 */
class PremFinControllerTest {
    private val day = PremFinDefaults.DAY_MILLIS
    private val now = 1_800_000_000_000L
    private var uid: String? = "u1"

    private class FakeSubscription(
        var document: EntitlementDocument? = null,
        var serverDown: Boolean = false,
        var cached: EntitlementDocument? = null,
    ) : SubscriptionStore {
        var reads = 0

        override suspend fun read(uid: String): EntitlementDocument? {
            reads++
            if (serverDown) throw IOException("offline")
            return document
        }

        override suspend fun readFromCache(uid: String): EntitlementDocument? = cached
    }

    private class FakePremFin : PremFinStore {
        var serverDown = false
        var cacheEmpty = false
        var cachePlacesEmpty = false
        var unreadableLine = false
        var reads = 0
        val memberships = mutableListOf<PremFinMembershipRef>()
        val miffs = mutableMapOf<String, PremFinMiffDoc>()
        val places = mutableMapOf<String, List<PremFinPlaceData>>()
        val members = mutableMapOf<String, Int>()
        val denied = mutableSetOf<String>()

        private fun check(fromServer: Boolean) {
            reads++
            if (fromServer && serverDown) throw IOException("offline")
            if (!fromServer && cacheEmpty) throw IOException("no copy")
        }

        override suspend fun readMemberships(
            uid: String,
            fromServer: Boolean,
        ): List<PremFinMembershipRef> {
            check(fromServer)
            if (unreadableLine) throw PremFinUnreadableException()
            return memberships
        }

        override suspend fun readMiff(
            miffId: String,
            fromServer: Boolean,
        ): PremFinMiffDoc? {
            check(fromServer)
            if (miffId in denied) {
                throw com.google.firebase.firestore.FirebaseFirestoreException(
                    "denied",
                    com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED,
                )
            }
            return miffs[miffId]
        }

        override suspend fun readPlaces(
            miffId: String,
            fromServer: Boolean,
        ): List<PremFinPlaceData> {
            check(fromServer)
            return if (!fromServer && cachePlacesEmpty) emptyList() else places[miffId].orEmpty()
        }

        override suspend fun countMembers(
            miffId: String,
            fromServer: Boolean,
        ): Int {
            check(fromServer)
            return members[miffId] ?: error("unknown")
        }
    }

    private class MemoryDismissals : PremFinDismissalStore {
        var value: PremFinDismissal? = null

        override fun read() = value

        override fun write(dismissal: PremFinDismissal) {
            value = dismissal
        }

        override fun clear() {
            value = null
        }
    }

    private val subscription = FakeSubscription()
    private val firestore = FakePremFin()
    private val dismissals = MemoryDismissals()

    private fun controller(clock: () -> Long = { now }) = build(enabled = true, clock = clock)

    private fun build(
        enabled: Boolean,
        clock: () -> Long = { now },
    ) = PremFinController(
        subscriptions = SubscriptionRepository(subscription, currentUid = { uid }, nowMillis = clock),
        store = firestore,
        dismissals = dismissals,
        currentUid = { uid },
        nowMillis = clock,
        serverTimeoutMillis = 5_000L,
        cacheTimeoutMillis = 5_000L,
        enabled = enabled,
    )

    private fun cancelledIn(days: Long) =
        EntitlementDocument(
            active = true,
            expiresAtMillis = now + days * day,
            source = "google_play",
            state = "canceled",
            willRenew = false,
        )

    /** Two Miffs created (the second one with 4 other members), 4 places of trust in the first. */
    private fun twoCreatedMiffs() {
        firestore.memberships += PremFinMembershipRef("mA", 1000)
        firestore.memberships += PremFinMembershipRef("mB", 2000)
        firestore.miffs["mA"] = PremFinMiffDoc("Famille", "u1")
        firestore.miffs["mB"] = PremFinMiffDoc("Copains", "u1")
        firestore.places["mA"] = (1..4).map { PremFinPlaceData("p$it", "Lieu $it", true, it * 10L) }
        firestore.places["mB"] = listOf(PremFinPlaceData("p1", "Bar", true, 10))
        firestore.members["mB"] = 5
    }

    @Test
    fun anAccountThatNeverHadMiffPlus_costsOneReadAndNothingElse() =
        runTest {
            val controller = controller()
            controller.refresh(opening = true)
            assertEquals(PremFinLoad.Nothing, controller.state.value.load)
            assertFalse(controller.state.value.bannerVisible)
            assertEquals(1, subscription.reads)
            assertEquals(0, firestore.reads)
        }

    @Test
    fun aSubscriptionThatRenews_readsNoList() =
        runTest {
            subscription.document =
                EntitlementDocument(true, now + 100 * day, "google_play", state = "active", willRenew = true)
            val controller = controller()
            controller.refresh(opening = true)
            assertEquals(PremFinLoad.Nothing, controller.state.value.load)
            assertEquals(0, firestore.reads)
        }

    @Test
    fun cancelledWithAnExcess_showsTheBanner_andTheListIsExact() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            val state = controller.state.value
            val info = (state.load as PremFinLoad.Ready).info
            assertTrue(state.bannerVisible)
            assertFalse(state.reading)
            assertEquals(PremFinVariant.DATE, info.phase.variant)
            assertEquals("Famille", info.kept?.name)
            assertEquals(listOf("Lieu 1", "Lieu 2", "Lieu 3"), info.kept?.placeNames)
            assertEquals(listOf("Lieu 4"), info.affectedPlaces.map { it.name })
            val deleted = info.affectedMiffs.single()
            assertEquals("Copains", deleted.name)
            assertEquals(4, deleted.otherMembers)
            assertEquals(1, deleted.placeCount)
            assertFalse(info.fromCache)
        }

    @Test
    fun cancelledWithNoExcess_showsNoBanner() =
        runTest {
            subscription.document = cancelledIn(20)
            firestore.memberships += PremFinMembershipRef("mA", 1000)
            firestore.miffs["mA"] = PremFinMiffDoc("Famille", "u1")
            firestore.places["mA"] = listOf(PremFinPlaceData("p1", "Maison", true, 10))
            val controller = controller()
            controller.refresh(opening = true)
            assertTrue(controller.state.value.load is PremFinLoad.Ready)
            assertFalse(controller.state.value.bannerVisible)
        }

    @Test
    fun aGracePeriod_showsNoBanner_andReadsNoList() =
        runTest {
            subscription.document = EntitlementDocument(true, now + 3 * day, "google_play", state = "grace")
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            assertFalse(controller.state.value.bannerVisible)
            assertEquals(0, firestore.reads)
        }

    @Test
    fun theStateUnknown_showsNoBanner_neverAGuess() =
        runTest {
            subscription.serverDown = true
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            assertEquals(PremFinLoad.Unreadable, controller.state.value.load)
            assertFalse(controller.state.value.bannerVisible)
        }

    @Test
    fun theListUnknown_showsNoBanner() =
        runTest {
            subscription.document = cancelledIn(10)
            twoCreatedMiffs()
            firestore.serverDown = true
            firestore.cacheEmpty = true
            val controller = controller()
            controller.refresh(opening = true)
            assertEquals(PremFinLoad.Unreadable, controller.state.value.load)
            assertFalse(controller.state.value.bannerVisible)
        }

    @Test
    fun offlineWithACopy_showsTheLastKnownInformation() =
        runTest {
            subscription.serverDown = true
            subscription.cached = cancelledIn(10)
            twoCreatedMiffs()
            firestore.serverDown = true
            val controller = controller()
            controller.refresh(opening = true)
            val state = controller.state.value
            val info = (state.load as PremFinLoad.Ready).info
            assertTrue(info.fromCache)
            assertTrue(state.bannerVisible)
            assertEquals("Famille", info.kept?.name)
        }

    @Test
    fun aMiffTheServerRefuses_isLeftOut_notAnError() =
        runTest {
            subscription.document = cancelledIn(10)
            twoCreatedMiffs()
            firestore.denied += "mB"
            val controller = controller()
            controller.refresh(opening = true)
            val info = (controller.state.value.load as PremFinLoad.Ready).info
            assertTrue(info.affectedMiffs.isEmpty())
        }

    @Test
    fun theCross_isRemembered_andTheBannerGoes() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            controller.dismissBanner()
            assertFalse(controller.state.value.bannerVisible)
            assertEquals(now, dismissals.value?.atMillis)
            assertEquals(PremFinVariant.DATE, dismissals.value?.variant)
        }

    @Test
    fun aClosedBanner_staysClosedAtTheNextOpening_andComesBackAfter7Days() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            var clock = now
            val controller = controller { clock }
            controller.refresh(opening = true)
            controller.dismissBanner()
            clock = now + 2 * day
            controller.refresh(opening = true)
            assertFalse(controller.state.value.bannerVisible)
            clock = now + 7 * day
            controller.refresh(opening = true)
            assertTrue(controller.state.value.bannerVisible)
        }

    @Test
    fun aClosedBanner_doesNotComeBackWhileTheAppIsInUse() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            var clock = now
            val controller = controller { clock }
            controller.refresh(opening = true)
            controller.dismissBanner()
            // The screen came back to the front 8 days later (not an opening): the banner is not asked again.
            clock = now + 8 * day
            controller.refresh(opening = false)
            assertFalse(controller.state.value.bannerVisible)
        }

    @Test
    fun aClosedBanner_comesBackEarlier_whenTheListChanges() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            controller.dismissBanner()
            firestore.places["mA"] = (1..5).map { PremFinPlaceData("p$it", "Lieu $it", true, it * 10L) }
            controller.refresh(opening = true)
            assertTrue(controller.state.value.bannerVisible)
        }

    @Test
    fun miffPlusTakenUpAgain_removesTheBanner() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            assertTrue(controller.state.value.bannerVisible)
            subscription.document =
                EntitlementDocument(true, now + 300 * day, "google_play", state = "active", willRenew = true)
            controller.refresh(opening = false)
            assertEquals(PremFinLoad.Nothing, controller.state.value.load)
            assertFalse(controller.state.value.bannerVisible)
        }

    @Test
    fun aFailedReadingAfterTheListIsKnown_keepsTheList() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            subscription.serverDown = true
            subscription.cached = null
            controller.refresh(opening = false)
            assertTrue(controller.state.value.load is PremFinLoad.Ready)
            assertTrue(controller.state.value.bannerVisible)
        }

    @Test
    fun signOut_forgetsEverything() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val controller = controller()
            controller.refresh(opening = true)
            controller.dismissBanner()
            controller.onSessionEnded()
            assertEquals(PremFinLoad.NotLoaded, controller.state.value.load)
            assertFalse(controller.state.value.bannerVisible)
            assertNull(dismissals.value)
        }

    @Test
    fun signedOut_readsNothing() =
        runTest {
            uid = null
            val controller = controller()
            controller.refresh(opening = true)
            assertEquals(0, subscription.reads)
            assertEquals(PremFinLoad.NotLoaded, controller.state.value.load)
        }

    @Test
    fun theListIsReadAgainOnlyAtAnOpening() {
        var clock = now
        val controller = controller { clock }
        assertTrue(controller.isDueForOpening(PremFinDefaults.RELOAD_AFTER_MILLIS))
        runTest { controller.refresh(opening = true) }
        assertFalse(controller.isDueForOpening(PremFinDefaults.RELOAD_AFTER_MILLIS))
        clock = now + PremFinDefaults.RELOAD_AFTER_MILLIS
        assertTrue(controller.isDueForOpening(PremFinDefaults.RELOAD_AFTER_MILLIS))
    }

    // ---- the switch (BuildConfig.PREM_FIN) ----------------------------------------------------------------------------------------------

    @Test
    fun switchedOff_nothingIsRead_noBanner_noScreenState() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val off = build(enabled = false)
            off.refresh(opening = true)
            off.refresh(opening = false)
            assertEquals(0, subscription.reads)
            assertEquals(0, firestore.reads)
            assertEquals(PremFinLoad.NotLoaded, off.state.value.load)
            assertFalse(off.state.value.bannerVisible)
            assertFalse(off.state.value.reading)
            assertFalse(off.isDueForOpening(PremFinDefaults.RELOAD_AFTER_MILLIS))
        }

    @Test
    fun switchedOn_theSameAccountIsRead_andTheBannerShows() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            val on = build(enabled = true)
            on.refresh(opening = true)
            assertTrue(subscription.reads > 0)
            assertTrue(firestore.reads > 0)
            assertTrue(on.state.value.bannerVisible)
        }

    // ---- a line that cannot be read, a copy that holds too little ----------------------------------------------------------------------

    @Test
    fun aLineWithoutDateOfJoining_makesTheListUnreadable_neverAGuess() =
        runTest {
            subscription.document = cancelledIn(20)
            twoCreatedMiffs()
            firestore.unreadableLine = true
            val controller = controller()
            controller.refresh(opening = true)
            assertEquals(PremFinLoad.Unreadable, controller.state.value.load)
            assertFalse(controller.state.value.bannerVisible)
        }

    @Test
    fun offline_theKeptMiffWithNoPlaceInTheCopy_isUnavailable_notAListWithoutItsPlaces() =
        runTest {
            subscription.serverDown = true
            subscription.cached = cancelledIn(10)
            twoCreatedMiffs()
            firestore.serverDown = true
            firestore.cachePlacesEmpty = true
            val controller = controller()
            controller.refresh(opening = true)
            assertEquals(PremFinLoad.Unreadable, controller.state.value.load)
            assertFalse(controller.state.value.bannerVisible)
        }

    @Test
    fun offline_aKeptMiffThatIsJoined_needsNoPlaces_andTheCountOfAMiffThatGoesIsNotShownWithoutThem() =
        runTest {
            subscription.serverDown = true
            subscription.cached = cancelledIn(10)
            firestore.serverDown = true
            firestore.cachePlacesEmpty = true
            firestore.memberships += PremFinMembershipRef("mJ", 500)
            firestore.memberships += PremFinMembershipRef("mB", 2000)
            firestore.miffs["mJ"] = PremFinMiffDoc("Rejointe", "u2")
            firestore.miffs["mB"] = PremFinMiffDoc("Copains", "u1")
            firestore.members["mB"] = 3
            val controller = controller()
            controller.refresh(opening = true)
            val info = (controller.state.value.load as PremFinLoad.Ready).info
            assertTrue(info.fromCache)
            val gone = info.affectedMiffs.single()
            assertNull(gone.placeCount)
            assertEquals(2, gone.otherMembers)
        }

    @Test
    fun theReadingIsReadOnly_theStoreOffersNoWrite() {
        // Nothing in the store interface writes or deletes: the deletion is the server's (ticket prem-fin-v2.md, section 5).
        val names = PremFinStore::class.java.methods.map { it.name }
        assertTrue(names.all { it.startsWith("read") || it.startsWith("count") })
    }
}
