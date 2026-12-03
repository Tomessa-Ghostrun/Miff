#if DEBUG
import SwiftUI

/// La liste des Réglages avec la carte Miff+ en premier (SET-BANNER-I, ticket `reglages-banniere-miff-plus.md`, maquettes M1 à M5), seule, pour les captures de la CI
/// (`-MiffPreview settings-banner` : « Découvre Miff+ », achat allumé ; `settings-banner-soon` : « Miff+ arrive bientôt », achat éteint ; `settings-banner-none` : la liste
/// sans carte, comme pour un compte Miff+). Le VRAI écran ; aucun réseau, aucune session, aucune écriture, rien n'ouvre l'offre.
struct SettingsBannerScreenPreview: View {
    let name: String

    private var entry: MiffPlusBannerEntry? {
        switch name {
        case "settings-banner":
            return MiffPlusBannerEntry(variant: .discover, onOpen: {})
        case "settings-banner-soon":
            return MiffPlusBannerEntry(variant: .comingSoon, onOpen: {})
        default:
            return nil
        }
    }

    var body: some View {
        SettingsListView(
            actions: SettingsActions(
                onBack: {},
                onOpenMyInfo: {},
                onOpenAccount: {},
                onOpenPrivacy: {},
                onOpenNotifications: {}
            ),
            banner: entry
        )
    }
}
#endif
