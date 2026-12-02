// PREM-FIN-B v2 : suppression des excedents a la fin d'un abonnement Miff+, A L'EMULATEUR Firestore (lance par `npm run test:functions` depuis backend/), avec une horloge simulee.
// Aucun compte, aucun secret, aucun appel reseau. Criteres FB2 a FB9 et FB11 du ticket docs/tickets/prem-fin-v2.md. `purgerExcedents` n'a AUCUN declencheur Firestore : ces ecritures
// de preparation ne declenchent rien (la fonction planifiee n'est jamais appelee par l'emulateur ici : on appelle le code directement).
import { test, before, beforeEach, after } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { initializeApp } = require('firebase-admin/app');
const { getFirestore, Timestamp } = require('firebase-admin/firestore');
const P = require('../../lib/excedentPurge.js');

const projet = process.env.GCLOUD_PROJECT;
const hoteFirestore = process.env.FIRESTORE_EMULATOR_HOST;
let db;

before(() => {
  assert.match(projet ?? '', /^demo-/, "ce test ne tourne que sur un projet de démonstration (lancer via 'npm run test:functions' depuis backend/)");
  assert.ok(hoteFirestore, 'FIRESTORE_EMULATOR_HOST absent : lancer via emulators:exec avec firestore ET functions');
  db = getFirestore(initializeApp({ projectId: projet }, 'excedent-purge-tests'));
});
async function viderEmulateur() {
  const r = await fetch(`http://${hoteFirestore}/emulator/v1/projects/${projet}/databases/(default)/documents`, { method: 'DELETE' });
  assert.equal(r.status, 200, "vidage de l'émulateur Firestore");
}
beforeEach(viderEmulateur);
after(viderEmulateur);

// --- Aides ----------------------------------------------------------------------------------------------------------------------------------

const JOUR = 86_400_000;
const T0 = new Date('2026-12-01T12:00:00Z');
const jours = (n, base = T0) => new Date(base.getTime() + n * JOUR);
const ts = (d) => Timestamp.fromDate(d);
const ALPHABET = 'ABCDEFGHJKMNPQRSTUVWXYZ23456789';
const miffId = (n) => `M${n}`.padEnd(20, 'x');
const code = (n) => `${'CDFGHK'.repeat(2)}`.slice(0, 9) + ALPHABET[Math.floor(n / 31) % 31] + ALPHABET[n % 31] + 'Q';

let maintenant;
let chrono;
beforeEach(() => {
  maintenant = new Date(T0);
  chrono = 0;
});
const deps = (extra = {}) => ({ db, maintenant: () => maintenant, chrono: () => chrono, delaiJours: 7, ...extra });
const purger = (options = {}, extra = {}) => P.purgerExcedents(deps(extra), { actif: true, ...options });

/** Acces Miff+ TERMINE depuis `depuisJours` jours (store, etat `expired`) ou autre forme. */
async function acces(uid, over = {}) {
  await db.doc(`entitlements/${uid}`).set({
    active: false, expiresAt: ts(jours(-10)), source: 'google_play', updatedAt: ts(jours(-10)), state: 'expired', plan: 'monthly', trial: false, willRenew: false, test: false, ...over,
  });
}
const termine = (uid, depuisJours = 10, over = {}) => acces(uid, { expiresAt: ts(jours(-depuisJours)), updatedAt: ts(jours(-depuisJours)), ...over });

async function semerMiff({ n, owner, membres = [], lieux = [], alertes = [], cle, creeeLe = jours(-300) }) {
  const id = miffId(n);
  await db.doc(`miffs/${id}`).set({ ownerUid: owner.uid, name: `Miff ${n}`, joinCode: code(n), createdAt: ts(creeeLe) });
  await db.doc(`joinCodes/${code(n)}`).set({ miffId: id, miffName: `Miff ${n}`, createdAt: ts(creeeLe) });
  const tous = [{ ...owner, role: 'owner' }, ...membres.map((m) => ({ ...m, role: 'member' }))];
  for (const m of tous) {
    await db.doc(`users/${m.uid}`).set({ firstName: m.uid });
    await db.doc(`miffs/${id}/members/${m.uid}`).set({ role: m.role, firstName: m.uid, joinedAt: ts(m.joinedAt) });
    await db.doc(`users/${m.uid}/memberships/${m.cle ?? cle ?? id}`).set({ miffId: id, joinedAt: ts(m.joinedAt) });
    await db.doc(`miffs/${id}/status/${m.uid}`).set({ presence: 'unknown' });
    await db.doc(`miffs/${id}/photos/${m.uid}`).set({ createdAt: ts(T0) });
    await db.doc(`miffs/${id}/positions/${m.uid}`).set({ lat: 1, lng: 2 });
  }
  for (const l of lieux) await db.doc(`miffs/${id}/places/${l.id}`).set({ name: l.id, type: l.type ?? 'trusted', category: 'home', createdAt: ts(l.createdAt), createdBy: owner.uid });
  for (const a of alertes) await db.doc(`miffs/${id}/alerts/${a.uid}`).set({ status: a.status ?? 'active', startedAt: ts(jours(-1)), expiresAt: ts(a.expiresAt), endedAt: null });
  return id;
}
const lieu = (id, joursAvant, type = 'trusted') => ({ id, type, createdAt: jours(-joursAvant) });
const existe = async (chemin) => (await db.doc(chemin).get()).exists;
async function compter(id) {
  const racine = db.doc(`miffs/${id}`);
  const out = {};
  for (const col of await racine.listCollections()) out[col.id] = (await col.get()).size;
  return out;
}

