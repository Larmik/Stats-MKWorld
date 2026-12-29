---
name: build-cloud-functions
description: "Cloud Functions : auth puis paramètres vérifiés, secret par defineSecret, rien de sensible dans les journaux, maxInstances et délai, valeurs partagées avec l'app changées des deux côtés."
paths:
  - "functions/**"
---

# Cloud Functions

- Auth vérifiée d'abord, puis chaque paramètre (type, longueur, liste blanche).
- Secret par `defineSecret`, déclaré dans la seule fonction qui l'utilise.
- Ni code, ni token, ni corps de réponse dans les journaux ou les erreurs.
- `maxInstances` et délai d'appel sortant posés.
- Valeurs partagées avec l'app (région, URI de retour, noms) changées des deux côtés dans le même
  ticket.
- Fonction ouverte à l'auth anonyme : quota par uid ; un état en mémoire est propre à chaque fonction
  et à chaque instance.
- Ne renvoyer à l'app que les champs qu'elle lit.
- Échec du service tiers : `HttpsError` au code adapté, statut seul dans le message, et un journal.
- Nouveau paramètre facultatif tant que `minimumVersion` admet une version qui ne l'envoie pas.
