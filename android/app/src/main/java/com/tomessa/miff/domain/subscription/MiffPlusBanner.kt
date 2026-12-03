package com.tomessa.miff.domain.subscription

/*
 * The Miff+ banner at the very bottom of the Settings (ticket docs/tickets/reglages-banniere-miff-plus.md, SET-BANNER-A; decisions D1 to D17 of the PM, 2026-12-01).
 * PURE LOGIC: no Android class, no storage, no read of its own, so that the table of the ticket (section 5) is tested on the JVM state by state.
 *
 * PRIVACY (D6, D13): the banner cannot be closed, so NOTHING is kept on the phone for it; no analytics event is added (the offer it opens sends the existing `paywall_shown` /
 * `paywall_dismissed` with the trigger `subscription`); no price and no trial are written in it (they are read from the store, inside the offer).
 */

/** THE switch of the banner (D16): one line, no remote setting. Putting it to `false` removes the banner everywhere (a one-line pull request, tested). */
object MiffPlusBannerDefaults {
    const val ENABLED = true
}

/** Which wording the banner has: it follows the switch of the purchase (BuildConfig.PREMIUM_PURCHASE), it has no switch of its own (ticket section 6.1). */
enum class MiffPlusBannerVariant {
    /** The purchase is open: "Découvre Miff+". */
    DISCOVER,

    /** The purchase is not open yet (every distributed build today): "Miff+ arrive bientôt". Nothing is sold. */
    COMING_SOON,
}

/** What the screen knows at the moment of the decision. All of it is state, none is personal. */
data class MiffPlusBannerSituation(
    /** The FULL Settings (the person has a Miff). False in the restricted Settings of an account with no Miff (D10): never a banner there. */
    val fullSettings: Boolean,
    /**
     * Miff+ as the list of Miffs holds it: true or false when the SERVER said so (`DirectoryState.Ready.premiumOrNull`), null while it is not known (loading, failed read, or a plan that
     * only comes from the cache of the phone: an estimate is not a right, V3). The list is put right at once at every purchase or restoration, so a purchase hides the banner at once.
     */
    val premium: Boolean?,
    /** The purchase is switched on in this build (`BuildConfig.PREMIUM_PURCHASE`): the wording, and whether the detailed status is read. */
    val purchaseOn: Boolean,
    /**
     * The detailed status read from the server, ONLY when [purchaseOn] (null = not read yet or the read failed). It is what tells a suspended (`on_hold`) or refunded (`revoked`)
     * subscription from a free account. Ignored when the purchase is off (then none of those states exists, D4).
     */
    val status: SubscriptionStatus?,
    /** A "watch" of PREM-FIN is under way (V5, D9): the banner stays hidden. Always false until PREM-FIN provides it. */
    val watchInProgress: Boolean = false,
)

object MiffPlusBannerRules {
    /**
     * The variant to draw, or null when there is no banner. Visible if and only if EVERYTHING is true (ticket section 5):
     * V1 full Settings; V2 no Miff+ right (trial, active, canceled, grace, manual, other store: all of them make [MiffPlusBannerSituation.premium] true);
     * V3 the plan is confirmed by the server; V4 neither suspended nor refunded (an expired subscription DOES see the banner); V5 no PREM-FIN watch.
     */
    fun variantFor(
        situation: MiffPlusBannerSituation,
        enabled: Boolean = MiffPlusBannerDefaults.ENABLED,
    ): MiffPlusBannerVariant? {
        if (!enabled) return null
        if (!situation.fullSettings) return null
        if (situation.watchInProgress) return null
        // Not known (or only a guess from the cache), or Miff+ is on: nothing.
        if (situation.premium != false) return null
        if (situation.purchaseOn && !situation.statusAllowsBanner()) return null
        return if (situation.purchaseOn) MiffPlusBannerVariant.DISCOVER else MiffPlusBannerVariant.COMING_SOON
    }

    private fun MiffPlusBannerSituation.statusAllowsBanner(): Boolean {
        // The purchase is on and the detailed status is not read (yet, or the read failed): we cannot rule out a suspended or refunded subscription, so no banner and no placeholder.
        val read = status ?: return false
        // The list says "free" but the status says there is a right (a race right after a purchase): never show an offer to a subscriber.
        if (read.hasAccess) return false
        return !(
            read is SubscriptionStatus.Store &&
                (read.state == StoreState.ON_HOLD || read.state == StoreState.REVOKED)
        )
    }
}
