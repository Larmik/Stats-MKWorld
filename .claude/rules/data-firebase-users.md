---
name: data-firebase-users
description: "Firebase users / newAllies : rôle porté par les membres, droits par rôle (war = Admin+), allié = renfort extérieur (rosterId \"-1\"), toujours role = 0, un membre qui part devient allié (jamais supprimé)."
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/FirebaseRepository.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/DiagnosticRepository.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/usecase/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/firebase/User.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/database/entities/PlayerEntity.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/teamProfile/TeamProfileViewModel.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/playerProfile/PlayerProfileViewModel.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/currentWar/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/addWar/AddWarViewModel.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/warList/WarListScreen.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/warList/WarListViewModel.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/debug/**"
---

# Membres, alliés et transferts (Firebase `users` / `newAllies`)

Détail technique : `docs/TECHNICAL.md` (tables Firebase, § synchro `FetchUseCase`).

## Rôles

- Un **membre** vit dans `users/{teamId}` et porte son rôle (Leader 2 / Admin 1 / Membre 0).
- Droits : créer une war et ajouter un allié (profil d'un joueur comme onglet Équipe) = Admin et
  Leader (rôle ≥ 1) ; bascule de rôle et nouvelle saison = Leader (rôle 2) seul. Garde dans le VM,
  pas seulement sur l'affichage du bouton ; rôle lu via `CurrentRoleUseCase` (point unique).
- Un joueur n'est que dans un seul roster MKWorld à la fois ; « multi-roster » désigne une équipe
  à plusieurs rosters.
- Un leader **ou** un manager MKCentral (dans l'un des rosters mkworld) est Leader RTDB (2),
  répercuté lors de `fetchTeam` ; un leader déchu repasse Membre, un Admin (1) non leader MKCentral
  est conservé.
- `writeUser` écrase le nœud (`setValue`) : il **ne préserve pas** le rôle. Toute réécriture d'un
  membre existant passe par `updateChildren` des seuls champs modifiés, ou relit le rôle avant
  d'écrire. `updatePlayerCurrentWar` ne touche que `currentWar` si le nœud existe, membre ou allié.
- Nœud `users/` ou `newAllies/` existant sans `id` (laissé par `releaseCurrentWar`) : toute
  écriture partielle complète `id`, `name` et `role`.
- `discordId` suit MKCentral, vide compris : toute réécriture d'un membre depuis MKCentral l'aligne.
- Un **allié** est un joueur extérieur à l'équipe venu jouer en renfort, à la manière d'un
  invité : enregistré dans `newAllies/{teamId}`, `rosterId == "-1"` en Room (`PlayerEntity.isAlly`,
  `constantes-metier.md`) ; jamais déduit d'un roster absent des rosters de l'équipe.
- Un allié a **toujours** `role = 0` : les écritures d'allié à 0 (`writeAlly` avec `User(player)`)
  sont correctes pour un nœud absent ; sur un allié existant, `updateChildren`, pour ne pas effacer
  son `currentWar`.

## `currentWar` d'un joueur

- `currentWar` d'un joueur (membre ou allié) : par `FirebaseRepository`, `updatePlayerCurrentWar`
  pour engager (lit le nœud, attend l'écriture), `releaseCurrentWar` pour libérer (sans lecture,
  fonctionne hors ligne) ; jamais par un bloc membre / allié recopié dans un VM.
- Avant de proposer des joueurs : `refreshCurrentWars()`, puis `releaseIfOrphan(activeWarIds)`, puis
  `isEngaged`.
- `currentWar` lu sur RTDB : relever `lineUpVersion` avant la lecture, écrire par `syncLineUp` /
  `syncPlayers` ; action locale par `writeLineUp` / `releaseLineUp`.

## Transferts (`DiagnosticRepository.manageTransferts`, lancé depuis l'écran Debug)

- Un membre qui quitte l'équipe MKCentral **devient allié** (`role = 0`) : ses wars et stats en
  dépendent. S'il a rejoint une autre équipe, il y est aussi écrit à 0, sans écraser un membre
  existant. Il n'est retiré de `users/{teamId}` qu'après confirmation de ces écritures.
- Un allié devenu membre rejoint le roster avec `role = 0` ; un membre déjà dans `users/` n'est
  jamais réécrit (rôle conservé).
- Lecture en échec ≠ absent : lire les membres par `getMembers` (`null` = échec, aucune écriture)
  et vérifier le `Boolean` de chaque écriture avant de supprimer ou d'annoncer un succès.
