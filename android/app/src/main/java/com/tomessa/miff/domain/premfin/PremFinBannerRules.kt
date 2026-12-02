package com.tomessa.miff.domain.premfin

/*
 * When the banner of the end of a subscription is shown, and when a banner that was closed comes back (ticket docs/tickets/prem-fin-v2.md, sections 6.1 and 7). PURE LOGIC.
 *
 * PRIVACY: what the phone keeps about a closed banner is ONE small record ([PremFinDismissal]): when, which wording, which date and a fingerprint of the list of identifiers. No name of a
 * Miff or of a place, no position. It stays on the device only, and goes at sign-out and at the deletion of the account.
 */

/** What is kept when the person closes the banner. */
data class PremFinDismissal(
    val atMillis: Long,
    val variant: PremFinVariant,
    /** The date the banner showed (null when it showed none). */
    val dateMillis: Long?,
    /** [PremFinExcess.signature] of the list at that moment. */
    val signature: String,
)

/** The place where the closed banner is remembered (this phone only). */
interface PremFinDismissalStore {
    fun read(): PremFinDismissal?

    fun write(dismissal: PremFinDismissal)

    /** Sign-out, deletion of the account: the next account starts with nothing remembered. */
    fun clear()
}

object PremFinBannerRules {
    /**
     * Whether the banner is shown now. Everything must hold: a phase to talk about ([phase] not null: not renewing, not in grace, not unknown), something to delete ([excess] not empty), and
     * the banner not closed, OR closed but back: after [PremFinDefaults.BANNER_REAPPEAR_DAYS] days, or earlier because what it says has CHANGED (the wording, the date it shows, or the
     * list). Decided at the OPENING of the app and never while it is in use (the caller only asks then).
     */
    fun isVisible(
        phase: PremFinPhase?,
        excess: PremFinExcess,
        dismissal: PremFinDismissal?,
        nowMillis: Long,
    ): Boolean {
        if (phase == null || excess.isEmpty) return false
        dismissal ?: return true
        val back = nowMillis - dismissal.atMillis >= PremFinDefaults.BANNER_REAPPEAR_DAYS * PremFinDefaults.DAY_MILLIS
        // A date on the phone that went back (a clock set by hand) never hides a banner for longer than the delay: a negative age counts as "back".
        val clockWentBack = nowMillis < dismissal.atMillis
        val changed =
            dismissal.variant != phase.variant || dismissal.dateMillis != phase.dateMillis ||
                dismissal.signature != excess.signature()
        return back || clockWentBack || changed
    }

    /** What is kept when the person closes the banner shown for [phase] and [excess]. */
    fun dismissalOf(
        phase: PremFinPhase,
        excess: PremFinExcess,
        nowMillis: Long,
    ) = PremFinDismissal(nowMillis, phase.variant, phase.dateMillis, excess.signature())
}
