package com.tomessa.miff.ui.timeshare

import com.tomessa.miff.domain.place.PlaceCategory
import com.tomessa.miff.domain.timeshare.SliceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The lines of the legend, Révision 6 (decision of the PM, 2026-12-03; ticket docs/tickets/profil-repartition-temps.md section 5.2 point 3): the trusted places really visited (3
 * at most, the 2 longest when the line "Zone de danger" is there), the danger line from 1 %, "Hors-zone" whenever it has time, never a line "{n} autres lieux" or a line without time.
 * Same rule as iOS. The cases T24 to T39 of the ticket, from the figures up, are in [LegendRevision6CasesTest].
 */
class LegendLinesTest {
    private fun place(
        name: String,
        percent: Int,
        rank: Int,
    ) = LegendItem(SliceKind.PLACE, name, PlaceCategory.HOME, 0, percent, false, rank, emptyList(), percent / 100f)

    /** A place visited for less than 1 % of the time: it rounds to 0 ("< 1 %") but it WAS visited. */
    private fun tinyPlace(
        name: String,
        rank: Int,
    ) = LegendItem(SliceKind.PLACE, name, PlaceCategory.HOME, 0, 0, true, rank, emptyList(), 0.004f)

    private fun danger(
        percent: Int,
        share: Float = percent / 100f,
    ) = LegendItem(
        SliceKind.DANGER,
        null,
        null,
        1,
        percent,
        percent == 0,
        0,
        listOf(DetailItem("Le parc", null, percent, percent == 0)),
        share,
    )

    private fun elsewhere(
        percent: Int,
        share: Float = percent / 100f,
    ) = LegendItem(SliceKind.ELSEWHERE, null, null, 0, percent, false, 0, emptyList(), share)

    private fun others(
        count: Int,
        percent: Int,
    ) = LegendItem(SliceKind.OTHER_PLACES, null, null, count, percent, false, 0, emptyList(), percent / 100f)

    private fun names(lines: List<LegendItem>) =
        lines.map {
            when (it.kind) {
                SliceKind.PLACE -> it.name
                SliceKind.DANGER -> "danger"
                SliceKind.ELSEWHERE -> "hors"
                SliceKind.OTHER_PLACES -> "autres"
            }
        }

    private fun legend(vararg items: LegendItem) = names(LegendLines.select(items.toList()))

    @Test
    fun withFewShares_everythingThatHasTimeIsThere_inTheOrderOfTheRing() {
        assertEquals(listOf("A", "danger", "hors"), legend(place("A", 50, 0), danger(10), elsewhere(40)))
        assertEquals(listOf("A"), legend(place("A", 100, 0)))
        assertEquals(listOf("A", "danger"), legend(place("A", 90, 0), danger(10)))
        assertEquals(listOf("A", "B", "hors"), legend(place("A", 55, 0), place("B", 25, 1), elsewhere(20)))
    }

    @Test
    fun threePlacesAtMost_theLongestOnes_andHorsZoneIsNeverPushedOut() {
        val ring = arrayOf(place("A", 40, 0), place("B", 25, 1), place("C", 15, 2), place("D", 5, 3), elsewhere(15))
        assertEquals(listOf("A", "B", "C", "hors"), legend(*ring))
        // Even "Hors-zone" smaller than the places left out is kept.
        assertEquals(
            listOf("A", "B", "C", "hors"),
            legend(
                place("A", 30, 0),
                place("B", 25, 1),
                place("C", 20, 2),
                place("D", 15, 3),
                place("E", 9, 4),
                elsewhere(1),
            ),
        )
    }

    @Test
    fun withTheDangerLine_twoPlacesAtMost_andHorsZoneStaysToo() {
        assertEquals(
            listOf("A", "B", "danger", "hors"),
            legend(place("A", 35, 0), place("B", 25, 1), place("C", 15, 2), danger(10), elsewhere(15)),
        )
        // Only two places visited: no one is left out.
        assertEquals(
            listOf("A", "B", "danger", "hors"),
            legend(place("A", 40, 0), place("B", 30, 1), danger(10), elsewhere(20)),
        )
    }

