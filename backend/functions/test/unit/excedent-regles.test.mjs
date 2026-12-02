// PREM-FIN-B v2 : regles PURES de la fin d'abonnement (src/excedentRegles.ts), sans reseau ni Firestore. Criteres FB1 (cas de test COMMUNS, partages avec Android et iOS) et FB2 (eligibilite,
// partie pure) du ticket docs/tickets/prem-fin-v2.md.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const R = require('../../lib/excedentRegles.js');
const cas = JSON.parse(readFileSync(fileURLToPath(new URL('../../../../docs/contracts/prem-fin-excedent-cas.json', import.meta.url)), 'utf8'));

const JOUR = 86_400_000;
const T = new Date('2026-12-01T12:00:00Z');
const plus = (jours, base = T) => new Date(base.getTime() + jours * JOUR);

// --- FB1 : cas de test communs ---------------------------------------------------------------------------------------------------------------

// `createdAt` absent ou null = date inconnue (traitee comme la plus recente). Les dates sont comparees a la MILLISECONDE (un `Date` JavaScript tronque les nanosecondes).
test('FB1 - le fichier de cas communs a au moins 12 cas, des identifiants uniques et la forme attendue', () => {
  assert.equal(cas.version, 1);
  assert.ok(cas.cases.length >= 26, `${cas.cases.length} cas`);
  // Les 16 premiers cas sont publies depuis le debut : leur format et leur contenu ne changent pas (les apps en dependent) ; on ne fait qu'ajouter des cas.
  assert.deepEqual(cas.cases.slice(0, 16).map((c) => c.id), Array.from({ length: 16 }, (_, i) => `C${String(i + 1).padStart(2, '0')}`));
  const ids = cas.cases.map((c) => c.id);
  assert.equal(new Set(ids).size, ids.length);
  for (const c of cas.cases) {
    assert.deepEqual(Object.keys(c).sort(), ['description', 'expected', 'id', 'memberships', 'places'], c.id);
    assert.deepEqual(Object.keys(c.expected).sort(), ['deleteCreatedMiffIds', 'deletePlaceIds', 'keepMiffId', 'keepPlaceIds', 'leaveJoinedMiffIds'], c.id);
  }
});

for (const c of cas.cases) {
  test(`FB1 - ${c.id} : ${c.description}`, () => {
    const appartenances = c.memberships.map((m) => ({ miffId: m.miffId, creee: m.created, depuis: new Date(m.joinedAt) }));
    // Lieux de la Miff gardee seulement : le calcul demande ceux de la Miff qu'il garde (les apps et le serveur les lisent apres avoir designe la Miff gardee).
    const sansLieux = R.calculerExcedent(appartenances, []);
    const lieux = (c.places[sansLieux.keep.miffId] ?? []).map((l) => ({ id: l.id, type: l.type, creeLe: l.createdAt == null ? null : new Date(l.createdAt) }));
    const e = R.calculerExcedent(appartenances, lieux);
    assert.deepEqual(
      { keepMiffId: e.keep.miffId, keepPlaceIds: e.keep.placeIds, deleteCreatedMiffIds: e.creeesASupprimer, leaveJoinedMiffIds: e.rejointesAQuitter, deletePlaceIds: e.lieuxASupprimer },
      c.expected,
    );
    assert.equal(R.aUnExcedent(e), c.expected.deleteCreatedMiffIds.length + c.expected.leaveJoinedMiffIds.length + c.expected.deletePlaceIds.length > 0);
  });
}

test('FB1 - le calcul ne depend pas de l\'ordre des entrees (melange des appartenances et des lieux)', () => {
  for (const c of cas.cases) {
    const apps = c.memberships.map((m) => ({ miffId: m.miffId, creee: m.created, depuis: new Date(m.joinedAt) }));
    const base = R.calculerExcedent(apps, []);
    const lieux = (c.places[base.keep.miffId] ?? []).map((l) => ({ id: l.id, type: l.type, creeLe: l.createdAt == null ? null : new Date(l.createdAt) }));
    const a = R.calculerExcedent(apps, lieux);
    const b = R.calculerExcedent([...apps].reverse(), [...lieux].reverse());
    assert.deepEqual(b, a, c.id);
  }
});

// --- FB2 : phase de l'acces et eligibilite -----------------------------------------------------------------------------------------------------

