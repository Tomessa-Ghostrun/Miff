package com.tomessa.miff.ui.premfin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tomessa.miff.R
import com.tomessa.miff.data.premfin.PremFinController
import com.tomessa.miff.domain.paywall.PeriodicPaywallRules
import com.tomessa.miff.domain.premfin.PremFinPhase
import com.tomessa.miff.ui.theme.ShadowSubtle
import com.tomessa.miff.ui.theme.ShapeMd
import com.tomessa.miff.ui.theme.Spacing
import com.tomessa.miff.ui.theme.StrokeHairline
import com.tomessa.miff.ui.theme.colorActionPrimary
import com.tomessa.miff.ui.theme.colorBgSurface
import com.tomessa.miff.ui.theme.colorBorderDefault
import com.tomessa.miff.ui.theme.colorStatusNeutral
import com.tomessa.miff.ui.theme.colorTextPrimary
import com.tomessa.miff.ui.theme.miffShadow
import com.tomessa.miff.ui.theme.textBodyBold14
import com.tomessa.miff.ui.theme.textBodyRegular14

/*
 * The banner of the end of the subscription (ticket docs/tickets/prem-fin-v2.md, sections 6.1 and 7; design/screens/prem-fin-v2.md, section 3). Calm on purpose: warm grey edge (the
 * neutral colour of the Feed, never red, orange or green), plain text, one link, one cross. No badge, no sound, no announcement when it appears (it is not an alert), no countdown, no animation
 * (so nothing to reduce for people who asked for less motion). It shows on the Feed and on the Profile only.
 */

/** What a screen needs to draw the banner (null = the function does not exist in this screen, e.g. a screen test). */
class PremFinBannerHost(
    val controller: PremFinController,
    val periodic: PeriodicPaywallRules?,
    val onOpen: () -> Unit,
)

/**
 * The banner of a tab, drawn by the host only when it is due ([premFinBannerPhase]: not closed, not over an alert of danger). It tells the periodic offer that it was shown (the offer then
 * waits for the next session) and the cross is remembered by the controller.
 */
@Composable
fun PremFinBannerContent(
    host: PremFinBannerHost,
    phase: PremFinPhase,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) { host.periodic?.onBannerShown() }
    PremFinBanner(phase = phase, onOpen = host.onOpen, onClose = host.controller::dismissBanner, modifier = modifier)
}

/** The card: warm-grey edge, the sentence, "Voir ce qui change", and the cross (48 dp). The whole card but the cross opens the screen. */
@Composable
fun PremFinBanner(
    phase: PremFinPhase,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val action = stringResource(R.string.prem_fin_banner_action)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .miffShadow(ShadowSubtle, ShapeMd)
                .clip(ShapeMd)
                .background(colorBgSurface)
                .border(StrokeHairline, colorBorderDefault, ShapeMd)
                .height(IntrinsicSize.Min),
    ) {
        // The edge says nothing by itself (the sentence carries the meaning): decorative.
        Box(Modifier.width(EdgeWidth).fillMaxHeight().background(colorStatusNeutral))
        // One element for a screen reader: "the sentence, Voir ce qui change", a button. The cross is a separate element.
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .clickable(onClickLabel = action, role = Role.Button, onClick = onOpen)
                    .padding(start = Spacing.m, top = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(text = premFinBannerText(phase), style = textBodyRegular14, color = colorTextPrimary)
            Box(Modifier.heightIn(min = Spacing.minTouchTarget), contentAlignment = Alignment.CenterStart) {
                Text(text = action, style = textBodyBold14, color = colorActionPrimary)
            }
        }
        IconButton(onClick = onClose, modifier = Modifier.size(Spacing.minTouchTarget)) {
            Icon(
                painter = painterResource(R.drawable.ic_loc_close),
                contentDescription = stringResource(R.string.prem_fin_banner_close),
                tint = colorTextPrimary,
                modifier = Modifier.size(CrossSize),
            )
        }
    }
}

private val EdgeWidth = 5.dp
private val CrossSize = 16.dp
