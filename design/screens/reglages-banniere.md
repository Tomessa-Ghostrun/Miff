# SET-BANNER : bannière Miff+ en première position de Réglages

**Ticket** : `docs/tickets/reglages-banniere-miff-plus.md` (§4 à §9, §11 maquettes M1 à M7). **Date** : 2026-12-01. **Auteur** : agent `design-system`, sans maquette du PM (la maquette d'origine `design/exports/reglages/Welcoming screen.png`, encart jaune avec prix et bouton d'essai, est une inspiration, pas une cible).
**Figma** : **rien n'est dessiné** : le quota d'appels du MCP Figma (plan Starter) est épuisé (refus constaté le 2026-12-01). La fiche est complète ; le §8 liste ce qui reste à dessiner.

> **Décision du PM du 2026-12-02 (remplace la version du 2026-12-01)** : la carte est en **PREMIÈRE position** (premier élément du contenu qui défile, avant la première ligne) et reçoit le **même dégradé que le paywall** (fond : `bg/canvas` vers `bg/gradient-end`, jeton partagé avec l'écran d'offre ; titre : `gradient/brand-title`, style `title/bold-24`). Elle n'a **ni contour ni ombre** en plus de ce que fait le paywall. Les sections ci-dessous sont à jour ; les valeurs d'avant (carte blanche, ombre, titre noir 16, 32 sous la dernière ligne) sont abandonnées. **Mesures de contraste en §6.**

## 1. Intention

Présenter Miff+ une fois, discrètement, **à la fin** de la liste de Réglages, sans vendre : **aucun prix, aucun essai, aucun chiffre, aucun bouton écrit**, aucune couleur d'alerte, aucune pastille jaune « Annulable à tout moment » (qui reste dans le paywall). Toute la carte est la commande (comme une ligne de Réglages) ; elle ouvre le paywall existant tel quel. Elle ne dit jamais ce qui manque à la formule gratuite, ni que l'absence de Miff+ met quelqu'un en danger.

## 2. Mise en page de la carte

- **Place** : **premier** élément du **contenu qui défile**, juste sous la barre du haut et **avant la première ligne** (Mes informations), **séparée d'elle par 24** (plus que les 8 à 16 entre deux lignes) pour ne pas passer pour une ligne de plus ; au-dessus, seule la marge habituelle du contenu (16). **Pas épinglée** : elle défile avec la liste. « À propos et aide » reste le dernier élément, avec la marge basse habituelle + la zone de sécurité (barre de navigation Android via `miffBottomInsets()`, indicateur d'accueil iOS). Son apparition ou sa disparition **déplace les lignes** : fondu et ouverture de 200 ms, instantané en mouvement réduit.
- **Carte** : largeur pleine (marges habituelles des Réglages, 24 à gauche et à droite), **fond au dégradé du paywall** (vertical, `bg/canvas` vers `bg/gradient-end`, un seul jeton `GradientPaywallBackground` ; **« deux arrêts » = Android** : sur iOS la carte suit le jeton de l'offre iOS, `gradient/auth-background`, avec un palier de fond jusqu'à 17 %, écart assumé), **aucun contour, aucune ombre**, arrondi `radius/md`, padding 16, hauteur minimale 72, **toute la surface touchable**.
- **Contenu** (de gauche à droite, alignés au centre vertical) : pastille d'icône 33 x 33 (`action/primary-tint-20`, arrondi `radius/md`, la même que les lignes de Réglages) ; bloc de texte (**titre `title/bold-24` au dégradé `gradient/brand-title`**, le même style que l'accroche du paywall, sur toute la largeur de son bloc ; texte `body/regular-14` en `text/description`, retour à la ligne libre) ; **chevron** décoratif en fin de ligne, couleur `text/description` (comme les lignes de Réglages).
- **Dégradé du titre** (demande du PM, 2026-12-02) : appliqué **au titre seulement**, jamais au texte secondaire (qui reste en couleur standard) ; pas de couleur d'alerte ; pas de bouton. Réserve de contraste : voir §6.
- **Icône de la pastille** : à fournir par le PM (voir §7) ; dans les maquettes, un « + » bleu provisoire.

