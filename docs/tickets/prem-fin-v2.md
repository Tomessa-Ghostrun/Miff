# Ticket : Fin d'abonnement Miff+ simplifiée : bannière fermable (Feed et Profil), écran « Ce qui sera supprimé », suppression des excédents à la fin (PREM-FIN v2)

**Statut** : **brouillon à valider par le PM** (porte « ticket validé » non franchie). **Remplace** `docs/tickets/prem-fin.md` (575 lignes, conservé comme historique, marqué « REMPLACÉ le 2026-12-01 »). Aucun développement, aucun déploiement, aucune écriture Notion, aucune commande Firebase, aucun texte légal modifié.
**Rédigé le** : 2026-12-01 (agent `product-specs`).
**Demande du PM (2026-12-01)** : « une bannière sur la home et le profil, qu'on peut fermer, qui indique qu'on va perdre des Miffs et des lieux de confiance ; en cliquant on voit exactement la ou les Miffs et les lieux qu'on va perdre, et un bouton pour rester abonné. À la fin de l'abonnement, on perd les Miffs et les lieux en trop par rapport au gratuit, et on supprime les plus récents jusqu'à rentrer dans le quota gratuit. »
**Sources lues** : `docs/tickets/prem-fin.md` (§4.7, §6.1, §9, §10, §11, §15), `docs/tickets/premium-achat-reel.md` (§8, §9.3, Q3, Q4, Q5), `docs/tickets/paywall-periodique.md` (§3, §5, §6), `backend/data-model.md` (§2.2, §2.3, §6, §8), `backend/functions/src/options.ts`, `docs/legal/cgu.fr.md` art. 9, `docs/legal/README.md`, le code Android et iOS (Feed, Profil, abonnement, règles du plan gratuit).
**Limite de vérification (à lire)** : je n'ai **pas de shell** : impossible de faire `git fetch` ni de lire `origin/main`. Les constats du §3 viennent du **dossier local au commit `148e6547`** (fusion de la PR #329), **en retard sur `origin/main`**. Absents de ce dossier, donc **non lus** : `docs/tickets/reglages-banniere-miff-plus.md` (PR #332), `design/screens/prem-fin.md`, `design/exports/prem-fin/`. Chaque point qui en dépend est marqué **[À vérifier sur `origin/main`]**.

---

## 1. Résumé pour le PM

**Le parcours**
1. Une personne **Miff+ dont la fin est connue** (abonnement annulé, ou accès accordé à la main avec une date) **et qui a plus que la formule gratuite** voit une **bannière fermable** en haut du **Feed** et du **Profil** : « Après le {date}, ta formule gratuite garde 1 Miff et 3 lieux de confiance. » + « Voir ce qui change ».
2. Toucher la bannière ouvre l'écran **« Ce qui sera supprimé »** : ce que la personne **garde**, puis **exactement** les Miffs et les lieux de confiance concernés, et **un bouton pour rester abonné** (ou reprendre Miff+ si l'abonnement est déjà terminé).
3. **À la fin** de l'abonnement (fin **confirmée par le store**), le **serveur** supprime tout ce qui dépasse la formule gratuite : **1 Miff et 3 lieux de confiance sont gardés, les plus anciens** ; les plus récents sont supprimés ; les zones de danger aussi.
4. Si la personne reprend Miff+ **avant** la suppression, **rien n'est supprimé**.

**La règle exacte** (§4) : gratuit = **1 Miff, 3 lieux de confiance, 0 zone de danger**. On garde la Miff **dont la personne est membre depuis le plus longtemps** (créée ou rejointe), et, si elle l'a créée, ses **3 lieux de confiance les plus anciens**. Tout le reste est supprimé (Miffs créées : pour tous leurs membres ; Miffs rejointes : la personne en est simplement retirée).

**Ce qui disparaît par rapport à l'ancien ticket** : veille de 30 jours, mise en veille des lieux et des Miffs, choix de ce qu'on garde (3 pas), bandeau côté membres, « Prévenir mes proches », écran « La veille est terminée », documents `downgrades` et `meta/dormancy`, 4 fonctions appelables, nouvelles règles Firestore. **Reste** : le calcul de l'ensemble conservé, la suppression par le serveur, la sécurité, une fonction planifiée quotidienne.

