// Quelques assertions portent un message en clair : elles dépassent la limite de ligne.
// swiftlint:disable line_length
import XCTest
@testable import Miff

/// La règle de visibilité de la bannière Miff+ des Réglages, ÉTAT PAR ÉTAT (ticket `reglages-banniere-miff-plus.md`, tableau du §5 ; critères SB1 à SB7, SB9, SB14, SB21).
/// Miroir de `MiffPlusBannerRulesTest` d'Android : mêmes cas, mêmes noms. La règle est une fonction pure : aucune plateforme, aucun stockage, aucune lecture.
@MainActor
final class MiffPlusBannerRulesTests: XCTestCase {
    private func store(_ state: StoreState, source: SubscriptionSource = .googlePlay) -> SubscriptionStatus {
        .store(StoreSubscription(source: source, state: state, plan: .yearly, expiresAtMillis: 1_000, test: false))
    }

    private func situation(
        premium: Bool?,
        purchaseOn: Bool,
        status: SubscriptionStatus? = nil,
        fullSettings: Bool = true,
        watch: Bool = false
    ) -> MiffPlusBannerSituation {
        MiffPlusBannerSituation(
            fullSettings: fullSettings, premium: premium, purchaseOn: purchaseOn, status: status, watchInProgress: watch
        )
    }

    private func variant(_ situation: MiffPlusBannerSituation) -> MiffPlusBannerVariant? {
        MiffPlusBannerRules.variantFor(situation)
    }

    // MARK: - Visible (SB1, SB4)

    func testAFreeAccountWithAConfirmedPlanSeesTheComingSoonVariantWhenThePurchaseIsOff() {
        XCTAssertEqual(variant(situation(premium: false, purchaseOn: false)), .comingSoon)
    }

    func testAFreeAccountWithAConfirmedPlanSeesTheDiscoverVariantWhenThePurchaseIsOnAndTheStatusIsFree() {
        XCTAssertEqual(variant(situation(premium: false, purchaseOn: true, status: .free)), .discover)
    }

    func testAnExpiredSubscriptionSeesTheBanner() {
        XCTAssertEqual(variant(situation(premium: false, purchaseOn: true, status: store(.expired))), .discover)
    }

    func testAManualGrantThatIsOverIsAFreeAccountAndSeesTheBanner() {
        // `interpretSubscription` lit un accès à la main terminé comme `.free` : le même cas visible qu'un compte qui n'a jamais eu Miff+.
        let over = interpretSubscription(EntitlementDocument(active: true, expiresAtMillis: 10, source: "manual"), nowMillis: 20)

        XCTAssertEqual(over, .free)
        XCTAssertEqual(variant(situation(premium: false, purchaseOn: true, status: over)), .discover)
        XCTAssertEqual(variant(situation(premium: false, purchaseOn: false)), .comingSoon)
    }

    func testAPendingPurchaseHasNoRightSoTheBannerStaysAndTheOfferSaysItIsBeingChecked() {
        // Un paiement différé n'écrit rien dans `entitlements` : le compte se lit comme gratuit. C'est l'offre, pas la bannière, qui dit « Ton paiement est en cours de validation ».
        XCTAssertEqual(variant(situation(premium: false, purchaseOn: true, status: .free)), .discover)
    }

    // MARK: - Jamais (SB2)

    func testNeverWhenMiffPlusIsOnWhateverTheSourceAndWhateverThePurchaseSwitch() {
        // Essai, actif, annulé non expiré, grâce, à la main, autre store : la liste des Miffs dit « premium » pour chacun.
        for purchaseOn in [false, true] {
            XCTAssertNil(variant(situation(premium: true, purchaseOn: purchaseOn, status: nil)))
            for state in [StoreState.trial, .active, .canceled, .grace] {
                XCTAssertNil(variant(situation(premium: true, purchaseOn: purchaseOn, status: store(state))), "\(state)")
            }
            XCTAssertNil(variant(situation(premium: true, purchaseOn: purchaseOn, status: .manual(expiresAtMillis: 1_000))))
            XCTAssertNil(
                variant(situation(premium: true, purchaseOn: purchaseOn, status: store(.active, source: .appStore)))
            )
        }
    }

    func testNeverWhenTheStatusSaysThereIsARightEvenIfTheListStillSaysFree() {
        // Une course juste après un achat : un droit l'emporte toujours.
        for state in [StoreState.trial, .active, .canceled, .grace] {
            XCTAssertNil(variant(situation(premium: false, purchaseOn: true, status: store(state))), "\(state)")
        }
        XCTAssertNil(variant(situation(premium: false, purchaseOn: true, status: .manual(expiresAtMillis: 1_000))))
    }

