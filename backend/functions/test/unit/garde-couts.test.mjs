// Garde-fous de COÛT (SRV-1) : ce test ÉCHOUE si une fonction exportée n'a pas de région / maxInstances / délai / mémoire
// conformes, ou si le code contient un motif dangereux (boucle, console.log, clé de service...).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { LIMITES, compteDeServiceValide, problemesDeGardeFous } from '../helpers/garde.mjs';

const require = createRequire(import.meta.url);
const srcDir = fileURLToPath(new URL('../../src/', import.meta.url));
const exportees = require('../../lib/index.js');

const bonEndpoint = () => ({
  platform: 'gcfv2',
  region: ['europe-west9'],
  maxInstances: 3,
  minInstances: 0,
  timeoutSeconds: 30,
  availableMemoryMb: 128,
  callableTrigger: {},
  serviceAccountEmail: 'notify-update@miff-3d283.iam.gserviceaccount.com',
});

// --- Le détecteur lui-même : il doit voir les erreurs, sinon les tests suivants ne prouvent rien ---------------------------

test('détecteur : accepte un endpoint conforme', () => {
  assert.deepEqual(problemesDeGardeFous('ok', bonEndpoint()), []);
});

test('détecteur : refuse une fonction sans maxInstances, hors région, trop longue, trop gourmande, avec retry ou instance permanente', () => {
  const cas = {
    'sans maxInstances': { ...bonEndpoint(), maxInstances: undefined },
    'maxInstances trop haut': { ...bonEndpoint(), maxInstances: 100 },
    'mauvaise région': { ...bonEndpoint(), region: ['us-central1'] },
    'sans région': { ...bonEndpoint(), region: undefined },
    '1re génération': { ...bonEndpoint(), platform: 'gcfv1' },
    'délai trop long': { ...bonEndpoint(), timeoutSeconds: 540 },
    'sans délai': { ...bonEndpoint(), timeoutSeconds: undefined },
    'mémoire trop haute': { ...bonEndpoint(), availableMemoryMb: 2048 },
    'instance permanente': { ...bonEndpoint(), minInstances: 1 },
    retry: { ...bonEndpoint(), callableTrigger: undefined, eventTrigger: { eventType: 'x', retry: true } },
    'secret lié': { ...bonEndpoint(), secretEnvironmentVariables: [{ key: 'X' }] },
    'HTTP public (httpsTrigger)': { ...bonEndpoint(), callableTrigger: undefined, httpsTrigger: {} },
    'planifiée (scheduleTrigger)': { ...bonEndpoint(), callableTrigger: undefined, scheduleTrigger: { schedule: 'every 5 minutes' } },
    'sans déclencheur': { ...bonEndpoint(), callableTrigger: undefined },
    'compte par défaut Compute': { ...bonEndpoint(), serviceAccountEmail: '123456789-compute@developer.gserviceaccount.com' },
    'compte App Engine par défaut': { ...bonEndpoint(), serviceAccountEmail: 'miff-3d283@appspot.gserviceaccount.com' },
    'compte nommé editor': { ...bonEndpoint(), serviceAccountEmail: 'miff-editor@miff-3d283.iam.gserviceaccount.com' },
    'identité par défaut (fonction métier)': { ...bonEndpoint(), serviceAccountEmail: undefined },
    "compte de l'Admin SDK": { ...bonEndpoint(), serviceAccountEmail: 'firebase-adminsdk-fbsvc@miff-3d283.iam.gserviceaccount.com' },
    "compte d'un autre projet (Ghostrun)": { ...bonEndpoint(), serviceAccountEmail: 'notify-update@ghostrun-app.iam.gserviceaccount.com' },
    'pas un endpoint': undefined,
  };
  for (const [nom, endpoint] of Object.entries(cas)) {
    assert.notDeepEqual(problemesDeGardeFous(nom, endpoint), [], `devrait être refusé : ${nom}`);
  }
});

test('détecteur : accepte un compte de service dédié explicite, refuse tout le reste', () => {
  assert.deepEqual(problemesDeGardeFous('ok', { ...bonEndpoint(), serviceAccountEmail: 'miff-notifications@miff-3d283.iam.gserviceaccount.com' }), []);
  assert.ok(compteDeServiceValide('miff-notifications'));
  for (const mauvais of ['', 'x', 'default', 'Miff Notifications', 'miff-admin', 'miff@gmail.com', 42, undefined]) {
    assert.ok(!compteDeServiceValide(mauvais), `devrait être refusé : ${String(mauvais)}`);
  }
});

// --- Les fonctions réellement exportées ---------------------------------------------------------------------------------