    @Test
    fun theDangerLineNeedsOnePercentRounded_underIt_noLine_andThreePlacesAgain() {
        val ring = arrayOf(place("A", 40, 0), place("B", 30, 1), place("C", 20, 2))
        // 0.4 %: rounds to 0 ("< 1 %"): no line, three places.
        assertEquals(
            listOf("A", "B", "C", "hors"),
            legend(*ring, danger(0, share = 0.004f), elsewhere(10)),
        )
        // 1 % rounded: the line, two places.
        assertEquals(listOf("A", "B", "danger", "hors"), legend(*ring, danger(1), elsewhere(9)))
    }

    @Test
    fun aShareWithoutTime_neverHasALine() {
        assertEquals(
            listOf("A", "B"),
            legend(place("A", 60, 0), place("B", 40, 1), danger(0, share = 0f), elsewhere(0, share = 0f)),
        )
        assertEquals(listOf("A", "hors"), legend(place("A", 35, 0), idle("C", 1), elsewhere(65)))
    }

    /** A place that exists but where nobody went: no time at all. */
    private fun idle(
        name: String,
        rank: Int,
    ) = LegendItem(SliceKind.PLACE, name, PlaceCategory.HOME, 0, 0, false, rank, emptyList(), 0f)

    @Test
    fun aPlaceVisitedUnderOnePercent_counts_asVisited_andHasItsLineIfItIsAmongTheLongest() {
        assertEquals(listOf("A", "A2"), legend(place("A", 100, 0), tinyPlace("A2", 1)))
        // With three places already longer than it, it is left out like any other.
        assertEquals(
            listOf("A", "B", "C", "hors"),
            legend(place("A", 50, 0), place("B", 30, 1), place("C", 19, 2), tinyPlace("D", 3), elsewhere(1)),
        )
    }

    /** A place with an exact time in milliseconds: its Float share is the SAME as the others (a Float cannot tell a few ms apart), only the milliseconds decide. */
    private fun timed(
        name: String,
        rank: Int,
        millis: Long,
    ) = LegendItem(SliceKind.PLACE, name, PlaceCategory.HOME, 0, 25, false, rank, emptyList(), 0.25f, millis)

    @Test
    fun aFewMillisecondsApart_theExactTimeDecides_notTheFloatShare() {
        // The four shares are the same Float; D is 4 ms longer than A, so it ranks first although it is last in the ring: the three longest are D, B (+2), C (+1).
        val ring =
            arrayOf(
                timed("A", 0, 100_000_000),
                timed("B", 1, 100_000_002),
                timed("C", 2, 100_000_001),
                timed("D", 3, 100_000_004),
            )
        assertEquals(listOf("B", "C", "D"), legend(*ring))
        // Exactly equal milliseconds: the earlier in the ring wins.
        assertEquals(
            listOf("A", "B", "C"),
            legend(
                timed("A", 0, 100_000_000),
                timed("B", 1, 100_000_000),
                timed("C", 2, 100_000_000),
                timed("D", 3, 100_000_000),
            ),
        )
    }

    @Test
    fun equalTimes_theEarlierInTheRingWins() {
        assertEquals(
            listOf("A", "B", "C"),
            legend(place("A", 25, 0), place("B", 25, 1), place("C", 25, 2), place("D", 25, 3)),
        )
        // The second rank: B, C and D are equal, only one of them has room beside A when the danger line is there.
        assertEquals(
            listOf("A", "B", "danger", "hors"),
            legend(place("A", 30, 0), place("B", 20, 1), place("C", 20, 2), danger(10), elsewhere(20)),
        )
    }

    @Test
    fun theLineOtherPlaces_isNeverInTheLegend_theRingKeepsIt() {
        val ring =
            listOf(
                place("A", 30, 0),
                place("B", 20, 1),
                place("C", 15, 2),
                place("D", 10, 3),
                place("E", 8, 4),
                others(2, 7),
                elsewhere(10),
            )
        assertEquals(listOf("A", "B", "C", "hors"), names(LegendLines.select(ring)))
        // The ring itself is untouched by the choice.
        assertEquals(7, ring.size)
    }

    @Test
    fun theDangerZoneAlone_orWithHorsZone() {
        assertEquals(listOf("danger"), legend(danger(100)))
        assertEquals(listOf("danger", "hors"), legend(danger(20), elsewhere(80)))
        assertEquals(listOf("hors"), legend(elsewhere(100)))
    }

    @Test
    fun theSummaryBand_isHiddenAtZeroPercent_shownFromOne() {
        assertFalse(LegendLines.showsSummary(0))
        assertTrue(LegendLines.showsSummary(1))
        assertTrue(LegendLines.showsSummary(100))
    }
}
