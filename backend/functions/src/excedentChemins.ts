// Chemins Firestore de la fin d'abonnement (PREM-FIN-B v2) : le SEUL endroit ou ils sont construits (comme achatChemins.ts et journalNotif.ts). Tout identifiant qui entre dans un
// chemin est valide AVANT (un `/` dans un identifiant changerait le document vise : injection de chemin) ; une forme invalide leve `entree_invalide` (jamais l'identifiant dans le message).
// Memes chemins que les regles Firestore et que data-model.md. Aucun document nouveau : la v2 n'ecrit ni `downgrades` ni `meta/dormancy`.
import { ErreurAchat } from "./achatErreurs.js";
import { uidValide } from "./achatChemins.js";
import { codeValide, lieuIdValide, miffIdValide } from "./excedentRegles.js";

const refuser = (): never => {
  throw new ErreurAchat("entree_invalide");
};
const uidSur = (uid: string): string => (uidValide(uid) ? uid : refuser());
const miffSur = (miffId: string): string => (miffIdValide(miffId) ? miffId : refuser());

/** Sous-collections d'une Miff dont le serveur efface les documents (liste FERMEE ; `members` en dernier : la reprise s'appuie sur la fiche du createur). */
export const SOUS_COLLECTIONS_MIFF = ["status", "positions", "photos", "alerts", "places", "placeRequests", "meta", "members"] as const;
export type SousCollectionMiff = (typeof SOUS_COLLECTIONS_MIFF)[number];

/** Collection des acces Miff+ (lecture seule ici : le serveur de la fin d'abonnement n'ecrit JAMAIS `entitlements`). */
export const COLLECTION_ACCES = "entitlements";
/** Pierres tombales des Miffs supprimees (creees par les clients : `{ deletedAt }` ; par le serveur de la fin d'abonnement : `{ deletedAt, nettoye }`). */
export const COLLECTION_PIERRES_TOMBALES = "miffsDeleted";

export const cheminMiff = (miffId: string): string => `miffs/${miffSur(miffId)}`;
export const cheminCompteurDemandes = (miffId: string): string => `miffs/${miffSur(miffId)}/meta/placeRequests`;
export const cheminMembre = (miffId: string, uid: string): string => `miffs/${miffSur(miffId)}/members/${uidSur(uid)}`;
export const cheminStatut = (miffId: string, uid: string): string => `miffs/${miffSur(miffId)}/status/${uidSur(uid)}`;
export const cheminPhoto = (miffId: string, uid: string): string => `miffs/${miffSur(miffId)}/photos/${uidSur(uid)}`;
export const cheminPosition = (miffId: string, uid: string): string => `miffs/${miffSur(miffId)}/positions/${uidSur(uid)}`;
export const cheminAlerte = (miffId: string, uid: string): string => `miffs/${miffSur(miffId)}/alerts/${uidSur(uid)}`;
export const cheminLieu = (miffId: string, lieuId: string): string => `miffs/${miffSur(miffId)}/places/${lieuIdValide(lieuId) ? lieuId : refuser()}`;
/** Demande d'ajout de lieu : `{uid}_{k}`, k de 1 a 3 (trois emplacements fixes par membre, data-model.md §2.14). */
export const cheminDemande = (miffId: string, uid: string, k: 1 | 2 | 3): string => `miffs/${miffSur(miffId)}/placeRequests/${uidSur(uid)}_${k}`;
export const cheminCollectionMiff = (miffId: string, nom: SousCollectionMiff): string => `miffs/${miffSur(miffId)}/${SOUS_COLLECTIONS_MIFF.includes(nom) ? nom : refuser()}`;
export const cheminCode = (code: string): string => `joinCodes/${codeValide(code) ? code : refuser()}`;
export const cheminPierreTombale = (miffId: string): string => `miffsDeleted/${miffSur(miffId)}`;
/** Index d'appartenance de la personne : LU seulement (les index sont CONSERVES par le serveur : le message d'acces perdu des membres en depend, D9). */
export const cheminAppartenances = (uid: string): string => `users/${uidSur(uid)}/memberships`;
