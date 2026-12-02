package com.tomessa.miff.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tomessa.miff.R
import com.tomessa.miff.data.miff.DirectoryState
import com.tomessa.miff.ui.components.ConnectionHost
import com.tomessa.miff.ui.components.ConnectionInline
import com.tomessa.miff.ui.components.ConnectionPopIn
import com.tomessa.miff.ui.components.LocalBottomOverlayPadding
import com.tomessa.miff.ui.components.MiffSecondaryButton
import com.tomessa.miff.ui.components.RecentsPrivacy
import com.tomessa.miff.ui.components.miffTopInsets
import com.tomessa.miff.ui.main.LocalTabBarInset
import com.tomessa.miff.ui.theme.GradientProfileHeader
import com.tomessa.miff.ui.theme.ShadowDefault
import com.tomessa.miff.ui.theme.ShapeMd
import com.tomessa.miff.ui.theme.Spacing
import com.tomessa.miff.ui.theme.colorActionPrimary
import com.tomessa.miff.ui.theme.colorBgSurface
import com.tomessa.miff.ui.theme.colorTextDescription
import com.tomessa.miff.ui.theme.colorTextForm
import com.tomessa.miff.ui.theme.miffShadow
import com.tomessa.miff.ui.theme.textBodyBold16
import com.tomessa.miff.ui.theme.textBodyRegular
import com.tomessa.miff.ui.theme.textDisplayHeadline
import com.tomessa.miff.ui.theme.textDisplayTitle

private val AvatarSize = 80.dp
private val GearSize = Spacing.minTouchTarget

/**
 * The Profile tab (mockup "profil", ticket ONB-3a, criterion A3): the photo (or the initials), "Prénom Nom", "C'est toi" and
 * the gear that opens Settings. A tap on the photo and the name opens "Mes informations". Under the header come
 * the countdown before orange when it applies (COUNTDOWN-A), the carousel "Mes Miffs" ([MiffCarouselSection]), the card "Répartition de ton temps" (TIME-2), the places of the Miff,
 * then (last) the card "Mode voyage". [scrollToTopSignal] goes up when the person taps
 * the tab they are already on.
 */
