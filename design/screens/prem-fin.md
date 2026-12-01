# PREM-FIN : fin d'abonnement Miff+ (préavis, veille de 30 jours, choix de ce qu'on garde)

> **OBSOLÈTE (2026-12-01)** : remplacée par `prem-fin-v2.md` (ticket `docs/tickets/prem-fin-v2.md` : bannière fermable, écran « Ce qui sera supprimé », sans veille ni choix). Archivée telle quelle, à ne pas implémenter. Seuls restent réutilisés : `PremFinCard Tone=Standby` (`53:17`) et `ChoiceRow` (`53:44`).

**Ticket** : `docs/tickets/prem-fin.md` (§1, §4, §5, §7, §8, §12). **Date** : 2026-12-01. **Auteur** : agent `design-system`, à partir d'AUCUNE maquette du PM (conception confiée).
**Figma** : fichier de travail « Miff - Claude » (`RbX84qKbxppvAy5iypLYP2`), page « Composants », cadres de 320 de large. Identifiants de tous les nœuds : `design/figma-design-system-state.json`, bloc `premFin`. Captures : `design/exports/prem-fin/` (voir son `README.md` pour les limites).

## 0. État de livraison (à lire en premier)

| # | Écran | Dessiné dans Figma | PNG | Remarque |
|---|---|---|---|---|
| 1 | Carte de préavis | oui (01a, 01b, 01c, 01d) | oui | FR et EN |
| 2 | Feuille de premier affichage de la veille | oui (02a, 02b, 02c) | oui | capture antérieure à une petite retouche |
| 3 | Carte « veille » du Feed et de « Mes Miffs » (créateur) | oui (03a à 03f) | oui | FR et EN, + Miff rejointe en excédent, + paiement pas encore passé |
| 4 | « Ce que tu gardes », 3 pas | oui (04a à 04g) | oui | FR et EN, + pas 3 hors connexion |
| 5 | Bandeau membres + étiquettes | oui (05a à 05f) | **non** | créé, jamais vu à l'écran (quota Figma épuisé) : contrôle visuel à faire |
| 6 | « La veille est terminée » | **non** | non | spécification complète ci-dessous (§7) |
| 7 | Section de l'écran Abonnement | **non** | non | spécification complète ci-dessous (§8) |

Cause : le quota d'appels du MCP Figma (plan Starter) s'est arrêté après environ 20 appels réussis. Le plan Starter refuse aussi la création d'une page (3 pages maximum) : tout est donc sur la page « Composants », sous les composants existants.

## 1. Composants : réutilisés et créés

**Réutilisés tels quels** : `Header` (`51:5`), `Button` Primary (`6:4`) et Secondary (`6:7`), `Notice` Tone=Offline (`51:62`, pas 3 hors connexion), `Tabbar` (`12:11`, actif aplati existant).

**Créés** (page « Composants », section « PREM-FIN — composants »). Raison : le fichier Figma ne contenait ni carte fermable, ni bandeau neutre, ni ligne de choix. Côté apps, les développeurs vérifient s'il existe déjà un équivalent (cartes du Feed, lignes de Réglages) et le réutilisent plutôt que de dupliquer.

| Composant | Id | Variantes | Contenu |
|---|---|---|---|
| `PremFinCard` | `53:32` | `Tone=Info` (`53:5`) : préavis, sans croix, lien « Plus tard » qui ferme ; `Tone=Standby` (`53:17`) : veille, croix de fermeture 44 x 44, deux liens | Carte 288 de large, fond `bg/surface`, contour `border/default`, arrondi `radius/md`, ombre `shadow/subtle`, liseré gauche de 5 (bleu `action/primary` pour Info, gris chaud `#c9c4bd` pour Standby), padding 16. Titre `body/bold-14`, ligne `Detail` (`body/regular-14`, masquée en Info), texte `body/regular-14` en `text/description`, bouton Primary pleine largeur |
| `BannerStandby` | `53:33` | une seule | Bandeau 288, fond `#c9c4bd` à 30 %, contour `#c9c4bd`, arrondi `radius/md`, titre `body/bold-14`, texte et ligne d'aide `body/regular-14`, bouton Secondary « Prévenir mes proches » |
| `Tag` | `53:43` | `Kind=Member` « En veille » (`53:39`), `Kind=Creator` « En veille · Miff+ nécessaire » (`53:41`) | Pastille fond `#c9c4bd` à 45 %, texte `body/regular-14` noir, arrondi `radius/sm`, marges 8 / 4 |
| `ChoiceRow` | `53:82` | `Kind=Radio / Check` x `State=Off / On / Disabled` | Ligne 288, hauteur mini 56, arrondi `radius/md`. Contrôle 24 (rond ou carré), nom `body/bold-14`, méta `body/caption`, note facultative `body/caption`. On : fond `action/primary-tint-5` et contour 2 `border/action`. Disabled : fond `bg/canvas`, contrôle plein gris, la raison est écrite dans la note |

