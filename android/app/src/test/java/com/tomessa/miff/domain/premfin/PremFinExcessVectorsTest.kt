package com.tomessa.miff.domain.premfin

import com.tomessa.miff.domain.place.PlaceLimits
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant

/**
 * The shared test cases of the rule "what goes when Miff+ ends" (ticket docs/tickets/prem-fin-v2.md, criteria FB1 and FA1): the SAME file `docs/contracts/prem-fin-excedent-cas.json` (published
 * by the backend, format in `docs/contracts/prem-fin-excedent-cas.md`) is read by the tests of the server and of iOS, so that the three implementations are proved identical, LISTS AND ORDER
 * included. Tests run in `android/app`: the file is two folders above.
 */
class PremFinExcessVectorsTest {
    private val file = File("../../docs/contracts/prem-fin-excedent-cas.json")
    private val uid = "me"
    private val cases: JsonArray by lazy {
        Json
            .parseToJsonElement(
                file.readText(),
            ).jsonObject
            .getValue("cases")
            .jsonArray
    }

    private fun String.millis() = Instant.parse(this).toEpochMilli()

    private fun JsonElement.memberships() =
        jsonObject.getValue("memberships").jsonArray.map {
            val m = it.jsonObject
            PremFinMembership(
                miffId = m.getValue("miffId").jsonPrimitive.content,
                // `created`: the person created the Miff (its owner is the person); else somebody else did.
                creatorUid = if (m.getValue("created").jsonPrimitive.boolean) uid else "somebody-else",
                joinedAtMillis =
                    m
                        .getValue("joinedAt")
                        .jsonPrimitive.content
                        .millis(),
            )
        }

    private fun JsonElement.places() =
        jsonObject.getValue("places").jsonObject.mapValues { (_, list) ->
            list.jsonArray.map {
                val p = it.jsonObject
                PremFinPlace(
                    id = p.getValue("id").jsonPrimitive.content,
                    // Anything but `trusted` (a danger zone, an unknown type) is never kept.
                    trusted = p.getValue("type").jsonPrimitive.content == "trusted",
                    // A place with no date (absent or null) is the NEWEST: it is never kept before a dated place (rule 3 of the shared file).
                    createdAtMillis = p["createdAt"]?.jsonPrimitive?.contentOrNull?.millis() ?: Long.MAX_VALUE,
                )
            }
        }

    private fun JsonObject.ids(key: String) = getValue(key).jsonArray.map { it.jsonPrimitive.content }

    @Test
    fun theFileExistsAndHasAtLeastTwelveCases() {
        assertTrue("the shared file is not found from ${File(".").absolutePath}", file.exists())
        assertTrue("at least 12 cases are required (criterion FB1), found ${cases.size}", cases.size >= 12)
        // Every case of the file is run (26 at the time of writing: C01 to C26); the file only grows.
        assertTrue("the file lost cases: ${cases.size}", cases.size >= 26)
        val ids =
            cases.map {
                it.jsonObject
                    .getValue("id")
                    .jsonPrimitive.content
            }
        assertEquals("an id is used twice", ids.size, ids.toSet().size)
    }

    @Test
    fun theFreePlanOfTheFileIsTheOneOfTheRules() {
        assertEquals(1, PlaceLimits.FREE_MIFFS)
        assertEquals(3, PlaceLimits.FREE_PLACES)
    }

    @Test
    fun everyCaseGivesTheExpectedLists_inTheExpectedOrder_whateverTheOrderOfTheInput() {
        cases.forEach { case ->
            val id =
                case.jsonObject
                    .getValue("id")
                    .jsonPrimitive.content
            val expected = case.jsonObject.getValue("expected").jsonObject
            val memberships = case.memberships()
            val places = case.places()
            // The input as written, reversed, and with the places of every Miff reversed: the result is the same.
            val inputs =
                listOf(
                    memberships to places,
                    memberships.reversed() to places,
                    memberships to places.mapValues { it.value.reversed() },
                )
            inputs.forEach { (m, p) ->
                val result = computeExcess(uid, m, p)
                assertEquals(
                    "$id: kept Miff",
                    expected.getValue("keepMiffId").jsonPrimitive.contentOrNull,
                    result.keptMiffId,
                )
                assertEquals("$id: places kept", expected.ids("keepPlaceIds"), result.keptPlaceIds)
                assertEquals(
                    "$id: Miffs deleted",
                    expected.ids("deleteCreatedMiffIds"),
                    result.removedMiffs
                        .filter {
                            it.deletedForAll
                        }.map { it.miffId },
                )
                assertEquals(
                    "$id: Miffs left",
                    expected.ids("leaveJoinedMiffIds"),
                    result.removedMiffs
                        .filter {
                            !it.deletedForAll
                        }.map { it.miffId },
                )
                assertEquals("$id: places deleted", expected.ids("deletePlaceIds"), result.removedPlaceIds)
            }
        }
    }

    @Test
    fun theNoExcessCases_areEmpty_andTheOthersAreNot() {
        cases.forEach { case ->
            val expected = case.jsonObject.getValue("expected").jsonObject
            val none =
                expected.ids("deleteCreatedMiffIds").isEmpty() && expected.ids("leaveJoinedMiffIds").isEmpty() &&
                    expected.ids("deletePlaceIds").isEmpty()
            val result = computeExcess(uid, case.memberships(), case.places())
            assertEquals(
                case.jsonObject
                    .getValue("id")
                    .jsonPrimitive.content,
                none,
                result.isEmpty,
            )
        }
    }
}
