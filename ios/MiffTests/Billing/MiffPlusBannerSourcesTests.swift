// Quelques assertions portent un message en clair : elles dépassent la limite de ligne.
// swiftlint:disable line_length
import XCTest
@testable import Miff

/// Ce que la bannière Miff+ des Réglages ne fait JAMAIS et ce qu'elle dit (ticket `reglages-banniere-miff-plus.md`, critères SB9, SB10, SB14, SB20), vérifié sur les SOURCES et sur le
/// catalogue de textes : rien n'est gardé sur le téléphone, aucun événement n'est ajouté, aucun chiffre ni prix dans les textes, les six langues. Miroir de `MiffPlusBannerRulesTest` d'Android.
@MainActor
final class MiffPlusBannerSourcesTests: XCTestCase {
    // MARK: - SB14 : rien n'est gardé ; SB20 : aucun événement

    private var iosRoot: URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent() // Billing
            .deletingLastPathComponent() // MiffTests
            .deletingLastPathComponent() // ios
    }

    /// Le code d'un fichier, sans les commentaires (`//`, `///`, `/* */`).
    private func code(_ relative: String) throws -> String {
        let url = iosRoot.appendingPathComponent(relative)
        guard FileManager.default.fileExists(atPath: url.path) else {
            throw XCTSkip("Fichier introuvable (\(url.path)).")
        }
        let text = try String(contentsOf: url, encoding: .utf8)
        let withoutBlocks = text.replacingOccurrences(of: "/\\*[\\s\\S]*?\\*/", with: "", options: .regularExpression)
        return withoutBlocks.components(separatedBy: "\n").map { line in
            line.components(separatedBy: "//").first ?? line
        }.joined(separator: "\n")
    }

    func testTheRuleItsViewModelAndItsCardKeepNothingOnThePhoneAndTrackNothing() throws {
        let files = [
            "Miff/Models/Subscription/MiffPlusBanner.swift",
            "Miff/ViewModels/MiffPlusBannerViewModel.swift",
            "Miff/Views/Settings/MiffPlusBannerView.swift"
        ]
        let forbidden = try NSRegularExpression(
            pattern: "UserDefaults|AppStorage|SceneStorage|FileManager|Keychain|Firestore|setData|\\.write\\(|Analytics|tracker|track\\("
        )
        for path in files {
            let source = try code(path)
            let found = forbidden.firstMatch(in: source, range: NSRange(source.startIndex..., in: source))
            XCTAssertNil(found, "\(path) ne doit rien stocker, écrire ni suivre")
        }
    }

    func testTheBannerHasNoSwitchOfItsOwnNoRemoteSettingNoEvent() throws {
        let rule = try code("Miff/Models/Subscription/MiffPlusBanner.swift")
        XCTAssertTrue(rule.contains("static let enabled = true"))
        XCTAssertFalse(rule.contains("RemoteConfig"))
        XCTAssertFalse(rule.contains("BuildFlavor"), "aucun drapeau de build propre à la bannière : elle suit l'achat")
        let project = try String(contentsOf: iosRoot.appendingPathComponent("project.yml"), encoding: .utf8)
        XCTAssertFalse(project.contains("MIFF_PLUS_BANNER"))
        for path in ["Miff/Models/Analytics/AnalyticsEvent.swift", "Miff/Models/Analytics/AnalyticsContract.swift"] {
            if let events = try? code(path) {
                XCTAssertFalse(events.lowercased().contains("banner"), "\(path) : aucun événement pour la bannière")
            }
        }
    }

    // MARK: - SB9, SB10 : les textes, dans les six langues

    func testTheTextsOfTheBannerHaveNoNumberNoCurrencyNoPriceAndNoAlarmWordInEveryLanguage() throws {
        let url = iosRoot.appendingPathComponent("Miff/Resources/Localizable.xcstrings")
        guard FileManager.default.fileExists(atPath: url.path) else {
            throw XCTSkip("Catalogue source introuvable (\(url.path)).")
        }
        let root = try XCTUnwrap(JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any])
        let catalog = try XCTUnwrap(root["strings"] as? [String: [String: Any]])
        let keys = [
            "settings_banner_title", "settings_banner_body", "settings_banner_soon_title",
            "settings_banner_soon_body", "settings_banner_action_a11y"
        ]
        let forbidden = try NSRegularExpression(
            pattern: "[0-9]|[€$£]|%|!|urgent|dernière chance|n'attends plus|tu rates|last chance|don't miss|hurry|dringend|letzte Chance|urgente|última oportunidad|ultima possibilità|última hipótese",
            options: .caseInsensitive
        )
        XCTAssertEqual(Set(catalog.keys.filter { $0.hasPrefix("settings_banner_") }), Set(keys), "les cinq clés, ni plus ni moins")
        let languages = try I18nRegistry.shipped()
        XCTAssertGreaterThanOrEqual(languages.count, 6)
        for key in keys {
            let entry = try XCTUnwrap(catalog[key])
            let localizations = try XCTUnwrap(entry["localizations"] as? [String: Any])
            for language in languages {
                let unit = (localizations[language] as? [String: Any])?["stringUnit"] as? [String: Any]
                let value = try XCTUnwrap(unit?["value"] as? String, "\(language)/\(key) manque")
                XCTAssertFalse(value.trimmingCharacters(in: .whitespaces).isEmpty, "\(language)/\(key) est vide")
                let found = forbidden.firstMatch(in: value, range: NSRange(value.startIndex..., in: value))
                XCTAssertNil(found, "\(language)/\(key) : ni chiffre, ni prix, ni mot d'alarme : \(value)")
            }
        }
    }

    func testTheGermanTextsKeepTheGlossaryTermTrustedPlaces() throws {
        // Glossaire G47 : « vertraute Orte » ; la décision du PM est de ne pas changer ces valeurs.
        XCTAssertEqual(L10n.string("settings_banner_title", bundle: try languageBundle("de")), "Entdecke Miff+")
        XCTAssertTrue(L10n.string("settings_banner_body", bundle: try languageBundle("de")).contains("vertraute Orte"))
    }

    private func languageBundle(_ code: String) throws -> Bundle {
        let path = try XCTUnwrap(Bundle.main.path(forResource: code, ofType: "lproj"), "\(code).lproj")
        return try XCTUnwrap(Bundle(path: path))
    }
}
// swiftlint:enable line_length
