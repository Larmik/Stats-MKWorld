---
name: constantes-metier
description: "Littéraux métier : réutiliser l'ancre (ScoringConstants, mkcentralUrl, mkWorldRosters, BottomBarInset, TeamEntity.unknown…), ne créer une ancre qu'au 2e site (jamais pour un usage unique)."
paths:
  - "app/src/**/*.kt"
---

# Littéraux métier : réutiliser l'ancre existante

Un littéral métier présent à ≥ 2 sites ne reçoit pas de nouvelle copie. Une constante n'existe
qu'à partir de 2 usages : un littéral à site unique reste inline (cf. `code-style.md`). Ancres existantes :

| Valeur | Ancre |
|---|---|
| Barème, scores de référence | `ScoringConstants` (`model/ScoringConstants.kt`) |
| Seuil de manche gagnée (> 41) | `ScoringConstants.MID_TRACK_SCORE` |
| Courses par war (12) | `ScoringConstants.TRACKS_PER_WAR` |
| Taille de line-up (6) | `ScoringConstants.LINEUP_SIZE` |
| Préfixe d'URL MKCentral | `String.mkcentralUrl` (`extension/StringExtension.kt`) |
| Filtre `game == "mkworld"` | `MKCTeam.mkWorldRosters()` ; joueur : `MKCPlayer.mkWorldRosters()` / `mkWorldRoster()` (`extension/`) |
| Marge bottombar `90.dp` | `BottomBarInset` (`ui/Resources.kt`) |
| Adversaire irrésoluble | `TeamEntity.unknown(id, name)`, `name` localisé par `DatabaseRepository.unknownTeamName` |
| Équipe hôte affichée | `hostRoster` / `hostDisplayTeam` |
| Mode 24p | `War.is24p` / `WarEntity.is24p` |
| Places par course (12, 24) | `ScoringConstants.PLAYERS_12P` / `PLAYERS_24P` |
| Éclairs max par joueur et course | `ScoringConstants.MAX_SHOCKS` |
| Milieu d'une war | `ScoringConstants.MID_WAR_SCORE` |
| Montants de pénalité | `ScoringConstants.PENALTY_AMOUNTS` |
| Seuil des classements | `Stats.MIN_RANKING_SAMPLE` |
| Allié : joueur extérieur à l'équipe venu en renfort, comme un invité (`rosterId == "-1"`, jamais « roster absent des rosters de l'équipe ») | `PlayerEntity.isAlly`, seule définition (`extension/PlayerEntityExtension.kt`, avec `ALLY_ROSTER_ID`) |
| Rôles Firebase `0/1/2` | `Role` (`model/firebase/Role.kt`, `firebaseValue` persisté, `fromFirebase`) |

- Valeur à un seul site (ex. Top 6 / Bot 6, rayon de carte) : pas d'ancre ; elle se
  crée au 2e site, en y faisant pointer les deux.

Principe « extraire à partir de 2 sites » et placement des extensions : cf. `code-style.md`.