## 3. Textes (ticket §7, aucun prix ni chiffre)

| Clé | FR | EN |
|---|---|---|
| `settings_banner_title` (achat allumé) | Découvre Miff+ | Discover Miff+ |
| `settings_banner_body` | Lieux de confiance et Miffs en nombre illimité, et zones de danger. | Unlimited trusted places and Miffs, plus danger zones. |
| `settings_banner_soon_title` (achat éteint) | Miff+ arrive bientôt | Miff+ is coming soon |
| `settings_banner_soon_body` | Lieux de confiance et Miffs en nombre illimité, et zones de danger. Ce n'est pas encore ouvert. | Unlimited trusted places and Miffs, plus danger zones. It isn't open yet. |
| `settings_banner_action_a11y` (lecteur d'écran) | Voir la présentation de Miff+ | See what Miff+ offers |
| **[brouillon pour M5, DE à confirmer au glossaire]** titre / texte | Miff+ entdecken (clé existante `settings_subscription_discover`) / Unbegrenzt viele vertrauenswürdige Orte und Miffs sowie Gefahrenzonen. | |

L'allemand n'est pas écrit dans le ticket (« les six langues arrivent dans la PR ») : la phrase DE ci-dessus est un **brouillon de maquette** pour contrôler la longueur, à remplacer par la traduction validée au glossaire (`docs/i18n/glossaire.md`, G48/G50 : « Gefahrenzone »).

## 4. États et écrans M1 à M7

| # | Écran | Contenu à dessiner (cadres 320) |
|---|---|---|
| **M1** | Réglages complet, compte gratuit, **achat allumé** | Header « Réglages » ; **carte « Découvre Miff+ » en premier (dégradé du paywall, titre en dégradé)**, 24 d'espace, puis les lignes : Mes informations, Mon compte, Langue, Confidentialité, Abonnement, À propos et aide en dernier (pastille + titre + sous-titre + chevron, comme `design/exports/reglages/Welcoming screen.png`, textes `settings_*_title` et `_subtitle`) |
| **M2** | Même écran, **achat éteint** | Idem (sans la ligne Abonnement, qui n'existe que pour un compte actif) ; carte « Miff+ arrive bientôt » en premier + « Ce n'est pas encore ouvert. » |
| **M3** | **Petit écran / grande police 200 %** | Cadre 320 x 568 (iPhone SE) et cadre 320 x 700 à 200 % : la carte **en haut**, qui grandit (titre en 24 à 200 % sur plusieurs lignes, texte sur 6 à 8 lignes), la pastille reste 33 (n'est pas agrandie), le chevron reste entier ; la liste défile en dessous, flèche de défilement, « À propos et aide » tout en bas avec la marge visible (zone de la barre de navigation Android, indicateur d'accueil iOS) |
| **M4** | **Zoom sur la carte, états** | Trois cartes agrandies : **repos** ; **appuyée** (le dégradé reste, voile `action/primary-tint-5` par-dessus, ondulation Android / surbrillance iOS, pas de rebond) ; **focalisée** (clavier / lecteur d'écran : anneau de focus 2 `action/primary` décalé de 2, jamais en couleur de statut) ; « désactivée : sans objet » écrit dans la légende |
| **M5** | **Allemand et anglais** | Même carte en DE (le plus long) et EN : retours à la ligne, **aucune coupe, aucune ellipse** |
| **M6** | **Apparition / disparition** | Séquence de 3 images : liste sans carte, carte à moitié visible (fondu et ouverture 200 ms, **non touchable** tant qu'elle n'est pas entièrement affichée, la liste descend en même temps), carte affichée ; version « mouvement réduit » : instantanée ; puis la liste **sans** la carte (compte abonné). Aucune place n'est réservée avant l'apparition ; en première position, **elle déplace la liste** pendant les 200 ms (jamais de saut brusque) |
| **M7** | **Paywall ouvert depuis la bannière** | **Rien de nouveau** : l'écran existant, `design/exports/paywall/` (avec la croix qui apparaît après 3 s) et sa variante « arrive bientôt » (achat éteint) ; aucune phrase de contexte ajoutée (si l'écran exige une phrase, le développeur le signale) |

**Quand la carte n'est pas là** (aucun dessin, une ligne dans la légende de M1) : compte Miff+ (essai, actif, annulé non expiré, grâce, manuel valide, autre store), état pas encore confirmé, suspension ou remboursement et Réglages restreints (aucune Miff). La bannière de PREM-FIN v2 n'est jamais dans Réglages (Feed et Profil seulement) : les deux bannières ne se voient donc jamais sur le même écran.

## 5. Comportement visible

- Toucher : ouvre le paywall (même écran, même croix après 3 s) ; **un seul affichage** même en cas de double toucher.
- Retour : Réglages **à la même position de défilement**, la carte est toujours là ; aucun message (jamais de « tu as refusé »).
- Achat réussi : la carte disparaît dès que le droit est confirmé (fondu et fermeture de 200 ms, la liste remonte ; instantané en mouvement réduit) ; si elle avait le focus du lecteur d'écran, le focus est laissé au système (le bouton Retour ou la première ligne).
- **Aucune** annonce vocale, vibration ou son à l'apparition.
- **Pas fermable** : pas de croix (D6 du ticket, une donnée de moins à stocker).

## 6. Accessibilité

- **Un seul élément**, rôle **bouton**, nom « titre, texte » (« Découvre Miff+, Lieux de confiance et Miffs en nombre illimité, et zones de danger. »), action étiquetée par `settings_banner_action_a11y` ; chevron et pastille ignorés ; **première dans l'ordre de lecture après le bouton Retour**, comme dans l'ordre visuel.
- **Contrastes** (valeurs calculées sur les jetons, 2026-12-02) : **texte secondaire** `text/description` (noir 70 %) sur le fond de la carte (de `#F9F9F7` à `#EDEFB9`) : environ **7:1** (AA tenu) ; chevron `text/description` : même valeur (≥ 3:1) ; pastille `action/primary` sur `action/primary-tint-20` : lisible, icône décorative. **Titre au dégradé `gradient/brand-title` (`#043cd1` vers `#d1d52c`) sur le fond (fond au milieu de la carte `#F3F4D8`)** : début du dégradé (bleu) **7,3:1** ; **3,4:1 à la moitié** ; **2,8:1 aux 60 %** ; **2,2:1 aux 75 %** ; **1,4 à 1,7:1 sur le dernier tiers (jaune-vert)**. Le titre est un **grand texte gras** (24 gras, seuil WCAG 3:1) : il **passe au début et au milieu, il ne passe pas sur son dernier tiers**. **Réserve, assumée à la demande du PM** : le dégradé de marque finit en jaune-vert pâle sur un fond lui-même jaune-vert pâle, comme dans l'accroche du paywall. Atténuations : le dégradé s'étend sur la **largeur du bloc de texte** (pas seulement les lettres), la carte se lit sans couleur par son texte secondaire (7:1) et son nom pour le lecteur d'écran, et le titre est court. Alternatives si le PM veut corriger : un arrêt final plus foncé (par exemple `#8a8f00`, environ 3,1:1, ou `#6f7400`, environ 4,5:1), ou le titre sur toute la largeur de la carte. **Sans contour ni ombre**, le haut de la carte (fond identique au fond de l'écran) n'est pas dessiné par une ligne : c'est le bas de la carte, plus jaune, qui la délimite.
- **Cible tactile** : toute la carte, 72 de haut au minimum (≥ 48 dp / 44 pt).
- **Texte agrandi à 200 %** : rien de tronqué ou superposé, la carte grandit, l'écran défile (test dans les six langues, l'allemand en premier).
- **Mouvement réduit** : apparition et disparition instantanées. **Clavier / Switch Control** : atteignable **en premier, juste après le bouton Retour** (la carte est en première position), activable par Entrée ou Espace, anneau de focus visible.
- **Droite à gauche** : début/fin, le chevron suit la direction (non testable aujourd'hui).

## 7. Assets manquants

- **Icône de la pastille** (Miff+ ou un symbole neutre) : à fournir par le PM ; ne pas utiliser de couleur de statut (vert, orange, rouge) ni d'étoile « promo ».
- Icônes des lignes de Réglages (existent dans l'app ; à exporter pour les maquettes).
- Logo officiel : non concerné.

## 8. Points d'attention et décisions à faire valider par le PM

- **S1. Pas de bouton écrit.** La carte entière est la commande avec un chevron : correct pour l'accessibilité, mais une carte sans verbe peut ne pas se lire comme actionnable. La pastille d'icône et le chevron compensent ; à confirmer sur un téléphone.
- **S2. « Miff+ arrive bientôt » dans les builds distribués** (D11 du ticket) : annonce d'un service non disponible ; risque assumé côté stores et légal (voir §10.3 du ticket). La maquette M2 le montre tel quel.
- **S3. Contour de la carte** : voir §6 (ombre seule, ou contour plus visible).
- **S4. Pas de rouge ni d'orange, pas de dégradé de titre** : le dégradé du paywall est illisible en petit.
- **S5. Cohérence avec PREM-FIN v2** : aucun doublon : la bannière de fin d'abonnement (Feed, Profil) parle d'une formule qui change, celle-ci ne parle que de la découverte ; les deux ne se voient jamais sur le même écran. Un compte en fin confirmée (`expired`) voit « Découvre Miff+ » ici (verbe neutre, ne rappelle pas la perte) et « Reprendre Miff+ » dans l'écran « Ce qui sera supprimé ».
- **Ton** : aucun mot de la liste interdite, aucun point d'exclamation, aucun chiffre, aucune mention de sécurité ni de proches.

## 9. Statut de dessin (Figma)

**Rien n'est dessiné** (quota). À dessiner : M1, M2, M3 (2 cadres), M4 (3 états), M5 (DE, EN), M6 (3 images + liste sans carte), M7 (référence à `design/exports/paywall/`, pas de dessin). Export PNG de chaque cadre dans `design/exports/reglages-banniere/`. Estimation : 3 appels d'écriture et 3 captures. Réutiliser `Header` (`51:5`) et les jetons de la fiche ; créer **un** composant `SettingsBanner` (carte, 2 variantes de texte) et **un** `SettingsRow` (ligne de Réglages) si on veut des lignes réutilisables ; sinon des cadres simples.

## 10. Écarts iOS assumés (PR iOS #341)

Écarts de la parité iOS (PR #341), tous assumés, **iOS seulement** :
1. **Dégradé de fond** : « à deux arrêts » (`bg/canvas` vers `bg/gradient-end`, sans palier) est **le jeton d'Android** (`GradientPaywallBackground`). L'offre iOS utilise `gradient/auth-background` (couleur de fond jusqu'à 17 %, puis vers `bg/gradient-end`) : la carte iOS suit **le jeton de l'offre de sa plateforme** (« le même que le paywall »), donc elle diffère très légèrement d'Android, comme les deux offres entre elles.
2. **Achat allumé ou éteint** : décidé par `PremiumServices.coordinator != nil` (le même fait que l'offre), et non par un drapeau de build comme `BuildConfig.PREMIUM_PURCHASE` côté Android.
3. **Changement de langue** : il refait les écrans empilés, donc l'état de la carte est recréé et, **achat allumé seulement**, relu une fois (un document `entitlements`) ; achat éteint : aucune lecture.
4. **Animation** : fondu de 200 ms et lignes qui glissent, **sans recadrage de hauteur** comme sur Android ; touchable seulement après 200 ms ; instantanée si « réduire les animations ».
5. **Anneau de focus** : celui du système (clavier externe, Contrôle de sélection), pas d'anneau de 2 pt dessiné.
6. **Pastille « + »** : elle **s'efface aux tailles de texte d'accessibilité** (**iOS seulement** ; Android la garde) pour que les mots longs ne soient pas coupés (constaté en allemand, plus grande taille).
7. **Focus VoiceOver à la disparition** après un achat : laissé au système, à vérifier sur iPhone.
