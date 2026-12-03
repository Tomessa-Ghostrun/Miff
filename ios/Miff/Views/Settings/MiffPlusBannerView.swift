import SwiftUI

/// La carte Miff+ en PREMIER élément du contenu qui défile des Réglages, au-dessus de la première ligne (ticket `reglages-banniere-miff-plus.md` ; décision du PM du 2026-12-02 :
/// première position, même dégradé que l'offre ; fiche `design/screens/reglages-banniere.md`).
///
/// - Rien n'est dessiné, et aucune place n'est gardée, quand `entry` est nil.
/// - Elle apparaît en fondu, et sa place s'ouvre avec : l'arrivée (ou le départ après un achat) DÉPLACE les lignes en dessous, c'est ce mouvement de 200 ms qui évite qu'une ligne ne
///   saute sous le doigt. L'animation est posée par `SettingsListView` sur toute la pile (elle y est nulle quand la personne a réduit les animations : apparition instantanée).
/// - Elle ne se touche qu'une fois entièrement affichée (pas de toucher fantôme sur une carte à moitié transparente, R5).
/// - 24 pt dessous (plus qu'entre deux lignes, pour qu'on ne la prenne pas pour une ligne de plus) ; au-dessus, seulement l'espace habituel sous l'en-tête.
struct MiffPlusBannerSlot: View {
    let entry: MiffPlusBannerEntry?

    var body: some View {
        if let entry {
            MiffPlusBannerCard(variant: entry.variant, onOpen: entry.onOpen)
                .padding(.bottom, Spacing.lg)
                .transition(.opacity)
        }
    }
}

/// La carte : UN seul élément pour VoiceOver (un bouton nommé « titre, texte »), toute la surface touchable, 72 pt de haut au moins.
struct MiffPlusBannerCard: View {
    let variant: MiffPlusBannerVariant
    let onOpen: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.dynamicTypeSize) private var typeSize
    /// Vrai quand le fondu est fini : avant, la carte ne reçoit aucun toucher.
    @State private var settled = false

    private var title: String {
        L10n.string(variant == .comingSoon ? "settings_banner_soon_title" : "settings_banner_title")
    }

    private var detail: String {
        L10n.string(variant == .comingSoon ? "settings_banner_soon_body" : "settings_banner_body")
    }

    var body: some View {
        Button(action: onOpen) {
            HStack(spacing: Spacing.md) {
                // « + » provisoire (le même symbole que la ligne « Abonnement », mais dans la pastille de 33 pt de la fiche, pas celle de 40 pt des lignes) : l'icône est à fournir par le PM (fiche, §7). Aux plus grandes tailles de texte la pastille (décorative)
                // s'efface pour laisser sa largeur au texte : un mot long (allemand) ne se coupe pas en deux.
                if !typeSize.isAccessibilitySize {
                    Image(systemName: "plus")
                        .font(.system(size: Spacing.sectionIcon, weight: .regular))
                        .foregroundColor(colorActionPrimary.color)
                        .frame(width: Spacing.sectionIconBox, height: Spacing.sectionIconBox)
                        .background(
                            RoundedRectangle(cornerRadius: radiusMd, style: .continuous)
                                .fill(colorActionPrimaryTint20.color)
                        )
                        .accessibilityHidden(true)
                }
                VStack(alignment: .leading, spacing: 0) {
                    MiffPlusBannerTitle(text: title)
                    Text(verbatim: detail)
                        .miffTextStyle(textBodyRegular14)
                        .foregroundColor(colorTextDescription.color)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.forward")
                    .font(.system(size: 17, weight: .regular))
                    .foregroundColor(colorTextDescription.color)
                    .accessibilityHidden(true)
            }
            .padding(Spacing.md)
            .frame(minHeight: MiffPlusBannerLayout.minHeight)
            // Le MÊME fond que l'écran d'offre : UN seul jeton, `gradientPaywallBackground`. Ni contour ni ombre en plus, comme dans l'offre.
            .background(
                RoundedRectangle(cornerRadius: radiusMd, style: .continuous).fill(gradientPaywallBackground)
            )
            .contentShape(RoundedRectangle(cornerRadius: radiusMd, style: .continuous))
        }
        .buttonStyle(MiffPlusBannerPressStyle())
        .allowsHitTesting(settled)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text(verbatim: [title, detail].joined(separator: ", ")))
        .accessibilityHint(Text(verbatim: L10n.string("settings_banner_action_a11y")))
        .accessibilityAddTraits(.isButton)
        .task {
            if reduceMotion {
                settled = true
                return
            }
            try? await Task.sleep(nanoseconds: UInt64(MiffPlusBannerDefaults.fadeMillis) * 1_000_000)
            settled = true
        }
    }
}

/// Le titre au dégradé de marque (`gradient/brand-title`, `title/bold-24` : le style de l'accroche de l'offre). Il remplit la largeur de son bloc, comme l'accroche de l'offre
/// remplit l'écran : le dégradé court sur la largeur du bloc et pas seulement sur les lettres (le bout jaune-vert, pâle sur le fond pâle, n'est atteint que par un titre long ;
/// voir la réserve de contraste de la PR). Le texte n'est dessiné qu'une fois, par le masque ; la copie qui donne la place est cachée (et de VoiceOver, et de l'oeil).
private struct MiffPlusBannerTitle: View {
    let text: String

    var body: some View {
        let label = Text(verbatim: text)
            .miffTextStyle(textTitleBold24)
            .multilineTextAlignment(.leading)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
        label
            .hidden()
            .overlay {
                gradientBrandTitle.mask { label }
            }
    }
}

/// L'appui : le dégradé reste, un voile `action/primary-tint-5` passe par-dessus (la fiche, M4), sans rebond.
private struct MiffPlusBannerPressStyle: ButtonStyle {
    func makeBody(configuration: ButtonStyleConfiguration) -> some View {
        configuration.label
            .overlay(
                RoundedRectangle(cornerRadius: radiusMd, style: .continuous)
                    .fill(configuration.isPressed ? colorActionPrimaryTint5.color : Color.clear)
            )
    }
}

/// Les mesures de la carte (fiche §2) : 72 pt de haut au moins, jamais moins que la zone tactile minimale.
enum MiffPlusBannerLayout {
    static let minHeight: CGFloat = 72
}
