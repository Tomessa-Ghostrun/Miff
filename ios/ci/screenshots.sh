#!/usr/bin/env bash
# Captures d'écran de l'app (build Debug) sur le simulateur : français, anglais, langue non prise en charge
# (doit afficher l'ANGLAIS), pseudo-langue allongée, droite-à-gauche, mode sombre du système (l'app doit rester
# claire), grande taille de texte, et quelques sections du diagnostic.
#
# Usage (depuis ios/) : bash ci/screenshots.sh <UDID du simulateur> <chemin de Miff.app> <dossier de sortie> [avec-test1]
# Le 4e argument « avec-test1 » ajoute une capture après le test 1 (lecture non authentifiée de Firestore).
# Les options de lancement -Miff* n'existent que dans les builds Debug et Internal (Diagnostic/DiagnosticLaunchOptions.swift).
# Aucune capture ne montre de secret : l'écran affiche seulement l'identifiant public du projet (miff-3d283).
set -uo pipefail

udid="$1"
app="$2"
out="$3"
with_test1="${4:-}"
bundle_id="com.tomessa.miff"
failed=0
mkdir -p "$out"

xcrun simctl boot "$udid" 2> /dev/null || true
xcrun simctl bootstatus "$udid" -b > /dev/null 2>&1 || true
xcrun simctl ui "$udid" appearance light > /dev/null 2>&1 || true
xcrun simctl ui "$udid" content_size large > /dev/null 2>&1 || true
xcrun simctl install "$udid" "$app" || { echo "::error::Installation de l'app sur le simulateur impossible."; exit 1; }

# L'animation de lancement (3 s) est sautee dans les captures (option -MiffSkipSplash, build Debug seulement) : sans cela
# toute capture prise moins de 3 s apres le lancement montrerait le splash. Les captures « avec-splash » la gardent.
splash_args=(-MiffSkipSplash YES)

# shot <nom> <attente en secondes> <arguments de lancement...>
shot() {
  local name="$1" wait_seconds="$2"
  shift 2
  xcrun simctl terminate "$udid" "$bundle_id" > /dev/null 2>&1 || true
  if ! xcrun simctl launch "$udid" "$bundle_id" ${splash_args[@]+"${splash_args[@]}"} "$@" > /dev/null; then
    echo "::error::Lancement impossible pour la capture ${name}."
    failed=1
    return
  fi
  sleep "$wait_seconds"
  if xcrun simctl io "$udid" screenshot "${out}/${name}.png" > /dev/null 2>&1; then
    echo "capture ${name} : OK"
  else
    echo "::error::Capture ${name} impossible."
    failed=1
  fi
}

shot 01-fr-diagnostic 5 -AppleLanguages "(fr)" -AppleLocale fr_FR
shot 02-en-diagnostic 3 -AppleLanguages "(en)" -AppleLocale en_US
# Langue NON prise en charge : l'app s'affiche en anglais (langue de repli). Le japonais n'est dans aucun chantier de traduction ; l'allemand
# (de) l'etait avant le chantier es / it / pt / de, il n'est plus un repli (ticket I18N-4L). A changer si une langue de cette capture devient prise en charge.
shot 03-ja-repli-anglais 3 -AppleLanguages "(ja)" -AppleLocale ja_JP
shot 04-fr-pseudo-allongee 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -NSDoubleLocalizedStrings YES
shot 05-fr-droite-a-gauche 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffForceRTL YES
shot 06-fr-accueil 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffShowHome YES
shot 07-fr-galerie 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffScrollTo gallery
shot 08-fr-confidentialite 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffScrollTo privacy
if [ "$with_test1" = "avec-test1" ]; then
  shot 10-fr-test1 9 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffAutoTest1 YES -MiffScrollTo test1
fi

