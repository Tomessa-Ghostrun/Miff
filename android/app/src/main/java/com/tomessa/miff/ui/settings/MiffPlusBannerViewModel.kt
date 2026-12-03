package com.tomessa.miff.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomessa.miff.data.miff.DirectoryState
import com.tomessa.miff.data.subscription.SubscriptionRepository
import com.tomessa.miff.domain.subscription.MiffPlusBannerRules
import com.tomessa.miff.domain.subscription.MiffPlusBannerSituation
import com.tomessa.miff.domain.subscription.MiffPlusBannerVariant
import com.tomessa.miff.domain.subscription.SubscriptionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * What the Miff+ banner of the Settings needs that the list of Miffs does not already say (ticket reglages-banniere-miff-plus.md, SB21).
 *
 * - Purchase OFF (every distributed build today): NOTHING is read here. The list of Miffs already holds the plan, confirmed or not by the server; no suspended or refunded subscription
 *   can exist yet (D4). Zero extra read.
 * - Purchase ON: ONE read of `entitlements/{uid}` from the server when the Settings open (a ViewModel lives as long as the Settings are in the back stack: Mon compte and back, or the
 *   offer and back, do not read again, nor does a rotation), only to tell a suspended (`on_hold`) or refunded (`revoked`) subscription from a free account. Never in a loop. A failed read
 *   leaves the banner out (no placeholder).
 *
 * Nothing is written anywhere: the banner cannot be closed (D6), so there is no state to keep.
 */
class MiffPlusBannerViewModel(
    repository: SubscriptionRepository,
    val purchaseOn: Boolean,
) : ViewModel() {
    private val mutableStatus = MutableStateFlow<SubscriptionStatus?>(null)

    /** Null until read (and when the read failed); always null when the purchase is off. */
    val status: StateFlow<SubscriptionStatus?> = mutableStatus.asStateFlow()

    init {
        if (purchaseOn) {
            viewModelScope.launch { mutableStatus.value = repository.load() }
        }
    }
}

/**
 * The banner to draw now in the FULL Settings, or null. [directory] is the list of Miffs as the shell holds it (only a plan CONFIRMED by the server counts: [DirectoryState.Ready.premiumOrNull]);
 * [status] is [MiffPlusBannerViewModel.status]. The rule itself is [MiffPlusBannerRules] (pure, tested state by state).
 */
fun miffPlusBannerFor(
    directory: DirectoryState,
    status: SubscriptionStatus?,
    purchaseOn: Boolean,
): MiffPlusBannerVariant? =
    MiffPlusBannerRules.variantFor(
        MiffPlusBannerSituation(
            fullSettings = true,
            premium = (directory as? DirectoryState.Ready)?.premiumOrNull,
            purchaseOn = purchaseOn,
            status = status,
        ),
    )
