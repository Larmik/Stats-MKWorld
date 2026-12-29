---
name: data-network
description: "Réseau par élément : parallèle seulement à petit volume, séquentiel si MKCentral throttle, chaque élément tolérant à l'échec, champ persistant peuplé au fetch, DTO limités aux champs lus."
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/datasource/network/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/network/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/usecase/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/worker/**"
  - "app/src/main/java/**/*ViewModel.kt"
---

# Réseau par élément d'une collection

- Parallèle (`coroutineScope { items.map { async { … } }.awaitAll() }`) seulement si l'API tient la
  rafale et pour la lecture d'un petit lot à la demande, dans un repository, chaque élément sous
  `runCatching`.
- Séquentiel (ou lots de 3-4) dès que l'API throttle : symptôme = `successResponse == null` sans
  exception sur une partie des éléments. MKCentral throttle en synchro (#50 : `FetchUseCase.fetchTeam`).
- Chaque élément est tolérant à l'échec (`runCatching { … }.getOrNull()`) : il dégrade, les autres
  sont écrits. L'annulation, elle, est relancée (cf. `kotlin-android.md`).
- Peupler au fetch un champ persistant (ex. `PlayerEntity.avatar`) dès qu'un endpoint le fournit ;
  vérifier la réponse live avant de conclure qu'un endpoint ne l'a pas (`registry/teams/{id}` ne
  porte pas l'avatar des membres, `registry/players/{id}` si).
- Peupler tous les éléments d'un listing ou aucun (cf. `ui-roster-player.md`).

- Boucle réseau par élément sous `withTimeoutOrNull` : éléments absents du cache d'abord, valeur en
  cache gardée sinon. La somme des sous-délais, `restoreCurrentWarPlayers` comprise, tient dans le délai global de la synchro (25 s).
- Une API Retrofit renvoie `NetworkResponse<T>`, lu par `successResponse` ; le call adapter convertit
  et trace l'erreur : ni `try/catch` ni trace dans la data source, sauf appel de Cloud Function, hors Retrofit,
  qui trace lui-même.

## DTO

- Ne mapper que les champs lus ; nullable tout champ que l'API peut omettre ou rendre `null`. Vaut
  aussi pour les miroirs Protobuf `MKC*` : un champ non lu est retiré ou nullable.
