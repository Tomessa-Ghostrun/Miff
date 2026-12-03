package com.tomessa.miff.ui.timeshare

import com.tomessa.miff.domain.place.Place
import com.tomessa.miff.domain.place.PlaceType
import com.tomessa.miff.domain.timeshare.LoggedPresence
import com.tomessa.miff.domain.timeshare.PlaceRef
import com.tomessa.miff.domain.timeshare.SliceKind
import com.tomessa.miff.domain.timeshare.TimeShare
import com.tomessa.miff.domain.timeshare.TimeShareResult
import com.tomessa.miff.domain.timeshare.TimeShareRules
import com.tomessa.miff.domain.tracking.PresenceValue
import com.tomessa.miff.testsupport.testPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The cases of the Révision 6 of docs/tickets/profil-repartition-temps.md (section 6.3): T24 to T39, plus the legend and the band of T10, T14, T15 and T19 as the Révision 6
 * changes them. They go from the HOURS spent (the journal facts) through the real calculation ([TimeShare.compute]) and the real build of the chart ([buildChart]) to the lines of
 * the legend ([LegendLines.select]) and the band ([LegendLines.showsSummary]): the same path as the card.
 *
 * FOR THE iOS AGENT (TIME-6): mirror these cases one for one. Common hypotheses of the ticket: window 7 days, history of 3 days or more, places named "A", "B", "C"... whose
 * identifiers follow the alphabetical order (an equal time: the smaller identifier comes first in the ring), the "measured" time is the sum of the hours listed (the rest of the window
 * is not measured). Each case lists the stays (state, hours); the expected ring, legend, centre and band are written the way the ticket writes them.
 *
 * Notation of the expectations: "A 40" = the place A at 40 %, "A <1" = visited for under 1 % ("< 1 %"), "danger" = the line "Zone de danger", "hors" = "Hors-zone".
 */
class LegendRevision6CasesTest {
    private val now = 1_800_000_000_000L
    private val windowStart = now - 7 * TimeShareRules.DAY_MILLIS
    private val hourMillis = TimeShareRules.HOUR_MILLIS

    private val trustedIds = listOf("a", "b", "c", "d", "e", "f", "g")

    /** Seven trusted places A to G, and two danger places R and S: they all exist in the Miff, whether they were visited or not (T26, T27 have places without time). */
    private val places: List<Place> =
        trustedIds.map { testPlace(it, it.uppercase()) } +
            listOf(
                testPlace("r", "R", type = PlaceType.RISK, category = null),
                testPlace("s", "S", type = PlaceType.RISK, category = null),
            )

    private class Outcome(
        val ring: List<String>,
        val legend: List<String>,
        val center: Int,
        val summary: Boolean,
        val ringSum: Int,
    )

    /** One stay of the case: the place "a".."g" (trusted), "r" or "s" (danger), "out" (Hors-zone) or "?" (unknown: not measured), for a number of hours. */
    private fun stay(
        state: String,
        hours: Double,
    ) = state to Math.round(hours * hourMillis)

    /**
     * The journal facts of the stays, one after the other from the start of the window. A state counts 48 h at most without a new fact (D9): a longer stay is cut every 40 h by an
     * unknown fact of no duration, which changes nothing to the time. The journal ends with an unknown (nothing is measured after the last stay).
     */
    private fun facts(stays: List<Pair<String, Long>>): List<LoggedPresence> {
        val facts = mutableListOf<LoggedPresence>()
        var at = windowStart

        fun add(
            state: String,
            time: Long,
        ) {
            val (presence, place) =
                when (state) {
                    "out" -> PresenceValue.OUT to null
                    "?" -> PresenceValue.UNKNOWN to null
                    "r", "s" -> PresenceValue.IN_RISK to state
                    else -> PresenceValue.IN_TRUSTED to state
                }
            facts += LoggedPresence(time, presence, place)
        }
        stays.forEach { (state, millis) ->
            var left = millis
            while (left > 0) {
                val chunk = minOf(left, 40 * hourMillis)
                add(state, at)
                at += chunk
                left -= chunk
                if (left > 0) add("?", at)
            }
        }
        add("?", at)
        return facts
    }

    private fun label(item: LegendItem): String {
        val name =
            when (item.kind) {
                SliceKind.PLACE -> item.name
                SliceKind.OTHER_PLACES -> "${item.count} autres"
                SliceKind.DANGER -> "danger"
                SliceKind.ELSEWHERE -> "hors"
            }
        return "$name ${if (item.tiny) "<1" else item.percent.toString()}"
    }