/** Cas courant : un compte Miff+ termine depuis 10 jours avec une Miff gardee (la plus ancienne) et `extra` Miffs creees plus recentes. */
async function compteAvecExces({ uid = 'alice', extra = 1, termineDepuis = 10 } = {}) {
  await termine(uid, termineDepuis);
  const ids = [];
  ids.push(await semerMiff({ n: 1, owner: { uid, joinedAt: jours(-200) } }));
  for (let i = 0; i < extra; i++) ids.push(await semerMiff({ n: 2 + i, owner: { uid, joinedAt: jours(-100 + i) }, membres: [{ uid: `m${i}a`, joinedAt: jours(-90) }] }));
  return ids;
}

// --- FB2 : eligibilite ---------------------------------------------------------------------------------------------------------------------

test('FB2 - AUCUNE suppression pour trial, active, canceled, grace, on_hold, ni pour une source store a `active` avec une date passee sans expired/revoked', async () => {
  const cas = [
    ['trial', { active: true, state: 'trial', expiresAt: ts(jours(5)), updatedAt: ts(jours(-2)) }],
    ['active', { active: true, state: 'active', expiresAt: ts(jours(25)), updatedAt: ts(jours(-5)) }],
    ['canceled encore actif', { active: true, state: 'canceled', expiresAt: ts(jours(10)), willRenew: false }],
    ['grace', { active: true, state: 'grace', expiresAt: ts(jours(4)) }],
    ['on_hold', { active: false, state: 'on_hold', expiresAt: ts(jours(-40)), updatedAt: ts(jours(-40)) }],
    ['actif mais date passee sans expired', { active: true, state: 'active', expiresAt: ts(jours(-30)), updatedAt: ts(jours(-30)) }],
    ['canceled et date passee sans expired', { active: false, state: 'canceled', expiresAt: ts(jours(-30)), updatedAt: ts(jours(-30)) }],
  ];
  for (const [nom, over] of cas) {
    await viderEmulateur();
    await termine('alice', 10, over);
    const a = await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
    const b = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } });
    const bilan = await purger();
    assert.equal(bilan.miffs, 0, nom);
    assert.ok((await existe(`miffs/${a}`)) && (await existe(`miffs/${b}`)), `${nom} : rien n'est supprime`);
  }
});

test('FB2 - suppression pour expired, revoked (remboursement), accord manuel passe, APRES 7 jours seulement (horloge simulee) ; 0 jour = a la fin', async () => {
  const ecrireAcces = {
    expired: (uid) => acces(uid, { expiresAt: ts(jours(-3)), updatedAt: ts(jours(-3)), state: 'expired' }),
    revoked: (uid) => acces(uid, { expiresAt: ts(jours(-3)), updatedAt: ts(jours(-3)), state: 'revoked', source: 'app_store' }),
    'manuel passe': (uid) => db.doc(`entitlements/${uid}`).set({ active: true, expiresAt: ts(jours(-3)), source: 'manual', updatedAt: ts(jours(-60)) }),
  };
  for (const [nom, ecrire] of Object.entries(ecrireAcces)) {
    await viderEmulateur();
    maintenant = new Date(T0);
    await ecrire('alice');
    const [a, b] = [await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } }), await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } })];
    // Fin il y a 3 jours : delai de 7 jours pas ecoule.
    assert.equal((await purger()).miffs, 0, `${nom} : J+3`);
    assert.ok(await existe(`miffs/${b}`));
    maintenant = jours(3.9);
    assert.equal((await purger()).miffs, 0, `${nom} : J+6,9`);
    maintenant = jours(4);
    const bilan = await purger();
    assert.equal(bilan.miffs, 1, `${nom} : J+7 pile`);
    assert.ok(await existe(`miffs/${a}`), 'la Miff la plus ancienne reste');
    assert.ok(!(await existe(`miffs/${b}`)), 'la plus recente est supprimee');
  }
  // 0 jour : suppression des la fin.
  await viderEmulateur();
  maintenant = new Date(T0);
  await termine('alice', 0);
  const [a, b] = [await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } }), await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } })];
  maintenant = jours(0.01);
  assert.equal((await purger({}, { delaiJours: 0 })).miffs, 1);
  assert.ok((await existe(`miffs/${a}`)) && !(await existe(`miffs/${b}`)));
});

test('FB2 - la fin d\'une suspension de paiement repousse la suppression : `on_hold` puis `expired` ecrit aujourd\'hui, 7 jours a partir d\'aujourd\'hui', async () => {
  await termine('alice', 40, { state: 'expired', updatedAt: ts(jours(-1)) });
  const [, b] = [await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } }), await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } })];
  assert.equal((await purger()).miffs, 0);
  maintenant = jours(6.5);
  assert.equal((await purger()).miffs, 1);
  assert.ok(!(await existe(`miffs/${b}`)));
});