# Inscription, connexion, mot de passe oublié, carrousel, profil, téléphone, recadrage, splash : les VRAIS écrans, nourris par
# des états fixes (Diagnostic/ScreenPreviews.swift, option -MiffPreview, build Debug seulement : aucun réseau, aucune session).
shot 20-fr-carrousel-1 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview carousel1
shot 21-fr-carrousel-2 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview carousel2
shot 22-fr-carrousel-3 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview carousel3
shot 23-fr-inscription 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview signup
shot 24-fr-inscription-compte-existant 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview signup-in-use
shot 25-fr-connexion-erreur 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview signin-error
shot 26-fr-mot-de-passe-envoye 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview reset-sent
shot 27-fr-panneau-consentement 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview panel
shot 28-fr-profil 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview profile-photo
shot 29-fr-telephone-erreur 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview phone-error
shot 30-fr-recadrage 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview crop
shot 31-fr-splash-apparition 2 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview splash-600
shot 32-fr-splash-gonflement 2 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview splash-2100
shot 33-fr-splash-eclat 2 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview splash-2400
shot 34-en-carrousel-1 3 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview carousel1
shot 35-en-inscription 3 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview signup
shot 36-fr-inscription-droite-a-gauche 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffForceRTL YES -MiffPreview signup
# Le flux Miff (MIFF-3) : créer, rejoindre, écran d'une Miff, accueil, perte d'accès. Les VRAIS écrans, nourris par des états
# fixes (Diagnostic/MiffScreenPreviews.swift, option -MiffPreview miff-*, build Debug seulement) : aucun réseau, aucune session,
# noms et code de démonstration. Ils servent à relire les marges, les textes et l'ordre des blocs sans iPhone.
fr_args=(-AppleLanguages "(fr)" -AppleLocale fr_FR)
shot 50-fr-miff-choix 2 "${fr_args[@]}" -MiffPreview miff-choice
shot 51-fr-miff-nouvelle 2 "${fr_args[@]}" -MiffPreview miff-create
shot 52-fr-miff-nouvelle-limite 2 "${fr_args[@]}" -MiffPreview miff-create-limit
shot 53-fr-miff-prete 2 "${fr_args[@]}" -MiffPreview miff-ready
shot 54-fr-miff-rejoindre 2 "${fr_args[@]}" -MiffPreview miff-join
shot 55-fr-miff-rejoindre-introuvable 2 "${fr_args[@]}" -MiffPreview miff-join-error
shot 56-fr-miff-rejoindre-confirmation 2 "${fr_args[@]}" -MiffPreview miff-join-confirm
shot 57-fr-miff-ecran-createur 2 "${fr_args[@]}" -MiffPreview miff-screen-owner
shot 58-fr-miff-ecran-membre 2 "${fr_args[@]}" -MiffPreview miff-screen-member
shot 59-fr-miff-ecran-reprendre 3 "${fr_args[@]}" -MiffPreview miff-screen-resume
shot 60-fr-miff-ecran-hors-ligne 2 "${fr_args[@]}" -MiffPreview miff-screen-offline
shot 61-fr-miff-perdue 2 "${fr_args[@]}" -MiffPreview miff-lost
shot 62-fr-miff-accueil 2 "${fr_args[@]}" -MiffPreview miff-home
shot 63-fr-miff-accueil-sans-miff 2 "${fr_args[@]}" -MiffPreview miff-home-empty
shot 64-en-miff-rejoindre-confirmation 2 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview miff-join-confirm
shot 65-en-miff-ecran-createur 2 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview miff-screen-owner
# MIFF-4 : retirer (question puis nouveau code), supprimer (question puis progression). Les questions sont des feuilles : attente
# de 3 s (animation). Peu de captures exprès : l'étape des captures dure 11 à 14 min sur les runners actuels, limite 30 min dans ios.yml (les autres états sont dans les
# previews `miff-screen-*` et se lancent à la main).
shot 68-fr-miff-retirer 3 "${fr_args[@]}" -MiffPreview miff-screen-remove
shot 69-fr-miff-retire-nouveau-code 3 "${fr_args[@]}" -MiffPreview miff-screen-removed
shot 73-fr-miff-supprimer 3 "${fr_args[@]}" -MiffPreview miff-screen-delete
shot 75-fr-miff-suppression-en-cours 3 "${fr_args[@]}" -MiffPreview miff-screen-deleting

