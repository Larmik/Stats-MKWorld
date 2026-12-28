# Review initiale — Stats MKWorld

Revue complète du projet, zone par zone, sur le commit `1ba1589` (28/12/2026) ; elle remplace celle du 27/12, consultable dans git. **La numérotation repart de zéro** : les R / O cités par les issues antérieures renvoient à l'ancienne version.
**Lecture statique** : aucun build, aucun essai sur appareil. « Déduit du code, non reproduit » reprend la réserve posée par la zone ; un constat « à confirmer » attend un rejeu.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/` ; exceptions : `res/` = `app/src/main/res/`, et `app/`, `docs/`, `.claude/`, `gradle*`, `database.rules.json`, `.gitignore`, `CLAUDE.md` depuis la racine. Description des zones : [areas/](areas/) ; vue d'ensemble : [overview.md](overview.md).
Identifiants : R = 🔴, O = 🟠, M = 🔵. Colonne Suivi : entrée d'[AUDIT.md](AUDIT.md) ou issue ouverte ; « — » = non suivi. T§ / F§ / A§ = [TECHNICAL.md](TECHNICAL.md) / [FUNCTIONAL.md](FUNCTIONAL.md) / AUDIT.md ; CT = cas du cahier de tests ; `review 3a` = contrôle de correction du skill `review`.

## Synthèse

| Zone | 🔴 | 🟠 | 🔵 |
|---|---|---|---|
| A01 — [Socle : démarrage, réseau, Room, data sources, extensions](areas/A01-socle.md) | 0 | 6 | 10 |
| A02 — [Modèles](areas/A02-modeles.md) | 0 | 3 | 10 |
| A03 — [Repositories et saisie d'une course](areas/A03-repositories-saisie-course.md) | 1 | 13 | 15 |
| A04 — [Création de war, war en cours, édition, Tab, Debug, conteneur des pôles](areas/A04-war-tab-debug.md) | 0 | 11 | 12 |
| A05 — [Profil joueur, pôle Profil, Annuaire, inscription](areas/A05-profil-annuaire-inscription.md) | 0 | 12 | 10 |
| A06 — [Stats, classements, fiches circuit et adversaire, profil d'équipe](areas/A06-stats-classements-equipe.md) | 1 | 6 | 10 |
| A07 — [Graphe racine, Accueil, Wars, détails, fiche tournoi, serializers](areas/A07-navigation-accueil-wars.md) | 1 | 9 | 14 |
| A08 — [Cellules métier et cartes de stats](areas/A08-cellules-cartes-stats.md) | 0 | 4 | 10 |
| A09 — [Composants transverses, use cases, workers, schémas proto](areas/A09-ui-usecases-workers.md) | 1 | 5 | 7 |
| A10 — [Ressources, manifeste et build du module](areas/A10-ressources-module-app.md) | 0 | 5 | 10 |
| A11 — [Racine du dépôt : build Gradle, règles RTDB, consignes](areas/A11-racine.md) | 2 | 1 | 5 |
| Total relevé par zone | 6 | 75 | 113 |
| **Total dédoublonné** | **6** | **59** | **103** |
| dont nouveaux (hors déjà suivis) | 5 | 58 | 103 |

**Déjà suivis, à ne pas ticketer de nouveau** : R6 (AUDIT A2, #267 ; #129 est fermée) et O14 (AUDIT A4, #126), tous deux cotés 🟠 dans l'audit ; M26 est décrit par #488. Relus et toujours ouverts, sans constat ici : B35 (#31), C2 (#125), C5 (#127), T3 (#110). Connexes : R5 et O59 (A2), O28 et M36 (#488).

**À traiter d'abord** : R1 (perte d'une war), R2 (scores faussés en production dès qu'on réattribue un adversaire qui a une pénalité), puis R5 **avant** tout déploiement des règles RTDB en production.

**Arbitrages attendus** : décimales de la position moyenne (O6) ; fenêtre « N dernières wars » de l'équipe ou du joueur (R4).

**24 joueurs** (création masquée, sans effet aujourd'hui) : O31, O32, O33. À vérifier avec un joueur, non compté : dix liaisons d'intermission n'existent que dans un sens (ex. `WS → rKTB`, `DKS → PS`), `model/local/Maps.kt:60-91`.

## 🔴 Bloquants

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| R1 | Une war validée hors ligne peut être perdue. La validation écrit Room, efface la war en cours du DataStore, puis confie l'envoi à la file RTDB. Cette file est en mémoire (aucun `setPersistenceEnabled` dans le projet) : si l'app est tuée avant le retour du réseau, RTDB ne reçoit rien. La synchro suivante vide alors Room et réécrit depuis RTDB : la war disparaît. RTDB garde au mieux la war en cours telle qu'elle était avant la coupure. Piste : avant la purge, renvoyer vers RTDB les wars locales absentes de la lecture, en les distinguant de celles supprimées côté serveur (CT-4.4). Déduit du code, non reproduit. | `data-repositories.md` | `usecase/FetchUseCase.kt:328-331` ; `screen/currentWar/CurrentWarViewModel.kt:181-186` | A09 | — |
| R2 | `reattributeOpponent` ne remplace l'id que dans `teamOpponent`. `penalties[].teamId` et `scores[].teamId` gardent l'ancien : une pénalité adverse n'est plus déduite (`WarDetails.kt:35`), le score net et parfois le résultat changent, en base de prod. En 24p, le score adverse n'est plus apparié. | `stats-calculs.md`, `ui-roster-player.md` | `repository/DiagnosticRepository.kt:235` | A03 | — |
| R3 | Joueur sans roster mkworld : `mapNotNull` n'émet jamais, donc `playerName` reste `null` et l'Accueil affiche un spinner plein écran sans fin. Ce compte est pourtant accepté à la connexion (`LoginUseCase.kt:78` ouvre la session). Wars reste sur son état initial, sans saisons. | `viewmodel-actions` (loader retiré sur tout chemin) | `screen/welcome/WelcomeViewModel.kt:98`, `screen/welcome/WelcomeScreen.kt:102`, `screen/warList/WarListViewModel.kt:89` | A07 | — |
| R4 | Vue Individuelles, « 5 / 10 dern. » : deux fenêtres sur le même écran. Le bilan porte sur les N dernières wars **de l'équipe** filtrées sur le joueur ; indicateurs, records et delta de winrate sur les N dernières wars **du joueur** (`recentForm5/10`). Joueur absent d'une partie des dernières wars : delta calculé sur d'autres wars que le bilan, voire « 0 % », 0-0-0 à côté d'indicateurs remplis (l'état vide ne teste que la fenêtre 0). Déduit du code, non reproduit. | stats-calculs § Justesse | `screen/stats/full/StatsFullViewModel.kt:240`, `screen/stats/full/StatsFullScreen.kt:105`, `:207`, `:256`, `:309` | A06 | — |
| R5 | Règles incompatibles avec l'overlay OBS tel que la rule le décrit : il lit `currentWars` et `tags` sans authentification, or toute lecture exige `auth != null`. Déployées en production, elles le coupent sans erreur dans l'app. À confirmer dans le dépôt WarOverlay et sur les règles de production (non consultés). Piste : lecture publique de ces deux nœuds, ou auth anonyme côté overlay. | `data-war-overlay.md` | `database.rules.json:3,25-37` | A11 | — (à joindre à AUDIT A2, #267) |
| R6 | N'importe quel compte anonyme lit toute la base (ids Discord compris) et peut modifier ou effacer les wars, rôles, saisons et alliés de toutes les équipes. Seule condition : `auth != null` ; aucun `.validate`. Les rôles Admin / Leader ne sont appliqués que par l'app. | `build-release-securite.md` (Règles RTDB) | `database.rules.json:3,7,14,21,27,32,36` | A11 | **déjà suivi** : AUDIT A2, #267 (#129 fermée) |

## 🟠 Importants

### Transverses

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O1 | Retour OAuth : `MainActivity` est en `launchMode` standard, sans `onNewIntent`, donc le lien de retour empile une 2ᵉ instance sur celle qui a ouvert le navigateur (même effet pour un lien ouvert en étant connecté). Deux conséquences. (a) Depuis l'Accueil, retour ferme la 2ᵉ et réaffiche l'écran de connexion de la 1ʳᵉ. (b) Le `SignupViewModel` de la 1ʳᵉ attend un token sans fin (`filterNot { vide }.firstOrNull()`) : il se réveille à `setAccessToken` et lance une seconde connexion et une seconde synchro. Pistes : `singleTask` + `onNewIntent`, et `first()` puis test. Déduit du code, non reproduit. À confirmer sur appareil. | review 3a, `viewmodel-actions` | `app/src/main/AndroidManifest.xml:16`, `activity/MainActivity.kt:67,100`, `screen/signup/SignupViewModel.kt:80` | A01, A05 | — |
| O2 | War en cours : saisie, pénalité et édition d'une course écrivent RTDB **avant** le DataStore, hors `NonCancellable` pour les deux dernières. App tuée ou écran quitté entre les deux : le DataStore, non vide, n'est pas réhydraté et reste périmé ; l'écriture suivante, qui en repart, efface la course, la pénalité ou la correction déjà envoyée. Déduit du code, non reproduit. | `viewmodel-actions` (local d'abord) | `screen/addTrack/AddTrackViewModel.kt:329-330`, `screen/currentWar/CurrentWarActionsViewModel.kt:146`, `screen/editTrack/EditTrackViewModel.kt:169` | A03, A04 | — |
| O3 | Lecture en échec traitée comme une liste vide : les trois diagnostics Debug font `getWars(…).orEmpty()` ; hors ligne, le toast annonce 0 adversaire inconnu ou 0 joueur manquant au lieu d'un échec. Déduit du code, non reproduit. | `data-repositories`, `data-firebase-users` (échec ≠ absence) | `repository/DiagnosticRepository.kt:122,254,313`, `screen/debug/DebugViewModel.kt:203,232` | A03, A04 | — |
| O4 | Rôle illisible (hors ligne) replié sur Membre par `currentRole()` : l'ajout d'allié (fiche joueur et onglet Équipe) et la nouvelle saison sortent sans message, et le sheet d'ajout reste ouvert. `onSwitchRole` gère déjà ce cas avec `currentRoleOrNull()` et un toast. Déduit du code, non reproduit. | `viewmodel-actions`, `data-firebase-users` | `screen/playerProfile/PlayerProfileViewModel.kt:186`, `screen/teamProfile/TeamProfileViewModel.kt:222,252` | A05, A06 | — |
| O5 | La saison sélectionnée vit dans le singleton `SeasonRepository` et survit à la déconnexion : un autre compte connecté sans relancer l'app hérite du filtre (« saison n » ou « Tout l'historique »). Déduit du code, non reproduit. | `data-proto-datastore` (Déconnexion) | `repository/SeasonRepository.kt:52`, `screen/playerProfile/PlayerProfileViewModel.kt:278` | A03, A05 | — |
| O6 | Position moyenne affichée avec deux précisions : 2 décimales dans Stats, 1 sur l'Accueil, les podiums, les classements entiers et les fiches. Le même circuit affiche « 6,58 » puis « 6,6 », contre FUNCTIONAL l. 435, CT-6.4 et CT-25.24. Le calcul est juste ; `StatsFullScreen` recopie `toPodiumEntry`, d'où l'écart. La rule impose 1 décimale, la doc 2 : **arbitrage à rendre avant correction**. | `stats-calculs`, `code-style` | `extension/TrackStatsExtension.kt:15`, `extension/PilotRankingExtension.kt:19`, `screen/welcome/WelcomeScreen.kt:413`, `screen/stats/map/MapDetailViewModel.kt:141`, `screen/stats/full/PlayerMapsRankingScreen.kt:58` ; à 2 décimales : `screen/stats/full/StatsFullScreen.kt:421,574-578` | A01, A02, A06 | — |
| O7 | Recherche gardée par `rememberSaveable` à l'écran, mais filtre en mémoire dans le VM : après la mort du process, le champ est rempli et la liste est entière (saisie et édition d'une course, création de war). Déduit du code, non reproduit. | `ui-compose` | `screen/addTrack/AddTrackScreen.kt:68`, `screen/addWar/AddWarScreen.kt:82`, `screen/addWar/AddWarViewModel.kt:121`, `screen/editTrack/EditTrackScreen.kt:63` | A03, A04 | — |
| O8 | `withPlayersList` : si aucun joueur de la war n'est en Room (table vide après une synchro interrompue), lecture RTDB de `users`, jusqu'à 10 s hors ligne, avant d'afficher le détail ; répétée pour chaque war dans « Voir par période ». Elle n'apporte rien sur une war terminée : les lignes viennent des positions. Déduit du code, non reproduit. | `viewmodel` (lecture non répétée par war) | `usecase/WarPlayersUseCase.kt:64-71`, `screen/warList/period/PeriodViewModel.kt:120-121` | A07, A09 | — |
| O9 | Nom de joueur affiché brut, sans `displayName` : « A / B / C » en entier à l'étape Positions de la saisie et dans le sous-titre « Wars de … ». | — (TECHNICAL §6, nom de joueur) | `screen/addTrack/AddTrackScreen.kt:280`, `screen/warList/WarListViewModel.kt:128`, `screen/warList/WarListScreen.kt:85` | A03, A07 | — |
| O10 | `index.map { it.toInt() }` lève une exception sur un index non numérique, que `toWar()` ne rejette pas : une course malformée fait échouer tout le calcul des stats, ou l'écriture de la war locale. Les autres lectures utilisent `toIntOrNull`. Côté stats, la valeur n'est lue nulle part : la supprimer suffit. Latent. | review 3a, `kotlin-style` | `extension/ListExtension.kt:58`, `serializers/WarProtoMapper.kt:45` | A01, A07 | — |
| O11 | Verrou portrait sans effet sur tablette et pliable ouvert (≥ 600 dp) : Android 16+ ignore `requestedOrientation` pour une app ciblant l'API 36 ou plus, sans dérogation en API 37. L'app y tourne, sans mise en page ni recette prévues. Comportement de plateforme, non vérifié sur appareil. | review 3a | `activity/MainActivity.kt:68`, `app/build.gradle.kts:27` | A01, A10 | — |
| O12 | Explications ⓘ fausses, en FR et en EN. Points perdus en pénalités, amplitude et score min / max annoncés « sur tout l'historique », alors que les tuiles suivent la période choisie. « Ton pire et ton meilleur score », ou la régularité, en vue Équipe, où la valeur est celle de l'équipe (un écart pour min / max). Déduit du code, non reproduit. | — | `res/values-fr/strings.xml:443-447`, `res/values/strings.xml:443-447`, `screen/stats/full/StatsFullScreen.kt:442,538-546`, `model/local/Stats.kt:183-187` | A06, A10 | — |
| O13 | Accessibilité des commandes maison : cibles sous 48 dp et `role` ou `selected` absents. Appbar (32 dp), `MKChip`, `MKHeaderChip`, `MKCheckbox`, `MKStepper` (28 à 33 dp), curseur des Classements (24 dp), badge de tournoi (24 / 30 dp), liens « Voir tout », « Classement entier → », « Résultats → », « Voir le classement en entier » ; sans rôle : champs Du / Au, `MKTrackCell` (sélection non exposée), `WarCell`, `CurrentWarBanner`, `TeamCell`, `PodiumCell`, `ProfileSettingRow`, puce « Aucune » (24p), tuile de pénalité, lignes Debug. Seul `MKSegmentedSelector` respecte la rule. Compose élargit en partie la zone de toucher. Accessibilité hors recette v1 (pôle 27), mais CT-20.5 contrôle déjà les cases. | `ui-components` (Accessibilité) | `ui/BaseScreen.kt:38-44`, `ui/MKChip.kt:40`, `ui/MKHeaderChip.kt:33`, `ui/MKCheckbox.kt:32`, `ui/MKStepper.kt:43`, `screen/stats/ranking/StatsRankingScreen.kt:250`, `screen/stats/full/StatsFullScreen.kt:682,722`, `screen/welcome/WelcomeScreen.kt:192`, `screen/warList/period/PeriodScreen.kt:263`, `ui/cells/MKTrackCell.kt:90`, `ui/cells/WarSummaryCells.kt:77`, `ui/cells/WarCell.kt:57,105`, `ui/cells/CurrentWarBanner.kt:56`, `ui/cells/TeamCell.kt:44`, `ui/cells/ProfileCells.kt:226`, `ui/stats/MKPodiumSectionCard.kt:47`, `ui/stats/MKPodiumCell.kt:94`, `screen/addTrack/AddTrackScreen.kt:245`, `screen/currentWar/CurrentWarActionsScreen.kt:179`, `screen/debug/DebugScreen.kt:269` | A06, A07, A08, A09, A03, A04 | — |

### Déjà suivi

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O14 | Secret client Discord embarqué dans l'APK. | `build-release-securite.md` | `datasource/network/DiscordDataSource.kt:39,47` | A01 | **déjà suivi** : AUDIT A4, #126 |

### A01 — Socle : démarrage, réseau, Room, data sources, extensions

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O15 | L'auth anonyme est attendue avant toute décision : jusqu'à 10 s de splash de plus sur un réseau muet, dialogue de version compris, alors que le commentaire dit qu'elle ne conditionne rien. C'est aussi un effet de bord dans la chaîne `state`. | `viewmodel-actions.md` | `activity/MainViewModel.kt:41-46` | A01 | — |

### A02 — Modèles

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O16 | DTO MKCentral : des champs jamais lus par l'app sont déclarés non nullables. Si l'API en omet un ou le rend `null`, Moshi rejette toute la réponse (connexion, fiche, page de recherche). Risque latent, non observé. Champs : `MKCFriendCode` (`id`, `player_id`, `is_verified`, `is_primary`, `creation_date`, `is_active`), `MKCDiscordInfo.discriminator`, `MKCUserSettings` (`user_id`, `language`, `color_scheme`, `timezone`), `MKCTeam` (`language`, `approval_status`), `MKCPlayerRoster.roster_tag`, `MKCTeamRoster.creation_date`. | `data-network` (DTO) | `model/network/mkcentral/MKCFriendCode.kt:9-17`, `model/network/mkcentral/MKCDiscordInfo.kt:11`, `model/network/mkcentral/MKCUserSettings.kt:10-15`, `model/network/mkcentral/MKCTeam.kt:14,17`, `model/network/mkcentral/MKCPlayerRoster.kt:16`, `model/network/mkcentral/MKCTeamRoster.kt:11` | A02 | — |
| O17 | Stade Wario 2 (`rWS2`) prend le fond de Mont Tchou Tchou (`ws_tab_bg`) : le tab d'une war dont c'est le meilleur circuit montre un autre circuit. Le fond de Stade Wario (`rws_tab_bg`) existe et toutes les autres variantes « 2 » reprennent celui de leur circuit d'origine ; le commentaire « pas d'asset dédié » masque l'erreur. Images comparées. | `ui-components` (asset le plus proche) | `model/local/Maps.kt:51-52` (attendu : `:15`) | A02 | — |

### A03 — Repositories et saisie d'une course

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O18 | `writeWar(war)` et `writeCurrentWar` écrivent sous le roster **courant** du compte, alors que la suppression vise `war.teamHost`. Si le roster change en cours de war (transfert puis synchro), la war part sous un autre roster. Sans roster, rien n'est écrit, sans erreur, puis la war en cours est supprimée : elle disparaît à la synchro suivante. Rare, mais perte possible ; utiliser `war.teamHost`. | `data-repositories.md` | `repository/FirebaseRepository.kt:280,307` | A03 | — |
| O19 | Aucun contrôle de la taille de line-up : la course est « complète » dès que tous les joueurs trouvés ont une place. Avec 5 engagés en Room, la course est enregistrée à 5 positions et le score adverse est gonflé d'autant ; avec 0, l'étape Positions est inerte, sans message. | `constantes-metier.md` (`LINEUP_SIZE`) | `screen/addTrack/AddTrackViewModel.kt:87,112,252` | A03 | — |
| O20 | `hostTeamId(hostRosterId)` renvoie l'équipe en cache sans vérifier qu'elle contient le roster. Après un changement d'équipe en cours de war, les joueurs sont libérés dans la mauvaise équipe (nœud `{currentWar:""}` créé) et restent engagés dans l'ancienne. | `data-firebase-users.md` | `repository/DataStoreRepository.kt:227-230` | A03 | — |
| O21 | Le DataStore de préférences n'a pas de `corruptionHandler`, contrairement aux trois protos : un fichier corrompu fait planter l'app à chaque démarrage. | `data-proto-datastore.md` | `repository/DataStoreRepository.kt:34` | A03 | — |
| O22 | `upsertUser` lance ses écritures sans les attendre et ne renvoie rien : un refus RTDB à la connexion passe inaperçu (membre absent de `users/`). | `data-repositories.md` (écriture) | `repository/FirebaseRepository.kt:161,169` | A03 | — |
| O23 | `createTestWar` ignore le résultat de `updatePlayerCurrentWar` et écrit Room avant RTDB ; il libère aussi les joueurs du roster hors line-up, même engagés ailleurs. Debug seulement. | `data-repositories.md` | `repository/DiagnosticRepository.kt:419-423` | A03 | — |
| O24 | `manageTransferts` charge la fiche MKCentral de chaque membre, même déjà présent dans `users/` où elle ne sert pas : une fiche en échec (throttle) annonce un échec global et empêche la mise à jour du roster. | `data-network.md` | `repository/DiagnosticRepository.kt:467-476` | A03 | — |
| O25 | Un membre parti devient allié en Room par `rosterId` seul : son ancien rôle (Admin) y reste jusqu'à la synchro, alors qu'un allié est toujours à 0. | `data-firebase-users.md` | `repository/DiagnosticRepository.kt:462` | A03 | — |

### A04 — Création de war, war en cours, édition, Tab, Debug, conteneur des pôles

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O26 | « Confirmer » sans garde anti double appui, et `updateWar` vide `_state` avant d'écrire. Un second appui traité avant la recomposition passe la garde (`edited` reste vrai, liste vide = « toutes distinctes ») et peut réécrire la course **sans positions ni éclairs**. Fenêtre très courte, perte de données. `AddTrackViewModel` a déjà ce verrou (`isValidating`). | `viewmodel-actions` | `screen/editTrack/EditTrackViewModel.kt:140`, `:165` | A04 | — |
| O27 | Le retour reste actif pendant la création : trois appuis quittent l'écran et annulent la coroutine. Si des joueurs sont déjà écrits, ils restent engagés sans war ; plus tard, la war peut exister en local et pas en RTDB. Le `finally` ne remet que le loader. Validation, annulation et remplacement sont, eux, sous `NonCancellable`. Déduit du code, non reproduit. | `viewmodel-actions` | `screen/addWar/AddWarScreen.kt:93`, `screen/addWar/AddWarViewModel.kt:369`, `:453` | A04 | — |
| O28 | Équipe absente du cache ou roster hôte introuvable : la colonne de pénalité de notre équipe disparaît, sans message. `war.teamHost` suffit comme id. Déduit du code, non reproduit. | `ui-roster-player` (toujours un repli) | `screen/currentWar/CurrentWarActionsViewModel.kt:97` | A04 | connexe : #488 |
| O29 | « Voir tout » (Équipe) navigue vers `Home/WarList` sans `popUpTo` / `launchSingleTop` / `restoreState` : l'état du pôle Wars n'est pas repris et un double appui peut empiler deux fois le pôle. Déduit du code, non reproduit. | `ui-bottom-nav` | `screen/home/HomeScreen.kt:149` | A04 | — |
| O30 | Tab classique sans garde : un double appui génère deux images et ouvre deux partages. Déduit du code, non reproduit. | `viewmodel-actions` | `screen/editTab/EditTabViewModel.kt:127` | A04 | — |
| O31 | Latent 24p : message d'écart de scores en français en dur, affiché aussi en anglais. Déduit du code, non reproduit. | `ui-strings`, `viewmodel` | `screen/currentWar/CurrentWarViewModel.kt:154`, `:157` | A04 | — |
| O32 | Latent 24p : `state.value.copy(…)` est lu avant l'appel suspendu `withPlayersList` ; un score adverse tapé pendant ce temps est écrasé. Déduit du code, non reproduit. | `viewmodel-actions` | `screen/currentWar/CurrentWarViewModel.kt:111` | A04 | — |
| O33 | Latent 24p : choisir un circuit en édition remplace `[intermission, circuit]` par un seul circuit ; l'intermission est perdue. Déduit du code, non reproduit. | `stats-calculs` | `screen/editTrack/EditTrackScreen.kt:91` | A04 | — |

### A05 — Profil joueur, pôle Profil, Annuaire, inscription

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O34 | « Rafraîchir » ne met pas à jour rôle, multi-roster ni droits à l'écran : l'état ne dépend que de `mkcPlayer`, que DataStore ne réémet pas à valeur égale. S'il change, il est écrit avant l'équipe : l'état est recalculé sur l'ancienne équipe. Corrigé seulement au retour après 5 s. Déduit du code, non reproduit. | `viewmodel-actions` | `screen/playerProfile/PlayerProfileViewModel.kt:98`, `:241` | A05 | — |
| O35 | **Corrigé par #460, fusionné après cette revue.** Onglet Joueur hors ligne : loader jusqu'à la fin de deux lectures RTDB successives (`getRole` puis `currentRole`, bornées à 10 s chacune), alors que le joueur est en DataStore et le rôle en Room. Émettre le local d'abord, comme `TeamProfileViewModel.emitMyTeam`. Déduit du code, non reproduit. | `viewmodel-actions` (source réseau amorcée ou lue à part) | `screen/playerProfile/PlayerProfileViewModel.kt:109`, `:113` | A05 | — |
| O36 | Déconnexion : Room est vidée, puis la révocation réseau est attendue avant `clearAll`. App tuée pendant l'attente = session encore ouverte avec un Accueil vide. Lire le token, tout effacer, puis révoquer. Déduit du code, non reproduit. | `data-proto-datastore` (Déconnexion) | `screen/playerProfile/PlayerProfileViewModel.kt:280-285` | A05 | — |
| O37 | Bascule de rôle muette si le membre est absent de Room (arrivé depuis la dernière synchro) : le bouton est affiché d'après MKCentral, l'action dépend de Room. Déduit du code, non reproduit. | `viewmodel-actions` | `screen/playerProfile/PlayerProfileViewModel.kt:206` | A05 | — |
| O38 | Notifications : sous Android ≤ 12, si elles sont coupées dans le système, l'interrupteur ne fait rien (événement ignoré sous l'API 33). Sous Android 13+, préférence éteinte puis permission accordée depuis l'interrupteur : il reste éteint, second appui nécessaire. Déduit du code, non reproduit. | — (correction) | `screen/playerProfile/PlayerProfileScreen.kt:116`, `screen/playerProfile/PlayerProfileViewModel.kt:294`, `:331` | A05 | — |
| O39 | Popup de permission : `startActivity` non gardé, et popup jamais refermée après « Ouvrir les paramètres » (encore affichée au retour). Déduit du code, non reproduit. | `kotlin-android` (Système) | `screen/playerProfile/PlayerProfileScreen.kt:151-158` | A05 | — |
| O40 | Curseur du tutoriel incrémenté à chaque appui, sans garde : un double appui sur « Suivant » saute le réglage des liens, sans retour possible (pager figé). Tenu par `remember` : une recréation de l'activité (thème, langue) ramène à la première page. Déduit du code, non reproduit. | `ui-compose` (type de State) | `screen/signup/SignupScreen.kt:47`, `:104`, `:112` | A05 | — |
| O41 | Le VM appelle directement la couche `api` (`DiscordApi.authorizeUrl`) au lieu de `DiscordRepository`. Déduit du code, non reproduit. | `architecture` | `screen/signup/SignupViewModel.kt:107` | A05 | — |
| O42 | Rôle affiché pour tout roster de l'équipe, mkworld ou non, alors que l'ajout d'allié et la bascule filtrent sur mkworld : un joueur du seul roster d'un autre jeu a la pastille « Membre » **et** le bouton d'ajout en allié. Déduit du code, non reproduit. | `constantes-metier` (`mkWorldRosters`) | `screen/playerProfile/PlayerProfileViewModel.kt:154` | A05 | — |

### A06 — Stats, classements, fiches circuit et adversaire, profil d'équipe

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O43 | Équipe lue une seule fois (DataStore, Room, RTDB) alors que `AddAllySheet` collecte en permanence dans `ProfileScreen` : après une synchro, ou un retour en moins de 5 s suivant une bascule de rôle ou un ajout d'allié, membres, rôles et alliés restent périmés. Déduit du code, non reproduit. | `viewmodel` (non couvert, cf. propositions) | `screen/teamProfile/TeamProfileViewModel.kt:127`, `:160`, `screen/teamProfile/TeamProfileScreen.kt:99` | A06 | — |
| O44 | Tri et période choisis dans Stats non transmis au classement entier (tri remis à 0, fenêtre 0 forcée). Un commentaire dit la période volontaire ; le tri ne l'est pas. Déduit du code, non reproduit. | viewmodel-filtres § Autres filtres | `screen/stats/full/PlayerMapsRankingScreen.kt:42`, `screen/stats/full/PlayerOpponentsRankingScreen.kt:43` | A06 | — |

### A07 — Graphe racine, Accueil, Wars, détails, fiche tournoi, serializers

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O45 | `uriHandler.openUri(url)` non gardé : sans application capable d'ouvrir le lien, `openUri` lève une exception et l'app plante. Seul appel de ce type du projet. | `kotlin-android` (Système) | `screen/tournament/TournamentScreen.kt:106` | A07 | — |
| O46 | Navigation vers l'avant non gardée : deux appuis rapides empilent deux fois le même écran (transition de 700 ms, ancien écran encore affiché), il faut deux retours. Seul le retour est protégé. Déduit du code, non reproduit. | `ui-compose` (Navigation, garde du seul retour) | `screen/RootScreen.kt:134,140,320,342,410,451` | A07 | — |
| O47 | État initial confondu avec une liste vide : « Aucune war sur cette saison » (Wars) et « Aucune war sur cette période » (Période) s'affichent jusqu'à la première émission. L'Accueil (`loading`) et la fiche tournoi (`isLoaded`) font la différence. | — (non couvert) | `screen/warList/WarListScreen.kt:144`, `screen/warList/period/PeriodScreen.kt:101` | A07 | — |
| O48 | Période › Joueurs : un joueur absent de Room est ignoré sans repli, alors que le détail de war et de course le gardent en « Joueur inconnu ». | `ui-roster-player` (Médaillon joueur) | `screen/warList/period/PeriodViewModel.kt:124` | A07 | — |
| O49 | Retour sur Wars après plus de 5 s : les amorces `false` masquent le « + » jusqu'à la relecture du listener et du rôle. L'Accueil amorce avec la valeur déjà affichée. | `viewmodel-actions` | `screen/warList/WarListViewModel.kt:114,183` | A07 | — |
| O50 | Tournoi sans date de fin (`dateEnd` nullable) : la fiche affiche « Du 01/01/2026 au » sans rien après. | — | `screen/tournament/TournamentScreen.kt:71` | A07 | — |

### A08 — Cellules métier et cartes de stats

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O51 | Clé de `podiumRows` = index de ligne + nom de la première entrée. L'onglet Joueurs appelle `podiumRows` deux fois dans le même `LazyColumn` (Membres, Alliés) : si les deux premiers ont le même nom affiché, la clé est en double et Compose lève une exception (crash). `displayName` coupe après « / », ce qui augmente le risque. Clé à construire sur un id ou un préfixe de section. | `ui-compose.md` (clé = identifiant stable) | `ui/stats/PodiumGrid.kt:19` ; appel `screen/stats/ranking/StatsRankingScreen.kt:146` | A08 | — |
| O52 | Même clé `war.id` pour `CurrentWarCellViewModel` et `WarCellViewModel` dans le même `ViewModelStore` (Accueil). Après validation, l'amorce `onStart` de `WelcomeViewModel` peut faire coexister la bannière et la cellule de la même war : `ViewModelStore.put` détruit alors le VM précédent, dont la cellule peut rester sans équipe. Latent et transitoire, déduit du code et non reproduit. Préfixer la clé. | `viewmodel.md` (key déterministe) | `ui/cells/CurrentWarBanner.kt:67` ; `screen/welcome/WelcomeScreen.kt:212`, `screen/welcome/WelcomeViewModel.kt:111` | A08 | — |
| O53 | Les équipes sont lues une seule fois par émission (`opponentTeams`), sans observer Room. Une cellule résolue pendant la purge / réécriture des équipes, ou avant leur arrivée, garde « Équipe inconnue » tant que l'écran reste ouvert : la war réémise est égale, donc rien ne relance le calcul. Se corrige après 5 s hors écran. | `viewmodel-actions.md` | `ui/cells/WarCellViewModel.kt:48-53`, `ui/cells/CurrentWarCellViewModel.kt:39-44` ; `usecase/FetchUseCase.kt:305-307` | A08 | — |

### A09 — Composants transverses, use cases, workers, schémas proto

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O54 | Même purge, app ouverte : une war validée entre la lecture RTDB des rosters et `clearWars()` disparaît de l'historique jusqu'à la synchro suivante (elle est bien dans RTDB). `fetchAllies` évite ce cas en lisant Room avant RTDB, pas `fetchWars`. Déduit du code, non reproduit. | `data-repositories.md` | `usecase/FetchUseCase.kt:328-331` | A09 | — |
| O55 | Garde anti-purge incomplète : si MKCentral répond avec une liste d'équipes vide, `complete` vaut `true`. La table est vidée et seule « 6v6 Squad » reste : annuaire vide, adversaires en « Équipe inconnue ». La doc promet l'inverse. Déduit du code, non reproduit. | `data-repositories.md` | `usecase/FetchUseCase.kt:298-307` | A09 | — |
| O56 | Gras Markdown sans effet visible (déduit du code, à confirmer sur appareil) : la police est déclarée en `W900`, donc Compose ne synthétise pas de gras, et `SpanStyle(Bold)` retombe sur la même police. Utiliser `Fonts.NunitoBD` pour ces passages. | — | `ui/MKMarkdownText.kt:83`, `:151` ; `ui/Resources.kt:51-55` | A09 | — |

### A10 — Ressources, manifeste et build du module

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O57 | `allowBackup="false"` seul ne bloque pas le transfert d'appareil à appareil depuis Android 12 : le token Discord et l'identité peuvent être copiés sur un autre téléphone. Ajouter `dataExtractionRules` avec une section `device-transfer` qui exclut tout. Déduit du code, non reproduit. | build-release-securite | `app/src/main/AndroidManifest.xml:8` | A10 | — |
| O58 | Splash Android 9 à 11 : `windowSplashScreenAnimatedIcon` n'est pas défini, la bibliothèque affiche alors l'icône Android générique (`sym_def_app_icon`) au lieu du logo. Déduit des ressources de core-splashscreen 1.2.0, non vu sur appareil. | — | `res/values/themes.xml:3-6` | A10 | — |

### A11 — Racine du dépôt : build Gradle, règles RTDB, consignes

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O59 | Le nœud `debug` reste ouvert en écriture à tout compte, sans limite, alors que l'app ne l'utilise plus. À retirer quand `minimumVersion` coupera 4.1.x ; CT-23.2 et `rtdb.py` y écrivent et sont à déplacer. | `build-release-securite.md` | `database.rules.json:38-42` | A11 | connexe : AUDIT A2 |

## 🔵 Améliorations, par thème

Lecture statique : aucun n'a été reproduit.

### Code mort et paramètres sans usage (18)

- **M1** Code mort : paramètres `userId` / `teamId` de `withTrackStats` (seul appelant sans argument) et `WarEntity.hasTeam`, qui ne sert qu'à eux — `extension/ListExtension.kt:143-145`, `database/entities/WarEntity.kt:36` (A01 ; `scope.md`)
- **M2** Champs jamais lus : `TrackStats.trackIndex`, `TrackStats.playerScore` (de plus en division entière) et `MapDetails.position` (toujours `null`) — `extension/ListExtension.kt:58,60,175,180`, `model/local/Stats.kt:297,299,317` (A01, A02 ; `scope`, `code-style`)
- **M3** Code mort : constructeur `TeamEntity(MKCTeamRoster)`, jamais appelé — `database/entities/TeamEntity.kt:33` (A01 ; `scope.md`)
- **M4** Paramètre `factory` de `createRetrofit` jamais fourni, et `timeout` nullable toujours fourni — `api/RetrofitUtils.kt:23-24` (A01 ; `code-style.md`)
- **M5** `TokenResponse` mappe quatre champs jamais lus (`token_type`, `expires_in`, `refresh_token`, `scope`), nullables donc sans risque — `model/network/discord/TokenResponse.kt:9-12` (A02 ; `data-network`)
- **M6** Champs d'état `teamHost`, `teamOpponent`, `rosterName` alimentés, jamais lus par l'écran — `screen/addTrack/AddTrackViewModel.kt:64,65,71` (A03 ; `scope.md` (code mort))
- **M7** Champ `State.roster` jamais lu par l'écran ; import `layout.size` inutilisé ; `var` au lieu de `val` dans `BottomNavItem` — `screen/currentWar/CurrentWarViewModel.kt:62`, `screen/addWar/AddWarScreen.kt:19`, `screen/home/HomeScreen.kt:46` (A04 ; `code-style`)
- **M8** `State.teamId` jamais lu — `screen/playerProfile/PlayerProfileViewModel.kt:76`, `:170` (A05 ; `code-style` (code mort))
- **M9** `RegistryPreview` s'appuie sur `hiltViewModel()` : aperçu non rendu — `screen/registry/RegistryScreen.kt:113` (A05 ; `code-style` (code mort))
- **M10** `OpponentStats.userId`, `MapStats.userId` / `teamId` jamais renseignés : `initialUserId` toujours `null`. S'ils l'étaient, les listes pilotes / baggeurs ne porteraient que sur les wars du joueur — `screen/stats/StatsType.kt:39`, `:52`, `screen/stats/opponent/OpponentDetailViewModel.kt:143` (A06 ; code-style § Pas de code mort)
- **M11** Branche « mon équipe » de `TeamProfileScreen` inatteignable : la seule navigation passe un id d'équipe — `screen/teamProfile/TeamProfileScreen.kt:99`, `screen/RootScreen.kt:166` (A06 ; code-style § Pas de code mort)
- **M12** Garde `isCurrentPlayer` de `playerLogo` sans effet : l'en-tête n'est rendu qu'avec les onglets — `screen/stats/full/StatsFullViewModel.kt:217`, `screen/stats/full/StatsFullScreen.kt:246` (A06 ; code-style § Pas de code mort)
- **M13** Paramètres morts : `CurrentWarCell.onClick` et `modifier` jamais fournis (la bannière porte le clic) ; `contentColor` de `podiumRows` / `PodiumRow` / `PodiumCell` toujours blanc, valeur par défaut — `ui/cells/CurrentWarCell.kt:38` ; `ui/stats/PodiumGrid.kt:15`, `ui/stats/MKPodiumCell.kt:63,85` (A08 ; `code-style.md`, `scope.md`)
- **M14** Jetons sans usage : `Fonts.NunitoBdIt` (la police sert au gabarit PDF, pas cet accès) et `TextStyles.bold24Black` — `ui/Resources.kt:69`, `:129` (A09 ; `scope.md`)
- **M15** Paramètres de `MKTextField` jamais passés : `label`, `leadingIcon`, `trailingIcon`, `keyboardActions` — `ui/MKTextField.kt:41-47` (A09 ; `code-style.md`)
- **M16** Icônes `mipmap-*dpi/appicon.webp` et `appicon_round.webp` jamais affichées : `minSdk` 28 prend toujours l'icône adaptative. Environ 90 Ko ; `appicon.webp` est de plus identique à `appicon_foreground.webp` — `res/mipmap-mdpi/` à `res/mipmap-xxxhdpi/` (A10 ; ui-components)
- **M17** Deux identifiants de vue jamais lus : `tab_winner_team_layout`, `tab_loser_team_layout` — `res/layout/tab_pdf.xml:56`, `:651` (A10 ; scope (code mort))
- **M18** `isDebuggable = false` et `enableUnitTestCoverage = false` répètent les valeurs par défaut de la release — `app/build.gradle.kts:53-54` (A10)

### Duplication et littéraux métier (20)

- **M19** Identifiants Basic Discord construits deux fois à l'identique — `datasource/network/DiscordDataSource.kt:39,47` (A01 ; `code-style.md`)
- **M20** Même indicateur calculé deux fois dans `Stats` : position moyenne, % de manches gagnées, score moyen et records de série existent aussi dans `allTimeForm` — `model/local/Stats.kt:23,27,33,59,62` et `:140-160,179-180` (A02 ; `code-style` (2 sites))
- **M21** Score adverse et écart d'une course écrits deux fois, dans `WarTrack.diffScore` et `WarTrackDetails.opponentScore` — `model/firebase/WarTrack.kt:20-33`, `model/local/WarDetails.kt:128-136` (A02 ; `code-style` (2 sites))
- **M22** `MapStats` : quatre tables Top / Bot de même forme, complément adverse calculé deux fois ; histogramme `1..12` / `1..24` écrit aussi dans `Stats` — `model/local/Stats.kt:342-381`, `:240-241`, `:400-401` (A02 ; `code-style` (2 sites))
- **M23** `tabBackground` redécode l'index du circuit au lieu d'utiliser `WarTrackDetails.maps` et `displayedMap()` — `model/local/WarDetails.kt:53-54` (A02 ; `stats-calculs` (intermission))
- **M24** Même remise à zéro du score et de la line-up recopiée dans 4 fonctions — `screen/addTrack/AddTrackViewModel.kt:144,187,203,222` (A03 ; `code-style.md` (2 sites))
- **M25** Pont `Task` → coroutine réécrit 5 fois dans trois repositories — `repository/FirebaseRepository.kt:118,130,139`, `repository/RemoteConfigRepository.kt:37`, `repository/TranslationRepository.kt:111` (A03 ; `code-style.md` (2 sites))
- **M26** Résolution de l'équipe hôte réécrite deux fois au lieu des helpers `hostRoster` / `hostDisplayTeam` — `screen/currentWar/CurrentWarActionsViewModel.kt:76`, `screen/editTab/EditTabViewModel.kt:181` (A04 ; `code-style` ; suivi #488)
- **M27** `rosterId == ALLY_ROSTER_ID` au lieu de `isAlly` — `screen/currentWar/CurrentWarViewModel.kt:190` (A04 ; `constantes-metier`)
- **M28** Montants de pénalité 10 / 15 / 20 écrits à deux endroits — `screen/currentWar/CurrentWarActionsViewModel.kt:98`, `screen/debug/DebugScreen.kt:294` (A04 ; `constantes-metier`)
- **M29** Test des places distinctes recalculé au lieu de `positionsAllDistinct` — `screen/editTrack/EditTrackViewModel.kt:122` (A04 ; `code-style`)
- **M30** `lastUpdate` calculé à deux endroits avec le même format en double ; `getPlayers()` lu deux fois dans le même calcul — `screen/playerProfile/PlayerProfileViewModel.kt:111`, `:124`, `:142`, `:232` (A05 ; `code-style` (2 sites))
- **M31** `writePlayer(it.copy(role = …))` réécrit toute la ligne alors que `updateUser(id, role)` existe — `screen/playerProfile/PlayerProfileViewModel.kt:213` (A05 ; `code-style`)
- **M32** Entrée de podium d'un adversaire construite à 3 endroits ; `SeeAllLink` double le lien de `PodiumSectionCard` — `screen/stats/full/StatsFullScreen.kt:632`, `:682`, `screen/stats/full/PlayerOpponentsRankingScreen.kt:92`, `screen/stats/ranking/StatsRankingScreen.kt:193` (A06 ; code-style § Extraire)
- **M33** `recentOutcomes` déduit de `scoreMargin().sign` au lieu de `outcome()`, seule définition V/N/D (même résultat en 12p) — `screen/stats/opponent/OpponentDetailViewModel.kt:151` (A06 ; stats-calculs § Périmètre)
- **M34** Création de `WarCellViewModel` recopiée à l'identique dans trois écrans ; à porter par défaut dans `WarCell` — `screen/welcome/WelcomeScreen.kt:211`, `screen/warList/WarListScreen.kt:166`, `screen/warList/period/PeriodScreen.kt:139` (A07 ; `code-style` (2 sites))
- **M35** Routes `"Home/WarDetails"`, `"Home/CurrentWar"`, `"Player/Profile/Debug"`… en littéraux répétés, alors que `Routes` existe ; couple `pushPayload` + `navigate` recopié quatre fois — `screen/RootScreen.kt:135,177,321,343` (A07 ; `code-style`, `constantes-metier`)
- **M36** Somme des pénalités par équipe recalculée par `groupBy`, alors que `WarDetails.penaltyOf(teamId)` se déclare seule source — `ui/cells/WarSummaryCells.kt:71-73` (A08 ; `code-style.md` (≥ 2 sites) ; suivi connexe : #488)
- **M37** `if (is24p) 24 else 12` présent à 3 sites sans ancre — `ui/cells/CurrentWarBanner.kt:45`, `ui/cells/PlayerShockCell.kt:55` ; `screen/editTrack/EditTrackViewModel.kt:56` (A08 ; `constantes-metier.md`)
- **M38** Couleurs en dur hors `Colors` : `0x4081C995`, `0x38000000` — `ui/cells/CurrentWarBanner.kt:51` ; `ui/stats/MKStatCard.kt:153` (A08 ; `ui-components.md`)

### Architecture, état et coût de calcul (18)

- **M39** `filterNotNull()` sur un `StateFlow` non nullable — `activity/MainActivity.kt:70` (A01 ; `code-style.md`)
- **M40** `@FromJson` / `@ToJson` sans effet sur un `JsonAdapter` fourni par une `Factory` — `database/converters/WarTrackConverter.kt:35,50` (A01 ; `code-style.md`)
- **M41** `Shock` et `WarScore` sont seulement `Serializable` dans des modèles `@Parcelize` : ils passent par la sérialisation Java. À l'inverse, `Serializable` double `Parcelable` sur les autres modèles sans usage trouvé — `model/firebase/Shock.kt:5`, `model/firebase/WarScore.kt:5`, `model/firebase/War.kt:26`, `model/firebase/WarTrack.kt:16`, `model/firebase/Season.kt:19`, `model/local/WarDetails.kt:20,117` (A02)
- **M42** Champs Protobuf jamais écrits par les miroirs, non documentés : `is_recruiting`, `is_active`, `approval_status` du roster ; `is_banned`, `discord`, `join_date`, `is_bagger_clause`, `friend_codes` du joueur d'équipe — `app/src/main/proto/mkc_team.proto:30-32,45-47,50-51` ; miroirs `model/network/mkcentral/MKCTeamRoster.kt:32-47`, `model/network/mkcentral/MKCTeamPlayer.kt:23-32` (A02 ; `data-proto-datastore`)
- **M43** Garde `isCreator` sans effet : la war vient du DataStore, où `playerHostId` vaut toujours 0. Si elle refusait, `isValidating` resterait à `true`, sans message — `screen/addTrack/AddTrackViewModel.kt:328` (A03 ; `viewmodel-actions.md`)
- **M44** `zip` au lieu de `combine` : une réémission de la seule war attend une réémission de l'équipe avant de rafraîchir l'état. `details` est posé en amont, donc pas de perte — `screen/addTrack/AddTrackViewModel.kt:109` (A03 ; `viewmodel-actions.md`)
- **M45** Actions qui repartent de `state.value` et non de `_state.value` — `screen/addTrack/AddTrackViewModel.kt:146,165,176,189,205,224,289,296,303`, `screen/currentWar/CurrentWarActionsViewModel.kt:124`, `screen/currentWar/CurrentWarViewModel.kt:128`, `screen/editTrack/EditTrackViewModel.kt:96` (A03, A04 ; `viewmodel-actions`)
- **M46** Deux sources du mode 24p : argument `is24p` (barème) et `State.is24p` (étapes, d'après les adversaires) — `screen/addTrack/AddTrackViewModel.kt:42,116,255` (A03 ; `ui-compose.md`)
- **M47** `generatePdf` n'est pas `suspend` : inflation, décodage du fond et dessin sur le thread UI (appel depuis `viewModelScope`). Saccade possible à la génération — `repository/PDFRepository.kt:59`, `repository/render/TabRenderer.kt:144` (A03 ; `kotlin-android.md` (threading))
- **M48** `diagnoseUnknownOpponents` charge toutes les pages d'équipes MKCentral même sans adversaire à résoudre — `repository/DiagnosticRepository.kt:130` (A03 ; `data-network.md`)
- **M49** Rôle porté dans l'état par un id de libellé, puis comparé (`R.string.manager`, `labelRes`) dans le VM et reconverti en `Role` dans l'écran ; exposer `Role` + `isManager` — `screen/playerProfile/PlayerProfileViewModel.kt:157-168`, `:202` ; `screen/playerProfile/PlayerProfileScreen.kt:182` (A05 ; `ui-strings` (libellé jamais comparé))
- **M50** `suspend` sans suspension ; `launch` inutiles pour une simple affectation d'état — `screen/stats/full/StatsFullViewModel.kt:296`, `:326`, `:338`, `screen/teamProfile/TeamProfileViewModel.kt:239`, `:243` (A06)
- **M51** `currentWar` est dans les `Sources` de l'Accueil : chaque course saisie relance les deux calculs complets de stats, qui n'en dépendent pas — `screen/welcome/WelcomeViewModel.kt:92,116` (A07 ; `viewmodel`)
- **M52** Deux écouteurs `listenToCurrentWar` sur le même nœud dans le même VM ; un flux partagé suffirait — `screen/warList/WarListViewModel.kt:110,173` (A07)
- **M53** VM d'AddWar et d'AddTrack créés sans `key` ; `id.toString()` sur un `String?` fabrique `"null"` pour les profils — `screen/RootScreen.kt:357,375,393,428` (A07 ; `viewmodel`, `kotlin-style`)
- **M54** Fin d'inscription : `navigate(HOME)` laisse `Signup` dans la pile, la session Debug la vide. Sans effet visible (`BackHandler` de `HomeScreen`) — `screen/RootScreen.kt:118` (A07 ; `ui-compose`)
- **M55** Chaque cellule de war relit toute la table des équipes (`getTeams().firstOrNull()`). Coût à mesurer sur un long historique — `ui/cells/WarCellViewModel.kt:51` ; `repository/DatabaseRepository.kt:134` (A08 ; `viewmodel.md` (lecture non répétée par war))
- **M56** Lottie : `progress` passé en valeur recompose à chaque image ; la surcharge `progress = { … }` l'évite. `return` superflu — `ui/LottieAnimComposable.kt:24-26` (A09 ; `ui-compose.md`)

### Robustesse (10)

- **M57** `consumeClearTeamOnWarStart` lit puis écrit en deux temps ; `consumeOAuthState` le fait en une édition atomique — `repository/DataStoreRepository.kt:172-176` (A03)
- **M58** `temp_doc.pdf` non supprimé si la conversion lève ; `cacheDir/tabs` jamais purgé (avant Android 10) — `repository/PDFRepository.kt:102,123` (A03)
- **M59** Ids de position de la war de test en double d'une course à l'autre (`i * 10 + pos`, `pos` jusqu'à 12) — `repository/DiagnosticRepository.kt:397` (A03)
- **M60** `onValidateWar` sans garde anti double appui ; effet bénin, les écritures portent le même id — `screen/currentWar/CurrentWarViewModel.kt:173` (A04 ; `viewmodel-actions`)
- **M61** Écoute refusée alors que la war est affichée : `readError` n'est montré nulle part et l'écran reste figé — `screen/currentWar/CurrentWarViewModel.kt:87` (A04)
- **M62** L'aperçu HLorenzi reste affiché et partageable après modification des lignes — `screen/editTab/EditTabScreen.kt:179` (A04)
- **M63** Bornes 6 / 9 seulement à l'écran, `onManageRows` n'en a aucune — `screen/editTab/EditTabViewModel.kt:73` (A04)
- **M64** Session Debug : recherche du joueur sans loader ni garde — `screen/debug/DebugSessionViewModel.kt:35` (A04 ; `viewmodel-actions`)
- **M65** Une panne de réseau qui dure est enregistrée comme exception Crashlytics (« Synchro en échec », « Lecture des saisons en échec ») après la dernière tentative — `worker/MKCoroutineWorker.kt:30` (A09 ; `kotlin-android.md`)
- **M66** Flux de `local.properties` jamais fermé (`file.inputStream().use { … }`) — `app/build.gradle.kts:17` (A10)

### Interface (12)

- **M67** Dialogue de déconnexion sans `onDismiss` : retour système et appui à l'extérieur sans effet, contrairement aux deux autres popups — `screen/playerProfile/PlayerProfileScreen.kt:136` (A05 ; `ui-components`)
- **M68** Séparateur « · » orphelin devant le rôle quand le pays est vide — `screen/playerProfile/PlayerProfileScreen.kt:201-205` (A05)
- **M69** URL MKCentral déjà préfixée passée à un composant qui préfixe ; sans effet visible, `mkcentralUrl` est idempotent — `screen/playerProfile/PlayerProfileScreen.kt:181`, `screen/stats/full/StatsFullViewModel.kt:222`, `screen/stats/opponent/OpponentDetailScreen.kt:108`, `screen/teamProfile/TeamProfileViewModel.kt:216` (A05, A06 ; `ui-roster-player`)
- **M70** La recherche d'équipes ignore nom et tag des rosters, que la recherche d'AddWar couvre (`addWar/AddWarViewModel.kt:255-258`) — `screen/registry/RegistryViewModel.kt:65` (A05 ; `ui-roster-player`)
- **M71** Onglet Alliés vide sans message ; pas de garde anti double appui sur l'ajout d'allié (écriture idempotente) — `screen/teamProfile/TeamProfileScreen.kt:250`, `screen/teamProfile/TeamProfileViewModel.kt:220` (A06 ; viewmodel-actions)
- **M72** États vides écrits à la main (`MKText` centré) au lieu de `MKEmptyState` — `screen/welcome/WelcomeScreen.kt:182`, `screen/warList/period/PeriodScreen.kt:106` (A07 ; `ui-components`)
- **M73** `BackHandler { onBack() }` redondant : le `NavHost` dépile déjà. `WarList` et `Period` s'en passent — `screen/tournament/TournamentScreen.kt:46`, `screen/trackDetails/TrackDetailsScreen.kt:54`, `screen/warDetails/WarDetailsScreen.kt:41` (A07)
- **M74** Couleur de l'écart obtenue en relisant le texte `displayedDiff`, alors que `diffScore` est un entier disponible — `screen/trackDetails/TrackDetailsScreen.kt:149` (A07)
- **M75** Contenu du détail de course non défilant : le bouton « Éditer » peut sortir de l'écran en grande police — `screen/trackDetails/TrackDetailsScreen.kt:55` (A07)
- **M76** `Sparkline` : marges, trait et point en pixels bruts, donc plus fins sur un écran dense — `screen/welcome/WelcomeScreen.kt:370,394,396` (A07)
- **M77** `PodiumCell` : clic sans `clip`, l'effet d'appui déborde des coins arrondis — `ui/stats/MKPodiumCell.kt:93-94` (A08 ; `ui-compose.md` (`clip` → fond → `clickable`))
- **M78** Repli différent pour un circuit irrésolu : « - » dans la tuile, nom absent dans l'en-tête de course — `ui/cells/TrackHeaderCard.kt:47` ; `ui/cells/MKTrackCell.kt:109` (A08)

### Textes et traductions (6)

- **M79** « Stats MKWorld » en dur deux fois au lieu de `R.string.app_name` ; la description du canal prend le texte de la dernière notification — `extension/ContextExtension.kt:56,69,70` (A01 ; `ui-strings.md`)
- **M80** Libellés comptés en « (s) » au lieu de `<plurals>` : 6 textes Debug — `res/values-fr/strings.xml:238`, `:240`, `:498`, `:563-565` (A10 ; ui-strings)
- **M81** Messages de synchro en double : `debug_loading_fetch_*` répète `fetch_*`, à « ... » près au lieu de « … » — `res/values-fr/strings.xml:112-117`, `:534-541` (A10 ; code-style)
- **M82** Vocabulaire FR flottant pour une même chose : course / manche / map ; « Éclairs » (Debug) et « éclairs » (ⓘ) face à « Shocks » ailleurs — `res/values-fr/strings.xml:120`, `:255`, `:435-438`, `:520` (A10 ; ui-strings)
- **M83** Anglais maladroit ou incohérent : « Currently played », « Switch as member / admin », « Opponent teams scores » ; bouton « Edit race » mais écran « Edit track » — `res/values/strings.xml:44`, `:48`, `:121-122`, `:260`, `:419` (A10 ; ui-strings)
- **M84** Présentation FR : espaces parasites autour des sauts de ligne, puces « -Ton » sans espace, « Rechercher un joueur » sans « … » contrairement aux autres champs et à l'anglais — `res/values-fr/strings.xml:6`, `:64-72`, `:82` (A10 ; ui-strings)

### Commentaires faux, périmés ou historiques (8)

- **M85** Commentaires racontant l'historique (« la conversion formatait… », « comportement inchangé ») ou listant les appelants — `extension/ListExtension.kt:67-69,77-79`, `extension/IntegerExtension.kt:87-88` (A01 ; `code-style.md`)
- **M86** Commentaires qui citent du code disparu : `halfAveragePosition`, `penaltyPointsLost all-time`, « les champs all-time » — `model/local/Stats.kt:141,176-178,183-184` (A02 ; `code-style`)
- **M87** Numéro de ticket dans un commentaire (`#333`) — `repository/LorenziRepository.kt:117` (A03 ; `code-style.md`)
- **M88** KDoc « transporté via savedStateHandle » faux et `Serializable` inutile : le type est traduit en segments de route — `screen/stats/StatsType.kt`, `screen/RootScreen.kt:141` (A06 ; code-style § Commentaires)
- **M89** Commentaire faux : « Défaut = grand rendu (EditTrack) » ; EditTrack n'utilise plus `PositionCell`. Le défaut 50/70 est mort — `ui/cells/PositionCell.kt:28-29` (A08 ; `code-style.md`)
- **M90** KDoc dépassés : `MKListRow` « entre le pôle Profil et le wizard AddWar » (aussi Debug et actions de war) ; `winrateColor` « mutualisé » alors que privé — `ui/cells/MKListRow.kt:44` ; `ui/stats/MKStatCard.kt:277` (A08 ; `code-style.md`)
- **M91** Commentaire en double entre l'interface et le corps de `withPlayersList` ; « Message principal pour un joueur » est inexact (joueur d'un roster) — `usecase/WarPlayersUseCase.kt:52` ; `app/src/main/proto/mkc_team.proto:40` (A09 ; `code-style.md`)
- **M92** Commentaires en anglais dans un projet commenté en français — `res/values/strings.xml:137`, `:153`, `:196`, `:256`, `res/values/themes.xml:2`, `:10`, `:14`, `app/src/main/AndroidManifest.xml:49` (A10)

