package com.tomessa.miff.domain.premfin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cases of the rule that the shared file does not hold (the shared cases are in [PremFinExcessVectorsTest]). */
class PremFinExcessTest {
    private fun membership(
        id: String,
        creator: String,
        at: Long,
    ) = PremFinMembership(id, creator, at)

    @Test
    fun aMiffListedTwice_isOneMiff_withItsEarliestDate() {
        val result =
            computeExcess(
                "u1",
                listOf(membership("mA", "u1", 1500), membership("mB", "u1", 1200), membership("mA", "u1", 1000)),
                emptyMap(),
            )
        assertEquals("mA", result.keptMiffId)
        assertEquals(listOf(RemovedMiff("mB", true)), result.removedMiffs)
    }

    @Test
    fun theResultDoesNotDependOnTheOrderOfTheInput() {
        val memberships =
            listOf(
                membership("mC", "u1", 3),
                membership("mA", "u2", 1),
                membership("mB", "u1", 2),
                membership("mD", "u2", 4),
            )
        val places = mapOf("mA" to listOf(PremFinPlace("p1", true, 1)))
        val expected = computeExcess("u1", memberships, places)
        memberships.permutations().forEach { assertEquals(expected, computeExcess("u1", it, places)) }
    }

    @Test
    fun theRemovedMiffsAreInTheOrderOfTheServer_theMostRecentFirst() {
        val result =
            computeExcess(
                "u1",
                listOf(
                    membership("a", "u1", 1),
                    membership("b", "u2", 2),
                    membership("c", "u1", 3),
                    membership("d", "u2", 4),
                ),
                emptyMap(),
            )
        assertEquals(listOf("d", "c", "b"), result.removedMiffs.map { it.miffId })
        assertEquals(listOf(false, true, false), result.removedMiffs.map { it.deletedForAll })
    }

    @Test
    fun nothingToDelete_isEmpty_andHasAFingerprintForTheKeptMiff() {
        val result =
            computeExcess(
                "u1",
                listOf(membership("mA", "u1", 1)),
                mapOf("mA" to listOf(PremFinPlace("p1", true, 1))),
            )
        assertTrue(result.isEmpty)
        assertFalse(result.signature().isEmpty())
    }

    private fun <T> List<T>.permutations(): List<List<T>> =
        if (size <= 1) {
            listOf(this)
        } else {
            flatMap { head -> (this - head).permutations().map { listOf(head) + it } }
        }
}
