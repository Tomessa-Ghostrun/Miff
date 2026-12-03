import Foundation

// CONFIDENTIALITÉ, pour ce fichier : les noms de lieux sont lus ICI dans la liste actuelle des lieux et restent en mémoire, pour l'écran
// seulement ; chaque type qui en porte cache son contenu dans `description` (aucune ligne de journal, aucun événement, aucun rapport de
// plantage ne doit pouvoir montrer un lieu, une durée ou un pourcentage : critère TS-4).

/// Ce que le calcul sait d'un lieu de la Miff, tel que la liste actuelle le dit (nom, catégorie et type ne sont jamais gardés dans le journal).
struct TimeSharePlace: Equatable, CustomStringConvertible {
    let id: String
    let name: String
    let type: PlaceType
    let category: PlaceCategory?

    init(id: String, name: String, type: PlaceType, category: PlaceCategory?) {
        self.id = id
        self.name = name
        self.type = type
        self.category = category
    }

    init(_ place: Place) {
        self.init(id: place.id, name: place.name, type: place.type, category: place.category)
    }

    var description: String {
        "TimeSharePlace(redacted)"
    }
}

/// Une ligne de la légende, dans l'ordre de l'anneau (sens horaire depuis midi).
enum TimeShareRowKind: Equatable {
    /// Un lieu de confiance nommé (son identifiant).
    case place(String)
    /// « {n} autres lieux » : les lieux de confiance au-delà des 5 nommés (n = leur nombre).
    case otherPlaces(Int)
    /// « Zone de danger » : UNE ligne agrégée (n = nombre de lieux de ce type où du temps a été passé).
    case danger(Int)
    case elsewhere
}

struct TimeShareRow: Equatable, CustomStringConvertible {
    let kind: TimeShareRowKind
    /// Le nom actuel du lieu (seulement pour `.place`).
    let name: String?
    let category: PlaceCategory?
    let millis: Int
    /// Pourcentage entier ; 0 pour une part réelle de moins de 1 % (affichée « < 1 % »).
    let percent: Int
    let isUnderOnePercent: Bool

    var description: String {
        "TimeShareRow(redacted)"
    }
}

/// Une ligne du détail de la zone de danger (un lieu) : la somme des pourcentages égale celui de la ligne agrégée.
struct TimeShareDangerDetail: Equatable, CustomStringConvertible {
    let placeId: String
    let name: String
    let category: PlaceCategory?
    let millis: Int
    let percent: Int
    let isUnderOnePercent: Bool

    var description: String {
        "TimeShareDangerDetail(redacted)"
    }
}

struct TimeShareResult: Equatable, CustomStringConvertible {
    let windowDays: Int
    let measuredMillis: Int
    let rows: [TimeShareRow]
    let dangerDetails: [TimeShareDangerDetail]
    /// Au centre de l'anneau : la somme des lieux de confiance SEULEMENT (ni zone de danger ni « Ailleurs »).
    let trustedPercent: Int

    /// Combien de lieux de confiance la légende montre au plus : 3, ou 2 quand la ligne « Zone de danger » est présente (Révision 6, ticket
    /// `profil-repartition-temps` §5.2 point 3 ; mêmes valeurs qu'Android).
    static let legendPlaceLimit = 3
    static let legendPlaceLimitWithDanger = 2

    /// Les lignes de la légende (indices dans `rows`, dans l'ordre de l'anneau), Révision 6, décision du PM du 2026-12-03 :
    /// - les lieux de confiance qui ont du temps (part réelle > 0, même « < 1 % »), les 3 plus longs (égalité de durée : le plus tôt dans
    ///   l'anneau), les 2 plus longs seulement quand la ligne « Zone de danger » est présente ; un lieu sans temps n'a pas de ligne ;
    /// - la ligne « Zone de danger » si et seulement si sa part arrondie est d'au moins 1 % ;
    /// - la ligne « Hors-zone » si et seulement si sa part réelle est > 0 (jamais « 0 % ») : elle n'est plus évincée ;
    /// - jamais de ligne « {n} autres lieux » (elle reste dans l'anneau et dans la description du lecteur d'écran).
    /// L'anneau garde TOUTES ses tranches ; les lignes de la légende ne totalisent donc pas toujours 100 %.
    var legendIndices: [Int] {
        let danger = rows.indices.first { index in
            if case .danger = rows[index].kind {
                return rows[index].millis > 0 && rows[index].percent >= 1
            }
            return false
        }
        let limit = danger == nil ? Self.legendPlaceLimit : Self.legendPlaceLimitWithDanger
        let places = rows.indices.filter { index in
            if case .place = rows[index].kind {
                return rows[index].millis > 0
            }
            return false
        }
        let longest = places.sorted { left, right in
            rows[left].millis != rows[right].millis ? rows[left].millis > rows[right].millis : left < right
        }.prefix(limit)
        let elsewhere = rows.indices.filter { index in
            if case .elsewhere = rows[index].kind {
                return rows[index].millis > 0
            }
            return false
        }
        return (Array(longest) + [danger].compactMap { $0 } + elsewhere).sorted()
    }

    /// L'encart « Tu as passé x % de ton temps dans tes zones de confiance » : MASQUÉ quand x (le pourcentage du centre) vaut 0 %, sans
    /// phrase de remplacement ni espace vide (Révision 6, ticket §5.4). Le centre de l'anneau, lui, reste affiché dans tous les cas.
    var showsSummary: Bool {
        trustedPercent >= 1
    }

    var description: String {
        "TimeShareResult(redacted)"
    }
}

enum TimeShareOutcome: Equatable, CustomStringConvertible {
    /// Moins de 3 jours d'historique (depuis le DÉBUT du suivi de la Miff sur ce téléphone) : aucun graphique, aucun pourcentage.
    /// `daysLeft` : les jours qui restent avant le seuil d'historique (de 3 à 1), pour « Ton graphique arrive dans X jours ».
    case notEnough(daysLeft: Int)
    /// Le seuil de 3 jours est passé mais RIEN n'a été mesuré dans la fenêtre (la personne n'est jamais entrée dans un lieu) : aucun graphique,
    /// et surtout pas de décompte qui resterait bloqué à « dans 1 jour » : un texte qui dit ce qui manque.
    case noTimeMeasured
    case ready(TimeShareResult)

    var description: String {
        "TimeShareOutcome(redacted)"
    }
}
