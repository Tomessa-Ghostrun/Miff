package com.tomessa.miff.data.premfin

import com.tomessa.miff.data.subscription.SubscriptionRepository
import com.tomessa.miff.domain.miff.isAccessLostError
import com.tomessa.miff.domain.premfin.PremFinBannerRules
import com.tomessa.miff.domain.premfin.PremFinDismissalStore
import com.tomessa.miff.domain.premfin.PremFinInfo
import com.tomessa.miff.domain.premfin.PremFinMembership
import com.tomessa.miff.domain.premfin.PremFinMiffData
import com.tomessa.miff.domain.premfin.PremFinPhase
import com.tomessa.miff.domain.premfin.PremFinPlace
import com.tomessa.miff.domain.premfin.buildPremFinInfo
import com.tomessa.miff.domain.premfin.computeExcess
import com.tomessa.miff.domain.premfin.premFinPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/*
 * SECURITY, for this file: READ ONLY (see [PremFinStore]). The names stay in memory for the session; nothing is logged; a failure never leaves this file with a message.
 */

/** What the app knows about the end of the subscription. */
sealed interface PremFinLoad {
    /** Nothing read yet in this session (or signed out): no banner. */
    data object NotLoaded : PremFinLoad

    /** A first reading is under way and nothing is known yet. */
    data object Loading : PremFinLoad

    /** Nothing to say: no document, a subscription that renews, a grace period, a cancellation still far away. No banner. */
    data object Nothing : PremFinLoad

    /** The state of the subscription or the list could not be read (offline without a copy...): never a guess, no banner. The screen says it calmly and offers "Réessayer". */
    data object Unreadable : PremFinLoad

    class Ready(
        val info: PremFinInfo,
    ) : PremFinLoad {
        override fun toString(): String = "Ready(redacted)"
    }
}

data class PremFinState(
    val load: PremFinLoad = PremFinLoad.NotLoaded,
    /** True only for a reading that says something to delete AND whose banner is not closed (decided at the opening of the app, never while it is in use). */
    val bannerVisible: Boolean = false,
    /** A reading is under way: the periodic offer waits for it (the banner and the offer never come in the same session). */
    val reading: Boolean = false,
)

/**
 * The end of the subscription as the banner and the screen "Ce qui sera supprimé" see it (ticket docs/tickets/prem-fin-v2.md). One per process.
 *
 * COST: ONE read of `entitlements/{uid}` per opening of the app (the same single document the Abonnement screen reads, no listener, no loop). The memberships, Miffs and places are read
 * ONLY when that document says the Miff+ is ending or over (a small share of the accounts), then once per opening. An account that never had Miff+ costs one read and nothing more.
 * No analytics event, no write.
 */
