import SwiftUI

/// Un AFFICHAGE de l'offre : un identifiant neuf à chaque ouverture, donc un écran (et une croix différée de 3 secondes) neuf à chaque
/// ouverture, jamais un état partagé entre deux affichages (critère CR4). Seule la raison, un mot fixe, voyage ici.
struct PaywallPresentation: Identifiable {
    let id = UUID()
    let reason: PaywallReason
}

/// L'étape « créer ou rejoindre » de l'onboarding (une personne qui a un profil et pas de Miff, destination `miffChoice`) : le
/// choix, puis la création ou l'entrée. L'onboarding n'est complet que quand une Miff a été créée ou rejointe (CLAUDE.md) :
/// cet hôte n'est quitté que quand la session passe au fil (`continueAfterMiff`), jamais avant.
@MainActor
struct MiffOnboardingHost: View {
    private let environment: AppEnvironment
    @State private var path: [MiffRoute] = []

    init(environment: AppEnvironment) {
        self.environment = environment
    }

    var body: some View {
        NavigationStack(path: $path) {
            MiffChoiceView(
                onCreate: { open(.create) },
                onJoin: { open(.join) },
                onSignOut: { signOut() },
                onOpenSettings: { open(.settings(.settings)) }
            )
            .toolbar(.hidden, for: .navigationBar)
            .swipeBackEnabled()
            .navigationDestination(for: MiffRoute.self) { route in
                destination(route)
                    .toolbar(.hidden, for: .navigationBar)
                    .swipeBackEnabled()
            }
        }
    }

    @ViewBuilder
    private func destination(_ route: MiffRoute) -> some View {
        switch route {
        case .create:
            CreateMiffView(
                context: environment.miffFlowContext(),
                onBack: { pop() },
                onContinue: { environment.session.continueAfterMiff() }
            )
        case .join:
            JoinMiffView(
                context: environment.miffFlowContext(),
                limiter: environment.joinLimiter,
                navigation: JoinNavigation(
                    onBack: { pop() },
                    onJoined: { environment.session.continueAfterMiff() },
                    onOpenMiff: { _ in openExisting() }
                )
            )
        case .settings(let screen):
            // Les Réglages RESTREINTS d'un compte sans Miff (décision du PM du 2026-11-07) : dans cette même pile, sans profil lu
            // (aucune lecture de plus), pour pouvoir supprimer son compte depuis l'app.
            SettingsDestinationView(
                route: screen,
                environment: environment,
                profile: nil,
                restricted: true,
                navigate: { open(.settings($0)) },
                onBack: { pop() }
            )
        case .miff, .placeForm, .placeDetail, .colorsInfo:
            // Pas d'écran de Miff ni de lieu avant la fin de l'onboarding : la personne n'en a pas encore.
            EmptyView()
        case .placeRequestForm, .placeRequestDetail:
            // Pas d'écran de Miff ni de lieu avant la fin de l'onboarding : la personne n'en a pas encore.
            EmptyView()
        }
    }

    /// « Ouvrir la Miff » (« tu fais déjà partie de cette Miff ») : la personne est dans cette Miff, donc le compte en a une
    /// (la fin de l'onboarding est comptée) ; l'app passe au fil.
    private func openExisting() {
        environment.session.onMiffEntered(via: .joined)
        Task {
            await environment.miffDirectory.refresh()
        }
        environment.session.continueAfterMiff()
    }