### Visibilité et mise en forme (6)

- **M93** `toPilotRanking` : extension publique à appel unique — `extension/ListExtension.kt:189` (A01 ; `code-style.md`)
- **M94** `val Context.dataStore` publique alors que seul ce fichier l'utilise ; `context` public dans trois repositories — `repository/DataStoreRepository.kt:34,102`, `repository/NotificationRepository.kt:33`, `repository/WorkerRepository.kt:54` (A03 ; `code-style.md`)
- **M95** `matches` teste `WarFilter.ALL` deux fois (retour anticipé puis branche du `when`) — `screen/warList/WarListScreen.kt:51,57` (A07 ; `code-style`)
- **M96** Composants publics à un seul écran consommateur : `TeamCell` (Annuaire), `WarPlayerRankingCard` (détail de war), `PositionCell` (AddTrack), `StatTiles` (fiche Circuit). `MkcBadge` et `WinTieLossBar` ne servent que dans leur fichier et pourraient être privés — `ui/cells/TeamCell.kt:32`, `ui/cells/WarSummaryCells.kt:273`, `ui/cells/PositionCell.kt:23`, `ui/cells/ProfileCells.kt:77` ; `ui/stats/MKStatCard.kt:150,216` (A08 ; `ui-components.md` (mutualiser au 2ᵉ écran))
- **M97** `private val` inutiles sur `context` et `workerParams` : simples paramètres transmis à la base (`context` ne sert que dans `UpdateDataWorker`) — `worker/InitStatsWorker.kt:26-27` ; `worker/UpdateDataWorker.kt:22` (A09 ; `code-style.md`)
- **M98** Mise en forme : imports inutilisés ou non triés, lignes vides en série, indentation irrégulière, `@DrawableRes` manquant, KDoc répétitive. L'import `flow.map` de `StatsFullViewModel` est « apparemment » inutilisé (non vérifié par compilation) — `model/network/mkcentral/MKCPlayer.kt:53-57`, `model/firebase/WarTrack.kt:34-37`, `model/local/WarDetails.kt:21-23`, `screen/signup/SignupViewModel.kt:12`, `screen/signup/TutorialItem.kt:9,18`, `screen/signup/TutorialPage.kt:47-71`, `screen/stats/full/StatsFullViewModel.kt:45`, `screen/stats/ranking/StatsRankingViewModel.kt:45`, `screen/stats/map/MapDetailViewModel.kt:109`, `screen/RootScreen.kt:396,562,615`, `screen/warList/period/PeriodScreen.kt:3`, `screen/warList/WarListScreen.kt:3`, `ui/MKDialog.kt:32-50`, `usecase/WarPlayersUseCase.kt:3-23`, `usecase/LoginUseCase.kt:16-18` (A02, A05, A06, A07, A09 ; `code-style`)

