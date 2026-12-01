# PREM-FIN v2 : bannière de fin d'abonnement et écran « Ce qui sera supprimé »

**Ticket** : `docs/tickets/prem-fin-v2.md` (§6, §7, §8, §12), qui **remplace** `prem-fin.md` (veille, choix en 3 pas, bandeau membres : voir `design/screens/prem-fin.md`, archivé). **Date** : 2026-12-01. **Auteur** : agent `design-system`, sans maquette du PM.
**Figma** : fichier de travail « Miff - Claude » (`RbX84qKbxppvAy5iypLYP2`), page « Composants ». **Les écrans de cette fiche ne sont PAS encore dessinés** : le quota d'appels du MCP Figma (plan Starter) est épuisé (refus constaté le 2026-12-01, y compris pour un premier appel de la reprise). La fiche est donc complète (intention, mise en page, composants, états, textes, accessibilité) et le §10 liste précisément ce qui reste à dessiner.

## 1. Principe de conception

- **Calme avant tout** : une phrase, une date, un lien. Pas de rouge, pas d'orange, pas de pastille, pas de compte à rebours, pas de son. La bannière est **neutre** (gris chaud `#c9c4bd`, déjà le jeton `status/neutral` du Feed), comme la veille de la v1 : ce n'est ni une bonne ni une mauvaise nouvelle de statut.
- **Une seule bannière à la fois**, **jamais** dans l'Update ni les Réglages, et **elle cède la place** à une alerte « Je suis en danger » (la sienne ou celle d'un proche). Aucune confusion possible avec la bannière rouge de l'alerte (`design/exports/alerte-danger/05-feed-banniere-terminer-l-alerte.png`).
- **L'écran dit tout, exactement** : ce qu'on garde, ce qui est supprimé (par nom), ce que ça change pour les autres. C'est le gage de confiance : aucune surprise.
- **Aucun choix à faire** dans l'écran (pas de case, pas de sélection) : un seul bouton pour rester abonné.

## 2. Composants

**Réutilisés (déjà dans Figma)** :
- `PremFinCard` `Tone=Standby` (`53:17`) pour la **bannière** : on masque `Detail`, `Body`, `ButtonPrimary` et `Link2`, on garde `Title` (la phrase, style `body/regular-14` en remplacement du gras), `Link1` (« Voir ce qui change », aligné à gauche) et la croix de fermeture 44 x 44. Liseré gris chaud. Pas de nouveau composant de bannière.
- `ChoiceRow` `Kind=Radio, State=Off` (`53:44`) pour les **lignes** de l'écran, avec le calque `Control` masqué (une ligne de liste sans case ni bouton radio) : `Name`, `Meta`, `Note`.
- `Header` (`51:5`), `Button` Primary (`6:4`), `Notice` Tone=Offline (`51:62`, « Dernières informations connues »), `Tabbar` (`12:11`).

**Créé** : rien de nouveau, sauf le **pied fixe** de l'écran (cadre 320, fond `bg/canvas`, ombre `shadow/subtle`, marges 16, un `Button` Primary et une ligne d'aide `body/caption` centrée), qui est une composition de composants existants. Composants **devenus inutiles** (v1) : `BannerStandby`, `Tag`, `PremFinCard Tone=Info` ; ils restent dans Figma, archivés.

## 3. Bannière sur le Feed et sur le Profil (écrans 1 et 2 du ticket §12)