**Choix de couleur** : le gris chaud `#c9c4bd` est déjà le jeton `status/neutral` du Feed (design-system.md §7.1). La veille n'utilise **jamais** le vert, l'orange ou le rouge de statut : la veille n'est ni une bonne ni une mauvaise nouvelle, c'est un état neutre.
**Écart connu** : le `Button` existant fait 38 de haut dans Figma ; les apps imposent 48 minimum de zone tactile (design-system.md §7.4) : les développeurs gardent le 48.

## 2. Écran 1 : carte de préavis

**Intention** : informer calmement, une fois, sans rien demander dans l'immédiat. Aucun rouge, aucune pastille, aucun compte à rebours : une date.
**Placement** : en haut du Feed, entre l'en-tête et la bulle (01a à 01c) ; en haut de « Mes Miffs » dans Réglages, au-dessus de la liste (01d) ; puis, avec SRV-8A, dans l'écran Abonnement (§8). **Composant** : `PremFinCard Tone=Info`. Fermée par « Plus tard », elle revient une fois par semaine au plus (ticket §4.1).
**États dessinés** :
- **01a sans choix** : titre, texte, bouton « Choisir ce que je garde », lien « Plus tard ».
- **01b choix déjà fait** (état `planned`) : on ajoute une ligne « C'est noté : tu gardes « Famille Martin ». » et le bouton devient « Modifier mon choix » **[textes proposés, absents du ticket]**.
- **01c** : version EN de 01a. **01d** : même carte dans « Mes Miffs ».

| | FR | EN |
|---|---|---|
| Titre (`prem_fin_notice_title`) | Après le 15 décembre 2026, ta formule gratuite garde 1 Miff et 3 lieux | After December 15, 2026, your free plan keeps 1 Miff and 3 places |
| Texte (`prem_fin_notice_body`) | Rien n'est supprimé tout de suite : ce qui dépasse reste en veille au moins 30 jours, et tout revient si tu reprends Miff+ avant la fin de la veille. Tu peux aussi choisir dès maintenant ce que tu gardes. | Nothing is deleted right away: anything beyond that stays on standby for at least 30 days, and it all comes back if you resume Miff+ before the standby ends. You can also choose now what you keep. |
| Bouton (`prem_fin_notice_choose`) | Choisir ce que je garde | Choose what I keep |
| Lien (`prem_fin_notice_later`) | Plus tard | Later |
| **[proposé]** ligne 01b | C'est noté : tu gardes « {nom} ». | Noted: you keep "{name}". |
| **[proposé]** bouton 01b | Modifier mon choix | Change my choice |

**Accessibilité** : texte noir sur blanc (21:1), corps `text/description` (noir 70 %) sur blanc : environ 8,5:1 ; liens et bouton bleu `#043cd1` sur blanc : 8,2:1 ; texte blanc sur le bouton : 8,2:1. Le liseré bleu est décoratif (le sens est dans le texte). Texte système agrandi : la carte grandit en hauteur, jamais de coupure ; les deux boutons restent empilés. Lecteur d'écran : la carte est un groupe annoncé « Carte, {titre} », ordre de lecture titre, texte, bouton, lien ; annonce polie (pas assertive) à l'apparition. Cibles tactiles 48.

## 3. Écran 2 : feuille de premier affichage de la veille

