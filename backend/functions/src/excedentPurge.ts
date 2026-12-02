// Suppression de l'excedent a la FIN d'un abonnement Miff+ (PREM-FIN-B v2, ticket docs/tickets/prem-fin-v2.md §4, §5, §9, §11) : la SEULE partie du code qui supprime des Miffs, des lieux
// ou des fiches de membres pour la fin d'un abonnement. Appelee UNIQUEMENT par la fonction planifiee `purgerExcedents` (compte `prem-fin-sync`) : aucune fonction appelable, aucun point
// d'entree public, aucune entree d'un client (la fonction ne recoit rien, calcule tout depuis ses propres lectures).
//
// REGLES (criteres FB2 a FB11) :
//  - eligible : l'acces `entitlements/{uid}` existe ; fin CONFIRMEE (source store a l'etat `expired` ou `revoked`, ou acces a la main dont l'echeance est passee), delai de
//    courtoisie PURGE_DELAY_DAYS ecoule ; JAMAIS pendant l'essai annule encore actif, la grace, la suspension de paiement ni une date passee non confirmee par le store ; jamais si un
//    achat valide est memorise pour le compte ; jamais un compte qui n'a jamais eu d'acces ;
//  - AVANT chaque suppression (une Miff, les lieux, un depart), la fonction RELIT dans la MEME transaction l'acces, les achats, les appartenances, les Miffs (`ownerUid` = le compte),
//    et RECALCULE l'excedent (excedentRegles.calculerExcedent) : une cible qui n'est plus en excedent, un droit retabli, un createur different ANNULENT l'operation ;
//  - une alerte « Je suis en danger » non expiree dans la Miff (ou de la personne dans la Miff a quitter) REPORTE au lendemain : jamais effacee par une suppression automatique ;
//  - jamais une Miff dont le compte n'est pas le createur, jamais la Miff gardee, jamais un lieu garde, jamais la fiche d'une autre personne ;
//  - les INDEX D'APPARTENANCE des membres sont CONSERVES (leur app les nettoie au lancement et affiche le message d'acces perdu : data-model.md §8 « Nettoyage au lancement ») ;
//  - une Miff creee en exces : la decision (pierre tombale `{ deletedAt, nettoye: false }`, code et document de la Miff supprimes) est UNE transaction ; le nettoyage des
//    sous-collections suit et marque la pierre tombale `nettoye: true` ; la REPRISE (interruption) interroge `miffsDeleted where nettoye == false`, sans dependre d'aucune fiche ;
//  - travail borne : au plus N Miffs et environ 45 s par execution ; le reste est repris le lendemain (jamais avance) ; interrupteur `billingConfig/options.purgeExcedents` : tant
//    qu'il n'est pas `true`, la fonction CALCULE et journalise sans rien supprimer (a blanc).
import { type DocumentReference, type DocumentSnapshot, type Firestore, Timestamp, type Query, type QuerySnapshot, type Transaction } from "firebase-admin/firestore";
import { cheminAcces, CHEMIN_CONFIG_OPTIONS, COLLECTION_ACHATS, uidValide } from "./achatChemins.js";
import { journaliser } from "./journal.js";
import {
  cheminAlerte,
  cheminAppartenances,
  cheminCode,
  cheminCollectionMiff,
  cheminCompteurDemandes,
  cheminDemande,
  cheminMembre,
  cheminMiff,
  cheminPhoto,
  cheminPierreTombale,
  cheminPosition,
  COLLECTION_PIERRES_TOMBALES,
  cheminStatut,
  COLLECTION_ACCES,
  SOUS_COLLECTIONS_MIFF,
} from "./excedentChemins.js";
import {
  alerteEnCours,
  aUnExcedent,
  BUDGET_TEMPS_MS,
  calculerExcedent,
  codeValide,
  FENETRE_JOURS,
  JOUR_MS,
  MAX_ACCES_PAR_EXECUTION,
  MAX_APPARTENANCES,
  MAX_LIEUX_LUS,
  MAX_MIFFS_PAR_EXECUTION,
  miffIdValide,
  phaseAcces,
  PURGE_DELAY_DAYS,
  supprimableMaintenant,
  type AccesLu,
  type Appartenance,
  type Excedent,
  type Lieu,
} from "./excedentRegles.js";