    // MARK: - Jamais tant que c'est inconnu (SB3)

    func testNeverWhileThePlanIsNotConfirmedLoadingFailedOrOnlyFromTheCache() {
        // nil couvre : la liste charge, est indisponible, ou la formule ne vient que du cache du téléphone (`premiumKnown` faux).
        XCTAssertNil(variant(situation(premium: nil, purchaseOn: false)))
        XCTAssertNil(variant(situation(premium: nil, purchaseOn: true, status: .free)))
    }

    func testWithThePurchaseOnNeverBeforeTheStatusIsReadOrWhenItsReadFailed() {
        // Aucun repère de chargement non plus : nil ne dessine rien et ne garde aucune place.
        XCTAssertNil(variant(situation(premium: false, purchaseOn: true, status: nil)))
    }

    // MARK: - Jamais (SB4)

    func testNeverForASuspendedOrRefundedSubscription() {
        XCTAssertNil(variant(situation(premium: false, purchaseOn: true, status: store(.onHold))))
        XCTAssertNil(variant(situation(premium: false, purchaseOn: true, status: store(.revoked))))
        XCTAssertNil(variant(situation(premium: false, purchaseOn: true, status: store(.onHold, source: .appStore))))
    }

    func testWithThePurchaseOffTheStatusIsIgnoredNothingIsReadSoNothingCanBeSuspended() {
        // Le modèle ne lit rien quand l'achat est éteint (SB21) ; même si un état était donné, seule la formule de la liste décide.
        XCTAssertEqual(variant(situation(premium: false, purchaseOn: false, status: store(.onHold))), .comingSoon)
    }

    // MARK: - Jamais (SB5, SB6)

    func testNeverInTheRestrictedSettings() {
        for purchaseOn in [false, true] {
            XCTAssertNil(
                variant(situation(premium: false, purchaseOn: purchaseOn, status: .free, fullSettings: false)),
                "achat allumé : \(purchaseOn)"
            )
        }
    }

    func testNeverDuringAPremFinWatchAndBackAfterIt() {
        let free = situation(premium: false, purchaseOn: true, status: .free)

        var watching = free
        watching.watchInProgress = true
        XCTAssertNil(variant(watching))
        XCTAssertNil(variant(situation(premium: false, purchaseOn: false, watch: true)))
        // Après la veille (« terminée ») : de nouveau visible pour un compte sans Miff+.
        XCTAssertEqual(variant(free), .discover)
    }

    func testTheWatchIsFalseByDefaultUntilPremFinProvidesIt() {
        XCTAssertFalse(MiffPlusBannerSituation(fullSettings: true, premium: false, purchaseOn: false, status: nil).watchInProgress)
    }

    // MARK: - L'interrupteur (D16)

    func testTheSwitchIsOnAndOffRemovesTheBannerEverywhere() {
        XCTAssertTrue(MiffPlusBannerDefaults.enabled)
        XCTAssertNil(MiffPlusBannerRules.variantFor(situation(premium: false, purchaseOn: false), enabled: false))
        XCTAssertNil(
            MiffPlusBannerRules.variantFor(situation(premium: false, purchaseOn: true, status: .free), enabled: false)
        )
    }

    func testTheFadeLastsTwoHundredMillisecondsLikeOnAndroid() {
        XCTAssertEqual(MiffPlusBannerDefaults.fadeMillis, 200)
    }

    // MARK: - Toute la table du ticket, d'un bloc

    private struct TableRow {
        let name: String
        let situation: MiffPlusBannerSituation
        let expected: MiffPlusBannerVariant?

        init(_ name: String, _ situation: MiffPlusBannerSituation, _ expected: MiffPlusBannerVariant?) {
            self.name = name
            self.situation = situation
            self.expected = expected
        }
    }