test('au moins une fonction est exportée et chacune respecte région, maxInstances, délai, mémoire, retry', () => {
  const noms = Object.keys(exportees);
  assert.ok(noms.length >= 1, 'index.ts doit exporter au moins une fonction');
  const problemes = noms.flatMap((nom) => problemesDeGardeFous(nom, exportees[nom]?.__endpoint));
  assert.deepEqual(problemes, []);
});

test('les valeurs par défaut de options.ts (setGlobalOptions : région, délai) sont bien appliquées', () => {
  const e = exportees.notifierUpdate.__endpoint;
  assert.equal(e.timeoutSeconds, LIMITES.timeoutSeconds);
  assert.deepEqual(e.region, ['europe-west9']);
  assert.ok(!e.minInstances);
});

// --- Motifs dangereux dans le code source ------------------------------------------------------------------------------

// Lecture RÉCURSIVE : un fichier rangé dans un sous-dossier de src/ est contrôlé comme les autres.
const sources = readdirSync(srcDir, { recursive: true })
  .map(String)
  .filter((f) => f.endsWith('.ts'))
  .map((f) => ({ f: f.replaceAll(String.fromCharCode(92), '/'), texte: readFileSync(join(srcDir, f), 'utf8') }));
const nomDe = (f) => f.split('/').pop();