**Défauts que je propose (à confirmer, §15 et §16)** :
- **Quand** : **uniquement à la fin confirmée par le store** (abonnement expiré ou remboursé), **jamais pendant l'essai annulé encore actif, la période de grâce ni la suspension de paiement**, avec **un délai de courtoisie de 7 jours après la fin** (une seule constante ; **0 = suppression à la fin, littéralement ta demande**). Raison : le **risque n°1** est la suppression « par surprise » ; un remboursement coupe l'accès sans préavis possible, et une fin sans annulation (carte expirée) n'est jamais précédée d'une bannière « annulé ».
- **Qui** : **le serveur**, une fonction planifiée par jour (l'app peut être fermée). **Aucune fonction appelable** par les apps.
- **Calcul avant la fin** : **local** sur chaque téléphone, avec la **même règle** que le serveur, **prouvée identique** par des cas de test communs.
- **Fermeture de la bannière** : elle **revient 7 jours plus tard**, ou **plus tôt si la situation change** (la fin approche dans une nouvelle phase, la liste change). Jamais fermée « pour toujours » tant qu'il reste quelque chose à supprimer.
- **Miffs rejointes en excédent** : la personne en est **retirée** ; rien n'est supprimé pour les autres.

**Points les plus importants à contester** : Q1 (délai de 7 jours ou suppression immédiate), Q2 (la Miff la plus ancienne gagne **même si c'est une Miff rejointe**, au détriment d'une Miff créée avec des proches), Q3 (bannière pendant une suspension de paiement). Détail au §16.

---

## 2. Périmètre

**Dans ce ticket** : bannière fermable (Feed, Profil) ; écran de détail avec bouton ; calcul de ce qui sera supprimé (local) ; suppression à la fin par le serveur ; textes FR et EN ; critères ; découpage ; liste des maquettes ; points à aligner dans la vague légale.

**Hors ticket** (décision du PM du 2026-12-01 ou héritage) : **choix de ce qu'on garde** ; **veille de 30 jours** ; **bandeau ou message côté membres** ; **nouvelle notification push** (aucune) ; « Prévenir mes proches » ; transfert de propriété d'une Miff (QM1) ; suppression volontaire immédiate de l'excédent ; changement de l'écran Abonnement (ses phrases restent vraies, §9) ; achat et validation (SRV-7, SRV-8) ; textes légaux (§13).

---

## 3. Constats (vérifiés sur le dossier local au commit `148e6547`, voir « Limite de vérification »)

| # | Constat | Source | Conséquence |
|---|---|---|---|
| E1 | `FREE_PLACES = 3` et **`FREE_MIFFS = 1` existent désormais** (l'ancien ticket disait qu'aucune constante « Miffs gratuites » n'existait). `MAX_MIFFS = 5` reste « Miffs par lieu », pas une limite gratuite. `CLAUDE.md` dit encore « 1 lieu » : à corriger par le PM | Android `PlaceRules.kt` l.32 et l.39 ; iOS `PlaceRules.swift` l.23 et l.28 | Réutiliser ces constantes ; ne pas en créer d'autres |
| E2 | **Rien n'applique l'excédent** à la fin d'un abonnement : seule la création est refusée. Un compte gratuit peut garder des index d'appartenance de clé « Miff » (premium) | `data-model.md` §6, §2.2 | C'est ce que ce ticket change, par le serveur |
| E3 | Les apps lisent déjà `state`, `willRenew`, `source`, `expiresAt` de `entitlements/{uid}` (états `trial`, `active`, `canceled`, `grace`, `on_hold`, `expired`, `revoked`) ; **mais un accès `manual` terminé est lu comme « Free » sans date** | `SubscriptionLogic.kt` (`interpretSubscription`) | La bannière « après la fin » a besoin de la **date de fin brute** même pour un accès manuel terminé : petite adaptation de lecture |
| E4 | `entitlements/{uid}` est lisible **de son seul propriétaire** | `firestore.rules`, `data-model.md` §2.3 | Sans objet en v2 : **aucun message côté membres** |
| E5 | Les procédures « Supprimer une Miff » et « Quitter » existent **côté téléphone** (lots, reprise) ; aucun appelant ne boucle pour un excédent | `data-model.md` §8 | Elles restent le chemin des **gestes volontaires** ; la fin d'abonnement passe par le serveur |
| E6 | **Aucune fonction planifiée** ; le garde-fou de coût **refuse** `scheduleTrigger` (`DECLENCHEURS_AUTORISES = ["callableTrigger", "eventTrigger", "httpsTrigger"]`) et son test | `backend/functions/src/options.ts` l.46 | Ce ticket modifie le garde-fou **pour une seule fonction**, avec la raison écrite (§11) |
| E7 | Le message d'accès perdu existe (« Tu n'as plus accès à la Miff « X » », `miff_lost_title`) ; il s'appuie sur **l'index d'appartenance resté en place** que l'app nettoie au lancement (retiré : « Tu ne fais plus partie… » ; Miff supprimée : accès perdu) | `data-model.md` §8 « Nettoyage au lancement » ; `strings.xml` | **Le serveur ne supprime pas les index d'appartenance** : sinon les membres ne verraient aucun message (§6) |
| E8 | CGU art. 9 (publiée) dit déjà : éléments au-delà de « une Miff, 3 lieux de confiance et aucune zone de danger » **supprimés**, **derniers ajoutés d'abord**, « tes premiers éléments restent », « regarde ce que tu veux garder avant la fin ». **Aucun délai de 30 jours n'y figure** | `docs/legal/cgu.fr.md` l.132 | **Pas de contradiction** avec cette v2 (elle serait venue de l'ancien ticket). Précisions à ajouter : §13 |
| E9 | Précédents d'emplacement : le bloc « compte à rebours orange » est le **premier bloc** du Profil (Android `ProfileTabScreen`, emplacement `countdownContent`) et une carte du Feed (`OrangeCountdownSlot`, iOS `CountdownCard`) ; une bannière du Feed existe déjà pour l'alerte danger | code ; `design/exports/alerte-danger/05-feed-banniere-terminer-l-alerte.png` | Même famille de composant ; l'alerte danger garde la priorité |
| E10 | Le paywall périodique **ne s'affiche jamais** pour une personne avec Miff+ (essai, grâce, annulé compris), ni en suspension (`on_hold`), et prévoit que « le message de fin d'abonnement gagne » | `paywall-periodique.md` §5, §6 | Cohérent ; règle de coexistence au §9 |
| E11 | Écran Abonnement Android avec « Gérer mon abonnement » et « Reprendre Miff+ » (états `canceled`, `expired`, etc.) ; iOS `SubscriptionView` existe | `SubscriptionScreen.kt`, `SubscriptionView.swift`, `strings.xml` | Les boutons de la bannière **réutilisent** ces destinations |
| E12 | L'alerte « Je suis en danger » est **gratuite pour tous** ; elle dure au plus environ 7 jours | `alerte-danger.md` D8, `data-model.md` §2.18 | Une alerte en cours **reporte** la suppression (§9) |
| E13 | `SET-BANNER` (PR #332, bannière Miff+ dans les Réglages) | **non lu** | **[À vérifier sur `origin/main`]** : aucun doublon, mêmes mots (§9) |

---

## 4. La règle de calcul, exactement (« ce qui sera supprimé »)

**Entrées** (pour la personne `U`, au moment du calcul) : ses **appartenances** (créées **et** rejointes) avec leur **date d'entrée** (`joinedAt`), l'**identifiant** et le **créateur** de chaque Miff ; pour la Miff gardée, ses **lieux** (identifiant, type `trusted` ou `risk`, date de création).

1. **Miff gardée** : l'appartenance de **plus ancienne `joinedAt`** (égalité : identifiant de Miff croissant). Créée **ou** rejointe : aucune préférence.
2. **Miffs supprimées** : **toutes les autres**. Celles que `U` **a créées** sont **supprimées pour tous leurs membres** ; celles que `U` **a rejointes** : `U` **en est retiré**, rien n'est supprimé pour les autres.
3. **Lieux gardés** (seulement si `U` a **créé** la Miff gardée ; sinon `U` n'y possède aucun lieu) : les **3 lieux de confiance les plus anciens** (`createdAt`, égalité : identifiant croissant). **Tous les autres lieux de cette Miff sont supprimés**, y compris **toute zone de danger** (jamais gardée).
4. **Un lieu rattaché à plusieurs Miffs** existe en un document par Miff : seule la copie de la Miff gardée subsiste.
5. **Rien à supprimer** si : une seule Miff, au plus 3 lieux de confiance dans la Miff gardée, aucune zone de danger.

**Exemple** : `U` a la Miff A (créée en janvier : 4 lieux de confiance et 1 zone de danger), la Miff B (rejointe en mars), la Miff C (créée en mai : 2 lieux). **Gardés** : A et ses 3 lieux de confiance les plus anciens. **Supprimés** : le 4e lieu de A et la zone de danger de A ; C avec ses 2 lieux (pour tous ses membres) ; `U` quitte B.

**Cette règle est la seule source** : le même calcul sert la bannière, l'écran et le serveur. **Parité** : un fichier de **cas de test communs** (au moins 12 cas : égalités de dates, Miff rejointe la plus ancienne, zone de danger seule, lieu dans plusieurs Miffs, aucun excédent, Miff gardée rejointe) est exécuté par les tests du serveur, d'Android et d'iOS (FB1, FA1). Le serveur **recalcule toujours depuis ses propres données** avant de supprimer : l'écran dit « d'après tes données actuelles ».

---

## 5. Quand la suppression a lieu

**Éligible** si **toutes** ces conditions sont vraies au moment où le serveur s'apprête à supprimer (relues **juste avant chaque Miff**) :
1. Il existe un document `entitlements/{uid}` : **un compte qui n'a jamais été Miff+ n'est jamais touché**.
2. **Fin confirmée** : source store avec `state = expired` ou `revoked` ; **ou** source `manual` avec `expiresAt` dans le passé. **Jamais** pour `trial`, `active`, `canceled` (encore actif), `grace`, `on_hold`.
3. **Délai de courtoisie écoulé** : fin confirmée + **7 jours** (`PURGE_DELAY_DAYS`, **0 = à la fin**).
4. L'excédent du §4 est **non vide**.
5. Aucune **alerte « Je suis en danger » non expirée** dans la Miff à supprimer ni de `U` dans la Miff à quitter : sinon **report au lendemain**.

| État de l'abonnement | Bannière | Suppression |
|---|---|---|
| `trial`, `active` (renouvellement activé) | Non | Non |
| **Annulé** (`canceled`, ou essai annulé) encore actif | Oui, si la fin est dans **30 jours ou moins** (§7) | Non |
| `grace` (période de grâce, accès conservé) | Non (le message de paiement existant suffit) | Non |
| `on_hold` (suspension, accès coupé) | Oui, variante « paiement » (§7) | **Non, jamais** : un cercle ne se supprime pas à cause d'une carte expirée |
| **Fin confirmée** (`expired`, `revoked`, `manual` passé) | Oui, variante « terminé », jusqu'à la suppression | **Oui**, après le délai de courtoisie |
| **Remboursement** (`revoked`) | Idem « terminé » ; **aucun mot sur le remboursement** | Même règle que l'expiration (Q3 de `premium-achat-reel.md`) ; si le remboursement est annulé avant la suppression, rien n'est supprimé |
| Miff+ repris **avant** la suppression | Disparaît | **Rien** n'est supprimé |
| Après la suppression | Non | Fait ; irréversible |

**Accord manuel** (testeurs) : même parcours à l'échéance du document. **Aucune écriture n'a lieu à l'échéance d'un accord manuel** : la fonction quotidienne le détecte (§11).

---

## 6. Parcours

### 6.1 Bannière
Un **bloc fermable** en haut du **Feed** et du **Profil** (même texte, même comportement), **jamais** dans l'Update, les Réglages ni ailleurs. Contenu : une phrase, « Voir ce qui change », une croix de fermeture. **Une seule bannière à la fois** ; elle **cède la place** à une alerte « Je suis en danger » (la sienne ou celle d'un proche) et **ne s'empile pas** avec la bannière des Réglages (E13). Aucune pastille, aucun rouge, aucun compte à rebours, aucun son.

**Fermeture** (stockée **sur le téléphone**, effacée à la déconnexion et à la suppression du compte) : la bannière **revient** (a) **7 jours après** sa fermeture, **ou** (b) **plus tôt** si ce qui la justifie change : **phase** (annulé, suspension, terminé), **date de fin**, **liste** de ce qui sera supprimé. Elle revient **à l'ouverture de l'app** (jamais pendant l'usage). Conséquence : une personne qui ferme la bannière la reverra **au plus 4 fois** dans les 30 jours qui précèdent la fin, et **au moins une fois** dans la phase « terminé ».

### 6.2 Écran « Ce qui sera supprimé » (ouvert en touchant la bannière)
De haut en bas : (1) **phrase d'introduction** selon la phase ; (2) **Ce que tu gardes** : la Miff gardée et ses lieux gardés ; (3) **Miffs concernées** : pour chacune son nom, « Créée par toi » ou « Rejointe », **le nombre de lieux de confiance** qu'elle contient et, si créée, **le nombre d'autres membres** qui n'y auront plus accès ; (4) **Lieux de confiance concernés** (ceux de la Miff gardée) **par leur nom**, les zones de danger avec « fait partie de Miff+ » ; (5) **le bouton** (ci-dessous), fixe en bas. Retour : flèche. Aucune case à cocher, aucun choix.

**Le bouton « rester abonné »** (le plus simple : on réutilise les destinations existantes, E11) :

| Phase | Bouton | Destination |
|---|---|---|
| Annulé encore actif (store) | **Rester sur Miff+** | Page de gestion de l'abonnement **du store** (« Gérer mon abonnement ») : la personne y réactive le renouvellement. Une ligne explique : « Cela ouvre la page de ton abonnement : tu pourras y réactiver le renouvellement. » |
| Suspendu (`on_hold`) | **Mettre à jour mon paiement** | Même page du store |
| Fin confirmée | **Reprendre Miff+** | L'écran d'offre existant (achat) |
| Accès manuel (testeur) | **Aucun bouton** : « Cet accès a été accordé par l'équipe Miff. » | (le PM prolonge à la main, `premium-manuel.md`) |

**Android et iOS diffèrent seulement par la page du store** (Google Play / App Store) ; l'écran d'offre n'est **jamais proposé** à un compte déjà abonné (règle Apple 3.1.2(b), `premium-achat-reel.md` §8).

### 6.3 Après la suppression
**Aucune bannière.** Les membres d'une Miff supprimée voient le **message d'accès perdu existant** (sans mot d'argent) à leur prochaine ouverture ; la personne qui a perdu l'abonnement voit les mêmes messages existants pour ses propres Miffs, **sans récapitulatif dédié** (Q6). Une Miff rejointe quittée affiche « Tu ne fais plus partie de la Miff « X » ».

---

## 7. Quand la bannière s'affiche (états)

Conditions **toutes** vraies : excédent **non vide** (calcul local, §4) **et** l'une des lignes :
- **Annulé** : abonnement du store annulé (`willRenew` faux) ou essai annulé, accès encore actif, **fin dans 30 jours ou moins** (`BANNER_WINDOW_DAYS`) ; **accès manuel** dont la fin est dans 30 jours ou moins. Phrase **« date »**.
- **Suspendu** (`on_hold`) : phrase **« paiement »**, sans date.
- **Fin confirmée, rien supprimé encore** : phrase **« terminé »**, avec la date de suppression (fin + 7 jours) ; **sans date** si elle est passée ou inconnue (aucune date passée n'est jamais montrée).

**Pas de bannière** : abonnement qui se renouvelle ; annulé dont la fin est à plus de 30 jours (pas d'inquiétude pendant des mois) ; **période de grâce** ; aucun excédent ; **état de l'abonnement ou liste inconnus** (hors connexion sans cache : on n'affiche jamais une supposition) ; compte qui n'a jamais eu de document `entitlements`. Hors connexion avec cache : la bannière et l'écran s'affichent avec les dernières informations connues (mention discrète).

---

## 8. Textes (tutoiement ; FR + EN écrits ; es, it, pt, de suivent par la passe de traduction habituelle, `traduction-es-it-pt-de.md`)

**Interdits** (testés automatiquement, FA8) : point d'exclamation, « urgent », « attention », « dernier jour », « irrévocable », « expulsé », tout compte à rebours (seulement des dates), tout mot d'argent dans ce que voit **un autre membre** (rien de ce ticket n'est montré aux membres). Les nombres **1**, **3** et les dates sont des **paramètres**, jamais écrits dans les traductions. Préfixe `prem_fin_` (à ajouter à `docs/contracts/i18n-keys.md` et au contrôle de parité) ; **aucune clé `prem_fin_*` n'existe** dans les catalogues actuels (vérifié sur `values/strings.xml`).

| Clé | FR | EN |
|---|---|---|
| `prem_fin_banner_date` | « Après le {date}, ta formule gratuite garde 1 Miff et 3 lieux de confiance » | "After {date}, your free plan keeps 1 Miff and 3 trusted places" |
| `prem_fin_banner_payment` | « Si ton paiement ne passe pas, ta formule gratuite ne gardera que 1 Miff et 3 lieux de confiance » | "If your payment doesn't go through, your free plan will keep only 1 Miff and 3 trusted places" |
| `prem_fin_banner_ended` | « À partir du {date}, ta formule gratuite ne garde que 1 Miff et 3 lieux de confiance » | "From {date} on, your free plan keeps only 1 Miff and 3 trusted places" |
| `prem_fin_banner_ended_nodate` | « Ta formule gratuite ne garde que 1 Miff et 3 lieux de confiance » | "Your free plan keeps only 1 Miff and 3 trusted places" |
| `prem_fin_banner_action` | « Voir ce qui change » | "See what changes" |
| `prem_fin_banner_close` (lecteur d'écran) | « Fermer » | "Close" |
| `prem_fin_screen_title` | « Ce qui sera supprimé » | "What will be deleted" |
| `prem_fin_intro_date` | « Ta formule gratuite comprend 1 Miff et 3 lieux de confiance. Après le {date}, ce qui dépasse sera supprimé, en commençant par les plus récents. » | "The free plan includes 1 Miff and 3 trusted places. After {date}, whatever goes beyond that will be deleted, starting with the most recent." |
| `prem_fin_intro_payment` | « Ta formule gratuite comprend 1 Miff et 3 lieux de confiance. Si ton abonnement s'arrête, ce qui dépasse sera supprimé, en commençant par les plus récents. Rien ne change si ton paiement est réglé. » | "The free plan includes 1 Miff and 3 trusted places. If your subscription stops, whatever goes beyond that will be deleted, starting with the most recent. Nothing changes if your payment is settled." |
| `prem_fin_intro_ended` | « Ton abonnement Miff+ est terminé. À partir du {date}, ce qui dépasse la formule gratuite sera supprimé, en commençant par les plus récents. Si tu reprends Miff+ avant, rien n'est supprimé. » | "Your Miff+ subscription has ended. From {date} on, whatever goes beyond the free plan will be deleted, starting with the most recent. If you resume Miff+ before then, nothing is deleted." |
| `prem_fin_intro_ended_nodate` | « Ton abonnement Miff+ est terminé. Ce qui dépasse la formule gratuite sera supprimé prochainement, en commençant par les plus récents. Si tu reprends Miff+ avant, rien n'est supprimé. » | "Your Miff+ subscription has ended. Whatever goes beyond the free plan will be deleted soon, starting with the most recent. If you resume Miff+ before then, nothing is deleted." |
| `prem_fin_keep_title` | « Ce que tu gardes » | "What you keep" |
| `prem_fin_miffs_title` | « Miffs concernées » | "Miffs affected" |
| `prem_fin_row_created` (pluriel sur les autres membres) | « Créée par toi : supprimée, ses {n} autres membres n'y auront plus accès » | "Created by you: deleted, its {n} other members will no longer have access" |
| `prem_fin_row_created_alone` | « Créée par toi : supprimée » | "Created by you: deleted" |
| `prem_fin_row_joined` | « Rejointe : tu la quitteras, rien n'est supprimé pour les autres » | "Joined: you'll leave it, nothing is deleted for the others" |
| `prem_fin_row_places` (pluriel) | « {n} lieu de confiance » | "{n} trusted place" |
| `prem_fin_places_title` | « Lieux de confiance concernés » | "Trusted places affected" |
| `prem_fin_danger_row` | « Zone de danger : fait partie de Miff+ » | "Danger zone: part of Miff+" |
| `prem_fin_cta_stay` | « Rester sur Miff+ » | "Stay on Miff+" |
| `prem_fin_cta_stay_hint` | « Cela ouvre la page de ton abonnement : tu pourras y réactiver le renouvellement. » | "This opens your subscription page, where you can turn renewal back on." |
| `prem_fin_cta_payment` | « Mettre à jour mon paiement » | "Update my payment" |
| `prem_fin_cta_resume` | « Reprendre Miff+ » (clé existante `settings_subscription_resume` à réutiliser) | "Resume Miff+" |
| `prem_fin_manual_note` | « Cet accès a été accordé par l'équipe Miff. » (réutiliser le texte existant de l'écran Abonnement) | "This access was granted by the Miff team." |
| `prem_fin_empty` | « Rien ne sera supprimé : ce que tu as rentre dans la formule gratuite. » | "Nothing will be deleted: what you have fits in the free plan." |
| `prem_fin_cached` | « Dernières informations connues » | "Last known information" |
| `prem_fin_unavailable` | « Impossible de lire cette liste pour le moment. Réessaie dans un instant. » | "We can't read this list right now. Please try again in a moment." |

Titre de l'écran : la demande du PM disait « Ce que tu perds » ; j'ai retenu « Ce qui sera supprimé », plus exact et moins personnel (Q8).

---

## 9. Cas limites et cohérences

1. **Plusieurs appareils** : l'état vient du serveur, le calcul est local sur chacun ; la **fermeture** de la bannière est **par appareil** (acceptée).
2. **Hors connexion** : voir §7 ; le bouton du store exige le réseau (le store le dit).
3. **Une alerte « Je suis en danger » en cours** dans une Miff à supprimer (ou de `U` dans une Miff à quitter) : **suppression reportée au lendemain**, jamais effacée par une suppression automatique ; l'alerte dure au plus environ 7 jours.
4. **Miffs rejointes en excédent** : `U` est retiré (fiche, statut, photo, position, alerte, demandes de lieu et compteur), **le code n'est pas renouvelé** (QM16) ; message existant « Tu ne fais plus partie de la Miff « X » » à l'ouverture suivante.
5. **Membres d'une Miff supprimée** : message d'accès perdu existant, **sans mot d'argent ni reproche**, à leur ouverture suivante. Leur **index d'appartenance reste** : leur app le nettoie (E7) ; tant qu'ils n'ont pas ouvert l'app, un membre gratuit ne peut pas rejoindre une autre Miff (limite existante, `data-model.md` §6 b).
6. **Compte du créateur ≠ compte qui paie** : l'abonnement est celui **du compte** ; un membre abonné ne couvre pas la Miff d'un créateur dont l'abonnement s'arrête ; pas de transfert (QM1). **Risque R1.**
7. **Plusieurs Miffs et lieux** : aucune limite de nombre dans l'écran (liste défilante) ; le serveur traite **10 Miffs au plus par exécution** (le reste le lendemain).
8. **Réabonnement pendant l'exécution** : chaque Miff est **re-vérifiée** avant sa suppression ; ce qui est déjà supprimé ne revient pas.
9. **Suppression de compte** pendant la période : AUTH-5 s'applique comme aujourd'hui.
10. **Personne ne rouvre l'app** : la suppression a lieu quand même (le serveur ne dépend d'aucune ouverture) : c'est le **risque n°1**, borné par le délai de courtoisie et la bannière (§14).
11. **Notification de fin non reçue du store** : le document garde `active` avec une date passée ; **le serveur ne supprime pas** (il exige `expired` ou `revoked`) ; la prochaine synchronisation à l'ouverture de l'app corrige. Échec « sûr » : jamais de suppression à tort.
12. **Paywall périodique** : un compte en **fin confirmée** voit à la fois la bannière et, selon la règle, le paywall toutes les 10 ouvertures. **Règle** : le paywall périodique **n'apparaît pas dans une session où la bannière a été affichée** (il attend la session suivante) ; aucune modification des règles du paywall par ailleurs.
13. **Section Abonnement** : **inchangée** ; ses phrases restent vraies (« Tu gardes tout jusqu'à cette date », « Ton abonnement Miff+ est terminé. Tu peux le reprendre quand tu veux »). **Bannière Réglages (SET-BANNER)** : **[À vérifier sur `origin/main`]** ; règle : aucun doublon d'information, mêmes mots pour les mêmes choses, une seule bannière visible par écran.
14. **Limite connue (règles)** : la formule gratuite n'est pas **imposée par les règles** après la fin tant que la suppression n'a pas eu lieu, et les identifiants de lieu `p1` à `p3` ne seront pas ré-attribués aux lieux gardés (identifiants libres) : un compte gratuit pourrait, avec un client modifié, créer 3 lieux de plus. Le client le bloque ; même limite que les autres limites freemium (`data-model.md` §6) ; à rouvrir si un abus est constaté.
15. **Fuseaux horaires** : le serveur décide à l'instant UTC ; l'app affiche la date locale « à partir du » (jamais plus tôt que la décision).

---

## 10. Critères d'acceptation (testables)

**Environnement** : serveur testé à l'**émulateur avec horloge simulée** ; apps testées avec un **Miff+ accordé à la main** dont on fait passer `expiresAt` dans le futur proche puis dans le passé ; les états `grace` et `on_hold` se testent à l'émulateur côté serveur et par achat de test du store (SRV-8) sur téléphone.

### Backend (PREM-FIN2-B)
- [ ] **FB1** Les **cas de test communs** (§4, au moins 12) passent sur le serveur ; le même fichier est consommé par les tests Android et iOS.
- [ ] **FB2** Éligibilité (§5) : aucune suppression pour `trial`, `active`, `canceled`, `grace`, `on_hold`, ni pour une source store à `active` avec date passée sans `expired`/`revoked` ; suppression pour `expired`, `revoked`, `manual` passé, **après 7 jours** (horloge simulée) ; **0 jour** supprime à la fin.
- [ ] **FB3** Un compte **sans document `entitlements`** n'est jamais touché ; un compte sans excédent n'écrit rien.
- [ ] **FB4** Miff créée en excédent : tous ses documents sont supprimés (membres, statuts, photos, positions, alertes, demandes de lieu et compteur, lieux, code, métadonnées), **pierre tombale** créée, **index d'appartenance des membres conservés** ; l'opération est **reprenable** après interruption ; la Miff gardée n'est **pas touchée**.
- [ ] **FB5** Lieux en excédent de la Miff gardée (dont les zones de danger) supprimés ; les 3 plus anciens restent.
- [ ] **FB6** Miff rejointe en excédent : la personne est retirée (liste du §9.4), code non renouvelé, index conservé, autres membres intacts (liste du §9, point 4).
- [ ] **FB7** Un droit rétabli **avant ou pendant** l'exécution annule ce qui n'est pas encore supprimé (relecture avant chaque Miff).
- [ ] **FB8** Une alerte non expirée reporte la suppression au lendemain et n'est jamais effacée avant son expiration.
- [ ] **FB9** Travail borné : 10 Miffs et environ 45 s par exécution ; test à 11 Miffs : le reste est traité le lendemain.
- [ ] **FB10** Le garde-fou (`options.ts` et `garde-couts.test.mjs`) autorise `scheduleTrigger` **pour cette seule fonction** ; le test **échoue** si une autre devient planifiée ; compte de service **dédié, sans clé ni secret**, rôles minimaux ; aucune fonction appelable ajoutée ; **aucune règle Firestore modifiée** (lots existants : non-régression `09-rule-reads`).
- [ ] **FB11** Journaux à **codes fixes** : jamais d'identifiant de compte, de Miff, de nom ni de lieu (test automatisé).
- [ ] **FB12** Coût mesuré à l'émulateur et reporté dans la PR ; `deploiement-functions.md` à jour (activation de Cloud Scheduler, identité qui invoque, compte de service, retour arrière).

### Android (PREM-FIN2-A) et iOS (PREM-FIN2-I) : mêmes critères
- [ ] **FA1** Calcul local = cas de test communs ; constantes nommées `FREE_MIFFS`, `FREE_PLACES`, `BANNER_WINDOW_DAYS` (30), `BANNER_REAPPEAR_DAYS` (7).
- [ ] **FA2** Chaque ligne du tableau §5 et chaque condition du §7 a un test : annulé à 20 jours : bannière « date » ; annulé à 200 jours : rien ; grâce : rien ; `on_hold` : « paiement » ; fin confirmée : « terminé » avec date, sans date si passée ; aucun excédent : rien ; état inconnu : rien.
- [ ] **FA3** La bannière est sur le **Feed et le Profil seulement**, **sous** une alerte danger, jamais empilée avec une autre bannière, sans pastille ni rouge.
- [ ] **FA4** Fermable ; revient après 7 jours ou si phase, date de fin ou liste changent ; stockage local effacé à la déconnexion et à la suppression de compte.
- [ ] **FA5** L'écran liste **exactement** ce que le calcul désigne (Miffs avec « Créée / Rejointe », nombre de lieux, nombre d'autres membres ; lieux nommés ; zones de danger) ; il ne propose **aucun choix**.
- [ ] **FA6** Le bouton mène à la bonne destination selon la phase (§6.2) ; aucune offre d'achat pour un compte déjà abonné ; accès manuel : aucun bouton.
- [ ] **FA7** États : vide (`prem_fin_empty`), indisponible avec « Réessayer », hors connexion avec dernières informations ; aucune erreur brute.
- [ ] **FA8** Textes FR et EN, **clés identiques** sur les deux plateformes, aucun texte en dur, **test automatisé** sans mot interdit ni point d'exclamation, nombres en paramètres.
- [ ] **FA9** Accessibilité : texte agrandi sans chevauchement (grande police), zones tactiles 48 dp / 44 pt, lecteur d'écran (bannière lue avec son action, croix étiquetée « Fermer », focus rendu à la fermeture).
- [ ] **FA10** **Aucun nouvel événement Analytics** ; aucun nom de Miff ni de lieu dans les journaux ou rapports de plantage.
- [ ] **FA11** Paywall périodique : pas d'affichage dans une session où la bannière a été montrée ; après la suppression : aucune bannière, messages d'accès perdu existants.
- [ ] **FA12** Android : test sur l'OPPO Find X5 Lite ; iOS : TestFlight sur l'iPhone 11 Pro ; CHANGELOG et README à jour ; écarts avec les maquettes listés dans la PR.

### Recette du PM
- [ ] **P1** Compte testeur Miff+ manuel, 2 Miffs et 5 lieux, fin dans 10 jours : la bannière s'affiche sur le Feed et le Profil ; l'écran liste ce qui sera supprimé ; fermer puis rouvrir l'app : elle revient selon la règle.
- [ ] **P2** Passer la fin dans le passé : variante « terminé » avec la date ; **reprendre Miff+ avant la date** : plus de bannière, rien supprimé.
- [ ] **P3** Laisser passer la date (horloge d'émulateur ou délai raccourci en test) : la Miff la plus récente et les lieux en trop sont supprimés ; un second compte (membre) voit le message d'accès perdu, sans mot d'argent.
- [ ] **P4** Console Firebase : fonction et planificateur conformes ; journaux sans donnée personnelle ; facture à 0 € ou quelques centimes.
- [ ] **P5** Relire chaque texte à voix haute : « est-ce que je dirais cela à un proche inquiet ? »

---

## 11. Découpage, ordre, coût

| PR | Contenu | Prérequis |
|---|---|---|
| **PREM-FIN2-0** (docs) | Ce ticket ; encart « REMPLACÉ » dans `prem-fin.md` | Validation PM |
| **PREM-FIN2-B** (backend) | **1 fonction planifiée quotidienne** `purgerExcedents` (compte de service dédié, sans clé) ; calcul du §4 et **cas de test communs** (`docs/contracts/` : emplacement à fixer par `backend-data`) ; suppression d'une Miff et départ d'une Miff côté serveur, **reprenables** ; modification du garde-fou de coût pour cette seule fonction ; `data-model.md` §6 (remplacer « non appliqué » par la règle) et §10 ; `deploiement-functions.md` | Peut se faire avant ou après SRV-7 (lit `state` si présent, sinon `manual` seulement) ; **déploiement par le PM sur « oui »** |
| **PREM-FIN2-A** (Android) | Calcul local, bannière (Feed, Profil), écran, boutons, textes FR et EN, lecture de la date de fin d'un accès manuel terminé (E3) | Maquettes (§12) ; calcul et bannière **testables sans** PREM-FIN2-B déployé |
| **PREM-FIN2-I** (iOS) | Mêmes livrables | PREM-FIN2-A (parité) ; TestFlight |
| **Vague légale** | Voir §13 | Décision du PM du 2026-11-26 : une seule vague |

**Ordre** : B en parallèle de A, puis I. **Gate d'ouverture des achats publics** (hérité de `premium-achat-reel.md` §9.3, R11) : **pas d'achat public** (production Google Play et App Store) tant que B (déployé), A et I (publiés) ne sont pas livrés : la première fin d'un abonnement mensuel tombe un mois après le premier achat. Process habituel : revue de code en contexte neuf et revue de sécurité, QA, recette PM, fusion par Claude sur « oui » explicite ; **déploiement des fonctions : le PM, sur « oui »**.

**Coût** (hypothèses **non mesurées** de l'ancien §10.2 : 1 000 abonnés, 50 fins par mois, 1,5 Miff en excédent de 15 membres) :

| Option | Coût mensuel estimé | Limite |
|---|---|---|
| **A. Une fonction planifiée par jour (recommandée)** | Invocations gratuites ; Cloud Scheduler : **0 $** (3 tâches gratuites par compte de facturation) ou **0,10 $** au-delà ; Firestore : environ **0,002 $** (6 500 lectures, 8 000 suppressions) | Signal de bascule : retard de suppression > 2 jours ou facture Blaze > 5 €/mois (seuil existant). **À vérifier par le PM : le compte de facturation est peut-être partagé avec Ghostrun** |
| B. Sans planificateur (suppression sur écriture de l'abonnement + à l'ouverture de l'app) | 0 $ | **Impossible avec un délai de courtoisie** et **ne détecte pas** la fin d'un accès manuel ni une notification perdue ; repli seulement |
| C. Suppression par le téléphone du créateur | 0 $ | **Écartée** : ne retire pas les membres des Miffs rejointes, dépend d'un seul téléphone |

---

## 12. Maquettes à fournir à l'agent `design-system` (règle du 2026-10-28 : export PNG par le PM dans `design/exports/prem-fin-v2/`)

Pour chaque écran : **clair et sombre si le design system les distingue**, **grande police (200 %)**, **lecteur d'écran** (ordre de lecture).

1. **Bannière sur le Feed** : variantes `date`, `paiement`, `terminé` (avec et sans date), phrase sur 2 et 3 lignes, croix de fermeture, position par rapport à la bulle du Feed, à la carte d'alerte danger (qui prime) et au compte à rebours orange.
2. **Bannière sur le Profil** : mêmes variantes ; position par rapport au bloc « compte à rebours orange » (premier bloc), au carrousel « Mes Miffs ».
3. **Écran « Ce qui sera supprimé »** : 4 phases d'introduction (date, paiement, terminé avec date, terminé sans date) ; bloc « Ce que tu gardes » ; liste des Miffs (créée avec autres membres, créée seule, rejointe) ; liste de lieux et zone de danger ; **bouton fixe en bas** et sa ligne d'aide ; variante **accès manuel sans bouton** ; **liste très longue** (défilement).
4. **États** : vide, indisponible avec « Réessayer », hors connexion avec « Dernières informations connues », chargement.

**Réutilisable de `design/exports/prem-fin/`** (**je n'ai pas pu ouvrir ce dossier**, absent de mon dossier local ; ce qui suit est déduit de la liste d'écrans de l'ancien ticket §12, **à confirmer par l'agent design**) : la **carte de préavis** (écran 1 de l'ancien ticket) est la base des **bannières** si elle est fermable ; la **liste de Miffs du pas 1** de « Ce que tu gardes » inspire la liste de l'écran 3 **sans cases à cocher** ; la **section de l'écran Abonnement** n'est pas concernée. **Non réutilisable** : feuille de premier affichage de la veille, carte « veille », bandeau membres et étiquettes « En veille », choix des lieux à cocher, récapitulatif, écran « La veille est terminée ». Précédent visuel d'une bannière du Feed : `design/exports/alerte-danger/05-feed-banniere-terminer-l-alerte.png`. Si les maquettes ne sont pas fournies : le dev **propose** les écrans, les liste et les justifie dans la PR (règle du 2026-10-28).

---

## 13. Textes légaux : rien n'est modifié ici ; à ranger dans la vague légale unique (`docs/legal/README.md`, décision du 2026-11-26)

**CGU art. 9 publiée (E8) : pas de contradiction** avec la suppression à la fin ni avec « les derniers ajoutés d'abord » ; le délai de 30 jours de l'ancien ticket n'a **jamais** été publié, donc rien à retirer. À préciser dans la vague :
1. **Quand** : à la **fin confirmée par le store** (pas pendant la période de grâce ni la suspension de paiement), **après un délai de courtoisie de 7 jours** (valeur à reprendre de Q1) ; le remboursement est traité comme la fin ; la reprise de Miff+ avant la suppression annule la suppression.
2. **Miffs rejointes** : la personne **quitte** la Miff (elle n'est pas « supprimée » pour les autres) ; **Miffs créées** : supprimées **pour tous leurs membres**, qui perdent l'accès.
3. **Garde-fou** : aucune suppression si un message « Je suis en danger » est en cours (report) ; la suppression est faite par le serveur, l'app peut être fermée ; la bannière de l'app **n'est pas** une garantie de préavis (notifications push : aucune).
4. **Politique de confidentialité** : suppression des données liées dans les jours qui suivent la fin ; sauvegardes et journaux : mêmes durées que la suppression de Miff existante.
5. **Registre des risques** (`README.md` §4, risques J19 et J20) : ajouter « suppression automatique sans notification push » (risque n°1 ci-dessous) et « Miff créée supprimée parce que sa plus ancienne appartenance est une Miff rejointe » (Q2) comme **risques assumés**, jamais comme « à valider ».
6. **Fiches des stores** (`release-manager`) : décrire la fin d'abonnement sans promesse non livrée.
Aucun texte ne doit prétendre avoir été relu par un juriste.

---

## 14. Risques

| # | Risque | Parade |
|---|---|---|
| **R1** | **Suppression « par surprise »** : aucune notification push ; personne n'ouvre l'app ; fin sans annulation (carte expirée) ou remboursement | Fin **confirmée** seulement ; jamais pendant grâce ou suspension ; **délai de courtoisie de 7 jours** ; bannière dès 30 jours avant une annulation, pendant la suspension et après la fin ; alerte danger prioritaire ; **risque assumé** par le PM (à rouvrir : notification unique à la fin) |
| **R2** | Un cercle disparaît alors que des proches paient (créateur ≠ payeur, pas de transfert, QM1) | Dit sobrement dans l'écran (nombre d'autres membres) ; **risque assumé** |
| **R3** | La fonction supprime à tort (compte de service qui ignore les règles) | Aucun appel client, aucune entrée désignant une cible ; relecture de l'abonnement et du créateur avant chaque suppression ; seules les Miffs **créées par ce compte** sont supprimées ; compte dédié sans clé ; revue de sécurité |
| **R4** | Écart entre la liste montrée et ce que le serveur supprime | Même règle, cas de test communs, recalcul serveur ; l'écran dit « d'après tes données actuelles » ; ajouter un lieu après avoir vu la liste peut la changer |
| **R5** | Retard ou échec de la fonction planifiée (suppression retardée, jamais avancée) | Idempotence, reprise le lendemain, signal « retard > 2 jours » ; quota Cloud Scheduler à vérifier |
| **R6** | Application ancienne sans bannière | Gate : pas d'achat public avant la publication des clients |
| **R7** | Textes légaux non relus | Décision du 2026-10-23, risque assumé |
| **R8** | Un accès resté `active` avec une date passée, **jamais confirmé par le store** (notification perdue, état inconnu), n'est **jamais purgé** (§9, point 11) | Échec « sûr » : rien n'est supprimé à tort ; **risque assumé** (revue de la PR #336, M9) ; la synchronisation à l'ouverture de l'app corrige l'état |
| **R9** | À l'allumage, les **comptes de test** (achats de test des stores, accès manuels) dont la fin date de 7 à 21 jours voient leurs Miffs en trop supprimées | Interrupteur `purgeExcedents` éteint par défaut, exécution à blanc d'abord, avertissement au §13.5 de `deploiement-functions.md` (revue I3) |

---

## 15. Décisions par défaut (elles s'appliquent tant que le PM ne les conteste pas)

| # | Sujet | Défaut | Justification |
|---|---|---|---|
| D1 | Quand supprimer | À la **fin confirmée par le store** + **7 jours** ; jamais en grâce, suspension ni annulé encore actif | Évite de supprimer à cause d'une carte expirée ; laisse une chance après un remboursement ou une fin sans préavis |
| D2 | Remboursement | Même traitement que l'expiration (Q3) ; annulé avant suppression = rien supprimé | Cohérent avec la décision du 2026-11-12 |
| D3 | Qui supprime | Le **serveur**, 1 fonction planifiée quotidienne | L'app peut être fermée ; coût 0 à 0,10 $ par mois |
| D4 | Calcul avant la fin | **Local** + cas de test communs ; serveur recalcule | Pas de document serveur à tenir à jour ; parité prouvée |
| D5 | Fenêtre de la bannière avant la fin | **30 jours** (annulé et manuel) | Pas d'inquiétude pendant des mois |
| D6 | Fermeture | Retour après 7 jours ou si la situation change ; par appareil | Pèse le risque R1 contre l'agacement |
| D7 | Miff gardée | La plus **ancienne appartenance** (créée ou rejointe) ; lieux : 3 plus anciens | Règle du PM (« plus récents supprimés d'abord ») prise littéralement |
| D8 | Miffs rejointes en excédent | La personne en est **retirée** ; rien de supprimé pour les autres | Un partage ne se rétablit pas sans nouveau consentement |
| D9 | Index d'appartenance des membres | **Conservés** par le serveur | Permet le message d'accès perdu existant (E7) |
| D10 | Alerte danger en cours | **Report** de la suppression au lendemain | Une fonction de sécurité n'est jamais effacée automatiquement |
| D11 | Après la suppression | Aucune bannière ; messages existants ; **pas de récapitulatif dédié** | Moins de chantier ; à rouvrir (Q6) |
| D12 | Accès manuel | Même parcours, **sans bouton** | Testeurs ; le PM prolonge à la main |
| D13 | Analytics | **Aucun** nouvel événement | Moment sensible |
| D14 | Compte jamais Miff+ | Jamais touché | Évite de supprimer par un cas inattendu |

---

## 16. Questions ouvertes pour le PM (par ordre d'importance)

1. **Q1. Délai de courtoisie.** Ta demande dit « à la fin de l'abonnement ». Je propose **7 jours après la fin confirmée** (une constante) pour ne jamais supprimer « par surprise » après un remboursement ou une fin sans annulation. **0** donne la suppression à la fin, sans bannière « terminé ». Quel choix ?
2. **Q2. La plus ancienne Miff gagne, même rejointe.** Si une personne a rejoint une Miff avant d'en créer une, c'est **la Miff créée (avec ses proches) qui est supprimée** et la rejointe qui reste. C'est la lecture littérale de ta règle. Alternative : **protéger d'abord les Miffs créées**. Ce risque est-il assumé ?
3. **Q3. Bannière pendant la suspension de paiement ?** Je propose oui (phrase « si ton paiement ne passe pas ») et **non pendant la période de grâce** (accès intact, le message existant suffit).
4. **Q4. Fenêtre avant la fin : 30 jours** (défaut) ou dès l'annulation (peut durer des mois pour un annuel) ?
5. **Q5. Fermeture :** retour après **7 jours**, ou plus tôt si la situation change : confirmé ?
6. **Q6. Après la suppression**, un récapitulatif pour la personne (« ces éléments ont été supprimés ») ? Défaut : **non** ; elle voit les messages existants, qui disent « tu n'as plus accès » sans expliquer pourquoi. Un récapitulatif demande un document serveur de plus.
7. **Q7. Accès manuel :** pas de bouton (testeurs) : OK ?
8. **Q8. Titre de l'écran :** « Ce qui sera supprimé » (retenu) ou « Ce que tu perds » ?
9. **Q9. Cloud Scheduler :** combien de tâches planifiées existent déjà sur le compte de facturation (partagé avec Ghostrun ?) ; au pire 0,10 $ par mois.
10. **Q10. Vague légale :** les points du §13 entrent dans la vague unique ; je ne modifie rien maintenant.
11. **Q11. `SET-BANNER` (PR #332)** : je n'ai pas pu le lire ; la cohérence (aucun doublon dans les Réglages) est à confirmer à la revue.

---

## 17. Ce qui reste et ce qui disparaît par rapport à `prem-fin.md`

| Élément | v2 |
|---|---|
| Calcul de l'ensemble conservé (§6.1) | **Repris**, sans choix, sans `choice` |
| Suppression d'une Miff en cascade (§4.7, §9) | **Reprise**, côté serveur ; index des membres **conservés** (changement) |
| Sécurité (§11) | **Reprise**, simplifiée : aucun appel client |
| Fonction planifiée quotidienne + garde-fou modifié (§10.1) | **Reprise** ; 1 fonction au lieu de 6 ; 1 compte de service au lieu de 2 |
| Coût, options chiffrées (§10.2) | **Repris** |
| Veille de 30 jours, `meta/dormancy`, `downgrades`, `planned` / `dormant` / `done` | **Supprimés** |
| Écran « Ce que tu gardes » en 3 pas, cases à cocher, `choisirCeQueJeGarde` | **Supprimés** |
| Bandeau côté membres, statuts « en pause », étiquettes « En veille », « Prévenir mes proches » | **Supprimés** |
| Fonctions appelables (évaluer, choisir, marquer vue), limitation d'appels | **Supprimées** |
| Règles Firestore nouvelles (§9.3) | **Aucune** |
| Garde-fous D2 (7 jours après vue du message, butoir 90 jours) et D3 (horloge suspendue) | **Remplacés** par : fin confirmée seulement + 7 jours + jamais en suspension |
| Retrait du code d'invitation en veille, réimposition | **Supprimé** |
| Préavis à 30 jours en carte fermable | **Repris sous forme de bannière** (Feed et Profil) |

*Ce document ne modifie ni le code, ni les règles, ni Notion, ni les textes légaux publiés, et ne prétend à aucune relecture juridique (décision du PM du 2026-10-23).*
