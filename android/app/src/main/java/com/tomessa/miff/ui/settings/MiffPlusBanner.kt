package com.tomessa.miff.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.tomessa.miff.R
import com.tomessa.miff.domain.place.PaywallReason
import com.tomessa.miff.domain.subscription.MiffPlusBannerVariant
import com.tomessa.miff.ui.place.PlacePaywallRoute
import com.tomessa.miff.ui.splash.ReduceMotion
import com.tomessa.miff.ui.theme.GradientPaywallBackground
import com.tomessa.miff.ui.theme.ShapeMd
import com.tomessa.miff.ui.theme.Spacing
import com.tomessa.miff.ui.theme.colorActionPrimary
import com.tomessa.miff.ui.theme.colorActionPrimaryTint20
import com.tomessa.miff.ui.theme.colorActionPrimaryTint5
import com.tomessa.miff.ui.theme.colorTextDescription
import com.tomessa.miff.ui.theme.textBodyRegular14
import com.tomessa.miff.ui.theme.textTitleBold24Gradient

/** What the Settings draw for the banner: which wording, and what a tap does (the existing offer, reason "Abonnement"). Null = no banner. */
class MiffPlusBannerEntry(
    val variant: MiffPlusBannerVariant,
    val onOpen: () -> Unit,
)

/**
 * What a tap on the banner does: opens THE offer (the single route of every entry) with the reason "Abonnement", like the line of the same name. `launchSingleTop`: two quick taps open ONE display.
 * Kept here (not inlined in the Settings route) so that a test can press the real banner and watch the real offer open.
 */
fun NavController.openMiffPlusOffer() =
    navigate(PlacePaywallRoute.of(PaywallReason.SUBSCRIPTION)) {
        launchSingleTop =
            true
    }

/** Test tag of the card (the interface test finds it; the screen reader never reads it). */
const val MIFF_PLUS_BANNER_TAG = "settings_miff_plus_banner"

private const val FADE_MILLIS = 200

/**
 * The Miff+ banner, the FIRST element of the scrolling content of the Settings, above the first row (ticket reglages-banniere-miff-plus.md; decision of the PM of 2026-12-02: first position,
 * same gradient as the offer; fiche design/screens/reglages-banniere.md).
 *
 * - It fades in AND opens its room smoothly (200 ms; instantly when the person asked the system for no animation). Being above the rows, its arrival (or its departure after a purchase) moves
 *   them: the 200 ms movement is what keeps a row from jumping under a finger.
 * - It can be touched only once fully shown (no ghost touch on a half-transparent card, R5).
 * - 24 dp under it (more than between two rows, so that it is not taken for one more row); above it only the usual 16 dp of the content (the scaffold also keeps the safe areas).
 */
@Composable
internal fun MiffPlusBannerSlot(entry: MiffPlusBannerEntry?) {
    val context = LocalContext.current
    val reduceMotion = remember(context) { ReduceMotion.isRequested(context) }
    // Kept while the card fades out (the entry itself is already null by then).
    var last by remember { mutableStateOf(entry) }
    if (entry != null) last = entry
    AnimatedVisibility(
        visible = entry != null,
        enter =
            if (reduceMotion) {
                EnterTransition.None
            } else {
                fadeIn(tween(FADE_MILLIS)) +
                    expandVertically(tween(FADE_MILLIS))
            },
        exit =
            if (reduceMotion) {
                ExitTransition.None
            } else {
                fadeOut(tween(FADE_MILLIS)) +
                    shrinkVertically(tween(FADE_MILLIS))
            },
    ) {
        val settled =
            transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible
        last?.let { shown ->
            Box(modifier = Modifier.padding(bottom = Spacing.l)) {
                MiffPlusBannerCard(variant = shown.variant, enabled = settled, onClick = shown.onOpen)
            }
        }
    }
}

/** The card: one element for the screen reader (a button named "title, text"), the whole surface touchable, 72 dp high at least. */
@Composable
internal fun MiffPlusBannerCard(
    variant: MiffPlusBannerVariant,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val title =
        stringResource(
            if (variant ==
                MiffPlusBannerVariant.COMING_SOON
            ) {
                R.string.settings_banner_soon_title
            } else {
                R.string.settings_banner_title
            },
        )
    val body =
        stringResource(
            if (variant ==
                MiffPlusBannerVariant.COMING_SOON
            ) {
                R.string.settings_banner_soon_body
            } else {
                R.string.settings_banner_body
            },
        )
    val actionLabel = stringResource(R.string.settings_banner_action_a11y)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier =
            Modifier
                .testTag(MIFF_PLUS_BANNER_TAG)
                .fillMaxWidth()
                // Same background as the offer (decision of the PM, 2026-12-02): ONE token, `GradientPaywallBackground`. No outline and no shadow of its own, as in the offer.
                .clip(ShapeMd)
                .background(GradientPaywallBackground)
                .background(if (pressed) colorActionPrimaryTint5 else Color.Transparent)
                .heightIn(min = BannerMinHeight)
                .then(if (focused) Modifier.border(2.dp, colorActionPrimary, ShapeMd) else Modifier)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClickLabel = actionLabel,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics(mergeDescendants = true) {}
                .padding(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        // Provisional "+" (the same as the Abonnement row): the icon is to be given by the PM (fiche, section 7).
        Box(
            modifier = Modifier.size(Spacing.sectionIconBox).background(colorActionPrimaryTint20, ShapeMd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null, tint = colorActionPrimary)
        }
        Column(modifier = Modifier.weight(1f)) {
            // The brand headline of the offer (`textTitleBold24Gradient`, gradient/brand-title). It fills the width of its column, like the headline of the offer fills the screen, so the gradient
            // spans the column and not only the letters (see the contrast notes in the PR: the yellow-green end is pale on the pale background).
            Text(text = title, style = textTitleBold24Gradient, modifier = Modifier.fillMaxWidth())
            Text(text = body, style = textBodyRegular14, color = colorTextDescription)
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_end),
            contentDescription = null,
            tint = colorTextDescription,
        )
    }
}

private val BannerMinHeight = 72.dp