// --- FB3 : comptes jamais touches ---------------------------------------------------------------------------------------------------------

test('FB3 - un compte SANS document entitlements n\'est jamais touche ; un compte sans excedent n\'ecrit rien ; un compte en cours de suppression est ignore', async () => {
  const a = await semerMiff({ n: 1, owner: { uid: 'zoe', joinedAt: jours(-200) } });
  const b = await semerMiff({ n: 2, owner: { uid: 'zoe', joinedAt: jours(-100) } });
  assert.equal((await purger()).acces, 0, 'aucun acces examine');
  assert.ok((await existe(`miffs/${a}`)) && (await existe(`miffs/${b}`)));
  // Sans excedent : une Miff, 3 lieux, acces termine depuis 10 jours.
  await termine('bob', 10);
  const c = await semerMiff({ n: 3, owner: { uid: 'bob', joinedAt: jours(-200) }, lieux: [lieu('p1', 30), lieu('p2', 20), lieu('p3', 10)] });
  const bilan = await purger();
  assert.equal(bilan.concernes, 0);
  assert.equal(bilan.ecritures, 0, 'aucune ecriture');
  assert.deepEqual(await compter(c), { members: 1, photos: 1, places: 3, positions: 1, status: 1 });
  // Compte en cours de suppression (purgeAt) : ignore.
  await termine('carol', 10, { purgeAt: ts(jours(20)) });
  const d = await semerMiff({ n: 4, owner: { uid: 'carol', joinedAt: jours(-200) } });
  const e = await semerMiff({ n: 5, owner: { uid: 'carol', joinedAt: jours(-100) } });
  assert.equal((await purger()).miffs, 0);
  assert.ok((await existe(`miffs/${d}`)) && (await existe(`miffs/${e}`)));
});

test('interrupteur : sans `billingConfig/options.purgeExcedents` = true, la fonction CALCULE et ne supprime RIEN (a blanc) ; avec lui, elle supprime', async () => {
  const [, b] = await compteAvecExces();
  const blanc = await P.purgerExcedents(deps(), {});
  assert.equal(blanc.concernes, 1);
  assert.equal(blanc.aBlanc, 1);
  assert.equal(blanc.miffs, 0);
  assert.ok(await existe(`miffs/${b}`));
  await db.doc('billingConfig/options').set({ acceptTest: true, purgeExcedents: 'true' });
  assert.equal((await P.purgerExcedents(deps(), {})).miffs, 0, 'un texte « true » ne compte pas');
  await db.doc('billingConfig/options').set({ acceptTest: true, purgeExcedents: true });
  assert.equal((await P.purgerExcedents(deps(), {})).miffs, 1);
  assert.ok(!(await existe(`miffs/${b}`)));
});

// --- FB4 : une Miff creee en exces ---------------------------------------------------------------------------------------------------------

test('FB4 - Miff creee en exces (15 membres) : tous ses documents sont supprimes, pierre tombale creee, code supprime, INDEX D\'APPARTENANCE DES MEMBRES CONSERVES ; la Miff gardee n\'est pas touchee ; cout mesure', async (t) => {
  await termine('alice', 10);
  const gardee = await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) }, membres: [{ uid: 'k1', joinedAt: jours(-150), cle: 'free' }], lieux: [lieu('p1', 50)] });
  const avantGardee = await compter(gardee);
  const membres = Array.from({ length: 14 }, (_, i) => ({ uid: `m${i}`, joinedAt: jours(-90), cle: 'free' }));
  const exces = await semerMiff({
    n: 2, owner: { uid: 'alice', joinedAt: jours(-100) }, membres, lieux: [lieu('p1', 50), lieu('p2', 40), lieu('z1', 30, 'risk')],
    alertes: [{ uid: 'm1', status: 'ended', expiresAt: jours(-2) }],
  });
  await db.doc(`miffs/${exces}/placeRequests/m2_1`).set({ requestedBy: 'm2', name: 'x', createdAt: ts(T0) });
  await db.doc(`miffs/${exces}/meta/placeRequests`).set({ pending: 1, lastReqId: null, updatedAt: ts(T0) });
  const bilan = await purger();
  assert.equal(bilan.miffs, 1);
  assert.deepEqual(await compter(exces), {}, 'plus aucun document sous la Miff');
  assert.ok(!(await existe(`miffs/${exces}`)));
  assert.ok(!(await existe(`joinCodes/${code(2)}`)), 'code supprime');
  assert.ok(await existe(`miffsDeleted/${exces}`), 'pierre tombale');
  assert.deepEqual((await db.doc(`miffsDeleted/${exces}`).get()).data().nettoye, true, 'nettoyage termine, marqueur a true');
  // Index d'appartenance CONSERVES (le message d'acces perdu des membres en depend) : 14 membres + le createur.
  for (const m of membres) assert.ok(await existe(`users/${m.uid}/memberships/free`), `index de ${m.uid} conserve`);
  assert.ok(await existe(`users/alice/memberships/${exces}`), 'index du createur conserve');
  // Miff gardee intacte (documents et code).
  assert.deepEqual(await compter(gardee), avantGardee);
  assert.ok((await existe(`miffs/${gardee}`)) && (await existe(`joinCodes/${code(1)}`)));
  assert.ok(await existe('users/k1/memberships/free'));
  t.diagnostic(`COUT purge d'une Miff de 15 membres (+3 lieux, 1 alerte, 1 demande) : ${bilan.lectures} lectures, ${bilan.ecritures} ecritures (lectures d'examen du compte comprises)`);
  // Idempotence : un second passage ne fait rien.
  const encore = await purger();
  assert.equal(encore.miffs, 0);
  assert.equal(encore.ecritures, 0);
});

