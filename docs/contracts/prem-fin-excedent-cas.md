# Cas de test communs : « ce qui est gardé, ce qui est supprimé » à la fin de Miff+ (PREM-FIN v2)

Source de la règle : `docs/tickets/prem-fin-v2.md` §4. Fichier de données : `docs/contracts/prem-fin-excedent-cas.json` (16 cas, version 1).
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

## Ce que doivent faire Android et iOS

1. Copier **tel quel** le fichier JSON dans les ressources de test (ou le lire depuis `docs/contracts/`), et exécuter **un test par cas** sur leur fonction de calcul local (celle de la bannière et de l'écran « Ce qui sera supprimé »).
2. Comparer les cinq champs de `expected` **avec leur ordre**.
3. Ne **jamais** modifier ce fichier depuis une application : une évolution de la règle passe par `backend-data` (nouvelle `version`) et par les trois plateformes ensemble.
4. Le calcul des apps ne remplace pas celui du serveur : le serveur **recalcule toujours** avant de supprimer, d'après ses propres données (une Miff ou un lieu ajouté après l'affichage de l'écran peut changer la liste).
