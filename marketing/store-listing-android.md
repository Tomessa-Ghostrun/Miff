# Fiche Google Play (Android) : textes, captures, déclarations

**Statut : proposition de l'agent `aso-marketing`, mise à jour le 2026-12-01, à valider par le PM. Rien n'est publié, rien n'est saisi dans la Play Console, aucun compte créé, aucun paiement.** Le PM saisit lui-même tout ce qui est ici (aucun agent ne se connecte à la console). Langue principale : français. Langue de repli : anglais.

**Mise à jour du 2026-12-02 (décisions du PM, PR #335)** : (1) public tout âge : **toutes les tranches d'âge cochées** dans la console (§8.3, risque assumé) ; (2) `ALERT_DANGER` **allumé** en production : annexe A intégrée aux descriptions, déclarations alignées (§8.4, §8.8) ; (3) **Miff+ et zones de danger ne sont plus cités** dans les descriptions, notes de version, brouillons ni captures ; (4) contact public provisoire et statut « trader » : recommandation conservée ; (5) la vague légale avant la mise en production reste une **dépendance** (l'app d'abord) ; (6) autres questions : mes recommandations appliquées (§10). Les comptes de caractères ci-dessous sont recalculés.

**Ce fichier remplace la version du 2026-11-07**, devenue fausse sur plusieurs points : Miff+ est maintenant réellement vendu (achat validé sur Android le 2026-12-01), les notifications « {Prénom} a donné des nouvelles » existent, la photo peut porter une description facultative (140 caractères), les apps existent en 6 langues, le compte développeur est exempté du test fermé de 12 testeurs. L'ancienne section « 12 testeurs / 14 jours » est supprimée (elle ne s'applique plus, voir §1.3). L'ancien texte reste dans l'historique Git.