    private fun runCase(vararg stays: Pair<String, Double>): Outcome {
        val result =
            TimeShare.compute(
                facts = facts(stays.map { stay(it.first, it.second) }),
                places = places.map { PlaceRef(it.id, it.type) },
                windowDays = 7,
                nowMillis = now,
            )
        assertTrue("expected a chart, got $result", result is TimeShareResult.Ready)
        val chart = buildChart(result as TimeShareResult.Ready, places)
        return Outcome(
            ring = chart.items.map(::label),
            legend = LegendLines.select(chart.items).map(::label),
            center = chart.centerPercent,
            summary = LegendLines.showsSummary(chart.centerPercent),
            ringSum = chart.items.sumOf { it.percent },
        )
    }

    private fun Outcome.assertIs(
        ring: List<String>? = null,
        legend: List<String>,
        center: Int,
        summary: Boolean,
    ) {
        if (ring != null) assertEquals("ring", ring, this.ring)
        assertEquals("the ring adds up to 100", 100, ringSum)
        assertEquals("legend", legend, this.legend)
        assertEquals("centre", center, this.center)
        assertEquals("band shown", summary, this.summary)
    }

    private fun s(
        state: String,
        hours: Double,
    ) = state to hours

    // --- The cases of the Révision 6: T24 to T39 -------------------------------------------------------------------------------------------------------------

    @Test
    fun t24_fourPlacesVisited_theLegendHasTheThreeLongest_theFourthIsOnlyInTheRing() {
        runCase(s("a", 40.0), s("b", 25.0), s("c", 15.0), s("d", 5.0), s("out", 15.0)).assertIs(
            ring = listOf("A 40", "B 25", "C 15", "D 5", "hors 15"),
            legend = listOf("A 40", "B 25", "C 15", "hors 15"),
            center = 85,
            summary = true,
        )
    }

    @Test
    fun t25_threePlacesVisited() {
        runCase(s("a", 50.0), s("b", 30.0), s("c", 10.0), s("out", 10.0)).assertIs(
            legend = listOf("A 50", "B 30", "C 10", "hors 10"),
            center = 90,
            summary = true,
        )
    }

    @Test
    fun t26_twoPlacesVisited_aThirdExistsWithoutTime_noLineForIt() {
        runCase(s("a", 55.0), s("b", 25.0), s("out", 20.0)).assertIs(
            legend = listOf("A 55", "B 25", "hors 20"),
            center = 80,
            summary = true,
        )
    }

    @Test
    fun t27_onePlaceVisited_twoOthersExistWithoutTime() {
        runCase(s("a", 35.0), s("out", 65.0)).assertIs(legend = listOf("A 35", "hors 65"), center = 35, summary = true)
    }

    @Test
    fun t28_noPlaceVisited_horsZoneAlone_noBand_unknownTimeIsNeitherCountedNorShown() {
        runCase(s("out", 60.0), s("?", 30.0)).assertIs(
            ring = listOf("hors 100"),
            legend = listOf("hors 100"),
            center = 0,
            summary = false,
        )
    }

    @Test
    fun t29_aPlaceUnderOnePercent_alone_isVisited_butTheBandIsHidden() {
        runCase(s("a", 0.5), s("out", 99.5)).assertIs(
            ring = listOf("A <1", "hors 100"),
            legend = listOf("A <1", "hors 100"),
            center = 0,
            summary = false,
        )
    }

    @Test
    fun t30_dangerAtOnePercentOrMore_withThreePlaces_theLegendKeepsTwoPlaces() {
        runCase(s("a", 35.0), s("b", 25.0), s("c", 15.0), s("r", 10.0), s("out", 15.0)).assertIs(
            ring = listOf("A 35", "B 25", "C 15", "danger 10", "hors 15"),
            legend = listOf("A 35", "B 25", "danger 10", "hors 15"),
            center = 75,
            summary = true,
        )
    }

    @Test
    fun t31_dangerUnderOnePercent_withThreePlaces_noDangerLine_threePlaces() {
        runCase(s("a", 40.0), s("b", 30.0), s("c", 20.0), s("r", 0.4), s("out", 9.6)).assertIs(
            ring = listOf("A 40", "B 30", "C 20", "danger <1", "hors 10"),
            legend = listOf("A 40", "B 30", "C 20", "hors 10"),
            center = 90,
            summary = true,
        )
    }

    @Test
    fun t32_dangerAlone_noTrustedPlace_withHorsZone_noBand() {
        runCase(s("r", 20.0), s("out", 80.0)).assertIs(
            legend = listOf("danger 20", "hors 80"),
            center = 0,
            summary = false,
        )
    }

