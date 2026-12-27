---
name: worker
description: Workers — enfilage via WorkerRepository, nom de classe = identifiant WorkManager, base MKCoroutineWorker, prochain passage à 4 h en heure absolue, enqueueUniqueWork, libellés de notification en ressources.
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/worker/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/WorkerRepository.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/extension/ContextExtension.kt"
---

# Workers (WorkManager)

- Enfiler un worker (périodique ou one-shot) passe par `WorkerRepository`, jamais depuis un
  composable (cf. `architecture.md`).
- Le nom de classe sert d'identifiant WorkManager (`uniqueWorkName = W::class.simpleName`) : ne pas
  renommer un worker, l'ancienne tâche planifiée resterait orpheline.
- Tout worker étend `MKCoroutineWorker` (`@HiltWorker` + `@AssistedInject`).
- Un worker lit le résultat de sa tâche : échec → nouvelle tentative (exception levée dans `task()`),
  notification seulement en succès.
- Passage périodique à 4 h : heure absolue du prochain 4 h (`setNextScheduleTimeOverride`), pas de
  délai initial (avec `UPDATE`, il compte depuis le premier enfilage : l'heure dérive).
- `KEEP` à l'ouverture de l'app (un passage en retard ou en reprise n'est pas repoussé) ; `UPDATE`
  réservé au worker, à la fin d'un passage.
- Unicité : `enqueueUniqueWork` / `enqueueUniquePeriodicWork` avec sa politique, plutôt que
  `cancelAllWorkByTag` + `enqueue`.
- Libellés de notification en ressources `R.string` (cf. `ui-strings.md`).
