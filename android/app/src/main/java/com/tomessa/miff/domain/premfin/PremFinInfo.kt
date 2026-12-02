package com.tomessa.miff.domain.premfin

/*
 * SECURITY, for this file: names of Miffs and of places are personal data (a place can be a home or a school). Every class that carries one has a toString() that shows nothing, so
 * that a log line or a crash report can never leak it. They stay in memory for the session and are never written anywhere.
 */

/** A place with its name, as read from the Miff (only the places of a Miff the person CREATED are ever read). */
class PremFinPlaceData(
    val id: String,
    val name: String,
    val trusted: Boolean,
    val createdAtMillis: Long,
) {
    override fun toString(): String = "PremFinPlaceData(redacted)"
}

/**
 * One Miff of the person with what the list needs. [places] is null for a Miff the person did not create (their places are not theirs: not read, not shown); [otherMembers] is null when it
 * is not known (only asked for a created Miff that goes).
 */
class PremFinMiffData(
    val membership: PremFinMembership,
    val name: String,
    val places: List<PremFinPlaceData>?,
    val otherMembers: Int?,
) {
    override fun toString(): String = "PremFinMiffData(redacted)"
}

/** The Miff that stays, with the places of trust that stay in it (none when the person did not create it). */
class KeptMiff(
    val name: String,
    val createdByMe: Boolean,
    val placeNames: List<String>,
) {
    override fun toString(): String = "KeptMiff(redacted)"
}

/**
 * A Miff that goes. [placeCount] = its places of trust, only for a Miff the person created (null for a joined one: those places are somebody else's, "3 lieux" next to "tu la quitteras"
 * could read as if they were deleted: decision of the PM, defaults of 2026-12-01). [otherMembers] = the members, besides the person, who lose access (created Miffs only).
 */
class AffectedMiff(
    val name: String,
    val createdByMe: Boolean,
    val placeCount: Int?,
    val otherMembers: Int?,
) {
    override fun toString(): String = "AffectedMiff(redacted)"
}

/** A place of the kept Miff that goes: an extra place of trust, or a danger zone (part of Miff+, never kept in the free plan). */
class AffectedPlace(
    val name: String,
    val danger: Boolean,
) {
    override fun toString(): String = "AffectedPlace(redacted)"
}

/** Everything the banner and the screen say, for ONE reading. [fromCache]: nothing came from the server (the last known information, said calmly). */
class PremFinInfo(
    val phase: PremFinPhase,
    val excess: PremFinExcess,
    val kept: KeptMiff?,
    val affectedMiffs: List<AffectedMiff>,
    val affectedPlaces: List<AffectedPlace>,
    val fromCache: Boolean,
) {
    override fun toString(): String = "PremFinInfo(redacted)"
}

/**
 * Puts a reading together: the rule of [computeExcess] decides WHAT goes (identifiers), the names and counts of [miffs] say it. Nothing here guesses: a Miff missing from [miffs] is not in
 * the list (the caller reads them all or says "unavailable").
 */
fun buildPremFinInfo(
    uid: String,
    phase: PremFinPhase,
    miffs: List<PremFinMiffData>,
    fromCache: Boolean,
): PremFinInfo {
    val byId = miffs.associateBy { it.membership.miffId }
    val placesByMiff =
        miffs
            .mapNotNull { miff ->
                miff.places?.let { places ->
                    miff.membership.miffId to places.map { PremFinPlace(it.id, it.trusted, it.createdAtMillis) }
                }
            }.toMap()
    val excess = computeExcess(uid, miffs.map { it.membership }, placesByMiff)
    val keptData = excess.keptMiffId?.let(byId::get)
    val keptPlaces = keptData?.places.orEmpty()
    val kept =
        keptData?.let { miff ->
            val created = miff.membership.creatorUid == uid
            KeptMiff(
                name = miff.name,
                createdByMe = created,
                placeNames = excess.keptPlaceIds.mapNotNull { id -> keptPlaces.firstOrNull { it.id == id }?.name },
            )
        }
    val affectedMiffs =
        excess.removedMiffs.mapNotNull { removed ->
            val miff = byId[removed.miffId] ?: return@mapNotNull null
            AffectedMiff(
                name = miff.name,
                createdByMe = removed.deletedForAll,
                placeCount = if (removed.deletedForAll) miff.places?.count { it.trusted } else null,
                otherMembers = if (removed.deletedForAll) miff.otherMembers else null,
            )
        }
    val affectedPlaces =
        excess.removedPlaceIds.mapNotNull { id ->
            keptPlaces.firstOrNull { it.id == id }?.let { AffectedPlace(it.name, danger = !it.trusted) }
        }
    return PremFinInfo(phase, excess, kept, affectedMiffs, affectedPlaces, fromCache)
}
