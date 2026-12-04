import Combine
import Foundation

/// Ce que la bannière Miff+ des Réglages demande en plus de la liste des Miffs (ticket `reglages-banniere-miff-plus.md`, critère SB21 ; parité avec `MiffPlusBannerViewModel` d'Android).
///
/// - Achat ÉTEINT (tout build distribué aujourd'hui) : RIEN n'est lu ici. La liste des Miffs porte déjà la formule, confirmée ou non par le serveur ; aucun abonnement suspendu ni
///   remboursé ne peut exister encore (D4, et I4 de `premium-achat-reel.md` §23.1 : aucune nouvelle lecture de `entitlements` dans un build distribué). Zéro lecture de plus.
/// - Achat ALLUMÉ : UNE lecture de `entitlements/{uid}` quand les Réglages s'ouvrent (le modèle vit tant que la liste est dans la pile : « Mon compte » puis retour, ou l'offre puis
///   retour, ne relisent pas), seulement pour distinguer un abonnement suspendu (`on_hold`) ou remboursé (`revoked`) d'un compte gratuit. Jamais en boucle. Une lecture ratée laisse
///   la bannière de côté (aucune place réservée).
///
/// Rien n'est écrit nulle part : la bannière ne se ferme pas (D6), il n'y a donc aucun état à garder.
@MainActor
final class MiffPlusBannerViewModel: ObservableObject {
    /// Nil tant qu'il n'est pas lu (et quand la lecture a échoué) ; toujours nil quand l'achat est éteint.
    @Published private(set) var status: SubscriptionStatus?

    let purchaseOn: Bool
    private let subscriptions: SubscriptionRepository?
    private var started = false

    init(subscriptions: SubscriptionRepository?, purchaseOn: Bool) {
        self.subscriptions = subscriptions
        self.purchaseOn = purchaseOn
    }

    /// Appelé à l'affichage de la liste : la lecture part UNE fois, même si la liste réapparaît (retour d'un écran empilé).
    /// `restricted` : les Réglages restreints (compte sans Miff) n'ont jamais de carte, donc rien n'est lu (SB21).
    func start(restricted: Bool = false) async {
        guard purchaseOn, !restricted, !started, let subscriptions else {
            return
        }
        started = true
        let read = await subscriptions.load()
        // La liste a quitté l'écran pendant la lecture (la tâche est annulée) : ce résultat n'est pas gardé et la lecture pourra repartir à la prochaine apparition.
        guard !Task.isCancelled else {
            started = false
            return
        }
        status = read
    }
}
