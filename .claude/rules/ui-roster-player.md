---
name: ui-roster-player
description: "Affichage : nom/tag du roster et logo de l'équipe, adversaire non résolu dégradé en TeamEntity.unknown (jamais effacé), PlayerMedallion unique et listing homogène."
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/ui/stats/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/extension/WarExtension.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/database/entities/TeamEntity.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/DiagnosticRepository.kt"
---

# Affichage roster vs équipe, adversaire inconnu, médaillon joueur

## Roster plutôt qu'équipe

Les wars sont rattachées au rosterId (hôte et adversaire). Dès que la distinction est possible :

- nom et tag = ceux du **roster** (`MKCTeamRoster`, `RosterInfo` de `TeamEntity.rosters`), sauf la
  ligne « Équipe » de la fiche joueur, qui montre l'équipe ;
- avatar / logo = celui de l'**équipe parente** (un roster n'a pas de logo) ;
- vaut pour nom de war, en-têtes de line-up, preview d'adversaire, libellés de stats ;
- résoudre via `TeamEntity.rosters`, sans appel réseau ; garder le rosterId comme id d'appariement
  score/pénalité.
- Roster ou équipe hôte : jamais `single` / `first` sur une donnée synchronisée, toujours un repli.
- `TeamEntity.color`, `MKCTeam.color` et `MKCPlayerRoster.teamColor` sont des index de palette :
  toujours `toTeamColor()`.
- Écusson d'équipe : `TeamCrest` (rond, bordé) ; logo brut : `MKTeamLogo`. Jamais de repli couleur + tag recopié.
- Équipe hôte affichée : `hostRoster` / `hostDisplayTeam`, jamais reconstruite dans un VM.
- Remplacer un id d'équipe dans une war met à jour tous ses porteurs : `teamOpponent`,
  `penalties[].teamId`, `scores[].teamId`.

## Adversaire non résolu : dégrader, jamais effacer

- Un id qui ne résout aucune `TeamEntity` locale reste dans la liste : pas de `mapNotNull` sur une
  résolution.
- Repli = `TeamEntity.unknown(id, name)` (`database/entities/TeamEntity.kt`), unique fabrique, `name`
  fourni par `DatabaseRepository.unknownTeamName` : ne pas
  recopier `"Équipe inconnue"` / `"???"`. Cf. `DatabaseRepository.opponentTeams(war)`.
- Écriture / migration : ne jamais remplacer un identifiant par un id non résolvable (vérifier
  `getTeam(nouvelId) != null` avant).

## Médaillon joueur

- Joueur absent de Room : ligne ou tuile conservée avec un repli, une par joueur. Exception : les classements de
  membres, où il est écarté.
- Composant unique `PlayerMedallion` (`ui/cells/PlayerMedallion.kt`) : pas de pastille d'initiales
  locale.
- Photo MKCentral si disponible (`PlayerEntity.avatar`, préfixe via `String.mkcentralUrl`),
  initiales sinon. Les initiales restent dessinées sous la photo pendant le chargement et en cas
  d'échec : pas de placeholder gris.
- Un composant reçoit le chemin MKCentral et préfixe via `mkcentralUrl` (idempotent) ; ne pas
  préfixer avant.
- Nom de joueur affiché : toujours `String.displayName`.
- Dans un même listing, tous les joueurs sont traités à l'identique, joueur courant compris : si
  les autres n'ont pas de photo, il affiche aussi ses initiales.
- Ne jamais régresser un écran où tous les joueurs ont une photo (`AddWar`, `TeamProfile`).
- Deux sections visuellement distinctes (Membres / Alliés) sont deux listings séparés.
- Côté données : peupler l'avatar de tous les joueurs d'un listing ou d'aucun (cf.
  `data-network.md`).