    @Test
    fun t33_dangerAlone_nothingElse_noHorsZoneLineAt0_noBand() {
        runCase(s("r", 30.0)).assertIs(
            ring = listOf("danger 100"),
            legend = listOf("danger 100"),
            center = 0,
            summary = false,
        )
    }

    @Test
    fun t34_horsZoneAtZero_noLineForIt() {
        runCase(s("a", 60.0), s("b", 40.0)).assertIs(legend = listOf("A 60", "B 40"), center = 100, summary = true)
    }

    @Test
    fun t35_fourPlacesAtTheSameTime_theLatestInTheRingIsLeftOut() {
        runCase(s("a", 25.0), s("b", 25.0), s("c", 25.0), s("d", 25.0)).assertIs(
            ring = listOf("A 25", "B 25", "C 25", "D 25"),
            legend = listOf("A 25", "B 25", "C 25"),
            center = 100,
            summary = true,
        )
    }

    @Test
    fun t36_equalRoundingRemainders_thePointGoesToTheEarliestInTheRing() {
        runCase(s("a", 10.0), s("b", 10.0), s("c", 10.0)).assertIs(
            legend = listOf("A 34", "B 33", "C 33"),
            center = 100,
            summary = true,
        )
    }

    @Test
    fun t37_tieAtTheSecondRank_noDanger_theLatestInTheRingIsLeftOut() {
        runCase(s("a", 30.0), s("b", 20.0), s("c", 20.0), s("d", 20.0), s("out", 10.0)).assertIs(
            legend = listOf("A 30", "B 20", "C 20", "hors 10"),
            center = 90,
            summary = true,
        )
    }

    @Test
    fun t38_tieAtTheSecondRank_withDanger_twoPlacesOnly() {
        runCase(s("a", 30.0), s("b", 20.0), s("c", 20.0), s("r", 10.0), s("out", 20.0)).assertIs(
            ring = listOf("A 30", "B 20", "C 20", "danger 10", "hors 20"),
            legend = listOf("A 30", "B 20", "danger 10", "hors 20"),
            center = 70,
            summary = true,
        )
    }

    @Test
    fun t39_dangerWithOnlyTwoPlacesVisited_nobodyIsLeftOut() {
        runCase(s("a", 40.0), s("b", 30.0), s("r", 10.0), s("out", 20.0)).assertIs(
            legend = listOf("A 40", "B 30", "danger 10", "hors 20"),
            center = 70,
            summary = true,
        )
    }

    // --- T10, T14, T15 and T19 as the Révision 6 changes them (the calculation of the ring did not change) ---------------------------------------------------------

    @Test
    fun t10_sevenPlaces_theRingHasFiveAndTwoOthers_theLegendTheThreeLongestAndNoOthersLine() {
        runCase(
            s("a", 30.0),
            s("b", 26.0),
            s("c", 22.0),
            s("d", 18.0),
            s("e", 14.0),
            s("f", 10.0),
            s("g", 6.0),
            s("out", 30.0),
        ).assertIs(
            ring = listOf("A 19", "B 17", "C 14", "D 12", "E 9", "2 autres 10", "hors 19"),
            legend = listOf("A 19", "B 17", "C 14", "hors 19"),
            center = 81,
            summary = true,
        )
    }

    @Test
    fun t14_neverInAPlace_horsZoneOneHundred_centreZero_noBand() {
        runCase(s("out", 100.0)).assertIs(
            ring = listOf("hors 100"),
            legend = listOf("hors 100"),
            center = 0,
            summary = false,
        )
    }

    @Test
    fun t15_aSinglePlace_thirtyPercent_twoLines_andTheBand() {
        runCase(s("a", 30.0), s("out", 70.0)).assertIs(
            ring = listOf("A 30", "hors 70"),
            legend = listOf("A 30", "hors 70"),
            center = 30,
            summary = true,
        )
    }

    @Test
    fun t19_twoDangerPlaces_oneLineOfTwelve_threeLines() {
        // 5 % and 7 % (the real hours are chosen so that Maison is 50 %, Hors-zone 38 %).
        val outcome = runCase(s("a", 50.0), s("r", 5.0), s("s", 7.0), s("out", 38.0))
        outcome.assertIs(
            ring = listOf("A 50", "danger 12", "hors 38"),
            legend = listOf("A 50", "danger 12", "hors 38"),
            center = 50,
            summary = true,
        )
    }
}
