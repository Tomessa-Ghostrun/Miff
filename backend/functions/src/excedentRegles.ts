// Regles PURES de la fin d'abonnement Miff+ (PREM-FIN-B v2, ticket docs/tickets/prem-fin-v2.md §4 et §5) : aucune entree/sortie ici (ni Firestore, ni reseau, ni horloge : l'heure est
// passee en argument). Tout est teste directement (test/unit/excedent-regles.test.mjs), y compris les CAS DE TEST COMMUNS aux trois plateformes (docs/contracts/prem-fin-excedent-cas.json) :
//   - la PHASE de l'acces Miff+ d'un compte et l'ELIGIBILITE a la suppression (§5) ;
//   - le CALCUL de ce qui est garde et de ce qui est supprime (§4) : la meme regle sert la banniere des apps, leur ecran et le serveur.

export const JOUR_MS = 24 * 60 * 60 * 1000;
/** Delai de courtoisie entre la fin CONFIRMEE de l'abonnement et la suppression (decision du PM du 2026-12-01, defaut Q1 ; 0 = suppression a la fin). */
export const PURGE_DELAY_DAYS = 7;
/** Formule gratuite : 1 Miff, 3 lieux de confiance, aucune zone de danger (memes valeurs que `FREE_MIFFS` et `FREE_PLACES` des apps). */
export const FREE_MIFFS = 1;
export const FREE_PLACES = 3;
/** Au plus N Miffs supprimees (ou quittees) par execution de `purgerExcedents` (valeur de depart, a mesurer ; le reste est traite le lendemain). */
export const MAX_MIFFS_PAR_EXECUTION = 10;
/** La boucle s'arrete d'elle-meme vers 45 s sur les 60 s autorisees. */
export const BUDGET_TEMPS_MS = 45_000;
/** Bornes de lecture : appartenances d'un compte, lieux de la Miff gardee, acces examines par execution, fenetre de recherche des abonnements termines. */
export const MAX_APPARTENANCES = 100;
export const MAX_LIEUX_LUS = 200;
export const MAX_ACCES_PAR_EXECUTION = 300;
/**
 * Fenetre d'examen : seuls les abonnements dont la fin (max de l'echeance et de la derniere ecriture) est dans [maintenant - delai - 14 jours, maintenant - delai] sont examines.
 * 14 jours = une alerte danger en cours (7 jours au plus) + un arriere de plusieurs jours ; au-dela, un compte non traite n'est plus examine (documente).
 */
export const FENETRE_JOURS = 14;

// --- Formes d'identifiants (un `/` dans un identifiant changerait le document vise : injection de chemin) --------------------------------------------------------------------
export const miffIdValide = (v: unknown): v is string => typeof v === "string" && /^[A-Za-z0-9]{20}$/.test(v);
export const lieuIdValide = (v: unknown): v is string => typeof v === "string" && /^[A-Za-z0-9]{1,20}$/.test(v);
/** Code secret : 12 caracteres parmi 31 symboles (comme `isJoinCode` des regles). */
export const codeValide = (v: unknown): v is string => typeof v === "string" && /^[A-HJ-KM-NP-Z2-9]{12}$/.test(v);

// --- La phase de l'acces Miff+ -----------------------------------------------------------------------------------------------------------------------------------------
/** Document `entitlements/{uid}` tel que lu par le serveur (Dates, jamais de Timestamp ici). */
export interface AccesLu {
  active?: unknown;
  expiresAt?: Date | null;
  updatedAt?: Date | null;
  state?: unknown;
  source?: unknown;
  /** Present seulement apres une suppression de compte. */
  purgeAt?: Date | null;
}

/**
 * - `aucun` : pas de document `entitlements` (un compte qui n'a jamais ete Miff+ n'est JAMAIS touche, D14) ;
 * - `compte_supprime` : compte en cours de suppression (`purgeAt`) : rien a faire ;
 * - `en_cours` : droit Miff+ actif (essai, actif, annule encore actif, grace) : JAMAIS de suppression ;
 * - `attente` : droit coupe mais fin NON confirmee (suspension de paiement `on_hold`, date passee sans notification du store, etat inconnu) : JAMAIS de suppression ;
 * - `termine` : fin CONFIRMEE : source store a l'etat `expired` ou `revoked` (remboursement : meme traitement, Q3), ou acces accorde a la main dont l'echeance est passee.
 */
export type Phase = "aucun" | "compte_supprime" | "en_cours" | "attente" | "termine";
export interface PhaseAcces {
  phase: Phase;
  /** Fin de l'abonnement (phase `termine`) : la plus tardive de l'echeance et de la derniere ecriture de l'acces (la fin d'une suspension de paiement repousse la fin confirmee). */
  fin: Date | null;
  /** Instant a partir duquel la suppression est permise : `fin` + PURGE_DELAY_DAYS. */
  supprimableLe: Date | null;
}

