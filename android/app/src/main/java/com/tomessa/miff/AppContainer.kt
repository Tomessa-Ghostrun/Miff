package com.tomessa.miff

import android.content.Context
import android.os.SystemClock
import com.google.firebase.firestore.FirebaseFirestore
import com.tomessa.miff.data.FirebaseAppCheckProbe
import com.tomessa.miff.data.account.AccountDataStore
import com.tomessa.miff.data.account.AccountDeletion
import com.tomessa.miff.data.account.AccountDeletionController
import com.tomessa.miff.data.account.AccountDeletionMarker
import com.tomessa.miff.data.account.AccountDeletionProcedure
import com.tomessa.miff.data.account.AccountMiffs
import com.tomessa.miff.data.account.AccountSession
import com.tomessa.miff.data.account.FirestoreAccountDataStore
import com.tomessa.miff.data.account.SharedPreferencesAccountDeletionMarker
import com.tomessa.miff.data.account.StoreAccountMiffs
import com.tomessa.miff.data.alert.AlertController
import com.tomessa.miff.data.alert.AlertGoneRelay
import com.tomessa.miff.data.alert.AlertLocalStore
import com.tomessa.miff.data.alert.AlertStore
import com.tomessa.miff.data.alert.FirestoreAlertStore
import com.tomessa.miff.data.alert.SharedPreferencesAlertLocalStore
import com.tomessa.miff.data.auth.AccountRepository
import com.tomessa.miff.data.auth.AndroidNetworkMonitor
import com.tomessa.miff.data.auth.AuthGateway
import com.tomessa.miff.data.auth.CachePurger
import com.tomessa.miff.data.auth.FirebaseAuthGateway
import com.tomessa.miff.data.auth.FirebasePasswordResetGateway
import com.tomessa.miff.data.auth.FirestoreAccountRepository
import com.tomessa.miff.data.auth.FirestoreCachePurger
import com.tomessa.miff.data.auth.FirestoreUserProfileRepository
import com.tomessa.miff.data.auth.NetworkMonitor
import com.tomessa.miff.data.auth.PasswordResetGateway
import com.tomessa.miff.data.auth.PendingConsentStore
import com.tomessa.miff.data.auth.SharedPreferencesPendingConsentStore
import com.tomessa.miff.data.auth.UserProfileRepository
import com.tomessa.miff.data.billing.BillingStack
import com.tomessa.miff.data.billing.BillingStacks
import com.tomessa.miff.data.billing.PremiumCoordinator
import com.tomessa.miff.data.feed.CachedPhotoReader
import com.tomessa.miff.data.feed.FeedRefresher
import com.tomessa.miff.data.feed.FirestoreCircleStatusReader
import com.tomessa.miff.data.feed.FirestoreFeedRefresher
import com.tomessa.miff.data.feed.FirestoreOwnPositionProbe
import com.tomessa.miff.data.feed.FirestorePhotoSource
import com.tomessa.miff.data.feed.FirestorePositionReader
import com.tomessa.miff.data.feed.FirestoreStatusObserver
import com.tomessa.miff.data.feed.OwnPositionResolver
import com.tomessa.miff.data.feed.PhotoCache
import com.tomessa.miff.data.feed.PhotoReader
import com.tomessa.miff.data.feed.PositionReader
import com.tomessa.miff.data.feed.PresenceRefresh
import com.tomessa.miff.data.feed.StatusObserver
import com.tomessa.miff.data.journal.FirestoreJournalGateway
import com.tomessa.miff.data.journal.FirestoreMemberFaceReader
import com.tomessa.miff.data.miff.AndroidLocationAccessProbe
import com.tomessa.miff.data.miff.AwaitingAgreement
import com.tomessa.miff.data.miff.ClarifyAskStore
import com.tomessa.miff.data.miff.ConsentRenewals
import com.tomessa.miff.data.miff.DirectoryState
import com.tomessa.miff.data.miff.FirestoreConsentRenewals
import com.tomessa.miff.data.miff.FirestoreMemberFacesReader
import com.tomessa.miff.data.miff.FirestoreMiffObserver
import com.tomessa.miff.data.miff.FirestoreMiffRepository
import com.tomessa.miff.data.miff.FirestoreMiffStore
import com.tomessa.miff.data.miff.FirestorePlacesReader
import com.tomessa.miff.data.miff.MemberFacesReader
import com.tomessa.miff.data.miff.MiffDeletion
import com.tomessa.miff.data.miff.MiffDeletionCoordinator
import com.tomessa.miff.data.miff.MiffDirectory
import com.tomessa.miff.data.miff.MiffRepository
import com.tomessa.miff.data.miff.MiffStore
import com.tomessa.miff.data.miff.PendingDeletionStore
import com.tomessa.miff.data.miff.PlacesReader
import com.tomessa.miff.data.miff.SharedPreferencesActiveMiffStore
import com.tomessa.miff.data.miff.SharedPreferencesClarifyAskStore
import com.tomessa.miff.data.miff.SharedPreferencesPendingDeletionStore
import com.tomessa.miff.data.notification.AndroidNotificationAlarms
import com.tomessa.miff.data.notification.AndroidNotificationPresenter
import com.tomessa.miff.data.notification.AndroidNotificationTray
import com.tomessa.miff.data.notification.AppVisibility
import com.tomessa.miff.data.notification.FeedNotificationLink
import com.tomessa.miff.data.notification.FeedVisitLink
import com.tomessa.miff.data.notification.JournalSyncReason
import com.tomessa.miff.data.notification.KnownMiffs
import com.tomessa.miff.data.notification.KnownMiffsKeeper
import com.tomessa.miff.data.notification.LastVisitTracker
import com.tomessa.miff.data.notification.MemberFaceDirectory
import com.tomessa.miff.data.notification.NotificationAuthorization
import com.tomessa.miff.data.notification.NotificationCenter
import com.tomessa.miff.data.notification.NotificationChannels
import com.tomessa.miff.data.notification.NotificationJournalSync
import com.tomessa.miff.data.notification.NotificationScheduler
import com.tomessa.miff.data.notification.NotificationSettings
import com.tomessa.miff.data.notification.NotificationTeardownSteps
import com.tomessa.miff.data.notification.NotificationTray
import com.tomessa.miff.data.notification.SharedPreferencesJournalCursorStore
import com.tomessa.miff.data.notification.SharedPreferencesKnownMiffs
import com.tomessa.miff.data.notification.SharedPreferencesLastVisitStore
import com.tomessa.miff.data.notification.SharedPreferencesNotificationCenterStore
import com.tomessa.miff.data.notification.SharedPreferencesNotificationLedger
import com.tomessa.miff.data.notification.SharedPreferencesNotificationPreferencesStore
import com.tomessa.miff.data.notification.SharedPreferencesPlanSnapshotStore
import com.tomessa.miff.data.notification.SharedPreferencesTravelEndStore
import com.tomessa.miff.data.onboarding.OnboardingFlags
import com.tomessa.miff.data.onboarding.ProfileDraftStore
import com.tomessa.miff.data.onboarding.SharedPreferencesProfileDraftStore
import com.tomessa.miff.data.onboarding.asTeardown
import com.tomessa.miff.data.paywall.SharedPreferencesPeriodicPaywallStore
import com.tomessa.miff.data.permission.AndroidDevicePermissions
import com.tomessa.miff.data.permission.DevicePermissions
import com.tomessa.miff.data.permission.NotificationAskStore
import com.tomessa.miff.data.permission.SharedPreferencesNotificationAskStore
import com.tomessa.miff.data.place.CachedAddressSearch
import com.tomessa.miff.data.place.FallbackAddressSearch
import com.tomessa.miff.data.place.FirestorePlaceRepository
import com.tomessa.miff.data.place.FirestorePlaceRequestRepository
import com.tomessa.miff.data.place.FirestorePlaceRequestStore
import com.tomessa.miff.data.place.FirestorePlaceStore
import com.tomessa.miff.data.place.GeoapifyAddressSearch
import com.tomessa.miff.data.place.MapTileCachePurger
import com.tomessa.miff.data.place.PhotonAddressSearch
import com.tomessa.miff.data.place.PlaceNotices
import com.tomessa.miff.data.place.PlaceRepository
import com.tomessa.miff.data.place.PlaceRequestRepository
import com.tomessa.miff.data.place.PlaceStore
import com.tomessa.miff.data.place.RequesterDirectory
import com.tomessa.miff.data.place.UrlConnectionFetcher
import com.tomessa.miff.data.premfin.FirestorePremFinStore
import com.tomessa.miff.data.premfin.PremFinController
import com.tomessa.miff.data.premfin.SharedPreferencesPremFinDismissalStore
import com.tomessa.miff.data.privacy.AnalyticsConsentRepository
import com.tomessa.miff.data.privacy.ConsentWithdrawals
import com.tomessa.miff.data.privacy.FirebaseAnalyticsSink
import com.tomessa.miff.data.privacy.FirebaseAnalyticsSwitch
import com.tomessa.miff.data.privacy.FirebaseCrashlyticsSwitch
import com.tomessa.miff.data.privacy.FirestoreAnalyticsConsentRepository
import com.tomessa.miff.data.privacy.PendingWithdrawals
import com.tomessa.miff.data.privacy.PrivacySettings
import com.tomessa.miff.data.privacy.SharedPreferencesBooleanStore
import com.tomessa.miff.data.privacy.SharedPreferencesWithdrawalStorage
import com.tomessa.miff.data.profile.AndroidAvatarCodec
import com.tomessa.miff.data.profile.AvatarCapture
import com.tomessa.miff.data.profile.CurrentProfile
import com.tomessa.miff.data.profile.FirestoreMyProfileRepository
import com.tomessa.miff.data.profile.HttpsGooglePhotoSource
import com.tomessa.miff.data.profile.MyProfileRepository
import com.tomessa.miff.data.push.FirebasePushTokenSource
import com.tomessa.miff.data.push.FirestoreDeviceTokenRegistry
import com.tomessa.miff.data.push.PushMessageHandler
import com.tomessa.miff.data.push.PushRegistrar
import com.tomessa.miff.data.push.SharedPreferencesPushLocalState
import com.tomessa.miff.data.review.ForegroundTicks
import com.tomessa.miff.data.review.ReviewStateStore
import com.tomessa.miff.data.review.SharedPreferencesReviewStateStore
import com.tomessa.miff.data.session.Clearance
import com.tomessa.miff.data.session.DeviceSession
import com.tomessa.miff.data.session.FirestoreSessionDocuments
import com.tomessa.miff.data.session.LocalDataEraser
import com.tomessa.miff.data.session.SessionManager
import com.tomessa.miff.data.session.SessionTeardown
import com.tomessa.miff.data.session.SharedPreferencesDeviceIdStore
import com.tomessa.miff.data.session.accountLocalDataErasers
import com.tomessa.miff.data.settings.AndroidLanguageStore
import com.tomessa.miff.data.settings.LanguageStore
import com.tomessa.miff.data.subscription.FirestoreSubscriptionStore
import com.tomessa.miff.data.subscription.SubscriptionRepository
import com.tomessa.miff.data.timeshare.EngineTimeShareTracking
import com.tomessa.miff.data.timeshare.SharedPreferencesPresenceLogStorage
import com.tomessa.miff.data.timeshare.SharedPreferencesTimeShareWindowStore
import com.tomessa.miff.data.timeshare.StoredPresenceLog
import com.tomessa.miff.data.timeshare.TimeShareTrackingSource
import com.tomessa.miff.data.timeshare.TimeShareWindowStore
import com.tomessa.miff.data.tracking.AlarmManagerTravelAlarm
import com.tomessa.miff.data.tracking.AndroidTrackingEnvironment
import com.tomessa.miff.data.tracking.ConnectivityNetworkWake
import com.tomessa.miff.data.tracking.DetectionJournals
import com.tomessa.miff.data.tracking.EngineTravelControl
import com.tomessa.miff.data.tracking.FirestoreTrackingStore
import com.tomessa.miff.data.tracking.FusedMovementUpdates
import com.tomessa.miff.data.tracking.FusedPhotoPositionSource
import com.tomessa.miff.data.tracking.FusedPositionSource
import com.tomessa.miff.data.tracking.LocalPublishedPositions
import com.tomessa.miff.data.tracking.PlayGeofenceArming
import com.tomessa.miff.data.tracking.PresenceListener
import com.tomessa.miff.data.tracking.SharedPreferencesTrackingLocalStore
import com.tomessa.miff.data.tracking.TrackingEngine
import com.tomessa.miff.data.tracking.TrackingEnvironment
import com.tomessa.miff.data.tracking.TravelControl
import com.tomessa.miff.data.update.FirestorePhotoStore
import com.tomessa.miff.data.update.PhotoCleaner
import com.tomessa.miff.data.update.PhotoStore
import com.tomessa.miff.data.update.PublishLedger
import com.tomessa.miff.data.update.SharedPreferencesPublishLedger
import com.tomessa.miff.data.update.UpdatePublisher
import com.tomessa.miff.domain.analytics.AnalyticsTracker
import com.tomessa.miff.domain.auth.ResendCooldown
import com.tomessa.miff.domain.auth.SignInProvider
import com.tomessa.miff.domain.miff.JoinAttemptLimiter
import com.tomessa.miff.domain.notification.CircleAlertKeys
import com.tomessa.miff.domain.notification.CircleNewsKeys
import com.tomessa.miff.domain.notification.SnapshotMember
import com.tomessa.miff.domain.notification.VisitState
import com.tomessa.miff.domain.paywall.MonotonicClock
import com.tomessa.miff.domain.paywall.PeriodicPaywallDefaults
import com.tomessa.miff.domain.paywall.PeriodicPaywallRules
import com.tomessa.miff.domain.profile.AvatarCodec
import com.tomessa.miff.domain.profile.GooglePhotoPrefill
import com.tomessa.miff.domain.push.DeviceAppVersion
import com.tomessa.miff.domain.timeshare.PresenceLog
import com.tomessa.miff.domain.tracking.DetectionJournal
import com.tomessa.miff.domain.tracking.Fix
import com.tomessa.miff.domain.tracking.PresenceValue
import com.tomessa.miff.startup.StartupTrace
import com.tomessa.miff.ui.main.TabRequests
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Hand-written dependency container (no Hilt/KSP: keeps the build light on an 8 GB workstation).
 * Created once by [MiffApplication]. Hilt can replace it if the graph grows (justify in the PR).
 *
 * EVERYTHING here is built on first use (`lazy`), not when the container is created: building it used to open several
 * private files and initialise Firebase Authentication, Analytics and Firestore on the main thread before the first
 * screen could even be created, which kept the system launch screen ("M" alone) up for longer. Now only what a moment
 * really needs is built at that moment; [MiffApplication] builds the rest on a background thread, in parallel.
 * Nothing depends on the order in which the members are first used (the graph has no cycle, `lazy` is thread-safe).
 */