    /// Deux touchers rapprochés ouvrent un seul écran, pas deux.
    private func open(_ route: MiffRoute) {
        path.openOnce(route)
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    private func signOut() {
        Task {
            await environment.session.signOut()
        }
    }
}

/// L'app une fois l'onboarding fini (une Miff existe) : l'accueil provisoire, et par-dessus lui les écrans du flux Miff (créer,
/// rejoindre, l'écran d'une Miff). Le message unique d'une perte d'accès (décision QM8) couvre tout, pour que rien de la Miff
/// perdue ne reste visible derrière.
@MainActor
struct MiffHomeHost: View {
    let environment: AppEnvironment
    @ObservedObject var directory: MiffDirectory
    /// Le message calme d'un lieu enregistré, en mémoire seulement (LOC-3).
    @ObservedObject var placeNotices: PlaceNotices
    /// SRV-4I : la demande « ouvre le Feed de cette Miff » d'un toucher sur la notification d'un proche (comparée aux Miffs du compte AVANT d'ouvrir).
    @ObservedObject var pushRequests: PushOpenRequests
    @State var feedOpenCount = 0
    @State var path: [MiffRoute] = []
    /// Le profil de la personne (onglet Profil, Mes informations) : lu une fois par session, gardé ici pour les deux écrans.
    @StateObject private var profile: ProfileTabViewModel
    /// Les membres des cartes de Miff du Profil (photos, nombre) : ce que le Feed a lu pour la Miff affichée, plus une lecture ponctuelle
    /// des autres, une fois par ouverture du Profil. Créé avec la session de l'hôte, il disparaît avec elle.
    @StateObject private var memberPreviews: MiffMemberPreviews
    /// Les lieux sous le carrousel du Profil, pour tous les membres de la Miff regardée (décision du PM, 2026-11-11) : la Miff du Feed
    /// est reprise sans lecture, les autres sont lues UNE fois (cache de 5 minutes), jamais d'écouteur. Créé avec la session de l'hôte.
    @StateObject private var profilePlaces: ProfilePlacesViewModel
    /// Les demandes d'ajout d'un lieu (LIEU-REQ), sous la liste des lieux du Profil : un membre lit les siennes, une fois par Miff et par
    /// 5 minutes. Créé avec la session de l'hôte.
    @StateObject private var profileRequests: ProfileRequestsViewModel
    /// La carte « Répartition de ton temps » du Profil (TIME-4) : calculée sur le téléphone d'après le journal local des changements de
    /// présence, pour la Miff du carrousel ; aucune lecture ni écriture Firestore. Créée avec la session de l'hôte.
    @StateObject private var timeShare: TimeShareViewModel
    /// MODE VOYAGE (VOY-2I) : la carte du Profil, créée pour la session ; le voyage est écrit par le moteur de suivi, nulle part ailleurs.
    @StateObject private var travel: TravelViewModel
    /// L'Update (UPDATE-3) : l'écran du bouton central, créé pour la session (la photo prise y vit, en mémoire seulement).
    @StateObject private var updateModel: UpdateViewModel
    /// La banderole courte de la suppression (reprise au lancement, fin pendant que la personne est ailleurs).
    @State var banner: DeletionBanner?
    /// L'offre Miff+, quand elle est ouverte (`PaywallPresentation`).
    @State private var paywall: PaywallPresentation?

    init(environment: AppEnvironment) {
        self.environment = environment
        _directory = ObservedObject(wrappedValue: environment.miffDirectory)
        _placeNotices = ObservedObject(wrappedValue: environment.placeNotices)
        _pushRequests = ObservedObject(wrappedValue: environment.push.openRequests)
        let session = environment.session
        _profile = StateObject(
            wrappedValue: ProfileTabViewModel(
                reader: environment.profileReader,
                currentUid: { session.currentUid },
                network: environment.network
            )
        )
        _memberPreviews = StateObject(wrappedValue: MiffMemberPreviews(reader: environment.memberPreviewReader))
        _profilePlaces = StateObject(wrappedValue: ProfilePlacesViewModel(reader: environment.placesReader))
        _profileRequests = StateObject(wrappedValue: environment.makeProfileRequestsViewModel())
        _timeShare = StateObject(wrappedValue: environment.makeTimeShareViewModel())
        let reconciler = environment.notifications.reconciler
        // NOTIF-P0 : une update publiée annule N1 à N4 aussitôt (sans attendre le retour du Feed).
        _updateModel = StateObject(
            wrappedValue: environment.update.makeViewModel(onPublishedAt: { at in
                Task { await reconciler.myUpdatePublished(atMillis: at) }
            })
        )
        let engine = environment.tracking.engine
        _travel = StateObject(wrappedValue: TravelViewModel(control: EngineTravelControl(engine: engine)))
    }