# LOC-3 : les lieux de confiance (formulaire dans ses états, liste, détail, offre, suppression). Les VRAIS écrans, nourris par des
# états fixes (Diagnostic/PlaceScreenPreviews.swift, option -MiffPreview place-*, build Debug seulement). La carte demande ses
# tuiles à Apple : attente plus longue sur les écrans qui en montrent une.
shot 80-fr-lieu-vide 4 "${fr_args[@]}" -MiffPreview place-form-empty
shot 81-fr-lieu-suggestions 3 "${fr_args[@]}" -MiffPreview place-form-suggestions
shot 82-fr-lieu-rempli 6 "${fr_args[@]}" -MiffPreview place-form-filled
shot 83-fr-lieu-rayon-petit 6 "${fr_args[@]}" -MiffPreview place-form-small-radius
shot 84-fr-lieu-erreurs 4 "${fr_args[@]}" -MiffPreview place-form-errors
shot 85-fr-lieu-modifier 6 "${fr_args[@]}" -MiffPreview place-form-edit
shot 86-fr-lieu-supprimer 4 "${fr_args[@]}" -MiffPreview place-form-delete
shot 87-fr-lieu-miffs 4 "${fr_args[@]}" -MiffPreview place-form-miffs
shot 88-fr-lieu-liste-gratuit 3 "${fr_args[@]}" -MiffPreview place-list-free
shot 89-fr-lieu-liste-miff-plus 3 "${fr_args[@]}" -MiffPreview place-list-premium
shot 90-fr-lieu-liste-membre 3 "${fr_args[@]}" -MiffPreview place-list-member
shot 91-fr-lieu-enregistre 3 "${fr_args[@]}" -MiffPreview place-list-saved
shot 92-fr-lieu-detail 6 "${fr_args[@]}" -MiffPreview place-detail
shot 93-fr-lieu-detail-danger 6 "${fr_args[@]}" -MiffPreview place-detail-danger
shot 95b-fr-miff-offre-deuxieme-miff 3 "${fr_args[@]}" -MiffPreview place-paywall-miff
shot 96-en-lieu-rempli 6 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview place-form-filled

# Réglages > Langue (écran dans l'app, comme Android) : téléphone en français puis en anglais, anglais CHOISI sur un téléphone en français
# (-MiffAppLanguage, Debug seulement, rien n'est écrit), droite-à-gauche. La ligne Langue des Réglages dit la langue en cours.
shot 160-fr-langue 2 "${fr_args[@]}" -MiffPreview lang-screen
shot 161-fr-langue-anglais-choisi 2 "${fr_args[@]}" -MiffAppLanguage en -MiffPreview lang-screen
shot 162-fr-reglages-anglais-choisi 2 "${fr_args[@]}" -MiffAppLanguage en -MiffPreview lang-settings
shot 163-en-reglages 2 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview lang-settings
# Profil : le carrousel de Miffs (retour du PM, 2026-11-10). Les VRAIS écrans, nourris par des états fixes (Diagnostic/ProfileScreenPreviews.swift).
shot 99-fr-profil-carrousel 3 "${fr_args[@]}" -MiffPreview profile-carousel
shot 99b-fr-profil-carrousel-2 3 "${fr_args[@]}" -MiffPreview profile-carousel-2
shot 99c-fr-profil-carrousel-creer 3 "${fr_args[@]}" -MiffPreview profile-carousel-create

# TIME-4 : la carte « Répartition de ton temps » du Profil (Diagnostic/TimeShareScreenPreviews.swift, option -MiffPreview timeshare-*, build Debug
# seulement) : anneau et légende avec la zone de danger, état « pas assez de données », détail de la zone de danger, anglais, et très grande
# police (légende sous l'anneau). Les lieux et les durées sont inventés et passent par le VRAI calcul.
shot 99d-fr-repartition-temps 3 "${fr_args[@]}" -MiffPreview timeshare-nominal
shot 99e-fr-repartition-temps-vide 3 "${fr_args[@]}" -MiffPreview timeshare-empty
shot 99f-fr-repartition-temps-detail-danger 3 "${fr_args[@]}" -MiffPreview timeshare-danger
shot 99g-en-repartition-temps 3 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview timeshare-nominal
shot 99h-fr-repartition-temps-grande-police 3 "${fr_args[@]}" -UIPreferredContentSizeCategoryName UICTContentSizeCategoryAccessibilityXL -MiffPreview timeshare-many

