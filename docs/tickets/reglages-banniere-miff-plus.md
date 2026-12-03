# Ticket : Bannière Miff+ en première position des Réglages, pour les personnes sans Miff+ (SET-BANNER-A, SET-BANNER-I)

**Statut** : **ticket complet, prêt à développer après la porte « ticket validé »** (le PM laisse les agents avancer : les **défauts du §14 s'appliquent tant que le PM ne les conteste pas** ; les 4 plus importants sont signalés en §1). **Aucune maquette n'existe pour la bannière** (§11) : à fournir avant le développement (règle du 2026-10-28). Aucun développement lancé, aucun déploiement, aucune écriture Notion, aucune commande Firebase, aucun texte légal modifié.
**Rédigé le** : 2026-12-01 (agent `product-specs`).
**Demande du PM (2026-12-01)** : dans l'écran **Réglages** (Android **et** iOS), une **bannière qui présente l'abonnement Miff+, visible seulement pour les personnes non abonnées** ; au toucher, **on affiche le paywall** (l'offre Miff+ existante). **Précision du PM, même jour** : la bannière est placée en **DERNIÈRE position** de l'écran Réglages, après toutes les autres lignes.
**Ticket Notion** : à créer ou relier par le PM (je n'écris rien dans Notion). Statut Notion suggéré : « Spec en attente de review IA ».
**Dépend de** : `docs/tickets/paywall-v2.md` (l'écran d'offre, ses états, la croix différée de 3 s : **livré**) ; `docs/tickets/premium-achat-reel.md` (§8 états d'abonnement, écran Abonnement ABO-1, achat SRV-8A / SRV-8I, **livrés mais achat éteint dans les builds distribués**, `PREMIUM_PURCHASE`) ; `docs/tickets/paywall-periodique.md` (l'offre « toutes les 10 ouvertures » : **livrée sur Android, en revue sur iOS**).
**Voisin, en développement en parallèle** : `docs/tickets/prem-fin.md` (fin d'abonnement, veille). **Autres sources lues** : `docs/tickets/feed-profil-reglages.md` (A4, B5, ABO-1, Q7), `docs/tickets/reglages-a-propos.md` (AP1), `docs/specs/paywall-premium.md`, `docs/contracts/i18n-keys.md`, `docs/contracts/analytics-events.md`, `docs/release/decisions-stores-avant-soumission.md` §16, `docs/release/alignement-decisions-2026-11-11.md` (A9), `design/design-system.md`, `design/exports/reglages/` (README et `Welcoming screen.png`, `-1`, `-2`), `design/exports/paywall/`, et le code Android et iOS (§3).
**Limite de vérification** : je n'avais pas de shell dans cette session. Le code a été lu dans la copie de travail à jour de la fusion de la PR 329 (`148e6547`) ; `git fetch origin` n'a pas pu être lancé. **Avant le développement, l'agent dev relit les constats du §3 sur `origin/main`.**

**Décision du PM du 2026-12-02 (remplace la position et le style d'origine, avant la recette)** : **[Décidé, PM, 2026-12-02] la bannière est en PREMIÈRE position dans l'écran Réglages (premier élément du contenu qui défile, au-dessus de la première ligne) et reçoit le MÊME dégradé que le paywall** : fond `gradient` du paywall (du fond `bg/canvas` à `bg/gradient-end`, un seul jeton partagé avec l'écran d'offre ; **à deux arrêts sur Android seulement**, l'offre iOS utilise `gradient/auth-background` avec un palier de fond jusqu'à 17 % : la carte de chaque plateforme suit le jeton de l'offre de sa plateforme, écart assumé, voir « Écarts iOS » en §13) et titre au dégradé `gradient/brand-title` (style `title/bold-24`, celui de l'accroche du paywall), sans contour ni ombre en plus de ce que fait le paywall. Elle **remplace** la décision du 2026-12-01 « dernier élément, 32 dp sous « À propos et aide » » (D1) : « À propos et aide » **redevient le dernier élément de l'écran** et **AP1 n'a plus besoin d'être reformulé**. Conséquences : (1) l'apparition ou la disparition de la carte **déplace les lignes en dessous** : elle se fait en **fondu et ouverture de 200 ms** (instantanée si les animations sont supprimées), jamais en saut brusque, et la carte reste intouchable tant qu'elle n'est pas entièrement affichée ; (2) la carte est **première dans l'ordre de lecture** (TalkBack / VoiceOver arrivent d'abord sur le bouton Retour, puis sur elle) ; (3) **réserve de contraste** : le bout jaune-vert du dégradé du titre n'a que **1,4 à 1,7:1** sur le fond pâle (le bleu du début : 7,3:1 ; 3:1 jusqu'à environ la moitié du dégradé) ; le titre est en grand texte gras (seuil 3:1), et la carte se lit aussi par son texte secondaire en couleur standard (7:1) et par son nom pour le lecteur d'écran ; le PM a demandé ce rendu, il est livré tel quel avec cette réserve, listée dans la PR (alternative possible : un second arrêt du dégradé plus foncé, ou le titre sur toute la largeur de la carte) ; (4) la **limite du contour** : sans ombre ni contour, le haut de la carte se fond dans le fond de l'écran (fond identique au sommet du dégradé), c'est le bas de la carte, jaune-vert pâle, qui la dessine.

**Convention** : **[Décidé]** = décision du PM (source citée). **[Proposé]** = ma proposition, à valider. **[Code]** = constaté en lisant le code. **[Non vérifié]** = non confirmé sur une source officielle. Aucun texte n'est relu par un juriste (décision du PM du 2026-10-23, risque assumé).

---

## 1. Résumé pour le PM

**Le parcours en 8 lignes**
1. Tout en haut de **Réglages**, **avant la première ligne** [Décidé, PM, 2026-12-02 : première position, qui remplace « tout en bas »], une **carte calme au dégradé du paywall** présente Miff+ : « Découvre Miff+ » (titre en dégradé de marque) et une phrase sur ce que ça apporte (lieux de confiance et Miffs en nombre illimité, zones de danger). **Aucun prix, aucun essai, aucun chiffre** dans la bannière : ils sont dans le paywall, lus du store.
2. **Qui la voit** : une personne **sans Miff+**, dont l'état est **connu et confirmé par le serveur**. **Jamais** : Miff+ actif (essai, annulé non expiré, période de grâce, accordé à la main, abonnement pris sur l'autre store), **état pas encore connu** (chargement, hors connexion sans confirmation), **paiement suspendu ou remboursé**, **veille PREM-FIN**, Réglages restreints d'un compte sans Miff.
3. **Toucher la bannière** ouvre **le paywall existant**, tel quel (même écran, même croix qui apparaît après 3 s, mêmes états). C'est un geste voulu de la personne : aucune condition de « moment calme ».
4. **Achat pas encore ouvert** (`PREMIUM_PURCHASE` éteint, c'est le cas de tous les builds distribués aujourd'hui) : la bannière dit « **Miff+ arrive bientôt** » et ouvre le paywall dans sa variante « arrive bientôt » (rien n'est vendu).
5. **Au retour du paywall** : on retrouve Réglages exactement où on l'avait laissé. **Si la personne s'est abonnée, la bannière disparaît tout de suite**, sans rien relancer.
6. **Pas de bouton pour la fermer** : elle est discrète (texte court, aucune pastille d'alerte), sans pastille ni couleur d'alerte ; rien n'est gardé sur le téléphone.
7. **Aucun nouvel événement Analytics, aucune nouvelle donnée, aucune lecture de plus quand l'achat est éteint, aucun texte légal.** 6 langues (FR et EN écrits ici ; es, it, pt, de suivent la règle permanente du contrat de traduction).
8. **Cohabitation avec le paywall périodique** : la bannière **ne compte pas comme une ouverture** et ne déclenche rien ; **mais l'ouvrir à la main compte comme un affichage du paywall** : le compteur des 10 ouvertures repart à zéro et il n'y aura pas d'apparition périodique dans la même session (§6.4).

**Les 4 points les plus importants à contester si besoin**
- **P-1. Elle n'est pas fermable** (D6). Défaut : non. Une carte qu'on peut fermer oblige à retenir ce choix sur le téléphone (une donnée de plus, à citer dans la politique de confidentialité, et une règle « quand revient-elle ? »). En bas de Réglages, un écran qu'on ouvre exprès, elle ne dérange personne. Alternative en Q1.
- **P-2. Pas de prix ni d'essai dans la bannière** (D8). Défaut : rien. Ton calme, pas de chargement, pas de « Chargement des offres » dans les Réglages, pas de règle de store sur le prix à afficher près d'un bouton. Alternative en Q2.
- **P-3. La version « arrive bientôt » est montrée dans les builds distribués** (D11), comme tu l'as demandé. **Elle fait de Réglages un endroit où on annonce quelque chose qui n'existe pas encore** : même risque, même parade que `paywall-periodique.md` RS5 (risque assumé, valeur unique pour l'éteindre). `alignement-decisions-2026-11-11.md` A9 notait déjà que l'écran « arrive bientôt » restait « à décider » côté stores. Q3.
- **P-4. La veille PREM-FIN la masque** (D9). Une personne dont des Miffs sont en veille voit déjà, ailleurs, une carte « Reprendre Miff+ » : un second appel à s'abonner serait un cumul de messages.

**Ce qui est tranché (aucune question)** : la bannière est **en PREMIÈRE position** de Réglages [Décidé, PM, 2026-12-02 ; elle avait d'abord été demandée en dernière position, 2026-12-01, ce qui est remplacé] : **premier élément du contenu qui défile, au-dessus de la première ligne, pas collée au bord de l'écran** (D1) ; les vérifications de cohérence sont en §4.2. « À propos et aide » reste la dernière ligne et le dernier élément : **AP1 n'est pas à reformuler**.

**Écart à signaler (décision antérieure remplacée)** : jusqu'ici, **aucune bannière Premium dans les Réglages** (`feed-profil-reglages.md` A4 et B5, « aucun paywall depuis les Réglages » ; commentaires et test de `SettingsScreens.kt`, `SettingsListView`). **Ta demande du 2026-12-01 remplace cette règle.** Je n'ai modifié aucun de ces documents : la liste à aligner est au §10.4. La maquette d'origine (`Welcoming screen.png`) montrait déjà un encart Premium **en bas de la liste** avec un bouton d'essai et un prix ; **la bannière demandée est plus sobre** (elle présente et ouvre l'offre, elle ne vend pas).

---

## 2. Périmètre

**Dans ce ticket** : la bannière (deux variantes : « Découvre Miff+ » / « Miff+ arrive bientôt »), sa place, ses règles de visibilité, son comportement au toucher et au retour, ses textes en 6 langues, son accessibilité, sa cohabitation avec le paywall périodique et PREM-FIN, ses critères d'acceptation, le découpage Android puis iOS.

**Hors ticket** :
- **L'offre elle-même** (prix, essai, achat, restauration) : `paywall-v2.md`, SRV-8A / SRV-8I. Le paywall n'est **pas modifié**.
- **L'écran et la ligne « Abonnement »** : inchangés (ABO-1, SRV-8A).
- **Toute bannière ou carte ailleurs** (Feed, Profil) : non demandé.
- **Prix, essai, remise, compte à rebours, texte personnalisé** dans la bannière : non (D8).
- **Interrupteur « ne plus voir cette bannière »**, mémoire d'une fermeture : non (D6).
- **Mesure de conversion** de la bannière (événement distinct) : non (D13).
- **Textes légaux** : aucun modifié ; ce qui entrerait dans la vague unique est au §10.3.

---

## 3. Constats sur l'existant (lus dans le code, copie à `148e6547`, à reconfirmer sur `origin/main`)

| # | Constat | Source | Conséquence |
|---|---|---|---|
| E1 | **Réglages (Android)** : `SettingsScreen` = une colonne qui **défile** dans `SettingsScaffold` (barre blanche en haut, retour au début, titre centré, marges de sécurité du bas posées par `miffBottomInsets()`, **pas de barre d'onglets** sur ces écrans). Ordre : Mes informations, Mon compte, Langue, Notifications, Confidentialité, **Abonnement** (si visible), [ligne de diagnostic, builds de test seulement], **À propos et aide en dernier**. Le commentaire du fichier dit « Nothing else: no Premium banner or price on the list itself » | `ui/settings/SettingsScreens.kt` l.159-286 | C'est ce commentaire et le test qui l'accompagne (`SettingsScreensTest`, l.79) que le ticket remplace. La bannière s'ajoute **après** « À propos et aide », **dans** la colonne qui défile |
| E2 | **Réglages (iOS)** : `SettingsListView` dans `MiffFrame` (`ScrollView`, `VStack`), lignes dans l'ordre de `SettingsAccess.rows` : myInfo, account, notifications, language, privacy, [« Abonnement » glissée juste avant], **about en dernier**. Commentaire : « jamais d'encart Premium » | `Views/Settings/SettingsScreens.swift`, `Models/Main/SettingsModels.swift` l.39-54 | Même constat ; la bannière suit la dernière ligne |
| E3 | **Réglages restreints** (compte sans Miff, décision du PM du 2026-11-07) : seulement Mon compte, Confidentialité, À propos et aide ; Android : second appel `SettingsScreen(onOpenMyInfo = null, …)` dans `MainShell.kt` l.1602 ; iOS : `restricted = true`, aucune offre branchée (`onOpenOffer` par défaut vide) | `MainShell.kt`, `SettingsListView` | Pas de bannière dans cette liste (D10) |
| E4 | **La ligne « Abonnement »** : Android, **achat allumé** = toujours là, pour tous (un compte gratuit y trouve « Découvrir Miff+ ») ; **achat éteint** = seulement pour un Miff+ actif, après **une lecture de `entitlements/{uid}` à l'ouverture de Réglages** (`SubscriptionRowViewModel`). iOS : visible **seulement quand l'achat est allumé** (I4 de `premium-achat-reel.md` §23.1 : « aucune nouvelle lecture de `entitlements` dans un build distribué ») | `SubscriptionViewModel.kt` l.19-39 ; `SettingsDestinationView.swift` l.89-95 | **Aujourd'hui, un build distribué (achat éteint) ne montre rien d'abonnement à une personne gratuite.** La bannière est la première trace. iOS n'a **aucune** lecture d'abonnement dans Réglages quand l'achat est éteint : la bannière doit s'appuyer sur ce que l'app sait déjà (E5) |
| E5 | **Ce que l'app sait déjà du droit** : la liste des Miffs (`MiffDirectory` Android, `DirectoryState.ready` iOS) porte `premium` et `premiumKnown` (vrai seulement si la formule vient du serveur, **pas du cache**) ; elle est remise à jour **tout de suite** à chaque confirmation d'achat ou de restauration (`premium-achat-reel.md` §4.4 point 5). Android lit en plus l'état détaillé (`SubscriptionStatus` : `Free`, `Manual`, `Store` avec `StoreState` = trial, active, canceled, grace, **on_hold, expired, revoked**) pour l'écran Abonnement | `MiffDirectory.kt` l.56-70 ; `PeriodicPaywallSituation+Builders.swift` l.5-13 ; `SubscriptionLogic.kt` | La bannière peut décider **sans appel de plus** quand l'achat est éteint (aucun état on_hold ou revoked n'existe alors : seuls des Miff+ manuels). Quand l'achat est allumé, la lecture de l'état que l'écran Abonnement fait déjà peut servir (au plus **une** lecture de plus par ouverture de Réglages, D4) |
| E6 | **Le paywall a déjà une raison « Abonnement »** : `PaywallReason.SUBSCRIPTION` (Android) / `.subscription` (iOS), valeur d'événement existante `subscription`, ouvert « exprès » depuis Réglages > Abonnement. **Toutes les entrées** passent par la même route et préviennent le paywall périodique à l'affichage (`onDisplayed`, PP11) | `PlaceRules.kt` l.102-105, `PlaceNavigation.kt` l.296-328, `MainShell.kt` l.816, `MiffHosts.swift` l.379 | La bannière **réutilise** cette raison : aucune route ni valeur d'événement nouvelle, et la remise à zéro du compteur périodique est **automatique**. **À vérifier** : la variante « arrive bientôt » avec la raison « Abonnement » n'a **jamais été atteinte en diffusion** (la ligne Abonnement n'existait pas pour un compte gratuit achat éteint) : elle ne doit afficher **aucune phrase de contexte** (comme `PERIODIC`, `paywall-periodique.md` P6) |
| E7 | **Paywall en variante « arrive bientôt »** quand l'achat est éteint : « Miff+ arrive bientôt / Cette option n'est pas encore ouverte. » (clés historiques `place_paywall_soon*`), aucun prix, aucun bouton d'achat, croix après 3 s | `PaywallOffer.kt` l.39, `PlaceNavigation.kt` l.307-316 | La bannière « arrive bientôt » mène à **cette** variante |
| E8 | **Le paywall périodique n'affiche jamais « par-dessus un écran empilé »** (moment calme = un onglet principal, rien d'autre) ; Réglages est un écran empilé | `paywall-periodique.md` §4.1 | Les deux ne peuvent pas se superposer ; à vérifier par un test (SB18) |
| E9 | **Analytics** : `paywall_shown` et `paywall_dismissed`, paramètre `trigger` seulement, valeurs `extra_miff`, `extra_trusted_place`, `danger_zone`, `subscription`, `periodic` ; seulement avec consentement | `docs/contracts/analytics-events.md` l.27-28 | Réutiliser `subscription` ne change pas le contrat |
| E10 | **Les six langues sont `required`** : toute nouvelle clé arrive dans **fr, en, es, it, pt, de dans la PR qui l'introduit** ; clé commune traduite **une fois** puis copiée dans Android et iOS | `i18n-keys.md` « Ajouter ou modifier un texte » §3-4, `i18n-languages.json` | §7 |
| E11 | **Maquette d'origine** (`design/exports/reglages/Welcoming screen.png`) : un encart jaune-vert à contour bleu **sous** la liste (accroche en dégradé « Débloquez l'ensemble des fonctionnalités de Miff ! », bouton « Commencer l'essai gratuit (7 j) », « Puis 4,99 €/mois pendant 1 an », bulle « Annulable à tout moment ») ; `-2` : la ligne « Abonnement » pour un abonné | `design/exports/reglages/README.md` | Point de départ visuel pour le designer, **pas à reproduire** (prix, essai et bouton d'achat sont écartés, D8) ; textes au vouvoiement : tutoiement partout |

---

## 4. Parcours et emplacement

### 4.1 Parcours de bout en bout

1. La personne ouvre **Réglages** (depuis le Profil). Les lignes s'affichent comme aujourd'hui, **sans attente**.
2. Une fois l'état du droit connu (E5) et si la bannière doit être visible (§5), elle **apparaît en fondu** (courte durée ; **instantanée** si les animations sont réduites) **tout en haut**, au-dessus de la première ligne. Aucune place n'est réservée avant ; son arrivée **déplace les lignes vers le bas en 200 ms** (fondu et ouverture, instantané si les animations sont réduites), jamais en saut brusque.
3. La personne la lit, ou ne la regarde pas. Rien n'est demandé.
4. Si elle la **touche** : le **paywall** s'ouvre, comme depuis les autres entrées (Android : écran empilé ; iOS : plein écran). La croix apparaît après 3 s (règle du paywall, inchangée).
5. Elle **ferme** le paywall (croix, retour système, geste iOS une fois permis) : retour à **Réglages à la même position de défilement**, bannière toujours là si elle n'a pas Miff+.
6. Si elle **s'abonne** (achat ou restauration réussis, achat allumé) : le paywall passe à « Tu as Miff+. Merci ! », elle ferme ; **la bannière a disparu** (§6.3).

### 4.2 Emplacement : en PREMIÈRE position [Décidé, PM, 2026-12-02, remplace « en dernière position » du 2026-12-01] et vérifications de cohérence

**Interprétation retenue (D1, révisé le 2026-12-02)** : la bannière est **le premier élément du contenu qui défile**, juste sous la barre du haut et **au-dessus de la première ligne**, **séparée d'elle par 24 dp** (plus qu'entre deux lignes) pour qu'on ne la prenne pas pour une ligne de plus ; au-dessus, seule la marge habituelle du contenu (16 dp). Elle **n'est pas épinglée** (pas de pied fixe), donc elle défile avec la liste. Ancienne interprétation (2026-12-01, abandonnée) : dernier élément, 32 dp sous « À propos et aide ».

| Vérification | Résultat |
|---|---|
| **Défilement** | Android : la bannière entre dans la colonne qui défile (E1) ; iOS : dans le `VStack` du `ScrollView` (E2). En première position elle est **toujours visible à l'ouverture**, même sur un petit écran ou à grande police (la carte grandit, la liste défile en dessous). **Elle déplace les lignes** quand elle apparaît ou disparaît : animation de 200 ms (ouverture + fondu), instantanée en mouvement réduit ; une ligne ne « saute » pas sous le doigt. **Aucun conflit** |
| **Barres système** | Android : la carte est sous la barre blanche du haut (marge du contenu) ; `miffBottomInsets()` (barre de navigation, geste, clavier) reste appliqué à la colonne : la dernière ligne (« À propos et aide ») ne passe pas sous la barre de navigation. iOS : la zone sûre est déjà respectée par le `ScrollView`. **Aucune barre d'onglets** sur ces écrans (Android E1). À confirmer sur l'OPPO (navigation à 3 boutons) et l'iPhone 11 Pro |
| **Accessibilité** | La bannière est **la première dans l'ordre de lecture après le bouton Retour** : un balayage TalkBack ou VoiceOver arrive d'abord sur Retour, puis sur elle, puis sur les lignes ; cohérent avec sa place. Voir §9 |
| **« À propos et aide » dernière ligne** (AP1 de `reglages-a-propos.md`, décision Q1 du PM du 2026-11-13) | **Aucun conflit** depuis la décision du 2026-12-02 : la bannière est au-dessus de la liste, « À propos et aide » reste la dernière ligne **et** le dernier élément. **AP1 n'est pas reformulé**, les commentaires et tests « dernier » restent vrais (un test vérifie en plus que la bannière est avant la première ligne) |
| **Ligne de diagnostic** (builds de test) | Reste au-dessus de « À propos et aide » ; la bannière est toujours avant la première ligne |
| **Ligne « Abonnement »** (achat allumé) | Reste **avant** « À propos et aide » (iOS : « se glisse juste avant »). Elle n'est **pas voisine** de la bannière (« À propos et aide » les sépare). Voir D12 pour la redondance |
| **Section « Abonnement » de PREM-FIN** | PREM-FIN écrit « section de l'écran Abonnement » : c'est **l'écran Abonnement**, pas la liste des Réglages (aucune section de ce nom dans la liste). **Aucun voisinage.** Voir §6.5 pour les cartes de veille |
| **« Mes Miffs (Réglages) » de PREM-FIN §4.1** | **Écart de PREM-FIN, pas de ce ticket** : le texte place une carte de préavis « dans « Mes Miffs » (Réglages) », or la liste des Réglages n'a **aucune** section « Mes Miffs » (le carrousel est dans le Profil, `feed-profil-reglages.md` Q2). Quel que soit l'endroit que PREM-FIN choisira dans Réglages pour ses cartes, **la bannière reste en dernier et se masque pendant la veille** (D9). À corriger côté PREM-FIN, signalé en §16 |

---

## 5. Qui voit la bannière, dans quel état

La bannière est visible **si et seulement si TOUT est vrai** :

| # | Condition |
|---|---|
| V1 | **Réglages complets** (la personne a au moins une Miff ; pas les Réglages restreints, D10). |
| V2 | **Pas de droit Miff+ en cours** : ni essai, ni abonnement actif, ni annulé mais non expiré, ni période de grâce, **ni Miff+ accordé à la main encore valide**, **ni abonnement d'un autre store encore valide** (la lecture du droit est celle des règles : `active` vrai et `expiresAt` dans le futur). |
| V3 | **L'état est connu et confirmé par le serveur** (E5 : `premiumKnown`). Pendant le chargement, après une lecture échouée, ou **hors connexion sans réponse du serveur** (formule venue du cache seulement) : **aucune bannière**, aucun repère de chargement, aucune place réservée (D5). |
| V4 | **L'abonnement n'est pas « suspendu » ni « remboursé »** (états `on_hold` et `revoked` de `premium-achat-reel.md` §8) : la personne a déjà un abonnement chez le store (risque de double achat) ou vient d'être remboursée (une invitation à s'abonner serait maladroite). Un abonnement **expiré** (`expired`), lui, **voit** la bannière. Quand l'achat est éteint, ces deux états n'existent pas encore : la règle ne coûte rien (D4). |
| V5 | **Pas de veille PREM-FIN en cours** (D9, §6.5). Tant que PREM-FIN n'est pas livré, cette condition est toujours vraie. |

**Tableau récapitulatif**

| Situation | Bannière | Pourquoi |
|---|---|---|
| Compte gratuit, état confirmé | **Oui** | Cible |
| Essai en cours (`trial`) | Non | Miff+ actif (comme `paywall-periodique.md` D1) |
| Actif, renouvelé | Non | Idem |
| Annulé, pas encore expiré (`canceled`) | Non | Droit encore actif ; PREM-FIN affichera son préavis ailleurs |
| Période de grâce (`grace`) | Non | Droit actif ; seul le message de paiement de SRV-8A parle |
| Accordé à la main, valide | Non | Droit actif (testeurs) |
| Accordé à la main, expiré | **Oui** | Redevenu un compte gratuit (« aucune trace d'abonnement » aujourd'hui) |
| Abonnement pris sur l'autre store, valide | Non | Droit actif ; l'écran Abonnement dit « souscrit dans l'App Store / Google Play » |
| Suspendu (`on_hold`) | Non | Paiement à régler ailleurs ; pas de double message |
| Remboursé / révoqué (`revoked`) | Non | Ton neutre, aucune sollicitation |
| Expiré (`expired`), sans veille | **Oui** | Il peut reprendre quand il veut (`premium-achat-reel.md` §8) |
| Expiré avec excédent, **veille en cours** | Non | La carte de veille propose déjà « Reprendre Miff+ » (PREM-FIN) |
| Achat **en attente** (`pending`, paiement différé) | Oui, puis le paywall dit « Ton paiement est en cours de validation » | Aucun droit encore ; l'état est géré **par le paywall**, pas par la bannière |
| Réglages restreints (aucune Miff) | Non | L'onboarding n'est pas terminé, rien à débloquer sans Miff (D10) |
| Hors connexion, formule seulement connue par le cache | Non | V3 : une estimation n'est pas un droit |
| Lecture échouée | Non | V3 |

---

## 6. Règles de comportement

### 6.1 Deux variantes de texte, selon que l'achat est allumé

- **Achat allumé** (`PREMIUM_PURCHASE` allumé, SRV-8 en service) : titre « Découvre Miff+ » ; toucher = le paywall avec les offres.
- **Achat éteint** (tous les builds distribués aujourd'hui) : titre « Miff+ arrive bientôt » ; toucher = le paywall en variante « arrive bientôt » (E7). **Honnête** : la bannière ne promet pas d'offre, elle dit que ce n'est pas encore ouvert.
- **Aucun drapeau propre à la bannière** : elle suit `PREMIUM_PURCHASE` (existant). L'éteindre = une valeur unique `MiffPlusBannerDefaults.ENABLED` à `false` dans chaque app (une PR d'une ligne, testée), **sans réglage distant** (même principe que `OPENINGS_BETWEEN = 0` du paywall périodique).

### 6.2 Toucher : ouvre le paywall existant, rien de plus

- **Même écran, mêmes états, même croix différée de 3 s** (`paywall-v2.md` §6) : **aucune modification du paywall**. La personne a touché exprès : la règle des 3 s s'applique comme à toute entrée.
- **Raison** : celle de l'entrée « Abonnement » existante (E6), **aucune phrase de contexte** (ni « Tu as atteint 3 lieux », ni « Tes lieux actuels restent en place »). Si l'écran livré exige une phrase de contexte dans ce cas, **le dev le signale dans la PR et le PM tranche** : aucune phrase n'est inventée.
- **Un seul affichage** même si la personne touche deux fois vite (comme `launchSingleTop` / garde de présentation existants).
- **Pas de conditions de « moment calme »** (premier appui, 1,5 s) : ce sont des conditions d'une apparition **non sollicitée** ; ici, le geste est volontaire.

### 6.3 Retour du paywall, et effet d'un abonnement

- **Fermeture sans achat** (croix, retour, geste iOS) : retour à Réglages **à la même position de défilement**, rien n'a changé, la bannière est toujours là. Aucun message (aucun « tu as refusé »).
- **Achat ou restauration réussi** : l'écran du paywall passe à l'état « Abonné » déjà livré (« Continuer » actif tout de suite). **La bannière disparaît dès que le droit est confirmé**, **sans relancer Réglages** : elle suit la formule que l'app met déjà à jour **immédiatement** à chaque confirmation (E5). Si la confirmation arrive **après** le retour à Réglages, **la bannière disparaît à ce moment-là** (fondu, ou instantanée si animations réduites). Si la bannière avait le focus du lecteur d'écran, le focus passe à l'élément précédent (« À propos et aide »), jamais perdu.
- **Achat en cours ou en attente à la fermeture** : rien ne change tant que le droit n'est pas confirmé ; la bannière reste (puis disparaît à la confirmation).
- **Abonnement pris sur un autre appareil** pendant que Réglages est ouvert : pas de rafraîchissement temps réel garanti ; elle disparaît à la **prochaine lecture du droit** (retour au premier plan, ouverture suivante de Réglages). Si la personne la touche alors, le paywall dit « Tu as Miff+ » (existant) : rien d'inquiétant.

### 6.4 Cohabitation avec le paywall périodique (« toutes les 10 ouvertures »)

**Principe** : la bannière **ne déclenche pas** et **ne contourne pas** la règle ; les deux se parlent **uniquement par l'affichage du paywall**, déjà branché sur toutes les entrées.

| Question | Réponse |
|---|---|
| La bannière **compte-t-elle comme une ouverture** ? | **Non.** Une ouverture est un démarrage à froid ou un retour au premier plan après 30 minutes ou plus (`paywall-periodique.md` §4.2) ; voir, ou rester sur, Réglages n'en est pas une. Le compteur n'est **pas touché** par l'affichage de la bannière |
| Toucher la bannière **déclenche-t-il** l'apparition périodique ? | **Non.** Il ouvre **le paywall** (raison « Abonnement », valeur `subscription`), pas une apparition périodique |
| Que devient le compteur quand le paywall s'affiche par la bannière ? | **Remis à zéro**, comme pour **tout** affichage du paywall, quel que soit le déclencheur (PP11, D4 de ce ticket : branchement existant `onDisplayed`). La personne qui vient de voir l'offre **ne la revoit pas par surprise** |
| Et dans la **même session** ? | L'affichage par la bannière compte comme « paywall déjà montré dans cette session » : **aucune apparition périodique** avant la session suivante (PP10, PP11) |
| La bannière **contourne-t-elle** la cadence ? | **Non** : elle n'ajoute aucune apparition **non sollicitée** ; c'est la personne qui touche. Elle peut donc voir l'offre aussi souvent qu'elle le veut, **sans effet pervers** sur le rythme des apparitions automatiques |
| Le paywall périodique peut-il **s'ouvrir par-dessus Réglages** ? | **Non** : Réglages est un écran empilé, et le « moment calme » exige un onglet principal sans écran empilé (E8). Deux offres ne se superposent jamais (« paywall déjà à l'écran », §5 de `paywall-periodique.md`) |
| Le toucher de la bannière compte-t-il comme le « **premier appui** » de la session ? | Oui, comme tout appui sur un élément actionnable ; **sans conséquence** : le paywall est alors affiché et le compteur à zéro |
| **Aucune dépendance** | Aucune donnée de plus, aucun compteur propre à la bannière, aucune modification de `PeriodicPaywallRules` : seulement la **liste des entrées** (la bannière utilise celle qui existe) |

### 6.5 Cohabitation avec PREM-FIN (fin d'abonnement, veille)

- **Ne contredit jamais** la section « Abonnement » de l'écran Abonnement ni les états de veille : la bannière est **masquée** dans tous les états où PREM-FIN parle à la personne (D9).
- **Préavis (Miff+ encore actif, annulé)** : droit actif → **pas de bannière** (V2) ; la carte de préavis de PREM-FIN s'affiche **seule**.
- **Veille (`dormant`, y compris suspension de paiement)** : **pas de bannière** (V5) : la carte de veille de PREM-FIN porte déjà « Reprendre Miff+ » (ou « Découvrir Miff+ » avant l'achat réel) ; **un second appel à s'abonner serait un cumul de messages et pourrait être lu comme une pression** pour une personne dont des proches dépendent de ce qui est en veille. **Interface** : le test de visibilité reçoit un fait « veille en cours » (faux tant que PREM-FIN n'est pas livré) ; PREM-FIN le fournira. **Aucun code de PREM-FIN n'est écrit par ce ticket.**
- **Après la veille (`done`, récapitulatif « La veille est terminée »)** : la bannière **redevient visible** si la personne est sans Miff+ (V1 à V5). Elle ne se superpose à aucun message : la carte de récapitulatif est dans le Feed.
- **Réabonnement pendant la veille** : droit actif → pas de bannière ; **aucun effet** sur le rétablissement de PREM-FIN.
- **Cartes de PREM-FIN dans Réglages (s'il y en a)** : si PREM-FIN en place dans Réglages, l'ordre est à décider avec lui (la bannière est masquée pendant la veille, D9) ; la bannière de ce ticket reste **la première de la liste des lignes**.
- **États `on_hold` et `revoked`** : mêmes que ceux de PREM-FIN (pas de veille avant la fin de la suspension, remboursement traité comme l'expiration) ; la bannière suit sa propre règle V4, sans dépendre des délais de PREM-FIN.

---

## 7. Textes (tutoiement, ton calme ; **à valider par le PM avec les maquettes** ; aucun point d'exclamation, aucun mot de la liste interdite « urgent », « dernière chance », « n'attends plus », « tu rates » ; aucune mention de sécurité, de proches ni de limite atteinte)

**Règles** : **aucun prix, aucune devise, aucune durée d'essai, aucun pourcentage, aucun nombre de lieux ou de Miffs** dans ces textes (D8). Les prix et l'essai ne seraient écrits **que lus du store** (alternative Q2). « Miff+ » est un nom de marque (comme `settings_subscription_plan_name`). Préfixe `settings_` (déjà connu du contrat). **Clés communes**, traduites **une seule fois** puis copiées dans Android et iOS ; **les six langues arrivent dans la PR** (E10).

| Clé | FR | EN |
|---|---|---|
| `settings_banner_title` | « Découvre Miff+ » | "Discover Miff+" |
| `settings_banner_body` | « Lieux de confiance et Miffs en nombre illimité, et zones de danger. » | "Unlimited trusted places and Miffs, plus danger zones." |
| `settings_banner_soon_title` | « Miff+ arrive bientôt » | "Miff+ is coming soon" |
| `settings_banner_soon_body` | « Lieux de confiance et Miffs en nombre illimité, et zones de danger. Ce n'est pas encore ouvert. » | "Unlimited trusted places and Miffs, plus danger zones. It isn't open yet." |
| `settings_banner_action_a11y` | « Voir la présentation de Miff+ » (étiquette de l'action pour le lecteur d'écran : Android `onClickLabel`, iOS indice) | "See what Miff+ offers" |

- **Pas de bouton écrit** (« Voir », « S'abonner ») : toute la carte est la commande, avec un **chevron** comme les lignes de Réglages (le chevron est décoratif, sans libellé).
- **Pourquoi « Découvre Miff+ » et non « Reprendre Miff+ »** : le même texte sert à une personne qui n'a jamais eu Miff+ **et** à une personne dont l'abonnement a expiré ; un verbe neutre évite de lui rappeler qu'elle l'a perdu.
- **Phrase de la bannière** : les trois bénéfices existants du paywall (« Lieux de confiance illimités », « Nombre de Miffs illimité », « Zones de danger »), **sans nombre** (la limite gratuite change si le PM la change ; `paywall-v2.md` §5.4 note déjà ce risque d'alignement). Aucune phrase ne dit ce qui manque à la formule gratuite.
- **Longueurs** : la version allemande est la plus longue ; les textes **passent à la ligne**, jamais tronqués (§9). Contrôle de longueur du script de parité (famille « sensible » : à signaler à la PR de traduction).
- **EN** : les ordres de mots sont indicatifs ; `es`, `it`, `pt` (Portugal), `de` suivent le glossaire `docs/i18n/glossaire.md` et le guide de style, **tutoiement**, sans marque de genre.
- **Ajout au contrat** `docs/contracts/i18n-keys.md` : mention de `settings_banner_*` dans la ligne du préfixe `settings_` (par la PR de développement).
- **Les clés `place_paywall_soon*` ne sont pas réutilisées** : elles sont en attente de migration vers `paywall_*` (contrat) ; une clé de bannière indépendante évite de lier les deux.

---

## 8. Cas limites

1. **Premier affichage de Réglages juste après la connexion** : l'état n'est pas encore connu (V3) : la bannière arrive quand il l'est, ou jamais si la lecture échoue. Aucun message.
2. **Hors connexion, formule connue seulement par le cache** : **pas de bannière** (V3). Une fois la connexion revenue et la formule confirmée, elle apparaît à la prochaine lecture (retour au premier plan, ouverture suivante de Réglages).
3. **Hors connexion APRÈS l'affichage** : elle reste affichée tant que Réglages est ouvert (aucune raison de la retirer) ; si la personne la touche, le paywall s'ouvre et **gère lui-même** ses états hors connexion (achat allumé : « Prix indisponibles » + « Réessayer » ; achat éteint : « arrive bientôt »). **La bannière n'ajoute aucun message.**
4. **Achat allumé, hors connexion** : jamais de « Chargement » dans la bannière (aucun prix à lire) : elle ne dépend d'aucun appel au store.
5. **Rotation, changement de langue ou de thème** : la bannière reste (si les conditions restent vraies) ; **aucune** réanimation d'apparition ; la langue change son texte.
6. **Grande police** : la carte grandit, tout est lisible, **le contenu défile** (§9).
7. **Compte qui change** (déconnexion puis autre compte sur le même téléphone) : la bannière est **recalculée** pour le nouveau compte (rien n'est gardé entre deux comptes : aucun état local).
8. **Droit qui expire pendant que Réglages est ouvert** : la bannière **n'apparaît pas toute seule** ; elle apparaît à la prochaine lecture du droit (jamais d'apparition « par surprise » sous le doigt).
9. **Droit qui apparaît pendant que Réglages est ouvert** (testeur qui reçoit un Miff+ manuel) : à la prochaine lecture, la bannière disparaît.
10. **Miff+ accordé à la main qui expire** : traité comme gratuit (§5) ; aucune veille si aucun excédent.
11. **Toucher pendant l'apparition (fondu)** : la carte devient touchable **quand elle est entièrement affichée** (pas de toucher fantôme sur une carte à moitié transparente).
12. **Deux affichages quasi simultanés du paywall** (la bannière et une apparition périodique) : impossible (E8) ; sinon la règle « paywall déjà à l'écran » du périodique s'applique.
13. **Navigation arrière pendant que le paywall est ouvert** : Android, retour **ignoré avant 3 s** (règle du paywall, inchangée) ; la bannière n'y change rien.
14. **Accès par un lien ou une notification** : sans objet (aucun lien profond vers la bannière).
15. **Compte sans connexion à un store** (appareil Android sans Google Play) : achat allumé, le paywall dit déjà « offres indisponibles » ; la bannière reste visible (elle ne dépend pas du store). **À signaler au dev si le comportement est inhabituel.**
16. **Écran de Réglages réaffiché après le paywall (retour de l'arrière-plan)** : la bannière est recalculée ; si la formule n'est plus « connue » (cache), elle disparaît sans bruit (V3).

---

## 9. Accessibilité

- **Lecteur d'écran** (TalkBack, VoiceOver) : la carte est **un seul élément**, de rôle **bouton**, dont le nom est « titre, corps » (« Découvre Miff+, Lieux de confiance et Miffs en nombre illimité, et zones de danger. ») ; l'action est étiquetée par `settings_banner_action_a11y`. Le chevron est ignoré. **Elle est la première dans l'ordre de lecture, juste après le bouton Retour** (décision du 2026-12-02), comme dans l'ordre visuel.
- **Apparition et disparition** : annoncées **seulement si le focus était dessus** (alors le focus passe à l'élément précédent) ; **aucune annonce vocale** à l'apparition (ce n'est pas une alerte).
- **Cible tactile** : toute la carte est touchable, **≥ 48 dp (Android) / 44 pt (iOS)** en hauteur et largeur.
- **Taille de texte** (Dynamic Type, taille de police Android au maximum, 200 %) : **rien n'est tronqué ni superposé**, la carte grandit, **l'écran défile** ; test à la plus grande taille, dans les six langues (l'allemand est le plus long).
- **Contraste** : texte et fond ≥ **4,5:1** (AA), contour et chevron ≥ **3:1** ; **jamais de texte gris pâle** ni d'information portée par la seule couleur (la carte se lit sans couleur : titre + corps + chevron). **Jamais de rouge ni d'orange** (cela évoquerait un statut d'alerte). Jetons de `design/design-system.md` (§11). **Exception demandée par le PM le 2026-12-02** : le titre est au dégradé `gradient/brand-title` comme l'accroche du paywall ; c'est un grand texte gras (seuil 3:1) dont le bout jaune-vert tombe à 1,4 à 1,7:1 sur le fond pâle (réserve listée dans la PR) ; le texte secondaire reste en couleur standard (7:1) et porte le sens avec le titre.
- **Mouvement réduit** : apparition instantanée.
- **Écriture de droite à gauche** : utiliser début/fin, jamais gauche/droite (le chevron suit la direction) ; non testable aujourd'hui (aucune langue concernée).
- **Clavier / Switch Control / Full Keyboard Access** : la carte est atteignable en premier (après Retour), activable par Entrée / Espace ; jamais de piège de focus.
- **Pas de vibration, pas de son** à l'apparition.
- **Ton** : voir §7 ; la bannière **ne dit jamais** que l'absence de Miff+ met quelqu'un en danger.

---

## 10. Analytics, données, légal, documents à aligner

### 10.1 Analytics [D13]
**Aucun nouvel événement, aucun nouveau paramètre ; la liste blanche est inchangée.** L'**affichage** de la bannière **n'émet rien**. Le toucher ouvre le paywall, qui émet les événements **existants** `paywall_shown` puis `paywall_dismissed` avec `trigger = subscription` (valeur existante), **seulement avec le consentement Analytics**, **jamais de position, de nom, de durée ni d'indication de formule**. Conséquence assumée : on **ne distingue pas** les ouvertures venues de la bannière de celles venues de la ligne Abonnement. Si le PM veut les mesurer à part : Q4 (une valeur de plus au contrat, une PR de plus).

### 10.2 Données personnelles et coûts
**Aucune nouvelle collecte, aucun stockage** (la bannière n'est pas fermable : aucun état local), **aucune écriture Firestore**, **aucune permission**, **aucun secret**. **Lectures** : **aucune de plus** quand l'achat est éteint ; achat allumé, au plus **une** lecture de l'état d'abonnement par ouverture de Réglages, **seulement si** la décision de V4 l'exige et qu'aucune donnée déjà lue ne suffit (le dev documente son choix dans la PR). **Coût : 0 €.** **Application de la règle d'or** : aucune dépendance, aucun service.

### 10.3 Légal : aucun texte modifié maintenant
**Rien d'obligatoire** pour ce ticket tel que recommandé (aucune donnée, aucune finalité nouvelle). **Ce qui entrerait dans la vague légale unique (`docs/legal/README.md` §4, risques assumés)**, à lister par le PM quand il ouvre la vague :
- **Une ligne de risque assumé** : promotion de Miff+ dans l'app, **y compris la variante « arrive bientôt »** (service annoncé non disponible : pratique commerciale et lecture par les stores, **non vérifié**, même famille que RS5 de `paywall-periodique.md`) ; elle complète les lignes RP3 et RS6 déjà consignées.
- **Seulement si Q1 devient « fermable »** : une ligne dans la politique (art. 11 « stockage sur ton téléphone » et art. 7 « Données stockées sur ton téléphone ») pour l'indicateur local de fermeture, comme pour le compteur du paywall périodique (J76).
- **Stores** : aucune déclaration nouvelle (Apple App Privacy, Google Data safety : aucune collecte nouvelle). **Fiches des stores** : si une capture de Réglages avec la bannière est publiée, `aso-marketing` vérifie qu'elle n'affiche pas un prix en dur ni une promesse d'essai.

### 10.4 Documents à aligner par la PR de développement (non modifiés ici)
- `docs/tickets/feed-profil-reglages.md` : critère **A4** (« ni encart Premium ») et **B5** (« aucun paywall depuis les Réglages », « bandeau Premium masqué ») : ajouter « remplacé le 2026-12-01 par `reglages-banniere-miff-plus.md` ».
- `docs/tickets/reglages-a-propos.md` : **AP1 : inchangé** depuis la décision du 2026-12-02 (la bannière est en première position).
- `docs/tickets/paywall-periodique.md` §15 (« Paywall … depuis les Réglages : toujours non retenus ») et `docs/tickets/paywall-v2.md` §6.2 (ligne « Profil / écran Abonnement (encart d'achat) ») : ajouter la bannière comme **entrée volontaire** (raison « Abonnement »), **sans effet sur la cadence** (§6.4).
- `docs/contracts/i18n-keys.md` : `settings_banner_*` dans la ligne `settings_`.
- Commentaires et tests : `SettingsScreens.kt` (KDoc « Nothing else: no Premium banner… »), `SettingsScreensTest.kt` l.79, `SettingsListView` (« jamais d'encart Premium »), tests de `SettingsAccess` (« dernière ligne »).
- `design/design-system.md` : le composant « bannière Miff+ » une fois dessiné.
- `docs/release/decisions-stores-avant-soumission.md` §16 : note sur la variante « arrive bientôt » dans Réglages (`release-manager`).

---

## 11. Écrans à fournir et maquettes

Règle du 2026-10-28 : **avant le développement**, le PM fournit l'**export PNG** (rangé dans `design/exports/reglages-banniere/`). **Aucune maquette n'existe pour ce composant.** La maquette d'origine `design/exports/reglages/Welcoming screen.png` (encart sous la liste) est une **inspiration**, pas une cible (E11). **À dessiner par l'agent design** (même design Android et iOS) :

| # | Écran / état | À montrer |
|---|---|---|
| M1 | **Réglages complet, compte gratuit, achat allumé** | Bannière « Découvre Miff+ » **en premier**, **24 dp d'espace** avant la première ligne, puis la liste jusqu'à « À propos et aide » en dernier ; la carte au **dégradé du paywall** et titre en dégradé de marque |
| M2 | **Même écran, achat éteint** | Bannière « Miff+ arrive bientôt » |
| M3 | **Réglages sur petit écran / grande police (200 %)** | La carte **en haut**, qui grandit (titre et texte sur plusieurs lignes), la liste qui défile en dessous, « À propos et aide » en bas avec la marge de la barre de navigation Android / de l'indicateur d'accueil iOS |
| M4 | **Zoom sur la carte, états** | Repos, **appuyée** (pressed), **focalisée** (clavier / lecteur d'écran), **désactivée : sans objet** ; contraste vérifié (AA pour le texte secondaire ; réserve sur le bout jaune-vert du titre, voir §9) |
| M5 | **Allemand (le plus long) et anglais** | Retours à la ligne, aucune coupe |
| M6 | **Apparition / disparition** | Fondu (et version « mouvement réduit » : instantanée) ; la carte disparue (compte abonné) : la liste **sans** bannière |
| M7 | **Le paywall ouvert depuis la bannière** | **Rien de nouveau** : l'écran existant (`design/exports/paywall/`), avec **et sans** phrase de contexte (variante « arrive bientôt » incluse) |

**Composants et jetons à réutiliser** (`design/design-system.md`) : **depuis le 2026-12-02** : fond au **dégradé du paywall** (jeton partagé, `bg/canvas` vers `bg/gradient-end`), arrondi `radius/md`, **ni contour ni ombre**, pastille d'icône `action/primary-tint-20` (même pastille que les lignes de Réglages), **titre au dégradé `gradient/brand-title`** (`title/bold-24`), texte secondaire en `text/description`, chevron des lignes (avant : carte `bg/surface`, contour et ombre, titre noir 16 : abandonné). **Contrainte de ton** : pas de rouge, pas d'orange, pas de bulle jaune « Annulable à tout moment » (c'est un élément de vente, il reste dans le paywall). **Si les maquettes ne sont pas fournies** : le dev **propose** l'écran, le liste et le justifie dans la PR ; **tous les écarts** sont listés (règle du 2026-10-28).

---

## 12. Critères d'acceptation (testables)

**Environnement** : tests unitaires de la règle de visibilité (fonction pure, **sans plateforme**), états simulés (droit, état du store, veille, achat allumé ou non, hors connexion), horloge injectable ; sur téléphone : Miff+ accordé à la main (testeurs) et, achat allumé, faux magasin (Debug) / compte de test.

### Visibilité
- [ ] **SB1** Compte **gratuit**, état **confirmé par le serveur**, Réglages complets : la bannière est visible, **premier élément** du contenu, **avant la première ligne** (Mes informations), séparée d'elle par 24 dp (plus que l'espace entre deux lignes) ; « À propos et aide » reste la dernière ligne. Fond au dégradé du paywall (même jeton) et titre au dégradé de marque (même style).
- [ ] **SB2** **Jamais** pour : essai, actif, annulé non expiré, grâce, Miff+ manuel valide, abonnement d'un autre store valide (un test par cas).
- [ ] **SB3** **Jamais** tant que l'état n'est pas connu : chargement, lecture échouée, hors connexion sans réponse du serveur (formule venue du cache). **Aucun** repère de chargement ni espace réservé (l'arrivée de la carte, au-dessus de la liste, déplace les lignes en 200 ms, sans saut, et sans toucher possible avant la fin de l'affichage de la carte).
- [ ] **SB4** **Jamais** pour `on_hold` et `revoked` (achat allumé ; test simulé quand l'achat est éteint) ; **visible** pour `expired` sans veille.
- [ ] **SB5** **Jamais** dans les **Réglages restreints** (compte sans Miff), Android et iOS.
- [ ] **SB6** **Jamais** pendant une **veille PREM-FIN** (test avec le fait « veille en cours » simulé ; **non testable de bout en bout avant PREM-FIN**) ; **visible** de nouveau après `done`.
- [ ] **SB7** Compte **qui change** (déconnexion puis autre compte) : la bannière est recalculée ; aucun état n'est gardé entre deux comptes.

### Contenu et variantes
- [ ] **SB8** Achat **allumé** : titre « Découvre Miff+ », corps `settings_banner_body` ; achat **éteint** : « Miff+ arrive bientôt », corps `settings_banner_soon_body`.
- [ ] **SB9** **Aucun prix, aucune devise, aucune durée, aucun pourcentage, aucun chiffre** dans les textes de la bannière, dans **les six langues** (test automatique : pas de chiffre ni de symbole monétaire dans les valeurs de `settings_banner_*`) ; aucun mot de la liste interdite (§7).
- [ ] **SB10** Textes **dans les six langues**, parité Android / iOS verte, aucune chaîne en dur ; `settings_banner_*` ajoutées à `i18n-keys.md`.

### Comportement
- [ ] **SB11** Toucher ouvre **le paywall existant** (raison « Abonnement » ; **aucune phrase de contexte**) : même composant, **croix après 3 s**, retour ignoré avant (Android), glissement désactivé avant (iOS). Achat éteint : variante « arrive bientôt ». **Un seul affichage** en cas de double toucher.
- [ ] **SB12** **Fermeture sans achat** : retour à Réglages **à la même position de défilement**, bannière toujours visible, **aucun message**.
- [ ] **SB13** **Achat ou restauration réussi** : la bannière **disparaît sans relancer l'écran** (au retour, ou dès la confirmation si elle arrive après) ; la ligne « Abonnement » est à jour. Le focus du lecteur d'écran passe à l'élément précédent.
- [ ] **SB14** **Non fermable** : aucun bouton, aucun geste de fermeture ; **aucun fichier, aucune préférence, aucune donnée** ajoutés par le ticket (test : aucun accès au stockage local dans la règle de visibilité).
- [ ] **SB15** **Hors connexion après l'affichage** : la bannière reste ; la toucher ouvre le paywall, qui gère ses propres états ; **la bannière n'émet aucun message**.

### Cohabitation
- [ ] **SB16** **Paywall périodique** : l'affichage de la bannière **ne change pas** le compteur ; **ouvrir le paywall par la bannière** remet le compteur à **0** et marque la session « paywall déjà montré » (aucune apparition périodique dans cette session) ; **aucune modification** de `PeriodicPaywallRules`.
- [ ] **SB17** La bannière ne compte **pas** comme une ouverture (ni retour d'une fenêtre du système, ni rotation) : un test de bout en bout avec compteur à 9.
- [ ] **SB18** Le paywall périodique **ne s'ouvre jamais par-dessus Réglages** (compteur à 10, premier appui fait, 1,5 s de calme, Réglages ouvert : rien).
- [ ] **SB19** **PREM-FIN** : aucune bannière là où PREM-FIN affiche une carte de veille ; la ligne « Abonnement » et l'écran Abonnement sont **inchangés** ; aucune contradiction de texte (revue croisée avec `prem-fin.md` §7).

### Analytics et données
- [ ] **SB20** **Aucun nouvel événement** : l'affichage de la bannière n'émet rien ; l'ouverture du paywall émet `paywall_shown` / `paywall_dismissed` avec `trigger = subscription` (existant), **seulement avec le consentement**, aucun autre paramètre ; `docs/contracts/analytics-events.md` **inchangé**.
- [ ] **SB21** **Aucune lecture de plus quand l'achat est éteint** (compteur de lectures de la PR) ; achat allumé : **au plus une** de plus par ouverture de Réglages, jamais en boucle ; **aucune écriture Firestore**, permission, secret, règle ou fonction ajoutés.

### Accessibilité et mise en page
- [ ] **SB22** **Un seul élément**, rôle bouton, nom « titre, corps », action `settings_banner_action_a11y` ; **premier** dans l'ordre de lecture après le bouton Retour ; navigation clavier possible sans piège.
- [ ] **SB23** **Cible ≥ 48 dp / 44 pt** ; **plus grande taille de texte** dans les six langues : **rien de tronqué**, l'écran défile et atteint la bannière ; **contraste ≥ 4,5:1** (texte) et **≥ 3:1** (contour, chevron) ; la carte se lit sans la couleur ; aucun rouge ni orange.
- [ ] **SB24** **Barres système** : la bannière n'est jamais sous la barre de navigation Android (3 boutons, gestes) ni l'indicateur d'accueil iOS, en portrait et en paysage ; **mouvement réduit** : apparition instantanée.

### Non-régression et parité
- [ ] **SB25** Les **lignes existantes** sont inchangées et dans le **même ordre** ; « À propos et aide » reste la dernière **ligne** (et le dernier élément) ; **AP1 n'est pas reformulé** ; les tests existants sur « dernier » restent vrais.
- [ ] **SB26** **Parité Android / iOS** : mêmes conditions, mêmes textes, mêmes cas de tests ; écarts listés et justifiés dans la PR iOS. CHANGELOG et README de la plateforme à jour.

### Recette du PM (sur téléphone)
- [ ] **PR1** OPPO Find X5 Lite (build de test, achat éteint) : compte **gratuit** : « Miff+ arrive bientôt » **tout en haut** de Réglages, sur le dégradé du paywall (fond crème vers jaune-vert pâle, titre bleu vers jaune-vert) ; toucher : le paywall « arrive bientôt », croix après environ 3 s ; retour : même position.
- [ ] **PR2** Même parcours sur l'iPhone 11 Pro (TestFlight).
- [ ] **PR3** Compte **Miff+ accordé à la main** : **aucune** bannière. Compte **sans Miff** (Réglages restreints) : aucune.
- [ ] **PR4** Hors connexion, **deux cas distincts** (Android, comportement vérifié dans le code ; décision produit non prise : **pas de relecture supplémentaire au retour au premier plan**, la bannière apparaît à la prochaine lecture déjà prévue ailleurs) : **(a) démarrage à froid hors connexion** (mode avion avant de lancer l'app, formule jamais confirmée dans cette session) : **aucune bannière** tant qu'aucune relecture serveur n'a eu lieu ; connexion rétablie, elle apparaît après la prochaine relecture de la liste des Miffs (par exemple ouverture du Feed ou tirer pour rafraîchir), pas forcément tout de suite ; **(b) mode avion activé après un démarrage en ligne** : achat **éteint** (build distribué) : la bannière **reste affichée** (la formule confirmée plus tôt est gardée en mémoire, rien n'est relu) ; achat **allumé** : elle **se cache** si le mode avion était déjà actif à l'ouverture de Réglages (la lecture d'état échoue), et reste affichée si le mode avion est activé pendant que Réglages est ouvert.
- [ ] **PR5** Texte à la **plus grande taille** et en **allemand** : la carte grandit en haut, tout est lisible (texte secondaire inclus), la liste défile en dessous jusqu'à « À propos et aide », barres système respectées ; lire le titre : le bout jaune-vert est pâle (réserve connue).
- [ ] **PR6** TalkBack / VoiceOver : après le bouton Retour, la carte est annoncée comme un bouton, **en premier**, avant « Mes informations ».
- [ ] **PR7** Achat de test (faux magasin Debug) : après l'achat, la bannière **disparaît** au retour.
- [ ] **PR8** Relire chaque texte à voix haute : « est-ce que je dirais cela à un proche inquiet ? »

---

## 13. Découpage en PR et ordre

| PR | Contenu | Prérequis |
|---|---|---|
| **SET-BANNER-0** (docs) | Ce ticket | Défauts du §14 |
| **SET-BANNER-A** (Android) | Règle pure de visibilité + tests, composant bannière (deux variantes), branchement dans `SettingsScreen` (premier élément) et dans la route Réglages (état + ouverture du paywall « Abonnement »), textes **six langues**, adaptation des tests et commentaires de §10.4, captures dans la PR, écarts listés | Ticket validé ; **export PNG des maquettes reçu** (§11) ; indépendant de PREM-FIN et de SRV-8 |
| **SET-BANNER-I** (iOS) | Mêmes règles, mêmes textes, mêmes cas de tests ; branchement dans `SettingsListView` / `SettingsDestinationView` (`onOpenOffer`) ; build en CI + TestFlight | SET-BANNER-A (parité) |
| *(avec PREM-FIN-A / -I)* | Branchement du fait « veille en cours » (V5) par la PR de PREM-FIN | PREM-FIN livré |

Process par ticket (`CLAUDE.md`) : ticket validé → **maquettes** → dev Android puis iOS (une branche et une PR par plateforme, jamais de push sur `main`) → revue de code en contexte neuf + revue sécurité (lectures, absence de stockage, absence d'événement) → QA → recette du PM → **fusion sur « oui » explicite**. **Estimation** [Proposé, sans mesure] : petite par plateforme (une règle pure, un composant, un branchement, des textes).

---

### Écarts iOS assumés (PR iOS #341)

Écarts de la parité iOS (PR #341), tous assumés, **iOS seulement** :
1. **Dégradé de fond** : « à deux arrêts » (`bg/canvas` vers `bg/gradient-end`, sans palier) est **le jeton d'Android** (`GradientPaywallBackground`). L'offre iOS utilise `gradient/auth-background` (couleur de fond jusqu'à 17 %, puis vers `bg/gradient-end`) : la carte iOS suit **le jeton de l'offre de sa plateforme** (« le même que le paywall »), donc elle diffère très légèrement d'Android, comme les deux offres entre elles.
2. **Achat allumé ou éteint** : décidé par `PremiumServices.coordinator != nil` (le même fait que l'offre), et non par un drapeau de build comme `BuildConfig.PREMIUM_PURCHASE` côté Android.
3. **Changement de langue** : il refait les écrans empilés, donc l'état de la carte est recréé et, **achat allumé seulement**, relu une fois (un document `entitlements`) ; achat éteint : aucune lecture.
4. **Animation** : fondu de 200 ms et lignes qui glissent, **sans recadrage de hauteur** comme sur Android ; touchable seulement après 200 ms ; instantanée si « réduire les animations ».
5. **Anneau de focus** : celui du système (clavier externe, Contrôle de sélection), pas d'anneau de 2 pt dessiné.
6. **Pastille « + »** : elle **s'efface aux tailles de texte d'accessibilité** (**iOS seulement** ; Android la garde) pour que les mots longs ne soient pas coupés (constaté en allemand, plus grande taille).
7. **Focus VoiceOver à la disparition** après un achat : laissé au système, à vérifier sur iPhone.

## 14. Décisions par défaut (elles s'appliquent tant que le PM ne les conteste pas)

| # | Décision non tranchée | **Défaut retenu** | Justification |
|---|---|---|---|
| **D1** | Position [Décidé, PM, 2026-12-02 : en PREMIER ; avait été « en dernier » le 2026-12-01] | **Premier élément du contenu qui défile, au-dessus de la première ligne, 24 dp d'écart avant la liste ; non épinglé** | Demande du PM ; « À propos et aide » reste la dernière ligne ; l'arrivée de la carte déplace la liste (200 ms) ; un pied épinglé mangerait l'écran à grande police (§4.2) |
| **D1 bis** | Style [Décidé, PM, 2026-12-02] | **Même dégradé de fond que le paywall (jeton partagé) et titre au dégradé de marque** (`title/bold-24`), texte secondaire en couleur standard, ni contour ni ombre en plus | Demande du PM ; réserve de contraste sur le bout jaune-vert du titre listée dans la PR |
| **D2** | Qui la voit | **Compte sans Miff+, état confirmé par le serveur** (§5) | Demande du PM ; une estimation n'est pas un droit (`paywall-periodique.md` C5) |
| **D3** | Miff+ en essai / accordé à la main / pris sur l'autre store | **Jamais** | Le droit est actif (règle de lecture des règles Firestore) |
| **D4** | États `on_hold` et `revoked` | **Jamais** ; `expired` : **oui** | Même choix que `paywall-periodique.md` P4 ; la bannière lit l'état détaillé **seulement** quand l'achat est allumé et qu'aucune donnée déjà lue ne suffit (au plus une lecture, E4-E5) |
| **D5** | État inconnu (chargement, hors connexion sans confirmation) | **Masquée, sans repère de chargement ni espace réservé** | Évite un saut de mise en page et une offre « fausse » ; en première position elle déplace la liste : d'où l'ouverture animée de 200 ms (D1) et aucun repère de chargement |
| **D6** | Fermable | **Non** | Aucune donnée de plus, aucune règle de retour, aucune ligne de légal ; discrète en bas d'un écran ouvert exprès (P-1) |
| **D7** | Ce que dit la bannière | Titre + une phrase sur les trois bénéfices, **sans nombre** | Cohérent avec le paywall, résiste à un changement de la limite gratuite |
| **D8** | Prix et essai | **Aucun** dans la bannière ; seulement dans le paywall, lus du store | Aucune règle de store sur le prix proche du bouton à satisfaire ici ; pas d'état de chargement ; jamais inventé |
| **D9** | Veille PREM-FIN | **Bannière masquée** pendant la veille ; visible de nouveau après | Pas de cumul de messages ; PREM-FIN porte déjà « Reprendre Miff+ » (§6.5) |
| **D10** | Réglages restreints (aucune Miff) | **Pas de bannière** | Onboarding non terminé ; décision du 2026-11-07 (liste réduite) ; `onOpenSubscription` jamais donné dans cette liste |
| **D11** | Achat éteint | **Variante « Miff+ arrive bientôt »** | Demande du PM ; honnête ; même écran que le paywall périodique (P1 du 2026-11-25) ; risque assumé (P-3) |
| **D12** | Redondance avec la ligne « Abonnement » (achat allumé, compte gratuit) | **On garde les deux** | La ligne est l'écran de gestion (statut, restauration, gestion chez le store) ; la bannière est la présentation. Les retirer l'une pour l'autre rouvrirait ABO-1 |
| **D13** | Analytics | **Aucun nouvel événement ; ouverture par la raison « Abonnement » existante** | Liste blanche inchangée (§10.1) ; moins de collecte |
| **D14** | Cadence du paywall périodique | **Inchangée** ; ouvrir le paywall par la bannière remet le compteur à zéro | Branchement existant ; la personne qui vient de voir l'offre ne la revoit pas par surprise (§6.4) |
| **D15** | Texte d'action sur la carte | **Pas de bouton écrit** ; carte entière touchable avec chevron | Cohérent avec les lignes de Réglages ; évite un faux appel à l'achat |
| **D16** | Interrupteur de coupure | Valeur unique `MiffPlusBannerDefaults.ENABLED`, **aucun réglage distant** | Même principe que le paywall périodique (RS1) |
| **D17** | Mesure de la conversion de la bannière | **Aucune** (on ne la distingue pas de la ligne Abonnement) | D13 ; à rouvrir si le PM la souhaite (Q4) |

---

## 15. Risques

| # | Risque | Effet | Parade |
|---|---|---|---|
| **R1** | **Variante « arrive bientôt » en diffusion** : annonce d'un service non disponible dans un écran de réglages ; Google et Apple peuvent y voir un contenu « à venir » ou une promotion sans contrepartie [**Non vérifié** : aucune règle précise lue ; `alignement-decisions-2026-11-11.md` A9 : « l'écran « Miff+ arrive bientôt » reste à décider »] | Rejet à la revue ou critique | **Risque assumé par le PM** (demande du 2026-12-01, même logique que `paywall-periodique.md` RS5) ; valeur unique `ENABLED` pour éteindre (D16) ; `release-manager` relit les pages des stores avant soumission et l'inscrit dans `decisions-stores-avant-soumission.md` ; **la bannière est passive** (aucune interruption, aucune croix différée sur la bannière elle-même) : risque nettement plus faible que celui du paywall périodique |
| **R2** | **Croix différée de 3 s derrière un toucher sur une variante qui ne vend rien** : la personne qui a touché « Miff+ arrive bientôt » attend 3 s pour fermer | Friction, avis négatif | Règle du paywall (« chaque affichage », Q-PAY2 bis de `paywall-v2.md`) ; la personne a touché **exprès** ; peut être exclue pour la variante « arrive bientôt » sans toucher au reste (point à signaler à la recette) |
| **R3** | **Cumul de messages** : bannière + carte de veille ou de préavis PREM-FIN + paywall périodique | Pression, inquiétude | D9 (masquée pendant la veille), D14, E8 ; revue croisée avec `prem-fin.md` |
| **R4** | **Ton** : une bannière de vente dans l'écran des réglages d'une app de réassurance | Perte de confiance | Ton calme (§7), pas de prix, pas de couleur d'alerte, non fermable mais **discrète (texte court, aucun bouton, aucune couleur d'alerte)** ; relecture à voix haute à la recette (PR8) |
| **R5** | **Toucher accidentel** pendant l'apparition (fondu) ou sur un petit écran | Paywall ouvert sans le vouloir (croix après 3 s) | Carte touchable **seulement une fois entièrement affichée** (§8 cas 11) ; ouverture animée qui déplace la liste sans saut brusque ; la personne peut revenir (croix après 3 s) |
| **R6** | **Interprétation de « première position »** : si le PM voulait la carte épinglée en haut (qui ne défile pas) | Écran mangé à grande police | D1 : elle défile avec la liste ; un pied ou une tête épinglés existe dans `SettingsScaffold` mais bascule dans le défilement à 1,8 de taille de police ; à ne faire que sur demande expresse |
| **R7** | **Données du droit en retard** (formule en cache) | Bannière montrée à un abonné, ou cachée à un gratuit | V3 (jamais d'après le cache) ; le paywall répond « Tu as Miff+ » si besoin |
| **R8** | **Écran Android sans Google Play** ou achat éteint côté store | Paywall « offres indisponibles » | Géré par le paywall existant ; la bannière ne dépend pas du store |
| **R9** | **Textes traduits sans natif** (six langues) | Faute dans une langue | Risque général assumé (`traduction-es-it-pt-de.md` §11) ; textes courts, sans jeu de mots |
| **R10** | **Conflit de merge** avec PREM-FIN et les PR de Réglages en cours | Retard | Fichiers touchés listés en §13 ; la bannière n'est **pas** dans le fichier de PREM-FIN ; rebaser si besoin |

*Aucun texte de ce ticket n'a été relu par un juriste ; les risques liés aux règles des stores et au droit de la consommation sont des risques assumés par le PM (décision du 2026-10-23).*

---

## 16. Dépendances

| Avec | Nature |
|---|---|
| **PREM-FIN** (`prem-fin.md`, en développement) | **Contre-indication V5** : la bannière est masquée pendant la veille ; PREM-FIN fournit le fait « veille en cours ». **Aucun conflit** avec la section « Abonnement » (c'est l'écran Abonnement, pas la liste des Réglages). **Écart à corriger dans PREM-FIN** : §4.1 place une carte « dans « Mes Miffs » (Réglages) » alors que cette section n'existe pas dans Réglages (§4.2). États `on_hold`, `revoked`, `expired` : mêmes définitions |
| **SRV-8A / SRV-8I** (`premium-achat-reel.md`, livrés, achat éteint en diffusion) | **Variante** de la bannière selon `PREMIUM_PURCHASE` ; **ligne et écran Abonnement** inchangés ; **I4** (iOS : aucune lecture de plus quand l'achat est éteint) respecté ; la bannière devient la première trace d'abonnement pour un compte gratuit en diffusion |
| **Paywall périodique** (`paywall-periodique.md`) | Aucune modification de ses règles ; **la bannière passe par la même entrée** et remet le compteur à zéro (§6.4) ; Réglages, écran empilé, n'est jamais recouvert par l'apparition périodique |
| **Paywall v2** (`paywall-v2.md`) | Le paywall est **réutilisé tel quel** (variante « arrive bientôt » comprise, aucune phrase de contexte) ; à vérifier : raison « Abonnement » + achat éteint (E6) |
| **ABO-1 / Réglages** (`feed-profil-reglages.md`, `reglages-a-propos.md`) | Décisions A4 / B5 / AP1 **remplacées ou reformulées** (§10.4) |
| **I18N-4L** (`traduction-es-it-pt-de.md`) | Les cinq clés arrivent dans les six langues dans la PR |
| **Analytics** | Aucun changement de contrat |
| **`release-manager` / `aso-marketing`** | Relecture des règles des stores pour la variante « arrive bientôt » ; captures de Réglages |
| **Actions du PM** | Maquettes (§11) ; réponses aux questions du §17 ; vague légale unique (§10.3) |

---

## 17. Questions ouvertes pour le PM (aucune ne bloque : la recommandation s'applique si tu ne dis rien)

**Q1. Faut-il pouvoir fermer la bannière ?** *Recommandation : non* (D6). *Alternative* : un « x » ou « Plus tard » qui la masque **sur ce téléphone** (jamais côté serveur) : elle revient après une durée à fixer (par exemple jamais, ou 30 jours) ; coût : un indicateur local, une ligne de politique de confidentialité à ajouter à la vague légale (§10.3), une règle de retour à décider, un texte de plus dans les six langues.

**Q2. Veux-tu un prix ou l'essai dans la bannière ?** *Recommandation : non* (D8). *Alternative* : une ligne « Essai gratuit de 7 jours » **seulement si** la personne y a droit selon le store, ou « À partir de {prix} » **lu du store** (jamais écrit en dur) ; contrainte : états de chargement et hors connexion, et règle des stores sur le prix facturé le plus visible (`premium-achat-reel.md` §4.3, qui a déjà fait l'objet de ta décision du 2026-11-25 sur l'écran d'offre).

**Q3. Confirmes-tu que la variante « Miff+ arrive bientôt » est montrée dans les builds distribués tant que l'achat n'est pas ouvert ?** *Recommandation : oui, comme demandé* (D11), **risque assumé** et ligne à ajouter à la vague légale (§10.3). *Alternative* : masquer la bannière tant que l'achat est éteint (aucun risque de store sur ce point, mais aucune trace de Miff+ pour un compte gratuit en diffusion).

**Q4. Veux-tu mesurer les ouvertures venues de la bannière ?** *Recommandation : non* (D13, D17). *Alternative* : une valeur `settings_banner` de plus pour `trigger` (une ligne au contrat, un test, une PR de plus ; toujours avec consentement, sans position).

**Q5. Le cas des paiements suspendus ou remboursés** : la bannière est masquée (V4, D4). *Recommandation : confirmer* ; *alternative* : la montrer comme pour un compte gratuit (risque de double achat et de maladresse).

**Q6. Réglages restreints (aucune Miff)** : aucune bannière (D10). *Recommandation : confirmer* ; *alternative* : la montrer aussi (la personne n'a pas encore fini l'onboarding).

**Q7. Maquettes** : peux-tu demander à l'agent design les écrans du §11 (M1 à M7) et déposer les PNG dans `design/exports/reglages-banniere/` ? Sans maquettes, le dev **propose** et justifie chaque écart dans la PR.

*Ce document ne modifie ni le code, ni les règles, ni Notion, ni les textes légaux publiés, et ne prétend à aucune relecture juridique (décision du PM du 2026-10-23).*