### Build, règles RTDB et configuration (5)

- **M99** `$teamId` désigne un `rosterId` sous `wars` et `currentWars` : piège pour un futur cloisonnement par équipe — `database.rules.json:19,26` (A11 ; `ui-roster-player.md`)
- **M100** Trois drapeaux d'opt-out paraissent sans objet : aucun `resValue`, `targetSdk` explicite, pas de `uses-sdk` dans le manifeste. À retirer avec un build de contrôle — `gradle.properties:26,27,29` (A11 ; `build-gradle.md`)
- **M101** Un commentaire de groupe couvre 6 drapeaux AGP sans dire pourquoi chacun est nécessaire — `gradle.properties:24-31` (A11 ; `build-gradle.md` (opt-out commenté avec sa raison))
- **M102** Aucun motif de journal d'outil (`*.log`, dont `firebase-debug.log` créé par le déploiement documenté) — `.gitignore:25-28` (A11 ; `build-gradle.md` (artefacts d'outils : logs))
- **M103** « Échoue sans `local.properties` » est inexact : fichier absent toléré, seul l'emplacement du SDK bloque s'il n'est pas dans `ANDROID_HOME` (T§18 le dit bien) — `CLAUDE.md:23` ; `app/build.gradle.kts:15-18` (A11)

## Documentation