test('FB4 - REPRISE apres interruption a chaque etape : decision prise (Miff et code supprimes, pierre tombale), puis sous-collections a moitie nettoyees, fiche du createur encore la', async () => {
  for (const etape of ['decision', 'statuts', 'membres-sauf-createur']) {
    await viderEmulateur();
    await termine('alice', 10);
    await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
    const exces = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) }, membres: [{ uid: 'm1', joinedAt: jours(-90) }, { uid: 'm2', joinedAt: jours(-90) }], lieux: [lieu('p1', 5)] });
    // Etat laisse par une execution interrompue.
    await db.doc(`miffsDeleted/${exces}`).set({ deletedAt: ts(T0), nettoye: false });
    await db.doc(`joinCodes/${code(2)}`).delete();
    await db.doc(`miffs/${exces}`).delete();
    if (etape !== 'decision') for (const u of ['alice', 'm1', 'm2']) await db.doc(`miffs/${exces}/status/${u}`).delete();
    if (etape === 'membres-sauf-createur') {
      for (const nom of ['photos', 'positions', 'places']) for (const d of (await db.collection(`miffs/${exces}/${nom}`).get()).docs) await d.ref.delete();
      await db.doc(`miffs/${exces}/members/m1`).delete();
    }
    const bilan = await purger();
    assert.deepEqual(await compter(exces), {}, `reprise depuis « ${etape} » : tout est nettoye`);
    assert.equal((await db.doc(`miffsDeleted/${exces}`).get()).get('nettoye'), true, 'pierre tombale marquee nettoyee');
    assert.equal(bilan.erreurs, 0);
    assert.ok(await existe(`users/m1/memberships/${exces}`), 'index conserve');
  }
});

test('FB4 - jamais un nettoyage sans decision : une Miff dont le document a disparu SANS pierre tombale n\'est pas nettoyee ; une pierre tombale de CLIENT (sans marqueur) ou deja marquee n\'est jamais reprise', async () => {
  await termine('alice', 10);
  await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
  const exces = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } });
  await db.doc(`miffs/${exces}`).delete();
  await purger();
  assert.ok((await compter(exces)).members >= 1, 'rien n\'est nettoye sans pierre tombale');
  // Pierre tombale d'un client (`deletedAt` seul) : pas de marqueur, pas de reprise (les sous-documents d'une Miff supprimee par un client restent le probleme de son app).
  await db.doc(`miffsDeleted/${exces}`).set({ deletedAt: ts(T0) });
  await purger();
  assert.ok((await compter(exces)).members >= 1, 'pierre tombale de client : jamais reprise');
  // Deja marquee nettoyee : jamais reprise non plus.
  await db.doc(`miffsDeleted/${exces}`).set({ deletedAt: ts(T0), nettoye: true });
  await purger();
  assert.ok((await compter(exces)).members >= 1);
});

test('FB4 (revue I2) - la reprise ne depend d\'aucune fiche de membre ni d\'aucun compte examine : un nettoyage a finir est repris meme si TOUTES les fiches ont deja disparu, meme sans abonnement dans la fenetre', async () => {
  const exces = miffId(5);
  await db.doc(`miffsDeleted/${exces}`).set({ deletedAt: ts(jours(-3)), nettoye: false });
  await db.doc(`miffs/${exces}/places/p1`).set({ name: 'x', type: 'trusted' });
  await db.doc(`miffs/${exces}/meta/placeRequests`).set({ pending: 0 });
  const bilan = await purger();
  assert.equal(bilan.erreurs, 0);
  assert.deepEqual(await compter(exces), {});
  assert.equal((await db.doc(`miffsDeleted/${exces}`).get()).get('nettoye'), true);
  // A blanc : jamais de nettoyage.
  const autre = miffId(6);
  await db.doc(`miffsDeleted/${autre}`).set({ deletedAt: ts(T0), nettoye: false });
  await db.doc(`miffs/${autre}/places/p1`).set({ name: 'x', type: 'trusted' });
  await P.purgerExcedents(deps(), { actif: false });
  assert.deepEqual(await compter(autre), { places: 1 });
});

test('M1 (revue) - une date d\'entree (joinedAt de la fiche de membre) absente : on ne devine rien, RIEN n\'est supprime pour ce compte', async () => {
  const ids = await compteAvecExces({ extra: 2 });
  await db.doc(`miffs/${ids[1]}/members/alice`).update({ joinedAt: require('firebase-admin/firestore').FieldValue.delete() });
  const bilan = await purger();
  assert.equal(bilan.miffs, 0);
  assert.ok(bilan.annules >= 1);
  for (const id of ids) assert.ok(await existe(`miffs/${id}`));
});

