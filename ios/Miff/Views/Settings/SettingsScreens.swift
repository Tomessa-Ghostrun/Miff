import SwiftUI

/// Les gestes de la liste des Réglages.
struct SettingsActions {
    let onBack: () -> Void
    let onOpenMyInfo: () -> Void
    let onOpenAccount: () -> Void
    /// Réglages > Langue. Valeur par défaut : un aperçu qui ne montre pas cette ligne n'a rien à fournir.
    var onOpenLanguage: () -> Void = {}
    let onOpenPrivacy: () -> Void
    let onOpenNotifications: () -> Void
    /// ABOUT-1I : la ligne « À propos et aide ». Valeur par défaut : un aperçu qui ne la montre pas n'a rien à fournir.
    var onOpenAbout: () -> Void = {}
    /// SRV-8I : la ligne « Abonnement ». Nil : l'achat est éteint dans ce build (aucune ligne), ou ce sont les Réglages restreints d'un compte sans Miff.
    var onOpenSubscription: (() -> Void)?
}

/// Réglages (maquettes « réglages », ticket Profil / Réglages critère A4) : Mes informations, Mon compte, Notifications (NOTIF-2I, absente
/// des Réglages restreints), Langue, Confidentialité, et « Abonnement » SEULEMENT quand l'achat est allumé dans ce build (SRV-8I ; aucun prix dans la liste). La ligne « Langue » ouvre l'écran Langue de l'app (décision du PM du 2026-11-13, comme sur
/// Android) et dit la langue en cours ; elle n'ouvre plus les réglages de l'iPhone.
///
/// SET-BANNER-I : la seule autre chose est la carte Miff+ (`banner`, ticket `reglages-banniere-miff-plus.md`, qui remplace l'ancienne règle « aucun encart Premium dans les Réglages »,
/// A4 et B5 de `feed-profil-reglages.md`) : une carte, pas une ligne, en PREMIER élément du contenu qui défile, au-dessus de la première ligne (décision du PM du 2026-12-02 ; elle
/// avait d'abord été demandée en dernier, le 2026-12-01). « À propos et aide » reste donc le dernier élément de l'écran. Nil dans les Réglages restreints et tant que la formule n'est pas
/// confirmée par le serveur : rien n'est dessiné, aucune place n'est gardée.
struct SettingsListView: View {
    let actions: SettingsActions
    /// Un compte SANS Miff (décision du PM du 2026-11-07) : seulement Mon compte, Confidentialité et « À propos et aide » (ABOUT-1I).
    var restricted = false
    /// La carte Miff+ au-dessus de la première ligne (nil = aucune). Jamais donnée dans les Réglages restreints.
    var banner: MiffPlusBannerEntry?

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        MiffFrame(title: L10n.string("settings_title"), onBack: actions.onBack, usesCanvas: true) {
            VStack(spacing: 0) {
                // Le PREMIER élément du contenu qui défile : elle vient avant la première ligne, donc aussi juste après le bouton Retour pour VoiceOver.
                MiffPlusBannerSlot(entry: restricted ? nil : banner)
                ForEach(SettingsAccess.rows(restricted: restricted), id: \.self) { row in
                    // « À propos et aide » reste TOUJOURS la dernière ligne : « Abonnement » se glisse juste avant.
                    if row == .about, !restricted, let openSubscription = actions.onOpenSubscription {
                        subscriptionRow(openSubscription)
                    }
                    rowView(row)
                }
            }
            // L'arrivée ou le départ de la carte déplace les lignes : 200 ms (fondu et ouverture), jamais un saut ; instantané si la personne a réduit les animations.
            .animation(reduceMotion ? nil : bannerAnimation, value: banner?.variant)
        }
    }

    private var bannerAnimation: Animation {
        .easeInOut(duration: Double(MiffPlusBannerDefaults.fadeMillis) / 1000)
    }
}

extension SettingsListRow: Hashable {}

extension SettingsListView {
    fileprivate func subscriptionRow(_ openSubscription: @escaping () -> Void) -> some View {
        SettingsRow(
            systemImage: "plus",
            title: L10n.string("settings_subscription_title"),
            subtitle: L10n.string("settings_subscription_subtitle"),
            action: openSubscription
        )
    }

    @ViewBuilder
    fileprivate func rowView(_ row: SettingsListRow) -> some View {
        switch row {
        case .myInfo:
            SettingsRow(
                systemImage: "pencil",
                title: L10n.string("settings_my_info_title"),
                subtitle: L10n.string("settings_my_info_subtitle"),
                action: actions.onOpenMyInfo
            )
        case .account:
            SettingsRow(
                systemImage: "person",
                title: L10n.string("settings_account_title"),
                subtitle: L10n.string("settings_account_subtitle"),
                action: actions.onOpenAccount
            )
        case .notifications:
            SettingsRow(
                systemImage: "bell",
                title: L10n.string("notif_settings_title"),
                subtitle: L10n.string("notif_settings_subtitle"),
                action: actions.onOpenNotifications
            )
        case .language:
            SettingsRow(
                systemImage: "globe",
                title: L10n.string("settings_language_title"),
                subtitle: L10n.format("ios_settings_language_current", AppLanguageName.current),
                hint: L10n.string("ios_settings_language_hint_a11y"),
                action: actions.onOpenLanguage
            )
        case .privacy:
            SettingsRow(
                systemImage: "lock",
                title: L10n.string("settings_privacy_title"),
                subtitle: L10n.string("settings_privacy_subtitle"),
                action: actions.onOpenPrivacy
            )
        case .about:
            // ABOUT-1I : en dernier, aussi dans les Réglages restreints. La version n'est plus en pied de liste : elle est dans cet écran.
            SettingsRow(
                systemImage: "info.circle",
                title: L10n.string("about_title"),
                subtitle: L10n.string("about_row_subtitle"),
                action: actions.onOpenAbout
            )
        }
    }
}

/// « Si les détections tardent » : ce qui peut retarder une arrivée ou un départ sur un iPhone. Texte calme, sans rien promettre.
struct DetectionHelpView: View {
    let onBack: () -> Void

    var body: some View {
        MiffFrame(title: L10n.string("settings_detection_help_title"), onBack: onBack, usesCanvas: true) {
            SettingsBody(text: L10n.string("ios_detection_help_intro"))
            SettingsBody(text: L10n.string("ios_detection_help_step_location"))
            SettingsBody(text: L10n.string("ios_detection_help_step_refresh"))
            SettingsBody(text: L10n.string("ios_detection_help_step_saver"))
            SettingsBody(text: L10n.string("ios_detection_help_step_swipe"))
            SettingsBody(text: L10n.string("ios_detection_help_outro"))
            Button {
                ExternalOpener.openSystemSettings()
            } label: {
                Text("settings_privacy_open_phone_settings")
            }
            .buttonStyle(.miffSecondaryFullWidth)
        }
    }
}