# La photo d'un proche en plein écran (FEED-8), dans un vrai fullScreenCover : un 3:4 (comme la capture du PM) puis le format du viseur (9:19,5).
shot 150-fr-photo-plein-ecran-3-4 4 "${fr_args[@]}" -MiffPreview photo-3-4
shot 151-fr-photo-plein-ecran-haute 4 "${fr_args[@]}" -MiffPreview photo-tall
# Zones sures annoncees NULLES (cas du fullScreenCover sur un vrai appareil) : les planchers (47 pt + 12 pt en haut, 34 pt + 16 pt en bas) doivent tenir.
shot 153-fr-photo-plein-ecran-zones-sures-nulles 4 "${fr_args[@]}" -MiffPreview photo-tall -MiffForceZeroSafeArea YES

# Update : le viseur PLEIN ECRAN (retour du PM, iPhone 16 : bande noire en haut). Le simulateur n'a pas de camera : l'apercu est un aplat
# turquoise cerclé de magenta qui doit toucher les QUATRE bords (derriere la barre d'etat et l'ile dynamique) ; la bascule et le flash
# restent SOUS la zone sure ; la barre d onglets est la vraie. 161 : zones sures annoncees NULLES (planchers). Seulement 2 captures et
# 2 s d attente (etape saturee : 15 min). L apercu apres la photo se verifie sur l iPhone (recette PM).
shot 160-fr-update-viseur-plein-ecran 2 "${fr_args[@]}" -MiffPreview update-viewfinder
shot 161-fr-update-viseur-zones-sures-nulles 2 "${fr_args[@]}" -MiffPreview update-viewfinder -MiffForceZeroSafeArea YES

# DESC-I : la description facultative d'une update. 162 : l'apercu de la photo avec une description de plus de 120 caracteres (champ sous la photo,
# compteur discret « 128/140 ») ; 163 : la photo en plein ecran avec une description AU-DESSUS de « Photo de ... ». Seulement 2 captures (etape
# saturee, 30 min). Le clavier ouvert, la saisie et les grandes polices se verifient sur l'iPhone (recette PM).
shot 162-fr-update-apercu-description 2 "${fr_args[@]}" -MiffPreview update-preview-description
shot 163-fr-photo-plein-ecran-description 4 "${fr_args[@]}" -MiffPreview photo-description

# PAY-UI-I : l'écran d'offre Miff+ (ticket paywall-v2.md), plein écran. La capture 95b ci-dessus montre la variante « sans
# achat » (la seule de la production) AVANT les 3 secondes : croix absente, emplacement réservé. Les variantes « -cross » ont un délai
# de 0 (croix présente, comme après 3 secondes). Les états avec offre (essai, deux formules, chargement, erreurs, abonné) ne sont
# atteints que par ces aperçus (essai et deux formules capturés ici ; chargement, indisponible, achat en cours, en attente, erreur, abonné : à lancer à la main, `-MiffPreview paywall-loading` etc., pour garder l'étape courte, limite 30 min) : aucun achat n existe avant SRV-8. Prix de démonstration.
shot 95c-fr-offre-sans-achat-croix 3 "${fr_args[@]}" -MiffPreview paywall-soon-cross
shot 95e-fr-offre-essai-croix 3 "${fr_args[@]}" -MiffPreview paywall-trial-cross
shot 95f-fr-offre-deux-formules-croix 3 "${fr_args[@]}" -MiffPreview paywall-plans-cross
shot 95m-en-offre-essai-croix 3 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview paywall-trial-cross
# SRV-8I : l'écran « Bienvenue sur Miff+ ! » (non designé : à valider sur capture, avec ses confettis en cours de chute) et Réglages > Abonnement (non designé non plus).
shot 95n-fr-offre-bienvenue-confettis 2 "${fr_args[@]}" -MiffPreview paywall-subscribed-cross
shot 95o-fr-reglages-abonnement-actif 3 "${fr_args[@]}" -MiffPreview subscription-active
shot 95p-fr-reglages-abonnement-gratuit 3 "${fr_args[@]}" -MiffPreview subscription-free