    var body: some View {
        ZStack {
            NavigationStack(path: $path) {
                MainShellView(
                    miffs: directory.state,
                    profile: profile,
                    memberPreviews: memberPreviews,
                    travel: travel,
                    places: ProfilePlacesShell(
                        model: profilePlaces,
                        notices: placeNotices,
                        requests: profileRequests,
                        context: ProfilePlacesContext(
                            myUid: environment.session.currentUid,
                            actions: ProfilePlacesActions
                                .make(model: profilePlaces, notices: placeNotices, open: { open($0) })
                                .withRequests(model: profileRequests, open: { open($0) })
                        ),
                        timeShare: timeShare
                    ),
                    update: UpdateShell(
                        model: updateModel,
                        status: environment.update.myStatus,
                        ownStatus: environment.update.ownStatus,
                        onReviewAgreement: {
                            // « Revoir et accepter » : le mécanisme du Feed (`AwaitingAgreement`), que la porte des autorisations écoute.
                            environment.awaitingAgreement.requestReview()
                        }
                    ),
                    danger: environment.dangerShell,
                    onOpenMiff: { open(.miff($0)) },
                    onCreateMiff: { createMiffFromProfile() },
                    onOpenSettings: { open(.settings($0)) },
                    tabRequests: environment.notifications.tabRequests,
                    openFeedToken: feedOpenCount,
                    feed: { context in feedTab(context) }
                )
                    .toolbar(.hidden, for: .navigationBar)
                    .swipeBackEnabled()
                    .navigationDestination(for: MiffRoute.self) { route in
                        destination(route)
                            // Changer la langue (Réglages > Langue) refait les écrans empilés dans la nouvelle langue, sans toucher à la pile.
                            .followsAppLanguage()
                            .toolbar(.hidden, for: .navigationBar)
                            .swipeBackEnabled()
                    }
            }
            .accessibilityHidden(directory.notices.first != nil)
            if let banner {
                DeletionBannerView(banner: banner)
            }
            if let notice = directory.notices.first {
                AccessLostView(miffName: notice.name, onAcknowledge: { acknowledge(notice) })
            }
        }
        // ALERTE : l'écran d'une Miff sait si une alerte de moi y est en cours (la phrase d'un arrêt de partage ou d'un départ le dit avant de confirmer).
        .environment(\.dangerAlertSignal, environment.dangerShell.signal)
        // L'offre est présentée en plein écran (ticket `paywall-v2.md` §6.3) : pas de geste à tirer pendant les 3 secondes de la croix.
        .fullScreenCover(item: $paywall) { presentation in
            PlacePaywallView(
                reason: presentation.reason,
                tracker: environment.analyticsTracker,
                // SRV-8I : le coordinateur de l'achat (nil quand l'achat est éteint dans ce build : « Miff+ arrive bientôt »).
                premium: environment.premium.coordinator,
                // PAY-PER-I : l'offre est RÉELLEMENT à l'écran, quelle qu'en soit la cause (4e lieu, 2e Miff, zone de danger, Abonnement, ou l'offre périodique) :
                // le compteur de l'offre périodique retombe à zéro et la session n'en montre plus d'autre.
                onShown: { environment.periodicPaywall.rules.onPaywallDisplayed() },
                onClose: { paywall = nil }
            )
        }
        // La dernière Miff a disparu : « Mes informations » empilé part (un compte sans Miff n'a que Mon compte et Confidentialité,
        // décision du PM du 2026-11-07) ; les autres écrans des Réglages restent où ils sont.
        .onChange(of: MainShellRules.hasNoMiff(directory.state)) { noMiff in
            if noMiff {
                path.removeAll {
                    $0.isMyInfoScreen || $0.isLanguageScreen || $0.isNotificationScreen || $0.isSubscriptionScreen
                }
            }
        }
        // De retour à l'écran racine après un lieu ou un formulaire : la liste des lieux du Profil est relue si un créateur y a touché.
        .onChange(of: path.isEmpty) { isEmpty in
            if isEmpty {
                profilePlaces.onReturnedToRoot()
                // Retour des Réglages (« Effacer mon historique de temps ») ou d'un autre écran : la carte relit le journal.
                timeShare.refresh()
                // Une demande a pu être envoyée ou reprise : la liste regardée est relue si elle est périmée (aucune lecture sinon).
                profileRequests.onProfileAppeared()
            }
        }
        // Mon visage sur les cartes du Profil suit mon profil, SANS lecture : le profil est déjà lu pour l'en-tête (et relu après une modification).
        .onChange(of: profile.state) { state in
            if case .ready(let mine) = state, let uid = environment.session.currentUid {
                memberPreviews.replaceFace(uid: uid, initials: mine.initials, jpeg: mine.avatarJpeg)
                // CNC-I : et au centre de notifications (la photo de mes propres rappels), toujours sans lecture.
                environment.notifications.faces.setMine(initials: mine.initials, photo: mine.avatarJpeg)
            }
        }
        // « Accepter » sur une demande reçue : l'offre s'ouvre si besoin ; un lieu accepté fait relire la liste des lieux du Profil.
        .profileRequestsEffects(profileRequests, places: profilePlaces) { presentPaywall($0) }
        // Une seule lecture des Miffs par session à l'ouverture (pas une à chaque retour sur l'écran) : le contrôle auprès du
        // serveur que l'accès à chaque Miff existe encore, avant d'en montrer quoi que ce soit (ticket §5.7, critère D2).
        .task {
            await directory.refreshIfNeeded()
        }
        // NOTIF-P0 : le centre de notifications et les choix de la personne sont lus depuis l'appareil (aucun réseau) pour que la cloche
        // dise tout de suite s'il y a du non lu.
        .task {
            environment.notifications.center.load()
            environment.notifications.preferences.reload()
        }
        // Une suppression non terminée est reprise au lancement (critère S4), et une suppression qui se termine pendant que la
        // personne est ailleurs que sur l'écran de cette Miff est dite avec calme.
        .task {
            await watchDeletions()
        }
        // SRV-4I : un toucher sur « {Prénom} a donné des nouvelles » (aussi à froid : la demande attend l'hôte).
        .task(id: pushRequests.pending) {
            await openRequestedFeed()
        }
        .task(id: banner) {
            guard banner != nil else {
                return
            }
            try? await Task.sleep(nanoseconds: 4_000_000_000)
            banner = nil
        }
        // La fenêtre d'avis (docs/tickets/pop-ins-avis.md) : par-dessus tout, jamais pendant un écran empilé (Réglages, lieux, Miff) ni l'offre.
        // Sans effet dans un build sans le drapeau REVIEW_PROMPT (Release).
        .reviewPromptHost(environment: environment, directory: directory, onTabs: path.isEmpty && paywall == nil)
        // L'offre périodique (docs/tickets/paywall-periodique.md, PAY-PER-I) : ACTIVE dans tous les builds, sans drapeau (décision du PM, P1). Elle ouvre l'offre par le point
        // d'entrée unique ci-dessous, après le premier appui de la session, seulement quand les onglets sont devant et que rien d'autre n'est ouvert. POSÉE EN DERNIER : ses
        // signaux (surcouches, menus) descendent jusqu'à la fenêtre d'avis et aux écrans des onglets.
        .periodicPaywallHost(
            environment: environment, directory: directory, onTabs: path.isEmpty && paywall == nil,
            deletionBannerOpen: banner != nil, open: { presentPaywall(.periodic) }
        )
    }

