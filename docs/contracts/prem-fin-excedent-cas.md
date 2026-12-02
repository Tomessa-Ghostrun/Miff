# Cas de test communs : « ce qui est gardé, ce qui est supprimé » à la fin de Miff+ (PREM-FIN v2)

Source de la règle : `docs/tickets/prem-fin-v2.md` §4. Fichier de données : `docs/contracts/prem-fin-excedent-cas.json` (**26 cas**, version 1 ; C01 à C16 publiés le 2026-12-02, **C17 à C26 ajoutés après la revue** : le format n'a pas changé, seuls des cas ont été ajoutés).
Le **même fichier** est lu par les tests du serveur (`backend/functions/test/unit/excedent-regles.test.mjs`), d'Android et d'iOS : les trois calculs doivent donner **exactement** les mêmes listes, **dans le même ordre**. Implémentation de référence : `backend/functions/src/excedentRegles.ts` (`calculerExcedent`).

## Format

Chaque cas : `id`, `description`, `memberships`, `places`, `expected`.

| Champ | Contenu |
|---|---|
| `memberships[]` | `miffId` (texte), `created` (`true` : la personne a **créé** la Miff, `ownerUid` = elle ; `false` : rejointe), `joinedAt` (ISO 8601 UTC : date d'entrée, fiche de membre). L'ordre du tableau n'a aucun sens (les tests mélangent). |
| `places` | `{ miffId: [ { id, type, createdAt } ] }` : les lieux de **chaque** Miff. `type` = `trusted` (lieu de confiance), `risk` (zone de danger) ou autre valeur (jamais gardée). **Seuls les lieux de la Miff gardée comptent, et seulement si elle est créée par la personne** ; les autres entrées sont là pour prouver qu'elles sont ignorées. |
| `expected.keepMiffId` | Miff gardée : celle de **plus ancienne `joinedAt`** (égalité : `miffId` croissant, ordre des caractères), créée **ou** rejointe. `null` s'il n'y a aucune appartenance. |
| `expected.keepPlaceIds` | Lieux gardés : les 3 lieux `trusted` de plus ancienne `createdAt` (égalité : `id` croissant), **dans cet ordre** (du plus ancien au plus récent). Vide si la Miff gardée est rejointe. |
| `expected.deleteCreatedMiffIds` | Miffs **créées** en trop : supprimées pour tous leurs membres. **Ordre de suppression : de la plus récente à la plus ancienne** (`joinedAt` décroissant, égalité : `miffId` décroissant). |
| `expected.leaveJoinedMiffIds` | Miffs **rejointes** en trop : la personne les quitte. Même ordre. |
| `expected.deletePlaceIds` | Lieux de la Miff gardée à supprimer (zones de danger comprises, jamais gardées) : **du plus récent au plus ancien** (`createdAt` décroissant, égalité : `id` décroissant). |

Un excédent existe dès qu'une des trois dernières listes n'est pas vide (« rien à supprimer » = les trois vides).

## Règles de comparaison (à respecter à l'identique sur les trois plateformes)

1. **Identifiants (Miff, lieu) : comparaison BINAIRE** des chaînes, caractère par caractère (ASCII : chiffres `0-9` < majuscules `A-Z` < minuscules `a-z`). Les identifiants réels sont alphanumériques ASCII (les identifiants de Miff font 20 caractères). **Interdit** : toute comparaison « humaine » ou dépendant de la langue.
   - **Kotlin** : `String.compareTo` (ordre des unités UTF-16, identique au binaire en ASCII) ; **jamais** `compareTo(other, ignoreCase = true)`,`Collator`, `String.CASE_INSENSITIVE_ORDER`.
   - **Swift** : `<` sur `String` (ordre des scalaires Unicode, identique au binaire en ASCII) ; **jamais** `localizedCompare`, `localizedStandardCompare`, `caseInsensitiveCompare`, `compare(_:options:locale:)`.
   - **JavaScript / TypeScript** : opérateurs `<` / `>` ; **jamais** `localeCompare`, `Intl.Collator`.
2. **Dates (`joinedAt`, `createdAt`) : comparaison à la MILLISECONDE.** Les sous-millisecondes (microsecondes d'un `Timestamp` Firestore, nanosecondes d'une chaîne ISO) sont **tronquées avant de comparer** (le serveur lit `Timestamp.toDate()`, qui tronque). Deux dates égales à la milliseconde sont départagées par l'identifiant (règle 1). Android (`Timestamp.toDate().time`) et iOS (`timeIntervalSince1970`, à tronquer en millisecondes entières) doivent tronquer **avant** de comparer.
3. **Lieu sans date de création** (`createdAt` absent ou `null` dans le fichier) : date **inconnue = traitée comme la plus récente** (jamais gardée avant un lieu daté) ; plusieurs lieux sans date sont départagés par l'identifiant croissant.
4. **Ordre de départage général** : date croissante, puis identifiant croissant (binaire). L'ordre de **suppression** est l'inverse exact (le plus récent d'abord).

## Cas ajoutés après la revue (C17 à C26)

| Cas | Ce qu'il fixe |
|---|---|
| C17 | identifiants à casse mixte et chiffres (`A1`, `B1`, `a2`, `b`) : ordre binaire |
| C18 | quatre Miffs de même date : égalité d'ordre de suppression à 3 Miffs ou plus |
| C19 | même date entre une Miff créée (`Z`) et une rejointe (`A`) : l'identifiant décide, la rejointe reste |
| C20 | même date, créée `A` et rejointe `Z` : la créée reste |
| C21 | un lieu sans date de création : traité comme le plus récent |
| C22 | plusieurs lieux sans date : après les lieux datés, départagés par l'identifiant |
| C23 | Miff gardée créée sans aucun lieu (liste vide) |
| C24 | dates d'entrée à une milliseconde d'écart : la date décide |
| C25 | dates d'entrée égales à la milliseconde (nanosecondes différentes) : troncature, l'identifiant décide |
| C26 | dates de lieux : même règle (millisecondes) |

## Ce que doivent faire Android et iOS

1. Copier **tel quel** le fichier JSON dans les ressources de test (ou le lire depuis `docs/contracts/`), et exécuter **un test par cas** sur leur fonction de calcul local (celle de la bannière et de l'écran « Ce qui sera supprimé »).
2. Comparer les cinq champs de `expected` **avec leur ordre**.
3. Ne **jamais** modifier ce fichier depuis une application : une évolution de la règle passe par `backend-data` (nouvelle `version`) et par les trois plateformes ensemble.
4. Le calcul des apps ne remplace pas celui du serveur : le serveur **recalcule toujours** avant de supprimer, d'après ses propres données (une Miff ou un lieu ajouté après l'affichage de l'écran peut changer la liste).
