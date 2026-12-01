# SET-BANNER : bannière Miff+ tout en bas de Réglages

**Ticket** : `docs/tickets/reglages-banniere-miff-plus.md` (§4 à §9, §11 maquettes M1 à M7). **Date** : 2026-12-01. **Auteur** : agent `design-system`, sans maquette du PM (la maquette d'origine `design/exports/reglages/Welcoming screen.png`, encart jaune avec prix et bouton d'essai, est une inspiration, pas une cible).
**Figma** : **rien n'est dessiné** : le quota d'appels du MCP Figma (plan Starter) est épuisé (refus constaté le 2026-12-01). La fiche est complète ; le §8 liste ce qui reste à dessiner.

## 1. Intention

Présenter Miff+ une fois, discrètement, **à la fin** de la liste de Réglages, sans vendre : **aucun prix, aucun essai, aucun chiffre, aucun bouton écrit**, aucune couleur d'alerte, aucune pastille jaune « Annulable à tout moment » (qui reste dans le paywall). Toute la carte est la commande (comme une ligne de Réglages) ; elle ouvre le paywall existant tel quel. Elle ne dit jamais ce qui manque à la formule gratuite, ni que l'absence de Miff+ met quelqu'un en danger.

## 2. Mise en page de la carte

- **Place** : dernier élément du **contenu qui défile**, après « À propos et aide », **séparée d'elle par 32** (plus que les 8 à 16 entre deux lignes) pour ne pas passer pour une ligne de plus. **Pas épinglée** au bord de l'écran ; marge basse 24 + zone de sécurité (barre de navigation Android via `miffBottomInsets()`, indicateur d'accueil iOS).
- **Carte** : largeur 288 (marges 16), fond `bg/surface`, contour 1 `border/default`, arrondi `radius/md`, ombre `shadow/default`, padding 16, hauteur minimale 72, **toute la surface touchable**.
- **Contenu** (de gauche à droite, alignés au centre vertical) : pastille d'icône 33 x 33 (`action/primary-tint-20`, arrondi `radius/md`, la même que les lignes de Réglages) ; bloc de texte (titre `body/bold-16` en `text/primary`, texte `body/regular-14` en `text/description`, retour à la ligne libre) ; **chevron** décoratif en fin de ligne, couleur `#595959` (comme les lignes de Réglages).
- **Pas de dégradé sur le titre** (le dégradé `gradient/brand-title` finit en jaune-vert et n'a pas 4,5:1 sur blanc) ; pas de couleur d'alerte ; pas de bouton.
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
| **M1** | Réglages complet, compte gratuit, **achat allumé** | Header « Réglages » ; lignes : Mes informations, Mon compte, Langue, Confidentialité, Abonnement, À propos et aide (pastille + titre + sous-titre + chevron, comme `design/exports/reglages/Welcoming screen.png`, textes `settings_*_title` et `_subtitle`) ; espace de 32 ; carte « Découvre Miff+ » |
| **M2** | Même écran, **achat éteint** | Idem (sans la ligne Abonnement, qui n'existe que pour un compte actif) ; carte « Miff+ arrive bientôt » + « Ce n'est pas encore ouvert. » |
| **M3** | **Petit écran / grande police 200 %** | Cadre 320 x 568 (iPhone SE) et cadre 320 x 700 à 200 % : la carte est **sous la ligne de flottaison**, repère « ligne de flottaison » dessiné, flèche de défilement ; la carte à 200 % passe à 6 à 8 lignes, la pastille reste 33 (n'est pas agrandie), le chevron reste entier ; marge basse visible (zone de la barre de navigation Android, indicateur d'accueil iOS) |
| **M4** | **Zoom sur la carte, états** | Trois cartes agrandies : **repos** ; **appuyée** (fond `action/primary-tint-5`, ondulation Android / surbrillance iOS, pas de rebond) ; **focalisée** (clavier / lecteur d'écran : anneau de focus 2 `action/primary` décalé de 2, jamais en couleur de statut) ; « désactivée : sans objet » écrit dans la légende |
| **M5** | **Allemand et anglais** | Même carte en DE (le plus long) et EN : retours à la ligne, **aucune coupe, aucune ellipse** |
| **M6** | **Apparition / disparition** | Séquence de 3 images : liste sans carte, carte à moitié visible (fondu 200 ms, **non touchable** tant qu'elle n'est pas entièrement affichée), carte affichée ; version « mouvement réduit » : instantanée ; puis la liste **sans** la carte (compte abonné). Aucune place n'est réservée avant l'apparition : rien ne bouge au-dessus |
| **M7** | **Paywall ouvert depuis la bannière** | **Rien de nouveau** : l'écran existant, `design/exports/paywall/` (avec la croix qui apparaît après 3 s) et sa variante « arrive bientôt » (achat éteint) ; aucune phrase de contexte ajoutée (si l'écran exige une phrase, le développeur le signale) |

**Quand la carte n'est pas là** (aucun dessin, une ligne dans la légende de M1) : compte Miff+ (essai, actif, annulé non expiré, grâce, manuel valide, autre store), état pas encore confirmé, suspension ou remboursement et Réglages restreints (aucune Miff). La bannière de PREM-FIN v2 n'est jamais dans Réglages (Feed et Profil seulement) : les deux bannières ne se voient donc jamais sur le même écran.

## 5. Comportement visible

- Toucher : ouvre le paywall (même écran, même croix après 3 s) ; **un seul affichage** même en cas de double toucher.
- Retour : Réglages **à la même position de défilement**, la carte est toujours là ; aucun message (jamais de « tu as refusé »).
- Achat réussi : la carte disparaît dès que le droit est confirmé (fondu, instantané en mouvement réduit) ; si elle avait le focus du lecteur d'écran, le focus passe à « À propos et aide ».
- **Aucune** annonce vocale, vibration ou son à l'apparition.
- **Pas fermable** : pas de croix (D6 du ticket, une donnée de moins à stocker).

## 6. Accessibilité

- **Un seul élément**, rôle **bouton**, nom « titre, texte » (« Découvre Miff+, Lieux de confiance et Miffs en nombre illimité, et zones de danger. »), action étiquetée par `settings_banner_action_a11y` ; chevron et pastille ignorés ; **dernière dans l'ordre de lecture**, comme dans l'ordre visuel.
- **Contrastes** (valeurs calculées sur les jetons) : titre noir sur blanc 21:1 ; texte `text/description` (noir 70 %) sur blanc environ 8,5:1 ; chevron `#595959` sur blanc 7:1 (≥ 3:1) ; contour `border/default` `#efefef` : **trop clair pour porter seul la limite de la carte** (1,1:1), la carte s'appuie donc sur l'ombre `shadow/default` et le fond blanc sur fond `bg/canvas` ; si le PM préfère un contour qui compte, utiliser `border/subtle` (noir 30 %, environ 2,2:1) ou `border/action` (bleu 8,2:1, plus visible et plus « promotionnel »). **Le contour porte-t-il la lisibilité de la carte ? Non : le texte et le chevron la portent** ; la carte se lit sans couleur.
- **Cible tactile** : toute la carte, 72 de haut au minimum (≥ 48 dp / 44 pt).
- **Texte agrandi à 200 %** : rien de tronqué ou superposé, la carte grandit, l'écran défile (test dans les six langues, l'allemand en premier).
- **Mouvement réduit** : apparition et disparition instantanées. **Clavier / Switch Control** : atteignable en dernier, activable par Entrée ou Espace, anneau de focus visible.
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