test('M2 (revue) - l\'alerte active est trouvee meme parmi plus de 100 alertes terminees ; M4 - un code qui designe une AUTRE Miff n\'est jamais supprime', async () => {
  await termine('alice', 10);
  await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
  const exces = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } });
  for (let i = 0; i < 120; i++) await db.doc(`miffs/${exces}/alerts/u${i}`).set({ status: 'ended', startedAt: ts(jours(-9)), expiresAt: ts(jours(-2)), endedAt: ts(jours(-8)) });
  await db.doc(`miffs/${exces}/alerts/zz`).set({ status: 'active', startedAt: ts(jours(-1)), expiresAt: ts(jours(5)), endedAt: null });
  assert.equal((await purger()).miffs, 0, 'alerte active non expiree : report');
  assert.ok(await existe(`miffs/${exces}`));
  await db.doc(`miffs/${exces}/alerts/zz`).update({ status: 'ended' });
  // Le code de la Miff designe une autre Miff (donnee incoherente) : il n'est pas supprime.
  await db.doc(`joinCodes/${code(2)}`).set({ miffId: miffId(77), miffName: 'Autre', createdAt: ts(T0) });
  assert.equal((await purger()).miffs, 1);
  assert.ok(!(await existe(`miffs/${exces}`)));
  assert.ok(await existe(`joinCodes/${code(2)}`), 'le code d\'une autre Miff reste');
});

test('I1 (revue) - pagination : plus de 100 acces dans la fenetre sont tous examines, l\'eligible en fin de liste est traite ; le plafond ou le budget de temps interrompt ET est journalise (excedent.arriere)', async () => {
  for (let i = 0; i < 130; i++) await db.doc(`entitlements/u${String(i).padStart(3, '0')}`).set({ active: false, expiresAt: ts(jours(-9 - (i % 3))), source: 'google_play', updatedAt: ts(jours(-9 - (i % 3))), state: 'expired' });
  const [, b] = await compteAvecExces({ uid: 'zzz' });
  const bilan = await purger();
  assert.equal(bilan.acces, 131, 'tous les acces de la fenetre examines (deux champs, sans doublon)');
  assert.equal(bilan.interrompu, false);
  assert.equal(bilan.miffs, 1);
  assert.ok(!(await existe(`miffs/${b}`)));
  // Budget de temps : interruption signalee dans le journal.
  await viderEmulateur();
  for (let i = 0; i < 5; i++) await db.doc(`entitlements/v${i}`).set({ active: false, expiresAt: ts(jours(-9)), source: 'google_play', updatedAt: ts(jours(-9)), state: 'expired' });
  const lignes = [];
  const err = process.stderr.write.bind(process.stderr);
  const out = process.stdout.write.bind(process.stdout);
  process.stderr.write = (c) => (lignes.push(String(c)), true);
  process.stdout.write = (c) => (lignes.push(String(c)), true);
  let appels = 0;
  let interrompu;
  try {
    interrompu = await P.purgerExcedents({ db, maintenant: () => maintenant, chrono: () => (appels++ < 4 ? 0 : 50_000), delaiJours: 7 }, { actif: true });
  } finally {
    process.stderr.write = err;
    process.stdout.write = out;
  }
  assert.equal(interrompu.interrompu, true);
  assert.ok(lignes.join('').includes('excedent.arriere'), 'interruption journalisee');
});

// --- FB5 : lieux ---------------------------------------------------------------------------------------------------------------------------

test('FB5 - lieux en exces de la Miff gardee : zones de danger et lieux de confiance au-dela du 3e supprimes (le plus recent d\'abord), les 3 plus anciens restent', async () => {
  await termine('alice', 10);
  const gardee = await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) }, lieux: [lieu('t4', 10), lieu('t1', 50), lieu('z1', 60, 'risk'), lieu('t2', 40), lieu('t3', 30)] });
  const bilan = await purger();
  assert.equal(bilan.lieux, 2);
  const restants = (await db.collection(`miffs/${gardee}/places`).get()).docs.map((d) => d.id).sort();
  assert.deepEqual(restants, ['t1', 't2', 't3']);
  assert.ok(await existe(`miffs/${gardee}`));
  // Une zone de danger seule est supprimee aussi.
  await viderEmulateur();
  await termine('bob', 10);
  const g2 = await semerMiff({ n: 2, owner: { uid: 'bob', joinedAt: jours(-200) }, lieux: [lieu('z', 5, 'risk')] });
  assert.equal((await purger()).lieux, 1);
  assert.equal((await db.collection(`miffs/${g2}/places`).get()).size, 0);
});

// --- FB6 : Miff rejointe --------------------------------------------------------------------------------------------------------------------

