package com.tomessa.miff.domain.premfin

import com.tomessa.miff.domain.subscription.SubscriptionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the screen "Ce qui sera supprimé" lists, built from one reading (ticket docs/tickets/prem-fin-v2.md, section 6.2; criterion FA5). */
class PremFinInfoTest {
    private val phase = PremFinPhase.Ending(2_000_000_000_000L, SubscriptionSource.GOOGLE_PLAY)

    private fun place(
        id: String,
        name: String,
        at: Long,
        trusted: Boolean = true,
    ) = PremFinPlaceData(id, name, trusted, at)

    private fun miff(
        id: String,
        name: String,
        creator: String,
        joined: Long,
        places: List<PremFinPlaceData>? = null,
        others: Int? = null,
    ) = PremFinMiffData(PremFinMembership(id, creator, joined), name, places, others)

    /** The example of the ticket: A (created, 4 places of trust and a danger zone), B (joined), C (created, 2 places, 5 other members). */
    private val example =
        listOf(
            miff(
                "mA",
                "Famille Martin",
                "u1",
                1000,
                places =
                    listOf(
                        place("p1", "Maison", 10),
                        place("p2", "École", 20),
                        place("p3", "Travail", 30),
                        place("p4", "Salle de sport", 40),
                        place("z1", "Pont de la gare", 50, trusted = false),
                    ),
            ),
            miff("mB", "Colocs Lyon", "u2", 3000),
            miff(
                "mC",
                "Les copains",
                "u1",
                5000,
                places = listOf(place("p1", "Bar", 10), place("p2", "Parc", 20)),
                others = 5,
            ),
        )

    @Test
    fun theListNamesExactlyWhatTheRuleDesignates() {
        val info = buildPremFinInfo("u1", phase, example, fromCache = false)
        assertEquals("Famille Martin", info.kept?.name)
        assertTrue(info.kept!!.createdByMe)
        assertEquals(listOf("Maison", "École", "Travail"), info.kept!!.placeNames)
        // The order of the server's deletion: the most recent first.
        assertEquals(listOf("Les copains", "Colocs Lyon"), info.affectedMiffs.map { it.name })
        assertEquals(listOf("Pont de la gare", "Salle de sport"), info.affectedPlaces.map { it.name })
        assertEquals(listOf(true, false), info.affectedPlaces.map { it.danger })
        assertFalse(info.excess.isEmpty)
    }

    @Test
    fun aCreatedMiff_saysItsTrustedPlacesAndTheOtherMembers() {
        val created =
            buildPremFinInfo("u1", phase, example, fromCache = false).affectedMiffs.first {
                it.name ==
                    "Les copains"
            }
        assertTrue(created.createdByMe)
        assertEquals(2, created.placeCount)
        assertEquals(5, created.otherMembers)
    }

    @Test
    fun aJoinedMiff_showsNoNumberOfPlaces_theyAreSomebodyElses() {
        val joined =
            buildPremFinInfo("u1", phase, example, fromCache = false).affectedMiffs.first {
                it.name ==
                    "Colocs Lyon"
            }
        assertFalse(joined.createdByMe)
        assertNull(joined.placeCount)
        assertNull(joined.otherMembers)
    }

    @Test
    fun theDangerZonesOfACreatedMiffThatGoesAreNotCountedAsTrustedPlaces() {
        val miffs =
            listOf(
                miff("mA", "A", "u1", 1000),
                miff(
                    "mB",
                    "B",
                    "u1",
                    2000,
                    places = listOf(place("p1", "Un", 1), place("z1", "Zone", 2, trusted = false)),
                    others = 0,
                ),
            )
        val b = buildPremFinInfo("u1", phase, miffs, fromCache = false).affectedMiffs.single()
        assertEquals(1, b.placeCount)
        assertEquals(0, b.otherMembers)
    }

    @Test
    fun whenTheKeptMiffIsJoined_noPlaceIsListed() {
        val miffs =
            listOf(
                miff("mJ", "Rejointe", "u2", 100),
                miff("mA", "Créée", "u1", 1000, places = listOf(place("p1", "Maison", 1)), others = 2),
            )
        val info = buildPremFinInfo("u1", phase, miffs, fromCache = false)
        assertFalse(info.kept!!.createdByMe)
        assertTrue(info.kept!!.placeNames.isEmpty())
        assertTrue(info.affectedPlaces.isEmpty())
        assertEquals(listOf("Créée"), info.affectedMiffs.map { it.name })
    }

    @Test
    fun nothingToDelete_isAnEmptyList() {
        val info =
            buildPremFinInfo(
                "u1",
                phase,
                listOf(miff("mA", "A", "u1", 1, places = listOf(place("p1", "Maison", 1)))),
                fromCache = true,
            )
        assertTrue(info.excess.isEmpty)
        assertTrue(info.affectedMiffs.isEmpty())
        assertTrue(info.fromCache)
    }

    @Test
    fun noName_isEverShownByToString() {
        val info = buildPremFinInfo("u1", phase, example, fromCache = false)
        val texts =
            listOf(
                info,
                info.kept,
                info.affectedMiffs.first(),
                info.affectedPlaces.first(),
                example.first(),
                example.first().places!!.first(),
            ).map {
                it.toString()
            }
        texts.forEach { text ->
            assertFalse(text, "Famille" in text || "Maison" in text || "Pont" in text || "Colocs" in text)
        }
    }
}
