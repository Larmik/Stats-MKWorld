---
name: worker
description: Workers — enfilage via WorkerRepository, nom de classe = identifiant WorkManager, base MKCoroutineWorker, délai vers 4 h modulo 24, enqueueUniqueWork, libellés de notification en ressources.
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/worker/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/WorkerRepository.kt"
---

# Workers (WorkManager)

- Enfiler un worker (périodique ou one-shot) passe par `WorkerRepository`, jamais depuis un
  composable (cf. `architecture.md`).
- Le nom de classe sert d'identifiant WorkManager (`uniqueWorkName = W::class.simpleName`) : ne pas
  renommer un worker, l'ancienne tâche planifiée resterait orpheline.
- Tout worker étend `MKCoroutineWorker` (`@HiltWorker` + `@AssistedInject`).
- Délai initial vers le prochain passage à 4 h calculé modulo 24 (`(24 + 4 - heure) % 24`), jamais
  un délai pouvant dépasser 24 h.
- Unicité : `enqueueUniqueWork` / `enqueueUniquePeriodicWork` avec sa politique, plutôt que
  `cancelAllWorkByTag` + `enqueue`.
- Libellés de notification en ressources `R.string` (cf. `ui-strings.md`).
