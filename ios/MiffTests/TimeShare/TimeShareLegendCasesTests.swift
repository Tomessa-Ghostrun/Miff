import XCTest
@testable import Miff

/// Les cas chiffrés de la Révision 6 (décision du PM, 2026-12-03 ; ticket `docs/tickets/profil-repartition-temps.md` §6.3, T24 à T39, et les
/// lignes T10, T14, T15, T19 ajustées) : de bout en bout, du journal de faits au calcul, à l'anneau, à la légende, au centre et à l'encart.
/// Mêmes valeurs qu'Android. La règle pure de la légende est dans `TimeShareLegendTests`.
final class TimeShareLegendCasesTests: XCTestCase {
    private typealias Scn = TimeShareFixtures

    /// Les lieux du scénario : A à E (confiance, identifiants dans l'ordre alphabétique) et « Danger » (zone de danger).
    private let scenarioPlaces: [TimeSharePlace] = ["A", "B", "C", "D", "E"].map {
        TimeSharePlace(id: "p\($0)", name: $0, type: .trusted, category: nil)
    } + [TimeSharePlace(id: "rD", name: "Danger", type: .risk, category: nil)]

    /// Un segment du scénario : (état, lieu, durée en HEURES DE LA SPEC).
    private typealias Part = (PresenceState, String?, Double) // swiftlint:disable:this large_tuple

    /// Les durées de la spec (100 h mesurées) sont ramenées à 40 % (1 h de la spec = 24 min) pour rester sous le plafond de 48 h par fait ;
    /// toutes les parts sont proportionnelles, donc les pourcentages et leurs arrondis sont EXACTEMENT ceux de la spec. Les durées sont
    /// calculées en entiers (dixièmes d'heure de la spec) : aucune erreur d'arrondi flottant.
    private func scenario(_ parts: [Part]) throws -> TimeShareResult {
        let tenthMillis = 144_000
        let total = parts.reduce(0) { $0 + Int(($1.2 * 10).rounded()) * tenthMillis }
        var cursor = Scn.now - total
        let old = cursor - 10 * TimeShareLimits.dayMillis
        var facts = [PresenceFact(miffId: "m1", state: .unknown, placeId: nil, atMillis: old)]
        for (state, placeId, hours) in parts {
            facts.append(PresenceFact(miffId: "m1", state: state, placeId: placeId, atMillis: cursor))
            cursor += Int((hours * 10).rounded()) * tenthMillis
        }
        return try XCTUnwrap(Scn.ready(Scn.compute(facts, places: scenarioPlaces)))
    }

    /// « A 40 », « A <1 », « Danger 10 », « Hors-zone 15 » : une ligne lisible (nom + pourcentage de la ligne).
    private func label(_ row: TimeShareRow) -> String {
        let value = row.isUnderOnePercent ? "<1" : "\(row.percent)"
        switch row.kind {
        case .place:
            return "\(row.name ?? "?") \(value)"
        case .otherPlaces(let count):
            return "+\(count) \(value)"
        case .danger:
            return "Danger \(value)"
        case .elsewhere:
            return "Hors-zone \(value)"
        }
    }

