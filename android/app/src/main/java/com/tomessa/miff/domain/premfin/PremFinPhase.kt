package com.tomessa.miff.domain.premfin

import com.tomessa.miff.domain.subscription.ENTITLEMENT_SOURCE_APP_STORE
import com.tomessa.miff.domain.subscription.ENTITLEMENT_SOURCE_GOOGLE_PLAY
import com.tomessa.miff.domain.subscription.ENTITLEMENT_SOURCE_MANUAL
import com.tomessa.miff.domain.subscription.EntitlementDocument
import com.tomessa.miff.domain.subscription.SubscriptionSource

/*
 * Where the Miff+ of the account stands, for the banner and the screen "Ce qui sera supprimé" (ticket docs/tickets/prem-fin-v2.md, sections 5 and 7). PURE LOGIC, read from the RAW
 * document `entitlements/{uid}` (not from the interpreted status) and written to follow the function `phaseAcces` of the server (backend/functions/src/excedentRegles.ts): the server
 * deletes only on an end the STORE confirmed (`expired` or `revoked`, or a manual access whose date has passed), never on a document that says "active" with a past date (a notification
 * the server has not received yet), so the banner must not announce a deletion that will not happen.
 */

/** The four wordings of the banner and of the introduction of the screen (the date is a parameter, never written in a translation). */
enum class PremFinVariant { DATE, PAYMENT, ENDED, ENDED_NO_DATE }

/** What the button "rester abonné" does (section 6.2 of the ticket). */
enum class PremFinAction {
    /** "Rester sur Miff+": the page of the store where the renewal is turned back on. */
    STAY,

    /** "Mettre à jour mon paiement": the same page of the store. */
    UPDATE_PAYMENT,

    /** "Reprendre Miff+": the existing offer (never shown to an account that is still subscribed: Apple 3.1.2(b)). */
    RESUME,

    /** An access given by hand by the team: no button, a sentence instead. */
    NONE,
}

sealed interface PremFinPhase {
    val variant: PremFinVariant
    val action: PremFinAction

    /** The store the "page of the subscription" belongs to; null for an access given by hand. */
    val source: SubscriptionSource?

    /** The date the sentences show (the end, or the date of the deletion); null when none is shown. */
    val dateMillis: Long?

    /** Cancelled (or a manual access) and still active: [endMillis] is the end of the access, within [PremFinDefaults.BANNER_WINDOW_DAYS]. */
    data class Ending(
        val endMillis: Long,
        override val source: SubscriptionSource?,
    ) : PremFinPhase {
        override val variant get() = PremFinVariant.DATE
        override val action get() = if (source == null) PremFinAction.NONE else PremFinAction.STAY
        override val dateMillis get() = endMillis
    }

    /** `on_hold`: the payment did not go through and the access is cut. The server NEVER deletes in this state. */
    data class PaymentHold(
        override val source: SubscriptionSource?,
    ) : PremFinPhase {
        override val variant get() = PremFinVariant.PAYMENT
        override val action get() = PremFinAction.UPDATE_PAYMENT
        override val dateMillis: Long? get() = null
    }

    /** The end is confirmed. [purgeAtMillis] = end + the courtesy delay when it is still to come; null when it has passed (no past date is ever shown). */
    data class Ended(
        val purgeAtMillis: Long?,
        override val source: SubscriptionSource?,
    ) : PremFinPhase {
        override val variant get() = if (purgeAtMillis != null) PremFinVariant.ENDED else PremFinVariant.ENDED_NO_DATE
        override val action get() = if (source == null) PremFinAction.NONE else PremFinAction.RESUME
        override val dateMillis get() = purgeAtMillis
    }
}

private fun sourceOf(value: String?): SubscriptionSource =
    when (value) {
        ENTITLEMENT_SOURCE_MANUAL -> SubscriptionSource.MANUAL
        ENTITLEMENT_SOURCE_APP_STORE -> SubscriptionSource.APP_STORE
        ENTITLEMENT_SOURCE_GOOGLE_PLAY -> SubscriptionSource.GOOGLE_PLAY
        else -> SubscriptionSource.OTHER
    }

/**
 * The phase of the account, or null when there is nothing to say: no document (an account that never had Miff+ is never touched), a subscription that renews, a cancellation more than
 * [PremFinDefaults.BANNER_WINDOW_DAYS] days away, a grace period (the access is intact: the message about the payment already exists), an end the store has not confirmed, an unknown source
 * or state.
 */
fun premFinPhase(
    document: EntitlementDocument?,
    nowMillis: Long,
): PremFinPhase? {
    document ?: return null
    val source = sourceOf(document.source)
    // An access of an unknown origin is never an end the server would act on.
    if (source == SubscriptionSource.OTHER) return null
    val manual = source == SubscriptionSource.MANUAL
    val end = document.expiresAtMillis
    val window = PremFinDefaults.BANNER_WINDOW_DAYS * PremFinDefaults.DAY_MILLIS
    val storeSource = if (manual) null else source
    if (end != null && document.active == true && end > nowMillis) {
        // The access is on. Only a cancellation (or a manual access) that ends within the window is worth a banner; a renewal, a grace period or a far end are not.
        if (manual) return if (end - nowMillis <= window) PremFinPhase.Ending(end, null) else null
        val cancelled = document.state == "canceled" || document.willRenew == false
        val running = document.state == "trial" || document.state == "active" || document.state == "canceled"
        return if (running && cancelled && end - nowMillis <= window) PremFinPhase.Ending(end, storeSource) else null
    }
    // The access is off. A suspended payment: the server never deletes, the banner says "if your payment does not go through".
    if (!manual && document.state == "on_hold") return PremFinPhase.PaymentHold(storeSource)
    end ?: return null
    val confirmed = if (manual) end <= nowMillis else document.state == "expired" || document.state == "revoked"
    if (!confirmed) return null
    // The end the server counts from: the later of the date of the access and the last write of the document (a payment suspension pushes the end back).
    val finish = maxOf(end, document.updatedAtMillis ?: end)
    // Past the courtesy delay AND the window the server examines, the account is never looked at again: nothing is announced (the end of the window is included, like the server's request).
    val examinedUntil =
        finish + (PremFinDefaults.PURGE_DELAY_DAYS + PremFinDefaults.PURGE_WINDOW_DAYS) * PremFinDefaults.DAY_MILLIS
    if (nowMillis > examinedUntil) return null
    return PremFinPhase.Ended(purgeDate(finish, nowMillis), storeSource)
}

/** The date of the deletion (end + courtesy delay) while it is still to come, else null. */
private fun purgeDate(
    endMillis: Long,
    nowMillis: Long,
): Long? {
    val at = endMillis + PremFinDefaults.PURGE_DELAY_DAYS * PremFinDefaults.DAY_MILLIS
    return at.takeIf { it > nowMillis }
}
