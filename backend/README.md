# backend/

Schéma de données Firestore, règles de sécurité et (plus tard) Cloud Functions, produits par l'agent `backend-data`.

- Projet Firebase : **`miff-3d283`** (région Firestore `europe-west9`, édition Standard, plan **Blaze** depuis le 2026-11-11, décision du PM : notifications push et premium réel ; avant, Spark).
- Le projet `ghostrun-app` du même compte Google **ne doit jamais être ciblé**. Toute commande Firebase porte `--project miff-3d283` (ou `--project demo-miff-rules` pour l'émulateur) : `.firebaserc` **ne déclare volontairement aucun projet par défaut** (DUR-3), une commande qui oublie `--project` s'arrête au lieu de viser un projet au hasard. Les tests refusent tout script ou workflow qui ne respecte pas cette règle.
- **Règles déployées** : DUR-1 et DUR-2 sont déployées sur `miff-3d283`, ainsi que le fichier de `main` du 2026-11-10 (3 lieux gratuits, mode voyage, photo localisée, dernière position, SESS-1 temps 1) : informations du PM, non vérifiables par l'agent, à confirmer dans la console (Firestore > Règles, date de publication). **Non déployé** : SESS-1 temps 2 (`deviceIdRequired() = true`). Aucun agent ne déploie ni ne touche la console : la procédure du PM est dans [`../docs/dev/deploiement-regles.md`](../docs/dev/deploiement-regles.md).

## Index des fichiers

| Fichier | Rôle |
|---|---|
| [`data-model.md`](data-model.md) | Source de vérité pour iOS/Android : collections, champs, statuts, consentement, code secret, limites freemium, ce que chaque client implémente, données sensibles (RGPD), quotas et coûts, Blaze vs Spark, questions ouvertes pour le PM. |
| [`firestore.rules`](firestore.rules) | Règles de sécurité (tout refusé par défaut). Testées à l'émulateur (CI) ; fichier de `main` du 2026-11-10 déployé par le PM, hors SESS-1 temps 2 (procédure : `../docs/dev/deploiement-regles.md`). |
| [`rules-test-plan.md`](rules-test-plan.md) | Cas de test autorisé/refusé (dont attaques) à automatiser avec l'émulateur. |
| [`package.json`](package.json), [`tests/`](tests/) | Tests automatisés des règles (un test par identifiant du plan), garde-fou projet de démonstration, mesure des lectures de règles. Voir `../README.md` pour les lancer. |
| [`rules-test-report.md`](rules-test-report.md) | Échecs constatés par les tests des règles (attendu, obtenu, hypothèse), à traiter par `backend-data` et le PM. |
| [`firestore.indexes.json`](firestore.indexes.json) | Aucun index composite nécessaire ; seulement l'exclusion d'index des champs binaires (avatars, photos) pour limiter le coût d'écriture. |
| [`firebase.json`](firebase.json), [`.firebaserc`](.firebaserc) | Configuration locale (règles, index et Cloud Functions). `.firebaserc` est vide **exprès** : avec un seul projet déclaré, la CLI le prend comme projet implicite (constaté le 2026-10-23), donc aucun projet n'y figure et chaque commande nomme le sien. |
| [`functions/`](functions/) | **Cloud Functions (SRV-1, socle)** : TypeScript, Node 24, 2e génération, région `europe-west9`. Deux fonctions : `notifierUpdate` (SRV-4B, en ligne) et `notifierAlerte` (AD-B2, alerte « Je suis en danger », **NON DÉPLOYÉE** : [`../docs/dev/deploiement-alerte-danger.md`](../docs/dev/deploiement-alerte-danger.md)) ; la fonction de démonstration `ping` a été retirée ; un compte de service dédié par fonction. Garde-fous de coût dans `functions/src/options.ts`, testés. Se teste sans compte avec `npm run test:functions:unit` et `npm run test:functions` (émulateur Functions + Firestore, Java 21 requis). Le déploiement est fait **à la main par le PM** : [`../docs/dev/deploiement-functions.md`](../docs/dev/deploiement-functions.md). |

**Cloud Functions** : le socle existe (SRV-1) ; les vraies fonctions (notifications, premium réel) viennent par tickets (SRV-4 et suivants, `docs/dev/etude-serveur-notifications-premium.md` §8). Aucune clé de compte de service : les fonctions utilisent l'identité gérée par Google (`../docs/dev/secrets.md`). **Premium réel (SRV-7, cinq fonctions de facturation, compte `billing-sync`, sujet `play-rtdn`, secret Apple, trois règles TTL ; NON DÉPLOYÉ) : procédure du PM au §12 de `../docs/dev/deploiement-functions.md`.** **Fin d'abonnement Miff+ (PREM-FIN-B v2 : une fonction planifiée `purgerExcedents`, compte `prem-fin-sync`, Cloud Scheduler, interrupteur `purgeExcedents`, aucune règle ni index ; NON DÉPLOYÉ) : procédure du PM au §13 du même document ; cas de test communs `../docs/contracts/prem-fin-excedent-cas.json`.** `firebase.json` contient une section `functions` en plus de `firestore` ; les règles et index n'ont pas bougé.

## État d'avancement et prochaines étapes pour l'équipe technique

1. Relecture par le PM de `data-model.md` §15 (questions ouvertes), en priorité les questions 1 (Blaze), 2 (photos), 3 (premium) et 6 (réciprocité).
2. Test des règles à l'émulateur avec `rules-test-plan.md` : **automatisé** (ticket INIT-1, dossier `tests/`, exécuté par la CI `firestore-rules` et en local avec `npm run test:emulator`, Java 21 requis). Résultats et échecs : `rules-test-report.md`.
3. Revue sécurité en contexte neuf des règles (process CLAUDE.md), puis seulement ensuite déploiement.
4. `ios-dev` et `android-dev` implémentent à partir de `data-model.md` §8 (mêmes chemins, mêmes champs, mêmes batches).

## Étapes manuelles du PM dans la console Firebase

Rien ne se fait automatiquement. À faire dans https://console.firebase.google.com (projet **Miff**, `miff-3d283`) :

1. **Vérifier qu'aucune règle ouverte n'existe** : Firestore Database > Règles. Si la base a été créée en « mode test », les règles autorisent tout pendant 30 jours : ne rien laisser en l'état. Les règles de ce dossier remplaceront celles de la console lors du déploiement (étape 3 ci-dessus).
2. **App Check** (avant toute vraie bêta externe) : suivre la checklist pas à pas [`../docs/dev/app-check-strict.md`](../docs/dev/app-check-strict.md) (ordre imposé : enregistrer les apps, laisser **non appliqué**, mesurer, puis **appliquer** sur Cloud Firestore, et sur Authentication si la console le propose). Sans cela, la protection contre l'énumération des codes et contre les abus de quota est affaiblie. Les builds de développement utilisent un jeton de debug (jamais commité).
3. **Activer la protection contre la suppression** de la base Firestore (déjà prévu au CLAUDE.md).
4. **Politique TTL : ne pas en créer sur Spark.** La documentation Google (quotas Firestore, mise à jour du 2026-10-21) liste les « TTL deletes » parmi les fonctions **sans usage gratuit** (« you must enable billing to use these features »). Pour les photos d'update, la solution retenue est gratuite : lecture refusée par les règles dès `expiresAt` + nettoyage par l'auteur et par tout membre (voir `data-model.md` §2.8 et §10). Le TTL n'est une option qu'avec Blaze, si le risque de conservation physique des photos devait être réduit. *Action PM (facultative)* : ouvrir Firestore > Time-to-live pour constater ce que la console propose ; **si elle demande d'activer la facturation, ne pas continuer**.
5. **Authentication** : garder uniquement e-mail/mot de passe et Google ; ne pas activer la connexion anonyme ; activer si proposée l'option de protection contre l'énumération d'adresses e-mail. Apple Sign-In sera ajouté plus tard (obligatoire sur iOS dès que Google est proposé).
6. **Suivi des quotas** : Firestore > Utilisation, chaque jour de bêta externe. Seuils, ratio lectures par utilisateur actif (> 100 à examiner, > 150 deux jours de suite = signal de bascule), création de comptes anormale, quota de 50 000 lectures atteint : tout est expliqué pour un non-développeur dans [`../docs/dev/surveillance-quotas.md`](../docs/dev/surveillance-quotas.md) (détails chiffrés : `data-model.md` §12).
7. **Ne pas activer** les sauvegardes / restauration à un instant donné de Firestore sans en parler au PM (elles dupliquent des données sensibles).
8. **Octroyer le premium à la main à un testeur** (Spark, avant Blaze) : récupérer son UID (Authentication > Utilisateurs), puis Firestore > Données > collection `entitlements` > ajouter un document dont l'ID est cet UID, avec les champs `active` (booléen `true`), `expiresAt` (horodatage dans le futur), `source` (texte `manual`), `updatedAt` (horodatage). Supprimer le document pour retirer le premium.
9. **Blaze : activé par le PM le 2026-11-11** (question 1 tranchée). **Alerte de budget à vérifier / créer avant le premier déploiement de fonction** : Google Cloud > Facturation > Budgets et alertes, **5 € par mois**, limitée au projet `miff-3d283`, seuils 50 / 90 / 100 %. Une alerte ne plafonne pas la dépense (plafond Preview possible pour les seules fonctions). Pas à pas : [`../docs/dev/deploiement-functions.md`](../docs/dev/deploiement-functions.md) §1. Les signaux d'usage sont dans `surveillance-quotas.md` (§5 sexies pour les fonctions).
10. **Clé APNs** (notifications iOS) et **empreinte SHA** Android : déjà notées « à prévoir plus tard » au CLAUDE.md ; nécessaires seulement pour le push et la connexion Google.
11. **Journal de notifications (CNC-B, NON DÉPLOYÉ)** : règle TTL `notifications.expireAt` (30 jours), **à poser AVANT les règles et les fonctions**, puis règles, **texte légal publié**, fonctions redéployées EN DERNIER : pas à pas [`../docs/dev/deploiement-centre-notifications.md`](../docs/dev/deploiement-centre-notifications.md). Aucun nouveau compte de service, aucun index à créer.

## Garde-fous rappelés

- Aucune clé de service, aucun secret dans le dépôt ni dans les apps.
- Aucune règle ouverte, même temporaire, même « pour tester » : utiliser l'émulateur local.
- Aucun contournement de quota (multi-comptes, projets en série) : un bannissement de projet est pire qu'un passage au plan payant.
