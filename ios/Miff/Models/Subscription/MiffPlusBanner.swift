import Foundation

// La bannière Miff+ en PREMIÈRE position des Réglages (ticket `docs/tickets/reglages-banniere-miff-plus.md`, SET-BANNER-I ; décisions D1 à D17 du PM, 2026-12-01, et sa décision du
// 2026-12-02 : première position, même dégradé que l'offre). Parité avec Android (`MiffPlusBanner.kt` : mêmes noms, mêmes conditions, mêmes cas de tests).
//
// LOGIQUE PURE : aucune classe d'écran, aucun stockage, aucune lecture, aucun événement. La table du ticket (§5) se teste ici, état par état.
//
// CONFIDENTIALITÉ (D6, D13) : la bannière ne se ferme pas, donc RIEN n'est gardé sur le téléphone pour elle ; aucun événement d'analyse n'est ajouté (l'offre qu'elle ouvre
// envoie les événements existants `paywall_shown` et `paywall_dismissed` avec le déclencheur `subscription`) ; ni prix ni essai n'y sont écrits (ils sont lus du store, dans l'offre).

/// L'interrupteur UNIQUE de la bannière (D16) : une ligne, aucun réglage distant. À `false`, la bannière disparaît partout (une PR d'une ligne, testée).
enum MiffPlusBannerDefaults {
    static let enabled = true

    /// Le fondu et l'ouverture de la place de la carte, en millisecondes (instantanés quand la personne a réduit les animations). Même durée qu'Android.
    static let fadeMillis = 200
}

/// Les mots de la bannière : ils suivent l'achat (`PremiumServices.coordinator`, le même fait que l'offre), la bannière n'a aucun interrupteur propre (ticket §6.1).
enum MiffPlusBannerVariant: Equatable {
    /// L'achat est ouvert : « Découvre Miff+ ».
    case discover
    /// L'achat n'est pas ouvert (tout build distribué aujourd'hui) : « Miff+ arrive bientôt ». Rien n'est vendu.
    case comingSoon
}

/// Ce que l'écran sait au moment de décider. Tout est de l'état, rien n'est personnel.
struct MiffPlusBannerSituation: Equatable {
    /// Les Réglages COMPLETS (la personne a une Miff). Faux dans les Réglages restreints d'un compte sans Miff (D10) : jamais de bannière.
    var fullSettings: Bool
    /// Miff+ tel que la liste des Miffs le porte : vrai ou faux quand le SERVEUR l'a dit (`PeriodicPaywallSituation.miffPlus(of:)`), nil tant qu'on ne le sait pas (chargement,
    /// lecture échouée, formule venue du cache seul : une estimation n'est pas un droit, V3). La liste est remise à jour tout de suite à chaque achat ou restauration.
    var premium: Bool?
    /// L'achat est allumé dans ce build : les mots, et la lecture de l'état détaillé.
    var purchaseOn: Bool
    /// L'état détaillé lu du serveur, SEULEMENT quand `purchaseOn` (nil = pas encore lu ou lecture échouée). C'est lui qui distingue un abonnement suspendu (`on_hold`) ou remboursé
    /// (`revoked`) d'un compte gratuit. Ignoré quand l'achat est éteint (aucun de ces états n'existe alors, D4).
    var status: SubscriptionStatus?
    /// Une veille de PREM-FIN est en cours (V5, D9) : la bannière reste cachée. Toujours faux tant que PREM-FIN n'est pas livré sur iOS.
    var watchInProgress = false
}

enum MiffPlusBannerRules {
    /// Les mots à dessiner, ou nil quand il n'y a pas de bannière. Visible si et seulement si TOUT est vrai (ticket §5) :
    /// V1 Réglages complets ; V2 aucun droit Miff+ (essai, actif, annulé, grâce, accordé à la main, autre store : tous rendent `premium` vrai) ; V3 la formule est confirmée par le
    /// serveur ; V4 ni suspendu ni remboursé (un abonnement EXPIRÉ, lui, voit la bannière) ; V5 aucune veille de PREM-FIN.
    static func variantFor(
        _ situation: MiffPlusBannerSituation,
        enabled: Bool = MiffPlusBannerDefaults.enabled
    ) -> MiffPlusBannerVariant? {
        guard enabled, situation.fullSettings, !situation.watchInProgress else {
            return nil
        }
        // Pas connu (ou seulement une estimation du cache), ou Miff+ est allumé : rien.
        guard situation.premium == false else {
            return nil
        }
        if situation.purchaseOn && !statusAllowsBanner(situation.status) {
            return nil
        }
        return situation.purchaseOn ? .discover : .comingSoon
    }

    private static func statusAllowsBanner(_ status: SubscriptionStatus?) -> Bool {
        // L'achat est allumé et l'état détaillé n'est pas lu (pas encore, ou la lecture a échoué) : on ne peut pas exclure un abonnement suspendu ou remboursé, donc ni bannière
        // ni place réservée.
        guard let read = status else {
            return false
        }
        // La liste dit « gratuit » mais l'état dit qu'il y a un droit (une course juste après un achat) : jamais d'offre à un abonné.
        if read.hasAccess {
            return false
        }
        if case .store(let subscription) = read {
            return subscription.state != .onHold && subscription.state != .revoked
        }
        return true
    }
}

/// Ce que dessinent les Réglages pour la bannière : les mots, et ce que fait un toucher (l'offre existante, raison « Abonnement »). Nil = aucune bannière.
struct MiffPlusBannerEntry {
    let variant: MiffPlusBannerVariant
    let onOpen: () -> Void
}

/// Le pont entre l'écran et la règle : la liste des Miffs telle que l'hôte la tient (seule une formule CONFIRMÉE par le serveur compte), l'état détaillé du modèle de la bannière.
func miffPlusBannerFor(
    directory: DirectoryState,
    restricted: Bool,
    status: SubscriptionStatus?,
    purchaseOn: Bool,
    watchInProgress: Bool = false
) -> MiffPlusBannerVariant? {
    MiffPlusBannerRules.variantFor(
        MiffPlusBannerSituation(
            fullSettings: !restricted,
            premium: PeriodicPaywallSituation.miffPlus(of: directory),
            purchaseOn: purchaseOn,
            status: status,
            watchInProgress: watchInProgress
        )
    )
}
