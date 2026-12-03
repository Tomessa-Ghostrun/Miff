package com.tomessa.miff.ui.premfin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tomessa.miff.R
import com.tomessa.miff.data.premfin.PremFinLoad
import com.tomessa.miff.data.premfin.PremFinState
import com.tomessa.miff.domain.premfin.AffectedMiff
import com.tomessa.miff.domain.premfin.AffectedPlace
import com.tomessa.miff.domain.premfin.KeptMiff
import com.tomessa.miff.domain.premfin.PremFinAction
import com.tomessa.miff.domain.premfin.PremFinInfo
import com.tomessa.miff.domain.subscription.SubscriptionSource
import com.tomessa.miff.ui.components.MiffButton
import com.tomessa.miff.ui.components.MiffSecondaryButton
import com.tomessa.miff.ui.miff.MiffNotice
import com.tomessa.miff.ui.settings.SettingsScaffold
import com.tomessa.miff.ui.theme.ShapeMd
import com.tomessa.miff.ui.theme.Spacing
import com.tomessa.miff.ui.theme.StrokeHairline
import com.tomessa.miff.ui.theme.colorBgPlaceholder
import com.tomessa.miff.ui.theme.colorBgSurface
import com.tomessa.miff.ui.theme.colorBorderDefault
import com.tomessa.miff.ui.theme.colorTextDescription
import com.tomessa.miff.ui.theme.colorTextPrimary
import com.tomessa.miff.ui.theme.textBodyBold14
import com.tomessa.miff.ui.theme.textBodyBold16
import com.tomessa.miff.ui.theme.textBodyRegular14

/*
 * The screen "Ce qui sera supprimé" (ticket docs/tickets/prem-fin-v2.md, section 6.2; design/screens/prem-fin-v2.md, section 4). READ ONLY: it lists exactly what the rule of
 * [com.tomessa.miff.domain.premfin.computeExcess] designates, offers NO choice (no box to tick), and one button to stay subscribed. The deletion itself is done by the server.
 */

/** What the screen can do (the host wires them: the page of the store, the offer, the reading again). */
class PremFinActions(
    val onBack: () -> Unit,
    /** "Rester sur Miff+" and "Mettre à jour mon paiement": the page of the store the subscription belongs to (nothing is changed in the app). */
    val onOpenStore: (SubscriptionSource) -> Unit,
    /** "Reprendre Miff+": the existing offer. */
    val onResume: () -> Unit,
    val onRetry: () -> Unit,
)

/** What the screen shows, from what the controller knows. */
sealed interface PremFinScreenState {
    data object Loading : PremFinScreenState

    /** The list cannot be read (offline without a copy...). */
    data object Unavailable : PremFinScreenState

    /** Nothing to delete (any more): the list changed between the banner and the screen. */
    data object Empty : PremFinScreenState

    class Ready(
        val info: PremFinInfo,
    ) : PremFinScreenState {
        override fun toString(): String = "Ready(redacted)"
    }
}

fun premFinScreenStateOf(state: PremFinState): PremFinScreenState =
    when (val load = state.load) {
        PremFinLoad.NotLoaded, PremFinLoad.Loading -> {
            PremFinScreenState.Loading
        }

        PremFinLoad.Unreadable -> {
            PremFinScreenState.Unavailable
        }

        PremFinLoad.Nothing -> {
            PremFinScreenState.Empty
        }

        is PremFinLoad.Ready -> {
            if (load.info.excess.isEmpty) {
                PremFinScreenState.Empty
            } else {
                PremFinScreenState.Ready(
                    load.info,
                )
            }
        }
    }

@Composable
fun PremFinScreen(
    state: PremFinScreenState,
    actions: PremFinActions,
) {
    val footer: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? =
        (state as? PremFinScreenState.Ready)?.let { ready -> { Footer(ready.info, actions) } }
    SettingsScaffold(
        title = stringResource(R.string.prem_fin_screen_title),
        onBack = actions.onBack,
        footer = footer,
    ) {
        when (state) {
            PremFinScreenState.Loading -> Skeleton()
            PremFinScreenState.Unavailable -> Unavailable(actions.onRetry)
            PremFinScreenState.Empty -> Empty()
            is PremFinScreenState.Ready -> Lists(state.info)
        }
    }
}

