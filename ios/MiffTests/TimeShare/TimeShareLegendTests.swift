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
}