class AppContainer(
    private val context: Context,
) {
    val privacySettings: PrivacySettings by lazy {
        StartupTrace.section("Miff.container.privacySettings") {
            PrivacySettings(
                store = SharedPreferencesBooleanStore(context),
                analytics = FirebaseAnalyticsSwitch(context),
                crashReports = FirebaseCrashlyticsSwitch(),
            )
        }
    }

    /** Writes the choice "statistics and crash reports" to the account (Settings > Confidentialité). */
    val analyticsConsents: AnalyticsConsentRepository by lazy { FirestoreAnalyticsConsentRepository() }

    val analyticsTracker: AnalyticsTracker by lazy {
        AnalyticsTracker(
            sink = FirebaseAnalyticsSink(context),
            isEnabled = { privacySettings.analyticsEnabled.value },
        )
    }

    val authGateway: AuthGateway by lazy { FirebaseAuthGateway() }

    val networkMonitor: NetworkMonitor by lazy { AndroidNetworkMonitor(context) }

    /**
     * Withdrawals of the statistics consent not yet recorded in the account (no network at the time): they keep the collection
     * off at every start and are recorded in the background as soon as the network is back (see [ConsentWithdrawals]).
     */
    val pendingWithdrawals: PendingWithdrawals by lazy {
        PendingWithdrawals(SharedPreferencesWithdrawalStorage(context), nowMillis = System::currentTimeMillis)
    }

    val consentWithdrawals: ConsentWithdrawals by lazy {
        ConsentWithdrawals(
            pending = pendingWithdrawals,
            consents = analyticsConsents,
            network = networkMonitor,
            currentUid = { authGateway.currentUid },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    }

    /** "Mot de passe oublié" (AUTH-2): the e-mail is sent by Firebase; the new password is chosen on the web page (AUTH-W). */
    val passwordResetGateway: PasswordResetGateway by lazy { FirebasePasswordResetGateway() }

    /** Pause between two sends of the reset e-mail, kept here so that leaving the screen does not give a free resend. */
    val passwordResetCooldown: ResendCooldown by lazy { ResendCooldown(nowMillis = SystemClock::elapsedRealtime) }

    /** Used by the profile steps of the Onboarding ticket (one confirmed write, see ProfileDocument). */
    val userProfiles: UserProfileRepository by lazy { FirestoreUserProfileRepository() }

    /** What the person typed in the profile steps, on the device only, erased once the server confirmed (ticket 6.2). */
    val profileDrafts: ProfileDraftStore by lazy { SharedPreferencesProfileDraftStore(context) }

    /** Photo of the profile: Photo Picker / camera of the system, square crop, JPEG without any metadata. */
    val avatarCodec: AvatarCodec by lazy { AndroidAvatarCodec(context) }

    /** The Google photo of the account, taken once at the profile step of a Google sign-up (HTTPS, Google hosts only, in memory). */
    val googlePhotoPrefill: GooglePhotoPrefill by lazy { GooglePhotoPrefill(HttpsGooglePhotoSource(), avatarCodec) }

    /** Reading and changing the profile once it exists (Settings > Mes informations). */
    val myProfiles: MyProfileRepository by lazy { FirestoreMyProfileRepository() }

    /** The profile of the person signed in, in memory for the session only (Profile tab, Mes informations). */
    val currentProfile: CurrentProfile by lazy {
        CurrentProfile(repository = myProfiles, currentUid = { authGateway.currentUid })
    }

    /** Language chosen in Settings (French, English, or the phone's), applied at once. */
    val languageStore: LanguageStore by lazy { AndroidLanguageStore(context) }

    /** Acceptance of the terms kept on the device between the sign-up and the creation of the profile. */
    val pendingConsent: PendingConsentStore by lazy { SharedPreferencesPendingConsentStore(context) }

    /** Session flags written to disk before returning: "returning user", "Firestore purge pending". */
    private val sessionFlags by lazy {
        SharedPreferencesBooleanStore(
            context,
            name = "miff_session",
            synchronous = true,
        )
    }

    val onboardingFlags: OnboardingFlags by lazy { OnboardingFlags(sessionFlags) }

    /** The returns of the app to the foreground, counted (read by the review window, which looks at its rules once per return). */
    val foregroundTicks: ForegroundTicks by lazy { ForegroundTicks() }

    /** What the review window remembers (three small values); erased at sign-out and with the account. Built on first use, even in a build without the window. */
    val reviewStateStore: ReviewStateStore by lazy { SharedPreferencesReviewStateStore(context) }

    val accountRepository: AccountRepository by lazy { FirestoreAccountRepository() }

    /** Local Firestore cache purge (sign-out, refusal of the panel, and loss of access to a Miff). One instance for all. */
    val cachePurger: CachePurger by lazy { FirestoreCachePurger(flags = sessionFlags) }

    /** The phone's own copy of the identifier of its session and the markers "replaced" / "closed" (private file): read by the session AND, without any network, by the notifications. */
    private val deviceIdStore: SharedPreferencesDeviceIdStore by lazy { SharedPreferencesDeviceIdStore(context) }

    /**
     * SESS-2, "un compte, un seul appareil": the session of this phone (identifier in a private file not backed up, document `users/{uid}/session/active`).
     * Used by the session manager (sign-in, launch, sign-out), by the detection engine and the Miff repository (nothing is written without it) and by the
     * deletion of a Miff. `onReplaced` only schedules the forced sign-out (the engine that may be calling must be able to release its lock).
     */
    val deviceSession: DeviceSession by lazy {
        DeviceSession(
            ids = deviceIdStore,
            documents = FirestoreSessionDocuments(),
            network = networkMonitor,
            currentUid = { authGateway.currentUid },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            onReplaced = { accountGone -> sessionManager.onDeviceReplaced(accountGone) },
        )
    }

    /**
     * Create, join, rename, stop / resume sharing, clean-up after a loss of access, live view of a Miff (Miff ticket).
     * Built on first use. Constructing it never reaches Firestore (the store and the observer take it through a function,
     * only called when a request is made), and every request comes from a screen shown after [MiffApplication.startSession]
     * has resolved the session, hence after the cache purge of a failed sign-out.
     */
    private val miffStore: MiffStore by lazy { FirestoreMiffStore() }

    val miffRepository: MiffRepository by lazy {
        FirestoreMiffRepository(
            store = miffStore,
            observer = FirestoreMiffObserver(),
            location = AndroidLocationAccessProbe(context),
            device = deviceSession,
            cache = cachePurger,
            onSharingChanged = { trackingLooksAgain(TrackingEngine.Reason.SHARING_CHANGED) },
            // REPRISE DU PARTAGE: the detection hears WHICH Miff was resumed (the status was deleted on stop and rewritten grey on resume), then looks again.
            onSharingResumed = { miffId -> trackingSharingResumed(miffId) },
            // AC-4: "this device is not recognized" is told apart from a refusal of the rules, only after a refusal.
            appCheck = FirebaseAppCheckProbe(),
            // Offline, the reads that check the server give up quickly (the Feed no longer waits 20 s per read with no network).
            online = { networkMonitor.isOnline() },
            // LIEU-REQ: leaving a Miff takes back the pending requests to add a place that the person made there (before the lot, never blocking it).
            beforeLeave = { uid, miffId -> placeRequestRepository.withdrawAllMine(uid, miffId) },
            // ALERTE « Je suis en danger »: the lots that stop the sharing, leave and remove also delete the alert of that Miff (only while the function is switched on).
            alertsEnabled = BuildConfig.ALERT_DANGER,
            onAlertGone = { miffId -> alertGoneRelay.miffGone(miffId) },
            // An automatic id of Firestore (20 characters), drawn on the phone: no network needed to draw it.
            newMiffId = {
                FirebaseFirestore
                    .getInstance()
                    .collection("miffs")
                    .document()
                    .id
            },
        )
    }

    /**
     * LOC-2a: what the phone says about the permissions of Miff (state only, never a position), the flag "notification screen already shown",
     * and the renewal of the consent of the members who share under an older text.
     */
    val devicePermissions: DevicePermissions by lazy { AndroidDevicePermissions(context) }

    val notificationAsks: NotificationAskStore by lazy {
        SharedPreferencesNotificationAskStore(context, onPushConsent = ::pushSyncSoon)
    }

    /**
     * NOTIF-P0 (ticket docs/tickets/notifications.md, section 20): notifications that need NO server. Everything here is LOCAL to the phone: the choices of
     * Settings > Notifications, the centre (a list of types and times, never a position or a place), the tray of the system, the state of the permission,
     * and the requests to show a tab. No read or write of Firestore, no event, no log.
     */
    val notificationSettings: NotificationSettings by lazy {
        NotificationSettings(SharedPreferencesNotificationPreferencesStore(context))
    }

    val notificationTray: NotificationTray by lazy { AndroidNotificationTray(context) }

    /** The centre of notifications; reading a line also takes its notification out of the tray. */
    val notificationCenter: NotificationCenter by lazy {
        NotificationCenter(
            store = SharedPreferencesNotificationCenterStore(context),
            // A line of N9 (a loved one gave news) goes with the notification of its author, a line of an alert (N10, N11) with the one of its author: the tag of the tray is not the key of the line.
            onRead = { key -> notificationTray.cancel(CircleAlertKeys.trayTagOf(CircleNewsKeys.trayTagOf(key))) },
            // CNC-15: deleting a line that came from the journal deletes its entry on the server too (nothing when the journal is switched off).
            onDeleted = { keys -> notificationJournalSync.deleteOnServer(keys) },
            onClearedAll = { notificationScope.launch { notificationJournalSync.deleteAllOnServer() } },
        )
    }

    /**
     * CNC-A (ticket docs/tickets/centre-notifications-complet.md): reads the journal of the server from a cursor and brings its lines into the centre; deletes an entry with its line. Everything
     * behind `BuildConfig.NOTIF_JOURNAL` (false in a release until the PM has deployed the rules and the functions): switched off, nothing is read and nothing is deleted.
     */
    val notificationJournalSync: NotificationJournalSync by lazy {
        NotificationJournalSync(
            enabled = BuildConfig.NOTIF_JOURNAL,
            gateway = FirestoreJournalGateway(),
            cursors = SharedPreferencesJournalCursorStore(context),
            center = notificationCenter,
            currentUid = { authGateway.currentUid },
            sessionValid = ::notificationSessionValid,
        )
    }

    /** The faces (photo or initials, first name) the centre draws, in memory for the session; the Feed hands over the members of the Miff it shows. */
    val memberFaces: MemberFaceDirectory by lazy { MemberFaceDirectory(FirestoreMemberFaceReader()) }

    /**
     * One synchronization of the journal, off the main thread, in the order of the other notification work (the one thread of [notificationScope]). Calm: never throws, never shows. The purge of a
     * Firestore cache left by a failed sign-out comes before any other access (like the registration of a token does).
     */
    fun journalSyncSoon(reason: JournalSyncReason) {
        if (!BuildConfig.NOTIF_JOURNAL) return
        notificationScope.launch {
            cachePurger.purgeIfPending()
            notificationJournalSync.sync(reason)
        }
    }

    val notificationAuthorization: NotificationAuthorization by lazy {
        NotificationAuthorization(devicePermissions, notificationAsks, currentUid = { authGateway.currentUid })
    }

    /**
     * NOTIF-4A / 5A: plans, cancels and shows the reminders N1 to N4 (alarms, local snapshot, memory of what was notified). Local: nothing is read from or written to
     * the server by N1 and N2; N3 and N4 read the statuses of the Miff once from the server a moment before they are shown (see [NotificationScheduler]).
     */
    val notificationScheduler: NotificationScheduler by lazy {
        NotificationScheduler(
            snapshots = SharedPreferencesPlanSnapshotStore(context),
            travelEnds = SharedPreferencesTravelEndStore(context),
            settings = notificationSettings,
            permissionAllowed = { notificationAuthorization.allowed() },
            sessionValid = ::notificationSessionValid,
            alarms = AndroidNotificationAlarms(context),
            ledger = SharedPreferencesNotificationLedger(context),
            center = notificationCenter,
            presenter = AndroidNotificationPresenter(context),
            appInForeground = { AppVisibility.inForeground },
            reader = FirestoreCircleStatusReader(),
            isMyMiff = knownMiffs::contains,
        )
    }

    /**
     * The Miffs of the account signed in, remembered on the phone (identifiers only) so that a push is checked against them even on a cold start (contract 4.9, SRV-2).
     * Refreshed each time the directory reads the list, erased with the session.
     */
    val knownMiffs: KnownMiffs by lazy { SharedPreferencesKnownMiffs(context) }

    private val knownMiffsKeeper: KnownMiffsKeeper by lazy {
        KnownMiffsKeeper(knownMiffs, currentUid = { authGateway.currentUid })
    }

    /**
     * SRV-2, push notifications ("Un proche a donné des nouvelles", ticket docs/tickets/notification-update-membres.md). The registrar keeps the document of THIS device
     * (`users/{uid}/devices/{deviceId}`: token, time zone, the switch) in line with the choices of the person; it registers nothing without an account with a valid session
     * and without the person's consent (the explanation answered, the phone lets Miff notify, the general switch on), and it switches the push service of the phone off otherwise.
     * Built on first use; nothing is read or written until it is asked to [PushRegistrar.sync].
     */
    val pushRegistrar: PushRegistrar by lazy {
        PushRegistrar(
            registry = FirestoreDeviceTokenRegistry(),
            local = SharedPreferencesPushLocalState(context),
            tokens = FirebasePushTokenSource(),
            currentUid = { authGateway.currentUid },
            sessionDeviceId = { deviceIdStore.read() },
            sessionValid = ::notificationSessionValid,
            consent = { uid ->
                notificationAuthorization.allowed() &&
                    notificationAuthorization.consentGiven(uid) &&
                    notificationSettings.current().enabled
            },
            notifyUpdates = { notificationSettings.current().wantsCircleNews() },
            timeZoneId = {
                java.util.TimeZone
                    .getDefault()
                    .id
            },
            appVersion = { DeviceAppVersion.of(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE) },
        )
    }

    /** Looks at the registry of devices now, off the main thread (a consent was just given, a switch just changed). */
    private fun pushSyncSoon() {
        // NO purge of the Firestore cache here: this is called from the sign-in screens and the consent panel, where a purge flag may be set for a flow that is not over.
        notificationScope.launch { pushRegistrar.sync() }
    }

    /** What the messaging service hands each DATA message to: validated, then given to the notifications (no read of Firestore). */
    val pushMessageHandler: PushMessageHandler by lazy {
        PushMessageHandler(
            currentUid = { authGateway.currentUid },
            onCircleNews = { uid, news ->
                notificationScheduler.onCircleNews(uid, news)
                // CNC-A: a push may fill the gaps before it (a message that never came): one request of the journal, spaced.
                journalSyncSoon(JournalSyncReason.PUSH_RECEIVED)
            },
            // ALERTE « Je suis en danger »: only while the function is switched on (BuildConfig.ALERT_DANGER).
            onCircleAlert =
                if (BuildConfig.ALERT_DANGER) {
                    {
                        uid,
                        alert,
                        ->
                        notificationScheduler.onCircleAlert(uid, alert)
                        journalSyncSoon(JournalSyncReason.PUSH_RECEIVED)
                    }
                } else {
                    null
                },
        )
    }

    /** The system gave a new push token: registered at once if the person consented. The purge of a failed sign-out comes before any access to Firestore. */
    suspend fun onNewPushToken(token: String) {
        cachePurger.purgeIfPending()
        pushRegistrar.sync(freshToken = token)
    }

    /**
     * ONE thread, in order, for what the screens tell the notifications: the disk work (the snapshot, the alarms) never runs on the main thread, and two calls
     * never overtake each other (the last status seen is the last one kept). A failure there never takes the app down (nothing is logged: it could hold a Miff).
     */
    private val notificationScope by lazy {
        CoroutineScope(
            SupervisorJob() + Dispatchers.Default.limitedParallelism(1) + CoroutineExceptionHandler { _, _ -> },
        )
    }

    /** What the Feed tells the notifications (the snapshot of the Miff shown, the choice of another Miff): local, see [FeedNotificationLink]. */
    val feedNotificationLink: FeedNotificationLink by lazy {
        object : FeedNotificationLink {
            override fun onStatuses(
                miffId: String,
                myUid: String,
                members: List<SnapshotMember>,
            ) {
                notificationScope.launch { notificationScheduler.onStatuses(miffId, myUid, members) }
            }

            override fun onActiveMiff(miffId: String) {
                notificationScope.launch { notificationScheduler.onActiveMiffChanged(miffId) }
            }
        }
    }

    /**
     * NOTIF-P1A, "Depuis ta dernière visite": compares the picture of the Miff the Feed shows with the one of the last visit when the app was just opened, and keeps the picture
     * the Feed last showed. Local: no read or write of Firestore, no event, no log, no notification of the system.
     */
    val lastVisitTracker: LastVisitTracker by lazy {
        LastVisitTracker(
            store = SharedPreferencesLastVisitStore(context),
            center = notificationCenter,
            sessionValid = ::notificationSessionValid,
        )
    }

    /** What the Feed tells "Depuis ta dernière visite": the first names go to memory (the centre stores none), the comparison runs on the worker of the notifications. */
    val feedVisitLink: FeedVisitLink by lazy {
        object : FeedVisitLink {
            override fun onFreshPicture(
                myUid: String,
                state: VisitState,
                firstNames: Map<String, String>,
            ) {
                firstNames.forEach { (uid, name) -> requesterDirectory.put(state.miffId, uid, name) }
                notificationScope.launch { lastVisitTracker.onFreshPicture(myUid, state) }
            }
        }
    }

    /** The app came to the front: after 30 minutes or more away (or a cold start) the next fresh picture of the Feed is compared. In order with [lastVisitBackground]. */
    fun lastVisitForeground() {
        notificationScope.launch { lastVisitTracker.onForeground() }
    }

    fun lastVisitBackground() {
        notificationScope.launch { lastVisitTracker.onBackground() }
    }

    /**
     * Is somebody signed in on this phone with the session of [uid]? Answered on the PHONE (no read of the server, no wait): the account, the identifier of the session
     * and the three markers (replaced by another phone, deletion under way, sign-out under way). A reminder never leaves for an account that is not the one in use.
     */
    private fun notificationSessionValid(uid: String): Boolean =
        authGateway.currentUid == uid &&
            deviceIdStore.read() != null &&
            !deviceIdStore.isReplaced() &&
            !deviceIdStore.isClosed() &&
            !deviceIdStore.isGone() &&
            accountDeletionMarker.read() == null

    private val notificationWatchStarted =
        java.util.concurrent.atomic
            .AtomicBoolean(false)

    /**
     * The app came to the front (or woke up): the channels are written again (language), what the person chose in Settings is WATCHED (a switch cancels what it covers at
     * once), and the plan is looked at again (the permission may have changed, the clock moved, a notification became due). Never blocks the caller.
     */
    fun notificationsLookAgain() {
        notificationScope.launch {
            NotificationChannels.ensure(context)
            if (notificationWatchStarted.compareAndSet(false, true)) {
                // Every change of a switch (the first value is the current one: skipped) asks the scheduler to bring the alarms in line, within the second.
                notificationScope.launch {
                    notificationSettings.preferences.drop(1).collect {
                        notificationScheduler.reconcile()
                        // SRV-2: the switches are mirrored in the document of this device (the server reads notify.updates; the general switch off deletes it).
                        pushRegistrar.sync()
                    }
                }
                // Leaving a Miff, its deletion and the loss of the access all change the list the directory reads: the reminders of a Miff that is gone are cancelled.
                notificationScope.launch {
                    miffDirectory.state.collect { state ->
                        if (state is DirectoryState.Ready) {
                            knownMiffsKeeper.onDirectory(state.miffs.map { m -> m.id }.toSet(), state.fromCache)
                            notificationScheduler.onMiffsKnown(
                                state.miffs.map { it.id }.toSet(),
                            )
                            // The picture and the lines of a Miff that is gone (left, deleted, access lost) go too; a list that only the cache vouches for decides nothing.
                            if (!state.fromCache) lastVisitTracker.onMiffsKnown(state.miffs.map { it.id }.toSet())
                            // TIME-1: the same for the local journal of the presence ("Répartition de ton temps"): a Miff that is gone takes its history with it.
                            if (!state.fromCache) presenceLog.retainOnly(state.miffs.map { it.id }.toSet())
                            // CNC-A: the faces of a Miff that is gone go with it (memory only), and so do the lines about its loved ones (the dot of the bell never counts what is not drawn).
                            if (!state.fromCache) {
                                val mine = state.miffs.map { it.id }.toSet()
                                memberFaces.retainOnly(mine)
                                notificationCenter.removeLovedOneLines { it.miffId != null && it.miffId !in mine }
                            }
                        }
                    }
                }
            }
            notificationScheduler.reconcile()
            // SRV-2: the permission may have changed, the time zone too, a day may have gone by: the registry is looked at again (a write only if something changed).
            pushRegistrar.sync()
            // CNC-A: back in front: what the journal of the server holds (a push that never came, an alert received while the app was stopped) joins the centre.
            journalSyncSoon(JournalSyncReason.FOREGROUND)
        }
    }

    /** NOTIF-P0: the centre, the choices, the alarms and what is in the tray go with the session (contract of the purge, DUR-3). */
    private val notificationTeardown: SessionTeardown by lazy {
        NotificationTeardownSteps(
            // SRV-2: FIRST and at once, while the account is still signed in (the sign-out comes after the teardown): the push is shut and the token invalidated.
            closePush = pushRegistrar::close,
            local =
                listOf(
                    knownMiffsKeeper::onSessionEnded,
                    notificationScheduler::clearAll,
                    notificationCenter::purge,
                    notificationJournalSync::purge,
                    lastVisitTracker::purge,
                    notificationSettings::reset,
                    notificationTray::cancelAll,
                    tabRequests::clear,
                ),
            // Last: it waits (a few seconds at most) for the server to delete the document of this device.
            forgetPush = pushRegistrar::forget,
        )
    }

    /** A tap on a line of the centre (or, later, on a notification) asks the tabs to show the Feed or the Update. */
    val tabRequests: TabRequests by lazy { TabRequests() }

    /** LOC-2b (design 23): the Miffs that wait for the agreement of the person, in memory for the session. */
    val awaitingAgreement: AwaitingAgreement by lazy { AwaitingAgreement() }

    /** CONS-4-A: how many times the calm card "Une précision" was shown to each account on this phone (a counter, no personal data; erased with the account). */
    val clarifyAsks: ClarifyAskStore by lazy { SharedPreferencesClarifyAskStore(context) }

    val consentRenewals: ConsentRenewals by lazy {
        FirestoreConsentRenewals(miffStore, onRenewed = { trackingLooksAgain(TrackingEngine.Reason.SHARING_CHANGED) })
    }

    /**
     * LOC-2b, the detection of the arrivals and departures. The journal exists in the debug build only (the release one does nothing).
     * Built on first use; the system never starts it by itself: the screens, the receiver and [MiffApplication] ask it to look again.
     */
    val detectionJournal: DetectionJournal by lazy { DetectionJournals.create(context) }

    /**
     * TIME-1 (docs/tickets/profil-repartition-temps.md): the LOCAL journal of the presence (Miff, state, place identifier, instant; no coordinate, no name) that feeds "Répartition de ton temps".
     * A private file of the app, excluded from the backups, erased with the session and with a Miff; it never leaves the phone. Active in EVERY build (unlike [detectionJournal]).
     */
    val presenceLog: PresenceLog by lazy {
        StoredPresenceLog(SharedPreferencesPresenceLogStorage(context), currentUid = { authGateway.currentUid })
    }

    /** The window (7, 14 or 30 days) chosen on the card "Répartition de ton temps": kept on the phone, erased with the session. */
    val timeShareWindow: TimeShareWindowStore by lazy { SharedPreferencesTimeShareWindowStore(context) }

    /** What the card says about the tracking of a Miff (a trip, a sharing stopped, a location that is not enough): read from the phone, never from the server. */
    val timeShareTracking: TimeShareTrackingSource by lazy {
        EngineTimeShareTracking(
            local = SharedPreferencesTrackingLocalStore(context),
            currentUid = { authGateway.currentUid },
            permissions = devicePermissions,
            travelOn = ::travelOn,
            waitingAgreement = { awaitingAgreement.waiting.value },
        )
    }

    /** What the detection and the Update ask of the phone (battery, network, clock). One instance for both. */
    private val trackingEnvironment: TrackingEnvironment by lazy {
        AndroidTrackingEnvironment(
            context = context,
            permissions = devicePermissions,
            currentUid = { authGateway.currentUid },
            online = { networkMonitor.isOnline() },
        )
    }

    val trackingEngine: TrackingEngine by lazy {
        TrackingEngine(
            env = trackingEnvironment,
            store = FirestoreTrackingStore(miffStore),
            local = SharedPreferencesTrackingLocalStore(context),
            position = FusedPositionSource(context),
            geofences = PlayGeofenceArming(context),
            movement = FusedMovementUpdates(context),
            networkWake = ConnectivityNetworkWake(context),
            device = deviceSession,
            journal = detectionJournal,
            // What the end of a session stopped stays stopped until the session changes (a lambda: the session manager lists this engine in its teardown).
            generation = { sessionManager.generation },
            // AUTH-5b: while the deletion of THIS account is under way (its marker is on the disk) nothing is armed, read or written, even by a receiver of the
            // system that wakes a cold process (the memory of the engine's stop is gone there).
            suspended = { accountDeletionMarker.read()?.uid?.let { it == authGateway.currentUid } == true },
            // NOTIF-4A: a departure or an arrival of mine moves the reminders at once (local; nothing read or written).
            presenceListener =
                object : PresenceListener {
                    override fun onMyPresence(
                        miffId: String,
                        presence: PresenceValue,
                        atMillis: Long,
                        setLastUpdate: Boolean,
                    ) = notificationScheduler.onMyPresence(miffId, presence, atMillis, setLastUpdate)

                    // N6 (NOTIF-7A): immediate and local, in the few seconds of the receiver of the geofencing; nothing is read or written.
                    override fun onEnteredDanger(
                        myUid: String,
                        miffId: String,
                        placeId: String,
                        atMillis: Long,
                    ) = notificationScheduler.onEnteredDanger(myUid, miffId, placeId, atMillis)

                    // MODE VOYAGE (VOY-4A): N7 waits for the end of my trip, the reminders are cut while it lasts; local, nothing is read or written.
                    override fun onTravelSet(
                        uid: String,
                        untilMillis: Long,
                    ) = notificationScheduler.onTravelSet(uid, untilMillis)

                    override fun onTravelEnded(
                        uid: String,
                        early: Boolean,
                    ) = notificationScheduler.onTravelEnded(uid, early)
                },
            // MODE VOYAGE: the alarm of the end of a trip (inexact, no special permission).
            travelAlarm = AlarmManagerTravelAlarm(context),
            // TIME-1: every change of presence worked out for a Miff is also kept, with the instant of the status, in the local journal of "Répartition de ton temps".
            presenceLog = presenceLog,
        )
    }

    /** MODE VOYAGE (VOY-2A): what the Profile asks of the tracking (begin, move the end, end a trip). Open to every account. */
    val travelControl: TravelControl by lazy { EngineTravelControl(trackingEngine) }

    /**
     * MODE VOYAGE: a trip is on. The battery of a status is then null (nothing is written about the battery during a trip, the rules refuse a level next to a trip).
     */
    private fun travelOn(): Boolean {
        // The local copy is read again at each use (a small private file): never a stale "no trip" after a new session, a restart of the process or an end by the alarm.
        trackingEngine.reloadTravel()
        return trackingEngine.travel.value != null
    }

    private fun batteryForStatus(): Int? = if (travelOn()) null else trackingEnvironment.batteryPct()

    // A failure of the detection never takes the app down (nothing is logged: it could hold a place).
    private val trackingScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, _ -> })
    }

    /** Asks the detection to look again (the app opened, went to the background, the sharing changed...). Never blocks the caller. */
    fun trackingLooksAgain(reason: TrackingEngine.Reason) {
        trackingScope.launch {
            // A purge of the cache left by a failed sign-out comes before any other access to Firestore.
            cachePurger.purgeIfPending()
            trackingEngine.lookAgain(reason)
        }
    }

    /**
     * The person RESUMED the sharing of a Miff: the detection flags that Miff (it will start its detection again from nothing), then looks at its Miffs again, in this order, in one job.
     * Only the identifier of the Miff is passed. Never blocks the caller.
     */
    fun trackingSharingResumed(miffId: String) {
        trackingScope.launch {
            cachePurger.purgeIfPending()
            trackingEngine.markResumed(miffId)
            trackingEngine.lookAgain(TrackingEngine.Reason.SHARING_CHANGED)
        }
    }

    /**
     * The pause after 5 wrong codes lives as long as the process, not as long as the screen: leaving and coming back does not
     * give a free new series. An aid of the interface, not a protection (ticket Miff 5.3).
     */
    val joinLimiter: JoinAttemptLimiter by lazy { JoinAttemptLimiter(nowMillis = SystemClock::elapsedRealtime) }

    /**
     * The clock of the close cross of the offer (the paywall, ticket paywall-v2): elapsed real time since boot, counted in the background too, and
     * not changeable by the person (unlike the wall clock). Tests give their own.
     */
    val paywallClock: MonotonicClock = MonotonicClock(SystemClock::elapsedRealtime)

    /**
     * The periodic offer (ticket docs/tickets/paywall-periodique.md): one whole number on the phone, the opening and session logic, the first tap. ON in every build (decision of the PM,
     * 2026-11-25): no switch; the threshold is [PeriodicPaywallDefaults.OPENINGS_BETWEEN], lowered by the debug build only ([BuildConfig.PERIODIC_PAYWALL_OPENINGS_DEBUG]).
     */
    val periodicPaywall: PeriodicPaywallRules by lazy {
        PeriodicPaywallRules(
            store = SharedPreferencesPeriodicPaywallStore(context),
            clock = paywallClock,
            openingsBetween = PeriodicPaywallDefaults.openingsFor(BuildConfig.PERIODIC_PAYWALL_OPENINGS_DEBUG),
        )
    }

    /** The Miffs of the person signed in, in memory for the session (Feed, Profile tab); also deals with a loss of access. */
    val miffDirectory: MiffDirectory by lazy {
        MiffDirectory(
            repository = miffRepository,
            currentUid = { authGateway.currentUid },
            activeStore = SharedPreferencesActiveMiffStore(context),
            cache = cachePurger,
        )
    }

    /** FEED: the statuses of the Miff shown (read only, one listener) and the single reading of a position behind "Localiser". Nothing is written. */
    val statusObserver: StatusObserver by lazy { FirestoreStatusObserver() }

    /** The faces of the carousel of Miffs of the Profile tab: ONE reading of the members of a Miff, when its card appears (docs/dev/surveillance-quotas.md). */
    val memberFacesReader: MemberFacesReader by lazy { FirestoreMemberFacesReader() }

    /** The places under the carousel of Miffs of the Profile tab (visible to every member): ONE reading of the places of a Miff, when its card appears. */
    val placesReader: PlacesReader by lazy { FirestorePlacesReader() }

    val positionReader: PositionReader by lazy { FirestorePositionReader() }

    /**
     * FEED-4 and UPDATE-1: the photos read (in memory, 16 at most, emptied at sign-out), and the update of the person. The photo and the status of an update are
     * written by [updatePublisher] only, in one transaction per lot of 5 Miffs, with the identifier of the session of this phone and ONE measure of the position
     * (decision of the PM, 2026-11-06: no photo without a position). Nothing of it is logged or sent as an event.
     */
    val photoCache: PhotoCache by lazy { PhotoCache() }

    val photoReader: PhotoReader by lazy {
        // A refusal of the rules only becomes the sentence "Partage ta position..." when it is KNOWN that I have not published my position: the local note of the
        // detection first, then ONE read of my own position on the server (see OwnPositionResolver).
        val resolver =
            OwnPositionResolver(
                myUid = { authGateway.currentUid },
                localPublished = {
                    LocalPublishedPositions(
                        SharedPreferencesTrackingLocalStore(context),
                    ).isPublished(it)
                },
                probe = FirestoreOwnPositionProbe(myUid = { authGateway.currentUid }),
            )
        CachedPhotoReader(photoCache, FirestorePhotoSource(), ownPosition = resolver::state)
    }

    val publishLedger: PublishLedger by lazy { SharedPreferencesPublishLedger(context) }

    private val photoStore: PhotoStore by lazy { FirestorePhotoStore() }

    /** The ids of the Miffs of the person, as the directory knows them (read by the Feed): the transaction then keeps the ones where the sharing is on. */
    private fun miffIds(): List<String> =
        ((miffDirectory.state.value as? DirectoryState.Ready)?.miffs.orEmpty()).map {
            it.id
        }

    /**
     * The Update measured my position at "Publier" and the detection has not published it yet: the detection publishes it ITSELF, with all its guarantees (criterion U8:
     * the Update never writes `positions/{moi}`). Returns at the end of its pass.
     * The pass runs in [trackingScope], like every other look of the detection: if the Update gives up waiting (its own cap) or the screen is left, only the WAIT is cut, never
     * the engine in the middle of a write (it always reaches its local save).
     */
    private suspend fun handOverPosition(fix: Fix) {
        trackingScope
            .async {
                cachePurger.purgeIfPending()
                trackingEngine.refresh(TrackingEngine.Reason.SHARING_CHANGED, fix)
            }.await()
    }

    val updatePublisher: UpdatePublisher by lazy {
        UpdatePublisher(
            store = photoStore,
            device = deviceSession,
            position = FusedPhotoPositionSource(context),
            network = networkMonitor,
            ledger = publishLedger,
            photos = photoCache,
            currentUid = { authGateway.currentUid },
            miffIds = ::miffIds,
            battery = ::batteryForStatus,
            // The photo is only written where my own position is published (contract of the data model); none yet: the detection is asked to write it.
            published = LocalPublishedPositions(SharedPreferencesTrackingLocalStore(context)),
            travelOn = ::travelOn,
            // Where it is not, the Update hands the measure taken at "Publier" to the detection, which publishes it ITSELF (criterion U8).
            handOver = ::handOverPosition,
            trackingAllowed = { devicePermissions.snapshot().locationComplete },
            journal = detectionJournal,
            onUpdatePublished = {
                miffIds,
                at,
                ->
                notificationScope.launch { notificationScheduler.onMyUpdate(miffIds, at) }
            },
        )
    }

    val photoCleaner: PhotoCleaner by lazy {
        PhotoCleaner(
            store = photoStore,
            device = deviceSession,
            network = networkMonitor,
            ledger = publishLedger,
            photos = photoCache,
            currentUid = { authGateway.currentUid },
            miffIds = ::miffIds,
            battery = ::batteryForStatus,
            reader = photoReader,
        )
    }

    /** "Actualiser" (pull to refresh): one forced reading from the server, at most every 15 s, reads only. */
    val feedRefresher: FeedRefresher by lazy { FirestoreFeedRefresher() }

    /**
     * FEED-REFRESH-POSITION: the same gesture also checks MY presence once (one position, the engine's own gates and limit of one reading every 30 s). The pass lives in the detection's
     * own scope, so that leaving the Feed never cuts a status in the middle of its writing; the Feed does not wait for it.
     */
    val presenceRefresh: PresenceRefresh by lazy {
        PresenceRefresh {
            trackingScope
                .async {
                    // A purge of the cache left by a failed sign-out comes before any other access to Firestore (as in [trackingLooksAgain]).
                    cachePurger.purgeIfPending()
                    trackingEngine.refreshFromFeed()
                }.await()
        }
    }

    // ---- ALERTE « Je suis en danger » (docs/tickets/alerte-danger.md; BuildConfig.ALERT_DANGER switches the whole function) -------------------------------------------------

    /** The alerts of the Miffs (the documents `miffs/{id}/alerts/{uid}`, no position, no text). Built on first use; nothing reaches Firestore before a screen asks. */
    val alertStore: AlertStore by lazy { FirestoreAlertStore() }

    /** The pointer to MY alert (Miff of origin, phase, three moments) and the indicator of the blue bubble: local, erased with the account (the indicator stays with the installation). */
    val alertLocal: AlertLocalStore by lazy { SharedPreferencesAlertLocalStore(context) }

    /** Every "this Miff is gone for me" reaches the alert controller on the MAIN thread, whichever thread the news comes from (the deletion of a Miff runs on a background one). */
    val alertGoneRelay: AlertGoneRelay by lazy {
        AlertGoneRelay(
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        ) { miffId -> alertController.onAlertRemoved(miffId) }
    }

    /** MY alert, from the author's side. ONE measure of the position is asked when it starts, through the detection (its own gates and limit), never awaited. */
    val alertController: AlertController by lazy {
        AlertController(
            store = alertStore,
            device = deviceSession,
            network = networkMonitor,
            local = alertLocal,
            currentUid = { authGateway.currentUid },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            onSending = { notificationScope.launch { presenceRefresh.refreshMyPresence() } },
            // A refusal about the Miff of my alert (reading, end): the list of my Miffs is checked again; a loss proven by the server cleans the alert up (repository, relay).
            onAccessDoubt = { CoroutineScope(Dispatchers.Default).launch { miffDirectory.refresh() } },
        )
    }

    /** After a voluntary "Quitter" the server confirmed: no message of lost access for it, purge of the cache, fresh list of Miffs. */
    suspend fun onMiffLeft(miffId: String) {
        // ALERTE: leaving or DELETING a Miff (the creator's own deletion included) removes my alert of that Miff in the same lot: the banner goes, a new alert is possible elsewhere.
        if (BuildConfig.ALERT_DANGER) alertGoneRelay.miffGone(miffId)
        miffDirectory.expectDeparture(miffId)
        knownMiffsKeeper.onLeft(miffId)
        notificationScope.launch { notificationScheduler.onMiffGone(miffId) }
        notificationScope.launch { lastVisitTracker.onMiffGone(miffId) }
        // TIME-1: what the local journal of the presence says about that Miff is erased.
        presenceLog.forgetMiff(miffId)
        cachePurger.markPurgePending()
        cachePurger.purge()
        miffDirectory.refresh()
        // The zones and the position of the Miff just left are no longer watched or kept (criterion DET4).
        trackingLooksAgain(TrackingEngine.Reason.SHARING_CHANGED)
    }

    /**
     * Deletion of a Miff, with no screen: used by the Miff screen now, and later by the deletion of an account (AUTH-5) and by the
     * end of a subscription (Premium ticket). Runs as long as the app lives and resumes at launch from a local marker. Built on
     * first use: the main shell (shown only once the session is resolved) is the first to use it, so nothing here reaches Firestore
     * before [MiffApplication.startSession].
     */
    private val pendingMiffDeletions: PendingDeletionStore by lazy { SharedPreferencesPendingDeletionStore(context) }

    val miffDeletions: MiffDeletionCoordinator by lazy {
        MiffDeletionCoordinator(
            deletion =
                MiffDeletion(
                    store = miffStore,
                    repository = miffRepository,
                    alertsEnabled = BuildConfig.ALERT_DANGER,
                ),
            pending = pendingMiffDeletions,
            network = networkMonitor,
            currentUid = { authGateway.currentUid },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            onStarted = miffDirectory::expectDeparture,
            onDeleted = { miffId -> onMiffLeft(miffId) },
            // SESS-2: a phone that was replaced stops a deletion it started (the rules do not look at deletions).
            replaced = { deviceSession.clearance(recheck = false) is Clearance.Replaced },
        )
    }

    /**
     * The places (ticket LOC-1): create, edit, delete, in the Miffs the person created. Reads that decide a limit come from the
     * server; every write is a transaction (nothing is queued offline). Built on first use, like the rest of the Miff data.
     */
    private val placeStore: PlaceStore by lazy { FirestorePlaceStore(miffStore) }

    /** An automatic id of Firestore (20 letters and digits), drawn on the phone and ONCE for all the Miffs of a place. */
    private val newPlaceId: () -> String = {
        FirebaseFirestore
            .getInstance()
            .collection("miffs")
            .document()
            .collection("places")
            .document()
            .id
    }

    val placeRepository: PlaceRepository by lazy {
        FirestorePlaceRepository(store = placeStore, newId = newPlaceId)
    }

    /**
     * The requests to add a place (ticket LIEU-REQ): a member who is not the creator proposes a place, the creator accepts or not. Reads that decide a
     * limit come from the server; writes are transactions (one batch handed to the phone only when the network drops after the address was chosen).
     */
    val placeRequestRepository: PlaceRequestRepository by lazy {
        FirestorePlaceRequestRepository(
            store = FirestorePlaceRequestStore(miffStore),
            places = placeStore,
            // The acceptance of a request applies the limits of a creation: the same reads of the plan, the Miffs and the places.
            placeRepository = placeRepository,
            newPlaceId = newPlaceId,
            online = { networkMonitor.isOnline() },
        )
    }

    /** Who asked for a place (first names by Miff and person), shared by the tabs and the centre of notifications: in memory, gone with the session. */
    val requesterDirectory: RequesterDirectory by lazy { RequesterDirectory() }

    /** "Le lieu « X » est enregistré…" shown on the list after a save: in memory only, gone with the session. */
    val placeNotices: PlaceNotices by lazy { PlaceNotices() }

    /**
     * The suggestions of address of the form: Photon (free, no key) with the session cache; the Geoapify fallback exists only when a
     * key was given at build time (never committed, see app/build.gradle.kts and docs/dev/lieux-fournisseurs-gratuits.md).
     */
    val addressSearch: CachedAddressSearch by lazy {
        val fetcher = UrlConnectionFetcher(userAgent = "Miff-Android/${BuildConfig.VERSION_NAME}")
        CachedAddressSearch(
            FallbackAddressSearch(
                primary = PhotonAddressSearch(BuildConfig.PHOTON_URL, fetcher),
                fallback =
                    BuildConfig.GEOAPIFY_KEY.takeIf { it.isNotEmpty() }?.let {
                        GeoapifyAddressSearch(
                            it,
                            fetcher,
                        )
                    },
            ),
        )
    }

    /** The tiles of the map are the picture of where the person goes: erased with the session (sign-out, account deletion). */
    val mapTileCache: MapTileCachePurger by lazy { MapTileCachePurger.forContext(context) }

    /** The marker "the deletion of the account is under way" (AUTH-5): the id of the account, nothing else; it prevails over the routing. */
    val accountDeletionMarker: AccountDeletionMarker by lazy { SharedPreferencesAccountDeletionMarker(context) }

    private val accountDataStore: AccountDataStore by lazy {
        FirestoreAccountDataStore(
            alertsEnabled = BuildConfig.ALERT_DANGER,
            // CNC-A (contract 2.21, point 4): the journal of the notifications is emptied BEFORE the profile; a failure is tolerated (the TTL removes what is left). Nothing when the journal is off.
            journal = if (BuildConfig.NOTIF_JOURNAL) FirestoreJournalGateway() else null,
            // SRV-8A (backend/data-model.md, deletion of the account, point 3 bis): the purchase id and the links of billing are deleted by the server BEFORE the profile and the
            // authentication account (the function needs the sign-in); a failure is tolerated. Nothing while the purchase is switched off.
            subscriptionData = if (BuildConfig.PREMIUM_PURCHASE) billingStack.backend::purgeSubscriptionData else null,
        )
    }

    /**
     * The Miffs of the account for its deletion (AUTH-5b): the inventory read on the server, the lots "Quitter" for the Miffs joined, and the existing
     * deletion of a Miff (MIFF-2) for the Miffs created. Its own instance of the procedure: it does not go through the coordinator of the Miff screen (its
     * hooks purge the cache and refresh the list at each Miff, which is not wanted in the middle of the deletion of the account).
     */
    private val accountMiffs: AccountMiffs by lazy {
        StoreAccountMiffs(
            store = miffStore,
            deleter =
                MiffDeletion(
                    store = miffStore,
                    repository = miffRepository,
                    alertsEnabled = BuildConfig.ALERT_DANGER,
                ),
            // RGPD (contract of the backend 2.7.3): the pending requests of the account (address, coordinates) are taken back BEFORE each "Quitter", best effort.
            beforeLeave = { uid, miffId -> placeRequestRepository.withdrawAllMine(uid, miffId) },
            alertsEnabled = BuildConfig.ALERT_DANGER,
        )
    }

    /** The deletion of an account, with or without Miffs (AUTH-5a and AUTH-5b). */
    val accountDeletionProcedure: AccountDeletionProcedure by lazy {
        AccountDeletion(
            store = accountDataStore,
            gateway = authGateway,
            cache = cachePurger,
            miffs = accountMiffs,
            // SESS-2: the session of the account goes before its profile, with the acknowledgement of the server.
            session = AccountSession { uid -> deviceSession.releaseForAccountDeletion(uid) },
        )
    }

    /**
     * Runs the deletion for as long as the app lives (the screen may go away), pauses without network, resumes at launch from the marker.
     * Built on first use; the session is the one that stops what runs before the first change and erases the local data at the end.
     */
    val accountDeletion: AccountDeletionController by lazy {
        AccountDeletionController(
            procedure = accountDeletionProcedure,
            marker = accountDeletionMarker,
            session = sessionManager,
            network = networkMonitor,
            currentUid = { authGateway.currentUid },
            isAppleLinked = { SignInProvider.APPLE in authGateway.linkedProviders() },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    }

    /** What is kept on the phone FOR ONE ACCOUNT and goes with it when the account is deleted (AUTH-5, ticket 5.10). */
    private val localDataErasers: List<LocalDataEraser> by lazy {
        accountLocalDataErasers(
            notificationAsks,
            pendingMiffDeletions,
            publishLedger,
            reviewStateStore,
            presenceLog,
            timeShareWindow,
            alertLocal = if (BuildConfig.ALERT_DANGER) alertLocal else null,
            clarifyAsks = clarifyAsks,
            periodicPaywall = periodicPaywall,
            premFin = premFin,
        )
    }

    /**
     * The store, the Miff server and the place of the rights for the purchase of Miff+ (SRV-8A). Built ONLY when [BuildConfig.PREMIUM_PURCHASE] is on (false in a distributed
     * build until the PM has deployed the five functions of billing): while it is off nothing here is created, no connection to Google Play is opened and the offer stays
     * "Miff+ arrive bientôt". In the debug build it is a FAKE trio by default (src/debug).
     */
    private val billingStack: BillingStack by lazy { BillingStacks.create(context) }

    /** What the app knows of the Miff+ of the account (ABO-1, then SRV-8A): ONE read of `entitlements/{uid}` each time it is asked, no listener. */
    val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepository(
            store = if (BuildConfig.PREMIUM_PURCHASE) billingStack.entitlements else FirestoreSubscriptionStore(),
            currentUid = { authGateway.currentUid },
        )
    }

    /**
     * PREM-FIN (docs/tickets/prem-fin-v2.md): the end of the subscription as the banner (Feed, Profile) and the screen "Ce qui sera supprimé" see it. READ ONLY: the deletion is done by the
     * SERVER. What is remembered on the phone (a closed banner) is erased at sign-out and with the account. Behind [BuildConfig.PREM_FIN] (false in release until the PM lights it, see
     * docs/release/README.md): switched off, the controller reads NOTHING and the screens never draw the banner nor register the screen.
     */
    val premFin: PremFinController by lazy {
        PremFinController(
            subscriptions = subscriptionRepository,
            store = FirestorePremFinStore(),
            dismissals = SharedPreferencesPremFinDismissalStore(context),
            currentUid = { authGateway.currentUid },
            enabled = BuildConfig.PREM_FIN,
        )
    }

    /**
     * THE purchase of Miff+ (SRV-8A, docs/tickets/premium-achat-reel.md): null while the purchase is switched off ([BuildConfig.PREMIUM_PURCHASE]). It lives as long as the
     * app: the result of a payment is taken into account even if the offer was closed meanwhile.
     */
    val premium: PremiumCoordinator? by lazy {
        if (BuildConfig.PREMIUM_PURCHASE) {
            PremiumCoordinator(
                gateway = billingStack.gateway,
                backend = billingStack.backend,
                subscriptions = subscriptionRepository,
                currentUid = { authGateway.currentUid },
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, _ -> }),
                clock = paywallClock,
            )
        } else {
            null
        }
    }

    /** TIME-1 / TIME-2: the journal of the presence and the window of the chart go with the session (the engine erases the journal too, in its own stop). */
    private val timeShareTeardown: SessionTeardown by lazy {
        SessionTeardown {
            presenceLog.clear()
            timeShareWindow.clear()
        }
    }

    /** ALERTE: nothing of my alert stays in memory or on the phone for the next account (the blue bubble, about the installation, stays). Nothing is built while the function is off. */
    private val alertTeardown: SessionTeardown by lazy {
        SessionTeardown {
            if (BuildConfig.ALERT_DANGER) {
                alertController.onSessionEnded()
                alertLocal.clearAccount()
            }
        }
    }

    val sessionManager: SessionManager by lazy {
        StartupTrace.section("Miff.container.sessionManager") {
            SessionManager(
                gateway = authGateway,
                accounts = accountRepository,
                pending = pendingConsent,
                flags = sessionFlags,
                privacy = privacySettings,
                tracker = analyticsTracker,
                cache = cachePurger,
                // The profile draft (names, photo, phone number) goes with the session. The feed (listeners), geofencing
                // (monitoring, status writes) and push (token) tickets add their own SessionTeardown here, so that a
                // sign-out stops them (ticket 7.6).
                // LOC-2b: trackingEngine = sign-out, deletion of the account, session lost: no more zones, no more position, the local copy and
                // the journal erased (VIE2, VIE3); awaitingAgreement = nobody waits for anything any more.
                teardown =
                    listOf(
                        profileDrafts.asTeardown(),
                        currentProfile,
                        consentWithdrawals,
                        miffDirectory,
                        trackingEngine,
                        awaitingAgreement,
                        notificationTeardown,
                        photoCache,
                        SessionTeardown { publishLedger.clear() },
                        SessionTeardown { reviewStateStore.clear() },
                        timeShareTeardown,
                        placeNotices,
                        requesterDirectory,
                        memberFaces,
                        addressSearch,
                        mapTileCache,
                        alertTeardown,
                        SessionTeardown { periodicPaywall.clear() },
                        SessionTeardown { premFin.onSessionEnded() },
                    ),
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
                device = deviceSession,
                drafts = profileDrafts,
                withdrawals = pendingWithdrawals,
                onAccountResolved = consentWithdrawals::resume,
                deletionMarker = accountDeletionMarker,
                localData = localDataErasers,
                // SRV-2: the session is open again with the same identifier (deletion of the account cancelled): the registration of the push, shut by the teardown, opens again.
                onSessionReopened = {
                    pushRegistrar.reopen()
                    pushSyncSoon()
                },
            )
        }
    }

    /**
     * A camera photo left in the cache by a process killed at the wrong moment must not stay there. Run at every start
     * (it used to run in the constructor, on the main thread): file work, so call it from a background thread.
     */
    fun deleteCameraLeftovers() {
        AvatarCapture.deleteAll(context)
    }

    /**
     * Builds, on the calling thread, what the first screens will need, so that the main thread finds it ready. Called from
     * a background thread by [MiffApplication]; harmless anywhere else. Nothing here touches Firestore (its first access
     * stays behind the cache purge that the session start performs, see [SessionManager.start]).
     */
    fun warmUp() {
        StartupTrace.section("Miff.container.warmUp") {
            // The graph of the session: opens the private files and initialises Firebase Authentication (reads the stored
            // sign-in) off the main thread.
            sessionManager
            authGateway.currentUid
            onboardingFlags
            languageStore
            NotificationChannels.ensure(context)
            analyticsTracker
            networkMonitor
        }
    }
}
