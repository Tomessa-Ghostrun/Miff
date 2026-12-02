// Garde-fous de COUT et de SECURITE appliques a TOUTES les fonctions (SRV-1).
// Ce fichier est le seul endroit ou ces valeurs sont decidees ; le test `test/unit/garde-couts.test.mjs` echoue si une
// fonction exportee s'en ecarte (region, maxInstances, delai, memoire, minInstances, retry).
//
// Pourquoi ces valeurs (voir docs/dev/deploiement-functions.md, section "Choix economiques") :
// - region europe-west9 (Paris) : meme region que Firestore ; Paris n'accepte que la 2e generation (OK, c'est ce qu'on utilise).
// - maxInstances bas : c'est le PLAFOND de montee en charge, donc le plafond de depense en cas d'emballement ou d'abus.
// - delai court : une fonction bloquee ne facture pas plus de quelques secondes.
// - memoire minimale : on ne la releve que fonction par fonction, avec une raison ecrite.
import { setGlobalOptions } from "firebase-functions/v2";

export const REGION = "europe-west9";

/** Valeurs appliquees par defaut ET plafonds verifies par les tests (relever un plafond = modifier ce fichier ET le test, en PR). */
export const LIMITES = {
  region: REGION,
  /** Plafond d'instances simultanees d'une fonction. */
  maxInstances: 3,
  /** Plafond d'instances pour une fonction precise, avec raison ecrite (aucune pour l'instant). */
  maxInstancesPlafond: 5,
  /** Les instances "chaudes" permanentes sont facturees meme sans trafic : toujours 0. */
  minInstances: 0,
  timeoutSeconds: 30,
  timeoutSecondsPlafond: 60,
  memory: "128MiB",
  /** Memoire maximale tolerable pour une fonction precise (ex. 256MiB si le SDK Admin manque de memoire). */
  memoryPlafondMiB: 256,
} as const;

/**
 * Nouvelles tentatives automatiques (`retry: true` des declencheurs d'evenements) : DESACTIVEES.
 * Une tentative rejouee en boucle sur une erreur permanente est le scenario classique de facture surprise.
 * Une fonction qui en a besoin doit etre ajoutee ici avec sa raison (et idempotente), jamais en silence.
 */
export const FONCTIONS_AVEC_RETRY_AUTORISEES: readonly string[] = [
  // SRV-7 : traitement IDEMPOTENT PAR CONSTRUCTION (chaque execution relit l'etat chez Google et ecrit cet etat ; un message deja traite est ignore par
  // son identifiant ; une erreur definitive est consommee sans relance, une erreur passagere est abandonnee au bout de 24 h : achatTraitement.ts).
  "recevoirNotificationsGooglePlay",
];

/**
 * Types de declencheurs autorises : fonction appelable (callableTrigger), evenement (eventTrigger, ex. ecriture Firestore), HTTP public (httpsTrigger, une seule fonction : voir
 * FONCTIONS_HTTP_PUBLIQUES_AUTORISEES) et planifie (scheduleTrigger, une seule fonction : voir FONCTIONS_PLANIFIEES_AUTORISEES).
 * Tout autre type (file de taches, blocage d'authentification) exige un ticket qui l'ajoute ICI et dans le test, avec sa raison.
 */
export const DECLENCHEURS_AUTORISES: readonly string[] = ["callableTrigger", "eventTrigger", "httpsTrigger", "scheduleTrigger"];

/**
 * Fonctions PLANIFIEES (scheduleTrigger, Cloud Scheduler) : UNE SEULE, `purgerExcedents` (PREM-FIN-B v2, ticket docs/tickets/prem-fin-v2.md §5, §11). Raison : supprimer, a la fin CONFIRMEE d'un abonnement (+ delai de courtoisie), ce qui depasse la formule gratuite, SANS qu'aucune
 * application ne soit ouverte (D3 du ticket) ; seule facon de detecter aussi l'echeance d'un acces accorde a la main, qui n'est l'objet d'aucune ecriture. Une fonction planifiee tourne sans qu'aucun utilisateur ne l'appelle : toute autre est refusee par garde-couts.test.mjs. Le nombre de
 * fonctions planifiees ne doit jamais depasser le quota gratuit de Cloud Scheduler (3 taches par compte de facturation, partage possible avec un autre projet).
 */
export const FONCTIONS_PLANIFIEES_AUTORISEES: readonly string[] = ["purgerExcedents"];

/**
 * Fonctions HTTP PUBLIQUES (httpsTrigger, joignables sans connexion ni App Check) : UNE SEULE, SRV-7. Apple envoie ses notifications serveur V2 a une URL publique
 * que l'on ne peut pas proteger par un jeton : la protection est la verification de la signature JWS (chaine de certificats Apple), faite AVANT tout acces a Firestore
 * (achatApple.ts, recevoirNotificationsApple.ts). Toute autre fonction HTTP publique est refusee par garde-couts.test.mjs.
 */
export const FONCTIONS_HTTP_PUBLIQUES_AUTORISEES: readonly string[] = ["recevoirNotificationsApple"];

