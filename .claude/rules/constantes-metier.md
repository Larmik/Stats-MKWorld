---
name: constantes-metier
description: Littéraux métier : réutiliser l'ancre (ScoringConstants, mkcentralUrl, mkWorldRosters, BottomBarInset, TeamEntity.unknown…), créer l'ancre listée « à créer » au premier site touché.
paths:
  - "app/src/**/*.kt"
---

# Littéraux métier : réutiliser l'ancre existante

Un littéral métier présent à ≥ 2 sites ne reçoit pas de nouvelle copie. Ancres (« à créer » :
l'ancre n'existe pas encore, la créer au premier ticket qui touche un site) :

| Valeur | Ancre |
|---|---|
| Barème, scores de référence, id debug | `ScoringConstants` (`model/ScoringConstants.kt`) |
| Seuil de manche gagnée (> 41) | `ScoringConstants.MID_TRACK_SCORE` |
| Seuils Top 6 / Bot 6 (61 / 21) | `ScoringConstants.TOP6_MIN` / `BOT6_MAX` (à créer) |
| Courses par war (12) | `ScoringConstants.TRACKS_PER_WAR` (à créer) |
| Préfixe d'URL MKCentral | `String.mkcentralUrl` (`extension/StringExtension.kt`) |
| Filtre `game == "mkworld"` | `MKCTeam.mkWorldRosters()` (`extension/MKCTeamExtension.kt`) |
| Roster mkworld d'un joueur | `MKCPlayer.mkWorldRoster()` (`extension/MKCPlayerExtension.kt`, à créer) |
| Marge bottombar `90.dp` | `BottomBarInset` (`ui/Resources.kt`) |
| Rayon des cartes `6.dp` | `CardRadius` (`ui/Resources.kt`, à créer) |
| Adversaire irrésoluble | `TeamEntity.unknown(id)` (`database/entities/TeamEntity.kt`) |
| Seuil des classements | `Stats.MIN_RANKING_SAMPLE` |
| Allié : joueur extérieur à l'équipe venu en renfort, comme un invité (`rosterId == "-1"`, jamais « roster absent des rosters de l'équipe ») | `PlayerEntity.isAlly`, seule définition (`extension/PlayerEntityExtension.kt`, avec `ALLY_ROSTER_ID`) |
| Mode 24p (`teamOpponent.size > 1`) | `War.is24p` (à créer) |
| Filtre « wars de l'équipe » (multi-roster) | extension sur `List<War>` (à créer) |
| Id du joueur courant `"me"` | constante de route (à créer) |
| Rôles Firebase `0/1/2` | `Role` (`model/firebase/Role.kt`, `firebaseValue` persisté, `fromFirebase`) |

- Ancre à créer : la créer, y faire pointer les sites touchés par le ticket, et signaler les
  autres dans l'audit (D28, D30).

Principe « extraire à partir de 2 sites » et placement des extensions : cf. `code-style.md`.
