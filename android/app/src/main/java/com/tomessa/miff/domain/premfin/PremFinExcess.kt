package com.tomessa.miff.domain.premfin

import com.tomessa.miff.domain.place.PlaceLimits
import java.security.MessageDigest

/*
 * PREM-FIN (ticket docs/tickets/prem-fin-v2.md, section 4): what the free plan keeps and what goes when Miff+ ends. PURE LOGIC: no Android class, no clock, no network, so that the
 * rule is tested on the JVM and is the SAME as the one of the server and of iOS. The shared test cases are in `docs/contracts/prem-fin-excedent-cas.json` (read by
 * PremFinExcessVectorsTest). Nothing here is ever written anywhere: the phone only SHOWS this list; the server decides and deletes.
 *
 * PRIVACY: only identifiers and dates go through this file (no name, no address, no position).
 */

/** The constants of the end of a subscription, in one place (the free plan itself is [PlaceLimits.FREE_MIFFS] and [PlaceLimits.FREE_PLACES]). Changing one is a one-line pull request. */
object PremFinDefaults {
    /** Courtesy delay between the end CONFIRMED by the store and the deletion by the server (0 = deletion at the end). Shared with the server. */
    const val PURGE_DELAY_DAYS = 7

    /**
     * How long the server keeps examining an account after the end of the courtesy delay: `FENETRE_JOURS` of `backend/functions/src/excedentRegles.ts` (14). An account whose end is older than
     * [PURGE_DELAY_DAYS] + this is never looked at again, so the app says nothing about it (no "sera supprimé prochainement" that nothing would do). Shared with the server.
     */
    const val PURGE_WINDOW_DAYS = 14

    /** The banner of a cancelled subscription shows only when the end is this close (no worry months ahead). */
    const val BANNER_WINDOW_DAYS = 30

    /** A banner that was closed comes back after this long, or earlier if what it says has changed. */
    const val BANNER_REAPPEAR_DAYS = 7

    /** An "opening" of the app (same meaning as the periodic offer): the list is read again at most this often (cold start, or a return after this long in the background). */
    const val RELOAD_AFTER_MILLIS: Long = 30L * 60_000L

    const val DAY_MILLIS: Long = 24L * 60L * 60_000L
}

/** One line of `users/{uid}/memberships` joined with the creator of the Miff: [creatorUid] equal to the person's uid = a Miff the person CREATED. */
data class PremFinMembership(
    val miffId: String,
    val creatorUid: String,
    val joinedAtMillis: Long,
)

/** One place of a Miff: only its identifier, whether it is a place of trust (else a danger zone) and its creation date (the order of the rule). */
data class PremFinPlace(
    val id: String,
    val trusted: Boolean,
    val createdAtMillis: Long,
)

/** A Miff that goes: [deletedForAll] = the person created it (it is deleted for all its members); else the person is only removed from it. */
data class RemovedMiff(
    val miffId: String,
    val deletedForAll: Boolean,
)

/**
 * What goes and what stays. [keptMiffId] is null when the person has no Miff. [keptPlaceIds] are the places of trust kept in the kept Miff (the oldest ones, at most
 * [PlaceLimits.FREE_PLACES]); [removedPlaceIds] are the other places of that Miff (the extra places of trust and EVERY danger zone). The order is the one of the shared test cases
 * (`docs/contracts/prem-fin-excedent-cas.md`) and of the server: [keptPlaceIds] from the oldest (creation date, then identifier); [removedMiffs] and [removedPlaceIds] from the most RECENT
 * (joining or creation date descending, then identifier descending), which is the order the server deletes in.
 */
data class PremFinExcess(
    val keptMiffId: String?,
    val removedMiffs: List<RemovedMiff>,
    val keptPlaceIds: List<String>,
    val removedPlaceIds: List<String>,
) {
    /** Nothing to delete: one Miff at most, at most 3 places of trust in it, no danger zone. */
    val isEmpty: Boolean get() = removedMiffs.isEmpty() && removedPlaceIds.isEmpty()

    /**
     * A short fingerprint of WHAT is listed (the identifiers only, never a name): a banner that was closed comes back when this changes. Same list = same fingerprint, whatever the order
     * the identifiers were read in.
     */
    fun signature(): String {
        val removed =
            removedMiffs.map { "${it.miffId}:${if (it.deletedForAll) 'd' else 'l'}" }.sorted().joinToString(
                ",",
            )
        val text = "k=${keptMiffId.orEmpty()};r=$removed;p=${removedPlaceIds.sorted().joinToString(",")}"
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }
}

/**
 * THE rule (section 4 of the ticket):
 *
 * 1. The Miff KEPT is the one the person has belonged to the longest (earliest `joinedAt`; a tie: the smaller identifier). Created or joined: no preference.
 * 2. Every other Miff goes: deleted for all its members when the person created it, else the person only leaves it.
 * 3. Only when the person CREATED the kept Miff: its places of trust kept are the [PlaceLimits.FREE_PLACES] oldest (creation date, tie: smaller identifier); every other place of that Miff goes,
 *    and a danger zone is never kept. In a Miff the person did not create there is nothing of theirs to keep or delete.
 * 4. A place attached to several Miffs is one document per Miff: only the copy of the kept Miff counts ([placesByMiff] is read by Miff, the others are ignored here).
 *
 * Deterministic: the result does not depend on the order of the input. A Miff listed twice keeps its earliest `joinedAt`.
 */
fun computeExcess(
    uid: String,
    memberships: List<PremFinMembership>,
    placesByMiff: Map<String, List<PremFinPlace>>,
): PremFinExcess {
    val ordered =
        memberships
            .groupBy { it.miffId }
            .values
            .map { copies ->
                copies.minWith(compareBy<PremFinMembership> { it.joinedAtMillis }.thenBy { it.creatorUid })
            }.sortedWith(compareBy<PremFinMembership> { it.joinedAtMillis }.thenBy { it.miffId })
    val kept = ordered.firstOrNull() ?: return PremFinExcess(null, emptyList(), emptyList(), emptyList())
    // The order of deletion of the server: the most RECENT first.
    val removed =
        ordered.drop(PlaceLimits.FREE_MIFFS).reversed().map {
            RemovedMiff(
                it.miffId,
                deletedForAll =
                    it.creatorUid == uid,
            )
        }
    if (kept.creatorUid != uid) return PremFinExcess(kept.miffId, removed, emptyList(), emptyList())
    val places =
        placesByMiff[kept.miffId].orEmpty().sortedWith(
            compareBy<PremFinPlace> {
                it.createdAtMillis
            }.thenBy { it.id },
        )
    val keptPlaces = places.filter { it.trusted }.take(PlaceLimits.FREE_PLACES)
    val removedPlaces = places.filter { it !in keptPlaces }.reversed()
    return PremFinExcess(kept.miffId, removed, keptPlaces.map { it.id }, removedPlaces.map { it.id })
}