test('FB6 - Miff rejointe en exces : la personne est retiree (fiche, statut, photo, position, alerte terminee, demandes de lieu et compteur), code NON renouvele, index conserve, autres membres intacts', async () => {
  await termine('alice', 10);
  await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
  const j = await semerMiff({ n: 9, owner: { uid: 'boss', joinedAt: jours(-300) }, membres: [{ uid: 'alice', joinedAt: jours(-50), cle: 'free' }, { uid: 'amie', joinedAt: jours(-40) }], alertes: [{ uid: 'alice', status: 'ended', expiresAt: jours(-3) }] });
  await db.doc(`miffs/${j}/placeRequests/alice_1`).set({ requestedBy: 'alice', name: 'x', createdAt: ts(T0) });
  await db.doc(`miffs/${j}/placeRequests/alice_2`).set({ requestedBy: 'alice', name: 'y', createdAt: ts(T0) });
  await db.doc(`miffs/${j}/placeRequests/amie_1`).set({ requestedBy: 'amie', name: 'z', createdAt: ts(T0) });
  await db.doc(`miffs/${j}/meta/placeRequests`).set({ pending: 3, lastReqId: null, updatedAt: ts(T0) });
  const avantAmie = JSON.stringify((await db.doc(`miffs/${j}/members/amie`).get()).data());
  const bilan = await purger();
  assert.equal(bilan.miffs, 1);
  for (const chemin of ['members/alice', 'status/alice', 'photos/alice', 'positions/alice', 'alerts/alice', 'placeRequests/alice_1', 'placeRequests/alice_2']) assert.ok(!(await existe(`miffs/${j}/${chemin}`)), chemin);
  assert.equal((await db.doc(`miffs/${j}/meta/placeRequests`).get()).get('pending'), 1, 'compteur decremente de 2');
  assert.ok(await existe(`miffs/${j}/placeRequests/amie_1`), 'demande d\'un autre membre intacte');
  for (const chemin of ['members/amie', 'members/boss', 'status/amie', 'status/boss']) assert.ok(await existe(`miffs/${j}/${chemin}`), `${chemin} intact`);
  assert.equal(JSON.stringify((await db.doc(`miffs/${j}/members/amie`).get()).data()), avantAmie);
  const miff = (await db.doc(`miffs/${j}`).get()).data();
  assert.equal(miff.joinCode, code(9), 'code non renouvele');
  assert.ok(await existe(`joinCodes/${code(9)}`));
  assert.ok(await existe('users/alice/memberships/free'), 'index conserve');
  assert.ok(await existe(`miffs/${j}`) && !(await existe(`miffsDeleted/${j}`)), 'la Miff n\'est pas supprimee pour les autres');
});

test('FB6 - la Miff rejointe la plus ancienne est GARDEE (meme avec une Miff creee plus recente qui est supprimee)', async () => {
  await termine('alice', 10);
  const j = await semerMiff({ n: 9, owner: { uid: 'boss', joinedAt: jours(-300) }, membres: [{ uid: 'alice', joinedAt: jours(-150), cle: 'free' }] });
  const c = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } });
  assert.equal((await purger()).miffs, 1);
  assert.ok(await existe(`miffs/${j}/members/alice`));
  assert.ok(!(await existe(`miffs/${c}`)));
});

// --- FB7 : droit retabli ----------------------------------------------------------------------------------------------------------------------

test('FB7 - droit retabli AVANT : rien n\'est supprime ; PENDANT l\'execution : ce qui n\'est pas encore supprime est conserve (relecture avant chaque Miff)', async () => {
  const ids = await compteAvecExces({ extra: 3 });
  // Avant : l'abonnement est repris.
  await db.doc('entitlements/alice').set({ active: true, expiresAt: ts(jours(30)), source: 'google_play', updatedAt: ts(T0), state: 'active' });
  assert.equal((await purger()).miffs, 0);
  for (const id of ids) assert.ok(await existe(`miffs/${id}`));
  // Pendant : le droit revient apres la 1re Miff supprimee (on intercepte la 2e transaction de decision).
  await termine('alice', 10);
  let transactions = 0;
  const proxy = new Proxy(db, {
    get(cible, prop) {
      const v = Reflect.get(cible, prop);
      if (prop === 'runTransaction') {
        return async (fn, opts) => {
          // 1 lecture seule (calcul), 1 decision (Miff 1) : la 3e transaction est la decision de la 2e Miff.
          transactions += 1;
          if (transactions === 3) await db.doc('entitlements/alice').set({ active: true, expiresAt: ts(jours(30)), source: 'google_play', updatedAt: ts(T0), state: 'active' });
          return cible.runTransaction(fn, opts);
        };
      }
      return typeof v === 'function' ? v.bind(cible) : v;
    },
  });
  const bilan = await P.purgerExcedents({ db: proxy, maintenant: () => maintenant, chrono: () => chrono, delaiJours: 7 }, { actif: true });
  assert.equal(bilan.miffs, 1, 'une seule Miff supprimee avant le retour du droit');
  assert.ok(bilan.annules >= 1);
  const restantes = [];
  for (const id of ids) if (await existe(`miffs/${id}`)) restantes.push(id);
  assert.equal(restantes.length, ids.length - 1);
});