@Composable
fun ProfileTabScreen(
    state: ProfileTabUiState,
    scrollToTopSignal: Int,
    onOpenMyInfo: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    miffs: DirectoryState = DirectoryState.Loading,
    onOpenMiff: (String) -> Unit = {},
    /** The carousel of Miffs (decision of the PM, 2026-11-10): the faces known, what to do when a card appears and when the last card is touched. */
    carousel: MiffCarouselHost = MiffCarouselHost(),
    /** The card "Répartition de ton temps" (docs/tickets/profil-repartition-temps.md), drawn between the carousel and the places; nothing until the host gives it. */
    timeShareContent: @Composable () -> Unit = {},
    /** The places of the Miff (ticket LOC-1, mockup 17), drawn under the cards of the Miffs; nothing until the host gives them. */
    placesContent: @Composable () -> Unit = {},
    /** The pop-in "Pas de connexion" (bug of 2026-11-10): the profile is not there and cannot be read. */
    popIn: ConnectionHost = ConnectionHost(),
    popInSuppressed: Boolean = false,
    /** MODE VOYAGE (VOY-2A): the card "Mode voyage", the LAST block of the tab (after "Mes Miffs" and the places); nothing until the host gives it. */
    travelContent: @Composable () -> Unit = {},
    /**
     * COUNTDOWN-A: the encart "Tu es en dehors de tes lieux de confiance", the FIRST block of the content, above "Mes Miffs" (nothing until the host gives it).
     * It carries its own air below it (inside its animated block), so that nothing jumps when it comes or goes.
     */
    countdownContent: @Composable () -> Unit = {},
    /**
     * PREM-FIN: the banner of the end of the subscription (docs/tickets/prem-fin-v2.md), JUST UNDER the countdown (which stays the first block, rule CD-21) and above "Mes Miffs"; without a
     * countdown it is the first block. Null = none is due (no space is taken).
     */
    premFinBanner: (@Composable () -> Unit)? = null,
) {
    RecentsPrivacy()
    val scroll = rememberScrollState()
    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal > 0) scroll.animateScrollTo(0)
    }
    val paneName = stringResource(R.string.profile_tab_pane_a11y)
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(GradientProfileHeader)
                .miffTopInsets()
                .verticalScroll(scroll)
                // TABBAR-GLASS: the glass bar floats over the tab; this margin lets the last element scroll above it.
                // The bubble of encouragement (UPDATE-2) is drawn over the bottom of this tab, above the bar: the content keeps a margin as tall as it.
                .padding(bottom = LocalTabBarInset.current + LocalBottomOverlayPadding.current)
                .padding(horizontal = Spacing.l, vertical = Spacing.m)
                .semantics { paneTitle = paneName },
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (state.status) {
                    ProfileTabStatus.READY -> Identity(state, onOpenMyInfo)
                    ProfileTabStatus.LOADING -> LoadingIdentity()
                    ProfileTabStatus.UNAVAILABLE -> Unit
                }
                // The pop-in is a window: it takes no room in the row. Once it is closed, the page says it itself (the sentence and "Réessayer" below).
                ConnectionPopIn(popIn, suppressed = popInSuppressed)
            }
            GearButton(onOpenSettings)
        }
        if (popIn.state.inlineVisible && state.status != ProfileTabStatus.READY) {
            // The pop-in was closed: the page says it itself, with the same sentence and "Réessayer" as the Feed.
            ConnectionInline(popIn)
        } else if (state.status == ProfileTabStatus.UNAVAILABLE) {
            Unavailable(onRetry)
        }
        // COUNTDOWN-A: the countdown, then "Mes Miffs": one block with no spacing of its own (the countdown brings its air with it, only while it is shown).
        Column {
            countdownContent()
            if (premFinBanner != null) {
                Box(Modifier.padding(bottom = Spacing.l)) { premFinBanner() }
            }
            MiffCarouselSection(miffs, carousel, onOpenMiff)
        }
        // TIME-2: under the carousel of Miffs, above the places of the Miff the carousel is on (it follows that Miff).
        timeShareContent()
        placesContent()
        // MODE VOYAGE: the card is the LAST block of the Profile (decision of the PM, 2026-11-11), after the carousel of Miffs and the places.
        travelContent()
    }
}

@Composable
private fun Identity(
    state: ProfileTabUiState,
    onOpenMyInfo: () -> Unit,
) {
    val openLabel = stringResource(R.string.profile_tab_open_my_info_a11y)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ShapeMd)
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onOpenMyInfo)
                .semantics(mergeDescendants = true) {}
                .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        ProfileAvatar(jpeg = state.profile?.avatarJpeg, initials = state.initials, size = AvatarSize)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.displayName,
                style = textDisplayHeadline,
                color = colorTextForm,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.profile_tab_you_label),
                style = textBodyRegular,
                color = colorTextDescription,
            )
        }
    }
}

@Composable
private fun LoadingIdentity() {
    val loading = stringResource(R.string.auth_loading_a11y)
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = AvatarSize),
        contentAlignment = Alignment.CenterStart,
    ) {
        CircularProgressIndicator(
            color = colorActionPrimary,
            modifier =
                Modifier
                    .size(Spacing.xl)
                    .semantics {
                        contentDescription = loading
                        liveRegion = LiveRegionMode.Polite
                    },
        )
    }
}

@Composable
private fun Unavailable(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = stringResource(R.string.profile_tab_unavailable),
            style = textBodyRegular,
            color = colorTextDescription,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        MiffSecondaryButton(text = stringResource(R.string.auth_retry_action), onClick = onRetry)
    }
}

/** The gear of the mockup: a white disc with a blue gear, 48 dp so that it is easy to reach. Also the entry of the restricted Settings (no Miff yet). */
@Composable
internal fun GearButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .size(GearSize)
                .miffShadow(ShadowDefault, CircleShape)
                .background(colorBgSurface, CircleShape),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_settings),
            contentDescription = stringResource(R.string.profile_tab_settings_a11y),
            tint = colorActionPrimary,
        )
    }
}
