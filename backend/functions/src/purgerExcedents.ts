// PREM-FIN-B v2 : `purgerExcedents` (fonction PLANIFIEE, une fois par jour a 4 h, heure de Paris) : la SEULE fonction du projet qui supprime des Miffs, des lieux ou des fiches de membres,
// et la SEULE fonction planifiee (options.ts : FONCTIONS_PLANIFIEES_AUTORISEES). Jamais appelable depuis un telephone : aucun point d'entree public (le planificateur l'appelle avec une
// identite, `prem-fin-sync`, qui detient `Cloud Run Invoker` sur ce service seul : la CLI de deploiement le pose). Elle examine les acces Miff+ dont la fin est dans les 14 jours qui precedent le delai
// jours (aussi ceux accordes a la main, qui expirent sans ecriture) et supprime l'excedent des comptes dont la fin est CONFIRMEE par le store depuis PURGE_DELAY_DAYS (excedentPurge.ts :
// regles, relecture avant chaque suppression, alerte en cours, au plus N Miffs et ~45 s). Tant que `billingConfig/options.purgeExcedents` n'est pas `true`, elle tourne A BLANC. Aucune
// nouvelle tentative automatique (retryCount 0) : le lendemain reprend. Le gestionnaire ne leve JAMAIS : le SDK journaliserait le message de l'exception (qui pourrait contenir un chemin,
// donc un identifiant) ; seuls les codes fixes de journal.ts sortent.
import { onSchedule } from "firebase-functions/v2/scheduler";
import { getFirestore } from "firebase-admin/firestore";
import { appAdmin } from "./appAdmin.js";
import { journaliser } from "./journal.js";
import { LIMITES_PURGE } from "./options.js";
import { purgerExcedents as purger } from "./excedentPurge.js";

export const purgerExcedents = onSchedule(
  {
    schedule: "0 4 * * *",
    timeZone: "Europe/Paris",
    retryCount: 0,
    // Compte DEDIE aux roles minimaux, jamais le compte par defaut ; litteral exige par le test garde-couts. Le planificateur s'authentifie avec ce meme compte.
    serviceAccount: "prem-fin-sync@miff-3d283.iam.gserviceaccount.com",
    maxInstances: LIMITES_PURGE.maxInstances,
    memory: LIMITES_PURGE.memory,
    timeoutSeconds: LIMITES_PURGE.timeoutSeconds,
  },
  async () => {
    try {
      await purger({ db: getFirestore(appAdmin()), maintenant: () => new Date(), chrono: () => Date.now() });
    } catch {
      journaliser("error", "excedent.erreur", { resultat: "erreur" });
    }
  },
);
