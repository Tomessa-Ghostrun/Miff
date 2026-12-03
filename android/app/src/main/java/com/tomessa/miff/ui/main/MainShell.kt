package com.tomessa.miff.ui.main

import android.content.res.Resources
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.tomessa.miff.AppContainer
import com.tomessa.miff.BuildConfig
import com.tomessa.miff.R
import com.tomessa.miff.data.alert.AlertEvent
import com.tomessa.miff.data.alert.AlertFeed
import com.tomessa.miff.data.alert.MyAlert
import com.tomessa.miff.data.alert.SendStep
import com.tomessa.miff.data.alert.TriggerResult
import com.tomessa.miff.data.miff.DirectoryState
import com.tomessa.miff.data.premfin.PremFinState
import com.tomessa.miff.domain.auth.SignInProvider
import com.tomessa.miff.domain.billing.MiffPlusProducts
import com.tomessa.miff.domain.feed.StateLabel
import com.tomessa.miff.domain.navigation.MainTab
import com.tomessa.miff.domain.navigation.TabBarConfig
import com.tomessa.miff.domain.notification.NotificationType
import com.tomessa.miff.domain.paywall.PeriodicPaywallSituation
import com.tomessa.miff.domain.place.MiffPlacesView
import com.tomessa.miff.domain.place.PaywallReason
import com.tomessa.miff.domain.place.PlaceViewerRole
import com.tomessa.miff.domain.profile.AvatarCodec
import com.tomessa.miff.domain.review.ReviewSituation
import com.tomessa.miff.domain.tracking.StatusLevel
import com.tomessa.miff.domain.update.PromptLevel
import com.tomessa.miff.ui.alert.AlertBanner
import com.tomessa.miff.ui.alert.AlertEndConfirmDialog
import com.tomessa.miff.ui.alert.AlertHost
import com.tomessa.miff.ui.alert.AlertLifecycle
import com.tomessa.miff.ui.alert.AlertSentHost
import com.tomessa.miff.ui.alert.AlertSentRoute
import com.tomessa.miff.ui.alert.AlertUpdateHooks
import com.tomessa.miff.ui.alert.AlertViewModel
import com.tomessa.miff.ui.alert.shouldOfferSeeMiff
import com.tomessa.miff.ui.auth.LegalLinks
import com.tomessa.miff.ui.components.ConnectionGate
import com.tomessa.miff.ui.components.ConnectionHost
import com.tomessa.miff.ui.components.LocalBottomOverlayPadding
import com.tomessa.miff.ui.components.LocalOverlayPresence
import com.tomessa.miff.ui.components.miffBottomInsets
import com.tomessa.miff.ui.components.miffKeyboardVisible
import com.tomessa.miff.ui.feed.ColorsInfoScreen
import com.tomessa.miff.ui.feed.FeedActions
import com.tomessa.miff.ui.feed.FeedHost
import com.tomessa.miff.ui.feed.FeedMe
import com.tomessa.miff.ui.feed.FeedNote
import com.tomessa.miff.ui.feed.FeedScreen
import com.tomessa.miff.ui.feed.FeedUiState
import com.tomessa.miff.ui.feed.FeedViewModel
import com.tomessa.miff.ui.feed.LocalPhotoReader
import com.tomessa.miff.ui.feed.LocateUiState
import com.tomessa.miff.ui.feed.OrangeCountdownSlot
import com.tomessa.miff.ui.feed.rememberSystemFeedActions
import com.tomessa.miff.ui.miff.AccessLostScreen
import com.tomessa.miff.ui.miff.AgreementUi
import com.tomessa.miff.ui.miff.CreateMiffRoute
import com.tomessa.miff.ui.miff.JoinMiffRoute
import com.tomessa.miff.ui.miff.MiffRoute
import com.tomessa.miff.ui.miff.MiffSharing
import com.tomessa.miff.ui.miff.miffEntryRoutes
import com.tomessa.miff.ui.miff.miffScreenRoute
import com.tomessa.miff.ui.navigation.PasswordResetRoute
import com.tomessa.miff.ui.navigation.googleSourceFor
import com.tomessa.miff.ui.navigation.passwordResetRoute
import com.tomessa.miff.ui.navigation.popBackStackIfSafe
import com.tomessa.miff.ui.notification.FeedNotifications
import com.tomessa.miff.ui.notification.FeedNotificationsViewModel
import com.tomessa.miff.ui.notification.notificationRoutes
import com.tomessa.miff.ui.notification.openNotificationCenter
import com.tomessa.miff.ui.notification.openNotificationSettings
import com.tomessa.miff.ui.notification.rememberNotificationPermissionRequest
import com.tomessa.miff.ui.notification.rememberNotificationPermissionState
import com.tomessa.miff.ui.paywall.PeriodicPaywallHost
import com.tomessa.miff.ui.paywall.PeriodicPaywallWatcher
import com.tomessa.miff.ui.paywall.periodicPaywallTouches
import com.tomessa.miff.ui.place.PlaceDetailRoute
import com.tomessa.miff.ui.place.PlaceFormRoute
import com.tomessa.miff.ui.place.PlacePaywallRoute
import com.tomessa.miff.ui.place.PlaceRequestDetailRoute
import com.tomessa.miff.ui.place.ProfilePlacesSection
import com.tomessa.miff.ui.place.openRequestOffer
import com.tomessa.miff.ui.place.placeRoutes
import com.tomessa.miff.ui.premfin.PremFinBannerContent
import com.tomessa.miff.ui.premfin.PremFinBannerHost
import com.tomessa.miff.ui.premfin.PremFinReadings
import com.tomessa.miff.ui.premfin.openPremFin
import com.tomessa.miff.ui.premfin.premFinBannerPhase
import com.tomessa.miff.ui.premfin.premFinRoute
import com.tomessa.miff.ui.profile.MiffCarouselHost
import com.tomessa.miff.ui.profile.ProfileMiffsViewModel
import com.tomessa.miff.ui.profile.ProfilePlacesViewModel
import com.tomessa.miff.ui.profile.ProfileRequestsViewModel
import com.tomessa.miff.ui.profile.ProfileTabScreen
import com.tomessa.miff.ui.profile.ProfileTabUiState
import com.tomessa.miff.ui.profile.ProfileTabViewModel
import com.tomessa.miff.ui.profile.RequestEvent
import com.tomessa.miff.ui.profile.TravelActions
import com.tomessa.miff.ui.profile.TravelCard
import com.tomessa.miff.ui.profile.TravelViewModel
import com.tomessa.miff.ui.profile.miffOfferRoute
import com.tomessa.miff.ui.profile.profileRequestsFactory
import com.tomessa.miff.ui.profile.profileRequestsKey
import com.tomessa.miff.ui.review.ReviewHost
import com.tomessa.miff.ui.review.ReviewPromptHost
import com.tomessa.miff.ui.review.ReviewStage
import com.tomessa.miff.ui.review.rememberReviewHost
import com.tomessa.miff.ui.settings.AccountScreen
import com.tomessa.miff.ui.settings.AccountViewModel
import com.tomessa.miff.ui.settings.DeleteAccountInfoScreen
import com.tomessa.miff.ui.settings.DeleteAccountInfoViewModel
import com.tomessa.miff.ui.settings.DeleteAccountReauthScreen
import com.tomessa.miff.ui.settings.DeleteReauthViewModel
import com.tomessa.miff.ui.settings.DetectionHelpScreen
import com.tomessa.miff.ui.settings.ExternalLinks
import com.tomessa.miff.ui.settings.LanguageScreen
import com.tomessa.miff.ui.settings.LanguageViewModel
import com.tomessa.miff.ui.settings.MiffPlusBannerEntry
import com.tomessa.miff.ui.settings.MiffPlusBannerViewModel
import com.tomessa.miff.ui.settings.MyInfoScreen
import com.tomessa.miff.ui.settings.MyInfoViewModel
import com.tomessa.miff.ui.settings.PrivacyScreen
import com.tomessa.miff.ui.settings.PrivacyViewModel
import com.tomessa.miff.ui.settings.SettingsScreen
import com.tomessa.miff.ui.settings.SubscriptionActions
import com.tomessa.miff.ui.settings.SubscriptionRowViewModel
import com.tomessa.miff.ui.settings.SubscriptionScreen
import com.tomessa.miff.ui.settings.SubscriptionViewModel
import com.tomessa.miff.ui.settings.miffPlusBannerFor
import com.tomessa.miff.ui.settings.openMiffPlusOffer
import com.tomessa.miff.ui.settings.rememberLocationPrivacy
import com.tomessa.miff.ui.theme.Spacing
import com.tomessa.miff.ui.timeshare.TimeShareSection
import com.tomessa.miff.ui.timeshare.TimeShareViewModel
import com.tomessa.miff.ui.update.UpdateActions
import com.tomessa.miff.ui.update.UpdateBottomLayer
import com.tomessa.miff.ui.update.UpdateEvent
import com.tomessa.miff.ui.update.UpdateStage
import com.tomessa.miff.ui.update.UpdateTab
import com.tomessa.miff.ui.update.UpdateViewModel
import com.tomessa.miff.ui.update.glassVariantFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data object TabsRoute

@Serializable
data object SettingsRoute

/**
 * The Abonnement screen (ABO-1, then SRV-8A): it reads `entitlements/{uid}` itself (the state, the plan, the end, written by the server), so nothing about the subscription travels in the
 * route.
 */
@Serializable
data object SubscriptionRoute

@Serializable
data object MyInfoRoute

@Serializable
data object AccountRoute

