# Recette PM : fin d'abonnement Miff+, bannière et écran « Ce qui sera supprimé » (Android, PREM-FIN-A)

**Ticket** : `docs/tickets/prem-fin-v2.md` (§10 P1 et P2). **Fiche de conception** : `design/screens/prem-fin-v2.md`. **Appareil** : OPPO Find X5 Lite. **Durée** : environ 20 minutes. Rédigé le 2026-12-02.

**Ce qui n'est PAS testable aujourd'hui** : la suppression elle-même (P3 du ticket) : elle est faite par le serveur, dans une autre PR **non déployée**. Ici on ne vérifie que ce que l'app **annonce**.

## Préparer le compte (une seule fois)

1. Se connecter avec le compte de test. **Lui accorder Miff+ à la main** (`docs/dev/premium-manuel.md`) avec `expiresAt` **dans environ 10 jours** (`active` vrai, `source` = `manual`).
2. Dans l'app, créer **2 Miffs** (la seconde avec un autre compte comme membre si possible) et **5 lieux de confiance** dans la première, dont **une zone de danger** (possible parce que Miff+ est accordé).

## Vérifications

| # | Geste | Résultat attendu |
|---|---|---|
| 1 | Fermer complètement l'app, la rouvrir | Une **bannière grise** en haut du **Feed** : « Après le {date}, ta formule gratuite garde 1 Miff et 3 lieux de confiance », « Voir ce qui change », une croix. Aucun rouge, aucune pastille, aucun son |
| 2 | Onglet **Profil** | La même bannière, **sous** le compte à rebours orange s'il y en a un, **au-dessus** de « Mes Miffs » |
| 3 | Toucher la bannière | Écran **« Ce qui sera supprimé »** : « Ce que tu gardes » (la Miff la plus ancienne, ses 3 lieux de confiance les plus anciens), « Miffs concernées » (la 2e Miff : « Créée par toi : supprimée… »), « Lieux de confiance concernés » (les 2 lieux en trop, la zone de danger : « fait partie de Miff+ »). **Aucune case à cocher**. Pas de bouton (accès accordé par l'équipe : la phrase « Cet accès a été accordé par l'équipe Miff. ») |
| 4 | Retour, toucher la **croix** | La bannière disparaît ; **fermer l'app et la rouvrir** : elle ne revient pas |
| 5 | Ajouter un 6e lieu, fermer l'app, la rouvrir | La bannière **revient** (la liste a changé) |
| 6 | Dans la console, mettre `expiresAt` **dans le passé** (hier) | À la réouverture : « À partir du {date}, ta formule gratuite ne garde que… » (date = fin + 7 jours) ; avec une fin vieille de plus de 7 jours : la même phrase **sans date** |
| 7 | Remettre `expiresAt` à **dans 1 an** | Plus de bannière (rien à annoncer si la fin est à plus de 30 jours) |
| 8 | Taille de police du téléphone au maximum | Rien ne se chevauche, la croix et le lien restent atteignables |
| 9 | TalkBack | La bannière se lit « phrase, Voir ce qui change, bouton » ; la croix « Fermer » |
| 10 | Mode avion, fermer l'app, la rouvrir | La bannière s'affiche avec les dernières informations connues (si l'app les avait lues avant) ou **pas du tout** ; l'écran dit « Dernières informations connues » |

## Avec le faux magasin (APK debug : Réglages > Diagnostic > « Achat Miff+ (faux magasin) »)

Choisir l'état de l'abonnement, puis fermer et rouvrir l'app (le compte doit avoir un excédent comme ci-dessus) :

| État choisi | Bannière | Bouton de l'écran |
|---|---|---|
| Annulé, non expiré | « Après le {date}… » | « Rester sur Miff+ » (page de Google Play) |
| Suspendu | « Si ton paiement ne passe pas… » | « Mettre à jour mon paiement » (page de Google Play), **sans ligne d'aide** |
| Expiré / Remboursé | « À partir du {date}… » | « Reprendre Miff+ » (l'offre) |
| Période de grâce, Actif, Essai | **aucune** | |

Relire chaque texte à voix haute : **« est-ce que je dirais cela à un proche inquiet ? »** (P5).