**Intention** : à la première ouverture après le début de la veille, dire l'essentiel en une feuille légère : ce qui reste actif, rien n'est supprimé avant la date, comment tout rétablir. **Une action principale, une secondaire.** Après fermeture explicite, le même contenu reste dans la carte « veille » (§4).
**Composants** : feuille de bas d'écran (arrondi 20 en haut, poignée 40 x 4, ombre `shadow/default`, voile noir 45 % sur le Feed), `Button` Primary, lien.
**États** : 02a FR ; 02b FR paiement pas encore passé (suspension : pas de ligne « lieux », pas de date) ; 02c EN.

| | FR | EN |
|---|---|---|
| Titre (`prem_fin_dormant_title`) | Ta formule gratuite garde « {nom} » | Your free plan keeps "{name}" |
| Lieux (`prem_fin_dormant_places`, pluriel) | 3 lieux de confiance restent actifs **[pluriel déduit du singulier du ticket]** | 3 trusted places stay active |
| Texte (`prem_fin_dormant_body`) | Le reste est en veille : il n'envoie plus de mises à jour pour l'instant. Rien n'est supprimé avant le 14 janvier 2027 au moins, et tout revient si tu reprends Miff+ avant la fin de la veille. | The rest is on standby: it isn't sending updates for now. Nothing is deleted before January 14, 2027 at the earliest, and it all comes back if you resume Miff+ before the standby ends. |
| Texte suspension (`prem_fin_dormant_body_hold`) | Ton paiement n'est pas encore passé. Ce qui est en veille reprendra dès qu'il sera réglé, et rien n'est supprimé pour l'instant. | Your payment hasn't gone through yet. What's on standby will resume as soon as it's settled, and nothing is being deleted for now. |
| Bouton (`prem_fin_dormant_choose`) | Choisir ce que je garde | Choose what I keep |
| Lien (clé de « Plus tard ») | Plus tard | Later |

**Comportement** : `marquerVeilleVue` n'est appelé que sur fermeture explicite (bouton « Plus tard », croix système, geste de glisser vers le bas) ou à l'ouverture suivante, pas à l'affichage (ticket §4.2). Si le texte est long avec une grande taille de police, la feuille devient défilante, le bouton reste visible en bas.
**Accessibilité** : la feuille prend le focus du lecteur d'écran, le titre est lu en premier ; fermeture possible au geste et par « Plus tard » (jamais une seule voie) ; contrastes comme l'écran 1 ; le voile n'est pas une information.

## 4. Écran 3 : carte « veille » (créateur), Feed et « Mes Miffs »

**Intention** : rappeler ce qui reste actif et offrir les trois gestes possibles, sans pression. **Composant** : `PremFinCard Tone=Standby` (fermable par la croix, revient en bas de la file selon la règle du ticket).
**Hiérarchie des actions** : une action principale (« Choisir ce que je garde », bouton bleu) et deux liens (« Prévenir mes proches », « Reprendre Miff+ »). Avant l'achat réel, le dernier devient « Découvrir Miff+ » (ouvre le paywall sans achat), comme dans l'écran Abonnement existant.
**États dessinés** : 03a FR et 03b EN (veille normale, 3 lieux conservés) ; 03c FR **Miff rejointe en excédent** (pas de ligne « lieux », le texte explique ce qui arrive à la Miff rejointe) ; 03d FR **paiement pas encore passé** ; 03e et 03f : même carte au-dessus de la liste de « Mes Miffs », où les Miffs en veille portent l'étiquette « En veille » (`Tag Kind=Member`).