    private func assertCase(
        _ parts: [Part],
        ring: [String],
        legend: [String],
        centre: Int,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws {
        let real = try scenario(parts)

        XCTAssertEqual(real.rows.map(label), ring, "anneau", file: file, line: line)
        XCTAssertEqual(real.rows.map { $0.percent }.reduce(0, +), 100, "somme de l'anneau", file: file, line: line)
        XCTAssertEqual(real.legendIndices.map { label(real.rows[$0]) }, legend, "légende", file: file, line: line)
        XCTAssertEqual(real.trustedPercent, centre, "centre", file: file, line: line)
        XCTAssertEqual(real.showsSummary, centre >= 1, "encart (affiché si x ≥ 1 %)", file: file, line: line)
    }

    func testT24FourPlacesVisitedTheLegendShowsThreeAndTheFourthStaysInTheRing() throws {
        try assertCase(
            [(.trusted, "pA", 40), (.trusted, "pB", 25), (.trusted, "pC", 15), (.trusted, "pD", 5), (.out, nil, 15)],
            ring: ["A 40", "B 25", "C 15", "D 5", "Hors-zone 15"],
            legend: ["A 40", "B 25", "C 15", "Hors-zone 15"],
            centre: 85
        )
        let real = try scenario(
            [(.trusted, "pA", 40), (.trusted, "pB", 25), (.trusted, "pC", 15), (.trusted, "pD", 5), (.out, nil, 15)]
        )
        let spoken = try XCTUnwrap(TimeShareTexts.spokenSummary(real, locale: Locale(identifier: "en_US")))
        XCTAssertTrue(spoken.contains("D 5%"), "D est dans la description du lecteur d'écran : \(spoken)")
        let summary = TimeShareTexts.summary(trustedPercent: real.trustedPercent, locale: Locale(identifier: "en_US"))
        XCTAssertTrue(summary.contains("85%"), summary)
    }

    func testT25ThreePlacesVisited() throws {
        try assertCase(
            [(.trusted, "pA", 50), (.trusted, "pB", 30), (.trusted, "pC", 10), (.out, nil, 10)],
            ring: ["A 50", "B 30", "C 10", "Hors-zone 10"],
            legend: ["A 50", "B 30", "C 10", "Hors-zone 10"],
            centre: 90
        )
    }

    func testT26TwoPlacesVisitedTheThirdOneHasNoLine() throws {
        try assertCase(
            [(.trusted, "pA", 55), (.trusted, "pB", 25), (.out, nil, 20)],
            ring: ["A 55", "B 25", "Hors-zone 20"],
            legend: ["A 55", "B 25", "Hors-zone 20"],
            centre: 80
        )
    }

    func testT27OnePlaceVisited() throws {
        try assertCase(
            [(.trusted, "pA", 35), (.out, nil, 65)],
            ring: ["A 35", "Hors-zone 65"],
            legend: ["A 35", "Hors-zone 65"],
            centre: 35
        )
    }

    func testT28NoPlaceVisitedHorsZoneAloneAndTheSummaryIsHidden() throws {
        try assertCase(
            [(.unknown, nil, 30), (.out, nil, 60)],
            ring: ["Hors-zone 100"],
            legend: ["Hors-zone 100"],
            centre: 0
        )
    }

    func testT29APlaceUnderOnePercentAloneHasItsLineAndTheSummaryIsHidden() throws {
        try assertCase(
            [(.trusted, "pA", 0.5), (.out, nil, 99.5)],
            ring: ["A <1", "Hors-zone 100"],
            legend: ["A <1", "Hors-zone 100"],
            centre: 0
        )
    }

    func testT30DangerAtLeastOnePercentWithThreePlacesShowsTwoPlaces() throws {
        try assertCase(
            [(.trusted, "pA", 35), (.trusted, "pB", 25), (.trusted, "pC", 15), (.danger, "rD", 10), (.out, nil, 15)],
            ring: ["A 35", "B 25", "C 15", "Danger 10", "Hors-zone 15"],
            legend: ["A 35", "B 25", "Danger 10", "Hors-zone 15"],
            centre: 75
        )
    }

    func testT31DangerUnderOnePercentHasNoLineAndTheLimitStaysThreePlaces() throws {
        let parts: [Part] = [
            (.trusted, "pA", 40), (.trusted, "pB", 30), (.trusted, "pC", 20), (.danger, "rD", 0.4), (.out, nil, 9.6)
        ]
        try assertCase(
            parts,
            ring: ["A 40", "B 30", "C 20", "Danger <1", "Hors-zone 10"],
            legend: ["A 40", "B 30", "C 20", "Hors-zone 10"],
            centre: 90
        )
        let real = try scenario(parts)
        let spoken = try XCTUnwrap(TimeShareTexts.spokenSummary(real, locale: Locale(identifier: "en_US")))
        XCTAssertTrue(spoken.contains(TimeShareTexts.dangerZones(1)), "la zone de danger < 1 % est citée : \(spoken)")
    }

    func testT32DangerAloneWithoutAnyPlaceHidesTheSummary() throws {
        try assertCase(
            [(.danger, "rD", 20), (.out, nil, 80)],
            ring: ["Danger 20", "Hors-zone 80"],
            legend: ["Danger 20", "Hors-zone 80"],
            centre: 0
        )
    }

    func testT33DangerAloneAndNothingElseHasNoHorsZoneLineAndTheSpokenSummaryIsEmpty() throws {
        let parts: [Part] = [(.danger, "rD", 30)]
        try assertCase(parts, ring: ["Danger 100"], legend: ["Danger 100"], centre: 0)
        let real = try scenario(parts)
        XCTAssertNil(TimeShareTexts.spokenSummary(real), "la ligne est un bouton, la phrase globale ne dit rien")
    }

    func testT34HorsZoneAtZeroHasNoLine() throws {
        try assertCase(
            [(.trusted, "pA", 60), (.trusted, "pB", 40)],
            ring: ["A 60", "B 40"],
            legend: ["A 60", "B 40"],
            centre: 100
        )
    }

    func testT35FourWayTieExcludesTheLatestPlaceInTheRing() throws {
        try assertCase(
            [(.trusted, "pA", 25), (.trusted, "pB", 25), (.trusted, "pC", 25), (.trusted, "pD", 25)],
            ring: ["A 25", "B 25", "C 25", "D 25"],
            legend: ["A 25", "B 25", "C 25"],
            centre: 100
        )
    }

    func testT36RoundingTieGoesToTheEarliestPlaceInTheRing() throws {
        try assertCase(
            [(.trusted, "pA", 10), (.trusted, "pB", 10), (.trusted, "pC", 10)],
            ring: ["A 34", "B 33", "C 33"],
            legend: ["A 34", "B 33", "C 33"],
            centre: 100
        )
    }

    func testT37TieForSecondPlaceWithoutDangerKeepsTheEarliestTwo() throws {
        try assertCase(
            [(.trusted, "pA", 30), (.trusted, "pB", 20), (.trusted, "pC", 20), (.trusted, "pD", 20), (.out, nil, 10)],
            ring: ["A 30", "B 20", "C 20", "D 20", "Hors-zone 10"],
            legend: ["A 30", "B 20", "C 20", "Hors-zone 10"],
            centre: 90
        )
    }

    func testT38TieForSecondPlaceWithDangerKeepsOnlyTwoPlaces() throws {
        try assertCase(
            [(.trusted, "pA", 30), (.trusted, "pB", 20), (.trusted, "pC", 20), (.danger, "rD", 10), (.out, nil, 20)],
            ring: ["A 30", "B 20", "C 20", "Danger 10", "Hors-zone 20"],
            legend: ["A 30", "B 20", "Danger 10", "Hors-zone 20"],
            centre: 70
        )
    }

    func testT39DangerWithOnlyTwoPlacesShowsFourLines() throws {
        try assertCase(
            [(.trusted, "pA", 40), (.trusted, "pB", 30), (.danger, "rD", 10), (.out, nil, 20)],
            ring: ["A 40", "B 30", "Danger 10", "Hors-zone 20"],
            legend: ["A 40", "B 30", "Danger 10", "Hors-zone 20"],
            centre: 70
        )
    }

    // MARK: - T10, T14, T15, T19 : lignes ajustées par la Révision 6

    func testT10SevenPlacesTheLegendShowsTheThreeLongestAndNoOtherPlacesLine() throws {
        let places = (1...7).map { TimeSharePlace(id: "p\($0)", name: "Lieu \($0)", type: .trusted, category: nil) }
        var segments: [TimeShareFixtures.Segment] = []
        for index in 1...7 {
            segments.append((.trusted, "p\(index)", Double(15 - index)))
            segments.append((.out, nil, 1))
        }
        let result = try XCTUnwrap(Scn.ready(Scn.compute(Scn.timeline(segments), places: places)))

        let kinds = result.rows.map { $0.kind }

        XCTAssertEqual(kinds[5], .otherPlaces(2), "l'anneau garde « 2 autres lieux »")
        XCTAssertEqual(result.legendIndices.map { kinds[$0] }, [.place("p1"), .place("p2"), .place("p3"), .elsewhere])
        XCTAssertEqual(result.rows.map { $0.percent }.reduce(0, +), 100)
    }

    func testT14NeverInAPlaceHasHorsZoneAloneAndNoSummary() throws {
        let segments: [TimeShareFixtures.Segment] = [
            (.out, nil, 40), (.unknown, nil, 1), (.out, nil, 40), (.unknown, nil, 1), (.out, nil, 20)
        ]
        let facts = Scn.timeline(segments)
        let result = try XCTUnwrap(Scn.ready(Scn.compute(facts, places: [Scn.home, Scn.sport])))

        XCTAssertEqual(result.trustedPercent, 0)
        XCTAssertEqual(result.legendIndices, [0], "Hors-zone 100 %")
        XCTAssertFalse(result.showsSummary)
    }

    func testT15OnePlaceAt30PercentShowsTwoLinesAndTheSummary() throws {
        let facts = Scn.timeline([(.trusted, "p1", 15), (.out, nil, 35), (.trusted, "p1", 15), (.out, nil, 35)])
        let result = try XCTUnwrap(Scn.ready(Scn.compute(facts, places: [Scn.home])))

        XCTAssertEqual(result.legendIndices, [0, 1])
        XCTAssertEqual(result.rows.map { $0.percent }, [30, 70])
        XCTAssertEqual(result.trustedPercent, 30)
        XCTAssertTrue(result.showsSummary)
    }

    func testT19TwoDangerPlacesAreOneLegendLine() throws {
        let segments: [TimeShareFixtures.Segment] = [
            (.trusted, "p1", 25), (.out, nil, 19), (.trusted, "p1", 25), (.out, nil, 19), (.danger, "r1", 10),
            (.out, nil, 19), (.trusted, "p1", 25), (.out, nil, 19), (.danger, "r2", 14), (.trusted, "p1", 25)
        ]
        let places = [Scn.home, Scn.risk1, Scn.risk2]
        let result = try XCTUnwrap(Scn.ready(Scn.compute(Scn.timeline(segments), places: places, days: 14)))

        XCTAssertEqual(result.legendIndices.map { result.rows[$0].kind }, [.place("p1"), .danger(2), .elsewhere])
        XCTAssertEqual(result.rows.map { $0.percent }, [50, 12, 38])
    }
}