/**
 * Fonctions autorisees a tourner avec l'identite PAR DEFAUT du projet : AUCUNE. La seule qui en beneficiait (`ping`, fonction de demonstration
 * SRV-1) a ete retiree. Toute fonction declare un compte de service DEDIE (option serviceAccount, litteral) ; le test garde-couts.test.mjs le verifie.
 */
export const FONCTIONS_IDENTITE_PAR_DEFAUT_AUTORISEES: readonly string[] = [];

// Identite d'execution : par defaut, le compte "Compute" par defaut du projet, qui a SOUVENT le role Editeur (tres large).
// Toute fonction cree donc un compte de service DEDIE aux roles minimaux et le branche
// avec l'option `serviceAccount` (nom du compte dedie, JAMAIS une cle, JAMAIS le compte par defaut). Voir docs/dev/secrets.md.
// Le test garde-couts.test.mjs n'accepte `serviceAccount` que sous cette forme.

setGlobalOptions({
  region: LIMITES.region,
  maxInstances: LIMITES.maxInstances,
  minInstances: LIMITES.minInstances,
  timeoutSeconds: LIMITES.timeoutSeconds,
  memory: LIMITES.memory,
  // Fonctions appelables : App Check exige par defaut (appelable.ts le repose aussi explicitement).
  enforceAppCheck: true,
});

// ---------------------------------------------------------------------------------------------------------------------------------
// Fonction de notification des updates (SRV-4B, ticket docs/tickets/notification-update-membres.md §10).
// Compte de service : notify-update@miff-3d283.iam.gserviceaccount.com (litteral dans notifierUpdate.ts, a creer par le PM : deploiement-functions.md §1.4).
// ---------------------------------------------------------------------------------------------------------------------------------
/**
 * Limites propres a la fonction de notification. Le ticket parlait de 10 instances ; 5 (= le plafond du garde, deja prevu pour "une fonction precise")
 * suffit : memoire 256 Mio => 1 demande a la fois par instance (concurrence 1), ~0,3 a 1 s par evenement => ~5 a 15 evenements par seconde, soit
 * plus de 100 000 evenements par heure, alors que l'estimation du ticket est de 20 000 PAR JOUR a 10 000 utilisateurs actifs par jour.
 * 256 Mio : le SDK Admin (Firestore + messagerie) est a l'etroit dans 128 Mio. Delai : 30 s (valeur globale), largement au-dessus des 2 reprises (2 s).
 * Relever ces valeurs = modifier LIMITES (plafonds) ET le test, dans une PR (voir docs/dev/deploiement-functions.md §9).
 */
export const LIMITES_NOTIFICATION = {
  maxInstances: LIMITES.maxInstancesPlafond,
  memory: "256MiB",
} as const;

// ---------------------------------------------------------------------------------------------------------------------------------
// Premium reel (SRV-7, ticket docs/tickets/premium-achat-reel.md §10) : cinq fonctions, UN compte de service dedie `billing-sync`, sans cle.
// Litteral du compte ecrit dans le fichier de chaque declencheur (exige par garde-couts.test.mjs) ; la constante ci-dessous sert a l'usurpation
// d'identite de repli (jetonsGoogle.ts) et est comparee a ces litteraux par le test.
// ---------------------------------------------------------------------------------------------------------------------------------
export const COMPTE_SERVICE_FACTURATION = "billing-sync@miff-3d283.iam.gserviceaccount.com";

/**
 * Limites des fonctions de facturation : 3 instances au plus (valeur globale), 256 Mio (le SDK Admin + la bibliotheque Apple depassent probablement
 * 128 Mio : a mesurer), 30 s. Volume attendu : quelques appels par abonne et par mois (ticket §17) ; 3 instances suffisent largement, et un plafond bas
 * borne la depense si le point d'entree public d'Apple est martele.
 */
export const LIMITES_FACTURATION = {
  maxInstances: LIMITES.maxInstances,
  memory: "256MiB",
} as const;

// ---------------------------------------------------------------------------------------------------------------------------------
// Fin d'abonnement Miff+ (PREM-FIN-B v2, ticket docs/tickets/prem-fin-v2.md §5, §11) : UNE fonction PLANIFIEE (`purgerExcedents`), UN compte de service dedie `prem-fin-sync`, sans cle,
// sans secret. AUCUNE fonction appelable : la fonction qui supprime n'est jamais joignable depuis un telephone. Litteral ecrit dans le fichier de la fonction (exige par
// garde-couts.test.mjs) ; la constante ci-dessous est comparee a ce litteral par le test.
// ---------------------------------------------------------------------------------------------------------------------------------
export const COMPTE_SERVICE_PURGE = "prem-fin-sync@miff-3d283.iam.gserviceaccount.com";

/**
 * Limites de la fonction planifiee : UNE instance (jamais deux purges en meme temps), 256 Mio (SDK Admin + lectures par lots), 60 s (plafond du garde-fou) ; la boucle s'arrete
 * d'elle-meme vers 45 s (excedentRegles.BUDGET_TEMPS_MS), au plus N Miffs par execution.
 */
export const LIMITES_PURGE = {
  maxInstances: 1,
  memory: "256MiB",
  timeoutSeconds: LIMITES.timeoutSecondsPlafond,
} as const;
