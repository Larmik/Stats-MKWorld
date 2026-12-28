# Review initiale — Stats MKWorld

Revue complète du projet, zone par zone, sur le commit `1ba1589` (28/12/2026) ; elle remplace celle du 27/12, consultable dans git. **La numérotation repart de zéro** : les R / O cités par les issues antérieures renvoient à l'ancienne version.
**Lecture statique** : aucun build, aucun essai sur appareil. « Déduit du code, non reproduit » reprend la réserve posée par la zone ; un constat « à confirmer » attend un rejeu.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/` ; exceptions : `res/` = `app/src/main/res/`, et `app/`, `docs/`, `.claude/`, `gradle*`, `database.rules.json`, `.gitignore`, `CLAUDE.md` depuis la racine. Description des zones : [areas/](areas/) ; vue d'ensemble : [overview.md](overview.md).
Identifiants : R = 🔴, O = 🟠, M = 🔵. Colonne Suivi : entrée d'[AUDIT.md](AUDIT.md) ou issue ouverte ; « — » = non suivi. T§ / F§ / A§ = [TECHNICAL.md](TECHNICAL.md) / [FUNCTIONAL.md](FUNCTIONAL.md) / AUDIT.md ; CT = cas du cahier de tests ; `review 3a` = contrôle de correction du skill `review`.

## Synthèse

| | 🔴 | 🟠 | 🔵 |
|---|---|---|---|
| **Constats ouverts** (dédoublonnés) | 2 | 6 | 8 |

Les constats traités sont supprimés ; les fiches [areas/](areas/) décrivent les zones.

**Déjà suivis, à ne pas ticketer de nouveau** : R6 (AUDIT A2, #267 ; #129 est fermée) et O14 (AUDIT A4, #126), tous deux cotés 🟠 dans l'audit. Tickets ouverts : #488 (O28, M26, M36), #493 (R5, O59, M99), #503 (O31 à O33, M37, M46). Toujours ouverts, sans constat ici : B35 (#31), C2 (#125), C5 (#127), T3 (#110).

**À traiter d'abord** : R5, **avant** tout déploiement des règles RTDB en production.

**24 joueurs** (création masquée, sans effet aujourd'hui, #503) : O31, O32, O33. À vérifier avec un joueur, non compté : dix liaisons d'intermission n'existent que dans un sens (ex. `WS → rKTB`, `DKS → PS`), `model/local/Maps.kt:60-91`.

## 🔴 Bloquants

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| R5 | Règles incompatibles avec l'overlay OBS tel que la rule le décrit : il lit `currentWars` et `tags` sans authentification, or toute lecture exige `auth != null`. Déployées en production, elles le coupent sans erreur dans l'app. À confirmer dans le dépôt WarOverlay et sur les règles de production (non consultés). Piste : lecture publique de ces deux nœuds, ou auth anonyme côté overlay. | `data-war-overlay.md` | `database.rules.json:3,25-37` | A11 | #493 (lié : AUDIT A2, #267) |
| R6 | N'importe quel compte anonyme lit toute la base (ids Discord compris) et peut modifier ou effacer les wars, rôles, saisons et alliés de toutes les équipes. Seule condition : `auth != null` ; aucun `.validate`. Les rôles Admin / Leader ne sont appliqués que par l'app. | `build-release-securite.md` (Règles RTDB) | `database.rules.json:3,7,14,21,27,32,36` | A11 | **déjà suivi** : AUDIT A2, #267 (#129 fermée) |

## 🟠 Importants

### Déjà suivi

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O14 | Secret client Discord embarqué dans l'APK. | `build-release-securite.md` | `datasource/network/DiscordDataSource.kt:39,47` | A01 | **déjà suivi** : AUDIT A4, #126 |

### A04 — Création de war, war en cours, édition, Tab, Debug, conteneur des pôles

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O28 | Équipe absente du cache ou roster hôte introuvable : la colonne de pénalité de notre équipe disparaît, sans message. `war.teamHost` suffit comme id. Déduit du code, non reproduit. | `ui-roster-player` (toujours un repli) | `screen/currentWar/CurrentWarActionsViewModel.kt:97` | A04 | #488 |
| O31 | Latent 24p : message d'écart de scores en français en dur, affiché aussi en anglais. Déduit du code, non reproduit. | `ui-strings`, `viewmodel` | `screen/currentWar/CurrentWarViewModel.kt:154`, `:157` | A04 | #503 |
| O32 | Latent 24p : `state.value.copy(…)` est lu avant l'appel suspendu `withPlayersList` ; un score adverse tapé pendant ce temps est écrasé. Déduit du code, non reproduit. | `viewmodel-actions` | `screen/currentWar/CurrentWarViewModel.kt:111` | A04 | #503 |
| O33 | Latent 24p : choisir un circuit en édition remplace `[intermission, circuit]` par un seul circuit ; l'intermission est perdue. Déduit du code, non reproduit. | `stats-calculs` | `screen/editTrack/EditTrackScreen.kt:91` | A04 | #503 |

### A11 — Racine du dépôt : build Gradle, règles RTDB, consignes

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O59 | Le nœud `debug` reste ouvert en écriture à tout compte, sans limite, alors que l'app ne l'utilise plus. À retirer quand `minimumVersion` coupera 4.1.x ; CT-23.2 et `rtdb.py` y écrivent et sont à déplacer. | `build-release-securite.md` | `database.rules.json:38-42` | A11 | #493 (connexe : AUDIT A2) |

## 🔵 Améliorations, par thème

Lecture statique : aucun n'a été reproduit.

### Duplication et littéraux métier (3)

- **M26** Résolution de l'équipe hôte réécrite deux fois au lieu des helpers `hostRoster` / `hostDisplayTeam` — `screen/currentWar/CurrentWarActionsViewModel.kt:76`, `screen/editTab/EditTabViewModel.kt:181` (A04 ; `code-style` ; suivi #488)
- **M36** Somme des pénalités par équipe recalculée par `groupBy`, alors que `WarDetails.penaltyOf(teamId)` se déclare seule source — `ui/cells/WarSummaryCells.kt:71-73` (A08 ; `code-style.md` (≥ 2 sites) ; suivi #525)
- **M37** `if (is24p) 24 else 12` présent à 3 sites sans ancre — `ui/cells/CurrentWarBanner.kt:45`, `ui/cells/PlayerShockCell.kt:55` ; `screen/editTrack/EditTrackViewModel.kt:56` (A08 ; `constantes-metier.md` ; suivi #503)

### Architecture, état et coût de calcul (1)

- **M46** Deux sources du mode 24p : argument `is24p` (barème) et `State.is24p` (étapes, d'après les adversaires) — `screen/addTrack/AddTrackViewModel.kt:42,116,255` (A03 ; `ui-compose.md` ; suivi #503)

### Textes et traductions (1)

- **M80** Libellés comptés en « (s) » au lieu de `<plurals>` : 6 textes Debug — `res/values-fr/strings.xml:243`, `:245`, `:506`, `:565-567` (A10 ; ui-strings ; suivi #525)

### Visibilité et mise en forme (1)

- [~] **M98** Mise en forme : il reste des lignes vides en série et des imports non triés dans certains fichiers — ex. `ui/MKButton.kt`, `repository/PDFRepository.kt`, `ui/MKChip.kt` (A09 ; `code-style` ; suivi #525)

### Build, règles RTDB et configuration (2)

- **M99** `$teamId` désigne un `rosterId` sous `wars` et `currentWars` : piège pour un futur cloisonnement par équipe — `database.rules.json:19,26` (A11 ; `ui-roster-player.md` ; suivi #493)
- [~] **M101** Drapeaux AGP commentés un à un, mais leur nécessité n'est pas vérifiée par un build drapeau par drapeau — `gradle.properties` (A11 ; `build-gradle.md` ; suivi #525)

## Cahier de tests

`docs/recette/CAHIER_TESTS.md`. Aucun cas n'a été exécuté.

### Cas à modifier (2)

- § 0.7 : les pôles 23 à 27 restent à réécrire au format exécutable (inventaire doc)
- Annexe C : des cas restent listés bloqués par `T-SESSION`, `T-IMPORT` ou « vider le DataStore », que § 0.6 donne faits ; ils sont à rejouer (inventaire doc)