**Mise en page** : carte 288 de large (marges 16), fond `bg/surface`, contour `border/default`, arrondi `radius/md`, ombre `shadow/subtle`, liseré gauche 5 gris chaud. Dedans : la **phrase** (`body/regular-14`, noir, jusqu'à 4 lignes), puis le lien **« Voir ce qui change »** (`body/bold-14`, `action/primary`, zone de 48 de haut), et la **croix** en haut à droite (zone 48 x 48, glyphe 16, `text/primary`). **Toute la carte sauf la croix ouvre l'écran** : un seul élément pour le lecteur d'écran, plus la croix à part.
**Texte « aide » à droite du lien** : aucun, pas de chevron (le lien suffit).

| Variante | Quand | FR | EN |
|---|---|---|---|
| `date` | annulé, fin dans 30 jours ou moins (ou accès manuel avec date) | Après le 15 décembre 2026, ta formule gratuite garde 1 Miff et 3 lieux de confiance | After December 15, 2026, your free plan keeps 1 Miff and 3 trusted places |
| `paiement` | suspension (`on_hold`) | Si ton paiement ne passe pas, ta formule gratuite ne gardera que 1 Miff et 3 lieux de confiance | If your payment doesn't go through, your free plan will keep only 1 Miff and 3 trusted places |
| `terminé` avec date | fin confirmée, date de suppression connue et à venir | À partir du 22 décembre 2026, ta formule gratuite ne garde que 1 Miff et 3 lieux de confiance | From December 22, 2026 on, your free plan keeps only 1 Miff and 3 trusted places |
| `terminé` sans date | date passée ou inconnue | Ta formule gratuite ne garde que 1 Miff et 3 lieux de confiance | Your free plan keeps only 1 Miff and 3 trusted places |
| Lien (`prem_fin_banner_action`) | toutes | Voir ce qui change | See what changes |
| Croix, lecteur d'écran (`prem_fin_banner_close`) | toutes | Fermer | Close |

**Longueurs à 320 de large** (carte intérieure environ 220) : `date` 3 lignes, `paiement` 4 lignes, `terminé` 3 lignes, `terminé` sans date 2 lignes, en FR ; la carte grandit, le lien reste en dessous. À dessiner : 2 lignes (sans date) et 3 lignes (date), et 4 lignes (paiement) pour montrer la hauteur maximale normale.

**Position sur le Feed** (de haut en bas) : en-tête (qui se masque en défilant, inchangé), **bannière**, bulle de la Miff, **bloc « compte à rebours orange »** (juste sous la bulle, ticket `compte-a-rebours-orange.md`), cartes des proches. La bannière est **au-dessus de la bulle** : aucun contact avec le bloc orange, qui est dessous.
**Position sur le Profil** : en-tête d'identité (photo, nom, engrenage), puis **[proposé, voir §8 P2]** le bloc « compte à rebours orange » (premier bloc de contenu, règle CD-21 du ticket du compte à rebours, jamais déplacé), **puis la bannière**, puis le carrousel « Mes Miffs ». Sans compte à rebours : la bannière est le premier bloc, juste sous l'en-tête d'identité, au-dessus du carrousel.
**Alerte « Je suis en danger »** : quand une alerte est en cours (la sienne ou celle d'un proche), la bannière **disparaît** (cède la place) ; elle revient à la fin de l'alerte. À dessiner : le Feed avec la bulle d'alerte et **sans** bannière.

**Fermeture** : la croix ferme sans animation d'alarme (fondu court, instantané si les animations sont réduites) ; la bannière revient 7 jours après ou plus tôt si la situation change, à l'ouverture de l'app (ticket §6.1). Aucun message n'accompagne la fermeture.

**Grande police (200 %)** : la phrase passe à 6 à 8 lignes, la carte grandit en hauteur, le lien reste entier sur une ligne ou à la ligne (jamais tronqué), la croix garde sa zone de 48 ; le contenu du Feed et du Profil défile sous la bannière (elle n'est pas épinglée).

**Accessibilité** : noir sur blanc 21:1 ; lien bleu `#043cd1` sur blanc 8,2:1 ; le gris chaud du liseré est décoratif, la phrase porte tout le sens ; cibles 48 (Android) / 44 (iOS) au minimum, 48 ici. Lecteur d'écran : le corps est un bouton nommé « {phrase}, Voir ce qui change », la croix un bouton « Fermer ». **Aucune annonce vocale** à l'apparition (ce n'est pas une alerte). Ordre de lecture : bannière juste après l'en-tête, avant la bulle. Ne se lit pas comme l'alerte danger (pas de rôle d'alerte).

## 4. Écran « Ce qui sera supprimé » (écran 3 du ticket §12)

**Cadre** : 320 de large ; contenu défilant ; **pied fixe** en bas avec le bouton. **Ouverture** : toucher la bannière. **Retour** : flèche (Header). Lecture seule, aucune case, aucun choix.

**De haut en bas**
1. `Header` : flèche retour, titre « Ce qui sera supprimé » / "What will be deleted".
2. **Introduction** (`body/regular-14`, noir), selon la phase (4 phases, ci-dessous).
3. **Ce que tu gardes** (`body/bold-16`) : une ligne `ChoiceRow` (sans contrôle) pour la Miff gardée : `Name` = nom ; `Meta` « Créée par toi » (ou « Rejointe ») ; `Note` = noms des lieux de confiance gardés (« Maison · École d'Amandine · Travail »). Si la Miff gardée est rejointe, pas de lieux.
4. **Miffs concernées** (`body/bold-16`) : une ligne par Miff supprimée ou quittée : `Name` ; `Meta` « {n} lieu(x) de confiance » ; `Note` selon le cas (créée avec d'autres membres, créée seule, rejointe).
5. **Lieux de confiance concernés** (`body/bold-16`) : une ligne par lieu supprimé de la Miff gardée (nom seul) ; une zone de danger porte la `Note` « Zone de danger : fait partie de Miff+ ». Cette section n'existe que s'il y en a.
6. **Pied fixe** : `Button` Primary + ligne d'aide éventuelle.

Espacements : marges 16, 10 entre blocs, 8 entre lignes, 24 avant chaque titre de section, marge basse du contenu = hauteur du pied + 24 pour que la dernière ligne ne passe jamais sous le bouton.

**Introduction selon la phase**

| Phase | FR | EN |
|---|---|---|
| Date (`prem_fin_intro_date`) | Ta formule gratuite comprend 1 Miff et 3 lieux de confiance. Après le 15 décembre 2026, ce qui dépasse sera supprimé, en commençant par les plus récents. | The free plan includes 1 Miff and 3 trusted places. After December 15, 2026, whatever goes beyond that will be deleted, starting with the most recent. |
| Paiement (`prem_fin_intro_payment`) | Ta formule gratuite comprend 1 Miff et 3 lieux de confiance. Si ton abonnement s'arrête, ce qui dépasse sera supprimé, en commençant par les plus récents. Rien ne change si ton paiement est réglé. | The free plan includes 1 Miff and 3 trusted places. If your subscription stops, whatever goes beyond that will be deleted, starting with the most recent. Nothing changes if your payment is settled. |
| Terminé avec date (`prem_fin_intro_ended`) | Ton abonnement Miff+ est terminé. À partir du 22 décembre 2026, ce qui dépasse la formule gratuite sera supprimé, en commençant par les plus récents. Si tu reprends Miff+ avant, rien n'est supprimé. | Your Miff+ subscription has ended. From December 22, 2026 on, whatever goes beyond the free plan will be deleted, starting with the most recent. If you resume Miff+ before then, nothing is deleted. |
| Terminé sans date (`prem_fin_intro_ended_nodate`) | Ton abonnement Miff+ est terminé. Ce qui dépasse la formule gratuite sera supprimé prochainement, en commençant par les plus récents. Si tu reprends Miff+ avant, rien n'est supprimé. | Your Miff+ subscription has ended. Whatever goes beyond the free plan will be deleted soon, starting with the most recent. If you resume Miff+ before then, nothing is deleted. |

**Titres, lignes et bouton**

| Clé | FR | EN |
|---|---|---|
| `prem_fin_keep_title` | Ce que tu gardes | What you keep |
| `prem_fin_miffs_title` | Miffs concernées | Miffs affected |
| `prem_fin_row_created` (pluriel) | Créée par toi : supprimée, ses 5 autres membres n'y auront plus accès | Created by you: deleted, its 5 other members will no longer have access |
| `prem_fin_row_created_alone` | Créée par toi : supprimée | Created by you: deleted |
| `prem_fin_row_joined` | Rejointe : tu la quitteras, rien n'est supprimé pour les autres | Joined: you'll leave it, nothing is deleted for the others |
| `prem_fin_row_places` (pluriel) | 2 lieux de confiance | 2 trusted places |
| `prem_fin_places_title` | Lieux de confiance concernés | Trusted places affected |
| `prem_fin_danger_row` | Zone de danger : fait partie de Miff+ | Danger zone: part of Miff+ |
| `prem_fin_cta_stay` (phase date) | Rester sur Miff+ | Stay on Miff+ |
| `prem_fin_cta_stay_hint` (sous le bouton, phase date) | Cela ouvre la page de ton abonnement : tu pourras y réactiver le renouvellement. | This opens your subscription page, where you can turn renewal back on. |
| `prem_fin_cta_payment` (phase paiement) | Mettre à jour mon paiement | Update my payment |
| `settings_subscription_resume` (terminé) | Reprendre Miff+ | Resume Miff+ |
| `prem_fin_manual_note` (accès manuel, **à la place du bouton**) | Cet accès a été accordé par l'équipe Miff. | This access was granted by the Miff team. |

**Variantes du pied** : date = bouton + aide ; paiement = bouton seul **[proposé, voir §8 P3 : le ticket ne donne pas de ligne d'aide]** ; terminé (avec ou sans date) = « Reprendre Miff+ » seul ; accès manuel = **aucun bouton**, la note centrée `body/regular-14` en `text/description` dans le pied.

**Exemple de données de maquette** (celui du ticket §4, adapté) : Miff gardée « Famille Martin » (créée par toi, ses 3 lieux les plus anciens gardés : Maison, École d'Amandine, Travail) ; Miffs concernées « Les copains » (créée, 5 autres membres, 2 lieux de confiance), « Colocs Lyon » (rejointe, 3 lieux de confiance), « L'Atelier » (créée seule, 1 lieu de confiance) ; lieux concernés « Salle de sport », « Chez mamie », et la zone de danger « Pont de la gare ».

**États** (écran 4 du ticket §12)

| État | Contenu |
|---|---|
| **Vide** | Header, puis au centre le texte `prem_fin_empty` : « Rien ne sera supprimé : ce que tu as rentre dans la formule gratuite. » / "Nothing will be deleted: what you have fits in the free plan." Pas de bouton. (Ce cas arrive si la liste change entre la bannière et l'écran) |
| **Indisponible** | Texte `prem_fin_unavailable` « Impossible de lire cette liste pour le moment. Réessaie dans un instant. » / "We can't read this list right now. Please try again in a moment." et un bouton **Réessayer** (clé existante `paywall_retry`) ; aucun mot rouge, aucune icône d'erreur |
| **Hors connexion** | Le contenu s'affiche depuis le cache, avec en tête une `Notice` Offline portant `prem_fin_cached` : « Dernières informations connues » / "Last known information". Le bouton reste visible ; le store dira lui-même s'il n'y a pas de réseau |
| **Chargement** | Squelette : formes grises `bg/placeholder` à 45 % à la place des listes, aucun bouton tant que la liste n'est pas là, scintillement lent seulement si les animations ne sont pas réduites ; annoncé « Chargement » |
| **Liste très longue** | Le contenu défile ; le pied reste fixe ; un dégradé de 16 de haut `bg/canvas` au-dessus du pied évite la coupure sèche ; la dernière ligne reste entièrement atteignable |
| **Grande police (200 %)** | Les lignes passent à 4 à 6 lignes ; l'introduction occupe l'écran ; à partir de 1,8 de taille de police, le **pied bascule dans le défilement** (comme le pied de la suppression de compte, `SettingsScaffold`) pour ne pas manger l'écran |

**Accessibilité** : titre de page lu en premier, puis introduction, puis chaque section annoncée comme titre (navigation par titres) ; chaque ligne est un seul élément « nom, méta, note » ; la section « Ce que tu gardes » n'est jamais distinguée par la couleur seule (son titre l'écrit) ; contrastes : noir sur blanc, `text/description` (noir 70 %) sur blanc 8,5:1 ; bouton blanc sur `#043cd1` 8,2:1 ; zone tactile du bouton 48. Le focus du lecteur d'écran passe au titre à l'ouverture. Retour système = retour à l'écran d'origine, la bannière est inchangée.

**Après le bouton** : l'écran ne montre jamais l'écran d'offre à un compte déjà abonné (règle Apple 3.1.2(b)) ; « Rester sur Miff+ » et « Mettre à jour mon paiement » ouvrent la page du store, « Reprendre Miff+ » l'écran d'offre existant (non redessiné : `design/exports/paywall/`).

## 5. Plateformes (annexes courtes)

**iOS** : écran poussé par `NavigationStack` (bouton retour système, geste de bord), liste en sections avec en-têtes de section, bouton principal dans un `safeAreaInset(edge: .bottom)` (reste au-dessus de l'indicateur d'accueil), lien « Gérer l'abonnement » via la page App Store. Dynamic Type jusqu'à `accessibility5` : le pied passe dans le défilement. Bannière : annonce VoiceOver sans `UIAccessibility.post` (pas d'alerte).
**Android** : écran empilé, `Scaffold` avec `bottomBar` pour le bouton (les marges de la barre de navigation par `miffBottomInsets()`), page Google Play « Gérer les abonnements ». Taille de police à 200 % : le pied bascule dans la colonne qui défile. Bannière : `Role.Button` avec `onClickLabel`, croix `IconButton` 48 avec description « Fermer » ; pas de `liveRegion` assertif.

## 6. Assets manquants (à fournir ou exporter)

- **Logo officiel** (le Feed et le Profil dessinés utiliseront le texte « Miff » provisoire, comme les cadres v1).
- **Croix de fermeture** (le glyphe « × » est provisoire ; icône système en dev).
- Aucune icône propre à cette fiche : le gris chaud et le texte suffisent.

## 7. Textes proposés (absents du ticket)

- **[proposé]** Ligne d'aide sous « Mettre à jour mon paiement » : aucune (le ticket n'en donne pas). Alternative si le PM veut une ligne : « Cela ouvre la page de ton abonnement : tu pourras y mettre à jour ton paiement. » / "This opens your subscription page, where you can update your payment."
- **[proposé]** Singulier de `prem_fin_row_created` quand il y a **un seul** autre membre : « ses autres membres » ne convient pas ; formes à écrire : « son autre membre n'y aura plus accès » / "its other member will no longer have access".

## 8. Points d'attention et décisions à faire valider par le PM

- **P1. Bannière sur la Miff+ « rejointe » la plus ancienne (Q2 du ticket).** L'écran le montre sans détour (« Rejointe : tu la quitteras… »), mais une personne qui a créé une Miff avec des proches la verra supprimée au profit d'une Miff rejointe plus ancienne. Le dessin met la **Miff gardée en tête, avec son nom**, pour que ce soit lu avant le reste.
- **P2. Ordre sur le Profil.** Le ticket demande la bannière « en haut du Profil » ; la règle du compte à rebours impose que son encart soit **le premier bloc de contenu**. Proposition : compte à rebours, puis bannière, puis « Mes Miffs ». Alternative : bannière puis compte à rebours (la bannière passe devant un bloc qui se compte en heures). À trancher.
- **P3. Ligne d'aide de « Mettre à jour mon paiement ».** Voir §7.
- **P4. « {n} lieu(x) de confiance » sur une Miff rejointe.** Ce sont les lieux de quelqu'un d'autre : « 3 lieux de confiance » à côté de « Rejointe : tu la quitteras » peut faire croire qu'ils sont supprimés. Proposition : ne pas afficher le nombre pour une Miff rejointe (le ticket §6.2 le demande « pour chacune » : à confirmer).
- **P5. Gras ou non dans la bannière.** Maquette en texte courant (plus calme) plutôt qu'en gras.
- **P6. Charge mentale** : le parcours est court (bannière, écran, un bouton), sans choix. À conserver.
- **Ton** : relu mot à mot ; aucun mot de la liste interdite, aucun point d'exclamation, aucun compte à rebours (des dates seulement) ; rien n'est montré aux membres.

## 9. Statut de dessin (Figma)

**Rien n'est dessiné pour PREM-FIN v2** (quota). Aucune modification Figma n'a abouti pendant cette reprise. Les sections de la v1 restent dans le fichier, non renommées (le renommage « OBSOLÈTE » n'a pas pu être appliqué) : elles sont archivées par cette fiche et par `design/screens/prem-fin.md`.

## 10. Ce qui reste à dessiner (à relancer quand le quota est revenu)

Ordre de priorité demandé : écran 3, puis bannières, puis états.
1. **Écran « Ce qui sera supprimé »** (cadres 320 x 700) : P3-a date, P3-b paiement, P3-c terminé avec date, P3-d terminé sans date, P3-e accès manuel sans bouton, P3-f liste très longue, P3-g date en EN. Données et textes : §4.
2. **États** : P4-a vide, P4-b indisponible + Réessayer, P4-c hors connexion + « Dernières informations connues », P4-d chargement.
3. **Bannières sur le Feed** : date (3 lignes), paiement (4 lignes), terminé avec date, terminé sans date (2 lignes), EN, avec bloc orange sous la bulle, et Feed avec alerte danger sans bannière.
4. **Bannières sur le Profil** : date sans compte à rebours ; avec compte à rebours (ordre proposé) ; terminé sans date ; EN.
5. **Grande police (200 %)** : bannière du Feed et écran P3-a.
6. Export PNG de chaque cadre dans `design/exports/prem-fin-v2/`.
**Méthode (économe)** : 2 appels d'écriture (écran 3 et états ; bannières), 3 à 4 captures, soit environ 8 à 10 appels. Composants à réutiliser : `53:17` (bannière), `53:44` (lignes, calque `Control` masqué), `51:5`, `6:4`, `51:62`, `12:11` ; activer `figma.skipInvisibleInstanceChildren = false` pour retrouver les calques masqués dans une instance ; nommer explicitement chaque texte.