/** Deletion of the account (AUTH-5): A (information, with the dialog B) and C (re-authentication). */
@Serializable
data object DeleteAccountRoute

@Serializable
data object DeleteAccountVerifyRoute

@Serializable
data object LanguageRoute

@Serializable
data object PrivacyRoute

/** LOC-2b: the help for the phones that stop the apps in the background (opened from Settings > Confidentialité). */
@Serializable
data object DetectionHelpRoute

/** COULEURS-1: the page "Les couleurs de ta Miff", opened by a touch on the bubble of the Feed (static, no argument). */
@Serializable
data object ColorsInfoRoute

/**
 * The app once the onboarding is done (a Miff exists): the three tabs, and, over them, the Settings screens (which hide the
 * tab bar, like the mockups). Reached from [com.tomessa.miff.ui.navigation.AppRoot] only for the destination FEED: a person
 * without a Miff never sees the bar (ticket Onboarding 6.7). The tab in use and the scroll of each tab survive a rotation
 * of the phone and a trip to the Settings.
 */
@Composable
fun MainShell(
    container: AppContainer,
    tabBar: TabBarConfig,
) {
    val navController = rememberNavController()
    // PAY-PER-A: the signed-in app (onboarding over) is on screen: the opening of the session is counted here, and only here do the touches count (never on the sign-in or the onboarding).
    val periodic = container.periodicPaywall
    DisposableEffect(periodic) {
        periodic.onShellShown()
        onDispose { periodic.onShellGone() }
    }
    // The overlays (dialogs, sheets, menus, the full-screen photo) tell the rules they are open: their window hides the tabs without changing their state.
    CompositionLocalProvider(LocalOverlayPresence provides periodic) {
        Box(Modifier.fillMaxSize().periodicPaywallTouches(periodic)) {
            MainNavigation(container, tabBar, navController)
            LostAccessOverlay(container, navController)
            DeletionNotices(container, navController)
            PremiumReconcile(container)
            // PREM-FIN: reads the end of the subscription at each opening of the app (nothing is drawn here).
            if (BuildConfig.PREM_FIN) PremFinReadings(container)
        }
    }
}

/**
 * SRV-8A (ticket premium-achat-reel.md section 6, point 6): each time the app is opened with a signed-in account, the store is looked at (silently, spaced to once every 5 minutes)
 * and, ONLY if a purchase of Miff+ is there that the server does not know yet (a new phone, a reinstall, a payment made while offline, a lost notification), the server is asked to
 * check it. Nothing is drawn, nothing is said. Nothing runs while the purchase is switched off.
 */
@Composable
private fun PremiumReconcile(container: AppContainer) {
    val premium = container.premium ?: return
    // Miff+ just granted (a purchase, a restoration, a purchase found silently): the list of Miffs, which holds the plan the gates of "Créer / Rejoindre une Miff" read, is read again.
    LaunchedEffect(premium) { container.miffDirectory.followPremiumGrants(premium.accessGranted) }
    val tick by container.foregroundTicks.ticks.collectAsStateWithLifecycle()
    LaunchedEffect(premium, tick) {
        try {
            premium.reconcile()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A silent look must never take the app down: nothing is shown, the next opening looks again.
        }
    }
}

/**
 * The deletion of a Miff goes on in the app, whether its screen is open or not. This picks it up again at launch (ticket S4) and
 * says so calmly with a short system message; and tells, the same way, when a deletion ends while the person is elsewhere. While the
 * screen of that Miff is open it says it itself (dialog), so nothing is said twice.
 */