const acces = (over = {}) => ({ active: true, expiresAt: plus(30), updatedAt: plus(-30), state: 'active', source: 'google_play', purgeAt: null, ...over });
const phase = (a, maintenant = T, delai) => R.phaseAcces(a, maintenant, delai);

test('FB2 - jamais de suppression : essai, actif, annule encore actif, grace', () => {
  for (const state of ['trial', 'active', 'canceled', 'grace']) {
    for (const source of ['google_play', 'app_store']) assert.equal(phase(acces({ state, source })).phase, 'en_cours', `${source}/${state}`);
  }
  assert.equal(phase({ active: true, expiresAt: plus(3), source: 'manual', updatedAt: plus(-90) }).phase, 'en_cours', 'accord manuel encore valide');
});

test('FB2 - jamais de suppression pendant une suspension de paiement (on_hold), ni pour une date passee sans confirmation du store, ni pour un etat inconnu', () => {
  assert.equal(phase(acces({ active: false, state: 'on_hold', expiresAt: plus(-3), updatedAt: plus(-3) }), plus(60)).phase, 'attente', 'on_hold : jamais, meme des mois apres');
  assert.equal(phase(acces({ active: true, state: 'active', expiresAt: plus(-20) }), T).phase, 'attente', 'store a `active` avec une date passee : notification perdue, on attend');
  assert.equal(phase(acces({ active: false, state: 'canceled', expiresAt: plus(-20) })).phase, 'attente', 'annule sans `expired`');
  assert.equal(phase(acces({ active: false, state: 'grace', expiresAt: plus(-2) })).phase, 'attente');
  assert.equal(phase(acces({ active: false, state: 'mystere', expiresAt: plus(-9) })).phase, 'attente');
  assert.equal(phase(acces({ active: false, state: 'expired', expiresAt: null })).phase, 'attente', 'sans echeance');
  assert.equal(phase(acces({ active: false, state: 'expired', source: 'inconnue', expiresAt: plus(-9) })).phase, 'attente', 'source inconnue');
  assert.equal(phase({ active: false, expiresAt: plus(30), source: 'manual', updatedAt: plus(-1) }).phase, 'attente', 'accord manuel retire mais echeance a venir : jamais de suppression');
});

test('FB2 - fin confirmee : `expired`, `revoked` (remboursement), accord manuel passe ; supprimable apres 7 jours exactement (0 jour : a la fin)', () => {
  const expire = acces({ active: false, state: 'expired', expiresAt: plus(-10), updatedAt: plus(-10) });
  const p = phase(expire);
  assert.equal(p.phase, 'termine');
  assert.equal(p.fin.getTime(), plus(-10).getTime());
  assert.equal(p.supprimableLe.getTime(), plus(-3).getTime());
  assert.equal(R.supprimableMaintenant(p, T), true);
  assert.equal(R.supprimableMaintenant(phase(expire, plus(-4)), plus(-4)), false, 'J+6 : pas encore');
  assert.equal(R.supprimableMaintenant(phase(expire, plus(-3)), plus(-3)), true, 'J+7 pile : oui');
  const avant = new Date(plus(-3).getTime() - 1);
  assert.equal(R.supprimableMaintenant(phase(expire, avant), avant), false, 'une milliseconde avant');
  const rembourse = acces({ active: false, state: 'revoked', source: 'app_store', expiresAt: plus(-8), updatedAt: plus(-8) });
  assert.equal(R.supprimableMaintenant(phase(rembourse), T), true, 'remboursement = meme traitement');
  const manuel = { active: true, expiresAt: plus(-9), source: 'manual', updatedAt: plus(-60) };
  assert.equal(phase(manuel).phase, 'termine');
  assert.equal(R.supprimableMaintenant(phase(manuel), T), true);
  assert.equal(R.supprimableMaintenant(phase({ ...manuel, expiresAt: plus(-5) }), T), false, 'accord manuel termine depuis 5 jours : pas encore');
  // 0 jour : suppression a la fin, litteralement.
  assert.equal(R.supprimableMaintenant(phase({ ...manuel, expiresAt: plus(-1) }, T, 0), T), true);
  assert.equal(R.PURGE_DELAY_DAYS, 7);
});