Écarts doc ↔ code, dédoublonnés : le code fait foi. Rien n'a été corrigé dans les documents cités. Numéros de ligne indicatifs.
Trois relevés sans modification à faire : TECHNICAL §6 « Nom de joueur » et §20 (fonds de tab) sont justes, c'est le code qui s'en écarte (O9, O17) ; TECHNICAL §6 « diagnostic des joueurs manquants » est juste sur la source MKCentral.

### TECHNICAL.md (78)

- Sommaire (l. 9-28) — modifier — les ancres 1 à 16 et 18 à 20 n'ont pas de `#` (inventaire doc)
- §3 (l. 103) — modifier : `MKStepper` sert déjà à `AddTrackScreen`, ce n'est plus un « futur wizard de course » — `screen/addTrack/AddTrackScreen.kt` (A09)
- l. 101 « Ajouter un ally » et l. 247 « Ajouter en ally » — modifier : « Ajouter un allié » / « Ajouter en tant qu'allié » — `res/values-fr/strings.xml:56`, `:390` (A10)
- §4 (Context dans les ViewModels) — ajouter `EditTabViewModel` — `screen/editTab/EditTabViewModel.kt:37` (A04)
- §5 Démarrage (l. 170) — ajouter — l'activité est en `launchMode` standard, sans `onNewIntent` : un lien de retour crée une nouvelle instance — `app/src/main/AndroidManifest.xml:16` (A01)
- §5 (AddWar) — ajouter `addwar_error_read` à la liste des toasts et à l'ordre des contrôles (cité seulement en §11) — `screen/addWar/AddWarViewModel.kt:409` (A04)
- §5 (AddWar) — modifier : au retour à l'Adversaire, `teamList` est la liste filtrée par la recherche, pas `teams` — `screen/addWar/AddWarViewModel.kt:208` (A04)
- §5 (l. 213) — supprimer la ligne vide qui coupe le tableau des routes (A06)
- §5 (l. 235, l. 247) — modifier : le sheet d'ajout d'allié n'est atteignable que depuis le pôle Profil — `screen/RootScreen.kt:166`, `screen/teamProfile/TeamProfileScreen.kt:99` (A06)
- §5 « Voir par période » (l. 237) — modifier : le taux de participation est `warsJoined.percentOf(…)` (au moins une course courue), pas `warsJouées.percentOf(…)` ; F§6 est juste — `screen/warList/period/PeriodViewModel.kt:126,139` (A07)
- §5 « Segment `{season}` » (l. 227) — modifier : la plage de Période est semée sur la dernière saison commencée, pas « la saison en cours » — `screen/warList/period/PeriodViewModel.kt:165` (A07)
- §5 (l. 177) — modifier : la clé de `SignupViewModel` est `signupCode`, vidé à la déconnexion, pas toujours le `code` reçu — `screen/RootScreen.kt:83,112` (A07)
- §5 — ajouter : sans roster mkworld, l'Accueil et Wars n'émettent aucun état (à écrire selon la correction de R3) — `screen/welcome/WelcomeViewModel.kt:98`, `screen/warList/WarListViewModel.kt:89` (A07)
- §5, photos de profil (l. 245) — modifier : plus de `getUser` par membre (une lecture `getMembers`), membres sans avatar d'abord, 8 s au total, avatar en cache gardé en cas d'échec (et non `null`) — `usecase/FetchUseCase.kt:177`, `:185-194` (A09)
- §5 ou §18 — ajouter : le verrou portrait (absent de la doc) et sa limite, sans effet à partir de 600 dp sous Android 16+ avec `targetSdk` 37 — `app/build.gradle.kts:27`, `activity/MainActivity.kt:68` (A10)
- §6 (l. 299) — supprimer — `MKCTeamRoster → TeamEntity` : constructeur jamais appelé — `database/entities/TeamEntity.kt:33` (A01)
- §6 « trois couches » (l. 253) — modifier : « représenté trois fois » mais le tableau liste cinq couches (Firebase, DataStore, présentation, Room, réseau) (A02)
- §6 carte des modèles (l. 287) — modifier : `RankedWarScore` est placé sous `War` ; l'enfant de `War` est `WarScore` (`model/firebase/War.kt:16`), `RankedWarScore` appartient à `Stats` (`model/local/Stats.kt:290`) (A02)
- §6 diagnostic des joueurs manquants (l. 326) — modifier : fichier `MissingPlayerDiagnostic.kt` → `model/local/MissingPlayer.kt:9` (A02)
- §6 Réattribution — ajouter la limite actuelle : `penalties` et `scores` gardent l'ancien id (R2) — `repository/DiagnosticRepository.kt:235` (A03)
- §6 (migration des wars officielles) — ajouter : second toast `debug_toast_wars_not_migrated` si des écritures échouent — `screen/debug/DebugViewModel.kt:273` (A04)
- §6 (l. 333) — modifier : « médaillon `PlayerCell` » ; la cellule affiche un drapeau et le pseudo, pas de médaillon — `ui/cells/PlayerCell.kt:51` (A08)
- §8 (l. 413, 414, 448) — modifier — le littéral 72 est dans `extension/DoubleExtension.kt`, comme 864, pas dans `extension/IntegerExtension.kt` — `extension/DoubleExtension.kt:39,48` (A01, A02)
- §8 (l. 406) — modifier — « tout est dans `extension/IntegerExtension.kt` » : `warScoreToDiff` et `trackScoreToDiff` sont dans `extension/DoubleExtension.kt` — `extension/DoubleExtension.kt:38,47` (A01, A02)
- §8 `TRACKS_PER_WAR` — ajouter : sert aussi à la fin de war et aux courses restantes (`screen/currentWar/CurrentWarViewModel.kt:119`, `ui/cells/CurrentWarCellViewModel.kt:48`) (A02)
- §9.0 signature de `War` (l. 527) — ajouter : `tournamentId: String?` (`model/firebase/War.kt:25`) (A02)
- §9.0 `Shock` (l. 532) — modifier : éclairs « obtenus », pas « pris » (A02)
- §9.2 (l. 553) — modifier : `WarTrackDetails(it, war.is24p)` (`model/local/WarDetails.kt:26`) (A02)
- §9.2 (l. 564, l. 565, l. 571) — modifier : `WarScoreCard` n'utilise ni `displayedScore`, ni `displayedDiff`, ni `scores` ; elle lit `scoreHostWithPenalties`, `scoreOpponentWithPenalties` et `scoreMargin()`, et n'affiche aucun score en 24p — `ui/cells/WarSummaryCells.kt:69,87,128` (A08)
- §9.2 (l. 580) — ajouter : la file d'écriture hors ligne est en mémoire seulement ; elle est perdue si l'app est tuée (voir R1) — `repository/FirebaseRepository.kt:113`, `:280` (A09)
- §9.3 ligne `warsWon` (l. 595) — modifier : cellules décalées d'une colonne (définition 24p dans la colonne 12p) (A02)
- §9.5, §9.7 (l. 653, 677) et FUNCTIONAL §12 (l. 435) — modifier — position moyenne : 2 décimales dans Stats, 1 ailleurs ; aligner après l'arbitrage de O6 — `screen/stats/full/StatsFullScreen.kt:578` (A01, A02, A06)
- §9.5 (l. 648) — supprimer — `trackIndex` n'est pas une clé de navigation : aucun lecteur, la route part de `TrackStats.map` — `screen/stats/ranking/StatsRankingScreen.kt:165` (A01)
- §9.5 (l. 652) — supprimer — `playerScore` n'est affiché nulle part (aucun lecteur) — `extension/ListExtension.kt:60,180` (A01)
- §9.5 (l. 643) — supprimer `trackRankList` / `playerTrackRankList` : inexistants dans le code — `screen/stats/ranking/StatsRankingViewModel.kt:229` (A06)
- §9.6 (l. 659) — modifier : un item par id d'opposant rencontré, pas par équipe locale — `screen/stats/ranking/StatsRankingViewModel.kt:253` (A06)
- §9.8 `MapDetails(war, warTrack, position?)` — supprimer `position` si le champ mort est retiré (`model/local/Stats.kt:317`) (A02)
- §9.8 (l. 713) — modifier : `MapStats.teamScore` n'alimente pas `MKTrackCell`, qui lit `WarTrackDetails` — `ui/cells/MKTrackCell.kt:144` (A08)
- §9.8 (l. 725) — modifier : `List<Pair<Int, Int>>.displayableTopBottomRows()` n'existe pas ; c'est la fonction privée `displayableRows(rows)` — `ui/stats/MKTopBottomStatsCard.kt:47` (A08)
- §9.9, tableau `PlayerScore` (l. 776-779) — modifier — `WarPlayersCell` n'existe plus : `WarPlayerRankingCard`, sans numéros de ligne — `ui/cells/WarSummaryCells.kt:273` (A02, A08)
- §9 « Nav — `onOpponent` » (l. 741) — modifier : « Voir l'adversaire » s'affiche dès que la war a un id d'opposant, même non résolu (« Équipe inconnue », cf. CT-15.11), pas « en présence d'un opposant résoluble » — `screen/warDetails/WarDetailsScreen.kt:45,81` (A07)
- §9.9 (l. 737) — modifier : `ui/cells/WarPlayerRankingCard` est une fonction de `ui/cells/WarSummaryCells.kt`, pas un fichier — `ui/cells/WarSummaryCells.kt:273` (A08)
- §9.9 (l. 743) — ajouter : `MKTrackCell` sert aussi à `EditTrackScreen` — `screen/editTrack/EditTrackScreen.kt:156` (A08)
- §9.9 (l. 745) — modifier : le défaut 70/50 de `PositionCell` n'a plus d'appelant ; AddTrack est le seul utilisateur et fournit 48/34 — `screen/addTrack/AddTrackScreen.kt:295` (A08)
- « Bouton info sur chaque indicateur » (l. 756) — modifier : « 22 explications » ; il y a 16 clés `info_*` — `res/values/strings.xml:434-449` (A10)
- §9.11 (l. 822, 827) — modifier — `AsyncImage` → `MKAsyncImage` — `ui/MKAsyncImage.kt:29`, `ui/stats/MKPodiumCell.kt:104` (A06, A08)
- §9.11 (l. 806, l. 810) — modifier : `topOpponentsByWinrate`… remplacés par `OpponentPodiums` ; les sections joueur ne lisent pas toutes la même fenêtre (R4) — `screen/stats/full/StatsFullViewModel.kt:240`, `screen/stats/full/StatsFullScreen.kt:105` (A06)
- §9.11 (l. 813) — modifier : `windowForm(stats, index)` est une fonction privée de l'écran ; l'amplitude d'équipe est affichée en écart — `screen/stats/full/StatsFullScreen.kt:105`, `:539` (A06)
- §9.12 (l. 835) — modifier — `StatHeaderCard` attend un chemin **relatif** et le préfixe elle-même, pas un logo déjà préfixé — `ui/stats/MKStatCard.kt:99,123` (A06, A08)
- §9.12 (l. 839) — modifier — tables Top / Bot affichées de 5 à 2, pas « 2→6 » — `ui/stats/MKTopBottomStatsCard.kt:48` (A06, A08)
- §9.12 (l. 843) — modifier : route `Home/WarList/{userId}/{kind}` — `screen/RootScreen.kt` (A06)
- cartes partagées (l. 835) — modifier : `winrateColor` est privée, pas une primitive publique — `ui/stats/MKStatCard.kt:280` (A08)
- §10 DAO (l. 883) — modifier — pas de `@Delete` : `DELETE FROM PlayerEntity WHERE id=(:id)` — `database/dao/PlayerDao.kt:38` (A01)
- §10 DAO (l. 886) — ajouter — `SeasonDao` (tri par numéro, `bulkInsert`, `clear`) et `TournamentDao` (`getTournaments`, `getTournament(id)`, `upsert`) — `database/dao/SeasonDao.kt:14`, `database/dao/TournamentDao.kt:13` (A01)
- §10 Preferences DataStore — ajouter la clé `clearTeamOnWarStart` (Boolean, `setClearTeamOnWarStart` / `consumeClearTeamOnWarStart`) — `repository/DataStoreRepository.kt:93,168` (A03)
- §11 RemoteConfigRepository (l. 973) — modifier — « le routage n'attend jamais plus de ~3 s hors-ligne » est faux sans session Firebase : l'auth anonyme, attendue avant, est bornée à 10 s — `activity/MainViewModel.kt:45-46`, `repository/FirebaseRepository.kt:116` (A01)
- §11 AllyRepository — modifier : `mkcTeam` émet `null` sans équipe et `addAlly` renvoie alors `false` ; la doc dit que ce cas n'existe pas — `repository/AllyRepository.kt:35-39`, `repository/DataStoreRepository.kt:223` (A03)
- §11 FirebaseRepository — supprimer les mentions `update*CurrentWar` : seule `updatePlayerCurrentWar` existe, et elle attend son écriture — `repository/FirebaseRepository.kt:55,248` (A03)
- §11 FirebaseRepository — modifier : l'échec d'auth anonyme n'est tracé que par `LoginUseCase` ; `MainViewModel` ignore le résultat — `usecase/LoginUseCase.kt:72`, `activity/MainViewModel.kt:46` (A03)
- §11 DataStoreRepository — modifier « façade des deux DataStore » : préférences + trois protos — `repository/DataStoreRepository.kt:25-34` (A03)
- §11 tableau des chemins — supprimer la ligne vide avant `getSeasons` (l. 949), qui coupe le tableau (A03)
- §13 (l. 1089) — modifier (ou corriger le code) : « page 1 en échec (ou réponse vide) → rien n'est écrit » ; une liste vide valide vide la table — `usecase/FetchUseCase.kt:303` (A09)
- §13 (l. 1076) — modifier : « `null` ⇒ étape ignorée » ; joueur ou équipe illisible arrête la synchro, une liste illisible la met en échec — `usecase/FetchUseCase.kt:111`, `:124`, `:138` (A09)
- §13 (l. 1080) — modifier : « chaque lecture réseau est terminée avant l'écriture Room » est faux pour les alliés, purgés puis écrits un par un pendant la lecture des fiches — `usecase/FetchUseCase.kt:254`, `:270` (A09)
- §14 (l. 1111) — modifier : sans joueur, l'id est `null`, pas `0` — `worker/UpdateDataWorker.kt:30` (A09)
- §15 (`EditTabScreen`) — modifier : les lignes ne sont pas transmises par `take(rows)` ; ce sont les `rows` premières, lignes entièrement vides retirées — `screen/editTab/EditTabScreen.kt:59` (A04)
- §15 (`EditTabViewModel`) — ajouter : une ligne avec nom sans score (ou l'inverse) bloque les deux générations, toast `tab_row_incomplete` — `screen/editTab/EditTabViewModel.kt:153` (A04)
- §15 — modifier : l'adversaire est résolu par `opponentTeams(war)`, pas par `getTeam(rosterId)` — `screen/editTab/EditTabViewModel.kt:135` (A04)
- §15 — modifier : saisie en `rememberSaveable` avec `listSaver` (survit à la mort du process), pas en simples `mutableStateListOf` — `screen/editTab/EditTabScreen.kt:45` (A04)
- §16 (l. 1157) — modifier — l'extension s'appelle `Context.sendNotification`, pas `sendDebugNotification` — `extension/ContextExtension.kt:51` (A01, A03, A04, A05)
- « Gestion des States Compose » — modifier — section non numérotée, absente du sommaire, avec des lignes « Migré » (historique) (inventaire doc)
- « Gestion des States Compose » (l. 1168) — supprimer : `screen/profile/ProfileScreen.kt` n'a plus de `playerSearch` (il est dans `AddAllySheet`, `screen/teamProfile/TeamProfileScreen.kt:100`) (A05)
- §18 — ajouter : R8 garde les règles keep et la réduction des ressources au comportement d'AGP 8 — `gradle.properties:33-34` (A11)
- §19 (token « exclu de la sauvegarde Android ») — modifier : le transfert d'appareil à appareil n'est pas couvert — `app/src/main/AndroidManifest.xml:8` (A10)
- §19 (règles RTDB) — ajouter : l'app actuelle n'écrit plus dans `debug/{date}` ; la règle ne sert qu'aux versions publiées (4.1.1) et à CT-23.2 — `database.rules.json:38-42`, tag `4.1.1` `repository/FirebaseRepository.kt:241` (A11)
- §19 — ajouter : effet des règles sur les lecteurs externes ; WarOverlay est décrit sans authentification et serait refusé — `database.rules.json:3`, `.claude/rules/data-war-overlay.md:16` (A11)
- §19 — modifier : `wars/{teamId}` et `currentWars/{teamId}` sont en fait indexés par `rosterId` — `database.rules.json:19,26`, `repository/FirebaseRepository.kt:280,307` (A11)
- §19 — modifier : le deny couvre aussi `.env`, `secrets.properties`, clés, comptes de service et `docs/recette/sessions/` — `.claude/settings.json`, bloc `deny` (A11)

### FUNCTIONAL.md (16)

- §3 (l. 105) — modifier : le bouton s'appelle « Connexion », pas « Se connecter avec Discord » — `screen/signup/TutorialItem.kt:38` (A05)
- §3 (l. 109) — modifier : le bouton d'erreur s'appelle « Recommencer », pas « Réessayer » — `screen/signup/TutorialItem.kt:55`, `res/values-fr/strings.xml:83` (A05)
- l. 280, TECHNICAL l. 121 « curseur "occurrences minimum" » — modifier : le libellé affiché est « Minimum : N » — `res/values-fr/strings.xml:148` (A10)
- §4 et §10 (l. 317) — modifier (ou renommer le libellé) — l'écran « Annuaire » est titré « Registre » dans l'app — `res/values-fr/strings.xml:60`, `screen/registry/RegistryScreen.kt:45` (A05, A10)
- §6 « message d'état vide » — modifier : « Aucun résultat » n'apparaît que si le filtre V/N/D vide la liste ; vidée par Amicaux / Officiels, elle affiche « Aucune war sur cette saison » — `screen/warList/WarListScreen.kt:145`, `screen/warList/WarListViewModel.kt:139`. Alternative : corriger le code, le message étant trompeur si la saison a des wars de l'autre type (A07)
- §6 « carte de score » — modifier : l'écart est blanc en cas de nul, pas « rouge sinon » (`Int.diffColor`, décrit par T§9) (A07)
- §7 (l. 246) — modifier : dans le pôle Stats, la répartition des positions n'existe qu'en vue Individuelles — `screen/stats/full/StatsFullScreen.kt` (A06)
- §7 (l. 258) — modifier : le message « Aucune war » dépend de la sélection entière, pas de la période — `screen/stats/full/StatsFullScreen.kt:207` (A06)
- §9 (l. 299) et §15 (l. 579) — modifier : la ligne s'appelle « Se déconnecter » ; ajouter la confirmation avant effacement — `screen/playerProfile/PlayerProfileScreen.kt:135`, `:303` (A05)
- §9 (l. 310) — modifier (ou corriger le code) : depuis la fiche d'un joueur, un rôle illisible (hors ligne) ne donne aucun message — `screen/playerProfile/PlayerProfileViewModel.kt:186` (A05)
- §9 (l. 310) — supprimer l'ajout d'allié « depuis la fiche de l'équipe » : aucun bouton — `screen/teamProfile/TeamProfileScreen.kt:236` (A06)
- §9, « Rafraîchir les données » (l. 296) — modifier : ajouter les saisons à la liste des données récupérées — `usecase/FetchUseCase.kt:146` (A09)
- §11 Saisir une course — modifier « places déjà prises verrouillées » : elles disparaissent de la grille — `screen/addTrack/AddTrackScreen.kt:299` (A03)
- §11 (Récapitulatif) — modifier : pendant la création, l'assistant est remplacé par un loader ; il n'y a plus de bouton désactivé visible — `screen/addWar/AddWarScreen.kt:119` (A04)
- l. 480, TECHNICAL l. 683 tuile « Score/map » — modifier : « Score moy./map » — `res/values-fr/strings.xml:159` (A10)
- §15 (l. 562, l. 563) — modifier : libellés réels « Ajouter en tant qu'allié » et « Basculer en tant qu'admin / que membre » — `screen/playerProfile/PlayerProfileScreen.kt:236`, `screen/playerProfile/PlayerProfileViewModel.kt:166` (A05)

### AUDIT.md (4)

- A4 — modifier — lignes `datasource/network/DiscordDataSource.kt:36,52` → `39,47` (A01)
- B35 — modifier — lignes `extension/ListExtension.kt:166-189` → `160-183` (A01)
- A2 — modifier : ajouter WarOverlay aux vérifications avant publication des règles — `database.rules.json:3` (A11)
- A§5 ou A§7 — ajouter : dette des drapeaux d'opt-out AGP 9 (`builtInKotlin`, `newDsl`…), « tant que la migration n'est pas faite », suivie nulle part — `gradle.properties:24-37` (A11)

### CLAUDE.md (1)

- `CLAUDE.md` § Build « échoue sans `local.properties` » — modifier : le fichier absent est toléré si `ANDROID_HOME` fournit le SDK (TECHNICAL § 18 est juste) — `app/build.gradle.kts:15-18` (A10)

## Cahier de tests

`docs/recette/CAHIER_TESTS.md`. Aucun cas n'a été exécuté.

**Non vérifiés** : § 1 Fumée (16 cas de renvoi), lu par aucune zone ; annexes A à D, vues au mieux par quelques lignes ; `ATTENDUS.md`, donc valeurs chiffrées non recalculées. **Lecture partielle** : pôle 13 (titres, étapes et attendus), pôle 27 (titres et quelques cas, N/A v1), § 0 (quelques lignes). Les pôles 2 à 12 et 14 à 26 ont été lus en entier par au moins une zone, avec des lignes tronquées à 420 caractères pour 8, 9 et 10.

### Couverture manquante (55)

Pôle 2

- Session ouverte sans utilisateur Firebase, réseau muet : durée du splash (10 s + 3 s) — `activity/MainViewModel.kt:45`. CT-2.9 ne vérifie que la sortie en 20 s sur une installation neuve (A01)
- Splash sur Android 9 à 11 : icône affichée — `res/values/themes.xml:3-6` (A10)

Pôle 3

- Après une connexion Discord réelle, retour depuis l'Accueil : l'app doit se fermer sans réafficher l'écran de connexion — `activity/MainActivity.kt:100`, `app/src/main/AndroidManifest.xml:16`. CT-3.21 ne couvre que la déconnexion (A01)
- Double appui sur « Suivant » : la page « Autoriser l'ouverture des liens » ne doit pas être sautée — `screen/signup/SignupScreen.kt:112` (A05)
- Première connexion : une seule synchro et une seule recherche MKCentral (CT-3.1 ne compte que les échanges de code) — `screen/signup/SignupViewModel.kt:80` (A05)
- Saison passée sélectionnée, déconnexion, connexion avec un autre compte sans tuer l'app : la saison repart sur celle en cours (O5) — `repository/SeasonRepository.kt:52`, `screen/playerProfile/PlayerProfileViewModel.kt:278` (A03, A05)

Pôle 4

- Liste d'équipes MKCentral vide en réponse valide : l'annuaire doit être conservé. CT-4.31 ne couvre qu'une page en échec — `usecase/FetchUseCase.kt:303-307` (A09)
- Membre ayant quitté l'équipe MKCentral : absent des membres après la synchro — `usecase/FetchUseCase.kt:214-216` (A09)
- Worker avec un joueur sans roster mkworld : ni notification ni nouvelle tentative — `worker/UpdateDataWorker.kt:35-38` (A09)
- Cellule de war ouverte pendant une synchronisation des équipes : le nom de l'adversaire apparaît sans quitter l'écran — `ui/cells/WarCellViewModel.kt:48` (A08)

Pôle 5

- Android ≤ 12, notifications coupées dans les réglages système : appui sur l'interrupteur — `screen/playerProfile/PlayerProfileScreen.kt:116` (A05)
- Retour des réglages Android : la popup de permission est-elle fermée ? (CT-5.4 s'arrête à `KEYCODE_BACK`) — `screen/playerProfile/PlayerProfileScreen.kt:151` (A05)

Pôle 6

- Retour à l'Accueil juste après la validation d'une war : la cellule du dernier résultat porte bien le nom et le logo adverses. CT-6.20 ne contrôle que l'état final — `ui/cells/CurrentWarBanner.kt:67` (A08)

Pôle 7

- Fiche tournoi › « Voir sur MKCentral » sans navigateur (le cas n'existe que pour l'inscription, § 3) — `screen/tournament/TournamentScreen.kt:106` (A07)
- Joueur au pseudo concaténé (« A / B ») : sous-titre « Wars de … » — `screen/warList/WarListScreen.kt:86` (A07)
- Ouverture de Wars et de Période : pas de message d'état vide pendant le chargement — `screen/warList/WarListScreen.kt:144`, `screen/warList/period/PeriodScreen.kt:101` (A07)
- Fiche tournoi ouverte depuis la war en cours (CT-7.17 part du détail de war) — `screen/RootScreen.kt:416` (A07)
- Période : filtre Officiels hérité du pôle Wars à l'ouverture (CT-19.8 et 19.10 ne vérifient que les bornes et les fiches) — `screen/RootScreen.kt:339` (A07)
- Période : joueur absent de la base locale dans l'onglet Joueurs (CT-7.35 ne couvre que la course) — `screen/warList/period/PeriodViewModel.kt:124` (A07)
- Fiche tournoi : gras, italique, listes et liens visibles à l'écran — `ui/MKMarkdownText.kt:151` (A09)

Pôle 8

- Retour système répété **pendant** la création d'une war (loader affiché) : war créée entièrement ou pas du tout, joueurs libérés — `screen/addWar/AddWarScreen.kt:104`, `screen/addWar/AddWarViewModel.kt:369`. CT-8.16, 8.19 et 8.29 ne le couvrent pas (A04)

Pôle 10

- Pénalité sur notre équipe sans équipe en base : CT-9.11 ne teste que remplacement, annulation, validation — `screen/currentWar/CurrentWarActionsViewModel.kt:97` (A04)

Pôle 11

- Étape Positions, « Précédent » (et clic sur le stepper) : efface toute la saisie. L'ancien cas « n° 23.5 » a été retiré comme contradictoire avec CT-11.4, or les deux comportements coexistent — `screen/addTrack/AddTrackScreen.kt:141`, `screen/addTrack/AddTrackViewModel.kt:173-181` (A03)
- Résumé › retour aux Positions : éclairs et score remis à zéro — `screen/addTrack/AddTrackViewModel.kt:222-234` (A03)
- Joueur à plusieurs pseudos (« A / B ») : seul le premier s'affiche à l'étape Positions — `screen/addTrack/AddTrackScreen.kt:280` (A03)
- Moins de 6 joueurs engagés en base locale à l'ouverture de la saisie — `screen/addTrack/AddTrackViewModel.kt:87,112` (A03)
- Process tué avec une recherche saisie (saisie ou édition d'une course, création de war), app rouverte depuis les récents : champ et liste cohérents (O7) ; CT-11.11 fait un `force-stop`, sans restauration — `screen/addTrack/AddTrackScreen.kt:68`, `screen/addWar/AddWarScreen.kt:82`, `screen/editTrack/EditTrackScreen.kt:63` (A03, A04)
- Double appui sur « Confirmer » en **édition** : la course garde ses 6 positions et ses éclairs — `screen/editTrack/EditTrackViewModel.kt:140`. CT-11.7 vise la saisie (A04)

Pôle 12

- War validée hors ligne, app tuée avant le retour du réseau, puis synchro : la war doit rester dans l'historique et partir vers RTDB. CT-12.5 garde l'app ouverte — `usecase/FetchUseCase.kt:328-331` (A09)

Pôle 13

- Tab dont le meilleur circuit est une variante « 2 » : fond du circuit d'origine (échoue aujourd'hui pour Stade Wario 2, `model/local/Maps.kt:52`) (A02)
- Double appui sur « Générer le tab (classique) » : un seul partage — `screen/editTab/EditTabScreen.kt:173` (A04)

Pôle 14

- Vue Individuelles, 5 / 10 dern., joueur absent d'une partie des dernières wars d'équipe : bilan, indicateurs et delta sur les mêmes wars — `screen/stats/full/StatsFullViewModel.kt:240` (A06)

Pôle 15

- Position moyenne d'un même circuit, identique dans le podium et le classement entier — `screen/stats/full/StatsFullScreen.kt:578` (A06)
- Tri et période de Stats à l'ouverture du classement entier — `screen/stats/full/PlayerMapsRankingScreen.kt:42` (A06)
- Fiche circuit en mode Joueur : éclairs et bilan du joueur, score et position d'équipe inchangés — `screen/stats/map/MapDetailViewModel.kt` (A06)
- Classements › Joueurs avec un membre et un allié de même nom affiché, chacun en tête de sa section : pas de crash. CT-22.2 couvre l'homonymie dans Profil et Stats, pas dans cette grille — `ui/stats/PodiumGrid.kt:19` (A08)

Pôle 17

- Rôle hors 0 / 1 / 2 en RTDB : affiché « Membre » (`model/firebase/Role.kt:13`) (A02)
- Rôle changé en RTDB, puis « Rafraîchir les données » **sans quitter l'écran** : la pastille doit changer — `screen/playerProfile/PlayerProfileViewModel.kt:98` (A05)
- Profil › Joueur hors ligne : délai d'affichage (CT-17.32 attend 15 s sans le juger) — `screen/playerProfile/PlayerProfileViewModel.kt:109`, `:113` (A05)
- Bascule de rôle d'un membre arrivé dans l'équipe depuis la dernière synchro (absent de Room) — `screen/playerProfile/PlayerProfileViewModel.kt:206` (A05)
- Onglet Équipe après « Rafraîchir les données », ou retour en moins de 5 s après une bascule de rôle ou un ajout d'allié depuis une fiche joueur — `screen/teamProfile/TeamProfileViewModel.kt:127` (A06)
- Debug › diagnostic des adversaires, réattribution d'une war **avec pénalité adverse**, suppression d'une war : aucun cas — `repository/DiagnosticRepository.kt:113,232,240` (A03)
- Debug › diagnostic des joueurs manquants et ajout en allié : aucun cas — `repository/DiagnosticRepository.kt:246,362` (A03)
- Debug › « Mettre à jour les tags » : une entrée par roster, cache vide = aucune écriture — `repository/DiagnosticRepository.kt:434` (A03)

Pôle 19

- War portant un `tournamentId` inconnu de la version installée : comptée « Officiel » par le filtre (`extension/ListExtension.kt:279`) mais sans badge (`model/local/Tournament.kt:28`) (A02)
- Saison choisie absente de l'équipe chargée (passage par la matrice vers une équipe qui a moins de saisons) : tout l'historique est affiché (`model/local/SeasonFilter.kt:17`) (A02)
- « Voir tout » de l'Accueil en vue Équipe après avoir défilé ou filtré le pôle Wars — `screen/home/HomeScreen.kt:149`. CT-19.2 ne passe que par la barre du bas (A04)
- Double appui rapide sur une cellule de war, une course ou « Voir par période » : un seul écran empilé (CT-19.15 ne couvre que ←) — `screen/RootScreen.kt:134` (A07)

Pôle 20

- Grand écran (≥ 600 dp : tablette, pliable ouvert), Android 16+, rotation en paysage : aucun cas, le § 0.7 l'exclut au motif du verrou (O11) — `activity/MainActivity.kt:68`, `app/build.gradle.kts:27` (A01, A10)

Pôle 21

- Transfert vers un nouveau téléphone (câble / Wi-Fi) : la session Discord ne doit pas suivre — `app/src/main/AndroidManifest.xml:8` (A10)

Pôle 22

- Course dont l'index de circuit est inconnu : libellé « - », fond de tab de repli (`model/local/WarDetails.kt:53,124`) (A02)

Pôle 23

- Écriture ou suppression d'un nœud entier (`users/{teamId}`, `wars/{rosterId}`, `newAllies/{teamId}`) par un compte anonyme : 401 attendu — `database.rules.json:5-9,12-16,19-23` (A11)
- Overlay OBS (`currentWars/{rosterId}` et `tags`) avec les règles déployées — `database.rules.json:3,25-37` (A11)
- Version publiée 4.1.1 avec les règles par nœud : suivi de war en direct, saisie, validation. L'audit A2 le demande, aucun cas ne le porte ; CT-23.3 vise le build courant — `database.rules.json:3` (A11)

Pôle 26

- 24p (N/A v1) : saisie d'une intermission ; CT-26.10 ne couvre que l'affichage — `screen/addTrack/AddTrackScreen.kt:198` (A03)

### Cas à modifier (43)

- § 0.7 : les pôles 23 à 27 restent à réécrire au format exécutable (inventaire doc)
- § 0.7 (l. 201) : « App verrouillée en portrait » vrai seulement sous 600 dp ou jusqu'à Android 15 (O11) — `activity/MainActivity.kt:68` (A01, A10)
- CT-3.12, CT-3.13 : l'attendu « Momentum » n'est pas atteint aujourd'hui (spinner sans fin, R3) ; même corrigé, Momentum exige des wars (`screen/welcome/WelcomeScreen.kt:156`), viser la salutation et le message de bienvenue. CT-3.13 étape 6 : « Accueil › nouvelle war » n'existe pas, le « + » est dans Wars et reste masqué sans roster (`screen/warList/WarListScreen.kt:93`) (A07)
- CT-3.17 et § 0.1 `T-RevokeDiscord` (l. 43, 421) : l'outil n'est plus « absent du code », il s'appelle « Invalider le token Discord ». L'attendu après rafraîchissement est faux : la synchro n'utilise pas ce token, lu seulement à l'inscription et à la déconnexion. Réécrire en testant la déconnexion avec ce token — `screen/debug/DebugViewModel.kt:173`, `screen/signup/SignupViewModel.kt:80`, `screen/playerProfile/PlayerProfileViewModel.kt:284` (A01, A05, A10)
- CT-3.26 : ajouter un appui sur retour après l'ouverture du lien (deux Accueils empilés) (A01)
- CT-4.7 (l. 569) « Récupération des allies… » : lire « alliés » — `res/values-fr/strings.xml:114` (A10)
- CT-5.8 : retirer le « Constat recette 20/12 : KO », contredit par le code (`PendingIntent` et `setAutoCancel` posés) — `extension/ContextExtension.kt:60-67` (A09)
- CT-6.4 : attend 6,18 et 6,16 sur l'Accueil, le code affiche une décimale (6,2). Déjà KO en recette ; à aligner sur l'arbitrage O6 — `screen/welcome/WelcomeScreen.kt:413` (A01, A02)
- CT-6.9 : les 10 dernières wars sont les n° 431 à 440, pas 429 à 440 (`screen/welcome/WelcomeScreen.kt:279`) (A07)
- CT-6.14 : « Série de 1 défaites (pluriel fautif) » → « Série de 1 défaite » (`plurals`, `res/values-fr/strings.xml:190`) (A07)
- CT-6.17 : attendu à préciser, « Aucune war sur cette saison » ; la bienvenue est réservée à une équipe sans aucune war (`screen/welcome/WelcomeScreen.kt:174-187`) (A07)
- CT-7.5 : préciser l'état vide de « Nuls » en saison 4, « Aucun résultat » (`screen/warList/WarListScreen.kt:145`) (A07)
- CT-7.11 : « la somme des éclairs vaut 3 » n'est pas vérifiable sur un dump. Un joueur à 1 éclair n'a que l'icône, sans « ×1 » — `ui/cells/WarSummaryCells.kt:304` (A08)
- CT-9.7, CT-10.1, CT-10.2 : parlent d'un « dialogue » ; c'est un écran à onglets, « Annuler » revient à la war — `screen/currentWar/CurrentWarActionsScreen.kt:84` (A04)
- CT-11.23, CT-11.24 : « appuyer sur le circuit », « rouvrir la sélection » ; la grille est l'onglet « Circuit », affiché d'emblée — `screen/editTrack/EditTrackScreen.kt:71` (A04)
- CT-11.25 et CT-25.33 : l'attendu « aucun ×n dans les tuiles » vaut pour ces données seulement. La limite de 3 est **par joueur** ; au-delà de 3 éclairs sur une course (plusieurs joueurs), la tuile affiche une icône et « ×n ». Ajouter une étape à 4 éclairs ou plus — `ui/cells/MKTrackCell.kt:127-135` (A08)
- CT-11.30 : ajouter l'arrière-plan de plus de 5 s à l'étape Résumé (éclairs et étape conservés), même mécanisme de relance — `screen/addTrack/AddTrackViewModel.kt:114` (A03)
- CT-14.8 : vérifier que l'explication correspond à la période et à la vue affichées ; le résultat consigné (l. 3960) signale déjà « tes scores » en vue Équipe — `res/values-fr/strings.xml:443-447` (A10)
- CT-14.10 : renvoie à CT-25.3 pour « 4,5 sur 2 courses », CT-25.3 teste 1,5 (A02)
- CT-14.11, CT-14.24, CT-25.9 : min / max d'équipe affichés en écart — `screen/stats/full/StatsFullScreen.kt:539` (A06)
- CT-14.13 et CT-14.14 : renvoient à CT-25.30 pour le calcul des séries ; c'est CT-25.13 (CT-25.30 porte sur deux wars le même jour) (A02)
- CT-14.15 : renvoie à CT-25.14 pour le cas « 1-5 + 12 », que CT-25.14 ne contient pas. L'ajouter : 1-5 + 12 = 55 points, ni Top 6 ni Bot 6 (`model/local/Stats.kt:181-182`) (A02)
- CT-14.25 : préciser le cas d'une fenêtre vide alors que la saison ne l'est pas — `screen/stats/full/StatsFullScreen.kt:207` (A06)
- CT-14.30 (l. 2252) « Score/map », CT-15.5 (l. 2287) « occurrences minimum », CT-25.12 (l. 3406) « Ta contribution » : libellés réels « Score moy./map », « Minimum : N », « Contribution » — `res/values-fr/strings.xml:159`, `:148`, `:300` (A10)
- CT-15.13, CT-25.11, CT-25.36 à CT-25.40 : points / war et éclairs / war à une décimale (CT-25.37 : « 6,10 » → « 6,1 ») — `screen/stats/full/StatsFullScreen.kt:420`, `:443` (A06)
- CT-15.24 : « Voir tout » → « Classement entier → » — `screen/stats/full/StatsFullScreen.kt:682` (A06)
- CT-17.7, CT-17.11, CT-18.9 (ét. 4), CT-18.11 : message attendu hors ligne juste, mais échec prévisible tant que O4 est ouvert (sortie muette) — `screen/teamProfile/TeamProfileViewModel.kt:222,252`, `screen/playerProfile/PlayerProfileViewModel.kt:186` (A05, A06)
- CT-17.25 : étendre aux diagnostics adversaires et joueurs manquants, et préciser l'attendu quand un roster est illisible (aujourd'hui « 0 » sans message, O3) — `repository/DiagnosticRepository.kt:122,254,313`, `screen/debug/DebugViewModel.kt:203` (A03, A04)
- CT-17.27, CT-17.30 : aucun bouton « Changer le rôle » ; utiliser « Basculer en tant qu'admin / que membre » — `screen/playerProfile/PlayerProfileViewModel.kt:166` (A05)
- Introduction du pôle 18 : « Annuler » → « Retour » — `screen/teamProfile/TeamProfileScreen.kt:171` (A06)
- CT-20.1 : « Équipe inconnue » n'est plus hors `strings.xml` — `res/values-fr/strings.xml:601` (A10)
- CT-20.4 : le profil 1600x2560 à 320 dpi fait 800 dp de large ; ajouter la rotation en paysage (A10)
- CT-20.5 : ajouter à la liste des zones contrôlées les boutons d'appbar (32 dp), `MKChip`, `MKHeaderChip`, `MKStepper`, le badge de tournoi (30 dp) et « Voir le classement en entier ». Les cases, déjà contrôlées, font environ 30 dp : KO probable (O13) — `ui/BaseScreen.kt:40`, `ui/MKCheckbox.kt:28-32`, `ui/cells/WarSummaryCells.kt:103`, `ui/stats/MKPodiumSectionCard.kt:44` (A08, A09)
- CT-23.3 (build release) : ajouter recherche dans le registre, fiche tournoi et tab HLorenzi, qui dépendent des règles R8 — `app/proguard-rules.pro:32-47` (A10)
- CT-23.4 : préciser que la lecture restera autorisée tant que le `.read` racine est gardé pour 4.1.x, même après un durcissement des écritures — `database.rules.json:3` (A11)
- CT-23.4 et CT-23.5 : la note renvoie à « R16 » de l'ancienne revue ; viser AUDIT A2 (R6 ici) (consolidation)
- CT-23.5 : la note « KO attendu » et « aujourd'hui accepté par la règle racine » sont fausses. Il n'y a plus de `.write` à la racine, donc un nœud inconnu est refusé dès que les règles du dépôt sont déployées — `database.rules.json:2-4` (A11)
- CT-25.19 : « évolution sans couleur » → aucune évolution affichée pour les éclairs — `screen/stats/full/StatsFullScreen.kt:443` (A06)
- CT-25.24 : attend 6,58 sur la fiche circuit, le code affiche 6,6 — `screen/stats/map/MapDetailViewModel.kt:141`. Arbitrage O6 (A01)
- CT-26.12 (N/A) : renvoi « CT-26.2 à 10.4 » cassé ; préciser que le message de refus n'existe qu'en français (O31) — `screen/currentWar/CurrentWarViewModel.kt:153` (A02, A04)
- Annexe C : « T-SESSION », « T-IMPORT / REST absent » et « vider le DataStore » donnés bloquants, alors que § 0.6 les donne faits (inventaire doc)
- Annexe C : « le minSdk passera à 12 » ; `minSdk` vaut 28 (Android 9) et CT-13.19 teste Android 9 — `app/build.gradle.kts` (inventaire doc)
- Annexe B : l'outil de migration des wars officielles « peut être supprimé » ; il existe toujours et TECHNICAL §6 et §17 le documentent (inventaire doc)

### Cas obsolètes (4)

- CT-11.34 : à supprimer, « − » grisé à 0 est déjà vérifié par CT-11.6 — `ui/cells/PlayerShockCell.kt` (A03)
- CT-11.13 : à fusionner dans CT-11.6 (mêmes butées 0 et 3) (A03)
- CT-17.31 étape 4 et note de CT-17.7 : réécrire, la fiche d'une équipe n'a pas de bouton d'ajout d'allié — `screen/teamProfile/TeamProfileScreen.kt:236` (A06)
- CT-20.8 : supprimer. `LottieAnimComposable` n'a plus de paramètre `onDismiss` ni `iterations` — `ui/LottieAnimComposable.kt:13-22` (A09)