@Composable
private fun DeletionNotices(
    container: AppContainer,
    navController: NavController,
) {
    val context = LocalContext.current
    val resumedText = stringResource(R.string.miff_delete_resume)
    val doneText = stringResource(R.string.miff_delete_done)
    LaunchedEffect(container) {
        val resumed = container.miffDeletions.resumePending()
        if (resumed.isNotEmpty()) {
            Toast.makeText(context, resumedText, Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(container) {
        container.miffDeletions.completed.collect { miffId ->
            val entry = navController.currentBackStackEntry
            val onThatMiff =
                entry?.destination?.hasRoute<MiffRoute>() == true && entry.toRoute<MiffRoute>().miffId == miffId
            if (!onThatMiff) {
                Toast.makeText(context, doneText, Toast.LENGTH_LONG).show()
            }
        }
    }
}

/**
 * The single message of a lost access (decision QM8), over everything: nothing of that Miff stays visible behind it. "Compris"
 * closes it, and leaves the screen of that Miff if it was open.
 */
@Composable
private fun LostAccessOverlay(
    container: AppContainer,
    navController: NavController,
) {
    val notices by container.miffDirectory.notice.collectAsStateWithLifecycle()
    notices.firstOrNull()?.let { notice ->
        AccessLostScreen(
            miffName = notice.name,
            onAcknowledge = {
                container.miffDirectory.dismissNotice()
                // Only the screen of THAT Miff is left: another Miff open behind (Premium) stays where it is.
                val entry = navController.currentBackStackEntry
                val onThatMiff =
                    entry?.destination?.hasRoute<MiffRoute>() == true &&
                        entry.toRoute<MiffRoute>().miffId == notice.miffId
                if (onThatMiff) navController.popBackStackIfSafe()
            },
        )
    }
}

@Composable
private fun MainNavigation(
    container: AppContainer,
    tabBar: TabBarConfig,
    navController: NavHostController,
) {
    val session = container.sessionManager
    // One view model per account and per session: the next person never meets what the previous one saw.
    val scopeKey = "${session.currentUid}-${session.generation}"
    // ALERTE « Je suis en danger »: ONE view model for the tabs (the banner, the hold) and the screen of the call, which are two destinations; null while the function is switched off.
    val alertViewModel: AlertViewModel? =
        if (BuildConfig.ALERT_DANGER) {
            viewModel(
                key = "alert-$scopeKey",
                factory =
                    viewModelFactory {
                        initializer {
                            AlertViewModel(
                                controller = container.alertController,
                                local = container.alertLocal,
                                faces = container.memberFacesReader,
                                myUid = { container.authGateway.currentUid },
                                // The region of the locale of the PHONE (never the position): the emergency numbers of the country.
                                region = {
                                    Resources
                                        .getSystem()
                                        .configuration.locales[0]
                                        ?.country
                                        ?.takeIf { it.isNotBlank() }
                                },
                            )
                        }
                    },
            )
        } else {
            null
        }

    NavHost(navController = navController, startDestination = TabsRoute) {
        composable<TabsRoute> {
            val profileViewModel: ProfileTabViewModel =
                viewModel(
                    key = "profile-tab-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                ProfileTabViewModel(
                                    container.currentProfile,
                                    ConnectionGate(container.networkMonitor),
                                )
                            }
                        },
                )
            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
            val profileConnection by profileViewModel.connection.collectAsStateWithLifecycle()
            // MODE VOYAGE: open to every account, written by the tracking engine only.
            val travelViewModel: TravelViewModel =
                viewModel(
                    key = "travel-$scopeKey",
                    factory = viewModelFactory { initializer { TravelViewModel(container.travelControl) } },
                )
            val travelState by travelViewModel.uiState.collectAsStateWithLifecycle()
            val travelActions =
                remember(travelViewModel) {
                    TravelActions(
                        onToggle = travelViewModel::onToggle,
                        onChangeDate = travelViewModel::onChangeDate,
                        onPickerDismissed = travelViewModel::onPickerDismissed,
                        onDayChosen = travelViewModel::onDayChosen,
                        onConfirm = travelViewModel::onConfirm,
                        onConfirmDismissed = travelViewModel::onConfirmDismissed,
                    )
                }
            val feedViewModel: FeedViewModel =
                viewModel(
                    key = "feed-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                FeedViewModel(
                                    directory = container.miffDirectory,
                                    repository = container.miffRepository,
                                    statuses = container.statusObserver,
                                    positions = container.positionReader,
                                    refresher = container.feedRefresher,
                                    network = container.networkMonitor,
                                    currentUid = { container.authGateway.currentUid },
                                    waitingAgreement = container.awaitingAgreement.waiting,
                                    notifications = container.feedNotificationLink,
                                    visits = container.feedVisitLink,
                                    presence = container.presenceRefresh,
                                    // ALERTE: the alerts of the Miff shown, one listener (nothing is read while the function is off).
                                    alerts = if (BuildConfig.ALERT_DANGER) container.alertStore else AlertFeed.None,
                                )
                            }
                        },
                )
            val updateViewModel: UpdateViewModel =
                viewModel(
                    key = "update-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                UpdateViewModel(
                                    container.updatePublisher,
                                    container.photoCleaner,
                                    container.publishLedger,
                                )
                            }
                        },
                )
            // NOTIF-1A / NOTIF-6A: the dot of the bell and the card of the second chance (local only; nothing read from or written to the server).
            val notificationsViewModel: FeedNotificationsViewModel =
                viewModel(
                    key = "feed-notifications-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                FeedNotificationsViewModel(
                                    center = container.notificationCenter,
                                    settings = container.notificationSettings,
                                    authorization = container.notificationAuthorization,
                                    asks = container.notificationAsks,
                                    currentUid = { container.authGateway.currentUid },
                                )
                            }
                        },
                )
            // The faces of the carousel of Miffs (Profile tab): the Miff the Feed read is reused, the others are read one time when their card appears.
            val profileMiffsViewModel: ProfileMiffsViewModel =
                viewModel(
                    key = "profile-miffs-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                ProfileMiffsViewModel(
                                    reader = container.memberFacesReader,
                                    feedMembers = feedViewModel.readMembers,
                                    myProfile = container.currentProfile.profile,
                                    myUid = { container.authGateway.currentUid },
                                )
                            }
                        },
                )
            // The places under that carousel (every member sees them, decision of the PM, 2026-11-11): the Miff the Feed read is reused, the others are read
            // one time when their card appears; no listener.
            val profilePlacesViewModel: ProfilePlacesViewModel =
                viewModel(
                    key = "profile-places-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                ProfilePlacesViewModel(
                                    reader = container.placesReader,
                                    feedPlaces = feedViewModel.readPlaces,
                                )
                            }
                        },
                )
            val profilePlaces by profilePlacesViewModel.state.collectAsStateWithLifecycle()
            // "Répartition de ton temps" (docs/tickets/profil-repartition-temps.md): worked out ON THE PHONE from the journal of the presence and from the places the Profile already
            // read for the Miff of the carousel; no reading, no writing, no listener of Firestore.
            val timeShareViewModel: TimeShareViewModel =
                viewModel(
                    key = "time-share-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                TimeShareViewModel(
                                    log = container.presenceLog,
                                    windows = container.timeShareWindow,
                                    tracking = container.timeShareTracking,
                                )
                            }
                        },
                )
            // The pending requests of a member who is not the creator (ticket LIEU-REQ-B): ONE reading of its own requests when the card of the Miff appears.
            val profileRequestsViewModel: ProfileRequestsViewModel =
                viewModel(key = profileRequestsKey(scopeKey), factory = profileRequestsFactory(container))
            val profileRequests by profileRequestsViewModel.state.collectAsStateWithLifecycle()
            val notificationsState by notificationsViewModel.uiState.collectAsStateWithLifecycle()
            // The line of the centre of notifications that tells a loved one's alert is unread: the periodic offer does not come while it waits (ticket D2).
            val centerItems by container.notificationCenter.items.collectAsState()
            // With the real purchase in this build the offer shows prices read in the store: offline, it would only say "not available": nothing is shown by surprise (ticket C6).
            val online by remember(container) {
                container.networkMonitor.onlineChanges()
            }.collectAsState(container.networkMonitor.isOnline())
            val offerReachable = container.premium == null || online
            val focusMember by container.tabRequests.pendingFocus.collectAsStateWithLifecycle()
            // FEED-REFRESH-POSITION: the one calm note of "Actualiser" (the access to the location is not enough to refresh my position): a short toast, no screen, no button.
            val noteContext = LocalContext.current
            val positionNotRefreshed = stringResource(R.string.feed_refresh_position_unavailable)
            LaunchedEffect(feedViewModel, positionNotRefreshed) {
                feedViewModel.notes.collect { note ->
                    when (note) {
                        FeedNote.PositionNotRefreshed -> {
                            Toast
                                .makeText(
                                    noteContext,
                                    positionNotRefreshed,
                                    Toast.LENGTH_LONG,
                                ).show()
                        }
                    }
                }
            }
            // CNC-A: the members the Feed read (and who is NOT in that Miff any more) are the faces the centre of notifications draws for the Miff shown: FREE, no reading of its own, memory only.
            LaunchedEffect(feedViewModel, container) {
                feedViewModel.readMembers.collect { read ->
                    if (read != null) container.memberFaces.seedFromFeed(read.miffId, read.members)
                }
            }
            val requestNotificationWindow =
                rememberNotificationPermissionRequest(onAnswered = notificationsViewModel::onSystemWindowAnswered)
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notificationsViewModel.refresh() }
            LaunchedEffect(updateViewModel, notificationsViewModel) {
                updateViewModel.events.collect {
                    if (it is UpdateEvent.Published) {
                        notificationsViewModel
                            .onUpdatePublished()
                    }
                }
            }
            val profileFaces by profileMiffsViewModel.faces.collectAsStateWithLifecycle()
            val directoryState by feedViewModel.directoryState.collectAsStateWithLifecycle()
            val feedState by feedViewModel.uiState.collectAsStateWithLifecycle()
            val locateState by feedViewModel.locate.collectAsStateWithLifecycle()
            val refreshing by feedViewModel.refreshing.collectAsStateWithLifecycle()
            val feedConnection by feedViewModel.connection.collectAsStateWithLifecycle()
            val waiting by container.awaitingAgreement.waiting.collectAsStateWithLifecycle()
            val lostNotices by container.miffDirectory.notice.collectAsStateWithLifecycle()
            RequestsHost(
                container = container,
                viewModel = profileRequestsViewModel,
                directory = directoryState,
                onPlacesAdded = profilePlacesViewModel::onRetry,
                onPaywall = navController::openRequestOffer,
            )
            MainTabs(
                tabBar = tabBar,
                profileState = profileState,
                onOpenMyInfo = { navController.open(MyInfoRoute) },
                onOpenSettings = { navController.open(SettingsRoute) },
                onRetryProfile = profileViewModel::retry,
                miffs = directoryState,
                onRetryMiffs = feedViewModel::refresh,
                onSelectMiff = feedViewModel::onSelect,
                onCreateMiff = { navController.open(CreateMiffRoute) },
                onJoinMiff = { navController.open(JoinMiffRoute) },
                onMiffOffer = { navController.open(PlacePaywallRoute.of(PaywallReason.MIFF)) },
                onOpenMiff = { navController.open(MiffRoute(it)) },
                onOpenColors = { navController.open(ColorsInfoRoute) },
                agreement = AgreementUi(waiting, container.awaitingAgreement::requestReview),
                feed =
                    FeedHost(
                        state = feedState,
                        locate = locateState,
                        me =
                            FeedMe(
                                initials = profileState.initials.ifEmpty { "?" },
                                avatarJpeg = profileState.profile?.avatarJpeg,
                            ),
                        onLocate = feedViewModel::onLocate,
                        onLocateDismissed = feedViewModel::onLocateDismissed,
                        onRetry = feedViewModel::retry,
                        refreshing = refreshing,
                        onRefresh = feedViewModel::onRefresh,
                        observe = feedViewModel::observe,
                        observeForProfile = feedViewModel::observeForProfile,
                        photos = container.photoReader,
                        connection =
                            ConnectionHost(
                                state = feedConnection,
                                onRetry = feedViewModel::onConnectionRetry,
                                onDismiss = feedViewModel::onConnectionDismissed,
                            ),
                        notifications =
                            FeedNotifications(
                                unreadCount = notificationsState.unreadCount,
                                secondChanceVisible = notificationsState.secondChanceVisible,
                                onOpenCenter = { navController.openNotificationCenter() },
                                onSecondChanceEnable = requestNotificationWindow,
                                onSecondChanceLater = notificationsViewModel::onSecondChanceLater,
                                focusMember = focusMember,
                                onFocusHandled = container.tabRequests::consumeFocus,
                            ),
                    ),
                tabRequests = container.tabRequests,
                alert =
                    alertViewModel?.let { vm ->
                        AlertHost(vm, onOpenSent = {
                            miffId,
                            stopped,
                            unavailable,
                            ->
                            navController.open(AlertSentRoute(miffId, stopped, unavailable))
                        })
                    },
                update =
                    UpdateHost(
                        viewModel = updateViewModel,
                        avatarCodec = container.avatarCodec,
                        onReviewAgreement = container.awaitingAgreement::requestReview,
                    ),
                // The review window (docs/tickets/pop-ins-avis.md): null in a build without it (BuildConfig.REVIEW_PROMPT false, the default of release).
                review = rememberReviewHost(container, scopeKey),
                // The periodic offer (docs/tickets/paywall-periodique.md, PAY-PER-A): ON in every build, it opens the single offer route with the reason PERIODIC.
                periodicPaywall =
                    remember(container, navController) {
                        PeriodicPaywallHost(
                            rules = container.periodicPaywall,
                            open = { navController.open(PlacePaywallRoute.of(PaywallReason.PERIODIC)) },
                        )
                    },
                lovedOneAlertLineUnread =
                    centerItems.any {
                        it.type == NotificationType.N10 && it.readAtMillis == null
                    },
                offerReachable = offerReachable,
                lostAccessNoticeOpen = lostNotices.isNotEmpty(),
                travelWindowOpen = travelState.picker != null || travelState.confirm != null,
                // A request to add a place waits for the creator in the list of places: a dot on the Profile tab until the list is seen (ticket LIEU-REQ-C).
                profileDot = profileRequests.profileDot,
                profileConnection = profileViewModel.connectionHost(profileConnection),
                travelContent = { TravelCard(state = travelState, actions = travelActions) },
                timeShareContent = {
                    TimeShareSection(
                        viewModel = timeShareViewModel,
                        miffId = profilePlaces.selectedMiffId,
                        places = (profilePlaces.view as? MiffPlacesView.Ready)?.places,
                        onOpenMiff = { navController.open(MiffRoute(it)) },
                    )
                },
                placesContent = {
                    (directoryState as? DirectoryState.Ready)?.let { ready ->
                        val myUid = container.authGateway.currentUid
                        ProfilePlacesSection(
                            state = profilePlaces,
                            directory = ready,
                            myUid = myUid,
                            notices = container.placeNotices,
                            onOpenPlace = { miffId, placeId ->
                                // Only the creator can change a place there: its list is read again when it comes back (a member's detail is read-only, no reading to redo).
                                val owner = ready.miffs.firstOrNull { it.id == miffId }?.ownerUid
                                if (PlaceViewerRole.isCreator(owner, myUid)) profilePlacesViewModel.onPlacesMayChange()
                                navController.open(PlaceDetailRoute(miffId, placeId))
                            },
                            onAddPlace = { miffId ->
                                profilePlacesViewModel.onPlacesMayChange()
                                navController.open(PlaceFormRoute(miffId = miffId))
                            },
                            onRetry = profilePlacesViewModel::onRetry,
                            requests = profileRequests,
                            onOpenRequest = { miffId, requestId ->
                                // The creator may accept it there: the places of the Miff are read again when the list comes back.
                                val owner = ready.miffs.firstOrNull { it.id == miffId }?.ownerUid
                                if (PlaceViewerRole.isCreator(owner, myUid)) profilePlacesViewModel.onPlacesMayChange()
                                navController.open(PlaceRequestDetailRoute(miffId, requestId))
                            },
                            onAcceptRequest = profileRequestsViewModel::onAccept,
                            onDeclineRequest = profileRequestsViewModel::onDecline,
                            onRequestsSeen = profileRequestsViewModel::onListSeen,
                            onRequestPlace = { miffId ->
                                // Whatever happens in the form, the person's requests are read again when the list comes back.
                                profileRequestsViewModel.onRequestsMayChange()
                                navController.open(PlaceFormRoute(miffId = miffId, request = true))
                            },
                        )
                    }
                },
                profileMiffs =
                    MiffCarouselHost(
                        faces = profileFaces,
                        onCardShown = { miffId ->
                            profileMiffsViewModel.onCardShown(miffId)
                            profilePlacesViewModel.onCardShown(miffId)
                            val owner =
                                (directoryState as? DirectoryState.Ready)
                                    ?.miffs
                                    ?.firstOrNull { it.id == miffId }
                                    ?.ownerUid
                            profileRequestsViewModel.onCardShown(
                                miffId,
                                creator = PlaceViewerRole.isCreator(owner, container.authGateway.currentUid),
                            )
                        },
                        onMiffsKnown = { miffIds ->
                            profileMiffsViewModel.retainOnly(miffIds)
                            profilePlacesViewModel.retainOnly(miffIds)
                            profileRequestsViewModel.retainOnly(miffIds)
                        },
                        onCreate = { navController.open(CreateMiffRoute) },
                        // Same rule and same offer as the selector of the Feed (decision of the PM, 2026-11-08): a free account that already has a Miff.
                        onOffer = { navController.open(miffOfferRoute()) },
                    ),
                onProfileMiffOpened = profileMiffsViewModel::onMiffOpened,
                // Behind BuildConfig.PREM_FIN: switched off, no host at all (no banner, and the periodic offer waits for nothing).
                premFin =
                    if (BuildConfig.PREM_FIN) {
                        remember(container, navController) {
                            PremFinBannerHost(
                                container.premFin,
                                container.periodicPaywall,
                                onOpen = { navController.openPremFin() },
                            )
                        }
                    } else {
                        null
                    },
            )
        }
        // PREM-FIN: the screen "Ce qui sera supprimé" (opened by the banner of the Feed and of the Profile).
        // "Reprendre Miff+" opens the same offer as the Abonnement screen (reason SUBSCRIPTION).
        // Behind BuildConfig.PREM_FIN: switched off, the screen does not exist (nothing opens it, nothing reads).
        if (BuildConfig.PREM_FIN) {
            premFinRoute(container, navController, onResume = {
                navController.open(PlacePaywallRoute.of(PaywallReason.SUBSCRIPTION))
            })
        }
        composable<AlertSentRoute> { entry ->
            // ALERTE: the screen "Tes proches de la Miff {nom} viennent d'être avertis" (maquettes 03 and 06), without the tab bar. Only reachable with the function on.
            val route = entry.toRoute<AlertSentRoute>()
            if (alertViewModel != null) {
                val directory by container.miffDirectory.state.collectAsStateWithLifecycle()
                val ready = directory as? DirectoryState.Ready
                AlertSentHost(
                    viewModel = alertViewModel,
                    route = route,
                    miffName =
                        ready
                            ?.miffs
                            ?.firstOrNull { it.id == route.miffId }
                            ?.name
                            ?.takeIf { it.isNotBlank() },
                    several = (ready?.miffs?.size ?: 1) > 1,
                    onBack = { navController.popBackStackIfSafe() },
                    // The screen of the Miff holds the dialog and the consent of "Reprendre le partage" (nothing is written from here).
                    onResumeSharing = { miffId -> navController.open(MiffRoute(miffId)) },
                )
            }
        }
        composable<ColorsInfoRoute> {
            // COULEURS-1: static page (no view model, no reading, nothing kept): the Feed is found again as it was.
            ColorsInfoScreen(onBack = { navController.popBackStackIfSafe() })
        }
        composable<SettingsRoute> {
            // ABO-1 / SRV-8A: with the purchase switched on the line is always there; switched off, ONE read of entitlements/{uid} per opening of the Settings and the line exists only for an active Miff+.
            val subscriptionRowViewModel: SubscriptionRowViewModel =
                viewModel(
                    key = "settings-subscription-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                SubscriptionRowViewModel(
                                    container.subscriptionRepository,
                                    BuildConfig.PREMIUM_PURCHASE,
                                )
                            }
                        },
                )
            val subscriptionVisible by subscriptionRowViewModel.visible.collectAsStateWithLifecycle()
            // SET-BANNER: the Miff+ banner under the last line. The plan comes from the list of Miffs (already read, put right at once at every purchase: the banner disappears with it); with the purchase
            // switched on ONE more read of entitlements/{uid} (suspended / refunded), with it switched off none. A tap opens the SAME offer as the Abonnement line (reason "Abonnement").
            val bannerViewModel: MiffPlusBannerViewModel =
                viewModel(
                    key = "settings-banner-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                MiffPlusBannerViewModel(
                                    container.subscriptionRepository,
                                    BuildConfig.PREMIUM_PURCHASE,
                                )
                            }
                        },
                )
            val bannerStatus by bannerViewModel.status.collectAsStateWithLifecycle()
            val bannerDirectory by container.miffDirectory.state.collectAsStateWithLifecycle()
            val bannerVariant = miffPlusBannerFor(bannerDirectory, bannerStatus, BuildConfig.PREMIUM_PURCHASE)
            SettingsScreen(
                onBack = { navController.popBackStackIfSafe() },
                onOpenMyInfo = { navController.open(MyInfoRoute) },
                onOpenAccount = { navController.open(AccountRoute) },
                onOpenLanguage = { navController.open(LanguageRoute) },
                onOpenPrivacy = { navController.open(PrivacyRoute) },
                onOpenAbout = { navController.openAbout() },
                onOpenNotifications = { navController.openNotificationSettings() },
                onOpenSubscription = if (subscriptionVisible) ({ navController.open(SubscriptionRoute) }) else null,
                banner =
                    bannerVariant?.let { variant ->
                        MiffPlusBannerEntry(variant) { navController.openMiffPlusOffer() }
                    },
            )
        }
        composable<SubscriptionRoute> {
            val context = LocalContext.current
            val premium = container.premium
            val viewModel: SubscriptionViewModel =
                viewModel(
                    key = "subscription-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                SubscriptionViewModel(
                                    container.subscriptionRepository,
                                    premium,
                                )
                            }
                        },
                )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            // Back from the offer or from the page of the store: what the server knows may have changed.
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onReturned() }
            SubscriptionScreen(
                state = state,
                actions =
                    SubscriptionActions(
                        onBack = { navController.popBackStackIfSafe() },
                        // Cancelling, resuming and changing the plan happen on the page of the store: nothing is cancelled in the app.
                        onManage = { source ->
                            MiffPlusProducts
                                .manageUrlFor(
                                    source,
                                    BuildConfig.APPLICATION_ID,
                                )?.let { LegalLinks.open(context, it) }
                        },
                        onOffer = { navController.open(PlacePaywallRoute.of(PaywallReason.SUBSCRIPTION)) },
                        onRefresh = if (premium != null) viewModel::refresh else null,
                        onRetry = viewModel::load,
                    ),
            )
        }
        composable<MyInfoRoute> {
            val viewModel: MyInfoViewModel =
                viewModel(
                    key = "my-info-$scopeKey",
                    factory =
                        viewModelFactory {
                            initializer {
                                MyInfoViewModel(
                                    session = session,
                                    repository = container.myProfiles,
                                    current = container.currentProfile,
                                    avatars = container.avatarCodec,
                                    network = container.networkMonitor,
                                    deviceRegion = { Locale.getDefault().country.takeIf { it.isNotBlank() } },
                                )
                            }
                        },
                )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            MyInfoScreen(
                state = state,
                onBack = { navController.popBackStackIfSafe() },
                onRetry = viewModel::retry,
                onFirstNameChanged = viewModel::onFirstNameChanged,
                onLastNameChanged = viewModel::onLastNameChanged,
                onCountrySelected = viewModel::onCountrySelected,
                onPhoneChanged = viewModel::onPhoneChanged,
                onPhoneFocusLost = viewModel::onPhoneFocusLost,
                onPhotoChosen = viewModel::onPhotoChosen,
                onRemovePhoto = viewModel::onRemovePhoto,
                onCameraUnavailable = viewModel::onCameraUnavailable,
                onCropChanged = viewModel::onCropChanged,
                onCropConfirm = viewModel::onCropConfirmed,
                onCropCancel = viewModel::onCropCancelled,
                onSave = viewModel::onSave,
            )
        }
        sharedSettingsRoutes(container, navController, scopeKey)
        // NOTIF-2A / NOTIF-6A: only in the full Settings (a person with no Miff has nothing to be notified of).
        notificationRoutes(container, navController, scopeKey)
        composable<LanguageRoute> {
            val viewModel: LanguageViewModel =
                viewModel(factory = viewModelFactory { initializer { LanguageViewModel(container.languageStore) } })
            val selected by viewModel.selected.collectAsStateWithLifecycle()
            LanguageScreen(
                selected = selected,
                onBack = { navController.popBackStackIfSafe() },
                onSelect = viewModel::onSelect,
            )
        }
        miffEntryRoutes(
            container = container,
            navController = navController,
            onCreated = { navController.popBackStackIfSafe() },
            onJoined = { navController.popBackStackIfSafe() },
            onOpenExisting = { miffId ->
                navController.navigate(MiffRoute(miffId)) {
                    popUpTo<JoinMiffRoute> { inclusive = true }
                    launchSingleTop = true
                }
            },
        )
        miffScreenRoute(container, navController)
        placeRoutes(container, navController)
    }
}