export function phaseAcces(acces: AccesLu | null, maintenant: Date, delaiJours: number = PURGE_DELAY_DAYS): PhaseAcces {
  const vide = (phase: Phase): PhaseAcces => ({ phase, fin: null, supprimableLe: null });
  if (acces === null) return vide("aucun");
  if (acces.purgeAt instanceof Date) return vide("compte_supprime");
  const echeance = acces.expiresAt instanceof Date ? acces.expiresAt : null;
  if (acces.active === true && echeance !== null && echeance.getTime() > maintenant.getTime()) return vide("en_cours");
  if (echeance === null) return vide("attente");
  const confirmee =
    acces.source === "manual" ? echeance.getTime() <= maintenant.getTime() : (acces.source === "app_store" || acces.source === "google_play") && (acces.state === "expired" || acces.state === "revoked");
  if (!confirmee) return vide("attente");
  const ecriture = acces.updatedAt instanceof Date ? acces.updatedAt : echeance;
  const fin = ecriture.getTime() > echeance.getTime() ? ecriture : echeance;
  return { phase: "termine", fin, supprimableLe: new Date(fin.getTime() + delaiJours * JOUR_MS) };
}

/** Eligible : fin confirmee ET delai de courtoisie ecoule. (Les autres conditions, §5 : excedent non vide, alerte en cours, relecture, sont controlees a part.) */
export const supprimableMaintenant = (p: PhaseAcces, maintenant: Date): boolean => p.phase === "termine" && p.supprimableLe !== null && p.supprimableLe.getTime() <= maintenant.getTime();

// --- Le calcul de ce qui est garde et de ce qui est supprime (§4) -----------------------------------------------------------------------------------------
export interface Appartenance {
  miffId: string;
  /** La personne est la CREATRICE de cette Miff (`ownerUid` = son identifiant, lu dans la Miff). */
  creee: boolean;
  /** Date d'entree (fiche de membre, `joinedAt`). */
  depuis: Date;
}
export interface Lieu {
  id: string;
  /** `trusted` (lieu de confiance), `risk` (zone de danger) ou autre. */
  type: unknown;
  creeLe: Date | null;
}
export interface Excedent {
  keep: { miffId: string | null; placeIds: string[] };
  /** Miffs CREEES en excedent : supprimees pour tous leurs membres. De la plus RECENTE a la plus ancienne (ordre de suppression). */
  creeesASupprimer: string[];
  /** Miffs REJOINTES en excedent : la personne en est retiree. De la plus recente a la plus ancienne. */
  rejointesAQuitter: string[];
  /** Lieux de la Miff gardee (si creee par la personne) qui sortent de la formule gratuite, zones de danger comprises. Du plus recent au plus ancien. */
  lieuxASupprimer: string[];
}

const cmp = (a: string, b: string): number => (a < b ? -1 : a > b ? 1 : 0);
const ordreAppartenance = (a: Appartenance, b: Appartenance): number => a.depuis.getTime() - b.depuis.getTime() || cmp(a.miffId, b.miffId);
const ordreLieu = (a: Lieu, b: Lieu): number => (a.creeLe?.getTime() ?? Infinity) - (b.creeLe?.getTime() ?? Infinity) || cmp(a.id, b.id);

/**
 * §4 : on garde la Miff de PLUS ANCIENNE `depuis` (egalite : identifiant croissant), creee ou rejointe ; si elle est creee par la personne, ses 3 lieux de CONFIANCE les plus anciens
 * (`createdAt`, egalite : identifiant croissant). Tout le reste est supprime, les plus recents d'abord ; une zone de danger n'est jamais gardee. `lieuxDeLaGardee` = les lieux de la Miff
 * gardee (ignores si elle n'est pas creee par la personne : ils appartiennent a son createur). Les listes d'entree n'ont pas besoin d'etre triees.
 */
export function calculerExcedent(appartenances: readonly Appartenance[], lieuxDeLaGardee: readonly Lieu[]): Excedent {
  const triees = [...appartenances].sort(ordreAppartenance);
  const gardee = triees[0];
  if (gardee === undefined) return { keep: { miffId: null, placeIds: [] }, creeesASupprimer: [], rejointesAQuitter: [], lieuxASupprimer: [] };
  const autres = triees.slice(FREE_MIFFS).reverse();
  let placeIds: string[] = [];
  let lieuxASupprimer: string[] = [];
  if (gardee.creee) {
    placeIds = lieuxDeLaGardee.filter((l) => l.type === "trusted").sort(ordreLieu).slice(0, FREE_PLACES).map((l) => l.id);
    const gardes = new Set(placeIds);
    lieuxASupprimer = lieuxDeLaGardee.filter((l) => !gardes.has(l.id)).sort((a, b) => ordreLieu(b, a)).map((l) => l.id);
  }
  return {
    keep: { miffId: gardee.miffId, placeIds },
    creeesASupprimer: autres.filter((a) => a.creee).map((a) => a.miffId),
    rejointesAQuitter: autres.filter((a) => !a.creee).map((a) => a.miffId),
    lieuxASupprimer,
  };
}

export const aUnExcedent = (e: Excedent): boolean => e.creeesASupprimer.length > 0 || e.rejointesAQuitter.length > 0 || e.lieuxASupprimer.length > 0;

/** Une alerte « Je suis en danger » est en cours : active et non expiree. Une fonction de securite n'est jamais effacee par une suppression automatique (D10). */
export const alerteEnCours = (alerte: { status: unknown; expiresAt: Date | null }, maintenant: Date): boolean =>
  alerte.status === "active" && alerte.expiresAt !== null && alerte.expiresAt.getTime() > maintenant.getTime();