    /// L'onglet Feed (FEED-5 à FEED-7) : il remplace l'accueil provisoire dans la coquille.
    private func feedTab(_ context: FeedShellContext) -> some View {
        FeedTab(
            environment: environment,
            context: context,
            memberPreviews: memberPreviews,
            profilePlaces: profilePlaces,
            actions: FeedTabActions(
                onCreate: { open(.create) },
                onJoin: { open(.join) },
                // Sélecteur du Feed, compte gratuit qui a déjà une Miff (décision du PM, 2026-11-08) : l'offre, sans achat.
                onOpenOffer: { presentPaywall(.extraMiff) },
                onOpenMiff: { open(.miff($0)) },
                onSignOut: { signOut() },
                onOpenSettings: { open(.settings(.settings)) },
                onOpenNotifications: { open(.settings(.notificationCenter)) },
                onOpenColors: { open(.colorsInfo) }
            )
        )
    }

    /// « Créer une Miff », dernière carte du carrousel du Profil : le même choix que le sélecteur du Feed (décision du PM, 2026-11-08), l'offre
    /// pour un compte gratuit qui a déjà une Miff, le parcours normal sinon (Miff+, formule inconnue : c'est le serveur qui tranche).
    private func createMiffFromProfile() {
        switch ProfileCarouselRules.createOutcome(for: directory.state) {
        case .openPaywall:
            presentPaywall(.extraMiff)
        case .openFlow:
            open(.create)
        }
    }

    @ViewBuilder
    private func destination(_ route: MiffRoute) -> some View {
        switch route {
        case .create:
            CreateMiffView(
                context: environment.miffFlowContext(),
                onBack: { pop() },
                onContinue: { pop() }
            )
        case .join:
            JoinMiffView(
                context: environment.miffFlowContext(),
                limiter: environment.joinLimiter,
                navigation: JoinNavigation(
                    onBack: { pop() },
                    onJoined: { pop() },
                    onOpenMiff: { openExisting($0) }
                )
            )
        case .miff(let miffId):
            MiffScreenView(
                miffId: miffId,
                dependencies: environment.miffScreenDependencies(),
                places: placeContext(for: miffId),
                onBack: { pop() }
            )
        case .colorsInfo:
            ColorsInfoView(onBack: { pop() })
        case .settings(let screen):
            SettingsDestinationView(
                route: screen,
                environment: environment,
                profile: profile,
                restricted: MainShellRules.hasNoMiff(directory.state),
                navigate: { open(.settings($0)) },
                onBack: { pop() },
                onOpenNotification: { openNotification($0) },
                // SRV-8I : « Découvrir Miff+ » de Réglages > Abonnement ouvre l'offre, aucune limite atteinte (déclencheur `subscription`). SET-BANNER-I : la carte Miff+ des Réglages
                // ouvre la MÊME offre par le même geste (aucun appel de plus à `presentPaywall`).
                onOpenOffer: { presentPaywall(.subscription) },
                // SET-BANNER-I : la formule que porte la liste des Miffs décide de la carte Miff+ des Réglages (et sa disparition dès qu'un achat est confirmé).
                directory: directory.state
            )
        default:
            placeDestination(route)
        }
    }