**Limites de ce travail (à connaître)**
- Je n'avais **pas d'outil shell** : pas de `git fetch`, pas de branche, pas de commit. J'ai lu les fichiers du dossier de travail `.claude/worktrees/agent-acb9a1d27f7c0ad9c`, dont l'état affiché au démarrage était `148e6547` (fusion de la PR #329, 2026-11-28) ; **il peut être en retard sur `origin/main`**. Les fichiers sont **laissés non commités** : le PM ou l'agent appelant fait la branche `marketing/fiche-google-play` et la PR.
- Comptes de caractères : mesurés par expression régulière sur des copies des textes (un caractère Unicode = 1, retours à la ligne comptés pour 1). **La Play Console fait foi** : recompter au collage.
- Aucun volume de recherche n'est donné ni inventé. Les règles Google ci-dessous ont été **lues sur les pages officielles le 2026-12-01** (liens en §5.4). Les noms de menus de la Play Console sont **écrits de mémoire** et peuvent avoir changé : cherche le mot-clé en gras ou la barre de recherche de la console.
- Aucun texte n'a été relu par un juriste, ni par un locuteur natif (traductions es/it/pt/de : « brouillon non relu »).

---

## 1. Ce que la fiche peut affirmer (recoupé le 2026-12-01)

### 1.1 Faits produits pris en compte

| Sujet | Ce que la fiche dit | Source / état |
|---|---|---|
| Promesse | Savoir que ses proches vont bien, sans les déranger ; réassurance consentie | `positioning.md` ; `CLAUDE.md` |
| Gratuit | **1 Miff à la fois, 3 lieux de confiance** | Décision du PM du 2026-11-10 ; `PlaceLimits.FREE_PLACES` ; `paywall_feature_places_limit` |
| Miff+ | **NON cité** dans la fiche (ni description, ni notes de version, ni captures, ni zones de danger comme argument premium) : **décision du PM du 2026-12-02**. Seule la limite gratuite est dite, factuellement (« La version gratuite permet une Miff à la fois et 3 lieux de confiance ») | Décision du PM ; `docs/specs/paywall-premium.md` |
| Photo | Prise avec la caméra de Miff, **description facultative de 140 caractères**, publiée **avec son endroit**, visible 24 h ; copie possible par capture ou « Enregistrer cette photo » | `docs/tickets/description-update.md` ; chaînes `update_description_*` livrées ; `update-photo-declarations.md` |
| Notifications | Facultatives (une notification quand un proche donne des nouvelles, rappels du téléphone) ; **ne pas écrire « alertes automatiques »** | Manifeste (`POST_NOTIFICATIONS`) ; fonction `notifierUpdate` déployée ; décision de la fiche : phrase sobre |
| Localisation | « Toujours » + précise **obligatoire** ; dernière position connue + heure, **aucun historique sur les serveurs** ; seuls les membres qui partagent aussi la voient | `google-play-localisation-arriere-plan.md` §5 ; chaîne `permission_location_disclosure` (identique à la phrase de la fiche) |
| Journal du temps (Profil) | **Non cité** dans la fiche (local au téléphone, inutile, mot « historique » à éviter) ; mais la ligne « Pour toi seul(e) » est dans la divulgation de l'app | `journal-local-temps-declarations.md` §3 et §5 |
| Alerte « Je suis en danger » | **Citée sobrement** (paragraphe en fin de description, avec « Miff n'est pas un service d'urgence ») : **décision du PM du 2026-12-02 : `ALERT_DANGER` sera ALLUMÉ en production** (il est éteint dans `build.gradle.kts` par défaut : le build de production doit le forcer, voir §9 étape 3). Jamais en titre, ni en description courte, ni en capture principale | Annexe A ; `alerte-danger-declarations-stores.md` |
| Langues | français, anglais, espagnol, italien, portugais, allemand (textes légaux : FR + EN seulement) | Décisions du PM 2026-11-18 |
| Compte supprimable dans l'app | Oui (Réglages) ; la suppression **ne résilie pas** l'abonnement (décision du PM du 2026-11-21 : pas de rappel) | `premium-achat-reel.md` §9.5 |

### 1.2 Règles Google à tenir (lues le 2026-12-01)
- Titre ≤ 30 caractères ; pas d'émojis ; pas de majuscules abusives ; **pas de mots d'offre dans le titre** (« Free », « No Ads » : page « Best practice for your store listing ») ; pas de classement, pas de prix ni d'offre promotionnelle (« 10% off », « free for limited time only ») ; pas de superlatif (« #1 », « Popular »).
- Description : fidèle à l'app, **sans répéter la description courte**, sans listes de mots-clés, sans témoignage anonyme, sans comparaison avec d'autres apps ni « best ».
- Captures et vidéo : reflètent l'expérience réelle.
- **Miff+ (décision du PM du 2026-12-02)** : **non cité** dans la fiche. Aucun prix, aucun pourcentage, aucun « essai gratuit ». Google Play affiche lui-même « Achats intégrés » et la page de l'abonnement ; je n'ai pas lu de règle qui exige de citer un abonnement facultatif dans la description. **Risque connu, assumé par la décision** : la phrase « supprimer ton compte ne résilie pas l'abonnement » (mitigation du risque assumé du 2026-11-21) disparaît de la fiche ; elle n'est plus qu'à l'écran de l'abonnement et dans le store.
- « Aucune publicité » est autorisé dans la description (jamais dans le titre).

### 1.3 Test fermé de 12 testeurs : ne s'applique pas
Page Google « Test requirements for new personal developer accounts » (réponse 14151465, lue le 2026-11-07) : la règle vise les comptes personnels **créés après le 13 novembre 2023**. Constat du PM le 2026-12-01 (mémoire du projet) : compte créé vers le 27/04/2023, et l'onglet Production propose « Create new release » sans exiger de test. **Le PM a confirmé l'accès à la production.** La piste fermée « Miff Beta » (0.59.0) et la piste interne (0.61.2) existent déjà ; rien d'autre à faire pour ce point. (Je n'ai pas relu la page Google aujourd'hui.)

---

## 2. Textes en français (langue principale)

### 2.1 Titre, description courte (comptes vérifiés)

| Champ Play Console | Texte | Caractères |
|---|---|---|
| **Nom de l'application** | Miff - Cercle de confiance | 26 / 30 |
| **Description courte** | Des nouvelles de tes proches, sans les déranger. Partage consenti et révocable. | 79 / 80 |

**Variantes de titre** (une à la fois si le PM veut tester, voir §5.3) :

| # | Titre | Caractères |
|---|---|---|
| T-FR-2 | Miff : cercle de confiance | 26 |
| T-FR-3 | Miff - Nouvelles de proches | 27 |

**Variantes de description courte** :

| # | Texte | Caractères |
|---|---|---|
| S-FR-2 | Sache que tes proches vont bien, sans les déranger. Toi, tu gardes la main. | 75 |
| S-FR-3 | Arrivée, départ : ton cercle a des nouvelles, sans message à écrire. | 68 |

Avec S-FR-2, la première phrase de la description longue (« Miff, c'est savoir que tes proches vont bien, sans les déranger. ») répète presque la courte : Google déconseille de répéter la courte dans la longue. **Recommandation : garder la description courte principale (79) avec la description longue ci-dessous.**

### 2.2 Description longue (FR) : 3 525 à 3 549 caractères sur 4 000 (recomptée le 2026-12-02, sans Miff+, avec l'alerte)

La première puce de « TU GARDES LA MAIN » est **la phrase de divulgation exigée par Google** (`google-play-localisation-arriere-plan.md` §5), **mot pour mot** : ne pas la modifier sans prévenir `release-manager`.

```
Miff, c'est savoir que tes proches vont bien, sans les déranger.

Plus besoin de demander « tu es bien arrivé(e) ? » ni d'y répondre : chacun vit sa journée, et ton cercle de confiance a des nouvelles quand il en a besoin.

COMMENT ÇA MARCHE

1. Crée ou rejoins une Miff
Une Miff, c'est ton cercle de confiance : famille, amis, couple... Tu la crées et tu partages son code secret, ou tu rejoins celle d'un proche avec le code qu'il ou elle te donne.

2. Choisis des lieux de confiance
La maison, l'école, le travail... Le créateur de la Miff définit les lieux, et les autres membres peuvent en demander un nouveau.

3. Les nouvelles arrivent toutes seules
Avec ton accord, ton téléphone repère quand tu arrives dans un lieu de confiance ou que tu en pars, même quand l'app est fermée. Ton cercle voit un statut tout simple, comme « À la maison », sans que tu aies rien à écrire.

4. Donne des nouvelles quand tu veux
Une photo prise sur le moment avec la caméra de Miff, avec une courte description si tu le souhaites. Elle est publiée avec l'endroit où tu l'as prise et reste visible 24 heures.

5. Un coup d'oeil, et c'est fait
Tu ouvres Miff, tu vois où en sont tes proches, tu refermes. Un bouton t'envoie, si tu en as envie, vers ton application habituelle pour écrire un message ou appeler.

TU GARDES LA MAIN

- Miff utilise la localisation de ton téléphone, y compris en arrière-plan et même quand l'app est fermée, pour repérer tes arrivées et tes départs des lieux de confiance et partager ton statut et ta dernière position connue avec les membres de ta Miff qui partagent aussi. Tu peux arrêter à tout moment.
- Cette autorisation (« Toujours », avec la position précise) est nécessaire au fonctionnement de Miff : sans elle, l'app ne peut pas être utilisée normalement. Miff t'explique à quoi elle sert avant que ton téléphone te la demande.
- Le partage avec chaque Miff est ton choix : il ne démarre qu'avec ton accord, et tu peux l'arrêter sans te justifier. Ton statut, ta photo et ta dernière position sont alors effacés.
- Ce que voit ton cercle : ton statut, ta dernière position connue avec l'heure de sa mesure et ta photo avec l'endroit où elle a été prise, mais seulement les membres de ta Miff qui partagent aussi leur position. Ce n'est pas un suivi en direct, et Miff ne garde aucun historique de tes trajets sur ses serveurs.
- Une photo n'est plus visible dans Miff après 24 heures. Un proche peut toutefois en garder une copie (capture d'écran, ou « Enregistrer cette photo » s'il le choisit).
- Les notifications sont facultatives. Aucune publicité, aucune revente de données.
- Tu peux supprimer ton compte depuis l'app.

POUR QUI ?

En famille, entre amis, en couple : le cercle que tu choisis, avec l'accord de chacun. Miff n'est pas fait pour suivre quelqu'un à son insu.

BON À SAVOIR

- La version gratuite permet une Miff à la fois et 3 lieux de confiance.
- La détection des arrivées et des départs dépend de ton téléphone et de ses réglages d'économie d'énergie : elle peut être en retard ou ne pas se produire. Un statut en retard ne veut pas dire qu'il y a un problème.
- Disponible en français, anglais, espagnol, italien, portugais et allemand.

Quand tu en as besoin, un geste volontaire (un maintien de 5 secondes) prévient les proches de ta Miff : c'est l'alerte « Je suis en danger », gratuite. Miff n'est pas un service d'urgence : il prévient tes proches, pas les secours. En cas de danger immédiat, appelle d'abord le 112.

Une question, une idée ? Écris-nous depuis les Réglages de l'app.
```

Pourquoi ces choix : (1) la divulgation est dans la liste de puces, visible ; (2) **Miff+ n'est pas cité** (décision du PM du 2026-12-02), seule la limite gratuite est dite dans « Bon à savoir » ; (3) le paragraphe de l'alerte est celui de l'annexe A, placé en fin de description, sans titre ; la puce « Miff n'est pas un service d'urgence » de « Bon à savoir » est retirée car le paragraphe de l'alerte la contient ; (4) la ligne « Un compte ne fonctionne que sur un téléphone à la fois » de la version précédente est **retirée** (l'application côté serveur n'est pas déployée : incohérence I6) ; (5) pas de mention des couleurs d'état du Feed ni du journal du temps. **L'alerte n'est décrite que si le build de production allume `ALERT_DANGER`** : sinon retirer ce paragraphe (Google, *Misleading Claims* : aucune fonction citée qui n'existe pas).

### 2.3 Notes de version (FR, 500 max, environ 430)

```
Première version de Miff.

- Crée ta Miff ou rejoins celle d'un proche avec son code secret.
- Choisis des lieux de confiance.
- Avec ton accord, tes arrivées et tes départs sont partagés avec ton cercle, sans rien faire.
- Publie une photo du moment quand tu veux (visible 24 heures).
- Un geste volontaire pour prévenir les proches de ta Miff (Miff n'est pas un service d'urgence).
- Disponible en 6 langues.

Une idée, un souci ? Écris-nous depuis les Réglages.
```

Entre 440 et 479 caractères sur 500 (mesuré le 2026-12-02).

---

## 3. Textes en anglais (langue de repli)

| Champ | Texte | Caractères |
|---|---|---|
| **App name** | Miff - Trusted Circle | 21 / 30 |
| **Short description** | News from loved ones, without bothering them. Sharing is your choice. | 69 / 80 |

Variantes de titre : « Miff: Circle of Trust » (21) ; « Miff - News from loved ones » (27). Variantes de description courte : « Know your loved ones are okay, without bothering them. You stay in control. » (75) ; « Arrivals and departures shared with your circle, with no message to write. » (74). Note : l'ancienne courte EN (75 caractères, « Consented, revocable sharing. ») était exacte ; la nouvelle est plus courte et plus simple, au choix du PM.

### Full description (EN) : 3 175 à 3 199 caractères sur 4 000 (recomptée le 2026-12-02, sans Miff+, avec l'alerte)

```
Miff is how you know your loved ones are okay, without bothering them.

No more asking "did you get there okay?" or having to answer: everyone lives their day, and your circle of trust has news when it needs it.

HOW IT WORKS

1. Create or join a Miff
A Miff is your circle of trust: family, friends, partner... You create one and share its secret code, or you join a loved one's Miff with the code they give you.

2. Choose trusted places
Home, school, work... The creator of the Miff sets the places, and the other members can ask for a new one.

3. News arrives by itself
With your agreement, your phone notices when you arrive at or leave a trusted place, even when the app is closed. Your circle sees a very simple status, like "At home", with nothing for you to write.

4. Share news whenever you like
A photo taken on the spot with Miff's camera, with a short description if you wish. It is published with the place where you took it and stays visible for 24 hours.

5. One glance, and done
You open Miff, you see how your loved ones are doing, you close it. A button takes you, if you feel like it, to your usual app to write or call.

YOU STAY IN CONTROL

- Miff uses your phone's location, including in the background and even when the app is closed, to detect your arrivals and departures at trusted places and to share your status and last known location with the members of your Miff who also share. You can stop at any time.
- This permission ("Always", with precise location) is needed for Miff to work: without it, the app cannot be used normally. Miff explains what it is for before your phone asks for it.
- Sharing with each Miff is your choice: it only starts with your agreement, and you can stop without having to explain yourself. Your status, your photo and your last known location are then erased.
- What your circle sees: your status, your last known location with the time it was measured, and your photo with the place where it was taken, but only the members of your Miff who also share their location. This is not live tracking, and Miff keeps no history of your trips on its servers.
- A photo is no longer visible in Miff after 24 hours. A loved one can still keep a copy (screenshot, or "Save this photo" if they choose to).
- Notifications are optional. No ads, no data resale.
- You can delete your account from the app.

WHO IS IT FOR?

Families, friends, couples: the circle you choose, with everyone's agreement. Miff is not made to follow someone without their knowledge.

GOOD TO KNOW

- The free version allows one Miff at a time and 3 trusted places.
- Detection of arrivals and departures depends on your phone and its battery-saving settings: it can be late or may not happen. A late status does not mean something is wrong.
- Available in French, English, Spanish, Italian, Portuguese and German.

When you need it, a deliberate gesture (a 5-second hold) lets the people of your Miff know: the "I'm in danger" alert, free of charge. Miff is not an emergency service: it lets your loved ones know, not the emergency services. If you are in immediate danger, call 112 first.

A question, an idea? Write to us from the app's Settings.
```

La phrase de divulgation (1re puce) est celle exigée par `google-play-localisation-arriere-plan.md` §5, mot pour mot.

### Release notes (EN)

```
First version of Miff.

- Create your Miff or join a loved one's with its secret code.
- Choose trusted places.
- With your agreement, your arrivals and departures are shared with your circle, with nothing to do.
- Publish a photo of the moment whenever you like (visible for 24 hours).
- A deliberate gesture to let the people of your Miff know (Miff is not an emergency service).
- Available in 6 languages.

An idea, a problem? Write to us from Settings.
```

---

## 4. es / it / pt / de : BROUILLON NON RELU (aucune relecture par un locuteur natif)

Seuls titre et description courte sont proposés (décision PM de traduction : tutoiement, pt-PT). Les descriptions longues se traduisent à partir de FR/EN **seulement si le PM valide la publication dans ces langues** (question Q6) ; sinon Google Play affiche la langue par défaut (français) ou l'anglais selon la configuration de la fiche. Les textes légaux n'existent qu'en FR et EN : l'URL de la politique reste unique.

| Langue | Titre | Car. | Description courte | Car. |
|---|---|---|---|---|
| es | Miff - Círculo de confianza | 27 | Noticias de tus seres queridos, sin molestarlos. Compartes solo lo que eliges. | 78 |
| it | Miff - Cerchia di fiducia | 25 | Notizie dai tuoi cari, senza disturbarli. Condividi solo ciò che scegli. | 72 |
| pt (PT) | Miff - Círculo de confiança | 27 | Notícias dos teus entes queridos, sem os incomodar. Partilhas só o que escolhes. | 80 |
| de | Miff - Vertrauenskreis | 21 | Neuigkeiten von deinen Liebsten, ohne zu stören. Du teilst nur, was du willst. | 78 |

Le texte pt est à la limite exacte (80/80) : au moindre doute, le raccourcir. Ces traductions doivent être relues par une personne qui parle la langue avant publication ; **ne jamais écrire qu'elles l'ont été** tant que ce n'est pas le cas.

---

## 5. Mots-clés et stratégie ASO (sans aucun volume inventé)

### 5.1 Ce qui est établi, ce qui ne l'est pas
- **Établi par Google** : limites (titre 30, courte 80, longue 4 000, comptées à l'identique en caractères pleine et demi-chasse), interdiction du bourrage de mots-clés, des mots d'offre dans le titre, de la répétition de la courte dans la longue (liens §5.4).
- **Non établi par Google** : quels champs sont indexés et avec quel poids. Une recherche web du 2026-12-01 ne remonte que des éditeurs d'outils d'ASO (non lus en entier, à prendre comme hypothèses) qui disent que le titre pèse le plus et que la description longue est indexée sur Google Play (contrairement à l'App Store) ; aucune ne donne de seuil chiffré de densité. **Je ne fais donc aucun calcul de densité et n'en déduis aucun volume.**
- `aso-keywords.md` (hypothèses H1 à H8, termes écartés, méthode gratuite) reste valable ; une mise à jour du 2026-12-01 y est ajoutée.

### 5.2 Stratégie retenue pour Google Play (justifiée)
1. **Titre** : « Miff - Cercle de confiance » porte le nom et le concept (terme du produit, besoin de relation). Pas de « gratuit », « sans pub », ni de mot de suivi.
2. **Description courte** : le bénéfice en langage de besoin (« des nouvelles de tes proches, sans les déranger »), pas d'outil (H1 de `aso-keywords.md`).
3. **Description longue** : les termes pertinents y figurent **dans des phrases naturelles**, sans liste (Google : « avoid keyword lists and repeated words ») :

| Terme (FR / EN) | Où il apparaît |
|---|---|
| proches / loved ones | titre court, intro, étapes, « Pour qui ? » |
| cercle de confiance / circle of trust | titre, intro, étape 1 |
| lieux de confiance / trusted places | étape 2, « Bon à savoir » |
| famille, amis, couple / family, friends, partner | étape 1, « Pour qui ? » |
| arrivée, départ / arrive, leave | étape 3, divulgation, « Bon à savoir » |
| donner des nouvelles / share news | étape 4 |
| code secret / secret code | étape 1 |
| localisation / location | **imposée** par la divulgation de Google (impossible de l'éviter) |
4. **Termes écartés** (conformément à `positioning.md` et `aso-keywords.md`) : tracker, GPS en direct, traceur, surveillance, espionner, enfant / contrôle parental, sécurité, SOS, urgence, « meilleur », « n°1 », noms de marques tierces. Risque connu : la localisation obligatoire et le mot « localisation » dans la divulgation attireront des gens qui cherchent une carte en direct ; la phrase « Ce n'est pas un suivi en direct » les décourage honnêtement.
5. **Zéro budget** : aucune publicité payante, aucun outil d'ASO payant.

### 5.3 Mesure et itération (gratuites, à faire par le PM)
- Avant publication : **saisie automatique** de Google Play pour « proches », « cercle de confiance », « nouvelles proches », « famille » (noter date et langue) ; qualitatif seulement.
- Après publication : Play Console > **Statistiques / Acquisition** : impressions, visites de la fiche, installations, termes de recherche (menus et seuils de disponibilité non vérifiés).
- **Expériences de fiche** et **fiches personnalisées** : fonctions de la Play Console, non lues (la page « Best practice » ne les décrit pas) ; **à envisager seulement si le volume d'impressions le permet** (hypothèse H6 : il sera trop faible au début). Une seule variation à la fois.

### 5.4 Sources (toutes lues le 2026-12-01)
- Google Play Console Help, « Create your store listing » : https://support.google.com/googleplay/android-developer/answer/9859152 (limites 30 / 80 / 4 000 ; e-mail de contact obligatoire ; les coordonnées saisies sont **publiques** ; pas de limite de tags indiquée sur la page).
- Google Play Console Help, « Metadata policy » : https://support.google.com/googleplay/android-developer/answer/9898842.
- Google Play Console Help, « Best practice for your store listing » : https://support.google.com/googleplay/android-developer/answer/13393723.
- Google Play Console Help, « Add preview assets » : https://support.google.com/googleplay/android-developer/answer/9866151 (exigences d'images ; aucune date de mise à jour affichée, pied de page « ©2026 Google »).
- Recherche web du 2026-12-01 sur l'indexation (résultats d'éditeurs d'ASO tiers, non lus en entier, **hypothèses**) : requêtes sur l'indexation des champs de fiche Google Play.

---

## 6. Catégorie, étiquettes, contact, site

| Élément | Valeur proposée | Source / statut |
|---|---|---|
| Type et prix | **Application, gratuite** (achats intégrés : abonnement Miff+) | `checklist-android.md` étape 3 |
| Catégorie | **Style de vie (Lifestyle)** ; alternative : Social (déconseillée : attentes de fil public, abonnés, messagerie) | Décision à valider (`decisions-stores-avant-soumission.md` §3) ; hypothèse H5, aucune donnée ne prouve qu'elle convertit mieux |
| Étiquettes (tags) | À choisir dans la liste proposée par la console (**je n'en connais ni le nombre maximal ni les libellés exacts** : la page lue ne les donne pas) ; chercher des étiquettes proches de « famille », « mode de vie », « communication » ; **éviter** toute étiquette de suivi, de sécurité ou de parentalité | Question Q2 |
| E-mail de contact | `tomessa.mfouka@gmail.com` | **Contact provisoire décidé par le PM (CLAUDE.md, 2026-10-24)**. **Devient public** sur la fiche. `decisions-stores-avant-soumission.md` §5 recommandait une adresse dédiée avant la bêta externe : non faite (question Q7) |
| Site web | `https://miff-3d283.web.app/fr/` (adresse de `web/site.config.json`, en ligne depuis le 2026-11-13) | **Avant publication, la page d'accueil dit encore « Bientôt sur iPhone et Android »** (`web/src/pages.json`, `heroEyebrow`) : à corriger (incohérence I4) |
| Téléphone | **Aucun** (aucun numéro acté ; ne rien inventer ; facultatif chez Google) | Q7 |
| URL de la politique de confidentialité | `https://miff-3d283.web.app/fr/confidentialite` (EN : `https://miff-3d283.web.app/en/privacy`) | Pages **déployées** (version 1.3 du 2026-11-24/25) ; la console n'a **qu'un champ** : choisir une URL (voir Q8) |
| URL de suppression de compte | `https://miff-3d283.web.app/fr/supprimer-mon-compte` (EN : `/en/delete-account`) | Pages déployées ; exigée dans « Sécurité des données » |
| Conditions d'utilisation | `https://miff-3d283.web.app/fr/cgu` (EN : `/en/terms`) | Facultatif dans la fiche ; liées dans l'app |
| Nom du développeur affiché | Celui du compte développeur (non connu de moi) | **Public** ; le PM le lit dans la console |
| Coordonnées « trader » (DSA) | **Non vérifié côté Google** (page d'aide introuvable en 2026-11-07, non relue) ; avec un abonnement vendu, le statut « non-trader » devient moins plausible (`decisions-stores-avant-soumission.md` §5.4) : nom, adresse et e-mail provisoires pourraient s'afficher publiquement | Q7 : **risque assumé à confirmer** |

---

## 7. Captures d'écran, image de présentation, icône

### 7.1 Exigences Google lues le 2026-12-01 (page « Add preview assets »)
| Élément | Exigence |
|---|---|
| Captures téléphone | **2 à 8** ; 9:16, 16:9, ou les deux ; **chaque côté entre 320 et 3 840 px** ; PNG ou JPEG (sans alpha) ; **8 Mo** au plus ; **le côté le plus long ne dépasse pas 2,3 fois le plus court** |
| Tablettes 7 et 10 pouces, Chromebook | Pas de spécification propre ; règle « grands écrans » : au moins 4 captures, 1 080 à 7 680 px (à confirmer : à faire **seulement** si `android-dev` déclare les grands écrans) |
| Image de présentation | 1 024 x 500, JPEG ou PNG 24 bits **sans alpha** |
| Icône | 512 x 512, PNG 32 bits avec alpha, 1 024 Ko max |
| Texte alternatif | 140 caractères au plus ; ne pas commencer par « photo de » |
| Vidéo promotionnelle | Facultative, YouTube public ou non répertorié, sans restriction d'âge, publicités désactivées ; seules les 30 premières secondes se lancent seules |

**Correction par rapport à `screenshots-brief.md` (2026-11-07)** : le ratio maximal est de **2,3** (le brief disait 2). L'écran de l'OPPO Find X5 Lite (1 080 x 2 400, rapport 2,22) **passe donc sans cadrage**, à vérifier dans la console au dépôt. Le brief disait « 8 maximum par type d'appareil » : la page dit **2 à 8** pour le téléphone.

### 7.2 Plan des 7 captures téléphone (ordre pensé pour les 3 premières visibles)
Règles : **captures de l'app réelle** (sur l'OPPO ou un émulateur, thème clair, langue de l'app = langue de la légende), données fictives, pas de notification visible, **aucun écran orange ou rouge**, aucun prix, aucun enfant ; pour les légendes (moins de 20 % de l'image), séparer **un jeu FR et un jeu EN** (Google : captures avec texte = un jeu par langue). Les fichiers de `design/exports/` sont des **maquettes Figma** (repères visuels), **pas des captures réelles** : **aucune capture réelle n'existe encore dans le dépôt** et `design/exports/play-store/` **n'existe pas**.

| # | Écran réel à montrer | Légende FR | Légende EN | Repère existant (maquette, pas une capture) |
|---|---|---|---|---|
| 1 | **Feed** : nom de la Miff, une ou deux cartes de proches avec statut et heure (état calme, bandeau « Tout va bien » tel qu'affiché) | Des nouvelles de tes proches | News from your loved ones | `design/exports/feed/claude/07-feed-tout-va-bien.png`, `01-entete-et-selecteur.png`, `06-cartes-membres.png` |
| 2 | **Gros plan sur une carte** : statut automatique (« À la maison » ou libellé réel) avec l'heure | Les nouvelles arrivent toutes seules | News arrives by itself | `design/exports/feed/claude/06-cartes-membres.png` |
| 3 | **Écran d'explication de la localisation**, avant l'invite du système (le texte réel : « Savoir que tu vas bien ! », lignes « Même quand l'app est fermée », « Ce que voient tes proches », « Pour toi seul(e) », « Tu gardes la main ») | Expliqué avant la demande | Explained before the request | `design/exports/lieux/claude/11-permission-android-toujours.png`, `13-permission-android-arriere-plan.png` |
| 4 | **Créer ou rejoindre une Miff** (saisie du code secret) | Un code secret pour rejoindre ton cercle | A secret code to join your circle | `design/exports/miff/` ; `design/exports/lieux/claude/24-consentement-v3-creer-rejoindre.png` (consentement v3 : l'écran réel est en v4) |
| 5 | **Nouveau lieu de confiance** (nom, périmètre sur la carte, adresse fictive) | Tes lieux de confiance | Your trusted places | `design/exports/lieux/claude/03-nouveau-lieu-rempli.png`, `20-carte-perimetre.png` |
| 6 | **Donner des nouvelles** : aperçu de la photo, description facultative, ligne de visibilité (« 24 h », « où tu l'as prise »), bouton « Publier » | Une photo du moment, 24 h | A photo of the moment, 24 h | `design/exports/update/claude/03-viseur-et-apercu.png`, `05-publication.png` |
| 7 | **Arrêter le partage** (écran de la Miff ou Réglages > Confidentialité) | Tu peux arrêter à tout moment | Stop whenever you like | non maquetté à l'origine (`design/exports/miff/README.md`) |
| (exclu) | **Aucune capture de l'offre Miff+, des zones de danger ni de l'alerte en vedette** (décision du PM du 2026-12-02 pour Miff+ ; décision du 2026-11-18 : alerte jamais en capture principale, **une capture secondaire au plus** et seulement avec la phrase « Miff n'est pas un service d'urgence », donc ici **aucune** par défaut) | |

**Textes alternatifs (140 max)** : reprendre ceux de `screenshots-brief.md` §4 (FR et EN) pour les captures 1 à 7 ; vérifier le compte dans la console. Pour la 6, préciser « avec description facultative ».

**À préparer par le PM avant de capturer** : deux comptes de démonstration dans une même Miff (voir §8.8) ; photos de démonstration **dont la licence permet l'usage commercial** (banque de `design/exports/onboarding-photos/CREDITS.md`, licence **non vérifiée pour une fiche de store**) ou photos de toi et de proches **consentants**, sans enfant ; langue FR puis EN (Réglages > Langue) ; barre d'état propre.

### 7.3 Image de présentation (1 024 x 500) : brief
- Fond **bleu Miff `#043CD1`** (couleur de l'icône, `design/assets/logo/README.md`), pas de dégradé criard.
- À gauche : le logo Miff (M blanc avec le cœur jaune-vert `#D1D828`) et la phrase **« Des nouvelles, sans déranger. »** (EN : **« News, without bothering anyone. »**), en blanc, une seule ligne ou deux courtes.
- À droite : **une seule** capture réelle simplifiée du Feed (cartes calmes, données fictives), éléments importants près du centre (Google : « keep important elements near the center »).
- **Interdits** : prix, « Gratuit », « Sans pub », « Essai », « n°1 », badge de récompense, visage d'enfant, carte avec point rouge. Export JPEG ou PNG **24 bits sans alpha**. Un fichier par langue si du texte y figure. Je ne génère pas l'image.

### 7.4 Icône (512 x 512)
**Elle existe déjà** : `design/assets/logo/android/play-store-icon-512.png` (copie dans `android/app/src/main/play/play-store-icon-512.png`) : carré bleu `#043CD1` plein cadre, grand « M » blanc dont la jambe droite est un « i » surmonté d'un cœur jaune-vert `#D1D828`. Le README du logo la décrit comme **RGB plein cadre (Google applique son masque)** : la page Google demande « PNG 32 bits avec alpha » ; **à vérifier au dépôt** (la console l'accepte en général ; sinon l'exporter avec canal alpha opaque). Aucun texte, aucune mention de store, aucun badge : conforme à la page « Metadata policy ».

---

## 8. Réponses prêtes à copier pour la Play Console

Les libellés des menus peuvent différer. Les réponses **reprennent sans les contredire** les documents `docs/release/` ; chaque écart trouvé est numéroté « I… » en §11.

### 8.1 « Contenu de l'application » : tableau récapitulatif

| Déclaration | Réponse proposée |
|---|---|
| Politique de confidentialité | URL du §6 |
| Annonces | **Non, l'app ne contient aucune annonce** (l'écran d'offre Miff+ n'est pas une publicité) |
| Accès à l'application | **Accès restreint** : fournir les identifiants du §8.8 |
| Classification du contenu | §8.2 |
| Public cible et contenu | §8.3 (**décidé le 2026-12-02 : toutes les tranches d'âge cochées, risque assumé**) |
| Sécurité des données | §8.4 |
| Autorisations de localisation en arrière-plan | §8.5 |
| ID de publicité | **Non** (`AD_ID` retiré du manifeste, `docs/legal/README.md` §3 action 4) |
| Fonctions financières | **Aucune** (un abonnement vendu dans l'app via Google Play n'est pas une « fonction financière » : à confirmer en lisant l'aide de la console) |
| Application de santé / gouvernementale / d'actualités / contact et traçage COVID-19 | **Non** (ne pas cocher « santé » pour l'alerte : `alerte-danger-declarations-stores.md` §4) |
| Autorisations d'un autre type (photo et vidéo, service au premier plan, alarmes exactes, intention plein écran) | **Aucune déclaration** : le manifeste n'en contient pas (`CAMERA` n'exige pas de déclaration spéciale, pas de `READ_MEDIA_*`, pas de `USE_FULL_SCREEN_INTENT`, pas de service au premier plan) |
| Statut « trader » (DSA) | Q7 |

### 8.2 Questionnaire de classification (IARC)
Décision du PM du 2026-11-07 : **classification de contenu au minimum possible** (« PEGI 3 », ce que produit le questionnaire), **sans** que ce soit un ciblage des enfants (`decisions-stores-avant-soumission.md` §2). Le PM répond lui-même, honnêtement.

| Rubrique | Réponse |
|---|---|
| Catégorie du questionnaire | « Utilitaire / productivité / communication ou autre » ; si « Réseau social » est proposé, **lire sa définition** : Miff n'a ni fil public, ni abonnés, ni messagerie |
| Violence, sexualité, langage grossier, drogues, jeux d'argent, peur | **Aucun** |
| Les utilisateurs peuvent interagir ou échanger du contenu | **Oui** (photo et description facultative visibles 24 h des membres d'une Miff fermée par code ; **aucun filtrage, aucune modération** : ne jamais écrire « modéré ») |
| Partage de la position avec d'autres utilisateurs | **Oui** (dernière position connue et endroit de la photo, entre membres qui partagent aussi) |
| **Achats numériques** | **Oui** (abonnement Miff+) : **change par rapport à l'ancienne fiche** qui disait « Non » |
| Accès libre à Internet / navigateur | Non (les liens légaux ouvrent le navigateur du système) |
| Résultat attendu | « Tous publics » (PEGI 3 ou équivalent) avec « Les utilisateurs interagissent », « Partage de la position », « Achats intégrés ». **Hypothèse** : le calcul de la console fait foi |

### 8.3 Public cible et contenu (DÉCIDÉ le 2026-12-02 : public tout âge, **toutes les tranches cochées** ; **RISQUE ASSUMÉ**)

**Décision du PM (2026-12-02, confirmée le même jour)** : Miff est pour les parents, les enfants et les amis, donc **on coche TOUTES les tranches d'âge** (« 5 ans et moins », « 6-8 », « 9-12 », « 13-15 », « 16-17 », « 18 ans et plus »), et **pas** la seule tranche « 5 ans et moins ». Position du PM : l'app **n'est pas destinée aux enfants seuls**, donc la politique « Familles » de Google n'est, selon lui, **pas visée**. Cette décision **remplace** ma recommandation du 2026-12-01 (13-15, 16-17, 18+) et la décision intermédiaire « tranche minimale ».

**Réserve à connaître (écrite comme telle, non tranchée par moi)** : la page Google lue le 2026-12-02 dit que **dès qu'une tranche d'enfants est cochée, l'app doit respecter la politique Familles** et que « 5 ans et moins » inclut des enfants dans la plupart des pays ; je n'ai **pas lu** de texte disant qu'une app à public mixte en est dispensée (elle a seulement « d'autres obligations »). La position du PM est donc une **position assumée**, pas une certitude : voir risques ci-dessous.

**Ce que la console demande (page « Target audience and content », lue le 2026-12-02 : https://support.google.com/googleplay/android-developer/answer/9285070)**
- Pour toute **nouvelle app ou mise à jour**, il faut **déclarer au moins une tranche d'âge** : « 5 ans et moins », « 6-8 », « 9-12 », « 13-15 », « 16-17 », « 18 ans et plus » ; on peut en cocher plusieurs. **Il n'est donc pas possible de ne rien cocher.**
- **Décidé : on coche les six tranches** (de « 5 ans et moins » à « 18 ans et plus »). Libellés exacts et comportement de la console **à lire à l'écran** (non vérifiables par moi). Ne pas activer « Restrict Minor Access » (réservé aux apps 18+ seul).

**Ce que cela implique (sources : page lue le 2026-12-02 ; lectures de `release-manager` du 2026-11-07 des pages « Target audience and app content » et « Families », non relues aujourd'hui)**
1. **Politique « Familles » de Google** : toute app dont une tranche cochée est « 5 ans et moins », « 6-8 » ou « 9-12 » doit s'y conformer. La page indique que « 5 ans et moins » est considéré comme incluant des enfants dans la plupart des pays.
2. **Collecte de données d'enfants** : toute collecte d'informations personnelles ou sensibles d'enfants « must be disclosed and should be collected with parental consent if required » ; les SDK (Firebase Analytics, Crashlytics, Auth, FCM, MapLibre, Billing) engagent la responsabilité du développeur pour ce qu'ils collectent. Miff collecte la **localisation précise**, le nom, le téléphone, des photos et un identifiant d'achat : **c'est exactement ce qui est surveillé**.
3. **Localisation en arrière-plan** : la lecture du 2026-11-07 de `release-manager` dit que les apps qui visent **uniquement** les enfants « may not request location permission » (la page lue aujourd'hui **ne mentionne pas** de restriction sur la localisation : **les deux lectures ne concordent pas**, voir I13). **Risque principal** : un refus de la déclaration de localisation en arrière-plan, qui est le cœur du produit. Pour les apps à public mixte, la page parle d'un **écran d'âge neutre** (pour les annonces : Miff n'en a pas) et des programmes d'annonces certifiées (sans objet : aucune annonce).
4. **Fiche et images** : si une tranche d'enfants est cochée, la fiche ne doit pas contenir d'éléments qui plaisent aux enfants **et** violent la politique, et l'inverse reste vrai : si la tranche déclarée exclut les enfants alors que la fiche les attire, Google peut refuser. Ici la tranche **inclut** les enfants : plus de contradiction sur ce point, mais **aucune photo d'enfant** dans les captures reste la règle (droit à l'image).
5. **Âge minimum RGPD art. 8 (France : 15 ans)** : Miff **ne vérifie pas l'âge** et les CGU/politique disent « pas d'âge minimum » (risque J2, assumé depuis le 2026-10-23). Cocher des tranches d'enfants (jusqu'à « 5 ans et moins ») rend ce risque **plus visible** : il existe un risque de traitement de données de mineurs de moins de 15 ans (position, photo, nom) **sans accord parental vérifié**. Aucun texte légal n'est modifié et **jamais** présenté comme relu par un juriste.
6. **Pas de « Restrict Minor Access »** (réservé aux apps 18+ seul) ; sans objet.

**RISQUES ASSUMÉS PAR LE PM (écrits comme tels, jamais « validés par un juriste »)** : (a) refus ou retrait par Google au titre de la politique Familles, en particulier pour la localisation en arrière-plan (risque s'ajoutant à O8 « stalkerware ») ; (b) questions des relecteurs sur les données d'enfants ; (c) exposition au RGPD art. 8 ; (d) compte développeur **partagé avec Ghostrun** (`decisions-stores-avant-soumission.md` §20) : un refus ou une sanction peut le toucher. **Plan de repli si Google refuse** : le PM décide à ce moment-là (par exemple passer à des tranches 13+ et reformuler, ou autre) ; je ne le choisis pas.

**Réponses du questionnaire en conséquence**
| Question | Réponse |
|---|---|
| Tranches d'âge cibles | **Toutes les tranches** (décidé le 2026-12-02) |
| « L'app attire-t-elle involontairement les enfants ? » (visible selon les réponses) | Sans objet si une tranche d'enfants est cochée |
| Annonces auprès des enfants | **Aucune annonce** : pas de SDK publicitaire à certifier |
| Engagement politique « Familles » (dans « Sécurité des données ») | **À lire dans la console** : le PM tient que l'app n'est pas destinée aux enfants seuls ; si la console, après avoir coché des tranches d'enfants, demande de s'engager ou de répondre sur la conformité Familles, **le PM répond en cohérence avec « tout public » (tout âge)** et décide à l'écran ; `google-play-data-safety.md` §2 dit « non » : **à réaligner par `release-manager`** (incohérence I13, note seulement) |
| Classification du contenu (IARC) | Inchangée : minimum possible (décision du 2026-11-07), §8.2 |
| Mention d'enfants dans la fiche | **Aucune** : la fiche dit « famille, amis, couple », jamais « enfants » ni « contrôle parental » ni « surveillance » |

### 8.4 Sécurité des données
**Source de vérité : `docs/release/google-play-data-safety.md`** (tableau §2, points O9 §3, pratiques de sécurité). Je ne le recopie pas ; **voici ce qu'il faut y reporter ou vérifier avant de remplir** (écarts relevés, non corrigés ici car hors périmètre marketing) :

1. **Achat** : la ligne « Informations financières > Historique d'achats » dit « À confirmer / aucun achat n'est branché ». **L'achat est maintenant réel** : le serveur garde un lien entre un identifiant d'achat aléatoire, le compte, le produit, l'état et l'échéance (`premium-achat-reel.md` §9.1 et §9.2), jamais de moyen de paiement. À remplir : **collecté oui**, partagé non (prestataire : Google Play), finalité « fonctionnalités », **facultatif** (l'app marche sans Miff+). Libellé exact de la catégorie : à lire dans la console (« Historique d'achats » ou autre).
2. **Identifiant d'achat aléatoire** (`billingAccounts`) : le rattacher à la ligne « Identifiants » déjà déclarée (aucun identifiant publicitaire).
3. **Jeton de notification** : la ligne dit « à rendre cohérent le jour de l'envoi réel » : **l'envoi est réel** (fonction `notifierUpdate` déployée) : la ligne s'applique donc.
4. **Description facultative de la photo** : la ligne « Autre contenu généré par les utilisateurs » dit « ne vaut qu'une fois les clients livrés » : **Android l'a livrée** (chaînes `update_description_*`) : elle s'applique.
5. **Journal de notifications côté serveur (`NOTIF_JOURNAL` ALLUMÉ en production, décidé le 2026-12-02)** : collection `users/{uid}/notifications/{entryId}` (`backend/data-model.md` §2.21), écrite par les fonctions `notifierUpdate` et `notifierAlerte`, **une ligne par notification envoyée**, 6 clés techniques (qui a notifié qui, quand, dans quelle Miff ; **ni prénom, ni photo, ni lieu, ni position**) ; **conservation : 30 jours exactement** (`expireAt` = création + 30 jours, règle TTL `notifications.expireAt` posée le 2026-11-21 ; purge par Firestore jusqu'à environ 24 h de plus) ; effacé à « Tout effacer » et à la suppression du compte. Politique publiée (1.2, 21 novembre 2026) : « un registre de 30 jours des notifications envoyées… Tu peux l'effacer » (résumé et articles 3, 7, 8). **À déclarer** : aucune catégorie nouvelle (rattaché à « ID utilisateur » et à l'activité déjà déclarés ; `docs/release/` dit non) ; **collecté oui**, facultatif (les notifications le sont), finalité « fonctionnalités », pas de partage. **À vérifier avant la production** : (a) la politique **en ligne** contient bien ces articles et n'a plus « aucun historique des notifications » ; (b) le texte d'app `notif_privacy_body` (« Nos serveurs gardent aussi 30 jours… ») est **exact** puisque le drapeau est allumé (bloquant de `docs/release/README.md`, J59). Note : le `data-model.md` marque encore ce journal « NON DÉPLOYÉ » (en-tête périmé : déployé le 2026-11-21).
6. **Point O9** (les autres membres d'une Miff sont-ils un « partage » ?) : **inchangé** ; recommandation du document : en cas de doute, déclarer le partage avec d'autres utilisateurs.
7. **Politique de confidentialité en ligne (1.3)** : la décision du PM du 2026-11-25/26 est de **ne pas** mettre à jour les textes légaux pour Miff+, le compteur local du paywall et le début du suivi **avant la vague unique finale** (risque assumé). Le formulaire de sécurité des données doit pourtant être **cohérent avec la politique** (motif de rejet le plus évitable : `google-play-data-safety.md` en-tête). **Décidé le 2026-12-02 : la vague légale se fait avant la mise en production, l'app d'abord** : elle reste une **dépendance bloquante** de l'envoi (§9 étape 2).
8. **Alerte « Je suis en danger » (ALERT_DANGER allumé, décision du 2026-12-02)** : suivre `alerte-danger-declarations-stores.md` §4 : **étendre la ligne « Activité dans l'app > Autre contenu généré par les utilisateurs »** (état de l'alerte, heures de début et de fin, 7 jours au plus, visible des membres de la Miff d'origine ; collecté oui, facultatif, finalité « fonctionnalités », partage à traiter avec O9) ; **aucune nouvelle catégorie** (prénom dans la notification : « Nom » déjà déclaré ; jeton de notification déjà déclaré ; localisation précise : une mesure de plus du même type) ; **ne pas cocher « santé »** ; **aucune permission nouvelle** (pas de `USE_FULL_SCREEN_INTENT`, pas de `CALL_PHONE`, pas de contacts : à confirmer par le test de manifeste, contrôle V33). **Ne pas décrire l'alerte dans la déclaration de localisation en arrière-plan** (§8.5) : elle mesure la position app ouverte, une seule fois.
9. **Prérequis d'allumage de l'alerte** (`alerte-danger-declarations-stores.md` §7) : fonction `notifierAlerte` déployée (**faite le 2026-11-19**), règles TTL posées (constatées actives le 2026-11-18, **à constater de nouveau**), textes légaux 1.1 en ligne (**faits**, version 1.3 actuelle) ; plafond de 3 débuts d'alerte par utilisateur et par 24 h à garder en tête pour les tests de revue.

### 8.5 Déclaration « localisation en arrière-plan »
**Une seule fonctionnalité** déclarée (une seconde = refus). Textes à coller, **issus de `google-play-localisation-arriere-plan.md` §3 et §4** (inchangés), avec l'ajout du journal local recommandé par `journal-local-temps-declarations.md` §3 (**défaut du document, non décidé par le PM** : à confirmer, voir Q10) :

**Libellé de la fonctionnalité unique (EN)**
> Detecting arrivals and departures at trusted places to update the user's circle

**Description de la fonctionnalité (EN)**
> Miff is a reassurance app for a person's circle of trust (family, friends, partner). With the user's explicit consent, Miff detects when the user arrives at or leaves a "trusted place" chosen by the circle's creator (home, school, work) and automatically updates the status shown to the circle, together with the user's last known location, without the user having to open the app. Background location is required because arrivals and departures happen while the app is closed; with foreground-only access the feature would not work.

**Justification (EN)**
> The core purpose of Miff is that people can know their loved ones are okay without disturbing them. The user chooses trusted places (for example "Home", "School"); the phone's operating system monitors these zones (Android geofencing) and wakes Miff when the user enters or leaves one, even if the app is closed. Miff then writes a status and the user's last known location (latitude, longitude, time of the measurement; no history) for the circle's members who also share theirs. The benefit is the sense of safety of the user's circle. Foreground-only access cannot detect an arrival or departure that happens while the phone is in a pocket and the app is closed. Users are told in the app before the system prompt (see the in-app disclosure), consent separately for each Miff, can stop sharing at any time (which erases their status and last known location), and can delete their account in the app. Location is never used for advertising or analytics, never sold and never sent to Google Analytics or Crashlytics.
>
> The same arrival and departure events are also used, on the device only, to show the user a private summary of how their own time is spread between the circle's places. This summary is stored locally for at most 35 days, contains no coordinates or place names, is excluded from backups, is never transmitted to our servers or to anyone, and can be erased by the user at any time. It requires no additional permission.

**Divulgation dans l'app** (déjà livrée, vérifiée dans `android/app/src/main/res/values-fr/strings.xml`, clé `permission_location_disclosure`) : « Miff collecte la localisation de ton téléphone, y compris en arrière-plan, même quand l'app est fermée ou que tu ne l'utilises pas, pour repérer quand tu arrives dans un lieu de confiance ou que tu le quittes et pour que ta Miff voie ton statut et ta dernière position connue. » ; la ligne « Pour toi seul(e) » (journal local) est aussi dans l'écran (`permission_location_local_*`). **Cohérente** avec la 1re puce de la description (divulgation exigée dans la fiche).

**Politique « stalkerware » (O8) : risque assumé par le PM le 2026-11-04.** Ne pas l'effacer : la fiche n'emploie aucun mot de surveillance, insiste sur le consentement et la réciprocité, et dit « Miff n'est pas fait pour suivre quelqu'un à son insu ». Aucune notification permanente n'est prévue (géofencing sans service au premier plan, vérifié dans le manifeste).

#### Script de la vidéo de démonstration (30 s au plus, app Android réelle, sur l'OPPO)

Exigences (page Google lue le 2026-11-04 par `release-manager`) : 30 s au plus, **fonction lancée depuis l'arrière-plan**, divulgation visible, invite système ; lien YouTube « non répertoriée » (préféré) ou Drive en MP4. **Ne filmer ni l'alerte ni le journal du temps ni Miff+** (une seule fonctionnalité).

**Avant de filmer (préparation)**
1. App installée depuis la piste interne (jamais l'APK de débogage), **langue anglaise** (Réglages > Langue), compte de démonstration A **sans** Miff ou avec une Miff vide, et un second téléphone ou compte B connecté dans la même Miff pour montrer le statut côté proche.
2. Retirer les permissions : Réglages du téléphone > Applications > Miff > Autorisations > Position > « Ne pas autoriser » (pour voir la divulgation et l'invite). Désinstaller et réinstaller est le plus sûr.
3. Un lieu « Home » (lieu fictif, ou le lieu du PM) créé **par le créateur de la Miff**.
4. Position fictive : Options pour les développeurs > « Sélectionner l'application de position fictive » (une application de test de position, choisie par le PM) **ou** un émulateur Android Studio. La détection de zone peut prendre du temps ; si le montage est nécessaire, **le dire** dans le champ de texte de la console (« video edited to skip the wait »), jamais le cacher.

| Seconde | Ce qu'on voit | Sous-titre EN (incrusté) |
|---|---|---|
| 0 à 6 | Ouverture de l'app, **écran d'explication de la localisation** : la phrase de divulgation (« Miff collects your phone's location data, including in the background, even when the app is closed… ») lisible pendant 4 s, puis lignes « Even when the app is closed », « What your loved ones see », « You stay in control » | "In-app disclosure shown before the system prompt" |
| 6 à 12 | Toucher « Always allow » ; **invite système** de position ; puis (Android 11+) écran des réglages de l'app : « Allow all the time » + « Use precise location » | "System permission prompt" |
| 12 à 15 | Retour dans l'app, arrivée sur l'écran de la Miff | "Back in the app" |
| 15 à 24 | **Bouton Accueil : l'app est fermée** (écran d'accueil du téléphone visible 2 s) ; la position fictive entre dans le lieu « Home » ; on rouvre **le téléphone de B** (ou le Feed) : la carte du compte A passe à « À la maison » / "At home" | "App closed: arrival at a trusted place is detected, the circle's status updates" |
| 24 à 30 | Écran de la Miff : « Arrêter le partage » (confirmation visible, sans valider si le temps manque) | "The user can stop sharing at any time" |

**Après** : mettre en ligne en « non répertoriée », vérifier le lien dans une fenêtre privée, coller dans le formulaire.

### 8.6 Déclaration des abonnements
Aucun formulaire « abonnements » séparé n'est attendu pour la fiche ; la configuration se fait dans **Monétiser avec Play > Produits > Abonnements** (faite par le PM le 2026-11-28 : produit `miff_plus`, forfaits annuel 59,88 EUR et mensuel 6,99 EUR, offre d'essai de 7 jours sur l'annuel ; Apple : 59,99 EUR, écart assumé, sans effet sur la fiche qui n'affiche aucun prix). À vérifier avant la production :
1. **Produit actif** et **notifications en temps réel** (RTDN) enregistrées (`projects/miff-3d283/topics/play-rtdn`, message de test validé le 2026-11-28) ; compte `billing-sync` invité.
2. **Paramètres `billingConfig/options.acceptTest=false` avant toute ouverture publique** (coupe-circuit des achats de test, `docs/dev/deploiement-functions.md` §12.11 bis).
3. **Le bundle promu en production doit avoir l'achat allumé** (`premium_purchase = true` dans le workflow `android-release`, artefact `miff-release-aab-ACHAT-ALLUME`) : avec l'achat éteint, l'app montre « Miff+ arrive bientôt » alors que le produit existe. La checklist dit de **ne pas promouvoir** ce bundle sans décision du PM : **recommandation appliquée (Q11) : achat allumé**, à confirmer par le PM au moment de lancer `android-release`. (La fiche ne cite plus Miff+ : l'écart ne touche que l'app.)
4. L'écran d'offre doit montrer prix, durée, renouvellement, essai et résiliation (exigences de la politique d'abonnements de Google, lues dans le ticket `premium-achat-reel.md` §4.3). **Risque assumé par le PM le 2026-11-25** : la ligne de prix a été retirée près du bouton d'essai (le prix reste dans la phrase sous les cartes et dans la fenêtre du store).
5. L'offre s'ouvre aussi **toute seule toutes les 10 ouvertures** pour une personne sans Miff+ (décision du PM, règle active) : c'est un risque assumé de revue (décision du PM du 2026-11-25, ticket `docs/tickets/paywall-periodique.md`), pas une annonce.
6. Lien de gestion de l'abonnement (« Gérer mon abonnement ») : présent.

### 8.7 Annonces
**Non.** Aucune annonce, aucun SDK publicitaire, `AD_ID` retiré. Dans la description : « Aucune publicité, aucune revente de données » (exact d'après la politique art. 5 et 11).

### 8.8 Accès à l'application pour la revue (**aucun mot de passe dans le dépôt**)
**Ce que le PM doit préparer** (je ne crée aucun compte) :
1. **Deux comptes de test** (A et B) **créés par le PM**, dans la **même Miff de démonstration** (« Famille Alberta » ou autre nom fictif) ; **e-mail + mot de passe** (pas de connexion Google ni de double authentification) ; mots de passe **saisis uniquement dans le champ « Accès à l'application » de la Play Console**, jamais dans le dépôt, un message ni une capture.
2. Profils complets (la création de profil exige un **numéro de téléphone** : mettre des numéros **fictifs ou ceux du PM**, jamais celui d'un tiers ; **ne pas** composer les numéros d'urgence), onboarding terminé, **consentement de localisation accepté** sur A et B, localisation « Toujours » accordée sur le téléphone utilisé pour la revue.
3. Un **statut** et une **photo** déjà publiés pour B (**la photo n'est lisible que 24 h** et une position de plus de 24 h est masquée : **republier juste avant l'envoi en revue**, et prévenir qu'elles peuvent avoir expiré).
4. **Un seul téléphone par compte pendant la revue** : l'app est conçue pour un appareil par compte (l'application côté serveur n'était pas déployée au 2026-11-21, incohérence I6) ; ne pas connecter A sur plusieurs appareils.
5. **Alerte « Je suis en danger » (allumée en production) : aucun vrai proche dans cette Miff.** Elle part à **tous les membres de la Miff d'origine** qui ont un jeton de notification. Comptes **B et C jamais connectés sur un téléphone avec les notifications acceptées** (donc aucun jeton, aucun envoi) ; numéros **fictifs** ; **ne jamais composer les numéros d'urgence réels** affichés ; terminer l'alerte après chaque test ; quota de 3 débuts par 24 h (`alerte-danger-declarations-stores.md` §6.3).
6. Texte à coller dans « Instructions » (EN) :

> Sign in with the e-mail/password provided (account A). The app is for reassurance within a private circle ("a Miff"), joined with a secret code; account B is the other member of the same demo Miff. The app requires the "Allow all the time" location permission (explained on screen before the system prompt); it detects arrivals and departures at trusted places. To see a status change without moving, use a mock-location app, or open account B's card in the Feed: status and photo are already published (they expire after 24 h; contact us if they have expired). The optional subscription "Miff+" is offered on the screen reached by adding a second Miff or a 4th place; purchases are handled by Google Play. "I'm in danger" alert: on the "Give news" screen, touch and hold the round button for 5 seconds (releasing earlier cancels, nothing is sent); end it by holding the banner for 5 seconds. It only notifies members of the Miff who have notifications enabled: the other demo members are not signed in on any device, so nobody is notified. It does not call anyone: "Call" opens the phone dialer with a number, please do not dial. Miff is not an emergency service. Test phone numbers in the demo Miff are fictitious.

### 8.9 Notes de version
Voir §2.3 et §3. Pays : question Q12.

---

## 9. Checklist PM, dans l'ordre (noms de menus **de mémoire**, ils peuvent différer ; en cas de doute, ne clique pas sur « Envoyer pour examen » et demande)

**A. Avant d'ouvrir la console (hors console)**
1. Les décisions du §10 sont prises (2026-12-02) ; il ne reste que les gestes à l'écran de la console (tranches d'âge : **toutes**, §8.3).
2. **Dépendance bloquante : publier la vague légale AVANT la mise en production** (décidé le 2026-12-02, l'app d'abord : l'app est terminée puis les textes légaux sont publiés en une seule vague : Miff+, compteur du paywall, début du suivi, alerte, consentement ; procédure du PM dans `docs/dev/`). Corriger aussi la **page d'accueil du site** (« Bientôt sur iPhone et Android », lien vers la fiche une fois publiée).
3. Régler le **bloquant du journal de notifications** (README `docs/release/`) et les **drapeaux** pour le build de distribution (rappel du 2026-11-26) : **`ALERT_DANGER` ET `NOTIF_JOURNAL` allumés tous les deux** (plus le drapeau **`PREM_FIN`** de la fin d’abonnement : séquence et risque R9 dans `docs/release/README.md`, décision du PM du 2026-12-03) (décidé le 2026-12-02 : propriétés Gradle `-Pmiff.alertDanger=true -Pmiff.allowAlertDangerInRelease=true` et `-Pmiff.notifJournal=true -Pmiff.allowNotifJournalInRelease=true`, protégées par `AlertDangerFlagTest` et `NotifJournalGuardTest`) ; **bundle de production** avec `premium_purchase = true` ; `acceptTest=false`. **Le workflow `android-release` n'a pas de réglage pour ces deux drapeaux** (constat du 2026-11-26) : **une PR doit allumer les deux drapeaux dans le workflow `android-release`**, avec l'autorisation du PM, puis tu lances le workflow. **Dépendance : la politique de confidentialité en ligne doit être alignée AVANT la mise en production** (articles sur le registre de 30 jours des notifications, art. 3, 7 et 8 ; texte d'app `notif_privacy_body` ; plus de « aucun historique des notifications », J59), **avec la vague légale de l'étape 2**.
4. Faire les **captures** (§7.2), l'**image de présentation** (§7.3), la **vidéo de localisation** (§8.5), les **comptes de test** (§8.8).

**B. Play Console > ton app**
5. **Présence sur le Store > Fiche Play Store principale** (ou « Fiche principale du Store ») : coller §2 (FR par défaut) : nom, description courte, description longue ; ajouter les **images** (icône 512, image de présentation, 2 à 8 captures), **catégorie** et **étiquettes** (§6), **e-mail**, **site**, éventuellement téléphone (laisser vide).
6. **Fiche > Gérer les traductions** (ou « Ajouter une langue ») : ajouter **anglais** (§3) ; ajouter es/it/pt/de **seulement** si Q6 est « oui » et si une personne a relu.
7. **Politique > Contenu de l'application** (menu de la console, parfois « Politique et programmes ») : remplir dans l'ordre §8.1 : politique de confidentialité, annonces, **accès à l'application** (§8.8), **classification** (§8.2), **public cible** (§8.3), **sécurité des données** (§8.4 après lecture de `google-play-data-safety.md`), **autorisations de localisation en arrière-plan** (§8.5 avec la vidéo), ID de publicité, fonctions financières, autres déclarations.
8. **Monétiser avec Play > Produits > Abonnements** : vérifier `miff_plus` actif (§8.6).
9. **Test et publication > Production > Créer une release** : importer le bundle de production, **notes de version** (§2.3, §3), **pays et régions** (Q12), puis « Examiner la release ».
10. **Avant « Envoyer pour examen »** : porte « prêt à soumettre » (`docs/qa/release-checklist.md` : **à créer**, absent aujourd'hui), reconfirmation de l'écran d'avis (`decisions-stores-avant-soumission.md` §11, la fenêtre d'avis est absente des builds de diffusion par défaut), règles Google relues le jour même. **Cette dernière action engage la publication : rien ne la fait à ta place.**
11. **Après l'envoi** : lire le message de refus éventuel (délais de revue non garantis), répondre aux avis, surveiller les statistiques (§5.3).

---

## 10. Décisions du PM (décidé le 2026-12-02) et points restants

| # | Question | Mon défaut (si tu ne réponds pas, je n'avance pas dessus) |
|---|---|---|
**Décisions du PM du 2026-12-02** (message de coordination, PR #335) et application de mes recommandations pour les questions non tranchées explicitement.

| # | Question | Décidé le 2026-12-02 |
|---|---|---|
| Q1 | Public cible Google | **DÉCIDÉ : toutes les tranches d'âge cochées** (public tout âge ; l'app n'est pas destinée aux enfants seuls). **Risque assumé** : RGPD art. 8 (15 ans en France, aucun âge vérifié), politique Familles et localisation en arrière-plan si Google juge l'app visée (§8.3) |
| Q2 | Catégorie | **Style de vie** (ma recommandation appliquée) ; étiquettes à choisir dans la console, aucune étiquette de suivi, de sécurité ni de parentalité |
| Q3 | Citer Miff+ / zones de danger ? | **Non** : retiré des descriptions, notes de version, brouillons et captures (décision du PM) |
| Q4 | Phrase « supprimer ton compte ne résilie pas l'abonnement » | **Sans objet** (Miff+ n'est plus cité) ; risque noté en §1.2 |
| Q5 | Alerte « Je suis en danger » | **`ALERT_DANGER` ALLUMÉ en production** (décision du PM) : annexe A intégrée, déclarations alignées (§8.4 points 8 et 9, §8.8) |
| Q6 | es / it / pt / de | **Non** (ma reco) : FR + EN publiés ; brouillons du §4 conservés, non relus |
| Q7 | Contact public provisoire et statut « trader » | **Recommandation conservée** : e-mail personnel provisoire de CLAUDE.md, aucun téléphone, nom du compte ; **ces données deviennent publiques** ; statut « trader » à lire dans la console (risque assumé) |
| Q8 | URL de politique | **FR** (ma reco) ; vérifier que la page FR renvoie à l'EN |
| Q9 | Vague légale | **Avant la mise en production, l'app d'abord** : dépendance bloquante (§9 étape 2) |
| Q10 | Phrase du journal local dans la justification de localisation | **Ajoutée** (ma reco : cohérence avec la divulgation de l'app) |
| Q11 | Bundle de production | **Achat allumé** (ma reco) ; **alerte allumée** (décision) ; `NOTIF_JOURNAL` **ALLUMÉ** aussi (décidé le 2026-12-02) : PR sur `android-release` + politique alignée avant la production (§9 étape 3, §8.4 point 5) |
| Q12 | Pays et déploiement | **France d'abord** ; déploiement progressif si la console le propose (ma reco) |
| Q13 | Vidéo marketing | **Non** pour la v1 (ma reco) |
| Q14 | Nom « Miff » | Recherches d'antériorité (INPI, TMview, Google Play) **toujours non faites** (risque J18) : **à faire par le PM avant la publication** ; ma reco : garder « Miff - Cercle de confiance » |

---

## 11. Incohérences relevées entre les documents (non corrigées, hors fichiers marketing)

| # | Incohérence | Où | Conséquence |
|---|---|---|---|
| I1 | `CLAUDE.md` écrit « gratuit = 1 lieu de confiance » ; la décision du 2026-11-10 est **3 lieux** (code `FREE_PLACES = 3`) | `CLAUDE.md` (Concept produit) | La fiche dit 3 ; mettre `CLAUDE.md` à jour |
| I2 | `google-play-localisation-arriere-plan.md` §2 dit qu'**aucune** permission de localisation n'est dans le manifeste (« arrivent avec LOC-2 ») ; **elles y sont** (lignes 24 à 26 du manifeste) ; le doc cite aussi le consentement v3 alors que la version en vigueur est **`2026-11-v04`** (`consentement-localisation-v4.md`) | `docs/release/google-play-localisation-arriere-plan.md` | Texte de justification inchangé ; à rafraîchir par `release-manager` |
| I3 | `google-play-data-safety.md` : lignes « Historique d'achats », « Jeton de notification », « Description facultative » **conditionnelles à des livraisons désormais faites** ; pas de ligne pour l'**identifiant d'achat aléatoire** | `docs/release/google-play-data-safety.md` | Voir §8.4 |
| I4 | La page d'accueil du site dit « Bientôt sur iPhone et Android » alors que la fiche renverra vers elle | `web/src/pages.json`, `landing.json` | À corriger avant la mise en ligne de la fiche |
| I5 | `decisions-stores-avant-soumission.md` §16 recommande de **ne rien mentionner de Miff+** et d'envisager de retirer l'écran « bientôt » : **dépassé** (achat réel validé, offre périodique active) ; idem `positioning.md` lignes 105 et 106, `store-listing-*.md` précédents, `launch-plan.md` §1 | plusieurs | Fiche Android et addenda ci-joints mis à jour ; `decisions-stores…` à rafraîchir |
| I6 | La fiche précédente (et les CGU ?) disent « Un compte ne fonctionne que sur un téléphone à la fois » ; la **clé `deviceId` obligatoire (SESS-1 temps 2) n'était pas déployée** (état du 2026-11-21 : `deviceIdRequired() = false`) | `session-appareil-unique.md`, mémoire de déploiements | **Retiré de la description Android** ; à confirmer par `backend-data` avant de le réaffirmer |
| I7 | `screenshots-brief.md` : « grand côté < 2 x petit côté » et « 8 maximum par type d'appareil » ; la page Google lue aujourd'hui dit **2,3** et **2 à 8** | `marketing/screenshots-brief.md` | Corrigé dans l'addenda du brief |
| I8 | `store-listing-android.md` (ancienne §5) et `launch-plan.md` : test fermé de 12 testeurs / 14 jours **planifié par prudence** ; **non requis** pour ce compte | `launch-plan.md`, `checklist-android.md` §1 et §7 | Retiré / addenda |
| I9 | Les captures du dépôt (`design/exports/*`) sont des **maquettes Figma**, pas des captures réelles ; le dossier `design/exports/play-store/` annoncé **n'existe pas** dans le dossier de travail | `design/exports/` | Le PM doit produire de vraies captures (§7.2) ; si le dossier existe chez lui, le fournir |
| I10 | La checklist `checklist-android.md` demande le nom « Miff » à la création de l'app ; la fiche propose « Miff - Cercle de confiance » | `checklist-android.md` §3 | Compatible : le nom de la fiche se modifie ensuite |
| I11 | `docs/qa/release-checklist.md` (porte « prêt à soumettre ») **n'existe toujours pas** | `docs/release/README.md` | Bloquant de process, pas de contenu |
| I13 | **Public cible / Familles** : `google-play-data-safety.md` §2 dit « engagement envers la politique Familles : non (l'app n'est pas destinée aux enfants) » et O7 recommandait de ne pas cocher de tranche d'enfants ; la décision du 2026-12-02 coche **toutes les tranches** (public tout âge ; le PM tient que l'app n'est pas destinée aux enfants seuls). **Note de cohérence** : la réponse « Familles : non » reste **défendable seulement si** la console l'accepte alors que des tranches d'enfants sont cochées ; sinon le PM répond à l'écran en cohérence avec « tout public ». Par ailleurs, `release-manager` (2026-11-07) avait lu que les apps visant uniquement les enfants « may not request location permission » ; la page « Target audience and content » lue le 2026-12-02 **ne mentionne pas** cette restriction (l'autre page, « Families », n'a pas été relue) | `docs/release/google-play-data-safety.md`, `decisions-stores-avant-soumission.md` §2, O7 | Risque assumé (§8.3) ; à relire dans la console au moment de cocher ; ces documents sont à mettre à jour par `release-manager` |
| I14 | `google-play-data-safety.md`, `decisions-stores-avant-soumission.md` §2 et la fiche du 2026-11-07 disent « ne pas viser les enfants » ; `positioning.md` §7 point 2 aussi (« Aucun contenu marketing ne doit viser des enfants ») | plusieurs | **Note seulement (docs hors marketing non modifiés)** : ces textes datent d'avant la décision « tout âge » du 2026-12-02 et sont à réaligner par `release-manager`. La fiche reste sans mot ni image d'enfant (ton adulte, pas de « contrôle parental », pas de « surveillance »), mais la déclaration d'âge inclut désormais des enfants : cohérence à assumer, risque art. 8 RGPD assumé |
| I12 | Les textes légaux existent en FR + EN, l'app en 6 langues ; liens légaux es/it/pt/de ouvrent la version anglaise (décision PM 2026-11-18) | `docs/release/README.md` | La fiche es/it/pt/de, si publiée, mène à une politique en anglais : à assumer |

---

## 12. Ce que le PM doit préparer (récapitulatif)
1. **Captures réelles** (7), FR et EN, avec données fictives (§7.2) ; image de présentation 1 024 x 500 (§7.3).
2. **Vidéo de démonstration** de la localisation en arrière-plan (30 s) + lien YouTube non répertorié (§8.5).
3. **Deux comptes de test** dans une Miff de démonstration, statut et photo republiés juste avant la revue (§8.8) ; mots de passe saisis seulement dans la console.
4. **Vague légale publiée avant la mise en production** (dépendance), **drapeaux** (`ALERT_DANGER` et `NOTIF_JOURNAL` allumés, PR sur `android-release`), politique alignée sur le registre de 30 jours, **bundle** de production (achat allumé), `acceptTest=false`.
5. Corrections de la **page d'accueil** (§6) ; à l'écran de la console : **tranche(s) d'âge** cochées (§8.3), statut « trader », contact public ; recherches d'antériorité du nom (Q14).

---

## Annexe A. Mention de l'alerte « Je suis en danger » (préparée le 2026-11-19 ; **INTÉGRÉE aux descriptions §2.2 et §3 le 2026-12-02** car le PM allume `ALERT_DANGER` en production ; **à retirer si le build de production ne l'allume pas**)

Les règles de cette annexe (décision du PM du 2026-11-18) : mention sobre, avec « Miff n'est pas un service d'urgence », **jamais en titre, jamais dans la description courte, jamais en capture principale** (une capture secondaire au plus, accompagnée de la phrase ; **aucune** par défaut dans §7.2). Source : `docs/release/alerte-danger-declarations-stores.md` §8. Le paragraphe est en fin de description longue, avant la dernière ligne « Une question… » ; la puce « Miff n'est pas un service d'urgence… » de « BON À SAVOIR » a été retirée (la phrase la répète). Comptes recalculés en §2.2 et §3.

**FR** :
> Quand tu en as besoin, un geste volontaire (un maintien de 5 secondes) prévient les proches de ta Miff : c'est l'alerte « Je suis en danger », gratuite. Miff n'est pas un service d'urgence : il prévient tes proches, pas les secours. En cas de danger immédiat, appelle d'abord le 112.

**EN** :
> When you need it, a deliberate gesture (a 5-second hold) lets the people of your Miff know: the "I'm in danger" alert, free of charge. Miff is not an emergency service: it lets your loved ones know, not the emergency services. If you are in immediate danger, call 112 first.

**Nouveautés** : FR « Nouveau : l'alerte « Je suis en danger », un geste volontaire pour prévenir les proches de ta Miff. Miff n'est pas un service d'urgence. » ; EN "New: the "I'm in danger" alert, a deliberate gesture to let the people of your Miff know. Miff is not an emergency service."

**Interdits** : « sécurité garantie », « sauve des vies », « alerte les secours », « SOS », « bouton d'urgence », toute promesse de livraison ou de délai, « en direct ». Si l'alerte est allumée, revoir aussi la classification, la sécurité des données (`alerte-danger-declarations-stores.md` §4) et l'accès à l'app (§8.8 point 5).