test('code : la lecture de src/ voit bien tous les fichiers (au moins les 4 du socle)', () => {
  const noms = sources.map((s) => nomDe(s.f));
  for (const attendu of ['index.ts', 'options.ts', 'appelable.ts', 'journal.ts']) assert.ok(noms.includes(attendu), attendu);
});
/** Retire les commentaires pour ne pas signaler les mentions dans la documentation. */
const code = (t) => t.replace(/\/\*[\s\S]*?\*\//g, '').replace(/^\s*\/\/.*$/gm, '').replace(/\s\/\/.*$/gm, '');

test('code : aucune boucle infinie ni minuteur (une fonction ne tourne jamais en boucle)', () => {
  for (const { f, texte } of sources) {
    assert.doesNotMatch(
      code(texte),
      /while\s*\(\s*(true|1)\s*\)|for\s*\(\s*;\s*;\s*\)|setInterval\s*\(|setImmediate\s*\(/,
      `${f} : boucle infinie ou minuteur interdit`,
    );
  }
});

test('code : aucun console.* ni logger hors de journal.ts (tout passe par la journalisation assainie)', () => {
  for (const { f, texte } of sources) {
    const c = code(texte);
    assert.doesNotMatch(c, /console\.(log|info|warn|error|debug)/, `${f} : console.* interdit`);
    if (nomDe(f) !== 'journal.ts') {
      assert.doesNotMatch(c, /firebase-functions\/logger|firebase-functions\/v1\/logger/, `${f} : utiliser journaliser() de journal.ts`);
    }
  }
});

test('code : aucune clé de service ni identifiants explicites (identité par défaut gérée par Google)', () => {
  for (const { f, texte } of sources) {
    assert.doesNotMatch(
      code(texte),
      /credential\.cert|applicationDefault\s*\(\s*\{|GOOGLE_APPLICATION_CREDENTIALS|private_key|BEGIN [A-Z ]*PRIVATE KEY|\.json['"]/i,
      `${f} : aucune clé de service`,
    );
  }
});

/** Occurrences de serviceAccount dans le code : seule la forme "serviceAccount: 'nom-de-compte-dedie'" est acceptée. */
function problemesServiceAccount(texte) {
  const p = [];
  for (const m of texte.matchAll(/\bserviceAccount\w*/gi)) {
    const apres = texte.slice(m.index + m[0].length);
    const forme = /^\s*:\s*(["'])([^"']+)\1/.exec(apres);
    if (m[0] !== 'serviceAccount' || !forme) p.push(m[0] + ' : forme non autorisée (attendu : serviceAccount: "nom-de-compte-dédié")');
    else if (!compteDeServiceValide(forme[2])) p.push('compte "' + forme[2] + '" : doit être un compte DÉDIÉ explicite, jamais le compte par défaut ni une clé');
  }
  return p;
}

test('détecteur serviceAccount : accepte un compte dédié, refuse clé, compte par défaut, variable et valeur calculée', () => {
  assert.deepEqual(problemesServiceAccount('onCall({ serviceAccount: "miff-notifications" }, f)'), []);
  assert.deepEqual(problemesServiceAccount("setGlobalOptions({ serviceAccount: 'miff-fcm@miff-3d283.iam.gserviceaccount.com' })"), []);
  for (const mauvais of [
    'admin.credential.cert(serviceAccount)',
    'const serviceAccount = require("./cle.json")',
    'onCall({ serviceAccount: process.env.COMPTE }, f)',
    'onCall({ serviceAccount: "default" }, f)',
    'onCall({ serviceAccount: "123456789-compute@developer.gserviceaccount.com" }, f)',
    'onCall({ serviceAccountEmail: "miff-notifications" }, f)',
  ]) assert.notDeepEqual(problemesServiceAccount(mauvais), [], 'devrait être refusé : ' + mauvais);
});

test('code : serviceAccount accepté seulement avec un nom de compte dédié explicite (jamais une clé, jamais le compte par défaut)', () => {
  for (const { f, texte } of sources) assert.deepEqual(problemesServiceAccount(code(texte)), [], f);
});

test('fonctions exportées = la liste décidée par les tickets : `notifierAlerte` (AD-B2), `notifierUpdate` (SRV-4B) les cinq fonctions du premium réel (SRV-7) et `purgerExcedents` (PREM-FIN-B v2, la seule fonction planifiée) ; en ajouter une exige de modifier ce test, en PR (`ping`, retirée, ne doit pas revenir)', () => {
  assert.deepEqual(Object.keys(exportees).sort(), ['notifierAlerte', 'notifierUpdate', 'preparerAchat', 'purgerExcedents', 'recevoirNotificationsApple', 'recevoirNotificationsGooglePlay', 'supprimerDonneesAbonnement', 'synchroniserAchat']);
});

test('identité : AUCUNE fonction ne peut tourner avec l\'identité par défaut du projet (compte Compute) ; toutes exigent un compte dédié DU PROJET Miff', () => {
  const { FONCTIONS_IDENTITE_PAR_DEFAUT_AUTORISEES } = require('../../lib/options.js');
  assert.deepEqual(FONCTIONS_IDENTITE_PAR_DEFAUT_AUTORISEES, [], 'liste vide : plus aucune exception');
  // Une fonction du nom de l'ancienne fonction de démonstration, sans compte dédié, est refusée comme n'importe quelle autre.
  assert.notDeepEqual(problemesDeGardeFous('ping', { ...bonEndpoint(), serviceAccountEmail: undefined }), []);
  assert.notDeepEqual(problemesDeGardeFous('autreFonction', { ...bonEndpoint(), serviceAccountEmail: undefined }), []);
  assert.notDeepEqual(problemesDeGardeFous('notifierUpdate', { ...bonEndpoint(), serviceAccountEmail: undefined }), []);
  assert.notDeepEqual(problemesDeGardeFous('notifierUpdate', { ...bonEndpoint(), serviceAccountEmail: 'notify-update@ghostrun-app.iam.gserviceaccount.com' }), [], 'compte d\'un autre projet (Ghostrun)');
  assert.notDeepEqual(problemesDeGardeFous('notifierUpdate', { ...bonEndpoint(), serviceAccountEmail: 'firebase-adminsdk-fbsvc@miff-3d283.iam.gserviceaccount.com' }), [], 'compte de l\'Admin SDK');
  assert.deepEqual(problemesDeGardeFous('notifierUpdate', bonEndpoint()), []);
});

test('notifierUpdate (SRV-4B) : déclenchée par Firestore sur photos/{uid} uniquement, europe-west9, 5 instances au plus, 256 Mio, 30 s, sans reprise, compte dédié', () => {
  const e = exportees.notifierUpdate.__endpoint;
  assert.deepEqual(problemesDeGardeFous('notifierUpdate', e), []);
  assert.equal(e.eventTrigger?.eventType, 'google.cloud.firestore.document.v1.written');
  assert.equal(e.eventTrigger?.eventFilterPathPatterns?.document, 'miffs/{miffId}/photos/{uid}');
  assert.ok(!e.eventTrigger?.retry, 'pas de nouvelle tentative automatique');
  assert.equal(e.maxInstances, LIMITES.maxInstancesPlafond);
  assert.ok(e.maxInstances <= 10, 'jamais plus que les 10 du ticket');
  assert.equal(e.availableMemoryMb, 256);
  assert.equal(e.timeoutSeconds, 30);
  assert.ok(!e.minInstances);
  assert.equal(e.serviceAccountEmail, 'notify-update@miff-3d283.iam.gserviceaccount.com');
  assert.ok(!e.callableTrigger && !e.httpsTrigger, 'aucun point d\'entrée appelable depuis Internet');
});

test('comptes de service : le compte de service est écrit en littéral dans le fichier de chaque déclencheur et nulle part ailleurs (décision du PM : notifierAlerte réutilise notify-update)', () => {
  const facturation = 'serviceAccount: "billing-sync@miff-3d283.iam.gserviceaccount.com"';
  const attendu = {
    'notifierUpdate.ts': 'serviceAccount: "notify-update@miff-3d283.iam.gserviceaccount.com"',
    'notifierAlerte.ts': 'serviceAccount: "notify-update@miff-3d283.iam.gserviceaccount.com"',
    // SRV-7 : UN compte dédié `billing-sync` pour les cinq fonctions de facturation (voir le test « premium réel » plus bas).
    'preparerAchat.ts': facturation,
    'synchroniserAchat.ts': facturation,
    'supprimerDonneesAbonnement.ts': facturation,
    'recevoirNotificationsGooglePlay.ts': facturation,
    'recevoirNotificationsApple.ts': facturation,
    // PREM-FIN-B v2 : UN compte dédié `prem-fin-sync` pour l'unique fonction planifiée (aucune fonction appelable).
    'purgerExcedents.ts': 'serviceAccount: "prem-fin-sync@miff-3d283.iam.gserviceaccount.com"',
  };
  for (const { f, texte } of sources) {
    const m = code(texte).match(/\bserviceAccount\s*:\s*"([^"]+)"/g) ?? [];
    if (attendu[nomDe(f)]) assert.deepEqual(m, [attendu[nomDe(f)]], f);
    else assert.deepEqual(m, [], `${f} : serviceAccount interdit hors des déclencheurs`);
  }
  assert.equal(attendu['notifierUpdate.ts'], attendu['notifierAlerte.ts'], 'même compte dédié, mêmes 4 rôles, aucun rôle de plus');
});

test("notifierAlerte (AD-B2) : déclenchée par Firestore sur alerts/{uid} uniquement, europe-west9, 5 instances au plus, 256 Mio, 30 s, sans reprise, compte dédié, aucun point d'entrée HTTP", () => {
  const e = exportees.notifierAlerte.__endpoint;
  assert.deepEqual(problemesDeGardeFous('notifierAlerte', e), []);
  assert.equal(e.eventTrigger?.eventType, 'google.cloud.firestore.document.v1.written');
  assert.equal(e.eventTrigger?.eventFilterPathPatterns?.document, 'miffs/{miffId}/alerts/{uid}');
  assert.ok(!e.eventTrigger?.retry, 'pas de nouvelle tentative automatique');
  assert.equal(e.maxInstances, LIMITES.maxInstancesPlafond);
  assert.equal(e.availableMemoryMb, 256);
  assert.equal(e.timeoutSeconds, 30);
  assert.ok(!e.minInstances);
  assert.equal(e.serviceAccountEmail, 'notify-update@miff-3d283.iam.gserviceaccount.com');
  assert.equal(e.serviceAccountEmail, exportees.notifierUpdate.__endpoint.serviceAccountEmail, 'décision du PM : même compte dédié que notifierUpdate');
  assert.ok(!e.callableTrigger && !e.httpsTrigger, "aucun point d'entrée appelable depuis Internet");
  assert.notDeepEqual(problemesDeGardeFous('notifierAlerte', { ...e, serviceAccountEmail: undefined }), [], 'identité par défaut refusée');
  assert.notDeepEqual(problemesDeGardeFous('notifierAlerte', { ...e, serviceAccountEmail: 'notify-update@ghostrun-app.iam.gserviceaccount.com' }), [], 'compte de Ghostrun refusé');
  assert.notDeepEqual(problemesDeGardeFous('notifierAlerte', { ...e, maxInstances: 6 }), [], 'maxInstances au-delà du plafond refusé');
});

test("notifierAlerte : ne lit que status, startedAt, expiresAt et endedAt du document d'alerte, n'y écrit jamais, et ne transmet au traitement que l'identifiant de Miff, celui de l'auteur, la phase et deux dates", () => {
  const declencheur = code(sources.find((s) => nomDe(s.f) === 'notifierAlerte.ts').texte);
  assert.deepEqual(
    [...declencheur.matchAll(/\.get\("([^"]*)"\)/g)].map((m) => m[1]).sort(),
    ['endedAt', 'expiresAt', 'startedAt', 'status'],
    "seuls ces quatre champs sont lus : jamais deviceId, seq ni purgeAt (ni, bien sûr, une position : le document n'en contient aucune)",
  );
  assert.doesNotMatch(declencheur, /\.data\(\)|\.set\(|\.update\(|\.delete\(/);
  assert.ok(declencheur.includes('phase: decision.action'));
  assert.ok(declencheur.includes('startedAt: apres?.startedAt') && declencheur.includes('endedAt: apres?.endedAt'));
  // Aucune lecture ni écriture du dossier alerts/ par le traitement : la fonction ne boucle jamais sur elle-même.
  const traitement = code(sources.find((s) => nomDe(s.f) === 'alerteTraitement.ts').texte);
  assert.doesNotMatch(traitement, /\/alerts|alerts\//, "alerteTraitement.ts ne touche pas à miffs/{id}/alerts/");
});

test("PREM-FIN-B v2 : UNE SEULE fonction planifiée (`purgerExcedents`), rien d'autre ne l'est ; l'expiration d'une alerte (7 jours) n'envoie toujours rien (aucun déclencheur « schedule » dans les fonctions de notification)", () => {
  for (const { f, texte } of sources) {
    // `onSchedule` n'apparaît que dans le fichier de la fonction planifiée ; jamais l'ancienne forme (Pub/Sub 1re génération).
    if (!['purgerExcedents.ts', 'options.ts'].includes(nomDe(f))) assert.doesNotMatch(code(texte), /onSchedule|scheduleTrigger/, `${f} : aucune autre fonction planifiée (liste FONCTIONS_PLANIFIEES_AUTORISEES de options.ts)`);
    assert.doesNotMatch(code(texte), /pubsub\.schedule/, f);
  }
  const planifiees = Object.entries(exportees).filter(([, fn]) => fn.__endpoint?.scheduleTrigger).map(([nom]) => nom);
  assert.deepEqual(planifiees, ['purgerExcedents']);
  const { FONCTIONS_PLANIFIEES_AUTORISEES } = require('../../lib/options.js');
  assert.deepEqual(FONCTIONS_PLANIFIEES_AUTORISEES, ['purgerExcedents']);
  const e = exportees.purgerExcedents.__endpoint;
  assert.deepEqual(problemesDeGardeFous('purgerExcedents', e), []);
  assert.equal(e.scheduleTrigger.schedule, '0 4 * * *');
  assert.equal(e.scheduleTrigger.timeZone, 'Europe/Paris');
  assert.ok(!e.scheduleTrigger.retryConfig?.retryCount, 'aucune nouvelle tentative automatique : le lendemain reprend');
  assert.equal(e.maxInstances, 1, 'jamais deux purges en meme temps');
  assert.equal(e.availableMemoryMb, 256);
  assert.equal(e.timeoutSeconds, 60);
  assert.ok(!e.minInstances);
  assert.equal(e.serviceAccountEmail, 'prem-fin-sync@miff-3d283.iam.gserviceaccount.com');
  assert.equal(require('../../lib/options.js').COMPTE_SERVICE_PURGE, e.serviceAccountEmail);
  assert.ok(!e.callableTrigger && !e.httpsTrigger && !e.eventTrigger, "aucun point d'entrée appelable depuis Internet");
  assert.ok(!e.secretEnvironmentVariables?.length, 'aucun secret');
  assert.equal(e.platform, 'gcfv2');
  assert.deepEqual(e.region, ['europe-west9']);
});

test("PREM-FIN-B v2 : le détecteur refuse toute AUTRE fonction planifiée, y compris avec les bons réglages, et toute fonction planifiée avec reprise automatique", () => {
  const planifiee = { ...bonEndpoint(), callableTrigger: undefined, scheduleTrigger: { schedule: '0 4 * * *' } };
  assert.deepEqual(problemesDeGardeFous('purgerExcedents', planifiee), [], 'la fonction autorisée passe');
  assert.notDeepEqual(problemesDeGardeFous('autreFonction', planifiee), [], 'une autre fonction planifiée est refusée');
  assert.notDeepEqual(problemesDeGardeFous('purgerExcedentsBis', planifiee), []);
  assert.notDeepEqual(problemesDeGardeFous('purgerExcedents', { ...planifiee, scheduleTrigger: { schedule: '0 4 * * *', retryConfig: { retryCount: 3 } } }), [], 'reprise automatique refusée');
  assert.notDeepEqual(problemesDeGardeFous('purgerExcedents', { ...planifiee, maxInstances: 50 }), []);
  assert.notDeepEqual(problemesDeGardeFous('purgerExcedents', { ...planifiee, serviceAccountEmail: undefined }), [], 'identité par défaut refusée');
  assert.notDeepEqual(problemesDeGardeFous('purgerExcedents', { ...planifiee, serviceAccountEmail: 'prem-fin-sync@ghostrun-app.iam.gserviceaccount.com' }), [], 'compte de Ghostrun refusé');
});

test("PREM-FIN-B v2 : aucune fonction APPELABLE ni HTTP n'est ajoutée par la fin d'abonnement ; `entitlements` n'est JAMAIS écrit par la suppression des excédents", () => {
  const appelables = Object.entries(exportees).filter(([, fn]) => fn.__endpoint?.callableTrigger).map(([nom]) => nom).sort();
  assert.deepEqual(appelables, ['preparerAchat', 'supprimerDonneesAbonnement', 'synchroniserAchat']);
  for (const nom of ['excedentPurge.ts', 'purgerExcedents.ts', 'excedentRegles.ts', 'excedentChemins.ts']) {
    const c = code(sources.find((s) => nomDe(s.f) === nom).texte);
    assert.doesNotMatch(c, /(set|update|delete|create)\(\s*(refAcces|db\.doc\(cheminAcces)/, `${nom} : lecture seule de l'accès`);
    assert.doesNotMatch(c, /\bonCall\b|appelable\(/, nom);
  }
  // Aucune entrée d'un client : la fonction planifiée n'a aucun paramètre de requête.
  assert.doesNotMatch(code(sources.find((s) => nomDe(s.f) === 'purgerExcedents.ts').texte), /\b(req|requete|request|evenement)\b/);
});

test('notifierUpdate : n\'écrit jamais dans photos/ (pas de boucle sur elle-même) et ne lit que createdAt de la photo', () => {
  const traitement = code(sources.find((s) => nomDe(s.f) === 'notifTraitement.ts').texte);
  assert.doesNotMatch(traitement, /photos/, 'notifTraitement.ts ne touche pas à photos/');
  const declencheur = code(sources.find((s) => nomDe(s.f) === 'notifierUpdate.ts').texte);
  assert.deepEqual(declencheur.match(/\.get\("[^"]*"\)/g), ['.get("createdAt")'], 'seul createdAt est lu dans la photo');
  assert.doesNotMatch(declencheur, /\.data\(\)|\.set\(|\.update\(|\.delete\(/);
});

test("DESC-R : la description facultative d'une photo n'entre jamais dans la fonction (ni lue, ni copiée dans un message, une charge FCM, un journal ou notifState)", () => {
  for (const { f, texte } of sources) {
    // Code seulement (les commentaires qui expliquent l'absence de lecture restent permis) : aucun accès, clé ou nom de champ « description ».
    assert.doesNotMatch(code(texte), /description/i, `${f} : la description d'une photo ne doit jamais apparaître dans le code de la fonction`);
  }
  // Le déclencheur ne transmet au traitement que l'identifiant de la Miff, celui de l'auteur et createdAt (jamais le document, jamais .data()).
  const declencheur = code(sources.find((x) => nomDe(x.f) === 'notifierUpdate.ts').texte);
  assert.ok(declencheur.includes('{ miffId: evenement.params.miffId, auteurUid: evenement.params.uid, createdAt: apres.get("createdAt") }'), "le déclencheur ne transmet que miffId, auteurUid et createdAt");
});

test('notifierUpdate : jamais de sujet FCM (topic) ni d\'envoi multiple : un message par appareil', () => {
  for (const { f, texte } of sources) {
    // `topic` est aussi le nom de l'option d'un déclencheur Pub/Sub (SRV-7, sujet `play-rtdn`) : permis dans ce seul fichier, qui n'envoie aucun message FCM.
    const motif = nomDe(f) === 'recevoirNotificationsGooglePlay.ts' ? /subscribeToTopic|sendEachForMulticast|sendMulticast|sendAll\b/ : /\btopic\b|subscribeToTopic|sendEachForMulticast|sendMulticast|sendAll\b/;
    assert.doesNotMatch(code(texte), motif, `${f} : sujets et envois multiples interdits`);
  }
});

test('M8 : chemins Firestore touchés par les fonctions = liste fermée ; écriture SEULEMENT dans notifState et dans le journal users/*/notifications (même transaction) et suppression d\'un document devices avec précondition', () => {
  const traitement = code(sources.find((s) => nomDe(s.f) === 'notifTraitement.ts').texte);
  // Lectures : chemins passés à doc() / collection() dans tout src/ (notifTraitement.ts, puis alerteTraitement.ts : mêmes chemins + l'état d'alerte, sans fiche de partage).
  const chemins = sources.flatMap(({ texte }) => [...code(texte).matchAll(/\b(?:doc|collection)\(\s*`([^`]+)`/g)].map((m) => m[1])).sort();
  assert.deepEqual(chemins, [
    'miffs/${miffId}',
    'miffs/${miffId}',
    'miffs/${miffId}/members',
    'miffs/${miffId}/members',
    'miffs/${miffId}/members/${auteurUid}',
    'miffs/${miffId}/members/${auteurUid}',
    'notifState/${miffId}',
    'users/${d.uid}/devices/${deviceId}',
    'users/${d.uid}/devices/${deviceId}',
    'users/${d.uid}/session/active',
    'users/${d.uid}/session/active',
  ]);
  // L'état de la fonction d'alerte est un document SÉPARÉ de celui des updates (durée de vie de 9 jours, pas 2) : chemin construit par une seule fonction.
  const traitementAlerte = code(sources.find((s) => nomDe(s.f) === 'alerteTraitement.ts').texte);
  assert.match(traitementAlerte, /cheminEtatAlerte = \(miffId: string\): string => `notifState\/\$\{miffId\}_alertes`;/);
  assert.match(traitementAlerte, /const refEtat = db\.doc\(cheminEtatAlerte\(miffId\)\);/);
  // Écritures : une seule écriture de document par traitement (tx.set sur refEtat = état de la fonction) ; une seule suppression (devices, avec précondition sur la version lue).
  for (const { f, texte } of sources) {
    const ecritures = code(texte).match(/\.(set|update|create|add|delete|batch|bulkWriter|recursiveDelete)\(/g) ?? [];
    // CNC-B : un `tx.set` de plus par traitement = la ligne du journal du destinataire (dans la boucle de la transaction de réservation).
    if (nomDe(f) === 'notifTraitement.ts') assert.deepEqual(ecritures, ['.set(', '.set(', '.delete('], f);
    else if (nomDe(f) === 'alerteTraitement.ts') assert.deepEqual(ecritures, ['.set(', '.set(', '.set('], `${f} : trois tx.set (début : état ; fin : état ; journal des destinataires), aucune suppression`);
    // SRV-7 : écritures du premium réel, TOUTES dans achatTraitement.ts (liste figée, dans l'ordre du fichier) : preparerAchat (set du compte), reserverSynchro (update ou set du compte),
    // appliquer (message traité, compte créé, achat, acces), supprimerDonneesAbonnement (lot : suppression du compte, des achats, mise à jour de l'accès).
    else if (nomDe(f) === 'achatTraitement.ts') assert.deepEqual(ecritures, ['.set(', '.update(', '.set(', '.set(', '.set(', '.set(', '.set(', '.batch(', '.delete(', '.delete(', '.update('], f);
    // PREM-FIN-B v2 : la suppression des excédents est TOUTE dans excedentPurge.ts (jamais ailleurs) ; ses écritures sont : pierre tombale (set), suppressions (documents d'une Miff, fiches,
    // lieux, code, par lots), mise à jour du compteur des demandes de lieu. Jamais `entitlements` (testé plus haut), jamais `bulkWriter` ni `recursiveDelete` (suppression non bornée).
    else if (nomDe(f) === 'excedentPurge.ts') {
      for (const e of ecritures) assert.ok(['.set(', '.update(', '.delete(', '.batch('].includes(e), `${f} : écriture inattendue ${e}`);
      assert.ok(ecritures.includes('.delete(') && ecritures.includes('.set(') && ecritures.includes('.batch('));
      assert.equal((code(texte).match(/\btx\.set\(/g) ?? []).length, 1, 'une seule création dans Firestore : la pierre tombale');
      assert.match(code(texte), /tx\.set\(refTombe, \{ deletedAt: ts\(maintenant\), nettoye: false \}\);/);
      assert.match(code(texte), /refTombe\.update\(\{ nettoye: true \}\);/);
    }
    // Ces fichiers n'ont que des `.set(`/`.update(` qui ne sont PAS Firestore (Map.set, empreinte .update, en-tête de réponse HTTP) : prouvé par l'absence de tout accès à Firestore.
    else if (['achatApple.ts', 'achatRegles.ts', 'jetonsGoogle.ts', 'recevoirNotificationsApple.ts'].includes(nomDe(f))) {
      assert.doesNotMatch(code(texte), /firebase-admin|\.doc\(|\.collection\(|runTransaction|getFirestore/, `${f} : aucun accès à Firestore`);
    } else assert.deepEqual(ecritures, [], `${f} : aucune écriture Firestore hors notifTraitement.ts, alerteTraitement.ts et achatTraitement.ts`);
  }
  assert.equal((traitementAlerte.match(/\.runTransaction\(/g) ?? []).length, 1);
  assert.match(traitementAlerte, /tx\.set\(refEtat,/);
  assert.match(traitement, /const refEtat = db\.doc\(`notifState\/\$\{miffId\}`\);/);
  assert.match(traitement, /tx\.set\(\s*refEtat,/);
  assert.equal((traitement.match(/\.runTransaction\(/g) ?? []).length, 1);
  assert.match(traitement, /await cible\.ref\.delete\(\{ lastUpdateTime: cible\.version \}\);/);
  // La référence supprimée vient de la lecture directe de users/{uid}/devices/{session.deviceId} (appareil.ref), jamais construite à la main.
  assert.match(traitement, /ref: appareil\.ref,/);
});

test("code : pas de fonction HTTP publique (onRequest) ni de onCall hors de appelable.ts (App Check et connexion toujours exigés)", () => {
  for (const { f, texte } of sources) {
    const c = code(texte);
    // SRV-7 : UNE seule fonction HTTP publique (point d'entrée d'Apple, protégé par la signature JWS) ; liste FONCTIONS_HTTP_PUBLIQUES_AUTORISEES de options.ts.
    if (nomDe(f) !== 'recevoirNotificationsApple.ts') assert.doesNotMatch(c, /\bonRequest\b/, `${f} : onRequest interdit sans décision de ticket (pas d'App Check)`);
    if (nomDe(f) !== 'appelable.ts') assert.doesNotMatch(c, /\bonCall\b/, `${f} : utiliser appelable() de appelable.ts`);
  }
  const a = code(sources.find((s) => nomDe(s.f) === 'appelable.ts').texte);
  assert.match(a, /enforceAppCheck:\s*true/);
  assert.match(a, /requete\.auth/);
  assert.match(a, /sign_in_provider\s*===\s*"anonymous"/, 'la connexion anonyme est refusée explicitement');
});

test('options.ts : retry autorisé = la seule fonction RTDN, minInstances 0, enforceAppCheck global', () => {
  const o = code(readFileSync(join(srcDir, 'options.ts'), 'utf8'));
  // SRV-7 : une seule reprise autorisée, celle du traitement idempotent des messages RTDN de Google Play.
  assert.match(o, /FONCTIONS_AVEC_RETRY_AUTORISEES:\s*readonly string\[\]\s*=\s*\[\s*"recevoirNotificationsGooglePlay",?\s*\]/);
  assert.match(o, /minInstances:\s*LIMITES\.minInstances/);
  assert.match(o, /minInstances:\s*0/);
  assert.match(o, /enforceAppCheck:\s*true/);
  assert.match(o, /setGlobalOptions\(/);
});

test("CNC-B : le journal users/*/notifications n'est écrit QUE dans la transaction de réservation, via cheminEntree (seul endroit où le chemin est construit), jamais lu, jamais supprimé par la fonction", () => {
  const journalNotif = code(sources.find((s) => nomDe(s.f) === 'journalNotif.ts').texte);
  assert.match(journalNotif, /cheminEntree = \(destinataireUid: string, entryId: string\): string => `users\/\$\{destinataireUid\}\/notifications\/\$\{entryId\}`;/);
  for (const { f, texte } of sources) {
    const c = code(texte);
    // Aucun autre fichier ne construit un chemin « notifications » à la main.
    if (nomDe(f) !== 'journalNotif.ts') assert.doesNotMatch(c, /\/notifications\b/, `${f} : le chemin du journal n'est construit que par journalNotif.ts`);
  }
  for (const nom of ['notifTraitement.ts', 'alerteTraitement.ts']) {
    const c = code(sources.find((s) => nomDe(s.f) === nom).texte);
    const transaction = c.slice(c.indexOf('db.runTransaction('), c.indexOf('bilan.lectures += 1;', c.indexOf('db.runTransaction(')));
    assert.match(transaction, /for \(const cible of cibles\) tx\.set\(db\.doc\(cheminEntree\(cible\.uid, entryId\)\), construireEntree\(/, `${nom} : une ligne par cible, dans la transaction`);
    assert.equal((c.match(/cheminEntree\(/g) ?? []).length, 1, `${nom} : une seule écriture de journal`);
    assert.doesNotMatch(c, /notifications.*\.get\(|\.get\(.*cheminEntree/, `${nom} : le journal n'est jamais lu par la fonction`);
  }
  // Aucune donnée de plus que les 6 clés : pas de prénom, photo, lieu, position, nom de Miff, jeton (le contenu exact est prouvé par journal-notif.test.mjs).
  assert.doesNotMatch(journalNotif, /firstName|prenom|avatar|jpeg|photo\b|lat\b|lng\b|token|jeton|miffName|address/i);
});