    // MARK: - Les lieux (LOC-3)

    @ViewBuilder
    private func placeDestination(_ route: MiffRoute) -> some View {
        switch route {
        case .placeForm(let placeId, let miffId):
            PlaceFormView(
                placeId: placeId,
                miffId: miffId,
                dependencies: environment.placeFormDependencies(),
                onBack: { pop() },
                exits: PlaceFormExits(
                    onEnd: { finishPlaceForm($0) },
                    onPaywall: { reason, replacesForm in openPlacePaywall(reason, replacesForm: replacesForm) }
                )
            )
        case .placeDetail(let miffId, let placeId):
            PlaceDetailView(
                miffId: miffId,
                placeId: placeId,
                dependencies: environment.placeDetailDependencies(),
                navigation: PlaceDetailNavigation(
                    onBack: { pop() },
                    onEdit: { open(.placeForm(placeId: placeId, miffId: miffId)) },
                    onGone: { leavePlaceDetail() }
                )
            )
        case .placeRequestForm, .placeRequestDetail:
            // Une demande d'ajout d'un lieu (LIEU-REQ) : le formulaire, ou le détail d'une demande.
            PlaceRequestRouteView(
                route: route,
                environment: environment,
                model: profileRequests,
                actions: PlaceRequestRouteActions(
                    onBack: { pop() },
                    onFormEnd: { finishPlaceForm($0) },
                    // Une zone de danger sans Miff+ : l'offre s'ouvre PAR-DESSUS le formulaire (rien n'a été envoyé).
                    onPaywall: { openPlacePaywall($0, replacesForm: false) }
                )
            )
        case .create, .join, .miff, .settings, .colorsInfo:
            EmptyView()
        }
    }

    /// LE point d'entrée de l'offre, pour tous les déclencheurs (4e lieu, zone de danger, 2e Miff, « Accepter » d'une demande) : en plein
    /// écran, avec un NOUVEL affichage à chaque fois (la croix de 3 secondes repart de zéro). Deux touchers rapprochés n'en ouvrent qu'un.
    func presentPaywall(_ reason: PaywallReason) {
        if paywall == nil {
            paywall = PaywallPresentation(reason: reason)
        }
    }

    /// « Ouvrir la Miff » : l'écran de saisie du code est remplacé par l'écran de cette Miff.
    private func openExisting(_ miffId: String) {
        if !path.isEmpty {
            path.removeLast()
        }
        open(.miff(miffId))
    }

    /// Seul l'écran de CETTE Miff est quitté : une autre Miff ouverte derrière (Premium) reste où elle est.
    private func acknowledge(_ notice: LostNotice) {
        directory.dismissNotice()
        // L'écran de cette Miff, et les détails de ses lieux ouverts par-dessus, partent ; une autre Miff derrière reste.
        path.removeAll { $0.belongs(to: notice.miffId) }
    }

    /// La personne connectée a-t-elle créé cette Miff ? (le champ `ownerUid` de l'annuaire ; inconnu : non.)
    private func isCreator(of miffId: String) -> Bool {
        PlaceViewerRole.isCreator(ownerUid: directory.state.ownerUid(of: miffId), myUid: environment.session.currentUid)
    }

    func open(_ route: MiffRoute) {
        // Un créateur entre dans un lieu ou dans le formulaire d'un nouveau : les listes de lieux du Profil seront relues à leur retour.
        profilePlaces.routeOpened(route) { isCreator(of: $0) }
        // Une demande est écrite ou reprise là : les listes de demandes sont relues à leur retour.
        if route.isRequestScreen {
            profileRequests.onRequestsMayChange()
        }
        // L'écran d'une Miff s'ouvre : ses membres ont pu changer, la carte du Profil la relira à sa prochaine apparition (voir `invalidate`).
        if case .miff(let miffId) = route {
            memberPreviews.invalidate(miffId: miffId)
        }
        path.openOnce(route)
    }

    private func pop() {
        if !path.isEmpty {
            path.removeLast()
        }
    }

    private func signOut() {
        Task {
            await environment.session.signOut()
        }
    }
}