/**
 * A (information, with the confirmation dialog B) then C (re-authentication) of the deletion of the account (AUTH-5, criteria SC1 to SC14).
 * Nothing is written on these screens; the controller only starts after a successful re-authentication, and then replaces the whole
 * Settings navigation with the deletion screens (see [com.tomessa.miff.ui.navigation.AppRoot]).
 */
internal fun NavGraphBuilder.deleteAccountRoutes(
    container: AppContainer,
    navController: NavHostController,
    scopeKey: String,
) {
    composable<DeleteAccountRoute> {
        val context = LocalContext.current
        val viewModel: DeleteAccountInfoViewModel =
            viewModel(
                key = "delete-account-info-$scopeKey",
                factory =
                    viewModelFactory {
                        initializer {
                            DeleteAccountInfoViewModel(
                                procedure = container.accountDeletionProcedure,
                                currentUid = { container.authGateway.currentUid },
                                network = container.networkMonitor,
                                appleLinked = SignInProvider.APPLE in container.authGateway.linkedProviders(),
                            )
                        }
                    },
            )
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        DeleteAccountInfoScreen(
            state = state,
            onBack = { navController.popBackStackIfSafe() },
            onContinue = viewModel::onContinue,
            onRetry = viewModel::load,
            onContact = { ExternalLinks.contactSupport(context) },
            onKeep = viewModel::onKeep,
            onConfirm = { if (viewModel.onConfirm()) navController.open(DeleteAccountVerifyRoute) },
            // AUTH-5b, "Prévenir mes proches" (decision QM9): the share sheet only; nothing is sent by the app, the deletion does not move.
            onWarn = { miffName ->
                if (miffName !=
                    null
                ) {
                    MiffSharing.shareClosingNotice(context, miffName)
                } else {
                    MiffSharing.shareClosingNoticeGeneric(context)
                }
            },
        )
    }
    composable<DeleteAccountVerifyRoute> {
        val context = LocalContext.current
        val googleSource = remember(context) { googleSourceFor(context) }
        val viewModel: DeleteReauthViewModel =
            viewModel(
                key = "delete-account-verify-$scopeKey",
                factory =
                    viewModelFactory {
                        initializer {
                            DeleteReauthViewModel(
                                gateway = container.authGateway,
                                network = container.networkMonitor,
                                last = false,
                                // The ONLY way the deletion starts: after Firebase accepted the proof of identity.
                                onVerified = container.accountDeletion::start,
                            )
                        }
                    },
            )
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        DeleteAccountReauthScreen(
            state = state,
            onBack = { navController.popBackStackIfSafe() },
            onSubmitPassword = viewModel::submitPassword,
            onGoogle = { viewModel.submitGoogle(googleSource) },
            onForgotPassword = {
                // Leaves the deletion without losing anything (it has not started); the reset e-mail goes to the account's address.
                navController.open(PasswordResetRoute(container.authGateway.currentEmail().orEmpty()))
            },
            onCancelOrLater = { navController.popBackStackIfSafe() },
            onContact = { ExternalLinks.contactSupport(context) },
        )
    }
}