| | FR | EN |
|---|---|---|
| Titre | Ta formule gratuite garde « {nom} » | Your free plan keeps "{name}" |
| Ligne lieux | 3 lieux de confiance restent actifs | 3 trusted places stay active |
| Texte, texte suspension, bouton | voir §3 | voir §3 |
| Lien 1 (`prem_fin_share_button`) | Prévenir mes proches | Let my loved ones know |
| Lien 2 (`prem_fin_dormant_resume`) | Reprendre Miff+ (avant l'achat réel : Découvrir Miff+) | Resume Miff+ (Discover Miff+) |
| 03c, ligne (`prem_fin_joined_note`) | Tu fais partie de plusieurs Miffs. La formule gratuite en garde une : choisis laquelle. | You're part of several Miffs. The free plan keeps one: choose which. |
| 03c, texte (`prem_fin_choice_miff_other_joined`) | Tu ne feras plus partie de cette Miff à partir du 14 janvier 2027, sauf si tu reprends Miff+. | You'll no longer be part of this Miff from January 14, 2027 on, unless you resume Miff+. |
| Étiquette de Miff (`prem_fin_tag_member`) | En veille | On standby |

**Retour d'abonnement** (`prem_fin_back`, `prem_fin_back_partial`, §7.2 du ticket) : pas dessiné, c'est un message court affiché avec le composant `Toast` existant (`51:71`) ou `Notice Info` ; la carte disparaît sans autre geste.
**Accessibilité** : la croix a un nom « Fermer » et une zone de 48 ; texte `Detail` en noir ; aucun état porté par la couleur seule (le gris du liseré est décoratif, « En veille » est écrit). Le Feed lui-même ne change pas : la bulle reste verte si la Miff conservée va bien.

## 5. Écran 5 : bandeau membres et étiquettes

> **Les cadres 05a à 05f n'ont jamais été contrôlés visuellement** (quota Figma épuisé juste après leur création). Cet écran est décrit avant l'écran 4 pour garder ensemble les cartes et bandeaux.

**Intention (D8)** : informer les membres sans jamais parler d'abonnement, d'argent ni du créateur. Le texte est le même pour tous les membres.
**Composants** : `BannerStandby`, `Tag Kind=Member`, `Tag Kind=Creator`, lignes de proche et de lieu de l'écran de la Miff (`miff-ecran-miff.md`, G).
**États dessinés** :
- **05a / 05b** : écran de la Miff côté membre, Miff **entièrement** en veille : bandeau en haut, liste des proches, interrupteur « Partager mon statut » **toujours là**, lieux marqués « En veille », lien « Quitter la Miff ». (Quitter, arrêter son partage et l'alerte « Je suis en danger » restent possibles.)
- **05c** : **Feed du membre** : bandeau sous l'en-tête ; bulle **neutre** (gris chaud) qui ne compte personne dans « qui a donné des nouvelles » ; cartes de proches **neutres** avec « Mises à jour en pause » et la date de dernière mise à jour. L'ancienneté ne colore plus rien (ticket §4.4). Le texte de la bulle reprend « Mises à jour en pause » **[proposé : le ticket ne donne pas de phrase pour la bulle]**.
- **05d** : Miff **conservée** dont un seul lieu dort : pas de bandeau, ce lieu porte « En veille » et sa note.
- **05e / 05f** : vue du **créateur** d'une Miff en veille : lieux grisés (fond `bg/canvas`) avec `Tag Creator` « En veille · Miff+ nécessaire », menus « ⋯ » désactivés (50 %), « Supprimer la Miff » disponible.

| | FR | EN |
|---|---|---|
| Titre (`prem_fin_member_title`) | Cette Miff est en veille | This Miff is on standby |
| Texte (`prem_fin_member_body`) | Ses mises à jour automatiques sont suspendues. Elle pourrait se terminer à partir du 14 janvier 2027, sauf si elle est rétablie. | Its automatic updates are paused. It may end from January 14, 2027 on, unless it is restored. |
| Texte sans date (`prem_fin_member_body_nodate`, aussi si la date est passée) | Ses mises à jour automatiques sont suspendues pour le moment. | Its automatic updates are paused for now. |
| Ligne d'aide (`prem_fin_member_hint`) | Tu peux prévenir tes proches. | You can let your loved ones know. |
| Bouton (`prem_fin_share_button`) | Prévenir mes proches | Let my loved ones know |
| Note d'un lieu (`prem_fin_member_place_note`) | Ce lieu est en veille : il n'envoie plus de mises à jour pour le moment. | This place is on standby: it isn't sending updates for now. |
| Statut en pause (`prem_fin_member_statuses_paused`) | Mises à jour en pause | Updates paused |
| Étiquettes (`prem_fin_tag_member` / `prem_fin_tag_creator`) | En veille / En veille · Miff+ nécessaire | On standby / On standby · Miff+ needed |

**Message du bouton « Prévenir mes proches »** (feuille de partage native, jamais dessinée : c'est celle du système) : textes `prem_fin_share_creator`, `_creator_nodate`, `_member`, `_member_nodate`, `_joined` du ticket §7.5 ; ni code, ni identifiant, ni mot d'argent ; l'app n'envoie rien.
**Confiance sur la localisation (important)** : un membre peut se demander « ma position est-elle encore lue ? ». Les mises à jour **automatiques** sont suspendues pour la Miff en veille, et la dernière position reste affichée avec sa date. L'interrupteur « Partager mon statut » reste visible en 05a pour que chacun garde la main. **Point à valider (§9, P5)** : ajouter une phrase explicite sur ce que voient les proches.
**Accessibilité** : bandeau = région annoncée une fois à l'ouverture de l'écran, pas à chaque retour ; titre en premier. Noir sur `#c9c4bd` à 30 % : plus de 14:1 ; texte `text/description` sur `#c9c4bd` à 45 % : environ 6:1. Le gris du bandeau et des cartes est décoratif : le mot « en veille » / « en pause » est toujours écrit. Le texte des étiquettes reste lisible à 200 % (la pastille passe à la ligne).

## 6. Écran 4 : « Ce que tu gardes » (3 pas)

**Intention** : un choix simple, des valeurs par défaut intelligentes (les plus anciens éléments), un seul geste pour confirmer le défaut, rien n'est supprimé par ce geste.
**Composants** : `Header` (flèche retour, titre), `ChoiceRow` (Radio pour les Miffs, Check pour les lieux), `Button`, `Notice Offline`, barre de progression (3 segments de 4 de haut et mention « Étape n sur 3 » : **l'avancement est écrit, pas seulement coloré**).
**Pas 1 : quelle Miff ?** (04a, 04e) : liste de toutes les Miffs, choix unique, la Miff par défaut est déjà cochée. Chaque Miff non choisie montre dessous ce qui lui arrive : créée = « En veille, puis supprimée pour tous à partir du {date}… » ; rejointe = « Tu ne feras plus partie de cette Miff à partir du {date}… ». Bouton « Continuer ». Si la Miff choisie est **rejointe**, le pas 2 est sauté.
**Pas 2 : quels lieux ?** (04b, 04f) : seulement si la Miff choisie est créée par la personne et compte plus de 3 lieux, ou au moins une zone de danger. Cases à cocher, **3 au plus**, compteur « 3 sur 3 » écrit. Une zone de danger est listée, **non cochable**, ligne grisée avec la mention écrite « Zone de danger : fait partie de Miff+ ». Au maximum atteint, toucher un lieu non coché ne fait rien de silencieux : message court sous la liste (**[proposé]** « Tu peux garder 3 lieux de confiance : décoche-en un pour en choisir un autre. » / "You can keep 3 trusted places: untick one to choose another.").
**Pas 3 : récapitulatif** (04c, 04g, 04d) : trois phrases séparées (Miff gardée, lieux gardés, ce qui arrive au reste) et « Confirmer ». Hors connexion (04d) : `Notice Offline` avec le texte du ticket, « Confirmer » désactivé (30 %), aucun choix mis en file d'attente. Succès : retour à l'écran d'origine avec le message « C'est noté. Ce que tu as choisi reste actif. » (Toast, §7.3 du ticket). Erreur : `prem_fin_error` dans une `Notice Error` (fond blanc, contour, jamais de texte rouge sur teinte rouge).

| Clé | FR | EN |
|---|---|---|
| `prem_fin_choice_title` | Ce que tu gardes | What you keep |
| `prem_fin_choice_intro` | La formule gratuite comprend 1 Miff et 3 lieux de confiance. Choisis ce qui reste actif : le reste est mis en veille, sans rien supprimer pour l'instant. | The free plan includes 1 Miff and 3 trusted places. Choose what stays active: the rest goes on standby, with nothing deleted for now. |
| `prem_fin_choice_miff_title` | Quelle Miff veux-tu garder ? | Which Miff do you want to keep? |
| `prem_fin_choice_miff_created` / `_joined` | Créée par toi / Rejointe | Created by you / Joined |
| `prem_fin_choice_miff_other_created` | En veille, puis supprimée pour tous à partir du 14 janvier 2027, sauf si tu reprends Miff+. | On standby, then deleted for everyone from January 14, 2027 on, unless you resume Miff+. |
| `prem_fin_choice_miff_other_joined` | Tu ne feras plus partie de cette Miff à partir du 14 janvier 2027, sauf si tu reprends Miff+. | You'll no longer be part of this Miff from January 14, 2027 on, unless you resume Miff+. |
| `prem_fin_choice_places_title` | Quels lieux gardes-tu dans « Famille Martin » ? | Which places do you keep in "The Martins"? |
| `prem_fin_choice_places_count` | 3 sur 3 | 3 of 3 |
| `prem_fin_choice_danger_locked` | Zone de danger : fait partie de Miff+ | Danger zone: part of Miff+ |
| `prem_fin_choice_recap_miff` | Tu gardes « Famille Martin ». | You keep "The Martins". |
| `prem_fin_choice_recap_places` | 3 lieux de confiance restent actifs. | 3 trusted places stay active. |
| `prem_fin_choice_recap_rest` | Le reste reste en veille jusqu'au 14 janvier 2027 au moins. En reprenant Miff+ avant la fin de la veille, tout revient. | The rest stays on standby until January 14, 2027 at the earliest. If you resume Miff+ before the standby ends, it all comes back. |
| `prem_fin_choice_confirm` | Confirmer | Confirm |
| `prem_fin_choice_offline` | Pas de connexion pour le moment. Tu pourras confirmer dès que le réseau est revenu. | No connection for now. You can confirm as soon as you're back online. |
| **[proposé]** « Étape n sur 3 » | Étape 1 sur 3 | Step 1 of 3 |
| **[proposé]** pas 1 et 2 | Continuer (clé existante `paywall_continue`) | Continue |

Le nom des lieux, des Miffs et la zone de danger « Pont de la gare » sont des exemples de maquette.
**Accessibilité** : le pas 1 est un groupe de boutons radio (« Quelle Miff veux-tu garder ? », option cochée annoncée « sélectionné, 1 sur 3 ») ; le pas 2 un groupe de cases (« 3 sur 3 » annoncé quand il change) ; la ligne grisée annonce « indisponible » suivi de sa raison. Contour des cases noir 50 % sur blanc : 3,9:1 (seuil de 3:1 pour un élément d'interface). Cible 56 de haut par ligne. Titre de page annoncé à chaque pas, focus sur le titre. Retour système = pas précédent (pas de perte du choix).

## 7. Écran 6 : « La veille est terminée » (NON DESSINÉ, spécification)

**Intention** : un récapitulatif unique, calme, factuel, affiché à la première ouverture après la suppression effective. Pas de vente, pas de bouton « Reprendre Miff+ » ici (Miff+ reste accessible par Réglages > Abonnement).
**Mise en page (320 x 660, fond `bg/canvas`)** : zone centrale avec une bulle neutre (même forme organique que la bulle du Feed, teinte `status/neutral` à 45 %, aucun pictogramme) contenant le titre en `display/headline` ; sous la bulle, le texte `body/regular` en `text/description` ; en bas, un seul bouton Primary pleine largeur « Compris » **[proposé]**.
**Variantes** : A, Miff créée gardée (`prem_fin_done_body`) ; B, une ou plusieurs Miffs rejointes quittées : une ligne `prem_fin_done_left` par Miff, empilées sous le texte A ; C, cas mixte (A puis les lignes B).

| Clé | FR | EN |
|---|---|---|
| `prem_fin_done_title` | La veille est terminée | The standby period is over |
| `prem_fin_done_body` | Ta formule gratuite garde « {nom} ». Ce qui était en veille a été supprimé et ne peut pas revenir. | Your free plan keeps "{name}". What was on standby has been deleted and can't be brought back. |
| `prem_fin_done_left` | Tu ne fais plus partie de « {nom} » : ta formule gratuite garde une seule Miff. | You're no longer part of "{name}": the free plan keeps a single Miff. |
| **[proposé]** bouton | Compris | Got it |

**Comportement** : `marquerVeilleVue` à la fermeture ; ne revient plus. Pas de fermeture par glissement involontaire : un seul bouton. **Accessibilité** : titre lu en premier, texte ensuite, bouton ; contrastes comme ailleurs ; texte agrandi : l'écran défile, le bouton reste en bas.

## 8. Écran 7 : section de l'écran Abonnement (NON DESSINÉ, spécification)

**Contexte** : l'écran Abonnement (ABO-1 Android, ABO-2 iOS) existe déjà avec Header « Abonnement », nom du plan « Miff+ » et une phrase d'état par situation (clés `settings_subscription_*`). PREM-FIN ajoute **sous cette phrase d'état une section**, avec les mêmes textes et composants que les cartes, **sans croix ni « Plus tard »** (une section d'écran ne se ferme pas).
**États** : A, annulé et dans les 30 derniers jours (phrase existante « Tu as résilié Miff+ : il reste actif jusqu'au {date}, sans renouvellement. » puis contenu de la carte de préavis, bouton « Choisir ce que je garde » ) ; B, veille (phrase existante « Ton abonnement Miff+ est terminé. Tu peux le reprendre quand tu veux. » puis contenu de la carte veille : titre, lieux, texte, bouton, « Prévenir mes proches », « Reprendre Miff+ ») ; C, paiement pas encore passé (la phrase existante `settings_subscription_on_hold` suivie du seul bouton « Choisir ce que je garde » : **ne pas afficher en plus `prem_fin_dormant_body_hold`**, ce serait dire deux fois la même chose, voir §9 P6) ; D, veille terminée ou aucun excédent : la section n'existe pas.
**Mise en page** : même largeur 288, marges 16, espacement 16 entre la phrase d'état et la section ; titre de section **[proposé]** « Ce que garde ta formule gratuite » / "What your free plan keeps" (facultatif, la carte porte déjà son titre).
**Accessibilité** : la section est un groupe avec un titre ; ordre : phrase d'état, section, actions de gestion du store.

## 9. Points d'attention et propositions (à faire valider par le PM)

Les textes des maquettes sont ceux du ticket. Ce qui suit est **proposé à part** et n'a pas été appliqué.

- **P1. Charge mentale : 3 appuis pour confirmer le défaut.** « Choisir ce que je garde » mène au pas 1, puis « Continuer », « Continuer », « Confirmer » : trois appuis alors que le défaut est déjà le bon pour la plupart des gens. Proposition : ouvrir **directement le récapitulatif (pas 3)** avec le défaut pré-rempli, avec deux liens « Changer de Miff » et « Changer les lieux » qui ouvrent les pas 1 et 2. Défaut en 1 appui, 3 pas seulement pour qui veut changer. Les maquettes suivent le ticket (3 pas).
- **P2. Vocabulaire du titre du préavis.** Le ticket fixe « lieu de confiance partout (jamais « lieu » seul dans une phrase de limite) » mais son titre `prem_fin_notice_title` dit « 1 Miff et 3 lieux » (EN « 3 places »). Proposition : « …garde 1 Miff et 3 lieux de confiance » (« 3 trusted places »), plus long mais cohérent ; le titre passe sur 3 lignes à 320.
- **P3. « supprimée pour tous »** (`prem_fin_choice_miff_other_created`) peut inquiéter un créateur qui pense à ses proches. Proposition plus douce, même sens : « En veille, puis supprimée avec ses données à partir du {date}, sauf si tu reprends Miff+. » (le mot « tous » disparaît, la conséquence reste claire).
- **P4. Longueur du texte de préavis** : trois phrases, 38 mots. Proposition de coupe : garder seulement « Rien n'est supprimé tout de suite : ce qui dépasse reste en veille au moins 30 jours, et tout revient si tu reprends Miff+ avant la fin de la veille. » et laisser la dernière phrase au bouton.
- **P5. Confiance sur la localisation côté membres.** Le bandeau dit que les mises à jour automatiques sont suspendues, mais pas **ce que les proches voient encore** (la dernière position, avec sa date). Proposition d'une ligne dans l'écran de la Miff : « Tes proches voient ta dernière position connue, avec sa date. Tu peux arrêter ton partage à tout moment. » / "Your loved ones see your last known position, with its date. You can stop sharing at any time." Le ticket affirme la dernière position « reste affichée » (§4.4) : à confirmer que c'est voulu.
- **P6. Deux messages pour la même suspension de paiement.** `settings_subscription_on_hold` (« Miff+ est en pause : le paiement n'a pas abouti… ») existe déjà ; `prem_fin_dormant_body_hold` dit « Ton paiement n'est pas encore passé ». Le vocabulaire fixe du ticket réserve « en pause » aux paiements, mais l'écran Abonnement dit « en pause : le paiement n'a pas abouti ». Proposition : harmoniser sur « pas encore passé » dans les deux.
- **P7. Bulle du Feed du membre (05c)** : le ticket ne donne pas de phrase. Maquette : bulle neutre « Mises à jour en pause » (texte déjà dans le ticket). À valider, ou fournir une autre phrase.
- **P8. Date ambiguë dans le préavis** : « Après le {date} » est la date de fin d'abonnement ; la suppression éventuelle est 30 jours plus tard. Les deux dates ne se mélangent jamais dans une même carte (bien), mais un utilisateur peut croire que « après le 15 décembre » = suppression. Le texte « ce qui dépasse reste en veille au moins 30 jours » l'évite ; à garder tel quel.
- **P9. Carte veille : trois actions.** Une action principale et deux liens, croix en plus : cela reste lisible, mais si le PM veut encore moins de charge, retirer « Reprendre Miff+ » de la carte du Feed (il reste dans Abonnement et dans la feuille de premier affichage via le choix).
- **P10. « Compris »** (écran 6), « Continuer » et « Étape n sur 3 » (écran 4), lignes du préavis avec choix déjà fait (01b), phrase du maximum de lieux : textes **proposés**, à valider.
- **Ton** : relu mot à mot ; aucun mot de la liste interdite, aucun point d'exclamation, aucun compte à rebours (seulement des dates), aucun message aux membres ne cite l'argent, l'abonnement, le remboursement ni le créateur (D8). Le geste « Je suis en danger » n'est jamais masqué ni grisé : il n'apparaît dans aucun de ces écrans parce que son point d'entrée (maintien sur l'écran Update, `design/exports/alerte-danger/`) ne change pas.

## 10. Assets manquants (à exporter ou fournir par le PM)

- **Logo officiel** : remplacé dans les cadres par le texte « Miff » en bleu (à substituer par `design/assets/logo/`).
- **Pictogramme de la veille** (facultatif) : aucun pictogramme n'a été dessiné ; le sens est dans le texte. Si le PM en veut un (croissant, pause), à fournir : ne pas utiliser le vert, l'orange ou le rouge.
- **Croix de fermeture** (carte veille) : dessinée avec le caractère « × » ; l'icône système des apps la remplace.
- **Coche des cases** : caractère « ✓ » provisoire ; icône système.
- **Barre d'onglets** : actif aplati existant (`12:11`), à ne pas réutiliser en dev.
- **Forme organique de la bulle** : approximée par un rectangle très arrondi ; la vraie forme est celle du Feed livré.

## 11. Annexes plateformes (adaptations attendues)

**iOS (Human Interface Guidelines)**
- Feuille du premier affichage : `sheet` avec grabber et hauteur moyenne, qui devient défilante en Dynamic Type large ; « Plus tard » ferme comme le glisser vers le bas.
- Pas 1 et 2 : listes à sélection avec coche (style Réglages) plutôt que des boutons radio ronds ; le choix des lieux avec coches multiples ; navigation par `NavigationStack`, bouton « Retour » du système.
- « Prévenir mes proches » : `ShareLink` / feuille de partage système. Confirmation d'une action non destructive par bouton, pas par alerte.
- Retours : `UIAccessibility.post(.announcement)` poli pour l'apparition du bandeau ; VoiceOver lit le titre puis le texte.

**Android (Material Design)**
- Feuille du premier affichage : `ModalBottomSheet`, poignée visible, bouton principal rempli, secondaire en `TextButton`.
- Pas 1 : `RadioButton` dans des lignes sélectionnables ; pas 2 : `Checkbox` ; barre de progression linéaire segmentée avec texte « Étape n sur 3 ». Bouton retour système et geste retour = pas précédent.
- « Prévenir mes proches » : `ACTION_SEND` (feuille de partage Android). Croix de la carte : `IconButton` 48 avec description « Fermer ».
- TalkBack : `liveRegion` poli pour le bandeau et les cartes ; `Role.RadioButton` et `Role.Checkbox` sur les lignes.

## 12. Écarts avec le ticket

- Aucun texte du ticket n'a été modifié. Les ajouts proposés sont tous marqués **[proposé]**.
- Les écrans 6 et 7 ne sont pas dessinés (quota Figma). Les écrans 5 (05a à 05f) le sont mais n'ont pas été contrôlés visuellement.
- Pas de page Figma dédiée (plan Starter) : écrans sous les composants, page « Composants ».