@Composable
private fun Lists(info: PremFinInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        // "Dernières informations connues": the phone could not reach the server, what is shown is the copy it holds (calm grey notice, no alarm).
        if (info.fromCache) MiffNotice(text = stringResource(R.string.prem_fin_cached))
        Text(text = premFinIntroText(info.phase), style = textBodyRegular14, color = colorTextPrimary)
        info.kept?.let { kept ->
            SectionTitle(stringResource(R.string.prem_fin_keep_title))
            KeptRow(kept)
        }
        if (info.affectedMiffs.isNotEmpty()) {
            SectionTitle(stringResource(R.string.prem_fin_miffs_title))
            info.affectedMiffs.forEach { AffectedMiffRow(it) }
        }
        if (info.affectedPlaces.isNotEmpty()) {
            SectionTitle(stringResource(R.string.prem_fin_places_title))
            info.affectedPlaces.forEach { AffectedPlaceRow(it) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = textBodyBold16,
        color = colorTextPrimary,
        modifier = Modifier.padding(top = Spacing.l).semantics { heading() },
    )
}

@Composable
private fun KeptRow(kept: KeptMiff) {
    ListLine(
        name = kept.name,
        meta = stringResource(if (kept.createdByMe) R.string.prem_fin_kept_created else R.string.prem_fin_kept_joined),
        note = kept.placeNames.takeIf { it.isNotEmpty() }?.joinToString(PLACE_SEPARATOR),
    )
}

@Composable
private fun AffectedMiffRow(miff: AffectedMiff) {
    val others = miff.otherMembers ?: 0
    ListLine(
        name = miff.name,
        // The number of places only for a Miff the person created: those of a joined Miff are somebody else's (nothing of theirs is deleted).
        meta = miff.placeCount?.let { pluralStringResource(R.plurals.prem_fin_row_places, it, it) },
        note =
            when {
                !miff.createdByMe -> stringResource(R.string.prem_fin_row_joined)
                others > 0 -> pluralStringResource(R.plurals.prem_fin_row_created, others, others)
                else -> stringResource(R.string.prem_fin_row_created_alone)
            },
    )
}

@Composable
private fun AffectedPlaceRow(place: AffectedPlace) {
    ListLine(
        name = place.name,
        meta = null,
        note = if (place.danger) stringResource(R.string.prem_fin_danger_row) else null,
    )
}

/** A line of the list: no box, no radio button, no arrow (nothing here is a choice or a link). One element for a screen reader: "name, meta, note". */
@Composable
private fun ListLine(
    name: String,
    meta: String?,
    note: String?,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ShapeMd)
                .background(colorBgSurface)
                .border(StrokeHairline, colorBorderDefault, ShapeMd)
                .padding(Spacing.m)
                .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // A name with nothing visible left (the server may hold one): a plain "Sans nom" that a screen reader can read, never an empty line and never an invented name.
        Text(
            text =
                name.ifBlank {
                    stringResource(R.string.prem_fin_unnamed)
                },
            style = textBodyBold14,
            color = colorTextPrimary,
        )
        if (meta != null) Text(text = meta, style = textBodyRegular14, color = colorTextDescription)
        if (note != null) Text(text = note, style = textBodyRegular14, color = colorTextDescription)
    }
}

/** The button of the foot, by phase (section 6.2). The offer is never shown to an account that is still subscribed (Apple 3.1.2(b)). */
@Composable
private fun Footer(
    info: PremFinInfo,
    actions: PremFinActions,
) {
    val source = info.phase.source
    when (info.phase.action) {
        PremFinAction.STAY -> {
            MiffButton(
                text = stringResource(R.string.prem_fin_cta_stay),
                onClick = { source?.let(actions.onOpenStore) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.prem_fin_cta_stay_hint),
                style = textBodyRegular14,
                color = colorTextDescription,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs),
            )
        }

        PremFinAction.UPDATE_PAYMENT -> {
            // No line of help under this one (default of the PM, 2026-12-01).
            MiffButton(
                text = stringResource(R.string.prem_fin_cta_payment),
                onClick = { source?.let(actions.onOpenStore) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PremFinAction.RESUME -> {
            MiffButton(
                text = stringResource(R.string.settings_subscription_resume),
                onClick = actions.onResume,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PremFinAction.NONE -> {
            Text(
                text = stringResource(R.string.prem_fin_manual_note),
                style = textBodyRegular14,
                color = colorTextDescription,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Skeleton() {
    val loading = stringResource(R.string.auth_loading_a11y)
    Column(
        modifier =
            Modifier.fillMaxWidth().semantics {
                contentDescription = loading
                liveRegion = LiveRegionMode.Polite
            },
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        // Grey shapes where the lists will be; no shimmer (nothing moves), so nothing to reduce for people who asked for less motion.
        repeat(SKELETON_BLOCKS) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(SKELETON_HEIGHT)
                    .clip(ShapeMd)
                    .background(colorBgPlaceholder.copy(alpha = SKELETON_ALPHA)),
            )
        }
    }
}

@Composable
private fun Unavailable(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = stringResource(R.string.prem_fin_unavailable),
            style = textBodyRegular14,
            color = colorTextDescription,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        MiffSecondaryButton(
            text = stringResource(R.string.paywall_retry),
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Empty() {
    Box(Modifier.fillMaxWidth().padding(top = Spacing.xl), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.prem_fin_empty),
            style = textBodyRegular14,
            color = colorTextDescription,
            textAlign = TextAlign.Center,
        )
    }
}

private const val PLACE_SEPARATOR = " · "
private const val SKELETON_BLOCKS = 4
private const val SKELETON_ALPHA = 0.45f
private val SKELETON_HEIGHT = 64.dp
