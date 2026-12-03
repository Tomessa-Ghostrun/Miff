package com.tomessa.miff.data.premfin

import com.google.firebase.Timestamp
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.tomessa.miff.data.miff.FirestoreMiffStore
import com.tomessa.miff.domain.miff.MiffName
import com.tomessa.miff.domain.place.PlaceType
import com.tomessa.miff.domain.premfin.PremFinPlaceData
import kotlinx.coroutines.tasks.await

/*
 * SECURITY, for this file: READ ONLY. The deletion at the end of a subscription is done by the SERVER (ticket docs/tickets/prem-fin-v2.md); nothing here writes, deletes or calls a function.
 * Names of Miffs and of places pass through here and go nowhere else (never logged, never in an exception message: the callers reduce every failure to "unavailable").
 * COST: only the documents the list needs, and only for an account whose Miff+ is ending (see PremFinController): a few reads, once per opening of the app.
 */

/** A line of `users/{uid}/memberships`: which Miff, and since when. */
class PremFinMembershipRef(
    val miffId: String,
    val joinedAtMillis: Long,
) {
    override fun toString(): String = "PremFinMembershipRef(redacted)"
}

/** A line that cannot be read as the rule needs it (no date of joining): the whole list is then unreadable, never completed with a guess. */
class PremFinUnreadableException : Exception("unreadable")

/**
 * A line of `users/{uid}/memberships`. The Miff is the FIELD `miffId`, never the id of the document ("free" for a free account); a line with no valid `miffId` is not a Miff and is left out.
 * A line WITHOUT a readable date of joining makes the list unreadable ([PremFinUnreadableException]): the date decides which Miff is kept, so it is never replaced by a default (0 would make
 * that Miff the oldest, and the list would name the wrong Miffs).
 */
internal fun membershipRefFrom(fields: Map<String, Any?>?): PremFinMembershipRef? {
    val miffId = (fields?.get("miffId") as? String)?.takeIf(FirestoreMiffStore::isMiffId) ?: return null
    val joinedAt = (fields["joinedAt"] as? Timestamp)?.toDate()?.time ?: throw PremFinUnreadableException()
    return PremFinMembershipRef(miffId, joinedAt)
}

/**
 * A place, read like the server reads it: only `trusted` is a place of trust (a danger zone, or a type this version does not know, is never kept); a place with NO creation date is the NEWEST
 * (the first to go, rule 3 of `docs/contracts/prem-fin-excedent-cas.md`); a name with nothing visible left stays empty (the screen then says "Sans nom"): the list must name every place the
 * server will delete.
 */
internal fun placeDataFrom(
    id: String,
    fields: Map<String, Any?>?,
): PremFinPlaceData? {
    fields ?: return null
    val trusted = fields["type"] == PlaceType.TRUSTED.value
    val name = (fields["name"] as? String)?.let(MiffName::fromServer).orEmpty()
    val createdAt = (fields["createdAt"] as? Timestamp)?.toDate()?.time ?: Long.MAX_VALUE
    return PremFinPlaceData(id, name, trusted = trusted, createdAtMillis = createdAt)
}

/** The part of `miffs/{id}` the list needs. */
class PremFinMiffDoc(
    val name: String,
    val ownerUid: String,
) {
    override fun toString(): String = "PremFinMiffDoc(redacted)"
}

/**
 * The Firestore reads behind [PremFinController], behind an interface so that the logic is tested with a fake. Every read has a [fromServer] flag: the server first, and the cache of the
 * phone only when the server cannot be reached (the screens then say "Dernières informations connues"). A read that cannot be answered THROWS: the caller never takes it for "nothing".
 */
interface PremFinStore {
    suspend fun readMemberships(
        uid: String,
        fromServer: Boolean,
    ): List<PremFinMembershipRef>

    /** The Miff, or null when it does not exist. A refusal of the rules (access lost) throws: the caller leaves that Miff out. */
    suspend fun readMiff(
        miffId: String,
        fromServer: Boolean,
    ): PremFinMiffDoc?

    suspend fun readPlaces(
        miffId: String,
        fromServer: Boolean,
    ): List<PremFinPlaceData>

    /** How many members the Miff has, the person included. Throws when it cannot be counted (never a guess). */
    suspend fun countMembers(
        miffId: String,
        fromServer: Boolean,
    ): Int
}

class FirestorePremFinStore(
    private val firestore: () -> FirebaseFirestore = { FirebaseFirestore.getInstance() },
) : PremFinStore {
    private fun source(fromServer: Boolean) = if (fromServer) Source.SERVER else Source.CACHE

    override suspend fun readMemberships(
        uid: String,
        fromServer: Boolean,
    ): List<PremFinMembershipRef> =
        firestore()
            .collection("users")
            .document(uid)
            .collection("memberships")
            .get(source(fromServer))
            .await()
            .documents
            // The Miff is the FIELD `miffId`, never the id of the document ("free" for a free account).
            .mapNotNull { doc -> membershipRefFrom(doc.data) }

    override suspend fun readMiff(
        miffId: String,
        fromServer: Boolean,
    ): PremFinMiffDoc? {
        val snapshot =
            firestore()
                .collection("miffs")
                .document(miffId)
                .get(source(fromServer))
                .await()
        if (!snapshot.exists()) return null
        val owner = snapshot.getString("ownerUid") ?: return null
        val name = MiffName.fromServer(snapshot.getString("name").orEmpty()).orEmpty()
        return PremFinMiffDoc(name, owner)
    }

    override suspend fun readPlaces(
        miffId: String,
        fromServer: Boolean,
    ): List<PremFinPlaceData> =
        firestore()
            .collection("miffs")
            .document(miffId)
            .collection("places")
            .get(source(fromServer))
            .await()
            .documents
            .mapNotNull { doc -> placeDataFrom(doc.id, doc.data) }

    override suspend fun countMembers(
        miffId: String,
        fromServer: Boolean,
    ): Int {
        val members =
            firestore()
                .collection("miffs")
                .document(miffId)
                .collection("members")
        // One aggregation = the cost of one read for up to 1,000 cards (the cards carry a photo: reading them one by one would be heavy). Offline, the cards the phone already holds.
        return if (fromServer) {
            members
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
                .toInt()
        } else {
            // The person's own card is always among them: an empty answer means the cards are not on the phone (not that the Miff is empty), so nothing can be said.
            members
                .get(Source.CACHE)
                .await()
                .size()
                .also { if (it == 0) throw PremFinUnreadableException() }
        }
    }
}