    func testTheWholeTableOfTheTicket() {
        let discover = MiffPlusBannerVariant.discover
        let soon = MiffPlusBannerVariant.comingSoon
        let rows: [TableRow] = [
            TableRow("free, confirmed, purchase on", situation(premium: false, purchaseOn: true, status: .free), discover),
            TableRow("free, confirmed, purchase off", situation(premium: false, purchaseOn: false), soon),
            TableRow("trial", situation(premium: true, purchaseOn: true, status: store(.trial)), nil),
            TableRow("active", situation(premium: true, purchaseOn: true, status: store(.active)), nil),
            TableRow("canceled, not expired", situation(premium: true, purchaseOn: true, status: store(.canceled)), nil),
            TableRow("grace", situation(premium: true, purchaseOn: true, status: store(.grace)), nil),
            TableRow("manual, valid", situation(premium: true, purchaseOn: true, status: .manual(expiresAtMillis: 9)), nil),
            TableRow("manual, over", situation(premium: false, purchaseOn: true, status: .free), discover),
            TableRow("other store, valid", situation(premium: true, purchaseOn: true, status: store(.active, source: .appStore)), nil),
            TableRow("on_hold", situation(premium: false, purchaseOn: true, status: store(.onHold)), nil),
            TableRow("revoked", situation(premium: false, purchaseOn: true, status: store(.revoked)), nil),
            TableRow("expired, no watch", situation(premium: false, purchaseOn: true, status: store(.expired)), discover),
            TableRow("expired, watch", situation(premium: false, purchaseOn: true, status: store(.expired), watch: true), nil),
            TableRow("restricted Settings", situation(premium: false, purchaseOn: true, status: .free, fullSettings: false), nil),
            TableRow("offline, cache only", situation(premium: nil, purchaseOn: true, status: .free), nil),
            TableRow("read failed", situation(premium: false, purchaseOn: true, status: nil), nil)
        ]
        for row in rows {
            XCTAssertEqual(variant(row.situation), row.expected, row.name)
        }
    }

    // MARK: - La liste des Miffs telle que l'hôte la tient (SB3, SB5, SB13)

    private func ready(premium: Bool, known: Bool = true, miffs: Int = 1) -> DirectoryState {
        let summaries = (0..<miffs).map { MiffSummary(id: "\(testMiffId)\($0)", name: "Chez nous") }
        return .ready(
            DirectoryReady(miffs: summaries, activeId: summaries.first?.id, premium: premium, fromCache: !known, premiumKnown: known)
        )
    }

    private func bridge(_ directory: DirectoryState, restricted: Bool = false, purchaseOn: Bool = false) -> MiffPlusBannerVariant? {
        miffPlusBannerFor(directory: directory, restricted: restricted, status: .free, purchaseOn: purchaseOn)
    }

    func testThePlanOfTheListMustBeConfirmedByTheServerAndAPurchaseHidesTheBannerAtOnce() {
        // Pas lue, indisponible, ou venue du cache seul (hors connexion) : aucune bannière (SB3).
        XCTAssertNil(bridge(.loading))
        XCTAssertNil(bridge(.unavailable))
        XCTAssertNil(bridge(ready(premium: false, known: false)))
        // Gratuit confirmé : la bannière. La liste est remise à jour tout de suite à la confirmation d'un achat (`MiffDirectory.onPremiumGranted`) : la bannière s'en va avec.
        XCTAssertEqual(bridge(ready(premium: false)), .comingSoon)
        XCTAssertEqual(bridge(ready(premium: false), purchaseOn: true), .discover)
        XCTAssertNil(bridge(ready(premium: true)))
    }

    func testTheRestrictedSettingsNeverGetABannerEvenWhenTheListIsReadAndFree() {
        XCTAssertNil(bridge(ready(premium: false), restricted: true))
        XCTAssertNil(bridge(ready(premium: false, miffs: 0), restricted: true), "un compte sans Miff")
        XCTAssertNil(bridge(ready(premium: false), restricted: true, purchaseOn: true))
    }

    func testAPurchaseConfirmedAfterTheReturnHidesTheBannerWithoutReopeningTheScreen() async {
        // Le même état de la liste que l'écran lit : avant l'achat, la bannière ; après `onPremiumGranted`, plus rien. Aucune relance de l'écran n'y entre.
        let repository = FakeMiffRepository()
        repository.myMiffsResult = .loaded(
            MyMiffs(
                miffs: [MiffSummary(id: testMiffId, name: "A")], lost: [], premium: false, fromCache: false, premiumKnown: true
            )
        )
        let directory = MiffDirectory(
            repository: repository, currentUid: { "uid-1" }, activeStore: MemoryActiveMiffStore(),
            cache: FakeCachePurger(timeline: Timeline())
        )
        await directory.refresh()
        XCTAssertEqual(bridge(directory.state), .comingSoon)

        directory.onPremiumGranted()

        XCTAssertNil(bridge(directory.state))
    }
}
// swiftlint:enable line_length