test('D4 - relecture par operation : un achat valide memorise (acces manuel expire, achat plus tardif non encore applique) annule la suppression', async () => {
  await db.doc('entitlements/alice').set({ active: true, expiresAt: ts(jours(-10)), source: 'manual', updatedAt: ts(jours(-60)) });
  const a = await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
  const b = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } });
  await db.doc(`billingPurchases/${'a'.repeat(64)}`).set({ uid: 'alice', store: 'google_play', state: 'active', active: true, expiresAt: ts(jours(20)) });
  assert.equal((await purger()).miffs, 0);
  assert.ok((await existe(`miffs/${a}`)) && (await existe(`miffs/${b}`)));
  await db.doc(`billingPurchases/${'a'.repeat(64)}`).update({ active: false, state: 'expired', expiresAt: ts(jours(-30)) });
  assert.equal((await purger()).miffs, 1);
});

// --- FB8 : alerte en cours --------------------------------------------------------------------------------------------------------------------

test('FB8 - une alerte non expiree reporte la suppression au lendemain et n\'est JAMAIS effacee avant son expiration ; terminee ou expiree, la Miff est supprimee', async () => {
  await termine('alice', 10);
  await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
  const exces = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) }, membres: [{ uid: 'm1', joinedAt: jours(-90) }], alertes: [{ uid: 'm1', status: 'active', expiresAt: jours(5) }] });
  let bilan = await purger();
  assert.equal(bilan.miffs, 0);
  assert.equal(bilan.reportes, 1);
  assert.ok(await existe(`miffs/${exces}/alerts/m1`), 'alerte intacte');
  assert.ok(await existe(`miffs/${exces}`));
  // Le lendemain, l'alerte est toujours la : meme resultat.
  maintenant = jours(1);
  assert.equal((await purger()).miffs, 0);
  // L'alerte est terminee a la main : suppression.
  await db.doc(`miffs/${exces}/alerts/m1`).update({ status: 'ended', endedAt: ts(maintenant) });
  assert.equal((await purger()).miffs, 1);
  assert.ok(!(await existe(`miffs/${exces}`)));
  // Alerte expiree (non terminee) : supprimee aussi.
  await viderEmulateur();
  maintenant = new Date(T0);
  await termine('bob', 10);
  await semerMiff({ n: 3, owner: { uid: 'bob', joinedAt: jours(-200) } });
  const e2 = await semerMiff({ n: 4, owner: { uid: 'bob', joinedAt: jours(-100) }, membres: [{ uid: 'm2', joinedAt: jours(-90) }], alertes: [{ uid: 'm2', status: 'active', expiresAt: jours(2) }] });
  assert.equal((await purger()).miffs, 0);
  maintenant = jours(3);
  assert.equal((await purger()).miffs, 1);
  assert.ok(!(await existe(`miffs/${e2}`)));
});

test('FB8 - l\'alerte de la personne qui doit QUITTER une Miff rejointe reporte son depart ; elle n\'est pas effacee', async () => {
  await termine('alice', 10);
  await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
  const j = await semerMiff({ n: 9, owner: { uid: 'boss', joinedAt: jours(-300) }, membres: [{ uid: 'alice', joinedAt: jours(-50), cle: 'free' }], alertes: [{ uid: 'alice', status: 'active', expiresAt: jours(4) }] });
  const bilan = await purger();
  assert.equal(bilan.miffs, 0);
  assert.equal(bilan.reportes, 1);
  assert.ok((await existe(`miffs/${j}/members/alice`)) && (await existe(`miffs/${j}/alerts/alice`)));
});

// --- FB9 : travail borne ------------------------------------------------------------------------------------------------------------------------

test('FB9 - au plus 10 Miffs par execution : avec 11 Miffs en exces, 10 le premier jour, la derniere le lendemain (arriere signale)', async () => {
  const ids = await compteAvecExces({ extra: 11 });
  const jour1 = await purger();
  assert.equal(jour1.miffs, 10);
  assert.ok(jour1.arriere >= 1, 'arriere signale');
  const restantes = [];
  for (const id of ids.slice(1)) if (await existe(`miffs/${id}`)) restantes.push(id);
  assert.equal(restantes.length, 1);
  assert.deepEqual(restantes, [ids[1]], 'les plus recentes d\'abord : la plus ancienne en exces reste pour le lendemain');
  maintenant = jours(1);
  const jour2 = await purger();
  assert.equal(jour2.miffs, 1);
  assert.ok(!(await existe(`miffs/${ids[1]}`)));
  assert.ok(await existe(`miffs/${ids[0]}`), 'la Miff gardee reste');
});

test('FB9 - budget de temps : la boucle s\'arrete d\'elle-meme (interrompu), le reste est repris plus tard', async () => {
  const ids = await compteAvecExces({ extra: 3 });
  let appels = 0;
  const bilan = await P.purgerExcedents({ db, maintenant: () => maintenant, chrono: () => (appels++ < 3 ? 0 : 50_000), delaiJours: 7 }, { actif: true });
  assert.equal(bilan.interrompu, true);
  assert.ok(bilan.miffs < 3);
  maintenant = jours(1);
  chrono = 0;
  await purger();
  for (const id of ids.slice(1)) assert.ok(!(await existe(`miffs/${id}`)));
});

// --- FB11 : securite -------------------------------------------------------------------------------------------------------------------------