test('FB2 - la fin d\'une suspension de paiement repousse la fin confirmee : `on_hold` puis `expired` ecrit aujourd\'hui = 7 jours a partir d\'aujourd\'hui, pas de l\'ancienne echeance', () => {
  const p = phase(acces({ active: false, state: 'expired', expiresAt: plus(-45), updatedAt: plus(-1) }));
  assert.equal(p.phase, 'termine');
  assert.equal(p.fin.getTime(), plus(-1).getTime());
  assert.equal(R.supprimableMaintenant(p, T), false);
  assert.equal(R.supprimableMaintenant(p, plus(6)), true);
});

test('FB3 - jamais d\'acces (aucun document) : aucune phase de suppression ; compte en cours de suppression : rien', () => {
  assert.equal(phase(null).phase, 'aucun');
  assert.equal(R.supprimableMaintenant(phase(null), T), false);
  assert.equal(phase(acces({ active: false, state: 'expired', expiresAt: plus(-30), purgeAt: plus(20) })).phase, 'compte_supprime');
});

test('alerteEnCours : active et non expiree seulement', () => {
  assert.equal(R.alerteEnCours({ status: 'active', expiresAt: plus(3) }, T), true);
  assert.equal(R.alerteEnCours({ status: 'active', expiresAt: plus(-1) }, T), false);
  assert.equal(R.alerteEnCours({ status: 'ended', expiresAt: plus(3) }, T), false);
  assert.equal(R.alerteEnCours({ status: 'active', expiresAt: null }, T), false);
});

test('formes d\'identifiants : un identifiant qui pourrait changer un chemin est refuse', () => {
  assert.ok(R.miffIdValide('A'.repeat(20)));
  for (const mauvais of ['', 'a/b', '../x', 'A'.repeat(19), 'A'.repeat(21), 42, null, undefined]) assert.ok(!R.miffIdValide(mauvais), String(mauvais));
  assert.ok(R.codeValide('K7M2QX9PDW4H'));
  for (const mauvais of ['K7M2QX9PDW4', 'k7m2qx9pdw4h', 'K7M2QX9PDW4I', 'K7M2QX9PDW40', 'a/b']) assert.ok(!R.codeValide(mauvais), mauvais);
  assert.ok(R.lieuIdValide('p1'));
  for (const mauvais of ['', 'p/1', 'x'.repeat(21)]) assert.ok(!R.lieuIdValide(mauvais), mauvais);
});

test('constantes : formule gratuite 1 Miff et 3 lieux, N = 10 Miffs, 45 s, 7 jours', () => {
  assert.equal(R.FREE_MIFFS, 1);
  assert.equal(R.FREE_PLACES, 3);
  assert.equal(R.MAX_MIFFS_PAR_EXECUTION, 10);
  assert.equal(R.BUDGET_TEMPS_MS, 45_000);
});

// --- M5 : derive entre la liste des sous-collections supprimees et les regles -------------------------------------------------------------------------------------

test('M5 - SOUS_COLLECTIONS_MIFF (ce que le serveur supprime avec une Miff) = les sous-collections declarees sous miffs/{miffId} dans firestore.rules : une sous-collection ajoutee aux regles sans l\'ajouter ici fait echouer ce test', () => {
  const { SOUS_COLLECTIONS_MIFF } = require('../../lib/excedentChemins.js');
  const regles = readFileSync(fileURLToPath(new URL('../../../firestore.rules', import.meta.url)), 'utf8').replace(/\/\/[^\n]*/g, '');
  const debut = regles.indexOf('match /miffs/{miffId} {');
  assert.ok(debut > 0, 'bloc miffs introuvable');
  let profondeur = 0;
  let fin = -1;
  for (let i = regles.indexOf('} {', debut) + 2; i < regles.length; i++) {
    if (regles[i] === '{') profondeur += 1;
    else if (regles[i] === '}') {
      profondeur -= 1;
      if (profondeur === 0) {
        fin = i;
        break;
      }
    }
  }
  const bloc = regles.slice(debut, fin);
  const sousCollections = [...new Set([...bloc.matchAll(/match \/([A-Za-z]+)\/\{?[A-Za-z]*\}?/g)].map((m) => m[1]))].filter((n) => n !== 'miffs');
  assert.deepEqual([...SOUS_COLLECTIONS_MIFF].sort(), sousCollections.sort());
});

test('fenetre de 14 jours, delai de 7 jours, lieux lus bornes', () => {
  assert.equal(R.FENETRE_JOURS, 14);
  assert.equal(R.PURGE_DELAY_DAYS, 7);
  assert.ok(R.MAX_ACCES_PAR_EXECUTION >= 100);
});
