// Quelques assertions portent un message en clair : elles dépassent la limite de ligne.
// swiftlint:disable line_length
import XCTest
@testable import Miff

/// Ce que la bannière Miff+ des Réglages LIT (ticket `reglages-banniere-miff-plus.md`, SB3, SB4, SB7, SB21) : RIEN quand l'achat est éteint, UNE lecture du serveur quand il est allumé,
/// jamais en boucle, jamais d'écriture. Miroir de `MiffPlusBannerViewModelTest` d'Android.
@MainActor
final class MiffPlusBannerViewModelTests: XCTestCase {
    private let now = 10_000
    private let store = StubSubscriptionStore()

    private func repository() -> SubscriptionRepository {
        SubscriptionRepository(store: store, currentUid: { "uid-1" }, nowMillis: { [moment = now] in moment })
    }

    private func freeList() -> DirectoryState {
        .ready(
            DirectoryReady(
                miffs: [MiffSummary(id: testMiffId, name: "Chez nous")], activeId: testMiffId, premium: false,
                fromCache: false, premiumKnown: true
            )
        )
    }

    private func banner(_ model: MiffPlusBannerViewModel, purchaseOn: Bool) -> MiffPlusBannerVariant? {
        miffPlusBannerFor(directory: freeList(), restricted: false, status: model.status, purchaseOn: purchaseOn)
    }

    func testWithThePurchaseOffNothingIsReadAtAll() async {
        let model = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: false)

        await model.start()

        XCTAssertEqual(store.reads, 0)
        XCTAssertNil(model.status)
        // La liste des Miffs décide seule.
        XCTAssertEqual(banner(model, purchaseOn: false), .comingSoon)
    }

    func testWithNoRepositoryAtAllNothingIsReadEitherWhateverTheSwitch() async {
        // Un build sans achat n'a pas de lecture d'abonnement (`PremiumServices.subscriptions` est nil) : le modèle ne plante pas et ne lit rien.
        let model = MiffPlusBannerViewModel(subscriptions: nil, purchaseOn: true)

        await model.start()

        XCTAssertNil(model.status)
        XCTAssertNil(banner(model, purchaseOn: true), "achat allumé sans état lu : pas de bannière")
    }

    func testWithThePurchaseOnTheServerIsReadOnceAndNeverAgain() async {
        let model = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: true)

        await model.start()
        XCTAssertEqual(store.reads, 1)
        XCTAssertEqual(model.status, .free)
        // La liste réapparaît (retour de « Mon compte », retour de l'offre) : aucune lecture de plus.
        await model.start()
        await model.start()

        XCTAssertEqual(store.reads, 1, "jamais en boucle")
        XCTAssertEqual(banner(model, purchaseOn: true), .discover)
    }

    func testWithThePurchaseOnAFailedReadLeavesTheBannerOut() async {
        store.failure = URLError(.notConnectedToInternet)
        let model = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: true)

        await model.start()

        XCTAssertNil(model.status)
        XCTAssertNil(banner(model, purchaseOn: true), "aucune bannière, aucune place réservée")
    }

    func testASuspendedOrRefundedSubscriptionHidesTheBanner() async {
        for state in ["on_hold", "revoked"] {
            let local = StubSubscriptionStore()
            local.document = EntitlementDocument(active: false, expiresAtMillis: now - 1, source: "google_play", state: state)
            let model = MiffPlusBannerViewModel(
                subscriptions: SubscriptionRepository(store: local, currentUid: { "uid-1" }, nowMillis: { [moment = now] in moment }),
                purchaseOn: true
            )

            await model.start()

            XCTAssertNil(banner(model, purchaseOn: true), state)
        }
    }

    func testAnExpiredSubscriptionSeesTheBanner() async {
        store.document = EntitlementDocument(active: false, expiresAtMillis: now - 1, source: "google_play", state: "expired")
        let model = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: true)

        await model.start()

        XCTAssertEqual(banner(model, purchaseOn: true), .discover)
    }

    func testAnActiveRightReadAtTheServerHidesTheBannerEvenIfTheListWasStaleAndSaidFree() async {
        store.document = EntitlementDocument(active: true, expiresAtMillis: now + 1_000, source: "app_store", state: "active")
        let model = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: true)

        await model.start()

        XCTAssertNil(banner(model, purchaseOn: true))
    }

    func testANewAccountGetsANewModelSoNothingIsKeptBetweenTwoAccounts() async {
        // SB7 : le modèle n'est pas un singleton et ne garde rien hors de lui-même ; un autre compte a un autre modèle, donc une autre lecture.
        let first = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: true)
        await first.start()
        store.document = EntitlementDocument(active: true, expiresAtMillis: now + 1_000, source: "manual")
        let second = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: true)

        await second.start()

        XCTAssertEqual(store.reads, 2)
        XCTAssertEqual(first.status, .free)
        XCTAssertEqual(second.status, .manual(expiresAtMillis: now + 1_000))
    }

    func testInTheRestrictedSettingsNothingIsReadEvenWithThePurchaseOn() async {
        let model = MiffPlusBannerViewModel(subscriptions: repository(), purchaseOn: true)

        await model.start(restricted: true)

        XCTAssertEqual(store.reads, 0, "SB21 : un compte sans Miff n'a jamais de carte, donc aucune lecture")
        XCTAssertNil(model.status)
    }

    func testAReadCancelledByLeavingTheScreenIsNotKeptAndRunsAgainOnTheNextAppearance() async {
        let slow = FirstReadSlowStore()
        let model = MiffPlusBannerViewModel(
            subscriptions: SubscriptionRepository(store: slow, currentUid: { "uid-1" }, nowMillis: { [moment = now] in moment }),
            purchaseOn: true
        )

        let first = Task { await model.start() }
        first.cancel()
        await first.value
        XCTAssertNil(model.status, "la lecture annulée ne laisse aucun état")
        slow.slow = false

        await model.start()

        XCTAssertEqual(model.status, .free, "la lecture repart à la prochaine apparition")
        XCTAssertGreaterThanOrEqual(slow.reads, 1)
    }
}

/// Un magasin qui attend longtemps tant que `slow` est vrai (donc annulable), puis répond tout de suite : pas de document.
private final class FirstReadSlowStore: SubscriptionStore {
    var slow = true
    private(set) var reads = 0

    func read(uid: String) async throws -> EntitlementDocument? {
        reads += 1
        if slow {
            try await Task.sleep(nanoseconds: 30_000_000_000)
        }
        return nil
    }
}
// swiftlint:enable line_length
