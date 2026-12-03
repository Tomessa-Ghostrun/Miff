import XCTest
@testable import Miff

/// La légende de la carte « Répartition du temps » et son encart de synthèse, Révision 6 (décision du PM, 2026-12-03 ; ticket
/// `docs/tickets/profil-repartition-temps.md` §5.2 point 3, §5.4, §6.3 T24 à T39) : la légende ne montre que les lieux de confiance
/// réellement fréquentés (3 au plus, 2 quand la ligne « Zone de danger » est présente, égalité de durée : le plus tôt dans l'anneau), la ligne
/// « Zone de danger » dès 1 %, « Hors-zone » si sa part est > 0, jamais de ligne « {n} autres lieux » ; l'encart est masqué à 0 %. Mêmes cas
/// chiffrés qu'Android. La description VoiceOver liste tout et cite la zone de danger une seule fois.
final class TimeShareLegendTests: XCTestCase {
    private typealias Scn = TimeShareFixtures

    // MARK: - Les lignes construites à la main (la règle pure)

    /// Une ligne : `percent` est la part arrondie (0 : « < 1 % » ou rien).
    private func row(
        _ kind: TimeShareRowKind,
        _ hours: Double,
        percent: Int = 10,
        name: String? = nil
    ) -> TimeShareRow {
        TimeShareRow(
            kind: kind, name: name, category: nil, millis: Int(hours * Double(TimeShareLimits.hourMillis)),
            percent: percent, isUnderOnePercent: percent == 0 && hours > 0
        )
    }

    private func result(_ rows: [TimeShareRow], trustedPercent: Int = 0) -> TimeShareResult {
        TimeShareResult(
            windowDays: 7, measuredMillis: rows.reduce(0) { $0 + $1.millis }, rows: rows, dangerDetails: [],
            trustedPercent: trustedPercent
        )
    }

    private func place(_ id: String, _ hours: Double) -> TimeShareRow {
        row(.place(id), hours, name: id)
    }

    func testALegendOfFourLinesOrLessShowsEverything() {
        XCTAssertEqual(result([place("a", 10)]).legendIndices, [0], "un seul lieu")
        XCTAssertEqual(result([place("a", 10), row(.elsewhere, 5)]).legendIndices, [0, 1])
        let four = [place("a", 40), place("b", 30), row(.danger(1), 20), row(.elsewhere, 10)]
        XCTAssertEqual(result(four).legendIndices, [0, 1, 2, 3], "2 lieux + zone de danger + Hors-zone")
    }

    func testTheThreeLongestPlacesAreShownInTheOrderOfTheRingAndHorsZoneIsNeverEvicted() {
        let rows = [
            place("a", 50), place("b", 40), place("c", 5), place("d", 30), place("e", 20), row(.elsewhere, 10)
        ]

        XCTAssertEqual(result(rows).legendIndices, [0, 1, 3, 5], "c et e : anneau seulement")
    }

    func testTheOtherPlacesLineIsNeverInTheLegend() {
        let rows = [
            place("a", 50), place("b", 40), place("c", 30), row(.otherPlaces(2), 20), row(.elsewhere, 10)
        ]

        XCTAssertEqual(result(rows).legendIndices, [0, 1, 2, 4])
    }

    func testADangerZoneOfAtLeastOnePercentLimitsThePlacesToTwoAndKeepsHorsZone() {
        let rows = [
            place("a", 50), place("b", 40), place("c", 30), place("d", 20), row(.danger(1), 2, percent: 1),
            row(.elsewhere, 25)
        ]

        XCTAssertEqual(result(rows).legendIndices, [0, 1, 4, 5], "c et d : anneau seulement")
    }

    func testADangerZoneJustUnderOnePercentHasNoLineAndThePlaceLimitStaysThree() {
        let rows = [
            place("a", 50), place("b", 40), place("c", 30), row(.danger(1), 1, percent: 0), place("d", 20),
            place("e", 10)
        ]

        XCTAssertEqual(result(rows).legendIndices, [0, 1, 2], "pas de ligne « < 1 % », 3 lieux")
    }