/** launchSingleTop: two quick taps open one screen, not two. */
private fun NavController.open(route: Any) = navigate(route) { launchSingleTop = true }

/** What the Update tab needs from the outside (UPDATE-1, UPDATE-2): its view model, the reader of the photo of the phone's camera application, the way to the agreement. */
class UpdateHost(
    val viewModel: UpdateViewModel,
    val avatarCodec: AvatarCodec,
    val onReviewAgreement: () -> Unit = {},
)

/**
 * The tabs and their bar. The tab in use is kept through a rotation; leaving a tab keeps its own state (scroll position, and
 * everything it remembers) for when the person comes back; tapping the tab already in use brings it back to the top. The bar
 * disappears while the keyboard is open.
 *
 * GLASS BAR (ticket TABBAR-GLASS, GlassTabBar.kt): [GlassTabHost] draws the tabs FULL SCREEN and the bar over them, at the bottom, so
 * that the content passes UNDER the frosted glass. The bar therefore no longer reserves its place: every tab that scrolls must keep a
 * bottom margin of the height of the bar, `.padding(bottom = LocalTabBarInset.current)` inside its scrolling column (the host measures
 * the bar and gives that height; it is 0 while the bar is hidden). Without it the last element of the tab stays hidden behind the
 * bar. TabBarContentMarginTest scrolls the Profile to its end and checks it; TabBarInsetRuleTest checks that the line is present.
 *
 * Safe areas (see ui/components/ScreenInsets.kt): the BAR keeps itself above the navigation bar (3 buttons or gestures); each
 * TAB keeps itself below the status bar with miffTopInsets() on its own root, so that it can draw its background (the gradient
 * of the Profile) under the status bar. This function must not consume insets it does not pad: it did once (Scaffold +
 * consumeWindowInsets), the status bar was "consumed" before the tabs could use it, and the Feed logo was drawn over the clock.
 *
 * KEYBOARD, if a text field is added to a tab one day: the tab content has no margin for the keyboard (its bottom margin is only
 * the height of the bar, 0 while the bar is hidden), and while the keyboard is open the bar is removed, so nothing would keep the
 * field above the keyboard. The tab will then have to handle
 * the keyboard itself (through ScreenInsets.kt, e.g. a new modifier there that covers the ime), with a test in
 * ScreenInsetsTest that sends a keyboard to that tab. No tab has a text field today.
 */