class PremFinController(
    private val subscriptions: SubscriptionRepository,
    private val store: PremFinStore,
    private val dismissals: PremFinDismissalStore,
    private val currentUid: () -> String?,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val serverTimeoutMillis: Long = SERVER_TIMEOUT_MILLIS,
    private val cacheTimeoutMillis: Long = CACHE_TIMEOUT_MILLIS,
    /** `BuildConfig.PREM_FIN`: switched OFF, nothing is read at all (no read of the subscription, of the Miffs, of the places), no banner, no screen. */
    private val enabled: Boolean = true,
) {
    private val mutableState = MutableStateFlow(PremFinState())
    val state: StateFlow<PremFinState> = mutableState.asStateFlow()

    private val mutex = Mutex()

    /** Goes up at each end of a session: an answer awaited across it belongs to the previous person. */
    @Volatile
    private var epoch = 0

    /** When the list was last read (clock of the phone), to read again only at an OPENING of the app. */
    @Volatile
    private var lastReadAt: Long? = null

    /**
     * Reads the end of the subscription. [opening] = the app was just opened (cold start, or back after a long time): only then is the question "does a closed banner come back?"
     * asked. Otherwise (the screen came back to the front, "Réessayer") what is shown stays as it is, unless it is no longer true (nothing to delete any more: the banner goes).
     */
    suspend fun refresh(opening: Boolean) {
        if (!enabled) return
        mutex.withLock {
            val uid = currentUid() ?: return
            val startedIn = epoch
            mutableState.update {
                it.copy(reading = true, load = if (it.load is PremFinLoad.Ready) it.load else PremFinLoad.Loading)
            }
            val load = read(uid)
            if (epoch != startedIn || currentUid() != uid) return
            if (load != PremFinLoad.Unreadable) lastReadAt = nowMillis()
            mutableState.update { previous ->
                // A reading that fails once the list is known (a network hiccup) never takes the list away: what was shown stays, and the next opening reads again.
                if (load == PremFinLoad.Unreadable &&
                    previous.load is PremFinLoad.Ready
                ) {
                    return@update previous.copy(reading = false)
                }
                val visible =
                    when {
                        load !is PremFinLoad.Ready || load.info.excess.isEmpty -> {
                            false
                        }

                        opening -> {
                            PremFinBannerRules.isVisible(
                                load.info.phase,
                                load.info.excess,
                                dismissals.read(),
                                nowMillis(),
                            )
                        }

                        else -> {
                            previous.bannerVisible
                        }
                    }
                PremFinState(load = load, bannerVisible = visible, reading = false)
            }
        }
    }

    /** True when the list should be read again because the app was just opened (never read, or the last reading is older than [com.tomessa.miff.domain.premfin.PremFinDefaults.RELOAD_AFTER_MILLIS]). */
    fun isDueForOpening(afterMillis: Long): Boolean {
        if (!enabled) return false
        val last = lastReadAt ?: return true
        return nowMillis() - last >= afterMillis || nowMillis() < last
    }

    /** The cross of the banner: it is remembered on this phone (see [PremFinBannerRules]) and the banner goes at once. */
    fun dismissBanner() {
        val ready = mutableState.value.load as? PremFinLoad.Ready
        if (ready !=
            null
        ) {
            dismissals.write(PremFinBannerRules.dismissalOf(ready.info.phase, ready.info.excess, nowMillis()))
        }
        mutableState.update { it.copy(bannerVisible = false) }
    }

    /** Sign-out or deletion of the account: nothing stays in memory or on the phone for the next account. */
    fun onSessionEnded() {
        epoch++
        lastReadAt = null
        dismissals.clear()
        mutableState.value = PremFinState()
    }

    // ---- the reading ------------------------------------------------------------------------------------------------------------------

    private suspend fun read(uid: String): PremFinLoad {
        val subscription = subscriptions.loadDetailed(allowCache = true) ?: return PremFinLoad.Unreadable
        val phase = premFinPhase(subscription.document, nowMillis()) ?: return PremFinLoad.Nothing
        // The server first. When it cannot be reached (or the subscription itself came from the copy of the phone), the copy of the phone: "Dernières informations connues".
        if (!subscription.fromCache) {
            lists(uid, phase, fromServer = true)?.let { return PremFinLoad.Ready(it) }
        }
        return lists(uid, phase, fromServer = false)?.let { PremFinLoad.Ready(it) } ?: PremFinLoad.Unreadable
    }

    /**
     * The whole list from one source, or null when a part of it that the rule needs cannot be read (a failed read, a line without a date of joining, the places of the kept Miff or the cards
     * of a Miff that goes missing from the phone's copy). KNOWN LIMIT: from the COPY of the phone, a collection that the phone holds only in part (a few places of many) cannot be told from a
     * complete one: the screen then says "Dernières informations connues", and the server, which recalculates from its own data before deleting, has the last word.
     */
    private suspend fun lists(
        uid: String,
        phase: PremFinPhase,
        fromServer: Boolean,
    ): PremFinInfo? =
        withTimeoutOrNull(if (fromServer) serverTimeoutMillis else cacheTimeoutMillis) {
            try {
                load(uid, phase, fromServer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }

    private suspend fun load(
        uid: String,
        phase: PremFinPhase,
        fromServer: Boolean,
    ): PremFinInfo? {
        val refs = store.readMemberships(uid, fromServer)
        val miffs = mutableListOf<PremFinMiffData>()
        for (ref in refs.distinctBy { it.miffId }) {
            val doc = readMiffOrNull(ref.miffId, fromServer) ?: continue
            val created = doc.ownerUid == uid
            val places = if (created) store.readPlaces(ref.miffId, fromServer) else null
            miffs +=
                PremFinMiffData(
                    PremFinMembership(ref.miffId, doc.ownerUid, ref.joinedAtMillis),
                    doc.name,
                    places,
                    otherMembers = null,
                )
        }
        // How many OTHER members lose access: asked only for the Miffs the person created that go (the rule decides which: the same function as the one that builds the list).
        val excess =
            computeExcess(
                uid,
                miffs.map { it.membership },
                miffs
                    .mapNotNull { m ->
                        m.places?.let { p ->
                            m.membership.miffId to
                                p.map { PremFinPlace(it.id, it.trusted, it.createdAtMillis) }
                        }
                    }.toMap(),
            )
        val deleted =
            excess.removedMiffs
                .filter { it.deletedForAll }
                .map { it.miffId }
                .toSet()
        // From the COPY of the phone, the places of a Miff may simply not be there (an empty answer does not tell "no place" from "not on the phone"). The places of the KEPT Miff decide what
        // else goes: without them nothing can be said (the list is unavailable, never a guess). For a Miff that goes, they only give a count: unknown, so no count is shown.
        if (!fromServer) {
            val kept = miffs.firstOrNull { it.membership.miffId == excess.keptMiffId }
            if (kept != null && kept.membership.creatorUid == uid &&
                kept.places.isNullOrEmpty()
            ) {
                throw PremFinUnreadableException()
            }
        }
        val completed =
            miffs.map { m ->
                val places = if (!fromServer && m.places.isNullOrEmpty()) null else m.places
                if (m.membership.miffId in deleted) {
                    val others = (store.countMembers(m.membership.miffId, fromServer) - 1).coerceAtLeast(0)
                    PremFinMiffData(m.membership, m.name, places, others)
                } else {
                    PremFinMiffData(m.membership, m.name, places, m.otherMembers)
                }
            }
        return buildPremFinInfo(uid, phase, completed, fromCache = !fromServer)
    }

    /**
     * The Miff, or null when it does not exist or the server refuses the access (the person is no longer in it: the clean-up of the app deals with that, this list leaves it out).
     * Any other failure is thrown: the list is then not known, never a partial one.
     */
    private suspend fun readMiffOrNull(
        miffId: String,
        fromServer: Boolean,
    ): PremFinMiffDoc? =
        try {
            store.readMiff(miffId, fromServer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAccessLostError(e)) null else throw e
        }

    companion object {
        const val SERVER_TIMEOUT_MILLIS = 15_000L
        const val CACHE_TIMEOUT_MILLIS = 6_000L
    }
}
