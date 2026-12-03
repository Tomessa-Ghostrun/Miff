package com.tomessa.miff.ui.timeshare

import com.tomessa.miff.domain.timeshare.SliceKind

/*
 * Which lines the legend of "Répartition du temps" draws, and whether the band of the summary is shown (Révision 6, decision of the PM, 2026-12-03; ticket
 * docs/tickets/profil-repartition-temps.md sections 4 "Révision 6", 5.2 point 3 and 5.4). PURE: nothing here reads the phone. The same rule and the same cases (T24 to T39) as iOS.
 */
object LegendLines {
    /** The legend names at most this many trusted places (the longest ones). */
    const val MAX_PLACES = 3

    /** ... and at most this many when the line "Zone de danger" is there (it takes the room of the third place). */
    const val MAX_PLACES_WITH_DANGER = 2

    /** A danger line needs a share that rounds to this percentage or more (rule of the revision 4, unchanged). */
    private const val MIN_DANGER_PERCENT = 1

    /**
     * The lines of the legend, in the order of the ring:
     * - the trusted places that were REALLY visited (a real share above 0, "< 1 %" counts): the [MAX_PLACES] longest, or the [MAX_PLACES_WITH_DANGER] longest when the danger line is
     *   there; an equal time (compared on the exact milliseconds, like iOS, then on the share for items made by hand): the one that comes first in the ring. A place without time has no line. The line "{n} autres lieux" is never in the legend (it stays in the ring and in
     *   the sentence for the screen reader);
     * - the line "Zone de danger" if and only if its share ROUNDS to 1 % or more (under 1 %: no line, and the places go back to [MAX_PLACES]);
     * - the line "Hors-zone" if and only if its real share is above 0 (never a "0 %" line, and it is never pushed out by a place or by the danger line).
     * The ring keeps every slice: [items] is the whole ring.
     */
    fun select(items: List<LegendItem>): List<LegendItem> {
        val hasDanger = items.any { it.kind == SliceKind.DANGER && it.share > 0f && it.percent >= MIN_DANGER_PERCENT }
        val placeLimit = if (hasDanger) MAX_PLACES_WITH_DANGER else MAX_PLACES
        val places =
            items
                .withIndex()
                .filter { it.value.kind == SliceKind.PLACE && it.value.share > 0f }
                .sortedWith(
                    compareByDescending<IndexedValue<LegendItem>> { it.value.millis }
                        .thenByDescending { it.value.share }
                        .thenBy { it.index },
                ).take(placeLimit)
                .map { it.value }
        return items.filter { item ->
            when (item.kind) {
                SliceKind.PLACE -> item in places
                SliceKind.OTHER_PLACES -> false
                SliceKind.DANGER -> hasDanger && item.percent >= MIN_DANGER_PERCENT
                SliceKind.ELSEWHERE -> item.share > 0f
            }
        }
    }

    /** The band "Tu as passé x % de ton temps dans tes zones de confiance" is hidden when x (the rounded centre of the ring) is 0 %: no time in a trusted place. */
    fun showsSummary(centerPercent: Int): Boolean = centerPercent >= 1
}
