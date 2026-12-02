// Plan de test, section 33 : FIN D'ABONNEMENT MIFF+ (PREM-FIN-B v2, ticket docs/tickets/prem-fin-v2.md §9 et critere FB10), cas PF1 a PF5. AUCUNE REGLE MODIFIEE : la suppression des excedents
// est faite par le serveur (Admin SDK, simule ici par `h.admin`), qui ignore les regles. Ces cas prouvent que (1) la v2 n'ouvre AUCUN chemin nouveau aux clients, (2) l'etat laisse par le
// serveur (index d'appartenance conserves, fiches supprimees, pierre tombale) est celui que les procedures clientes existantes (« Nettoyage au lancement », message d'acces perdu)
// savent traiter avec les regles actuelles, et que ce qu'elles font alors reste permis.
// Comptes du jeu de depart : alice (creatrice de M1), bob et carol (membres de M1), zoe (creatrice de M2), eve (etrangere).
import {
  ID, suite, assertFails, assertSucceeds, readRules, T0, createMiffOps, commit, CODE,
} from '../helpers/fixtures.js';

const s = suite();

/** Ce que fait `purgerExcedents` pour une Miff creee en exces : pierre tombale, code, TOUS les documents sous la Miff, la Miff ; les index d'appartenance des membres sont CONSERVES. */
async function purgeServeur(h, miffId, code, membres) {
  await h.admin(async (f) => {
    await f.doc(`miffsDeleted/${miffId}`).set({ deletedAt: T0 });
    await f.doc(`joinCodes/${code}`).delete();
    await f.doc(`miffs/${miffId}`).delete();
    for (const col of ['status', 'positions', 'photos', 'alerts', 'places', 'placeRequests', 'meta']) {
      for (const d of (await f.collection(`miffs/${miffId}/${col}`).get()).docs) await d.ref.delete();
    }
    for (const uid of membres) await f.doc(`miffs/${miffId}/members/${uid}`).delete();
  });
}

s.tc('PF1', 'AUCUN CHEMIN NOUVEAU : les documents que prevoyait l\'ancien ticket (`downgrades/{uid}`, `miffs/{id}/meta/dormancy`) et tout etat de la fin d\'abonnement restent refuses a tous (lecture, liste, ecriture) : aucune regle ne les mentionne', async (h) => {
  const chemins = ['downgrades/alice', `miffs/${ID.M1}/meta/dormancy`, 'excedents/alice', `miffs/${ID.M1}/meta/purge`, 'users/alice/purge/etat'];
  for (const chemin of chemins) {
    for (const who of ['alice', 'bob', 'eve']) {
      await assertFails(h.db(who).doc(chemin).get());
      await assertFails(h.db(who).doc(chemin).set({ state: 'dormant' }));
    }
    await assertFails(h.anon().doc(chemin).get());
  }
  await assertFails(h.db('alice').collection('downgrades').get());
  await assertFails(h.db('alice').collectionGroup('dormancy').get());
});

s.tc('PF2', 'APRES la suppression d\'une Miff par le serveur (index CONSERVES) : un ancien membre ne lit plus rien de la Miff (Miff, fiches, statuts, lieux, code), lit son index, et le supprime (repli du « Nettoyage au lancement »)', async (h) => {
  await purgeServeur(h, ID.M1, CODE.M1, ['alice', 'bob', 'carol']);
  for (const who of ['alice', 'bob', 'carol']) {
    await assertFails(h.db(who).doc(`miffs/${ID.M1}`).get());
    await assertFails(h.db(who).doc(`miffs/${ID.M1}/members/${who}`).get());
    await assertFails(h.db(who).collection(`miffs/${ID.M1}/members`).get());
    await assertFails(h.db(who).collection(`miffs/${ID.M1}/places`).get());
    await assertFails(h.db(who).doc(`miffs/${ID.M1}/status/alice`).get());
    // L'index d'appartenance est CONSERVE : l'app le lit, constate que la Miff n'existe plus (message d'acces perdu), puis le supprime.
    const index = await assertSucceeds(h.db(who).doc(`users/${who}/memberships/free`).get());
    if (index.get('miffId') !== ID.M1) throw new Error('index conserve par le serveur');
    await assertSucceeds(h.db(who).doc(`users/${who}/memberships/free`).delete());
  }
  // L'identifiant ne sert plus jamais : une creation avec la meme identite est refusee (pierre tombale).
  const ops = createMiffOps({ uid: 'eve', miffId: ID.M1, code: CODE.NEW });
  await assertFails(commit(h.db('eve'), [ops.miff, ops.code, ops.member, ops.index]));
  // Le code ne mene plus a la Miff (supprime).
  const code = await assertSucceeds(h.db('eve').doc(`joinCodes/${CODE.M1}`).get());
  if (code.exists) throw new Error('le code est supprime');
});

