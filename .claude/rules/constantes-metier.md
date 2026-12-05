---
name: constantes-metier
description: Littéraux métier : réutiliser l'ancre existante (ScoringConstants, mkcentralUrl, mkWorldRosters, BottomBarInset, TeamEntity.unknown…), créer l'ancre manquante.
paths:
  - "app/src/**/*.kt"
---

# Littéraux métier : réutiliser l'ancre existante

Un littéral métier présent à ≥ 2 sites ne reçoit pas de nouvelle copie. Ancres existantes :

| Valeur | Ancre |
|---|---|
| Barème, scores de référence, id debug | `ScoringConstants` (`model/ScoringConstants.kt`) |
| Préfixe d'URL MKCentral | `String.mkcentralUrl` (`extension/StringExtension.kt`) |
| Filtre `game == "mkworld"` | `MKCTeam.mkWorldRosters()` (`extension/MKCTeamExtension.kt`) |
| Marge bottombar `90.dp` | `BottomBarInset` (`ui/Resources.kt`) |
| Adversaire irrésoluble | `TeamEntity.unknown(id)` (`database/entities/TeamEntity.kt`) |
| Seuil des classements | `Stats.MIN_RANKING_SAMPLE` |

- Sans ancre (sentinelle allié `"-1"`, rôles `0/1/2`, test de mode `teamOpponent.size > 1`) :
  créer la constante / l'enum / l'extension, y faire pointer les sites touchés par le ticket, et
  signaler les autres dans l'audit (G2, G6, D28, D30).

Principe « extraire à partir de 2 sites » et placement des extensions : cf. `code-style.md`.