/** Dependances : Firestore, horloge, chronometre (injectes : tout est teste a l'emulateur avec une horloge simulee). */
export interface DepsPurge {
  db: Firestore;
  maintenant: () => Date;
  /** Chronometre en millisecondes (budget de temps). */
  chrono: () => number;
  /** Delai de courtoisie en jours (defaut : PURGE_DELAY_DAYS ; 0 = suppression a la fin) : injecte pour les tests. */
  delaiJours?: number;
}
export interface OptionsPurge {
  /** N : Miffs supprimees ou quittees au plus par execution. */
  maxMiffs?: number;
  /** Budget de temps (ms) apres lequel la boucle s'arrete d'elle-meme. */
  budgetMs?: number;
  /** Force le mode a blanc ou reel (par defaut : l'interrupteur `billingConfig/options.purgeExcedents`). */
  actif?: boolean;
}

/** Compteurs de lectures et d'ecritures Firestore (journalises par nombres seulement ; mesures de cout du ticket FB12). */
export class Bilan {
  lectures = 0;
  ecritures = 0;
}
/** Bilan d'une execution : des NOMBRES seulement (journalises tels quels, jamais un identifiant). */
export interface BilanPurge {
  /** Acces examines (fin d'abonnement dans la fenetre). */
  acces: number;
  /** Comptes dont la suppression est permise (fin confirmee + delai) et qui ont un excedent. */
  concernes: number;
  /** Miffs creees supprimees ou Miffs rejointes quittees. */
  miffs: number;
  /** Lieux supprimes dans la Miff gardee. */
  lieux: number;
  /** Miffs reportees (alerte en cours) ou operations annulees (droit retabli, etat modifie). */
  reportes: number;
  annules: number;
  /** Operations eligibles non traitees faute de budget (signal : si l'arriere depasse 2 jours, passer a une execution toutes les 6 heures). */
  arriere: number;
  /** Mode a blanc : comptes qui AURAIENT ete traites. */
  aBlanc: number;
  erreurs: number;
  interrompu: boolean;
  lectures: number;
  ecritures: number;
}

interface Budget {
  miffsRestants: number;
  horsTemps: () => boolean;
}
type Issue = "ok" | "reporte" | "annule";

const PAGE = 200;
const PAGE_ACCES = 100;
const MAX_PAGES_ACCES = 10;
const MAX_NETTOYAGES = 50;
const MAX_PAGES_SUPPRESSION = 50;
const MAX_LIEUX_SUPPRIMES = 400;

const ts = (d: Date): Timestamp => Timestamp.fromDate(d);
const dateDe = (v: unknown): Date | null => (v instanceof Timestamp ? v.toDate() : null);
const delaiDe = (deps: DepsPurge): number => deps.delaiJours ?? PURGE_DELAY_DAYS;

async function lireDocs(tx: Transaction, bilan: Bilan, ...refs: DocumentReference[]): Promise<DocumentSnapshot[]> {
  if (refs.length === 0) return [];
  bilan.lectures += refs.length;
  return tx.getAll(...refs);
}
async function lireRequete(tx: Transaction, bilan: Bilan, requete: Query): Promise<QuerySnapshot> {
  const r = await tx.get(requete);
  bilan.lectures += Math.max(1, r.size);
  return r;
}