@Composable
fun MainTabs(
    tabBar: TabBarConfig,
    profileState: ProfileTabUiState,
    onOpenMyInfo: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetryProfile: () -> Unit,
    miffs: DirectoryState,
    onRetryMiffs: () -> Unit,
    onSelectMiff: (String) -> Unit,
    onCreateMiff: () -> Unit,
    onJoinMiff: () -> Unit,
    /** A free account that already has a Miff asked for another one from the selector of the Feed: the offer opens (decision of the PM, 2026-11-08). */
    onMiffOffer: () -> Unit = {},
    onOpenMiff: (String) -> Unit,
    /** COULEURS-1: the bubble of the Feed opens the page "Les couleurs de ta Miff" (a pushed screen, without the tab bar). */
    onOpenColors: () -> Unit = {},
    agreement: AgreementUi = AgreementUi(),
    feed: FeedHost = FeedHost(),
    placesContent: @Composable () -> Unit = {},
    /** The card "Répartition de ton temps" of the Profile tab, between the carousel and the places (docs/tickets/profil-repartition-temps.md). */
    timeShareContent: @Composable () -> Unit = {},
    travelContent: @Composable () -> Unit = {},
    update: UpdateHost? = null,
    /** ALERTE « Je suis en danger »: the banner above the bar, the hold on the Update, the screen of the call. Null while the function is switched off (BuildConfig.ALERT_DANGER). */
    alert: AlertHost? = null,
    /** A tap on a line of the centre of notifications asks for the Feed or the Update from outside (NOTIF-6A). */
    tabRequests: TabRequests? = null,
    /** The carousel of Miffs of the Profile tab (decision of the PM, 2026-11-10). */
    profileMiffs: MiffCarouselHost = MiffCarouselHost(),
    /** The screen of a Miff is opened from its card of the Profile tab: its faces are read again at the next appearance of the card. */
    onProfileMiffOpened: (String) -> Unit = {},
    review: ReviewHost? = null,
    /** The lost-access message is over everything (MainShell): the review window waits for it to be acknowledged. */
    lostAccessNoticeOpen: Boolean = false,
    /** The pop-in "Pas de connexion" of the Profile tab (the Feed's one is in [feed]); its `observe` lives while the tab is on screen. */
    profileConnection: ConnectionHost = ConnectionHost(),
    /** A window of the Travel card (the day picker or its confirmation) is open on the Profile tab: the pop-in "Pas de connexion" waits (never two windows). */
    travelWindowOpen: Boolean = false,
    /** A request to add a place waits for the creator in the list of places of the Profile (ticket LIEU-REQ-C): a dot on the Profile tab until the list is seen. */
    profileDot: Boolean = false,
    /** The periodic offer (docs/tickets/paywall-periodique.md): null in a screen test that does not need it. */
    periodicPaywall: PeriodicPaywallHost? = null,
    /** The line of the centre of notifications about a loved one's alert is still unread. */
    lovedOneAlertLineUnread: Boolean = false,
    /** False when the offer could not show its prices (the real purchase is on in this build and the phone is offline). */
    offerReachable: Boolean = true,
    /** PREM-FIN: the banner of the end of the subscription on the Feed and the Profile (docs/tickets/prem-fin-v2.md); null in a screen test that does not need it. */
    premFin: PremFinBannerHost? = null,
) {
    var selected by rememberSaveable { mutableStateOf(MainTab.FEED) }
    // Never two windows at once (docs/tickets/pop-ins-avis.md, C5): the pop-in "Pas de connexion" waits for the lost-access message, the review window and the
    // windows of the Travel card; the review window, for its part, waits for the pop-in (see ReviewSituation.messageOpen).
    val reviewStage by (
        review?.viewModel?.stage ?: remember {
            MutableStateFlow<ReviewStage>(ReviewStage.Hidden)
        }
    ).collectAsStateWithLifecycle()
    val popInSuppressed = lostAccessNoticeOpen || reviewStage != ReviewStage.Hidden || travelWindowOpen
    // The tab the person came from: the back gesture leaves the Update for it (design 9: "retour système = onglet précédent").
    var previous by rememberSaveable { mutableStateOf(MainTab.FEED) }
    var scrollToTop by rememberSaveable { mutableIntStateOf(0) }
    val holder = rememberSaveableStateHolder()
    val keyboardOpen = miffKeyboardVisible()
    // The dark glass is only for the viewfinder and the preview (dark backgrounds); the pop-ins of the Update are light (see glassVariantFor).
    val stageFlow =
        remember(update?.viewModel) {
            update?.viewModel?.stage
                ?: MutableStateFlow<UpdateStage>(UpdateStage.Idle)
        }
    val updateStage by stageFlow.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val feedContent = (feed.state as? FeedUiState.Ready)?.content
    // D19: the dot of the central button, the ring of my photo and the bubble follow the Miff shown by the Feed (one listener, no reading more).
    val myLevel = feedContent?.myLevel ?: StatusLevel.NEUTRAL
    val ready = miffs as? DirectoryState.Ready
    // ALERTE: my alert (in ANY Miff) as the controller holds it. While it is in progress the bubble of encouragement, the countdown and the reminders say nothing (never two messages that contradict each other).
    val alertVm = alert?.viewModel
    val alertState by (
        alertVm?.alert ?: remember {
            MutableStateFlow<MyAlert>(
                MyAlert.None,
            )
        }
    ).collectAsStateWithLifecycle()
    val alertHintDone by (alertVm?.hintDone ?: remember { MutableStateFlow(true) }).collectAsStateWithLifecycle()
    val alertActive = alertState !is MyAlert.None
    // PREM-FIN: the banner of the end of the subscription gives way to an alert of danger (mine, or a loved one's on the Feed) and comes back when it is over.
    val premFinState by (
        premFin?.controller?.state ?: remember { MutableStateFlow(PremFinState()) }
    ).collectAsStateWithLifecycle()
    val premFinPhase =
        premFinBannerPhase(
            premFinState,
            alertShown =
                alertActive || feedContent?.cards?.any { it.alertActive } == true,
        )
    val premFinBanner: (@Composable () -> Unit)? =
        if (premFin != null && premFinPhase != null) {
            { PremFinBannerContent(premFin, premFinPhase) }
        } else {
            null
        }
    val prompt = if (alertActive) PromptLevel.NONE else (feedContent?.myPrompt ?: PromptLevel.NONE)

    // The name of a Miff, or null while it is not known (the directory is not read yet after a relaunch): the screens then say "ta Miff", never an empty space (review of #275, m9).
    fun miffNameOf(id: String?): String? =
        ready
            ?.miffs
            ?.firstOrNull { it.id == id }
            ?.name
            ?.takeIf { it.isNotBlank() }
    val alertResources = LocalResources.current

    fun alreadyActiveText(name: String?): String =
        if (name != null) {
            alertResources.getString(R.string.alert_already_active, name)
        } else {
            alertResources.getString(R.string.alert_already_active_no_name)
        }
    var endConfirmOpen by remember { mutableStateOf(false) }
    // Sharing stopped: the Update shows no viewfinder (and asks no permission). Known for sure with ONE Miff; with several (Premium) the publication says it.
    val sharingStopped = feedContent?.myLabel == StateLabel.SharingStopped && (ready?.miffs?.size ?: 0) == 1

    fun select(tab: MainTab) {
        if (tab != selected) previous = selected
        selected = tab
    }
    if (tabRequests != null) {
        val requested by tabRequests.pending.collectAsStateWithLifecycle()
        LaunchedEffect(requested) {
            requested?.let {
                select(it)
                tabRequests.consume(it)
            }
        }
    }
    BackHandler(enabled = selected == MainTab.UPDATE) {
        selected =
            if (previous == MainTab.UPDATE) MainTab.FEED else previous
    }
    // The photo of the update that expired (24 h) is removed from the database by its author, at the launch and at each return to the foreground.
    val updateModel = update?.viewModel
    val directoryReady = ready != null
    LaunchedEffect(updateModel, directoryReady, feedContent?.myPhoto) {
        if (directoryReady) updateModel?.cleanUpExpiredPhoto(feedContent?.myPhoto)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (directoryReady) updateModel?.cleanUpExpiredPhoto(feedContent?.myPhoto)
    }
    var confirmation by remember { mutableStateOf<String?>(null) }
    val publishedText = stringResource(R.string.update_published)
    LaunchedEffect(updateModel) {
        updateModel?.events?.collect { event ->
            if (event is UpdateEvent.Published) {
                // Back to the Feed, where my card now shows the photo; a calm message without sound or vibration, gone after 3 s.
                selected = MainTab.FEED
                confirmation = publishedText
                // ALERTE: a first publication after the delivery ends the blue bubble of the onboarding (ticket 7.1, AD8).
                alertVm?.onHintDone()
            }
        }
    }
    LaunchedEffect(confirmation) {
        if (confirmation != null) {
            delay(CONFIRMATION_MILLIS)
            confirmation = null
        }
    }
    var bubbleHeightPx by remember { mutableIntStateOf(0) }
    val bubbleShown = prompt != PromptLevel.NONE && selected != MainTab.UPDATE && !keyboardOpen
    // ALERTE: the banner is on EVERY tab (the viewfinder of the Update included), above the bar, except over the preview of a photo being published (ticket 7.4) and while the keyboard is open.
    val bannerShown =
        alertVm != null && alertActive && !keyboardOpen &&
            !(selected == MainTab.UPDATE && updateStage is UpdateStage.Preview)
    var bannerHeightPx by remember { mutableIntStateOf(0) }
    val bannerInset = if (bannerShown) with(density) { bannerHeightPx.toDp() } + Spacing.s else 0.dp
    val overlayPadding = (if (bubbleShown) with(density) { bubbleHeightPx.toDp() } + Spacing.s else 0.dp) + bannerInset
    if (alertVm != null) {
        // The pointer of the phone, the clock of 7 days, the check at each return to the front, the Miffs that are still mine.
        // Only a list the server confirmed may end an alert whose Miff is missing from it (a list from the cache, or a transient one, never does: review of #275, m8).
        AlertLifecycle(alertVm, ready?.miffs?.map { it.id }.orEmpty())
        LaunchedEffect(alertVm) {
            alertVm.events.collect { event ->
                when (event) {
                    is AlertEvent.Ended -> {
                        val name = miffNameOf(event.miffId)
                        confirmation =
                            if (name != null) {
                                alertResources.getString(R.string.alert_ended_notice, name)
                            } else {
                                alertResources.getString(R.string.alert_ended_notice_no_name)
                            }
                    }

                    AlertEvent.EndNotSent -> {
                        confirmation = alertResources.getString(R.string.alert_end_not_sent)
                    }

                    is AlertEvent.NotSent -> {}
                }
            }
        }
        val originId = alertState.miffId
        if (endConfirmOpen && alertState is MyAlert.Active && originId != null) {
            AlertEndConfirmDialog(
                miffName = miffNameOf(originId),
                onConfirm = {
                    endConfirmOpen = false
                    alertVm.onEndRequested()
                },
                onCancel = { endConfirmOpen = false },
            )
        }
    }
    // TABBAR-GLASS: the tabs fill the screen and pass UNDER the glass bar (GlassTabBar.kt); each tab keeps a bottom margin (LocalTabBarInset).
    GlassTabHost(
        variant = glassVariantFor(selected == MainTab.UPDATE, updateStage),
        barVisible = !keyboardOpen,
        bar = { glass ->
            MainTabBar(
                config = tabBar,
                selected = selected,
                onSelect = { tab ->
                    if (tab == selected) scrollToTop++ else select(tab)
                },
                modifier = Modifier.miffBottomInsets(),
                glass = glass,
                updateStatus = myLevel,
                profileDot = profileDot,
            )
        },
        // The bubble and the calm message are drawn OVER the tabs but OUTSIDE what the glass records: otherwise their colour was blurred into the top of the bar
        // (a lighter patch at the middle of it, which came and went with the bubble). Measured by the host WITH the safe area under the bar: the bubble sits
        // just above the card of the bar (its own 4 dp of air included).
        overlay = {
            UpdateBottomLayer(
                barInset = LocalTabBarInset.current,
                prompt = if (bubbleShown) prompt else PromptLevel.NONE,
                confirmation = confirmation,
                maxBodyHeight = (LocalConfiguration.current.screenHeightDp * BUBBLE_MAX_SCREEN_SHARE).dp,
                onBubbleHeight = { bubbleHeightPx = it },
                modifier = Modifier.align(Alignment.BottomCenter),
                banner =
                    if (bannerShown && alertVm != null) {
                        {
                            val originId = alertState.miffId.orEmpty()
                            val originName = miffNameOf(originId)
                            AlertBanner(
                                alert = alertState,
                                miffName = originName,
                                onRetry = alertVm::onRetry,
                                // The cross: the sending that is waiting or refused is given up (the server is asked before the pointer is erased).
                                onClose = alertVm::onCancelPending,
                                // "Voir la Miff {nom}" names the Miff of origin (the title of the banner no longer does): it is offered when the Feed shows ANOTHER Miff, and as soon as the
                                // person has several Miffs, so that she always sees which circle was alerted (decision of the coordinator, review of #306: less risk of a false feeling of safety).
                                showSeeMiff = shouldOfferSeeMiff(ready?.miffs?.size ?: 0, ready?.activeId, originId),
                                onCall = { alert?.let { it.onOpenSent(originId, false, false) } },
                                onSeeMiff = {
                                    onSelectMiff(originId)
                                    select(MainTab.FEED)
                                },
                                onEndRequested = { alertVm.onEndRequested() },
                                onEndAccessible = { endConfirmOpen = true },
                                modifier =
                                    Modifier
                                        .padding(horizontal = Spacing.m)
                                        .padding(bottom = Spacing.s)
                                        .onSizeChanged { bannerHeightPx = it.height },
                            )
                        }
                    } else {
                        null
                    },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            holder.SaveableStateProvider(selected) {
                Box(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(
                        LocalBottomOverlayPadding provides overlayPadding,
                        LocalPhotoReader provides feed.photos,
                    ) {
                        when (selected) {
                            MainTab.FEED -> {
                                // The listeners of the Feed live only while this tab is the one in use AND the app is in the foreground.
                                val lifecycleOwner = LocalLifecycleOwner.current
                                val observeFeed by rememberUpdatedState(feed.observe)
                                LaunchedEffect(lifecycleOwner) {
                                    lifecycleOwner.lifecycle.repeatOnLifecycle(
                                        Lifecycle.State.STARTED,
                                    ) { observeFeed() }
                                }
                                val actions =
                                    rememberSystemFeedActions(
                                        FeedActions(
                                            onOpenProfile = { select(MainTab.PROFILE) },
                                            onLocate = feed.onLocate,
                                            onLocateDismissed = feed.onLocateDismissed,
                                            onResumeSharing = onOpenMiff,
                                            onRetryFeed = feed.onRetry,
                                            onRefresh = feed.onRefresh,
                                            onOpenColors = onOpenColors,
                                            // COUNTDOWN-A: the SAME way as the central button of the bar (the Update tab; the back gesture comes back here).
                                            onOpenUpdate = { if (update != null) select(MainTab.UPDATE) },
                                        ),
                                    )
                                FeedScreen(
                                    state = miffs,
                                    scrollToTopSignal = scrollToTop,
                                    onRetry = onRetryMiffs,
                                    onSelect = onSelectMiff,
                                    onCreate = onCreateMiff,
                                    onJoin = onJoinMiff,
                                    onMiffOffer = onMiffOffer,
                                    agreement = agreement,
                                    feed = feed.state,
                                    locate = feed.locate,
                                    refreshing = feed.refreshing,
                                    popIn = feed.connection,
                                    popInSuppressed = popInSuppressed,
                                    me = feed.me,
                                    actions = actions,
                                    notifications = feed.notifications,
                                    premFinBanner = premFinBanner,
                                )
                            }

                            MainTab.PROFILE -> {
                                // The watch of the pop-in "Pas de connexion" lives only while this tab is the one in use AND the app is in the foreground.
                                val lifecycleOwner = LocalLifecycleOwner.current
                                val observeProfile by rememberUpdatedState(profileConnection.observe)
                                LaunchedEffect(lifecycleOwner) {
                                    lifecycleOwner.lifecycle.repeatOnLifecycle(
                                        Lifecycle.State.STARTED,
                                    ) { observeProfile?.invoke() }
                                }
                                // COUNTDOWN-A: the encart of the countdown comes from the statuses the Feed reads, and the Feed only listens while it is the tab in use: the Profile
                                // keeps the SAME listeners (no new reading) while it is shown, so that the encart never tells what is no longer true (an update just published, an
                                // arrival in a place of trust noticed while the Profile is open).
                                val observeForProfile by rememberUpdatedState(feed.observeForProfile)
                                LaunchedEffect(lifecycleOwner) {
                                    lifecycleOwner.lifecycle.repeatOnLifecycle(
                                        Lifecycle.State.STARTED,
                                    ) { observeForProfile() }
                                }
                                ProfileTabScreen(
                                    state = profileState,
                                    scrollToTopSignal = scrollToTop,
                                    onOpenMyInfo = onOpenMyInfo,
                                    onOpenSettings = onOpenSettings,
                                    onRetry = onRetryProfile,
                                    miffs = miffs,
                                    onOpenMiff = { id ->
                                        onProfileMiffOpened(id)
                                        onOpenMiff(id)
                                    },
                                    carousel = profileMiffs,
                                    timeShareContent = timeShareContent,
                                    placesContent = placesContent,
                                    popIn = profileConnection,
                                    popInSuppressed = popInSuppressed,
                                    travelContent = travelContent,
                                    premFinBanner = premFinBanner,
                                    countdownContent = {
                                        OrangeCountdownSlot(
                                            anchor = if (alertActive) null else feedContent?.myCountdown,
                                            onOpenUpdate = { if (update != null) select(MainTab.UPDATE) },
                                            padding = PaddingValues(bottom = Spacing.l),
                                        )
                                    },
                                )
                            }

                            MainTab.UPDATE -> {
                                if (update != null) {
                                    UpdateTab(
                                        viewModel = update.viewModel,
                                        avatarCodec = update.avatarCodec,
                                        sharingStopped = sharingStopped,
                                        miffCount = ready?.miffs?.size ?: 1,
                                        alert =
                                            if (alert != null && alertVm != null) {
                                                AlertUpdateHooks(
                                                    hintVisible = !alertHintDone,
                                                    onHintDone = alertVm::onHintDone,
                                                    targetMiffName = ready?.activeId?.let(::miffNameOf),
                                                    several = (ready?.miffs?.size ?: 1) > 1,
                                                    // A name that is not known yet is "" (the sentence then says "Une alerte est déjà en cours.").
                                                    // Only an alert that is REALLY on its way or sent forbids a second hold: a refused one, the daily limit, a question to answer do not
                                                    // (the person may start again; review of #275 v2, 7).
                                                    activeAlertMiffName =
                                                        alertState.miffId
                                                            ?.takeIf {
                                                                val sending = alertState as? MyAlert.Sending
                                                                sending == null ||
                                                                    sending.step == SendStep.SENDING ||
                                                                    sending.step == SendStep.WAITING_NETWORK
                                                            }?.let { miffNameOf(it).orEmpty() },
                                                    bannerInset = bannerInset,
                                                    onTrigger = {
                                                        val origin = ready?.activeId
                                                        if (origin == null) {
                                                            // The Miffs are not known (yet): nothing can be sent, but the 5 seconds were held in the stress: the emergency numbers
                                                            // and a calm sentence, never nothing (review of #275, M3a).
                                                            alert.onOpenSent("", false, true)
                                                        } else if (feedContent?.myLabel == StateLabel.SharingStopped) {
                                                            // I do not share with that Miff: nothing leaves, the calm screen offers to resume and the emergency numbers (ticket 12.2).
                                                            alert.onOpenSent(origin, true, false)
                                                        } else {
                                                            when (val result = alertVm.onTriggered(origin)) {
                                                                TriggerResult.Started -> {
                                                                    alert.onOpenSent(origin, false, false)
                                                                }

                                                                is TriggerResult.AlreadyActive -> {
                                                                    confirmation =
                                                                        alreadyActiveText(miffNameOf(result.miffId))
                                                                }

                                                                TriggerResult.NotSignedIn -> {}
                                                            }
                                                        }
                                                    },
                                                    onAlreadyActive = { name ->
                                                        confirmation =
                                                            alreadyActiveText(name.takeIf { it.isNotBlank() })
                                                    },
                                                    // From the screens where the viewfinder (so the gesture) is not there: the emergency numbers (review of #275, M3b).
                                                    onOpenEmergency = { stopped ->
                                                        val origin = ready?.activeId
                                                        if (stopped && origin != null) {
                                                            alert.onOpenSent(origin, true, false)
                                                        } else {
                                                            alert.onOpenSent("", false, true)
                                                        }
                                                    },
                                                )
                                            } else {
                                                null
                                            },
                                        actions =
                                            UpdateActions(
                                                onClose = { selected = MainTab.FEED },
                                                onResumeSharing = {
                                                    selected = MainTab.FEED
                                                    ready?.activeId?.let(onOpenMiff)
                                                },
                                                onReviewAgreement = {
                                                    selected = MainTab.FEED
                                                    update.onReviewAgreement()
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    // A message of the app is on screen or waits for the person (shared by the review window and the periodic offer: neither covers it nor hides it).
    val blockingMessageOpen =
        ReviewSituation.messageOpen(
            lostAccessNotice = lostAccessNoticeOpen,
            connectionPopInOpen = feed.connection.state.popInVisible || profileConnection.state.popInVisible,
            awaitingAgreement = agreement.waiting.isNotEmpty(),
            locateSheetOpen = feed.locate != LocateUiState.Idle,
            myLabel = feedContent?.myLabel,
        )
    // The review window sits over the tabs and their bar. The condition on the build flag is a constant: in a release build the whole call is removed.
    if (BuildConfig.REVIEW_PROMPT && review != null) {
        ReviewPromptHost(
            host = review,
            situation =
                ReviewSituation(
                    hasMiff = ready?.miffs?.isNotEmpty() == true,
                    friendStatusSeen = ReviewSituation.friendStatusSeen(feedContent),
                    updateScreenOpen = selected == MainTab.UPDATE,
                    keyboardOpen = keyboardOpen,
                    blockingMessageOpen = blockingMessageOpen,
                ),
        )
    }
    // The periodic offer (docs/tickets/paywall-periodique.md, PAY-PER-A): ON in every build (decision of the PM, 2026-11-25). It draws nothing itself: once every condition holds it opens the single
    // offer route. "Tabs in front" = this entry is RESUMED: nothing pushed over it (a form, the Settings, the offer), no window of the system, the app in the foreground.
    if (periodicPaywall != null) {
        val tabsState by LocalLifecycleOwner.current.lifecycle.currentStateFlow
            .collectAsState()
        PeriodicPaywallWatcher(
            host = periodicPaywall,
            situation =
                PeriodicPaywallSituation(
                    miffPlus = ready?.premiumOrNull,
                    tabsInFront = tabsState == Lifecycle.State.RESUMED,
                    updateScreenOpen = selected == MainTab.UPDATE,
                    keyboardOpen = keyboardOpen,
                    // The review window is NOT here: it tells it is open itself (OverlayPresent), one signal for it.
                    messageOpen = blockingMessageOpen || travelWindowOpen,
                    ownAlertInProgress = alertActive,
                    lovedOneAlertUnseen =
                        lovedOneAlertLineUnread || feedContent?.cards?.any { it.alertActive } == true,
                    offerReachable = offerReachable,
                    // PREM-FIN: while the end of the subscription is being read the offer waits (it never comes in a session where the banner is shown).
                    premFinReading = premFinState.reading,
                ),
        )
    }
}

private const val CONFIRMATION_MILLIS = 3_000L

/** The bubble takes 40 % of the screen at the most (design 4.3). */
private const val BUBBLE_MAX_SCREEN_SHARE = 0.4f

/**
 * The settings screens that do not depend on the tabs, shared by the full Settings (MainShell) and the RESTRICTED Settings of a person with no
 * Miff yet ([restrictedSettingsRoutes]): Mon compte (and from it the deletion of the account, AUTH-5, and the reset e-mail), Confidentialité
 * (and its help for the phones that stop the apps). One implementation, two hosts: nothing is duplicated.
 */
internal fun NavGraphBuilder.sharedSettingsRoutes(
    container: AppContainer,
    navController: NavHostController,
    scopeKey: String,
    /** False in the RESTRICTED Settings (no Miff): "À propos et aide" then leaves out "Si les rappels n'arrivent pas" (decision Q1). */
    showRemindersHelp: Boolean = true,
) {
    val session = container.sessionManager
    composable<AccountRoute> {
        val viewModel: AccountViewModel =
            viewModel(
                key = "account-$scopeKey",
                factory =
                    viewModelFactory {
                        initializer {
                            AccountViewModel(
                                email = container.authGateway.currentEmail(),
                                signIn = container.authGateway.accountSignIn(),
                                signOut = session::signOut,
                                passwordReset = container.passwordResetGateway,
                                network = container.networkMonitor,
                                cooldown = container.passwordResetCooldown,
                                nowMillis = SystemClock::elapsedRealtime,
                            )
                        }
                    },
            )
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        AccountScreen(
            state = state,
            onBack = { navController.popBackStackIfSafe() },
            onChangePassword = viewModel::onChangePasswordRequested,
            onSignOutRequested = viewModel::onSignOutRequested,
            onSignOutConfirmed = viewModel::onSignOutConfirmed,
            onSignOutCancelled = viewModel::onSignOutCancelled,
            onDeleteRequested = { navController.open(DeleteAccountRoute) },
        )
    }
    deleteAccountRoutes(container, navController, scopeKey)
    passwordResetRoute(container, navController)
    composable<PrivacyRoute> {
        val viewModel: PrivacyViewModel =
            viewModel(
                key = "privacy-$scopeKey",
                factory =
                    viewModelFactory {
                        initializer {
                            PrivacyViewModel(
                                privacy = container.privacySettings,
                                withdrawals = container.consentWithdrawals,
                                session = session,
                                network = container.networkMonitor,
                                presenceLog = container.presenceLog,
                            )
                        }
                    },
            )
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val location = rememberLocationPrivacy(container)
        PrivacyScreen(
            state = state,
            onBack = { navController.popBackStackIfSafe() },
            onAnalyticsToggled = viewModel::onAnalyticsToggled,
            onRetryWithdrawal = viewModel::onRetryWithdrawal,
            location = location,
            onReviewAgreement = container.awaitingAgreement::requestReview,
            onOpenDetectionHelp = { navController.open(DetectionHelpRoute) },
            notifications = rememberNotificationPermissionState(container),
            onEraseTimeHistory = viewModel::onEraseTimeHistory,
        )
    }
    composable<DetectionHelpRoute> {
        DetectionHelpScreen(onBack = { navController.popBackStackIfSafe() })
    }
    // "À propos et aide" (ticket reglages-a-propos.md): in the full Settings AND in the restricted ones, with the same screens.
    aboutRoutes(navController, showRemindersHelp)
}

/**
 * The RESTRICTED Settings of a person with no Miff yet (decision of the PM, 2026-11-07, which revises Q13: still no tab bar without a Miff,
 * but the account must be reachable). The list holds "Mon compte" and "Confidentialité" only (no "Mes informations", no "Langue"); every
 * screen behind it is the existing one ([sharedSettingsRoutes]). The way back is the simple one: the screen it was opened from.
 */
internal fun NavGraphBuilder.restrictedSettingsRoutes(
    container: AppContainer,
    navController: NavHostController,
    scopeKey: String,
) {
    restrictedSettingsListRoute(navController)
    sharedSettingsRoutes(container, navController, scopeKey, showRemindersHelp = false)
}

/**
 * The LIST of the restricted Settings: "Mon compte" and "Confidentialité" only (no "Mes informations", no "Langue"). Its own function so that
 * the navigation test builds the very same route as the app ([restrictedSettingsRoutes]).
 */
internal fun NavGraphBuilder.restrictedSettingsListRoute(navController: NavHostController) {
    composable<SettingsRoute> {
        SettingsScreen(
            onBack = { navController.popBackStackIfSafe() },
            onOpenMyInfo = null,
            onOpenAccount = { navController.open(AccountRoute) },
            onOpenLanguage = null,
            onOpenPrivacy = { navController.open(PrivacyRoute) },
            onOpenAbout = { navController.openAbout() },
        )
    }
}

/** The same launch-once navigation as the other hosts, for the entry of the restricted Settings. */
internal fun NavController.openSettings() = open(SettingsRoute)

/** The wait before the listener of the creator follows a new tracked Miff (the carousel is being swiped). */
private const val TRACK_DEBOUNCE_MILLIS = 400L

/**
 * The creator's side of the requests to add a place, wired to the tabs (ticket LIEU-REQ-C): tells the view model which Miff the Feed shows, keeps ONE listener
 * on the Miff the creator is told about while the app is in front, and says what happened after an answer. Draws nothing.
 */
@Composable
private fun RequestsHost(
    container: AppContainer,
    viewModel: ProfileRequestsViewModel,
    directory: DirectoryState,
    onPlacesAdded: () -> Unit,
    onPaywall: (PaywallReason) -> Unit,
) {
    val ready = directory as? DirectoryState.Ready
    val activeId = ready?.activeId
    val activeOwner = ready?.miffs?.firstOrNull { it.id == activeId }?.ownerUid
    LaunchedEffect(activeId, activeOwner) {
        viewModel.onActiveMiff(activeId, PlaceViewerRole.isCreator(activeOwner, container.authGateway.currentUid))
    }
    // ONE listener, on the Miff the creator is told about; it lives only while the app is in front (cancelled in the background, attached again on return).
    val tracked by viewModel.tracked.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(tracked) {
        val miffId = tracked ?: return@LaunchedEffect
        // Swiping through the carousel changes the tracked Miff at every card: the listener is attached only once the carousel has settled (a new value cancels this wait).
        delay(TRACK_DEBOUNCE_MILLIS)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.watch(miffId) }
    }
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RequestEvent.Accepted -> {
                    Toast
                        .makeText(
                            context,
                            resources.getString(R.string.place_request_accepted_toast, event.placeName),
                            Toast.LENGTH_SHORT,
                        ).show()
                    // The new place is in the list at once (criterion C3).
                    onPlacesAdded()
                }

                RequestEvent.Declined -> {
                    Toast.makeText(context, R.string.place_request_declined_toast, Toast.LENGTH_SHORT).show()
                }

                RequestEvent.Withdrawn -> {
                    Toast.makeText(context, R.string.place_request_withdrawn, Toast.LENGTH_SHORT).show()
                }

                is RequestEvent.NeedsPremium -> {
                    onPaywall(event.reason)
                }

                RequestEvent.SubscriptionUnknown -> {
                    Toast.makeText(context, R.string.place_request_subscription_unknown, Toast.LENGTH_LONG).show()
                }

                RequestEvent.Gone -> {
                    Toast.makeText(context, R.string.place_request_gone, Toast.LENGTH_LONG).show()
                }

                is RequestEvent.Failed -> {
                    Toast
                        .makeText(
                            context,
                            if (event.offline) R.string.miff_message_offline else R.string.miff_message_generic,
                            Toast.LENGTH_LONG,
                        ).show()
                }
            }
        }
    }
}