    func testADangerZoneThatIsTheBiggestPartStillLimitsThePlacesToTwo() {
        let rows = [place("a", 50), row(.danger(2), 40, percent: 30), place("b", 30), place("c", 20), place("d", 5)]

        XCTAssertEqual(result(rows).legendIndices, [0, 1, 2])
    }

    func testSingleNullAndTinyParts() {
        XCTAssertEqual(result([place("a", 10)]).legendIndices, [0], "un seul lieu")
        XCTAssertEqual(result([]).legendIndices, [])
        let few = [place("a", 50), row(.danger(1), 1, percent: 0), row(.elsewhere, 5)]
        XCTAssertEqual(result(few).legendIndices, [0, 2])
        let zero = [place("a", 50), place("b", 40), place("c", 30), place("d", 20), row(.danger(1), 0, percent: 0)]
        XCTAssertEqual(result(zero).legendIndices, [0, 1, 2], "3 lieux au plus ; aucune ligne à 0 %")
    }

    func testAPartWithoutTimeNeverHasALine() {
        let rows = [place("a", 50), place("b", 0), place("c", 0), row(.elsewhere, 0), row(.danger(1), 0, percent: 0)]

        XCTAssertEqual(result(rows).legendIndices, [0])
    }

    func testTiesKeepTheOrderOfTheRingAndTheDangerZoneStillWins() {
        let rows = [
            place("a", 10), place("b", 10), place("c", 10), place("d", 10), place("e", 10),
            row(.danger(1), 10, percent: 15)
        ]

        // Égalité parfaite : les 2 premiers lieux de l'anneau, puis la zone de danger.
        XCTAssertEqual(result(rows).legendIndices, [0, 1, 5])
        XCTAssertEqual(result(Array(rows.prefix(5))).legendIndices, [0, 1, 2], "sans zone de danger : les 3 premiers")
    }

    func testTheLongestPlacesAreChosenByDurationEvenIfTheRowsAreNotSorted() {
        let rows = [place("a", 10), place("b", 40), place("c", 30), place("d", 20), row(.elsewhere, 5)]

        XCTAssertEqual(result(rows).legendIndices, [1, 2, 3, 4])
    }

    func testTheSummaryIsHiddenAtZeroPercentAndShownFromOnePercent() {
        XCTAssertFalse(result([place("a", 10)], trustedPercent: 0).showsSummary)
        XCTAssertTrue(result([place("a", 10)], trustedPercent: 1).showsSummary)
        XCTAssertTrue(result([place("a", 10)], trustedPercent: 100).showsSummary)
    }

    // MARK: - Les résultats réels (VoiceOver)

    func testTheDangerLineOfARealResultIsInTheLegendFromOnePercentAndCitedOnceByVoiceOver() throws {
        // 4 lieux et Hors-zone plus longs ; une zone de danger de 4 h (1,7 %) : elle est dans la légende, pas dans la description.
        let segments: [TimeShareFixtures.Segment] = [
            (.trusted, "p1", 40), (.out, nil, 30), (.trusted, "p2", 30), (.out, nil, 30), (.trusted, "p3", 25),
            (.out, nil, 20), (.trusted, "p4", 20), (.out, nil, 20), (.danger, "r1", 4), (.out, nil, 20)
        ]
        let gym = TimeSharePlace(id: "p4", name: "Gym", type: .trusted, category: nil)
        let places = [Scn.home, Scn.sport, Scn.work, gym, Scn.risk1]
        let real = try XCTUnwrap(Scn.ready(Scn.compute(Scn.timeline(segments), places: places, days: 30)))

        let kinds = real.legendIndices.map { real.rows[$0].kind }
        let spoken = try XCTUnwrap(TimeShareTexts.spokenSummary(real, locale: Locale(identifier: "en_US")))

        XCTAssertEqual(kinds, [.place("p1"), .place("p2"), .danger(1), .elsewhere])
        XCTAssertFalse(spoken.contains(TimeShareTexts.dangerZones(1)), spoken)
        XCTAssertTrue(spoken.contains("Bureau"), "un lieu que la légende ne montre pas est dit : \(spoken)")
        XCTAssertTrue(spoken.contains("Gym"), spoken)
    }