test('securite - jamais la Miff gardee, jamais une Miff rejointe (suppression), jamais la Miff d\'un autre createur : les operations internes refusent', async () => {
  await termine('alice', 10);
  const gardee = await semerMiff({ n: 1, owner: { uid: 'alice', joinedAt: jours(-200) } });
  const exces = await semerMiff({ n: 2, owner: { uid: 'alice', joinedAt: jours(-100) } });
  const jointe = await semerMiff({ n: 8, owner: { uid: 'boss', joinedAt: jours(-300) }, membres: [{ uid: 'alice', joinedAt: jours(-50), cle: 'free' }] });
  const etranger = await semerMiff({ n: 7, owner: { uid: 'autre', joinedAt: jours(-300) } });
  const b = new P.Bilan();
  const d = deps();
  assert.equal(await P.supprimerMiffCreee(d, 'alice', gardee, b), 'annule', 'la Miff gardee');
  assert.equal(await P.supprimerMiffCreee(d, 'alice', jointe, b), 'annule', 'une Miff rejointe ne se supprime pas');
  assert.equal(await P.supprimerMiffCreee(d, 'alice', etranger, b), 'annule', "la Miff d'un autre createur");
  assert.equal(await P.quitterMiffRejointe(d, 'alice', gardee, b), 'annule', 'la Miff gardee ne se quitte pas');
  assert.equal(await P.quitterMiffRejointe(d, 'alice', exces, b), 'annule', 'une Miff creee ne se « quitte » pas');
  assert.equal(await P.quitterMiffRejointe(d, 'alice', etranger, b), 'annule', 'une Miff dont on n\'est pas membre');
  assert.equal(await P.supprimerLieuxEnExces(d, 'alice', b), null, 'aucun lieu en exces');
  for (const id of [gardee, exces, jointe, etranger]) assert.ok(await existe(`miffs/${id}`), id);
  assert.ok(await existe(`miffs/${jointe}/members/alice`));
  // Les identifiants mal formes sont refuses avant tout acces (injection de chemin).
  await assert.rejects(() => P.supprimerMiffCreee(d, 'alice', 'a/b', b), (e) => e.raison === 'entree_invalide');
  await assert.rejects(() => P.supprimerMiffCreee(d, '../x', exces, b), (e) => e.raison === 'entree_invalide');
});

test('securite - `entitlements` n\'est jamais ecrit par la suppression des excedents', async () => {
  await compteAvecExces({ extra: 2 });
  const avant = JSON.stringify((await db.doc('entitlements/alice').get()).data());
  await purger();
  assert.equal(JSON.stringify((await db.doc('entitlements/alice').get()).data()), avant);
  assert.equal((await db.collection('entitlements').get()).size, 1);
});

test('FB11 - journaux : codes fixes, aucun identifiant de compte, de Miff, de lieu ni nom (capture des sorties pendant une execution reelle)', async () => {
  await compteAvecExces({ extra: 2 });
  await semerMiff({ n: 9, owner: { uid: 'boss', joinedAt: jours(-300) }, membres: [{ uid: 'alice', joinedAt: jours(-50), cle: 'free' }] });
  const lignes = [];
  const out = process.stdout.write.bind(process.stdout);
  const err = process.stderr.write.bind(process.stderr);
  process.stdout.write = (c) => (lignes.push(String(c)), true);
  process.stderr.write = (c) => (lignes.push(String(c)), true);
  try {
    await purger();
  } finally {
    process.stdout.write = out;
    process.stderr.write = err;
  }
  const tout = lignes.join('');
  assert.match(tout, /excedent\.bilan/);
  for (const interdit of ['alice', 'boss', 'Miff 1', 'Miff 2', miffId(1), miffId(2), code(2), 'm0a']) assert.ok(!tout.includes(interdit), `journal : « ${interdit} » ne doit jamais apparaitre`);
});

test('fenetre (revue I1) : un abonnement dont la fin est dans [maintenant - 7 j - 14 j, maintenant - 7 j] est examine ; plus ancien, il ne l\'est plus ; une suspension de paiement longue est rattrapee par la date de derniere ecriture', async () => {
  await termine('recent', 20);
  const r2 = await semerMiff({ n: 2, owner: { uid: 'recent', joinedAt: jours(-350) } });
  await semerMiff({ n: 1, owner: { uid: 'recent', joinedAt: jours(-400) } });
  await termine('vieux', 40);
  await semerMiff({ n: 3, owner: { uid: 'vieux', joinedAt: jours(-400) } });
  const v2 = await semerMiff({ n: 4, owner: { uid: 'vieux', joinedAt: jours(-350) } });
  const bilan = await purger();
  assert.equal(bilan.acces, 1, 'seul l\'acces recent est examine');
  assert.ok(!(await existe(`miffs/${r2}`)));
  assert.ok(await existe(`miffs/${v2}`), 'au-dela de la fenetre : plus examine (documente)');
  // Suspension longue : echeance tres ancienne mais etat expire ecrit il y a 10 jours : examine par updatedAt.
  await viderEmulateur();
  await termine('hold', 80, { updatedAt: ts(jours(-10)) });
  await semerMiff({ n: 5, owner: { uid: 'hold', joinedAt: jours(-400) } });
  const h2 = await semerMiff({ n: 6, owner: { uid: 'hold', joinedAt: jours(-350) } });
  assert.equal((await purger()).miffs, 1);
  assert.ok(!(await existe(`miffs/${h2}`)));
});
