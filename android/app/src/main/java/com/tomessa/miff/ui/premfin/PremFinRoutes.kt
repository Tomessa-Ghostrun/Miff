package com.tomessa.miff.ui.premfin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.tomessa.miff.AppContainer
import com.tomessa.miff.BuildConfig
import com.tomessa.miff.data.premfin.PremFinLoad
import com.tomessa.miff.data.premfin.PremFinState
import com.tomessa.miff.domain.billing.MiffPlusProducts
import com.tomessa.miff.domain.place.PaywallReason
import com.tomessa.miff.domain.premfin.PremFinPhase
import com.tomessa.miff.ui.auth.LegalLinks
import com.tomessa.miff.ui.navigation.popBackStackIfSafe
import com.tomessa.miff.ui.place.PlacePaywallRoute
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** The screen "Ce qui sera supprimé" (ticket docs/tickets/prem-fin-v2.md). Nothing travels in the route: everything it shows is read by [com.tomessa.miff.data.premfin.PremFinController]. */
@Serializable
data object PremFinRoute

internal fun NavController.openPremFin() = navigate(PremFinRoute) { launchSingleTop = true }

/**
 * What the banner of a tab needs to know: the phase to talk about, or null when no banner is shown. The banner is shown only when the controller says it is due AND no alert of danger is
 * on (mine or a loved one's: the alert has priority and the banner comes back when it is over).
 */
internal fun premFinBannerPhase(
    state: PremFinState,
    alertShown: Boolean,
): PremFinPhase? {
    if (alertShown || !state.bannerVisible) return null
    return (state.load as? PremFinLoad.Ready)?.info?.phase
}

internal fun NavGraphBuilder.premFinRoute(
    container: AppContainer,
    navController: NavController,
) {
    composable<PremFinRoute> {
        val context = LocalContext.current
        val controller = container.premFin
        val scope = rememberCoroutineScope()
        val state by controller.state.collectAsStateWithLifecycle()
        // What the screen says is read again each time it comes to the front (first display, and back from the page of the store or from the offer): "d'après tes données actuelles".
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { scope.launch { controller.refresh(opening = false) } }
        // Miff+ was taken up again (from the offer, or on the page of the store): there is nothing to delete any more, the screen has nothing left to say.
        var sawList by remember { mutableStateOf(false) }
        LaunchedEffect(state.load) {
            if (state.load is PremFinLoad.Ready) sawList = true
            if (sawList && state.load is PremFinLoad.Nothing) navController.popBackStackIfSafe()
        }
        PremFinScreen(
            state = premFinScreenStateOf(state),
            actions =
                PremFinActions(
                    onBack = { navController.popBackStackIfSafe() },
                    // The page of the store where the renewal is turned back on or the payment is updated: nothing is changed in the app.
                    onOpenStore = { source ->
                        MiffPlusProducts
                            .manageUrlFor(
                                source,
                                BuildConfig.APPLICATION_ID,
                            )?.let { LegalLinks.open(context, it) }
                    },
                    // The existing offer; the same entry as "Reprendre Miff+" of the Abonnement screen.
                    onResume = {
                        navController.navigate(PlacePaywallRoute.of(PaywallReason.SUBSCRIPTION)) {
                            launchSingleTop =
                                true
                        }
                    },
                    onRetry = { scope.launch { controller.refresh(opening = false) } },
                ),
        )
    }
}

/** Reads the end of the subscription when the app is opened, and again when Miff+ is granted (the banner then goes). Draws nothing. */
@Composable
internal fun PremFinReadings(container: AppContainer) {
    val controller = container.premFin
    val tick by container.foregroundTicks.ticks.collectAsStateWithLifecycle()
    // A cold start, or a return to the app after a long time: an OPENING (the only moment a closed banner may come back, never while the app is in use).
    LaunchedEffect(controller, tick, container.authGateway.currentUid) {
        if (controller.isDueForOpening(
                com.tomessa.miff.domain.premfin.PremFinDefaults.RELOAD_AFTER_MILLIS,
            )
        ) {
            controller.refresh(opening = true)
        }
    }
    val premium = container.premium
    if (premium != null) {
        LaunchedEffect(premium) { premium.accessGranted.collect { controller.refresh(opening = false) } }
    }
}
