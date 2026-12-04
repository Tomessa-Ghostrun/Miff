// Quelques assertions portent un message en clair : elles dépassent la limite de ligne.
// swiftlint:disable line_length
import SwiftUI
import UIKit
import XCTest
@testable import Miff

/// Où la bannière Miff+ des Réglages est branchée (ticket `reglages-banniere-miff-plus.md`, critères SB1, SB5, SB11, SB16 à SB18, SB20, SB22, SB23, SB25) : vérifié sur les SOURCES (comme
/// `PaywallSourcesTests`, parce que les hôtes demandent tout l'environnement de l'app) et sur un vrai rendu pour les mesures. Miroir de `MiffPlusBannerWiringTest` d'Android.
@MainActor
final class MiffPlusBannerWiringTests: XCTestCase {
    private var iosRoot: URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent() // Main
            .deletingLastPathComponent() // MiffTests
            .deletingLastPathComponent() // ios
    }

    /// Le code d'un fichier, sans les commentaires.
    private func code(_ relative: String) throws -> String {
        let url = iosRoot.appendingPathComponent(relative)
        guard FileManager.default.fileExists(atPath: url.path) else {
            throw XCTSkip("Fichier introuvable (\(url.path)).")
        }
        let text = try String(contentsOf: url, encoding: .utf8)
        let withoutBlocks = text.replacingOccurrences(of: "/\\*[\\s\\S]*?\\*/", with: "", options: .regularExpression)
        return withoutBlocks.components(separatedBy: "\n").map { $0.components(separatedBy: "//").first ?? $0 }.joined(separator: "\n")
    }

    private func count(of needle: String, in text: String) -> Int {
        text.components(separatedBy: needle).count - 1
    }

    // MARK: - Seuls les Réglages complets donnent une carte (SB5)

    func testOnlyTheFullSettingsGiveABannerAndTheOnboardingHostNeverDoes() throws {
        let destination = try code("Miff/Views/Settings/SettingsDestinationView.swift")
        let hosts = try code("Miff/Views/Miff/MiffHosts.swift")

        // UN seul endroit construit l'entrée, et c'est la liste des Réglages.
        XCTAssertEqual(count(of: "MiffPlusBannerEntry(", in: destination), 1)
        XCTAssertTrue(destination.contains("SettingsListView(actions: actions, restricted: restricted, banner: entry)"))
        XCTAssertTrue(destination.contains("miffPlusBannerFor(directory: directory, restricted: restricted"))
        // Deux hôtes créent les Réglages : l'onboarding (restreints, sans Miff) ne donne NI la liste des Miffs NI l'offre ; l'hôte connecté donne les deux.
        XCTAssertEqual(count(of: "SettingsDestinationView(", in: hosts), 2)
        let calls = hosts.components(separatedBy: "SettingsDestinationView(").dropFirst().map { $0.components(separatedBy: "\n            )").first ?? "" }
        XCTAssertTrue(calls[0].contains("restricted: true"), "l'onboarding : les Réglages restreints")
        XCTAssertFalse(calls[0].contains("directory:"))
        XCTAssertFalse(calls[0].contains("onOpenOffer"))
        XCTAssertTrue(calls[1].contains("directory: directory.state"))
        XCTAssertTrue(calls[1].contains("onOpenOffer: { presentPaywall(.subscription) }"))
    }

    func testTheRestrictedListNeverDrawsTheBannerEvenIfOneWereGiven() throws {
        let list = try code("Miff/Views/Settings/SettingsScreens.swift")

        XCTAssertTrue(list.contains("MiffPlusBannerSlot(entry: restricted ? nil : banner)"))
    }

    // MARK: - Un toucher ouvre l'offre existante, rien de plus (SB11, SB16, SB20)

    func testATapOpensTheExistingOfferWithTheReasonAbonnementAndNothingElse() throws {
        let destination = try code("Miff/Views/Settings/SettingsDestinationView.swift")
        let view = try code("Miff/Views/Settings/MiffPlusBannerView.swift")
        let model = try code("Miff/ViewModels/MiffPlusBannerViewModel.swift")
        let rule = try code("Miff/Models/Subscription/MiffPlusBanner.swift")
        let hosts = try code("Miff/Views/Miff/MiffHosts.swift")

        // La carte reçoit LE geste de la ligne « Abonnement » (`onOpenOffer`) : même offre, même raison (`.subscription`), même croix après 3 s, mêmes événements
        // `paywall_shown` / `paywall_dismissed` avec `trigger = subscription`, et le compteur de l'offre périodique remis à zéro à l'affichage (`onShown`).
        XCTAssertTrue(destination.contains("MiffPlusBannerEntry(variant: $0, onOpen: onOpenOffer)"))
        XCTAssertTrue(hosts.contains("onOpenOffer: { presentPaywall(.subscription) }"))
        XCTAssertTrue(hosts.contains("onShown: { environment.periodicPaywall.rules.onPaywallDisplayed() }"))
        // Aucun appel de plus à l'offre, aucune raison, aucun événement, aucune règle périodique touchée depuis la bannière ou les Réglages.
        for (name, text) in [("vue", view), ("modèle", model), ("règle", rule), ("destination", destination)] {
            XCTAssertFalse(text.contains("presentPaywall"), name)
            XCTAssertFalse(text.contains("PaywallReason"), name)
            XCTAssertFalse(text.contains("PeriodicPaywallRules") || text.contains("periodicPaywall"), name)
            XCTAssertFalse(text.contains("onPaywallDisplayed"), name)
            XCTAssertFalse(text.contains("tracker"), name)
        }
    }

    func testTheBannerFollowsThePurchaseSwitchThroughTheCoordinatorLikeTheOfferAndReadsNothingWhenItIsOff() throws {
        let destination = try code("Miff/Views/Settings/SettingsDestinationView.swift")
        let model = try code("Miff/ViewModels/MiffPlusBannerViewModel.swift")

        XCTAssertTrue(destination.contains("purchaseOn: environment.premium.coordinator != nil"))
        XCTAssertTrue(destination.contains("subscriptions: environment.premium.subscriptions"))
        XCTAssertTrue(model.contains("guard purchaseOn, !restricted, !started, let subscriptions else"))
        XCTAssertTrue(destination.contains("await banner.start(restricted: restricted)"))
    }

    func testThePeriodicOfferStillOnlyOpensOverTheTabsSoNeverOverTheSettings() throws {
        // SB18 : Réglages est un écran empilé (`path` n'est pas vide) ; l'offre périodique exige `path.isEmpty`.
        let hosts = try code("Miff/Views/Miff/MiffHosts.swift")

        XCTAssertTrue(hosts.contains("environment: environment, directory: directory, onTabs: path.isEmpty && paywall == nil,"))
        let situation = PeriodicPaywallSituation(
            miffPlus: false, tabsInFront: false, updateScreenOpen: false, keyboardOpen: false, messageOpen: false,
            ownAlertInProgress: false, lovedOneAlertUnseen: false
        )
        XCTAssertTrue(situation.forbidden, "onglets pas devant (Réglages empilé) : jamais d'offre périodique")
    }

    // MARK: - Cohabitation avec l'offre périodique (SB16, SB17)

    func testOpeningTheOfferByTheBannerResetsTheCounterAndMarksTheSession() {
        let box = PeriodicClockBox()
        let counter = MemoryPeriodicStore()
        counter.value = 9
        let rules = PeriodicPaywallRules(store: counter, clock: { box.now }, openingsBetween: PeriodicPaywallDefaults.openingsBetween)
        rules.onForeground()
        rules.onShellShown()
        XCTAssertEqual(counter.value, 10, "dixième ouverture : due")

        // La bannière n'est PAS une ouverture : la voir ou la toucher ne passe pas par `onForeground`. Le compteur ne bouge que quand l'offre est à l'écran.
        rules.onPaywallDisplayed()

        XCTAssertEqual(counter.value, 0)
        rules.onTouch(pressed: true)
        rules.onActivation()
        rules.onTouch(pressed: false)
        box.advance(PeriodicPaywallDefaults.quietAfterTouchMillis)
        counter.value = 10
        XCTAssertEqual(rules.evaluate(calmSituation()), .no, "elle vient de voir l'offre : aucune apparition périodique dans cette session")
    }

    // MARK: - La carte est le PREMIER élément et les lignes existantes ne bougent pas (SB1, SB25)

    func testTheBannerIsTheFirstElementOfTheScrollingContentAndAboutStaysTheLastRow() throws {
        let list = try code("Miff/Views/Settings/SettingsScreens.swift")
        let afterFrame = try XCTUnwrap(list.range(of: "MiffFrame(title: L10n.string(\"settings_title\")"))
        let body = String(list[afterFrame.upperBound...])
        let stack = try XCTUnwrap(body.range(of: "VStack(spacing: 0) {"))

        XCTAssertTrue(
            String(body[stack.upperBound...]).trimmingCharacters(in: .whitespacesAndNewlines).hasPrefix("MiffPlusBannerSlot(entry:"),
            "la carte est le premier élément de la pile qui défile, avant la première ligne"
        )
        XCTAssertEqual(SettingsAccess.rows(restricted: false), [.myInfo, .account, .notifications, .language, .privacy, .about], "lignes inchangées, même ordre")
        XCTAssertEqual(SettingsAccess.rows(restricted: false).last, .about)
        XCTAssertEqual(SettingsAccess.rows(restricted: true).last, .about)
    }

    func testTheSpaceUnderTheCardIsMoreThanBetweenTwoRows() throws {
        let view = try code("Miff/Views/Settings/MiffPlusBannerView.swift")

        XCTAssertTrue(view.contains(".padding(.bottom, Spacing.lg)"), "24 pt sous la carte")
        XCTAssertGreaterThan(Spacing.lg, Spacing.sm, "plus que l'espace entre deux lignes (8 pt de marge verticale par ligne)")
    }

    // MARK: - Les jetons du paywall, jamais des valeurs copiées (décision du PM, 2026-12-02)

    func testTheCardUsesTheTokensOfTheOfferNotCopiedValues() throws {
        let card = try code("Miff/Views/Settings/MiffPlusBannerView.swift")
        let paywall = try code("Miff/Views/Paywall/PaywallScreen.swift")
        let tokens = try code("Miff/DesignSystem/ShapeTokens.swift")

        // Le MÊME fond que l'offre (un seul jeton) et le MÊME style de titre (`gradient/brand-title`, `title/bold-24`).
        XCTAssertTrue(card.contains(".fill(gradientPaywallBackground)"))
        XCTAssertTrue(paywall.contains(".background(gradientPaywallBackground.ignoresSafeArea())"), "l'offre lit le même jeton")
        XCTAssertTrue(tokens.contains("let gradientPaywallBackground = gradientAuthBackground"))
        XCTAssertTrue(card.contains("gradientBrandTitle.mask"))
        XCTAssertTrue(card.contains(".miffTextStyle(textTitleBold24)"))
        XCTAssertTrue(paywall.contains(".miffTextStyle(textTitleBold24)\n                .miffBrandTitleFill()"), "l'accroche de l'offre : le même style")
        XCTAssertTrue(card.contains("colorActionPrimaryTint20"), "la pastille des lignes de Réglages")
        XCTAssertTrue(card.contains("colorTextDescription"), "texte secondaire en couleur standard, pas en dégradé")
        // Aucune couleur, dégradé, ombre ou contour écrits à la main dans la carte.
        let forbidden = try NSRegularExpression(
            pattern: "(^|[^A-Za-z])Color\\(|UIColor|0x[0-9A-Fa-f]{6}|LinearGradient\\(|miffShadow|\\.shadow\\(|\\.stroke\\(|\\.strokeBorder|\\.border\\(|colorStatus|colorTextError"
        )
        XCTAssertNil(forbidden.firstMatch(in: card, range: NSRange(card.startIndex..., in: card)), "ni contour, ni ombre, ni couleur d'alerte")
    }

    // MARK: - Accessibilité (SB22, SB23)

    func testTheCardIsOneButtonNamedTitleAndTextWithTheActionAsHint() throws {
        let card = try code("Miff/Views/Settings/MiffPlusBannerView.swift")

        XCTAssertTrue(card.contains(".accessibilityElement(children: .ignore)"))
        XCTAssertTrue(card.contains(".accessibilityLabel(Text(verbatim: [title, detail].joined(separator: \", \")))"))
        XCTAssertTrue(card.contains(".accessibilityHint(Text(verbatim: L10n.string(\"settings_banner_action_a11y\")))"))
        XCTAssertTrue(card.contains(".accessibilityAddTraits(.isButton)"))
        XCTAssertEqual(count(of: "accessibilityHidden(true)", in: card), 2, "la pastille et le chevron sont décoratifs")
    }

    func testTheCardOnlyReceivesTouchesOnceFullyShownAndAppearsAtOnceWithReducedMotion() throws {
        let card = try code("Miff/Views/Settings/MiffPlusBannerView.swift")
        let list = try code("Miff/Views/Settings/SettingsScreens.swift")

        XCTAssertTrue(card.contains(".allowsHitTesting(settled)"))
        XCTAssertTrue(card.contains("MiffPlusBannerDefaults.fadeMillis"))
        XCTAssertTrue(card.contains("if reduceMotion {\n                settled = true"))
        XCTAssertTrue(list.contains(".animation(reduceMotion ? nil : bannerAnimation, value: banner?.variant)"), "instantané si les animations sont réduites")
        XCTAssertTrue(card.contains(".transition(.opacity)"))
    }

    // MARK: - Mesures sur un vrai rendu (SB1, SB3, SB23)

    private let width: CGFloat = 342

    private func height(of view: some View) -> CGFloat {
        UIHostingController(rootView: view).sizeThatFits(in: CGSize(width: width, height: .greatestFiniteMagnitude)).height
    }

    private func slot(_ variant: MiffPlusBannerVariant, _ size: DynamicTypeSize) -> some View {
        MiffPlusBannerSlot(entry: MiffPlusBannerEntry(variant: variant, onOpen: {})).environment(\.dynamicTypeSize, size)
    }

    func testWithoutAnEntryTheSlotDrawsNothingAndKeepsNoRoom() {
        XCTAssertEqual(height(of: MiffPlusBannerSlot(entry: nil)), 0, accuracy: 0.5)
    }

    func testTheCardIsAtLeast72PointsHighPlus24UnderItAtEverySizeAndInBothVariants() {
        for variant in [MiffPlusBannerVariant.discover, .comingSoon] {
            for size in [DynamicTypeSize.xSmall, .large, .accessibility3] {
                let drawn = height(of: slot(variant, size))
                XCTAssertGreaterThanOrEqual(drawn, MiffPlusBannerLayout.minHeight + Spacing.lg - 0.5, "\(variant) \(size)")
                XCTAssertGreaterThanOrEqual(MiffPlusBannerLayout.minHeight, Spacing.minTouchTarget, "cible tactile")
            }
        }
    }

    func testTheCardGrowsWithTheLargestTextSizeInsteadOfCuttingTheText() {
        let normal = height(of: slot(.comingSoon, .large))
        let largest = height(of: slot(.comingSoon, .accessibility5))

        XCTAssertGreaterThan(largest, normal * 1.5, "le texte passe à la ligne : la carte est plus haute, rien n'est coupé")
    }
}
// swiftlint:enable line_length