# ABOUT-1I : Réglages > À propos et aide (les VRAIS écrans, états fixes : Diagnostic/AboutScreenPreviews.swift, build Debug seulement).
# La liste des Réglages (ligne « À propos et aide » en dernier), l'écran (contact et retour en cartes EN HAUT, « Informations » en
# lignes discrètes dessous), les licences, l'écran en anglais et au plus grand texte. Peu de captures : l'étape est saturée.
shot 170-fr-reglages-a-propos-ligne 2 "${fr_args[@]}" -MiffPreview about-settings
shot 172-fr-a-propos 2 "${fr_args[@]}" -MiffPreview about-screen
shot 174-fr-licences 2 "${fr_args[@]}" -MiffPreview about-licenses
shot 176-en-a-propos 2 -AppleLanguages "(en)" -AppleLocale en_US -MiffPreview about-screen
# SET-BANNER-I : la liste des Réglages avec la carte Miff+ EN PREMIER (maquettes M1, M2, M5, M3) : « Découvre Miff+ » (achat allumé), « Miff+ arrive bientôt » (achat éteint),
# la même en allemand et au plus grand texte. Les VRAIS écrans, états fixes (Diagnostic/SettingsBannerPreviews.swift, build Debug seulement), aucun réseau.
shot 177-fr-reglages-banniere-decouvre 2 "${fr_args[@]}" -MiffPreview settings-banner
shot 178-fr-reglages-banniere-bientot 2 "${fr_args[@]}" -MiffPreview settings-banner-soon
shot 179-de-reglages-banniere-bientot-grand-texte 2 -AppleLanguages "(de)" -AppleLocale de_DE -UIPreferredContentSizeCategoryName UICTContentSizeCategoryAccessibilityXXXL -MiffPreview settings-banner-soon
# La fenêtre d'avis « Que penses-tu de Miff ? » (docs/tickets/pop-ins-avis.md ; build Debug seulement, drapeau REVIEW_PROMPT) : la VRAIE carte par-dessus
# un Feed de démonstration, (question, puis « Merci de nous le dire ! »), et plus bas en très grand texte ; « Merci ! » et l'anglais : `-MiffPreview review-thanks` à la main (l'étape est limitée en temps). Aucun réseau, rien d'écrit.
shot 160-fr-avis-question 4 "${fr_args[@]}" -MiffPreview review-question
shot 162-fr-avis-merci-formulaire 3 "${fr_args[@]}" -MiffPreview review-feedback


# Le vrai parcours de l'app (session, routage) : première ouverture = carrousel, après le splash animé.
shot 37-fr-vrai-parcours 7 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffShowApp YES
# L'animation de lancement réelle, jouée au-dessus du vrai parcours (aux instants 1 s et 2,2 s environ).
splash_args=()
shot 38-fr-vrai-splash-1s 1 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffShowApp YES
shot 39-fr-vrai-splash-2s 2 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffShowApp YES
splash_args=(-MiffSkipSplash YES)

# Le Feed (VRAIE mise en page : en-tête, bulle, cartes ; données de démonstration ; ligne rose = où la liste croit que l'en-tête s'arrête) :
# la bulle doit commencer SOUS l'en-tête, jamais coupée.
shot 90-fr-feed-bulle-verte 3 "${fr_args[@]}" -MiffPreview feed-green
shot 91-fr-feed-bulle-orange 3 "${fr_args[@]}" -MiffPreview feed-orange
shot 92-fr-feed-bulle-rouge 3 "${fr_args[@]}" -MiffPreview feed-red
# « Tirer pour actualiser » : l'indicateur FORCÉ visible (preuve qu'il se rend, sous l'en-tête et non coupé) : en cours de tirage, assez tiré, roue qui tourne.
shot 90b-fr-feed-tirage 3 "${fr_args[@]}" -MiffPreview feed-pull
shot 90c-fr-feed-tirage-pret 3 "${fr_args[@]}" -MiffPreview feed-pull-ready
shot 90d-fr-feed-roue 3 "${fr_args[@]}" -MiffPreview feed-loading
# COUNTDOWN-I : le compte à rebours (Feed plein, Feed dans la dernière demi-heure, Profil à 1 h). Peu de captures : l'étape est saturée.
shot 94-fr-feed-compte-a-rebours-plein 3 "${fr_args[@]}" -MiffPreview feed-countdown-full
shot 94c-fr-profil-compte-a-rebours 3 "${fr_args[@]}" -MiffPreview profile-countdown-half