    func testAUnderOnePercentDangerOfARealResultHasNoLineAndIsSpokenOnce() throws {
        // La même journée avec une zone de danger de 1 h (0,4 %) : pas de ligne, mais la description la cite une fois (« < 1 % »).
        let segments: [TimeShareFixtures.Segment] = [
            (.trusted, "p1", 40), (.out, nil, 30), (.trusted, "p2", 30), (.out, nil, 30), (.trusted, "p3", 25),
            (.out, nil, 20), (.trusted, "p4", 20), (.out, nil, 20), (.danger, "r1", 1), (.out, nil, 20)
        ]
        let gym = TimeSharePlace(id: "p4", name: "Gym", type: .trusted, category: nil)
        let places = [Scn.home, Scn.sport, Scn.work, gym, Scn.risk1]
        let real = try XCTUnwrap(Scn.ready(Scn.compute(Scn.timeline(segments), places: places, days: 30)))

        let kinds = real.legendIndices.map { real.rows[$0].kind }
        let spoken = try XCTUnwrap(TimeShareTexts.spokenSummary(real, locale: Locale(identifier: "en_US")))

        XCTAssertEqual(kinds, [.place("p1"), .place("p2"), .place("p3"), .elsewhere])
        XCTAssertEqual(spoken.components(separatedBy: TimeShareTexts.dangerZones(1)).count - 1, 1, spoken)
    }

    func testWithOnlyADangerZoneTheRingHasNothingToSayAndIsHidden() {
        let only = result([row(.danger(1), 10, percent: 100)])

        XCTAssertEqual(only.legendIndices, [0], "sa ligne est dans la légende")
        XCTAssertNil(TimeShareTexts.spokenSummary(only), "déjà dite par sa ligne : l'anneau est simplement caché")
    }

    func testTheDescriptionListsEveryPartOfTheRingIncludingTheOnesTheLegendHides() throws {
        // T10 : 7 lieux. Légende : les 3 plus longs + Hors-zone ; description : les 5 nommés, « 2 autres lieux », Hors-zone.
        let places = (1...7).map { TimeSharePlace(id: "p\($0)", name: "Lieu \($0)", type: .trusted, category: nil) }
        var segments: [TimeShareFixtures.Segment] = []
        for index in 1...7 {
            segments.append((.trusted, "p\(index)", Double(15 - index)))
            segments.append((.out, nil, 1))
        }
        let real = try XCTUnwrap(Scn.ready(Scn.compute(Scn.timeline(segments), places: places)))

        let spoken = try XCTUnwrap(TimeShareTexts.spokenSummary(real, locale: Locale(identifier: "en_US")))

        XCTAssertEqual(real.legendIndices, [0, 1, 2, 6])
        for index in 1...5 {
            XCTAssertTrue(spoken.contains("Lieu \(index) "), "« Lieu \(index) » est dit : \(spoken)")
        }
        let others = TimeShareTexts.name(of: real.rows[5])
        XCTAssertTrue(spoken.contains(others), "« {n} autres lieux » est dit : \(spoken)")
        XCTAssertTrue(spoken.contains(TimeShareTexts.name(of: real.rows[6])), spoken)
    }

    func testTwoPlacesOfExactlyTheSameDurationAreRankedByPlaceIdentifierWhateverTheListOrder() throws {
        // Deux lieux de confiance de 24 h chacun, déclarés dans l'ordre inverse de leurs identifiants.
        let late = TimeSharePlace(id: "pB", name: "B", type: .trusted, category: nil)
        let early = TimeSharePlace(id: "pA", name: "A", type: .trusted, category: nil)
        let facts = Scn.timeline([(.trusted, "pB", 24), (.out, nil, 10), (.trusted, "pA", 24), (.out, nil, 10)])

        for places in [[late, early], [early, late]] {
            let real = try XCTUnwrap(Scn.ready(Scn.compute(facts, places: places)))

            XCTAssertEqual(real.rows.prefix(2).map { $0.kind }, [.place("pA"), .place("pB")])
        }
    }

    // MARK: - T24 à T39 : les cas chiffrés de la Révision 6 (mêmes valeurs qu'Android)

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
}