s.tc('PF3', 'APRES le depart force d\'une Miff REJOINTE (fiche, statut, photo, position supprimes par le serveur ; Miff, code et index CONSERVES) : la personne ne lit plus la Miff, peut supprimer son index ; les autres membres lisent toujours', async (h) => {
  await h.admin(async (f) => {
    for (const col of ['members', 'status', 'photos', 'positions']) await f.doc(`miffs/${ID.M1}/${col}/bob`).delete();
  });
  await assertFails(h.db('bob').doc(`miffs/${ID.M1}`).get());
  await assertFails(h.db('bob').doc(`miffs/${ID.M1}/members/alice`).get());
  await assertFails(h.db('bob').doc(`miffs/${ID.M1}/status/alice`).get());
  await assertSucceeds(h.db('bob').doc('users/bob/memberships/free').get());
  await assertSucceeds(h.db('bob').doc('users/bob/memberships/free').delete());
  // Les autres membres ne voient aucun changement (code non renouvele, fiches intactes).
  const miff = await assertSucceeds(h.db('carol').doc(`miffs/${ID.M1}`).get());
  if (miff.get('joinCode') !== CODE.M1) throw new Error('code non renouvele');
  await assertSucceeds(h.db('carol').doc(`miffs/${ID.M1}/members/alice`).get());
  await assertSucceeds(h.db('carol').doc(`miffs/${ID.M1}/members/bob`).get().then((x) => { if (x.exists) throw new Error('fiche de bob supprimee'); return x; }));
  await assertSucceeds(h.db('alice').doc(`miffs/${ID.M1}`).get());
});

s.tc('PF4', 'LIBERATION DE LA PLACE : apres le depart force, la personne (index supprime par son app) peut rejoindre ou creer une autre Miff gratuite ; tant que l\'index est la, le second index gratuit reste refuse (limite existante, conservee)', async (h) => {
  await h.admin(async (f) => {
    for (const col of ['members', 'status', 'photos', 'positions']) await f.doc(`miffs/${ID.M1}/${col}/bob`).delete();
  });
  const ops = createMiffOps({ uid: 'bob', miffId: ID.NEW, code: CODE.NEW });
  await assertFails(commit(h.db('bob'), [ops.miff, ops.code, ops.member, ops.index]));
  await assertSucceeds(h.db('bob').doc('users/bob/memberships/free').delete());
  await assertSucceeds(commit(h.db('bob'), [ops.miff, ops.code, ops.member, ops.index]));
});

s.tc('PF5', 'REVUE DU TEXTE : aucune regle ne mentionne `downgrades`, `dormancy`, `purge` ni `excedent` ; le bloc `entitlements` est inchange (get proprietaire seul, liste et ecriture refusees) ; la regle finale refuse tout', async () => {
  const texte = readRules().replace(/\/\/.*$/gm, '');
  if (/downgrades|dormancy|purgeExcedents|excedent/i.test(texte)) throw new Error('aucune regle ne doit mentionner la fin d\'abonnement : le serveur ignore les regles et les clients n\'y accedent pas');
  const bloc = /match \/entitlements\/\{uid\} \{([\s\S]*?)\n    \}/.exec(texte);
  if (!bloc) throw new Error('bloc entitlements introuvable');
  const regles = bloc[1].split('\n').map((l) => l.trim()).filter(Boolean);
  if (JSON.stringify(regles) !== JSON.stringify(['allow get: if isSelf(uid);', 'allow list: if false;', 'allow write: if false;'])) throw new Error(`regles entitlements inattendues : ${regles.join(' | ')}`);
  if (!/match \/\{document=\*\*\} \{\s*allow read, write: if false;\s*\}/.test(texte)) throw new Error('la regle finale doit tout refuser');
});