# COULEURS-2 : le bouton « i » hors de la bulle (carrousel ; les bulles verte, orange et rouge ci-dessus le montrent aussi) et l'écran des couleurs. Peu de captures : l'étape est limitée à 15 min.
shot 96-fr-feed-bulle-carrousel 3 "${fr_args[@]}" -MiffPreview feed-carousel
shot 98-fr-couleurs-ecran 3 "${fr_args[@]}" -MiffPreview colors-info

# Mode sombre du système : l'app doit rester claire.
xcrun simctl ui "$udid" appearance dark > /dev/null 2>&1 || true
shot 11-fr-systeme-sombre 3 -AppleLanguages "(fr)" -AppleLocale fr_FR
xcrun simctl ui "$udid" appearance light > /dev/null 2>&1 || true

# Très grande taille de texte (Dynamic Type, réglages d'accessibilité).
xcrun simctl ui "$udid" content_size accessibility-extra-extra-extra-large > /dev/null 2>&1 || true
shot 13-fr-texte-tres-grand 3 -AppleLanguages "(fr)" -AppleLocale fr_FR
shot 40-fr-inscription-texte-tres-grand 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview signup
shot 41-fr-telephone-texte-tres-grand 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview phone
shot 97-fr-lieu-texte-tres-grand 6 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview place-form-filled
shot 98-fr-lieu-liste-texte-tres-grand 4 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview place-list-free
shot 98b-fr-profil-carrousel-texte-tres-grand 3 "${fr_args[@]}" -MiffPreview profile-carousel
shot 42-fr-carrousel-texte-tres-grand 3 -AppleLanguages "(fr)" -AppleLocale fr_FR -MiffPreview carousel1
shot 66-fr-miff-confirmation-texte-tres-grand 2 "${fr_args[@]}" -MiffPreview miff-join-confirm
shot 67-fr-miff-ecran-texte-tres-grand 2 "${fr_args[@]}" -MiffPreview miff-screen-owner
shot 79-fr-miff-supprimer-texte-tres-grand 3 "${fr_args[@]}" -MiffPreview miff-screen-delete
shot 152-fr-photo-plein-ecran-texte-tres-grand 4 "${fr_args[@]}" -MiffPreview photo-3-4
shot 93-fr-feed-texte-tres-grand 3 "${fr_args[@]}" -MiffPreview feed-orange
shot 166-fr-langue-texte-tres-grand 2 "${fr_args[@]}" -MiffPreview lang-screen
shot 167-fr-reglages-texte-tres-grand 2 "${fr_args[@]}" -MiffAppLanguage en -MiffPreview lang-settings
shot 93b-fr-feed-compte-a-rebours-texte-tres-grand 3 "${fr_args[@]}" -MiffPreview feed-countdown-last

shot 99-fr-offre-texte-tres-grand 3 "${fr_args[@]}" -MiffPreview paywall-trial-cross
shot 99b-fr-offre-sans-achat-texte-tres-grand 3 "${fr_args[@]}" -MiffPreview paywall-soon-cross
shot 178-fr-a-propos-texte-tres-grand 2 "${fr_args[@]}" -MiffPreview about-screen
shot 164-fr-avis-question-texte-tres-grand 4 "${fr_args[@]}" -MiffPreview review-question

xcrun simctl ui "$udid" content_size large > /dev/null 2>&1 || true

xcrun simctl terminate "$udid" "$bundle_id" > /dev/null 2>&1 || true
exit "$failed"