/** Document `entitlements/{uid}` lu par le serveur (jamais ecrit ici). */
export function lireAcces(snap: DocumentSnapshot): AccesLu | null {
  if (!snap.exists) return null;
  return {
    active: snap.get("active"),
    expiresAt: dateDe(snap.get("expiresAt")),
    updatedAt: dateDe(snap.get("updatedAt")),
    state: snap.get("state"),
    source: snap.get("source"),
    purgeAt: dateDe(snap.get("purgeAt")),
  };
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Lecture : droit et excedent (dans la transaction de l'appelant)
// ---------------------------------------------------------------------------------------------------------------------------------
/**
 * Relit l'acces ET les achats memorises du compte : la suppression est permise seulement si la fin est confirmee, le delai de courtoisie ecoule, et qu'aucun achat valide n'est
 * memorise (un acces a la main expire peut coexister avec un achat plus tardif que le serveur n'a pas encore applique : precedence de premium-achat-reel.md §9.1).
 */
async function suppressionPermise(tx: Transaction, deps: DepsPurge, bilan: Bilan, uid: string, maintenant: Date): Promise<boolean> {
  const [sAcces] = await lireDocs(tx, bilan, deps.db.doc(cheminAcces(uid)));
  if (!supprimableMaintenant(phaseAcces(lireAcces(sAcces as DocumentSnapshot), maintenant, delaiDe(deps)), maintenant)) return false;
  const achats = await lireRequete(tx, bilan, deps.db.collection(COLLECTION_ACHATS).where("uid", "==", uid).limit(20));
  return !achats.docs.some((a) => a.get("active") === true && (dateDe(a.get("expiresAt"))?.getTime() ?? 0) > maintenant.getTime());
}

export interface Lecture {
  excedent: Excedent;
  /** Miffs encore valides de la personne : creee ou non, code d'invitation. */
  miffs: Map<string, { creee: boolean; code: string | null }>;
  /** `false` : une date d'entree (`joinedAt` de la fiche de membre) est absente ou illisible : la Miff gardee ne peut pas etre determinee avec certitude, on ne fait RIEN pour ce compte. */
  fiable: boolean;
}

/** Appartenances de la personne (index lus, jamais ecrits), Miffs, fiches de membre, lieux de la Miff gardee : tout depuis les donnees du serveur, jamais d'une entree d'un client. */
export async function lireExcedent(tx: Transaction, deps: DepsPurge, bilan: Bilan, uid: string, maintenant: Date): Promise<Lecture> {
  const { db } = deps;
  const index = await lireRequete(tx, bilan, db.collection(cheminAppartenances(uid)).limit(MAX_APPARTENANCES));
  const depuisIndex = new Map<string, Date>();
  for (const d of index.docs) {
    const miffId: unknown = d.get("miffId");
    if (!miffIdValide(miffId)) continue;
    const quand = dateDe(d.get("joinedAt")) ?? maintenant;
    const connu = depuisIndex.get(miffId);
    if (connu === undefined || quand.getTime() < connu.getTime()) depuisIndex.set(miffId, quand);
  }
  const ids = [...depuisIndex.keys()];
  const miffs = await lireDocs(tx, bilan, ...ids.map((id) => db.doc(cheminMiff(id))));
  const membres = await lireDocs(tx, bilan, ...ids.map((id) => db.doc(cheminMembre(id, uid))));
  const infos = new Map<string, { creee: boolean; code: string | null }>();
  const appartenances: Appartenance[] = [];
  let fiable = true;
  ids.forEach((id, i) => {
    const miff = miffs[i] as DocumentSnapshot;
    const membre = membres[i] as DocumentSnapshot;
    // Une Miff disparue, ou un index orphelin (membre retire), n'est pas une appartenance : ignore.
    if (!miff.exists || !membre.exists) return;
    const creee = miff.get("ownerUid") === uid;
    const code: unknown = miff.get("joinCode");
    infos.set(id, { creee, code: codeValide(code) ? code : null });
    // Date d'entree : celle de la FICHE de membre, jamais une valeur de remplacement (une date inventee pourrait designer la mauvaise Miff gardee, donc en supprimer une bonne).
    const depuis = dateDe(membre.get("joinedAt"));
    if (depuis === null) fiable = false;
    else appartenances.push({ miffId: id, creee, depuis });
  });
  if (!fiable) return { excedent: calculerExcedent([], []), miffs: infos, fiable: false };

  let excedent = calculerExcedent(appartenances, []);
  if (excedent.keep.miffId !== null && infos.get(excedent.keep.miffId)?.creee === true) {
    const lieux = await lireRequete(tx, bilan, db.collection(cheminCollectionMiff(excedent.keep.miffId, "places")).limit(MAX_LIEUX_LUS));
    const liste: Lieu[] = lieux.docs.map((d) => ({ id: d.id, type: d.get("type"), creeLe: dateDe(d.get("createdAt")) }));
    excedent = calculerExcedent(appartenances, liste);
  }
  return { excedent, miffs: infos, fiable: true };
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Execution quotidienne
// ---------------------------------------------------------------------------------------------------------------------------------
export async function purgerExcedents(deps: DepsPurge, options: OptionsPurge = {}): Promise<BilanPurge> {
  const debut = deps.chrono();
  const b = new Bilan();
  const bilan: BilanPurge = { acces: 0, concernes: 0, miffs: 0, lieux: 0, reportes: 0, annules: 0, arriere: 0, aBlanc: 0, erreurs: 0, interrompu: false, lectures: 0, ecritures: 0 };
  const budget: Budget = {
    miffsRestants: options.maxMiffs ?? MAX_MIFFS_PAR_EXECUTION,
    horsTemps: () => deps.chrono() - debut >= (options.budgetMs ?? BUDGET_TEMPS_MS),
  };
  const maintenant = deps.maintenant();
  // Interrupteur : tant qu'il n'est pas explicitement `true`, la fonction ne supprime RIEN (a blanc). Defaut sur : on n'efface jamais par un cas inattendu.
  let actif = options.actif;
  if (actif === undefined) {
    const config = await deps.db.doc(CHEMIN_CONFIG_OPTIONS).get();
    b.lectures += 1;
    actif = config.exists && config.get("purgeExcedents") === true;
  }

  // 1. NETTOYAGES A FINIR (decision deja prise un autre jour, Miff deja supprimee) : pierres tombales posees par le serveur et pas encore marquees `nettoye`. Ils ne comptent pas dans
  // les N Miffs. Requete d'egalite sur un seul champ (index automatique) ; les pierres tombales des clients n'ont pas ce champ et ne sont jamais retournees.
  if (actif) await reprendreNettoyages(deps, budget, b, bilan);

  // 2. ACCES dont la fin tombe dans la FENETRE : `fin` = max(echeance, derniere ecriture) est dans [maintenant - delai - 14 j, maintenant - delai]. `fin` est l'un des deux champs : on
  // parcourt donc `expiresAt` PUIS `updatedAt` sur cette plage (un seul champ chacun : index automatiques, aucun index compose), par pages, jusqu'a la fin de la plage, au plafond
  // d'acces ou au budget de temps (jamais une requete unique plafonnee : le surplus est repris le lendemain, et SIGNALE).
  const delai = delaiDe(deps);
  const finFenetre = ts(new Date(maintenant.getTime() - delai * JOUR_MS));
  const debutFenetre = ts(new Date(maintenant.getTime() - (delai + FENETRE_JOURS) * JOUR_MS));
  const vus = new Map<string, true>();
  for (const champ of ["expiresAt", "updatedAt"] as const) {
    let apres: DocumentSnapshot | null = null;
    pages: for (let page = 0; page < MAX_PAGES_ACCES; page++) {
      let requete = deps.db.collection(COLLECTION_ACCES).where(champ, ">=", debutFenetre).where(champ, "<=", finFenetre).orderBy(champ).limit(PAGE_ACCES);
      if (apres !== null) requete = requete.startAfter(apres);
      const lot = await requete.get();
      b.lectures += Math.max(1, lot.size);
      if (lot.empty) break;
      for (const d of lot.docs) {
        if (budget.horsTemps() || vus.size >= MAX_ACCES_PAR_EXECUTION) {
          bilan.interrompu = true;
          break pages;
        }
        if (vus.has(d.id) || !uidValide(d.id)) continue;
        vus.set(d.id, true);
        bilan.acces += 1;
        if (!supprimableMaintenant(phaseAcces(lireAcces(d), maintenant, delai), maintenant)) continue;
        try {
          await traiterCompte(deps, d.id, actif, budget, b, bilan);
        } catch {
          // Aucun detail dans le journal (il pourrait contenir un chemin, donc un identifiant) ; le lendemain reprend.
          bilan.erreurs += 1;
          journaliser("warn", "excedent.erreur", { resultat: "erreur" });
        }
      }
      apres = lot.docs[lot.docs.length - 1] ?? null;
      if (lot.size < PAGE_ACCES) break;
    }
  }

  bilan.lectures = b.lectures;
  bilan.ecritures = b.ecritures;
  journaliser("info", "excedent.bilan", {
    resultat: bilan.erreurs > 0 ? "erreur" : "ok",
    examines: bilan.acces,
    nombre: bilan.concernes,
    purges: bilan.miffs,
    ecartes: bilan.reportes + bilan.annules,
    lectures: bilan.lectures,
    ecritures: bilan.ecritures,
    dureeMs: deps.chrono() - debut,
  });
  if (!actif && bilan.aBlanc > 0) journaliser("info", "excedent.a_blanc", { resultat: "ok", motif: "desactive", nombre: bilan.aBlanc });
  // Signal « arriere » : des suppressions eligibles non traitees (budget de Miffs), OU la boucle s'est arretee avant la fin (budget de temps, plafond d'acces).
  if (bilan.arriere > 0 || bilan.interrompu) journaliser("warn", "excedent.arriere", { resultat: "refuse", motif: "arriere", nombre: bilan.arriere, examines: bilan.acces });
  return bilan;
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Un compte
// ---------------------------------------------------------------------------------------------------------------------------------
async function traiterCompte(deps: DepsPurge, uid: string, actif: boolean, budget: Budget, b: Bilan, bilan: BilanPurge): Promise<void> {
  const maintenant = deps.maintenant();
  // Calcul en lecture seule (aucune ecriture) : ce qui est en exces, d'apres les donnees du serveur.
  const lecture = await deps.db.runTransaction((tx) => lireExcedent(tx, deps, b, uid, maintenant), { readOnly: true });
  // Une date d'entree manquante ou illisible : on ne devine rien, on ne fait RIEN pour ce compte (le journal compte l'annulation).
  if (!lecture.fiable) {
    bilan.annules += 1;
    return;
  }
  const e = lecture.excedent;
  if (!aUnExcedent(e)) return;
  bilan.concernes += 1;
  if (!actif) {
    bilan.aBlanc += 1;
    return;
  }
  // 1. Miffs creees en exces : les dernieres ajoutees d'abord.
  for (const id of e.creeesASupprimer) {
    if (budget.miffsRestants <= 0 || budget.horsTemps()) return void arriere(budget, bilan);
    const issue = await supprimerMiffCreee(deps, uid, id, b);
    if (!(suite(issue, budget, bilan))) return;
  }
  // 2. Lieux en exces de la Miff gardee (zones de danger comprises).
  if (e.lieuxASupprimer.length > 0) {
    const n = await supprimerLieuxEnExces(deps, uid, b);
    if (n === null) {
      bilan.annules += 1;
      return;
    }
    bilan.lieux += n;
  }
  // 3. Miffs rejointes en exces : la personne en est retiree (comme un « Quitter » : code non renouvele, QM16 ; index conserve).
  for (const id of e.rejointesAQuitter) {
    if (budget.miffsRestants <= 0 || budget.horsTemps()) return void arriere(budget, bilan);
    const issue = await quitterMiffRejointe(deps, uid, id, b);
    if (!(suite(issue, budget, bilan))) return;
  }
}

function arriere(budget: Budget, bilan: BilanPurge): void {
  bilan.arriere += 1;
  bilan.interrompu = bilan.interrompu || budget.horsTemps();
}
/** Compte le resultat d'une operation ; `false` = arreter ce compte (etat modifie, droit retabli). */
function suite(issue: Issue, budget: Budget, bilan: BilanPurge): boolean {
  if (issue === "annule") {
    bilan.annules += 1;
    return false;
  }
  if (issue === "reporte") {
    bilan.reportes += 1;
    journaliser("info", "excedent.reporte", { resultat: "refuse", motif: "alerte_en_cours" });
    return true;
  }
  budget.miffsRestants -= 1;
  bilan.miffs += 1;
  return true;
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Une Miff creee en exces
// ---------------------------------------------------------------------------------------------------------------------------------
export async function supprimerMiffCreee(deps: DepsPurge, uid: string, miffId: string, b: Bilan): Promise<Issue> {
  const { db } = deps;
  const refMiff = db.doc(cheminMiff(miffId));
  const refTombe = db.doc(cheminPierreTombale(miffId));
  const decision = await db.runTransaction(async (tx): Promise<Issue> => {
    const maintenant = deps.maintenant();
    // D4 : l'abonnement est RELU ici, dans la meme transaction que la decision de supprimer ; l'excedent est RECALCULE.
    if (!(await suppressionPermise(tx, deps, b, uid, maintenant))) return "annule";
    const lecture = await lireExcedent(tx, deps, b, uid, maintenant);
    // Jamais la Miff gardee, jamais une Miff qui n'est pas en exces, jamais une Miff dont le compte n'est pas le createur (`creee` vient de `ownerUid`, lu dans la Miff).
    if (!lecture.excedent.creeesASupprimer.includes(miffId) || lecture.miffs.get(miffId)?.creee !== true) return "annule";
    const [sMiff] = await lireDocs(tx, b, refMiff);
    if (!(sMiff as DocumentSnapshot).exists || (sMiff as DocumentSnapshot).get("ownerUid") !== uid) return "annule";
    // Une alerte « Je suis en danger » en cours n'est jamais effacee par une suppression automatique : report au lendemain.
    const alertes = await lireRequete(tx, b, db.collection(cheminCollectionMiff(miffId, "alerts")).where("status", "==", "active"));
    if (alertes.docs.some((a) => alerteEnCours({ status: a.get("status"), expiresAt: dateDe(a.get("expiresAt")) }, maintenant))) return "reporte";
    const code = lecture.miffs.get(miffId)?.code ?? null;
    const refCode = code === null ? null : db.doc(cheminCode(code));
    const sCode = refCode === null ? null : ((await lireDocs(tx, b, refCode))[0] as DocumentSnapshot);
    // --- ecritures : le point de non-retour (la Miff n'existe plus, son identifiant ne servira plus jamais, son code ne rouvre plus rien) ---
    // `nettoye: false` : marqueur de reprise POSE PAR LE SERVEUR dans la pierre tombale elle-meme (les pierres tombales des clients n'ont que `deletedAt`).
    tx.set(refTombe, { deletedAt: ts(maintenant), nettoye: false });
    const codeDeCetteMiff = refCode !== null && sCode !== null && sCode.exists && sCode.get("miffId") === miffId;
    if (refCode !== null && codeDeCetteMiff) tx.delete(refCode);
    tx.delete(refMiff);
    b.ecritures += 2 + (codeDeCetteMiff ? 1 : 0);
    return "ok";
  });
  if (decision !== "ok") return decision;
  await nettoyerMiff(db, miffId, b);
  return "ok";
}

/**
 * Nettoyage d'une Miff dont la suppression est DECIDEE (pierre tombale posee par le serveur, document supprime) : sous-collections par pages, `members` en dernier, puis la pierre
 * tombale est marquee `nettoye: true`. Aucun index d'appartenance n'est touche. Idempotent ; ne fait RIEN sans pierre tombale ni si le document de la Miff existe encore.
 * La reprise ne depend d'aucune fiche de membre : elle s'appuie sur `miffsDeleted where nettoye == false` (reprendreNettoyages).
 */
export async function nettoyerMiff(db: Firestore, miffId: string, b: Bilan): Promise<boolean> {
  const refTombe = db.doc(cheminPierreTombale(miffId));
  const [sMiff, sTombe] = await db.getAll(db.doc(cheminMiff(miffId)), refTombe);
  b.lectures += 2;
  if ((sMiff as DocumentSnapshot).exists || !(sTombe as DocumentSnapshot).exists) return false;
  for (const nom of SOUS_COLLECTIONS_MIFF) await supprimerCollection(db, cheminCollectionMiff(miffId, nom), b);
  await refTombe.update({ nettoye: true });
  b.ecritures += 1;
  return true;
}

/** Reprend les nettoyages decides un autre jour et non termines (interruption, delai depasse). Ils ne comptent pas dans les N Miffs. */
async function reprendreNettoyages(deps: DepsPurge, budget: Budget, b: Bilan, bilan: BilanPurge): Promise<void> {
  try {
    const restes = await deps.db.collection(COLLECTION_PIERRES_TOMBALES).where("nettoye", "==", false).limit(MAX_NETTOYAGES).get();
    b.lectures += Math.max(1, restes.size);
    for (const d of restes.docs) {
      if (budget.horsTemps()) {
        bilan.interrompu = true;
        return;
      }
      if (!miffIdValide(d.id)) continue;
      try {
        await nettoyerMiff(deps.db, d.id, b);
      } catch {
        bilan.erreurs += 1;
        journaliser("warn", "excedent.erreur", { resultat: "erreur" });
      }
    }
  } catch {
    bilan.erreurs += 1;
    journaliser("warn", "excedent.erreur", { resultat: "erreur" });
  }
}

/** Supprime une collection par pages. */
async function supprimerCollection(db: Firestore, chemin: string, b: Bilan): Promise<void> {
  for (let page = 0; page < MAX_PAGES_SUPPRESSION; page++) {
    const lot = await db.collection(chemin).limit(PAGE).get();
    b.lectures += Math.max(1, lot.size);
    if (lot.empty) return;
    const ecriture = db.batch();
    for (const d of lot.docs) ecriture.delete(d.ref);
    await ecriture.commit();
    b.ecritures += lot.size;
    if (lot.size < PAGE) return;
  }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Les lieux en exces de la Miff gardee
// ---------------------------------------------------------------------------------------------------------------------------------
/** Nombre de lieux supprimes ; `null` si l'operation est annulee (droit retabli, etat modifie). */
export async function supprimerLieuxEnExces(deps: DepsPurge, uid: string, b: Bilan): Promise<number | null> {
  const { db } = deps;
  return db.runTransaction(async (tx): Promise<number | null> => {
    const maintenant = deps.maintenant();
    if (!(await suppressionPermise(tx, deps, b, uid, maintenant))) return null;
    const lecture = await lireExcedent(tx, deps, b, uid, maintenant);
    const gardee = lecture.excedent.keep.miffId;
    if (gardee === null || lecture.miffs.get(gardee)?.creee !== true || lecture.excedent.lieuxASupprimer.length === 0) return null;
    const lieux = await lireRequete(tx, b, db.collection(cheminCollectionMiff(gardee, "places")).limit(MAX_LIEUX_LUS));
    const aSupprimer = new Set(lecture.excedent.lieuxASupprimer);
    const cibles = lieux.docs.filter((d) => aSupprimer.has(d.id)).slice(0, MAX_LIEUX_SUPPRIMES);
    // Garde-fou : un lieu de l'ensemble garde n'est jamais supprime.
    const gardes = new Set(lecture.excedent.keep.placeIds);
    if (cibles.some((d) => gardes.has(d.id))) return null;
    for (const d of cibles) tx.delete(d.ref);
    b.ecritures += cibles.length;
    return cibles.length;
  });
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Une Miff rejointe en exces : la personne en est retiree
// ---------------------------------------------------------------------------------------------------------------------------------
export async function quitterMiffRejointe(deps: DepsPurge, uid: string, miffId: string, b: Bilan): Promise<Issue> {
  const { db } = deps;
  const refAlerte = db.doc(cheminAlerte(miffId, uid));
  const refMembre = db.doc(cheminMembre(miffId, uid));
  const refsDemandes = ([1, 2, 3] as const).map((k) => db.doc(cheminDemande(miffId, uid, k)));
  const refCompteur = db.doc(cheminCompteurDemandes(miffId));
  return db.runTransaction(async (tx): Promise<Issue> => {
    const maintenant = deps.maintenant();
    if (!(await suppressionPermise(tx, deps, b, uid, maintenant))) return "annule";
    const lecture = await lireExcedent(tx, deps, b, uid, maintenant);
    // Jamais la Miff gardee, jamais une Miff dont le compte est le createur (celle-la se SUPPRIME, apres ses propres controles).
    if (!lecture.excedent.rejointesAQuitter.includes(miffId) || lecture.miffs.get(miffId)?.creee !== false) return "annule";
    const [sAlerte, sCompteur, ...sDemandes] = await lireDocs(tx, b, refAlerte, refCompteur, ...refsDemandes);
    if ((sAlerte as DocumentSnapshot).exists) {
      const a = sAlerte as DocumentSnapshot;
      if (alerteEnCours({ status: a.get("status"), expiresAt: dateDe(a.get("expiresAt")) }, maintenant)) return "reporte";
    }
    // --- ecritures : exactement le lot « Quitter » (fiche, statut, photo, position, alerte) + les demandes de lieu de la personne et leur compteur ; l'index est CONSERVE ---
    let ecritures = 0;
    for (const ref of [refMembre, db.doc(cheminStatut(miffId, uid)), db.doc(cheminPhoto(miffId, uid)), db.doc(cheminPosition(miffId, uid))]) {
      tx.delete(ref);
      ecritures += 1;
    }
    if ((sAlerte as DocumentSnapshot).exists) {
      tx.delete(refAlerte);
      ecritures += 1;
    }
    let demandes = 0;
    for (const s of sDemandes) {
      if (s.exists) {
        tx.delete(s.ref);
        demandes += 1;
      }
    }
    if (demandes > 0 && (sCompteur as DocumentSnapshot).exists) {
      const courant: unknown = (sCompteur as DocumentSnapshot).get("pending");
      tx.update(refCompteur, { pending: Math.max(0, (typeof courant === "number" ? courant : 0) - demandes), lastReqId: null, updatedAt: ts(maintenant) });
      ecritures += 1;
    }
    b.ecritures += ecritures + demandes;
    return "ok";
  });
}
