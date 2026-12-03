package com.tomessa.miff.data.premfin

import com.google.firebase.Timestamp
import com.tomessa.miff.domain.premfin.PremFinPlace
import com.tomessa.miff.domain.premfin.computeExcess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Date

/**
 * How the PRODUCTION code reads a line of the memberships and a place from Firestore (ticket docs/tickets/prem-fin-v2.md; rules of `docs/contracts/prem-fin-excedent-cas.md`): the shared cases
 * cover the rule on identifiers and dates, this covers the step before it, on the real functions of the store.
 */
class PremFinStoreMappingTest {
    private val miffId = "A1b2C3d4E5f6G7h8I9j0"
    private val at = Timestamp(Date(1_800_000_000_000L))

    // ---- memberships ------------------------------------------------------------------------------------------------------------------

    @Test
    fun aMembershipLine_isTheFieldMiffId_withItsDateOfJoining() {
        val ref = membershipRefFrom(mapOf("miffId" to miffId, "joinedAt" to at))
        assertEquals(miffId, ref?.miffId)
        assertEquals(1_800_000_000_000L, ref?.joinedAtMillis)
    }

    @Test
    fun aLineWithoutAValidMiffId_isNotAMiff_andIsLeftOut() {
        assertNull(membershipRefFrom(mapOf("miffId" to "free", "joinedAt" to at)))
        assertNull(membershipRefFrom(mapOf("joinedAt" to at)))
        assertNull(membershipRefFrom(null))
    }

    @Test
    fun aLineWithoutAReadableDateOfJoining_makesTheListUnreadable_neverZero() {
        listOf<Map<String, Any?>>(
            mapOf("miffId" to miffId),
            mapOf("miffId" to miffId, "joinedAt" to null),
            mapOf("miffId" to miffId, "joinedAt" to "2026-12-01"),
            mapOf("miffId" to miffId, "joinedAt" to 1_800_000_000_000L),
        ).forEach { fields ->
            try {
                membershipRefFrom(fields)
                fail("a line without a readable date must not be read: $fields")
            } catch (e: PremFinUnreadableException) {
                // expected
            }
        }
    }

    // ---- places -----------------------------------------------------------------------------------------------------------------------

    @Test
    fun aPlaceWithNoCreationDate_isTheNewest_theFirstToGo() {
        val noDate = placeDataFrom("p9", mapOf("name" to "Sans date", "type" to "trusted"))
        assertEquals(Long.MAX_VALUE, noDate?.createdAtMillis)
        val nullDate = placeDataFrom("p9", mapOf("name" to "Date nulle", "type" to "trusted", "createdAt" to null))
        assertEquals(Long.MAX_VALUE, nullDate?.createdAtMillis)
        // Through the rule: three dated places of trust and one undated: the undated one goes, whatever its identifier.
        val places =
            listOf(
                placeDataFrom("a1", mapOf("name" to "A", "type" to "trusted", "createdAt" to at)),
                placeDataFrom("a2", mapOf("name" to "B", "type" to "trusted", "createdAt" to at)),
                placeDataFrom("a3", mapOf("name" to "C", "type" to "trusted", "createdAt" to at)),
                placeDataFrom("a0", mapOf("name" to "D", "type" to "trusted")),
            ).map { PremFinPlace(it!!.id, it.trusted, it.createdAtMillis) }
        val excess =
            computeExcess(
                "me",
                listOf(
                    com.tomessa.miff.domain.premfin
                        .PremFinMembership("m", "me", 1L),
                ),
                mapOf("m" to places),
            )
        assertEquals(listOf("a1", "a2", "a3"), excess.keptPlaceIds)
        assertEquals(listOf("a0"), excess.removedPlaceIds)
    }

    @Test
    fun onlyTheTypeTrusted_isAPlaceOfTrust_aDangerZoneOrAnUnknownTypeIsNeverKept() {
        assertTrue(placeDataFrom("p1", mapOf("name" to "A", "type" to "trusted", "createdAt" to at))!!.trusted)
        assertFalse(placeDataFrom("p2", mapOf("name" to "B", "type" to "risk", "createdAt" to at))!!.trusted)
        assertFalse(placeDataFrom("p3", mapOf("name" to "C", "type" to "something-new", "createdAt" to at))!!.trusted)
        assertFalse(placeDataFrom("p4", mapOf("name" to "D", "createdAt" to at))!!.trusted)
    }

    @Test
    fun theCreationDateIsReadToTheMillisecond() {
        val withNanos = Timestamp(1_800_000_000L, 123_999_999)
        assertEquals(
            1_800_000_000_123L,
            placeDataFrom(
                "p1",
                mapOf(
                    "name" to "A",
                    "type" to "trusted",
                    "createdAt" to withNanos,
                ),
            )?.createdAtMillis,
        )
    }

    @Test
    fun aNameWithNothingVisible_staysEmpty_theScreenSaysSansNom() {
        assertEquals("", placeDataFrom("p1", mapOf("name" to "   ", "type" to "trusted", "createdAt" to at))?.name)
        assertEquals("", placeDataFrom("p1", mapOf("type" to "trusted", "createdAt" to at))?.name)
    }

    @Test
    fun noPlaceDocument_isNoPlace() {
        assertNull(placeDataFrom("p1", null))
    }
}
