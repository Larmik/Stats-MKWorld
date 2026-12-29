---
name: data-repositories
description: "Repositories : one-shot en suspend, Flow pour les émissions multiples, écouteur Firebase sur le nœud lu, pont Task par awaitResult(), clear*() jamais en boucle."
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/datasource/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/usecase/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/worker/**"
---

# Repositories et data sources : suspend / Flow, Firebase, écritures destructives

## `suspend` pour le one-shot, `Flow` pour les émissions multiples

- One-shot (auth, `get`, écriture, suppression, action) → `suspend fun` renvoyant le résultat. Ne
  pas emballer un one-shot dans `callbackFlow` / `flowOf` consommé par `firstOrNull()`.
- Source qui émet dans le temps (`listenToCurrentWar`, DataStore, Room streaming, événements) →
  `Flow`.
- Écouteur ou lecture Firebase posé sur le nœud lu (`child("currentWars").child(id)`), jamais sur
  la racine : la racine transfère toute la base à chaque écriture. Id nul ou vide → pas d'appel
  (`child("")` vise le parent).
- Accès synchrone (`Firebase.auth.currentUser != null`) → ni `suspend` ni `Flow`.
- Pont `Task` Firebase / ML Kit : `Task<T>.awaitResult()` (`extension/TaskExtension.kt`), point
  unique ; ne pas réécrire de `suspendCancellableCoroutine`.

## Lecture et parsing RTDB

- Parsing d'un `Map` RTDB : `toString().toLongOrNull()`, `as? Number`, cast de liste vérifié ; un
  enfant invalide est ignoré (`runCatching` par enfant), jamais d'exception qui fait échouer toute
  la liste. Le `runCatching` couvre aussi le nettoyage après `getValue` ; une liste relue peut
  contenir des `null`.
- Le type de retour d'une lecture distingue échec et absence (`null` en échec, liste vide si absent).

## Écriture

- Écriture RTDB dont le succès conditionne une écriture Room ou un message à l'UI : attendre la
  `Task` (`awaitResult()`). Fire-and-forget toléré pour l'état live
  (`currentWars`) et pour une écriture qui doit partir hors ligne (`writeWar`, `releaseCurrentWar`),
  **après** l'écriture locale : la file RTDB est en mémoire, perdue si l'app est tuée.
- Exception, annulation et validation d'une war : libérer les joueurs en RTDB
  (`releaseCurrentWar`, non attendu) **avant** de les libérer en Room, pour qu'une lecture qui suit
  ne réengage pas un joueur. La war elle-même reste écrite en local d'abord.
- Clé d'un nœud `wars/` ou `currentWars/` = `war.teamHost`, jamais le roster courant du compte.
- Tout appel **réseau** Firebase attendu est borné (10 s RTDB et auth, 3 s Remote Config, 60 s
  Cloud Functions).
- Un accès RTDB attend `signInAnonymously()` : lecture par `read()` ; une écriture sans lecture
  préalable l'attend aussi.
- Une liste ou une war lue avec rejet des éléments invalides ne sert jamais à un `setValue`
  intégral : écrire le seul enfant modifié, ou abandonner si un élément a été rejeté.
- Suite d'écritures d'un repository (outils Debug, migration) : sous `NonCancellable`, comme dans
  un VM.
- Ligne Room existante : `UPDATE` ciblé ou `copy()` de l'entité lue, jamais une entité reconstruite
  avec des valeurs par défaut.
- Lecture Room qui décide d'une écriture propre à une équipe : filtrée sur l'id d'équipe.
- Jamais d'écriture conditionnée à une lecture vide sans distinguer échec et absence :
  `awaitSnapshot` renvoie `null` en échec → aucune écriture ; nœud absent =
  `DataSnapshot.exists() == false`.

## Écriture destructive

- `clear*()` vide toute la table : jamais dans une méthode qui traite un élément et qu'on appelle
  en boucle. Un seul clear avant la boucle, ou purge + réécriture en une passe (cf. `fetchTeams`).
- Purger une table seulement quand toutes les données qu'elle porte sont lues ; purge et réécriture
  sous `NonCancellable`.
- Une donnée écrite en local d'abord n'est pas purgée tant que RTDB ne l'a pas confirmée.
- Une liste MKCentral vide là où des données sont attendues vaut un échec : pas de purge.
- Une seule synchro à la fois : `fetchData` reste sérialisé (`Mutex`).
- `tags/` (RTDB, `setValue` intégral via `DiagnosticRepository.fetchTags`) n'est réécrit que par
  l'action manuelle Debug, jamais depuis une synchro (`fetchData`, `fetchTeams`, workers). Cf. #164.

## Pas de doublon

- Pas de nouveau repository, data source ni usecase si un existant couvre le même domaine : étendre
  l'existant avant de créer ; toute création est justifiée dans la PR.

## Renvois

- Injection, couche données sans UI, UseCase ou repository : cf. `architecture.md`.
- Appels réseau par élément d'une collection : cf. `data-network.md`.
