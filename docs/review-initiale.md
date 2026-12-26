# Review initiale — Stats MKWorld

Revue complète du projet, zone par zone, sur le commit `5c24fa1`. **Lecture statique, non reproduit** : aucun build, aucun essai sur appareil ; un constat « à confirmer » attend un rejeu.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/` ; exceptions : `res/` = `app/src/main/res/`, et `app/`, `docs/`, `.claude/`, `gradle*`, `database.rules.json`, `.gitignore` depuis la racine. Description des zones : [areas/](areas/) ; vue d'ensemble : [overview.md](overview.md).
Colonne Suivi : entrée d'[AUDIT.md](AUDIT.md) ou issue déjà ouverte ; « — » = non suivi. Abréviations : T§ = [TECHNICAL.md](TECHNICAL.md), F§ = [FUNCTIONAL.md](FUNCTIONAL.md), CT = cas du cahier de tests.

## Synthèse

| Zone | 🔴 | 🟠 | 🔵 |
|---|---|---|---|
| A01 — [Socle : activité, API, base locale, data sources, extensions](areas/A01-socle.md) | 3 | 6 | 12 |
| A02 — [Modèles](areas/A02-modeles.md) | 1 | 2 | 9 |
| A03 — [Repositories, création de war, saisie de course](areas/A03-repositories-saisie-war.md) | 4 | 18 | 9 |
| A04 — [War en cours, Tab, coquille Accueil, Profil, Debug](areas/A04-war-en-cours-profil-debug.md) | 0 | 15 | 12 |
| A05 — [Annuaire, inscription, statistiques](areas/A05-annuaire-inscription-stats.md) | 4 | 11 | 8 |
| A06 — [Navigation racine, Accueil, Wars, détails, fiche équipe, tournoi, sérialiseurs](areas/A06-navigation-consultation.md) | 1 | 17 | 10 |
| A07 — [Cellules et cartes de stats partagées](areas/A07-cellules-cartes-stats.md) | 0 | 6 | 14 |
| A08 — [Composants transverses, use cases, workers, schémas proto](areas/A08-ui-usecases-workers.md) | 3 | 12 | 12 |
| A09 — [Ressources, manifeste et module app](areas/A09-ressources-module-app.md) | 1 | 6 | 16 |
| A10 — [Racine du dépôt : build Gradle, règles RTDB, CLAUDE.md](areas/A10-racine.md) | 1 | 0 | 5 |
| Total relevé par zone | 18 | 93 | 107 |
| **Total dédoublonné** | **16** | **91** | **101** |

Fusions : adversaires sans roster (A01, A05), secret Discord (A01, A09), `getUsers` (A03, A08), recherche sans accents (A03, A05), `BalanceCard` (A05, A07), compteur d'éclairs (A06, A07), pluriels (A06, A09), imports inutilisés (A03 à A06). `hostRoster` est compté une fois (R2) ; les constats touchant `HomeScreen` sont dans O62 (filtre « Voir tout ») et O61 (Accueil recréé).

Déjà suivis : R3 (A4, #126), R16 (A2, #129), O89 (P7, #146, en partie) ; en 🔵 : `BalanceCard` (D38), `shockShare` (D37), `WarScoreView` (D34). Relus dans l'audit, toujours ouverts et non recomptés : B35 (24p), C1, C2, C5. Entrées d'audit devenues fausses : voir [Documentation](#documentation).

Contradiction entre zones tranchée dans le code : A05 étendait R9 à l'Accueil, A06 y décrivait l'effet inverse ; A06 a raison (O55).

### Causes communes

- **Relance de la chaîne après 5 s sans collecteur** (`mergedStateIn` / `WhileSubscribed(5000)`) : R5, R6, O28, O29, O37, O49, O56. Un état saisi doit survivre à une réémission de la source.
- **`_state` et `state` divergents, `StateFlow` qui n'émet pas une valeur égale** : R9, O45, O55.
- **Échec de lecture RTDB pris pour une absence** : R7, R8, O13, O34.
- **Synchro destructive** (purge avant lecture, pas de verrou, ligne Room reconstruite) : R13, R14, R15, O79, O80, O19.
- **Affichage suspendu au réseau ou loader sans issue** : R12, O52, O53, O54, O30, O3.
- **Double appui non gardé** : O10, O11, O33, O63.

## 🔴 Bloquants

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| R1 | « 6v6 Squad » et tout adversaire sans roster en cache (id inconnu, ancien id d'équipe comme Hades 3176) absents des classements et des podiums. Depuis #412 (commit `ed42a29`), seuls les rosters du cache sont parcourus ; or « 6v6 Squad » est créée sans roster à la synchro. Leurs wars comptent au bilan sans avoir de ligne. À trancher : l'omission des anciens ids d'équipe est-elle voulue (CT-15.7 se contredit, B11 et CT-25.21 les attendent) ? | `data-mkworld-only.md`, `ui-roster-player.md` | `extension/ListExtension.kt:156-161`, `usecase/FetchUseCase.kt:259-268`, `screen/stats/ranking/StatsRankingViewModel.kt:242-248`, `screen/stats/full/StatsFullViewModel.kt:230-232` | A01, A05 | — |
| R2 | `hostRoster` utilise `single` : exception si la war n'est pas d'un roster de l'équipe en DataStore, donc crash des cellules et du détail. Cas : équipe changée puis wars non relues (`fetchTeam` écrit l'équipe avant `fetchWars`, multi-roster actif par défaut), ou équipe remise à vide à la déconnexion alors qu'une cellule reste observée 5 s. Déduit du code, non reproduit. | `ui-roster-player.md` (dégrader, jamais effacer) | `extension/MKCTeamExtension.kt:14`, appelé par `ui/cells/WarCellHeader.kt:20` et `screen/warDetails/WarDetailsViewModel.kt:53,57` | A01, A06, A07 | — |
| R3 | Secret client OAuth Discord compilé dans l'APK (`BuildConfig`), extractible par décompilation. | `build-release-securite.md` | `app/build.gradle.kts:32`, `datasource/network/DiscordDataSource.kt:36,52` | A01, A09 | AUDIT A4, #126 (coté 🟠 dans l'audit) |
| R4 | **Connexion impossible sans avatar Discord.** `DiscordUser.avatar` est non nullable, alors que l'API Discord renvoie `null` pour un compte sans photo. L'adaptateur Moshi lève une `JsonDataException`, convertie en `NetworkResponse.Error` ; `discordId` devient `null` et Signup affiche l'erreur, « Réessayer » compris. Seul `id` est lu : réduire le DTO à `id`. Déduit du code et du contrat de l'API, non reproduit sur appareil. | — | `model/network/discord/DiscordUser.kt:11` ; `screen/signup/SignupViewModel.kt:80` | A02 | — |
| R5 | AddTrack : à chaque réémission de la source, `currentPlayer` revient au premier joueur alors que les positions saisies sont conservées. `mergedStateIn` coupe la collecte après 5 s en arrière-plan : au retour en pleine saisie, la place suivante va au joueur 1 une seconde fois et un autre joueur n'en reçoit aucune. La course est enregistrée fausse. Recalculer `currentPlayer` depuis `positions.size` | `viewmodel-actions.md` | `screen/addTrack/AddTrackViewModel.kt:118` | A03 | — |
| R6 | AddWar : la chaîne construit un `State` neuf à chaque émission Room ou reprise de collecte. Une synchro, ou plus de 5 s en arrière-plan, ramène à l'étape 1 et efface adversaire, joueurs et tournoi. Pendant `createWar` (jusqu'à 5 s d'attente RTDB), la même émission vide `state.value` avant sa lecture l. 391 : war possible sans adversaire | `viewmodel-actions.md` | `screen/addWar/AddWarViewModel.kt:142` | A03 | — |
| R7 | Hors ligne, « Démarrer la war » échoue sans message : `currentRole()` lit RTDB, l'échec devient `MEMBER`, retour silencieux avant le contrôle réseau. Le toast documenté n'est pas atteint. Distinguer rôle illisible et rôle insuffisant | `data-repositories.md` | `screen/addWar/AddWarViewModel.kt:364` | A03 | — |
| R8 | Transferts (Debug, RTDB de production) : `getUser == null` signifie « absent » ou « lecture en échec » ; dans le second cas `writeUser` remet le membre à `role = 0`. À la sortie d'un membre, `deleteUser` s'exécute même si `writeAlly` a échoué | `data-repositories.md`, `data-firebase-users.md` | `repository/DiagnosticRepository.kt:452,460` | A03 | — |
| R9 | Chargement infini si l'on choisit de nouveau la saison déjà sélectionnée : `loading = true` est posé, puis `select()` remet la même valeur dans un `StateFlow`, qui n'émet pas. `resetKindFilter` se protège déjà de ce piège. L'Accueil n'est pas touché : son `copy` identique n'émet rien (O55). | `viewmodel-actions.md` | `screen/stats/full/StatsFullViewModel.kt:159-162`, `screen/stats/ranking/StatsRankingViewModel.kt:260-263` | A05 | — |
| R10 | Fiche Adversaire en mode « Joueur » : « Classement entier » ouvre les circuits de l'**équipe**. La route reprend le `userId` d'ouverture (`null` depuis Classements) et un nouveau VM est créé, tri remis à Occurrences. | `viewmodel-filtres.md` | `screen/RootScreen.kt:178,185-186`, `screen/stats/opponent/OpponentTracksRankingScreen.kt:18-19` | A05 | — |
| R11 | Synchro initiale en échec traitée comme un succès : le retour `null` de `login()` est ignoré, « Tout est prêt ! » puis Accueil vide. De plus `setMKCPlayer` précède la synchro : quitter pendant la recherche laisse une session connectée sans données (constat KO de CT-3.1). `null` couvre aussi le joueur sans roster, à distinguer. | `viewmodel-actions.md` | `screen/signup/SignupViewModel.kt:88-92`, `usecase/LoginUseCase.kt` (`login`) | A05 | KO de CT-3.1 (cahier) |
| R12 | **Pôle Wars vide hors ligne.** Le `combine` attend une première émission de `listenToCurrentWar`, qui peut ne jamais venir après un démarrage à froid sans réseau (pas de persistance RTDB). L'écran affiche « 0 wars » et « Aucune war sur cette saison » alors que Room est rempli. L'Accueil a déjà le correctif (`onStart { emit(null) }`, `WelcomeViewModel.kt:102`). En le reprenant, garder le « + » masqué tant que la war en cours est inconnue. | `viewmodel-actions.md` (état bloquant) | `screen/warList/WarListViewModel.kt:102` | A06 | — |
| R13 | À la connexion, `writePlayer` remplace la ligne Room que la synchro vient d'écrire : `currentWar`, `discordId`, avatar et rôle Admin du joueur sont perdus. Reconnecté en pleine war, il disparaît de la composition (filtre `currentWar == war.id`) et n'a plus de position à saisir. C'est le KO de CT-3.10 (l. 3488). L'appel semble superflu, `fetchTeam` ayant déjà écrit la ligne. Déduit du code ; un rejeu partiel a été noté OK (l. 3085). | `data-firebase-users.md` | `usecase/LoginUseCase.kt:63-66`, `screen/addTrack/AddTrackViewModel.kt:111` | A08 | KO de CT-3.10 (cahier) |
| R14 | La synchro vide toute la table des joueurs, alliés compris, avant de lire `newAllies/`. Lecture en échec, délai de 25 s atteint ou fiche MKCentral d'un allié indisponible : alliés absents de Room jusqu'à une synchro réussie. Les commentaires (l. 80, 209) et la doc affirment l'inverse. | `data-repositories.md` (écriture destructive) | `usecase/FetchUseCase.kt:180-183,209-210,229-232` | A08 | — |
| R15 | `fetchAllies` traite tout joueur présent en Room comme membre, sans exclure les alliés, et supprime alors son nœud `newAllies/`. Une seule synchro ne le montre pas (table vidée juste avant), mais deux synchros croisées (worker et rafraîchissement) ou un allié ajouté pendant l'une effacent des alliés en RTDB pour toute l'équipe. Aucun verrou. Correctif : filtrer `!isAlly`. Course déduite du code, non reproduite. | `data-firebase-users.md`, `data-repositories.md` | `usecase/FetchUseCase.kt:211-226` | A08 | — |
| R16 | Tout compte anonyme peut lire, modifier ou effacer les données de toutes les équipes, rôles compris : `auth != null` est la seule condition, sans `.validate`, et l'app crée elle-même ces comptes. Les droits Leader / Admin / créateur ne tiennent que dans l'app. 🔴 ici selon l'échelle « sécurité, perte de données ». | aucune | `database.rules.json:3-4` | A10 | AUDIT A2, #129 (coté 🟠 dans l'audit) |

## 🟠 Importants

### A01 — Socle : activité, API, base locale, data sources, extensions

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O1 | Blocage de version contournable : avec un lien `?code=…`, l'état porte à la fois `needUpdate` et `startDestination` ; les deux `if` s'exécutent et `RootScreen` remplace le dialogue. | `kotlin-style.md` (when et états), `viewmodel-actions.md` | `activity/MainActivity.kt:71-99`, `activity/MainViewModel.kt:47,60` | A01 | — |
| O2 | OAuth sans paramètre `state` : l'app accepte tout `code` reçu par lien, donc un code émis pour un autre compte (CSRF de connexion). | — | `api/DiscordApi.kt:19-24`, `activity/MainViewModel.kt:59` | A01 | — |
| O3 | Connexion anonyme Firebase attendue sans délai maximal avant le choix de destination : sur un réseau connecté mais muet, le splash dure autant que la tentative. | `kotlin-android.md` | `activity/MainViewModel.kt:43-44` | A01 | — |
| O4 | Tout échec réseau part en `recordException`, y compris les appels annulés (recherche à la saisie, timeout de synchro) et l'absence de réseau : Crashlytics est pollué. | — | `api/NetworkResponseCallAdapterFactory.kt:49-51,79-81` | A01 | — |
| O5 | « Équipe inconnue » en dur : affiché en français dans l'app en anglais. | `ui-strings.md` | `database/entities/TeamEntity.kt:46` | A01 | — |
| O6 | Entre la clôture (23:59:00) et l'ouverture (00:01:00) de saison, une war n'appartient à aucune saison ; elle n'apparaît que dans « Tout l'historique ». | `stats-calculs.md` | `extension/ListExtension.kt:292-297` (bornes : `repository/SeasonRepository.kt:74-75`) | A01 | — |

### A02 — Modèles

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O7 | **Moyennes de score tronquées avant d'être doublées.** `averageMapScore`, `MapStats.teamScore`, `averagePoints` et `averageScore` utilisent une division entière, puis l'écart affiché double la distance au milieu. Une équipe à 41,9 pts par course affiche « 0 » alors qu'elle domine de 1,8 pt par course ; toujours en défaveur de l'équipe. Garder un `Double` jusqu'à l'affichage. | `stats-calculs.md` § justesse | `model/local/Stats.kt:23`, `:159`, `:244`, `:354` | A02 | — |
| O8 | **Champs absents relus comme chaînes vides.** `MKCTeam(proto).logo`, `MKCUserSettings.aboutMe` et `MKCFriendCode.description` rendent `""` au lieu de `null` ; `MKCPlayer(proto)` crée toujours un `discord`, même absent. Effets : ligne Discord vide sur le profil, requête inutile vers `https://mkcentral.com` pour une équipe sans logo. Deux VM compensent par `takeIf { isNotEmpty() }`. | `data-proto-datastore.md` | `model/network/mkcentral/MKCTeam.kt:28`, `MKCPlayer.kt:24`, `MKCUserSettings.kt:20`, `MKCFriendCode.kt:27` ; `screen/playerProfile/PlayerProfileScreen.kt:220` | A02 | — |

### A03 — Repositories, création de war, saisie de course

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O9 | Transferts : le partant est écrit dans `newAllies` avec son ancien rôle (un allié doit être à 0), et ce même rôle est posé par `setValue` dans `users/{nouvelle équipe}`, ce qui peut y donner des droits Leader ou écraser un membre existant | `data-firebase-users.md` | `repository/DiagnosticRepository.kt:450` | A03 | — |
| O10 | « Confirmer » sans garde anti double appui : un second appui après l'écriture DataStore ajoute la course une deuxième fois, et `backToWar` émis deux fois peut dépiler aussi la war en cours. AddWar a une garde `isCreating` | `viewmodel-actions.md` | `screen/addTrack/AddTrackViewModel.kt:306` | A03 | — |
| O11 | `onPositionClick` ne vérifie ni que la place est libre, ni que la line-up est incomplète : deux appuis avant recomposition donnent la même place à deux joueurs, ou une 7ᵉ position sans joueur | — (correctness) | `screen/addTrack/AddTrackViewModel.kt:235` | A03 | — |
| O12 | Gardes « équipe absente » jamais vraies : `mkcTeam` est non nul même après `clearTeam` (id 0). AddWar crée alors la war et des nœuds `users/0/…` ; `AllyRepository` écrirait sous `newAllies/0`. Exposer `MKCTeam?` ou tester l'id, comme pour `war` | — (correctness) | `repository/DataStoreRepository.kt:198`, `screen/addWar/AddWarViewModel.kt:409`, `repository/AllyRepository.kt:35` | A03 | — |
| O13 | `getUsers` renvoie une liste vide sur échec de lecture. `FetchUseCase.fetchTeam` réécrit alors Room avec rôle Membre, `currentWar` vide et sans id Discord pour tous les non-dirigeants (Admins compris), jusqu'à la synchro suivante. | `data-repositories.md` | `repository/FirebaseRepository.kt:160`, `usecase/FetchUseCase.kt:154,164-176` | A03, A08 | — |
| O14 | Retour à l'étape Adversaire : le champ garde le texte, la liste redevient complète (le VM vide `searchQuery`, l'écran non) | `ui-compose.md` | `screen/addWar/AddWarViewModel.kt:185`, `AddWarScreen.kt:83` | A03 | — |
| O15 | Recherche sensible aux accents pour les adversaires (AddWar), les circuits (AddTrack) et les Classements, alors que `String.normalized()` sert déjà à l'Annuaire. AddWar n'a en plus aucun état vide « Aucun résultat ». | `code-style.md` | `screen/addWar/AddWarViewModel.kt:229`, `screen/addTrack/AddTrackViewModel.kt:131`, `screen/stats/ranking/StatsRankingViewModel.kt:309,361` | A03, A05 | — |
| O16 | Joueurs déjà engagés dans une autre war (`currentWar` non vide, cas multi-roster) proposés et comptés comme disponibles ; les sélectionner écrase leur `currentWar`. Règle produit à confirmer (CT-8.4, CT-8.22) | — (à trancher) | `screen/addWar/AddWarViewModel.kt:135` | A03 | — |
| O17 | Joueur dont le roster est absent de `team.rosters` : rangé sous « Alliés » par le regroupement sur un nom vide. Deux rosters de même nom fusionnent. Grouper sur `isAlly` et `rosterId` | `data-firebase-users.md`, `constantes-metier.md` | `screen/addWar/AddWarViewModel.kt:146` | A03 | — |
| O18 | Deuxième « nouvelle saison » le même jour : la saison ouverte (début demain 00:01) est close aujourd'hui 23:59, donc fin avant début ; aucune garde dans le VM appelant. Irréversible côté app | `stats-calculs.md` | `repository/SeasonRepository.kt:83` | A03 | — |
| O19 | Migration officielle : un roster dont la lecture échoue est ignoré, puis `clearWars()` vide toute la table ; ses wars disparaissent de Room jusqu'à la synchro. Le commentaire l. 332 affirme le contraire | `data-repositories.md` | `repository/DiagnosticRepository.kt:349` | A03 | — |
| O20 | War de test : aucune vérification d'une war en cours, `currentWars/{rosterId}` et le proto sont écrasés | `data-repositories.md` | `repository/DiagnosticRepository.kt:418` | A03 | — |
| O21 | Résultat d'écriture perdu : `reattributeOpponent` et `deleteWar` ignorent le `Boolean`, `writeTags` n'attend pas la `Task` ; Debug affiche un succès même en échec | `data-repositories.md` | `repository/DiagnosticRepository.kt:226,233`, `FirebaseRepository.kt:290` | A03 | — |
| O22 | `getTeam` recharge toute la table des équipes à chaque id, et les diagnostics l'appellent une fois par war et par adversaire. Lire les équipes une seule fois | `viewmodel.md` (pas de lecture répétée par war) | `repository/DatabaseRepository.kt:103`, `DiagnosticRepository.kt:112,317` | A03 | — |
| O23 | `onCancelled` vide : un refus des règles RTDB rend le flux muet, sans trace ni fermeture ; AddWar l'affiche comme « hors ligne » | `data-repositories.md` | `repository/FirebaseRepository.kt:200` | A03 | — |
| O24 | `runCatching` autour d'appels `suspend` sans relancer `CancellationException` : l'annulation du worker est avalée et la boucle continue | `kotlin-android.md` | `repository/TournamentRepository.kt:45,74` | A03 | — |
| O25 | Écriture d'image en échec après l'insertion MediaStore : l'entrée vide reste dans la galerie | — (correctness) | `repository/PDFRepository.kt:91` | A03 | — |
| O26 | `DatabaseRepository` injecte la classe `WarLocalDataSource` au lieu de son interface, seule des cinq data sources | `architecture.md` | `repository/DatabaseRepository.kt:82` | A03 | — |

### A04 — War en cours, Tab, coquille Accueil, Profil, Debug

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O27 | Bascule de rôle par `writeUser` (`setValue`) : tout le nœud RTDB est réécrit depuis Room, `currentWar`, `name` et `discordId` compris. Le retour est ignoré, donc Room et l'écran changent même si l'écriture échoue. `updateUserRole` existe et ne touche que `role`. | data-firebase-users | `screen/playerProfile/PlayerProfileViewModel.kt:185-199` | A04 | — |
| O28 | `debugPlayerId` n'est posé que dans `_state` par l'`init` ; la chaîne source émet un `State` sans ce champ. Si elle émet après (Remote Config rapide, retour après 5 s d'arrière-plan), l'entrée Debug disparaît. | viewmodel-actions | `screen/playerProfile/PlayerProfileViewModel.kt:137-162,206` | A04 | — |
| O29 | `onRefresh` copie `_state.value` au lieu de `state.value`. Si `_state` n'a jamais reçu `player`, le profil devient un loader, et le reste après un échec de synchro. À confirmer sur appareil. | viewmodel-actions | `screen/playerProfile/PlayerProfileViewModel.kt:222,240` | A04 | — |
| O30 | Fiche d'un autre joueur : si MKCentral échoue, `mapNotNull` n'émet rien et le loader tourne sans fin, sans message. | viewmodel-actions | `screen/playerProfile/PlayerProfileViewModel.kt:96` | A04 | — |
| O31 | Pôle Profil : « Ajouter un ally » s'ouvre sans vider la recherche ni les résultats, contrairement à `TeamProfileScreen.kt:119-123` et à la doc. | ui-components | `screen/profile/ProfileScreen.kt:114` | A04 | — |
| O32 | Score adverse du Tab non filtré : « -5 » est accepté dans la somme et « abc » compte pour 0. `CurrentWarScreen.kt:310` filtre, lui, les chiffres. | kotlin-style | `screen/editTab/EditTabScreen.kt:128`, `screen/editTab/EditTabViewModel.kt:154` | A04 | — |
| O33 | Annulation : chaque joueur attend une lecture RTDB (jusqu'à 10 s) avant la suppression de la war, sans loader ni garde anti double appui. Quitter l'écran annule la coroutine : joueurs libérés, war toujours là. La validation, elle, écrit le local d'abord. | viewmodel-actions | `screen/currentWar/CurrentWarActionsViewModel.kt:170-183` | A04 | — |
| O34 | Remplacement hors ligne : Room est modifié, mais `updatePlayerCurrentWar` n'écrit rien si la lecture échoue, et l'écran se ferme sans message. La synchro suivante peut rétablir l'ancienne composition. | viewmodel-actions | `screen/currentWar/CurrentWarActionsViewModel.kt:146-154` | A04 | — |
| O35 | `backToHome` est un `SharedFlow` sans replay, collecté par `CurrentWarScreen` seul. Si la war prend fin pendant l'affichage d'un écran enfant, l'événement est perdu et le retour montre une war périmée. | viewmodel-actions | `screen/currentWar/CurrentWarViewModel.kt:77-79` | A04 | — |
| O36 | Validation : la libération RTDB des joueurs suit `_backToHome`, qui dépile l'écran et annule `viewModelScope`. Elle peut ne pas s'exécuter ; lire l'équipe et libérer avant l'émission. À confirmer sur appareil. | viewmodel-actions | `screen/currentWar/CurrentWarViewModel.kt:174-177` | A04 | — |
| O37 | Saisie perdue après 5 s d'arrière-plan : la chaîne source se relance et réémet l'état initial par-dessus les modifications. Même effet sur les sélections de pénalité et de remplacement. | viewmodel-actions | `screen/editTrack/EditTrackViewModel.kt:69-89`, `screen/currentWar/CurrentWarActionsViewModel.kt:58-86` | A04 | — |
| O38 | Joueurs entrants : tous les joueurs Room, donc tous les rosters, même option Multi-roster éteinte. `AddWarViewModel.kt:135` se limite au roster hôte et aux alliés. Intention à trancher. | — | `screen/currentWar/CurrentWarActionsViewModel.kt:83` | A04 | — |
| O39 | Matrice et session Debug : `FetchUseCase.fetchPlayer` écrit le joueur dans le DataStore avant le contrôle du roster et la synchro. En cas de refus ou d'échec, l'identité locale a déjà changé, sans mode matrice ; le menu Debug peut disparaître. | viewmodel-actions | `screen/debug/DebugViewModel.kt:89-99`, `screen/debug/DebugSessionViewModel.kt:34-38` | A04 | — |
| O40 | Sortie de matrice : retour muet si `debug_player_id` est vide ; l'utilisateur reste bloqué sans message. | viewmodel-actions | `screen/debug/DebugViewModel.kt:134` | A04 | — |
| O41 | `onUpdateBotData` écrit dans un `onEach…launchIn` : chaque émission de `mkcTeam` (synchro, matrice) relance la réécriture, et chaque appui ajoute un collecteur. `writeUser` y réécrit aussi le rôle lu en début de boucle. | viewmodel-actions, data-firebase-users | `screen/debug/DebugViewModel.kt:309-322` | A04 | — |

### A05 — Annuaire, inscription, statistiques

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O42 | Fiches Adversaire et Circuit sans `forRoster` : multi-roster désactivé, elles comptent les wars de tous les rosters alors que le classement d'origine n'en compte qu'un. | `viewmodel-filtres.md` | `screen/stats/opponent/OpponentDetailViewModel.kt:134-137`, `screen/stats/map/MapDetailViewModel.kt:105-107` | A05 | — |
| O43 | Circuits contre un adversaire, liste entière : tris Winrate et Score sans seuil `MIN_RANKING_SAMPLE`. | `stats-calculs.md` | `screen/stats/opponent/OpponentDetailViewModel.kt:214` | A05 | — |
| O44 | Éclairs / war en mode Joueur : numérateur sur toutes les courses, dénominateur sur les seules wars entières ; ratio gonflé après un remplacement. | `stats-calculs.md` | `screen/stats/opponent/OpponentDetailViewModel.kt:157-166` | A05 | — |
| O45 | Curseur « occurrences minimum » : la remise à 1 après changement de saison n'est pas reportée dans `_state` ; le premier tri ou la première recherche ramène l'ancien seuil. | `viewmodel-actions.md` | `screen/stats/ranking/StatsRankingViewModel.kt:196-200,287-294` | A05 | — |
| O46 | Fiche Circuit : si le joueur n'a jamais couru le circuit, « Position moy. » affiche celle de l'équipe sans le dire. | `stats-calculs.md` | `screen/stats/map/MapDetailViewModel.kt:135-136` | A05 | — |
| O47 | Annuaire : le contenu dépend de `pagerState.currentPage`, pas de la page rendue ; pendant un glissement, les deux pages montrent le même onglet. | `ui-compose.md` | `screen/registry/RegistryScreen.kt:60-70` | A05 | — |
| O48 | Annuaire : clé `it.id` sur deux pages concaténées sans dédoublonnage ; un joueur renvoyé deux fois ferait planter la grille. | `ui-compose.md` | `screen/registry/RegistryScreen.kt:91`, `datasource/network/MKCentralDataSource.kt:73-83` | A05 | — |
| O49 | Annuaire : après plus de 5 s sur un profil, la recherche joueurs est relancée au retour ; liste vidée, erreur si hors ligne, contre « listes retrouvées » (F§10). | — | `screen/registry/RegistryViewModel.kt:58,70` | A05 | — |
| O50 | Retour de Discord : le nouveau VM démarre page 0 et y reste pendant l'échange du code ; « Suivant » reste cliquable. | `viewmodel-actions.md` | `screen/signup/SignupViewModel.kt:47,64-75` | A05 | — |
| O51 | `startActivity` sans garde vers le navigateur et les réglages de liens : plantage si aucune app ne répond. | — | `screen/signup/SignupScreen.kt:98,104` | A05 | — |

### A06 — Navigation racine, Accueil, Wars, détails, fiche équipe, tournoi, sérialiseurs

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O52 | **Liste des wars suspendue à une lecture du rôle.** `currentRole()` lit la RTDB (10 s au plus) avant chaque émission : chaque changement de saison ou de filtre attend le réseau, uniquement pour l'affichage du « + ». Lire le rôle à part. | `viewmodel.md` | `screen/warList/WarListViewModel.kt:153` | A06 | — |
| O53 | **Onglet Équipe suspendu au réseau.** Rôle, `users` puis un appel MKCentral par membre s'enchaînent avant le premier affichage (27 membres pour l'équipe 2601) ; hors ligne, spinner jusqu'à 20 s, puis rôles de repli MKCentral (un Admin apparaît « Membre »). Room porte déjà `role` et `avatar`. | `data-network.md` | `screen/teamProfile/TeamProfileViewModel.kt:129-132`, `:153-156` | A06 | — |
| O54 | **Fiche équipe publique : spinner sans fin en cas d'échec.** Si `getTeam` échoue, `mapNotNull` n'émet rien et l'écran n'a ni message ni nouvel essai. | `viewmodel-actions.md` (loader) | `screen/teamProfile/TeamProfileViewModel.kt:118-123`, `TeamProfileScreen.kt:168` | A06 | — |
| O55 | **Pas de chargement visible au changement de saison sur l'Accueil.** `_state` vaut déjà `loading = true` ; `copy(loading = true)` redonne la même valeur et `MutableStateFlow` n'émet rien. `onKindFilterChange` part, lui, de `state.value`. | `viewmodel-actions.md` | `screen/welcome/WelcomeViewModel.kt:161` | A06 | — |
| O56 | **État périmé réémis au retour.** Après 5 s sans collecteur, `mergedStateIn` relance le flux et réémet `_state`, soit l'état initial : l'Accueil repasse en spinner plein écran, la fiche équipe recharge tout, la période se vide un instant ; le défilement est perdu. Déduit du code, à confirmer sur appareil. | `viewmodel-actions.md` (fusion) | `extension/FlowExtension.kt` (`mergedStateIn`) ; `WelcomeViewModel.kt:156`, `TeamProfileViewModel.kt:140`, `PeriodViewModel.kt:161` | A06 | — |
| O57 | **Message de bienvenue à tort.** « Ton équipe n'a pas encore enregistré de résultats » s'affiche dès que la saison ou le filtre ne contient aucune war, donc le jour d'une nouvelle saison. Il renvoie aussi à un « bouton ci-dessous » absent. | — | `screen/welcome/WelcomeScreen.kt:178` ; `res/values-fr/strings.xml:93` | A06 | — |
| O58 | **Période inversée le jour d'une nouvelle saison.** La saison en cours débute le lendemain à 00:01 : « Du » = demain, « Au » = aujourd'hui, liste vide. Borner le début à aujourd'hui ou garder la saison précédente. | — | `screen/warList/period/PeriodViewModel.kt:93-97` | A06 | — |
| O59 | **Score moyen par période faussé.** Une war jouée en partie compte comme entière, ce qui abaisse la moyenne d'un remplacé, à l'inverse de Stats. La division est en plus entière. Trancher si la participation garde les wars partielles. | `stats-calculs.md` (war incomplète) | `screen/warList/period/PeriodViewModel.kt:129`, `:146` | A06 | — |
| O60 | **Filtre Victoires / Défaites contraire à l'issue en 24p.** L'écran utilise le signe de `scoreMargin()` ; une war 24p finie 2ᵉ est une victoire selon `outcome()` et la cellule, mais tombe dans « Défaites ». | `stats-calculs.md` (`outcome()` unique) | `screen/warList/WarListScreen.kt:56-65` | A06 | — |
| O61 | **Accueil recréé en quittant la war en cours.** `popUpTo(HOME) { inclusive = true }` détruit l'entrée Home : vue, filtres et position de tous les pôles sont perdus. `popBackStack(Routes.HOME, false)` suffit. | `ui-compose.md` (navigation) | `screen/RootScreen.kt:406-411`, `:442-447` | A06 | — |
| O62 | **« Voir tout » en vue Équipe perd le filtre Amicaux / Officiels.** `kindFilter` est fourni par l'Accueil puis ignoré. | `viewmodel-filtres.md` | `screen/home/HomeScreen.kt:145` ; `screen/welcome/WelcomeScreen.kt:193` | A06 | — |
| O63 | **Double appui sur ← : écran vide possible.** `popBackStack()` n'est pas gardé ; un second appui pendant la transition de 700 ms peut dépiler Home. Déduit du code, non reproduit. | — | `screen/RootScreen.kt:162`, `:459`, `:491`, `:522` | A06 | — |
| O64 | **Payload relu à chaque recomposition.** `previousPayload` dépend de la pile courante ; pendant une transition il peut valoir `null` et créer un ViewModel de clé « null », donc un écran vide. Le mémoriser par entrée. À confirmer sur appareil. | `ui-compose.md` | `screen/RootScreen.kt:451`, `:496`, `:512`, `:535` | A06 | — |
| O65 | **Onglets du pôle Stats perdus après mort du process.** Si l'app est restaurée sur un classement entier « me », ce dernier crée le VM partagé avec `showTabs = false` ; le pôle Stats le réutilise sans sélecteur Moi / Équipe. À confirmer sur appareil. | `viewmodel.md` (clé) | `screen/RootScreen.kt:262-267`, `:289-294` | A06 | — |
| O66 | **Joueur absent de Room masqué dans le détail de course.** Sa position est ignorée : moins de 6 tuiles, sans avertissement, alors que le score l'inclut. | `ui-roster-player.md` (dégrader, par analogie) | `screen/trackDetails/TrackDetailsViewModel.kt:59-63` | A06 | — |
| O67 | **Valeurs trompeuses sur l'Accueil.** Écart nul affiché « ↗ +0 % » en vert, notamment quand la fenêtre couvre toutes les wars ; « Score moyen 0 » pour un joueur sans participation, à côté de « - » pour les autres tuiles. | `stats-calculs.md` (justesse) | `screen/welcome/WelcomeScreen.kt:326-332`, `:399` | A06 | — |
| O68 | **Recherche d'allié sans retour.** Un échec réseau et une recherche sans résultat laissent la même feuille vide, sans chargement ni message. | `viewmodel-actions.md` | `screen/teamProfile/TeamProfileViewModel.kt:110`, `TeamProfileScreen.kt:104-111` | A06 | — |

### A07 — Cellules et cartes de stats partagées

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O69 | Écusson d'équipe transparent quand le logo manque, charge ou échoue : `Color(it)` lit l'index de palette MKCentral (1 à 39) comme une valeur ARGB, donc alpha 0. Il faut `toTeamColor()`, comme `MKTeamLogo`. Visible sur la carte de score et la saisie des scores 24p ; `WarCell` et `CurrentWarCell` forcent le noir. | `ui-components.md` (réutiliser l'existant) | `ui/cells/TeamCrest.kt:23` | A07 | — |
| O70 | Cellule 24p : la victoire est recalculée localement (`take(2)`) au lieu de `WarDetails.outcome()`. Bordure verte possible sur une défaite à égalité de frontière, et verte aussi si aucun score n'est saisi. Wars 24p seulement. | `stats-calculs.md` (`outcome()` seule définition) | `ui/cells/WarCell.kt:98-100` | A07 | — |
| O71 | Bouton « − » d'éclairs toujours actif à 0, alors que celui de position se désactive en butée. Le VM borne la valeur, mais l'édition d'une course s'active quand même (`edited = true`) sans changement. « + » reste aussi actif à 3. | `stats-shocks-bagging.md` | `ui/cells/PlayerShockCell.kt:82,129` | A07 | — |
| O72 | `initialsOf` prend `it.first()`, un demi-caractère pour un emoji : initiale illisible pour un pseudo comme « Léa 🏎️ ». Prendre le premier point de code. | — | `ui/stats/MKPodiumCell.kt:154` | A07 | — |
| O73 | Avant la première émission du VM, `State()` vaut `outcome = 0` et des listes vides : la cellule peut afficher « N » et « vs » vide, et une war 24p s'affiche d'abord en 12p. Score, date et issue sont pourtant connus dès la création (`WarDetails`). Déduit du code, durée non mesurée. | — | `ui/cells/WarCellViewModel.kt:38,59`, `ui/cells/WarCell.kt:46` | A07 | — |
| O74 | Cibles tactiles de 22 dp (±, empilées à 9 dp) et 23 dp (ⓘ), sous les 48 dp exigés par CT-20.5. Compose étend la zone de toucher, mais les boutons voisins se la partagent. | — | `ui/cells/PlayerShockCell.kt:158`, `ui/stats/MKStatInfoButton.kt:41` | A07 | — |

### A08 — Composants transverses, use cases, workers, schémas proto

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O75 | Joueur inscrit dans deux rosters mkworld de l'équipe : `singleOrNull` renvoie `null`, son nœud `users/` n'est jamais créé. `fetchTeam` prévoit pourtant ce cas (l. 160). | `data-firebase-users.md` | `usecase/LoginUseCase.kt:58,65` | A08 | — |
| O76 | Date de dernière synchro mise à jour même quand la synchro a échoué ; en succès, `fetchData` l'a déjà écrite. | — | `usecase/LoginUseCase.kt:69` | A08 | — |
| O77 | Résultat de `fetchData` ignoré : la notification « Données mises à jour » part même après un échec, et aucune reprise n'est tentée. Déconnecté, l'id vaut 0 et non `null` : appel inutile et notification (active par défaut). | — | `worker/UpdateDataWorker.kt:27-32` | A08 | — |
| O78 | Avatars lus un par un, 5 s au plus chacun, sous un plafond global de 25 s : cinq réponses lentes suffisent à faire échouer toute la synchro, avant les wars. | `data-network.md` | `usecase/FetchUseCase.kt:78,162-168` | A08 | — |
| O79 | Une page d'équipes en échec (2 à N) n'empêche pas la purge : ses équipes deviennent « Équipe inconnue » et disparaissent de l'annuaire jusqu'à la synchro suivante. Choix commenté, à confirmer. | `data-repositories.md` | `usecase/FetchUseCase.kt:243-257` | A08 | — |
| O80 | Purge et réécriture des saisons hors `NonCancellable` : si le plafond de 25 s tombe entre les deux, plus aucune saison en Room. | `data-repositories.md` | `usecase/FetchUseCase.kt:80,128`, `repository/SeasonRepository.kt:58-64` | A08 | — |
| O81 | Deux rosters en war en même temps : seule la première war trouvée est restaurée ; les alliés engagés dans l'autre perdent leur engagement en Room. | — | `usecase/FetchUseCase.kt:131-133` | A08 | — |
| O82 | Joueurs non résolus fondus en une ligne sans nom : points additionnés, mais 0 course et 0 éclair. | `ui-roster-player.md` | `usecase/WarPlayersUseCase.kt:68-80` | A08 | — |
| O83 | Dérive de l'heure : la politique `UPDATE` garde l'heure d'enfilage d'origine, mais prend le nouveau délai. Installée à 10 h puis rouverte à 23 h, l'app synchronise aussitôt, puis chaque jour vers 23 h. Lu dans les sources de WorkManager 2.11.2, non reproduit. | `worker.md` (délai vers 4 h) | `worker/MKCoroutineWorker.kt:40-58` | A08 | — |
| O84 | `InitStatsWorker` n'étend pas `MKCoroutineWorker` : ni reprise ni journal en cas d'exception. Sans contrainte réseau, un démarrage hors ligne ne rattrape rien avant le suivant. | `worker.md` | `worker/InitStatsWorker.kt:35,40` | A08 | — |
| O85 | Commandes maison sans rôle ni état pour TalkBack (case, onglet, étape, pastille). Accessibilité hors v1 selon le pôle 27. | — | `ui/MKCheckbox.kt:33`, `ui/MKSegmentedSelector.kt:49`, `ui/MKStepper.kt:41`, `ui/MKChip.kt:37` | A08 | — |

### A09 — Ressources, manifeste et module app

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O86 | Android 9 (API 28, `minSdk`) : `WRITE_EXTERNAL_STORAGE` est déclarée mais jamais demandée. L'écriture dans Pictures échoue, donc aucun Tab ne peut être partagé (message « Impossible d'enregistrer l'image »). Déduit du code. Demander la permission, ou écrire dans le cache et partager par FileProvider. | — | `app/src/main/AndroidManifest.xml:6`, `repository/PDFRepository.kt:95-99` | A09 | — |
| O87 | Rang du Tab classique : `%1$dth` dans les deux langues. En français on lit « 4th » ; dès la 4ᵉ ligne d'une équipe, un ex æquo peut donner « 1th », « 2th » ou « 3th ». | `ui-strings.md` | `res/values-fr/strings.xml:573`, `res/values/strings.xml:573` | A09 | — |
| O88 | `appicon_foreground` est opaque (WebP sans alpha) et sert de calque `monochrome` : une icône à thème serait un carré uni. L'icône de notification utilise `appicon_round`, même image, donc pastille unie probable. À confirmer sur appareil ; `ic_bell` existe déjà. | — | `res/mipmap-anydpi/appicon.xml:5`, `extension/ContextExtension.kt:40` | A09 | — |
| O89 | Images de circuits rangées dans `drawable/` (densité mdpi) : Android les agrandit au décodage. Sur un écran ×3, une vignette de 422×236 occupe environ 3,6 Mo pour un affichage de 56×36 dp, et un fond de Tab de 700×394 environ 10 Mo. Calculé, non mesuré (cf. AUDIT P7). `drawable-nodpi/` l'évite, comme pour les tournois. | — | `res/drawable/*.png`, `ui/cells/MKTrackCell.kt:102` | A09 | AUDIT P7, #146 (mesures à faire) |
| O90 | Textes du Tab en `sp` dans une page de largeur fixe : l'image partagée dépend de la taille de police du téléphone et peut déborder en grande police. Utiliser `dp`. | — | `res/layout/tab_pdf.xml:81`, `repository/render/TabRenderer.kt:144-145` | A09 | — |
| O91 | War à égalité : couronne et médaille d'argent sont figées dans le gabarit, l'hôte apparaît donc vainqueur. | — | `res/layout/tab_pdf.xml:73,667` | A09 | — |

## 🔵 Améliorations, par thème

### Code mort et données sans lecteur (13)

- Code sans appelant : `shockShare`, `pointsToPosition`, `MainApplication.instance` — `extension/ListExtension.kt:116`, `extension/IntegerExtension.kt:145`, `application/MainApplication.kt:13-19` (A01 ; `code-style.md`, `scope.md` ; suivi AUDIT D37 (`shockShare`))
- Données calculées ou stockées jamais lues : `WarEntity.createdDate`, `TrackStats.shockCount`, `WarPositionConverter` (aucune colonne de ce type) — `database/entities/WarEntity.kt:19`, `extension/ListExtension.kt:71,202`, `database/converters/WarPositionConverter.kt:6` (A01 ; `code-style.md`)
- Champs sans lecteur : `TrackStats.stats`, `TrackStats.shockCount`, `PlayerScoreForTab.shockCount` — `model/local/Stats.kt:315`, `:324` ; `PlayerScore.kt:11` (A02 ; `scope.md` § code mort)
- Code mort : `State.warName`, `warName()`, `hostTag()` (jamais affichés, et `hostTag` prend le premier roster de l'équipe) ; `rosterId` écrit, jamais lu — `screen/addWar/AddWarViewModel.kt:84,117,267,271` (A03 ; `scope.md`)
- Imports inutilisés dans une vingtaine de fichiers d'écran et de ViewModel — `screen/addWar/AddWarScreen.kt:7`, `AddWarViewModel.kt:3,19`, `screen/addTrack/AddTrackScreen.kt:57`, `screen/currentWar/CurrentWarScreen.kt:8-47`, `screen/currentWar/CurrentWarActionsViewModel.kt:3,11`, `screen/debug/DebugViewModel.kt:31-38`, `screen/playerProfile/PlayerProfileScreen.kt:55`, `screen/stats/map/MapDetailScreen.kt:19-40`, `screen/stats/opponent/OpponentDetailScreen.kt:33-64`, `screen/stats/full/StatsFullScreen.kt:14,41,47`, `screen/registry/RegistryScreen.kt:14`, `WarListScreen.kt:5-17`, `TeamProfileScreen.kt:8-15`, `WelcomeScreen.kt:10-25`, `WarDetailsScreen.kt:8-22` (A03, A04, A05, A06 ; `code-style.md`)
- Membres sans lecteur : `StatsType.title`, `StatsType.is24PEnabled`, `State.currentUserId` des Classements — `screen/stats/StatsType.kt:24`, `screen/stats/ranking/StatsRankingViewModel.kt:148` (A05 ; `scope.md`)
- Segment `{season}` de `Statsfull/…` et `Home/WarList/…` transporté mais jamais appliqué ; il n'entre que dans la clé du VM — `screen/RootScreen.kt:220`, `:304`, `:312-316` (A06 ; `scope.md` (code mort))
- Champs sans lecteur : `WelcomeViewModel.State.teamLogo`, `WarDetailsViewModel.State.roster` ; `_state` jamais modifié dans `WarDetailsViewModel` et `PeriodViewModel` — `WelcomeViewModel.kt:56`, `WarDetailsViewModel.kt:44,47`, `PeriodViewModel.kt:82` (A06 ; `scope.md`)
- `withPlayers` et `callToAction` jamais passés ; la KDoc annonce un usage dans l'historique Wars, seul l'Accueil l'utilise — `ui/cells/CurrentWarBanner.kt:37-46` (A07 ; `code-style.md`, `scope.md`)
- `WarScoreView` sans appelant, avec « Pénalités » en dur alors que `R.string.penalties` existe, et des `when (is24p)` toujours vrais — `ui/WarScoreView.kt:37,139,150,169,340` (A08 ; `scope.md`, `ui-strings.md` ; suivi AUDIT D34)
- Paramètres et branches sans usage : `iterations`, `isPlaying`, `onDismiss` (Lottie) ; `errorMessage` et mot de passe (`MKTextField`) ; donc `MKAnimation`, dont c'est le seul usage — `ui/LottieAnimComposable.kt:18-20`, `ui/MKTextField.kt:53,92,123`, `ui/MKAnimation.kt:20` (A08 ; `code-style.md`)
- 7 images jamais référencées : `arrivee`, `check`, `encyclopedie`, `moins`, `plus`, `sort`, `special` — `res/drawable/` (A09 ; `scope.md` (code mort))
- `IS_DEBUG` jamais lu — `app/build.gradle.kts:55,68` (A09 ; `scope.md` (code mort))

### Duplication et littéraux métier (17)

- `Date.format` et `Date.displayedString` identiques — `extension/DateExtension.kt:12,29` (A01 ; `code-style.md` (≥ 2 sites))
- `safeSubList(0, 3)`, seul usage, équivaut à `take(3)` — `extension/ListExtension.kt:27` (A01 ; `code-style.md`)
- Même appel `createRetrofit(Api, baseUrl, timeout)` recopié 7 fois (MKCentral) et 3 fois (Discord) — `datasource/network/MKCentralDataSource.kt:41-95`, `datasource/network/DiscordDataSource.kt:37-57` (A01 ; `code-style.md` (≥ 2 sites))
- Même calcul d'écart de course dans `WarTrack.diffScore` et `WarTrackDetails` — `model/firebase/WarTrack.kt:20` ; `model/local/WarDetails.kt:128-137` (A02 ; `code-style.md` § 2 sites)
- Shocks par war recalculés dans `formStats` au lieu de `totalShocks(userId)` ; `windowTracks` refait `tracks` — `model/local/Stats.kt:165-174`, `:195` (A02 ; `code-style.md` § 2 sites)
- `warScores` trié trois fois par `war.id`, malgré le commentaire « source unique de tri » — `model/local/Stats.kt:39`, `:52`, `:113` (A02 ; `code-style.md`)
- `PenaltyType` : trois sous-classes pour un montant, avec `team` en double de `teamId` ; le VM réécrit 10/15/20 au lieu de lire `amount` — `model/selectors/PenaltySelector.kt:7-10` ; `screen/currentWar/CurrentWarActionsViewModel.kt:104-106` (A02 ; `constantes-metier.md`)
- Taille de line-up `6` répétée (VM l. 294, 339 ; écran l. 279, 280 ; aussi `DiagnosticRepository`) — `screen/addWar/AddWarViewModel.kt:339` (A03 ; `code-style.md`)
- Littéral `12` au lieu de `ScoringConstants.TRACKS_PER_WAR` — `screen/currentWar/CurrentWarScreen.kt:105` (A04 ; constantes-metier)
- Rôle comparé à `0` au lieu de `Role.MEMBER` — `screen/playerProfile/PlayerProfileViewModel.kt:191-198` (A04 ; constantes-metier)
- Mapping `SyncStep` → message recopié à l'identique dans `onMatrix` et `onMatrixEnd` — `screen/debug/DebugViewModel.kt:101-120,136-155` (A04 ; code-style)
- Ligne d'action Debug (Row, texte, séparateur) recopiée une douzaine de fois ; un composable privé suffirait — `screen/debug/DebugScreen.kt:141-468` (A04 ; code-style)
- Sheet « Ajouter un ally » dupliqué avec `TeamProfileScreen` ; cette copie explique l'oubli de remise à zéro — `screen/profile/ProfileScreen.kt:75-99` (A04 ; ui-components)
- `BalanceCard` en double : version partagée et copie privée dans Stats — `ui/stats/MKStatCard.kt:166`, `screen/stats/full/StatsFullScreen.kt:709` (A07, A05 ; `ui-components.md` ; suivi AUDIT D38)
- `updateUserRoster` réécrit la valeur qu'il vient de lire ; seconde lecture de `getPlayers()` dans la même fonction — `usecase/FetchUseCase.kt:215,224-226` (A08 ; `code-style.md`)
- Dégradé par défaut écrit deux fois ; en build debug, la valeur initiale diffère de la valeur émise — `ui/BaseViewModel.kt:38-46,148-156` (A08 ; `code-style.md`)
- Même pastille (fond, bordure, clic) écrite dans trois composants — `ui/MKChip.kt:25-40`, `ui/MKCheckbox.kt:28-34`, `ui/MKHeaderChip.kt:29-35` (A08 ; `ui-components.md`)

### Architecture, état et coût de calcul (9)

- Pagination et plafond de 2 pages dans la data source, censée seulement envelopper Retrofit — `datasource/network/MKCentralDataSource.kt:73-83` (A01 ; `architecture.md`)
- `isSelected` en `var` alors que tous les appelants passent par `copy` — `model/selectors/PenaltySelector.kt:3`, `PlayerSelector.kt:5` (A02)
- Unicité par `cancelAllWorkByTag` + `enqueue` au lieu de `enqueueUniqueWork` — `repository/WorkerRepository.kt:60` (A03 ; `worker.md`)
- `Regex("\\s+")` recréée à chaque appel — `repository/LorenziRepository.kt:189` (A03 ; `code-style.md`)
- Clé du VM d'édition sans `is24p` — `screen/RootScreen.kt:539` (A04 ; viewmodel)
- Lectures DataStore et Room dans `withContext(Default)` ; `opponentTeam` relu pour chaque adversaire du circuit — `screen/stats/full/StatsFullViewModel.kt:198-232`, `screen/stats/map/MapDetailViewModel.kt:199` (A05 ; `viewmodel.md`)
- Premier `mapLatest` des deux fiches sans calcul : la saison peut être résolue dans le `combine` — `screen/stats/map/MapDetailViewModel.kt:90-97`, `screen/stats/opponent/OpponentDetailViewModel.kt:114-121` (A05 ; `code-style.md`)
- Écritures dans la chaîne d'état : restauration de la war en cours, `_range` semé dans `mapLatest` (relance le calcul une fois) — `WelcomeViewModel.kt:100`, `PeriodViewModel.kt:98` (A06 ; `viewmodel-actions.md`)
- Filtre V/N/D recalculé trois fois à chaque recomposition — `WarListScreen.kt:84`, `:143`, `:149` (A06 ; `ui-compose.md` (`remember(key)`))

### Robustesse latente (5)

- `WarPosition` n'est pas `Serializable` alors que `War`, `WarTrack` et `WarDetails` le sont : une sérialisation Java échouerait. Aucun usage actuel, tout passe en `Parcelable` — `model/firebase/WarPosition.kt:11` (A02)
- `PdfRenderer`, page et descripteur fermés à la main, sans `use` : non fermés sur exception — `repository/PDFRepository.kt:103` (A03 ; `kotlin-android.md`)
- `clearPenalties` reconstruit les pénalités hôte avec l'id d'équipe au lieu du rosterId. Masqué car l'écran se ferme aussitôt ; `war.teamHost` lèverait le piège — `screen/currentWar/CurrentWarActionsViewModel.kt:158-168` (A04 ; ui-roster-player)
- Numéro de course par `indexOf(track)` : dépend de l'égalité des courses ; `rowIndex * 2 + i + 1` suffit — `ui/cells/WarSummaryCells.kt:259` (A07)
- Numéros 4 à 6 et 11 absents sans `reserved` ; `teamId` en camelCase parmi des champs en snake_case ; messages Discord et code ami en double entre deux schémas — `mkc_player.proto:8-16,18-36`, `war.proto:25,30`, `mkc_team.proto:53-72` (A08 ; `data-proto-datastore.md`)

### Interface (11)

- Couleur en dur `Color(0x3D000000)` — `screen/addWar/AddWarScreen.kt:283` (A03 ; `ui-components.md`)
- URL d'avatar déjà préfixée passée au composant, qui préfixe lui-même (sans effet visible, `mkcentralUrl` étant idempotent) — `screen/addWar/AddWarViewModel.kt:151` (A03 ; `ui-roster-player.md`)
- `BottomBarInset` réservé aussi dans la variante joueur, sans barre du bas — `WarListScreen.kt:119` (A06 ; `ui-bottom-nav.md`)
- Clic déclaré deux fois, sur la bannière et sur la cellule qu'elle contient — `ui/cells/CurrentWarBanner.kt:63,72` (A07)
- Tuiles voisines sans hauteur commune (`IntrinsicSize.Min`) : un libellé sur 2 lignes décale la rangée — `ui/stats/MKStatCard.kt:187`, `ui/cells/ProfileCells.kt:156`, `ui/cells/WarSummaryCells.kt:285` (A07 ; `ui-cell-layout.md`)
- Histogramme : hauteur figée à 116 dp avec un texte en sp ; en grande police, les barres hautes sont écrasées — `ui/stats/MKDistributionCard.kt:46,53` (A07 ; `ui-cell-layout.md`)
- Bouton ± désactivé : `alpha` placé après fond et bordure, seul le symbole est grisé — `ui/cells/PlayerShockCell.kt:163` (A07)
- `clickable` sans `clip` : l'ondulation déborde des coins arrondis — `ui/cells/WarCell.kt:60`, `ui/cells/CurrentWarCell.kt:61,98`, `ui/cells/PlayerCell.kt:39`, `ui/cells/TeamCell.kt:45`, `ui/cells/PositionCell.kt:29` (A07)
- Place prise masquée par alpha 0, mais toujours cliquable pour TalkBack ; chaîne de modificateurs sur une seule ligne — `ui/cells/PositionCell.kt:29` (A07)
- Couleurs, tailles et polices passées à la main là où un `TextStyles` existe ou manque — `ui/BaseScreen.kt:108-110`, `ui/MKChip.kt:42-51`, `ui/MKStepper.kt:45-51` (A08 ; `ui-components.md`)
- Icône adaptative : premier plan de 48 dp au lieu de 108 dp, identique à l'icône classique ; rendu agrandi et rogné probable — `res/mipmap-*/appicon_foreground.webp` (A09)

### Textes et traductions (10)

- Libellés en dur dans la session Debug, fichier hors de l'exception écrite — `screen/debug/DebugSessionViewModel.kt:36,39,43` (A04 ; ui-strings)
- Compteur d'éclairs écrit de trois façons : ressource « ×n », « × » en dur, « x » en dur — `ui/cells/PlayerShockCell.kt:111`, `ui/cells/WarSummaryCells.kt:308`, `ui/cells/MKTrackCell.kt:135`, `screen/trackDetails/TrackDetailsScreen.kt:136` (A07, A06 ; `ui-strings.md`)
- « ally » non traduit en français dans 4 textes, alors que « Alliés » est utilisé ailleurs — `res/values-fr/strings.xml:56,57,113,371` (A09 ; `ui-strings.md`)
- Fautes en français : « Déconnection », « Equipes », « Cet application », « Il y'a » — `res/values-fr/strings.xml:53,62,64,82` (A09)
- Vouvoiement isolé alors que l'app tutoie : « Êtes-vous sûr ? », « votre roster » — `res/values-fr/strings.xml:101,376` (A09)
- Accord au singulier jamais géré, aucun `<plurals>` : « 1 wars », « Série de 1 victoires / défaites », « 1 courses restantes », « 1ᵉ contributeur » — `res/values-fr/strings.xml:187-193,286,288,406` (A09, A06 ; `ui-strings.md`)
- Match nul noté « T » sur la pastille mais « D » dans le bilan anglais — `res/values/strings.xml:128,564` (A09)
- « Courses won » en anglais, ailleurs « Maps won » ou « Race » ; espace avant « : » et « ? » — `res/values/strings.xml:117,118` (A09)
- Noms de circuits écrits différemment dans leur variante 2 : « Fleur-de-sel », « Bateau Volant », « Mario Bros » — `res/values-fr/strings.xml:438,440,445` (A09)
- Mêmes textes sous plusieurs clés, par exemple 6 pour « Équipe » et 4 pour « Alliés » ; clés mêlant français et anglais — `res/values/strings.xml` (A09)

### 24 joueurs (différé) (2)

- 24p différé : changer le circuit remplace la liste par un seul élément et perd l'intermission. À traiter à la réactivation du 24p — `screen/editTrack/EditTrackScreen.kt:92` (A04 ; stats-calculs)
- 24p différé : toasts de contrôle des scores en français en dur dans le VM — `screen/currentWar/CurrentWarViewModel.kt:141-145` (A04 ; ui-strings, viewmodel)

### Commentaires faux, périmés ou historiques (14)

- `sendDebugNotification`, documentée « réservée au Debug », sert à la notification de synchro ; canal nommé `CHANNEL_ID`, commentaire anglais — `extension/ContextExtension.kt:32-68` (appel : `worker/UpdateDataWorker.kt:32`) (A01 ; `code-style.md`)
- Commentaire périmé : l'avatar des membres est rempli à la synchro — `database/entities/PlayerEntity.kt:23-25` (A01 ; `code-style.md`)
- KDoc du commentaire d'index parlant de « chaque roster/équipe », alors que seuls les rosters sont émis ; renvoi à l'audit D16, absent de l'audit actuel — `extension/ListExtension.kt:148-149`, `extension/StringExtension.kt:33` (A01 ; `code-style.md`)
- Historique des versions v7 à v10 en commentaire — `database/MKDatabase.kt:24-26` (A01 ; `code-style.md`)
- En-têtes décoratifs et historique dans les commentaires (« Vagues 1/2/3 », « bis », « définition historique ») — `model/local/Stats.kt:106-125` (A02 ; `code-style.md` § commentaires)
- Commentaires faux ou à renvoi : « cadre pointillé » (fond plein), « audit B27 », « cf. data-network », « CT-8.3 » — `screen/addWar/AddWarScreen.kt:236`, `AddWarViewModel.kt:406`, `repository/DiagnosticRepository.kt:326`, `MKCentralRepository.kt:43` (A03 ; `code-style.md`)
- Commentaire périmé : « CTA principal (dégradé) », alors que `MKButton` a un style unique — `screen/currentWar/CurrentWarActionsScreen.kt:250` (A04 ; code-style)
- Commentaires faux ou périmés : « Toggle 12 j / 24 j réactif » et « libellés de saison masqués » ; route `Statsfull/{userId}/{kind}` ; tri des pilotes « par score perso moyen décroissant » ; « ne somment donc plus » — `screen/stats/full/StatsFullScreen.kt:116-117`, `screen/stats/StatsType.kt:13`, `screen/stats/map/MapPilotsRankingScreen.kt:14`, `screen/stats/full/StatsFullViewModel.kt:359` (A05 ; `code-style.md`)
- Commentaires tronqués (« : la section indiv… », « //. Filtres ») — `screen/stats/full/StatsFullViewModel.kt:270`, `screen/stats/ranking/StatsRankingViewModel.kt:193` (A05 ; `code-style.md`)
- Commentaires faux : carte de salutation « cliquable (→ profil) », `currentWar` « bannière / CTA » dans Wars — `WelcomeScreen.kt:227`, `WarListViewModel.kt:70` (A06 ; `code-style.md`)
- KDoc « URL déjà préfixée » : le composant doit recevoir le chemin relatif. Sans effet, le préfixe est idempotent — `ui/stats/MKStatCard.kt:98`, `ui/cells/ProfileCells.kt:96` (A07 ; `ui-roster-player.md`)
- Commentaires à reprendre : historique (« repris de l'implémentation historique »), classes CSS (« .role.lead »), « Top/Bot 5→2 » contre « 2→6 » dans la KDoc du même fichier — `ui/cells/WarCell.kt:93`, `ui/cells/ProfileCells.kt:49-53`, `ui/stats/MapStatsSections.kt:11,22` (A07 ; `code-style.md`)
- Commentaire faux : « hors ligne, le repli MKCentral lève ». L'adaptateur réseau renvoie une erreur sans lever ; ce `runCatching` et celui de `getUsers` avalent en revanche l'annulation — `usecase/FetchUseCase.kt:154,200-201`, `api/NetworkResponseCallAdapterFactory.kt:49-51` (A08 ; `code-style.md`)
- Commentaires d'historique ou périmés : « 4 copies divergentes fusionnées » ; worker enfilé « lors de la connexion (`DataStoreRepository`) » ; repli `?:` jamais atteint, joueur et équipe n'étant jamais `null` — `usecase/FetchUseCase.kt:37`, `worker/InitStatsWorker.kt:19-20`, `usecase/CurrentRoleUseCase.kt:16,34-35` (A08 ; `code-style.md`)

### Nommage, visibilité, style (10)

- `const val baseUrl` en minuscules à côté de `REDIRECT_URI` — `api/DiscordApi.kt:16`, `api/MKCentralApi.kt:16`, `api/LorenziApi.kt:12` (A01 ; `code-style.md` (nommage))
- Lignes vides en série, indentation irrégulière — `extension/IntegerExtension.kt:108-111`, `datasource/network/DiscordDataSource.kt:44-51` (A01 ; `code-style.md`)
- `MissingPlayerDiagnostic.kt` ne contient que `MissingPlayer` — `model/local/MissingPlayerDiagnostic.kt:9` (A02 ; `code-style.md` § nommage)
- Noms qualifiés en ligne au lieu d'imports — `screen/stats/full/StatsFullScreen.kt:231,326,576` (A05 ; `code-style.md`)
- Même lecture des alliés à deux endroits ; `run { }` sans effet ; `LazyListScope` en nom qualifié ; `databaseRepository` public — `TeamProfileViewModel.kt:125-128,181-184`, `WelcomeViewModel.kt:110`, `TeamProfileScreen.kt:275,296`, `TrackDetailsViewModel.kt:32` (A06 ; `code-style.md`)
- Visibilité trop large : `WarTeamSide`, `winrateColor`, `displayableTopBottomRows` (aussi hors de `ListExtension.kt`), `currentWar` public et nullable sans besoin, previews publiques — `ui/cells/WarSummaryCells.kt:177`, `ui/stats/MKStatCard.kt:248`, `ui/stats/MKTopBottomStatsCard.kt:46`, `ui/cells/CurrentWarCellViewModel.kt:22`, `ui/cells/PlayerCell.kt:61`, `ui/cells/TeamCell.kt:80` (A07 ; `code-style.md`)
- Noms qualifiés en ligne au lieu d'imports — `ui/stats/MKTopBottomStatsCard.kt:55,59` (A07 ; `code-style.md`)
- Étapes `fetchTeam`, `fetchAllies`, `fetchTeams`, `fetchWars` publiques sans appelant externe ; retour de `fetchTeams` jamais lu — `usecase/FetchUseCase.kt:44-47,271` (A08 ; `code-style.md`)
- Fonction locale `step` dans `syncAll` — `usecase/FetchUseCase.kt:91` (A08 ; `kotlin-style.md`)
- `Log.w` dans la base des workers ; `Context` en paramètre au lieu de receveur — `worker/MKCoroutineWorker.kt:23,32,74` (A08 ; `code-style.md`, `kotlin-android.md`)

### Build, dépendances et configuration (10)

- Réduction des ressources absente en release : `isShrinkResources` n'est pas activé, les images inutilisées partent dans l'APK — `app/build.gradle.kts:50-62` (A09)
- Photos de circuits en PNG, environ 19 Mo ; WebP réduirait nettement l'APK (gain non mesuré) — `res/drawable/` (A09)
- Dépendances déclarées sans import : `kotlinx-serialization-json`, `logging-interceptor`, `moshi-adapters`, `fragment-compose`, `fragment-ktx`, `material`. À retirer une à une, avec un build — `app/build.gradle.kts:91,104,126,134,138,153` (A09 ; `scope.md` (code mort))
- Règles R8 de modèle de projet : Fragment, `onClick` XML, support library, lombok, JNDI… — `app/proguard-rules.pro:18-28,64-76,92-99,152-164` (A09)
- Anciennes couleurs de thème : `statusBarColor` sans effet en edge-to-edge avec `targetSdk` 37 — `res/values/themes.xml:15` (A09)
- Les blocs par nœud n'ont aucun effet : la règle racine accorde déjà tout et se propage. Durcir un seul nœud ne changerait rien tant que les lignes 3-4 restent — `database.rules.json:5-32` (A10)
- `.env`, `*.p12`, `*.p8`, `*.pem`, `*.key`, `secrets.properties` sont interdits en lecture dans `settings.json`, mais pas ignorés par git. Aucun n'est suivi aujourd'hui — `.gitignore:27-29` (A10)
- État local de l'IDE non ignoré : `deploymentTargetSelector.xml` et `deviceManager.xml` sont suivis dans `.idea/` — `.gitignore:3-8` (A10 ; build-gradle)
- `docs/recette/test-data/__pycache__/` fait doublon avec `__pycache__/` — `.gitignore:39,48` (A10)
- Scripts wrapper d'un ancien modèle (en-tête 2015) alors que Gradle est en 9.4.1 : à régénérer par `./gradlew wrapper`. Aucun dysfonctionnement constaté — `gradlew:4`, `gradlew.bat:2` (A10)

## Documentation

Écarts doc ↔ code, dédoublonnés : le code fait foi. Rien n'a été corrigé dans les documents cités.

### TECHNICAL.md (94)

- §2 (l. 68) — modifier : `kotlinx-serialization-json` est déclarée mais jamais importée — `app/build.gradle.kts:153` (A09)
- §3 (l. 114) — modifier : `CurrentWarScreen` n'a plus de `ScoreCard` ni de `TracksGrid` privés ; il utilise `WarScoreCard` et `WarTracksSection` — `screen/currentWar/CurrentWarScreen.kt:98,148` (A04)
- §3 (l. 102) — modifier : `MKBottomSheet` sert aussi à `ProfileScreen` et `DebugScreen` — `screen/profile/ProfileScreen.kt:75`, `screen/debug/DebugScreen.kt:129` (A04)
- §3 (chargement, l. 119) — modifier — les interactions légères posent `loading = false` — `StatsRankingViewModel.kt:277-301` (A05)
- §3 (l. 118) — modifier — `StatsFullViewModel` lit DataStore et Room dans `withContext(Default)`, pas sur le collecteur — `StatsFullViewModel.kt:196-232` (A05)
- §3 État de chargement — modifier — sur l'Accueil, `onSeasonSelected` ne montre jamais le chargement (O55) — `WelcomeViewModel.kt:161` (A06)
- §3 (l. 104) — ajouter — `MKListRow` sert aussi à `CurrentWarActionsScreen` et `DebugScreen` — `ui/cells/MKListRow.kt:46` (A07)
- §5 (graphe `RootScreen`) — supprimer l'enregistrement de `UpdateDataWorker` par `RootScreen` : fait par `MainViewModel` — `activity/MainViewModel.kt:66` (A01, A06)
- §5 (`MainViewModel`) — modifier : `initStats()` part de l'activité, à chaque état avec destination, et enfile aussi la synchro périodique — `activity/MainActivity.kt:92`, `activity/MainViewModel.kt:64-67` (A01)
- §5 (`MainViewModel`) — ajouter : re-connexion anonyme avant le choix de destination — `activity/MainViewModel.kt:43-44` (A01)
- §5 Photos de profil (AddWar) (l. 227) — supprimer — `resolvePlayerAvatars` et `avatarsRequested` n'existent pas ; les photos viennent de `PlayerEntity.avatar` — `screen/addWar/AddWarViewModel.kt:150`. Même mention à corriger l. 233 (A03)
- §5 AddWarScreen (l. 221) — modifier — ordre réel : rôle d'abord, puis roster, war locale, RTDB, équipe, saison ; ajouter `addwar_error_season` à la liste des toasts — `screen/addWar/AddWarViewModel.kt:362-417` (A03)
- §5 Liste des adversaires (l. 223) et `F § 11 Étape 1` — modifier — « la liste reste filtrée au retour » est faux : le retour appelle `resetOpponentSelection`, qui vide `searchQuery` — `screen/addWar/AddWarViewModel.kt:175,185`. À trancher avec O14 (A03)
- §5 Pôle Wars — supprimer — `WarListScreen` ne reçoit pas `onCurrentWar` — `screen/warList/WarListScreen.kt:69-77` (A06)
- §5 Voir par période — modifier — bouton = `MKHeaderChip` dans l'appbar, pas `MKButton` en tête de liste ; route `Home/Period/{kind}` ; `WarPlayersUseCase.withPlayersList`, pas `War.withPlayersList` ; 4 stats par joueur, pas 3 — `WarListScreen.kt:104`, `RootScreen.kt:332`, `PeriodViewModel.kt:128`, `PeriodScreen.kt:179-184` (A06)
- §5 HomeScreen, rôles et avatars — modifier — avatars lus en séquence par `MKCentralRepository.getAvatars`, pas en parallèle par `MKCentralDataSource` — `TeamProfileViewModel.kt:156` (A06)
- §5 (l. 233) — modifier — `ProfileHeaderCard` s'appelle `ProfilePersonCard` — `ui/cells/ProfileCells.kt:100` (A07)
- §5 (`LoginUseCase`) — ajouter : `writePlayer` remplace la ligne Room du joueur, sans `currentWar`, avatar ni rôle Admin — `usecase/LoginUseCase.kt:63-66` (A08)
- §6 Chaînes de conversion — modifier — les modèles firebase n'ont pas de « constructor de parsing » : lecture typée par `getValue`, `var` + défauts ; `Shock` et `WarScore` sont seulement `Serializable`, `WarPosition` seulement `Parcelable` — `model/firebase/War.kt:10`, `Shock.kt:5`, `WarScore.kt:5`, `WarPosition.kt:11` (A02)
- §6 tableau des couches — modifier — « parsing Map manuel (Moshi helpers) » et `Map.toSeason` : même motif — `model/firebase/Season.kt:11` (A02)
- §6 Création de war (l. 305) — modifier — `onTeamSelected` n'appelle pas `mkCentralDataSource.getTeam` : rosters lus dans `TeamEntity.rosters` — `screen/addWar/AddWarViewModel.kt:247` (A03)
- §6 Diagnostic (l. 315) — modifier — `opponents` vient de `DatabaseRepository.opponentTeams(war)`, pas de `War.opponentTeams` — `repository/DiagnosticRepository.kt:317` (A03, A01)
- §7 Structure — modifier — modèles décrits en `val` « immuables » ; tous les champs sont des `var` — `model/firebase/War.kt:11-25`, `WarTrack.kt:11-14` (A02)
- §7, §9.0 — supprimer — `DatastoreWar` et `War(DatastoreWar)` n'existent plus — conversion par `WarProtoMapper`, constructeur restant `model/firebase/War.kt:28` (A02)
- §7 Tournois officiels — supprimer — `DatastoreWar.tournamentId` : le champ passe par `serializers/WarProtoMapper.kt:27,40` (A06)
- §8 — modifier : `pointsToPosition` ne « sert » plus aux moyennes, aucun appelant — `extension/IntegerExtension.kt:145` (A01)
- §8 Constantes — ajouter — `MAX_SHOCKS = 3` — `model/ScoringConstants.kt:8` (A02)
- §8 Constantes — modifier — `TrackDetailsViewModel` n'utilise plus `ScoringConstants` — `model/ScoringConstants.kt:4` (A02)
- §9.0 — modifier — `WarScore` « uniquement en 24p » : l'hôte est aussi écrit en 12p par `War.withTracks` (`extension/WarExtension.kt`) ; retirer `TeamStats`, inexistant (A02)
- §9.1 — modifier — « seul `index` reste un getter » : `maps` aussi — `model/local/WarDetails.kt:123` (A02)
- §9 (l. 529) — modifier — les courses gagnées se comptent par `trackOutcome() > 0`, pas par `displayedDiff` — `ui/cells/WarCellViewModel.kt:50` (A07)
- §9.2 — modifier — `displayedScore` est un getter et gère le 24p, pas un « val figé » 12p — `model/local/WarDetails.kt:40` ; `scores` est trié sur les scores nets, pas bruts — `:62` (A02)
- §9.2 (l. 560) — ajouter : l'annulation est, elle aussi, réservée au créateur — `screen/currentWar/CurrentWarActionsViewModel.kt:171` (A04)
- §9 (l. 546-547, 553-554) — modifier — consommateurs réels : `WarCell`, `CurrentWarCell`, `WarScoreCard` ; `WarScoreView` est sans appelant. `scores` est net des pénalités, pas le tri brut — `ui/cells/WarCell.kt:98,141`, `model/local/WarDetails.kt` (A07)
- §9.4 étape 4 — modifier : retour direct de `Stats`, pas de `flowOf(...)` — `extension/ListExtension.kt:87` (A01)
- §9.4 étape 3 — modifier : en vue joueur 12p, `maps` porte sur toutes les wars, pas sur `warList` — `extension/ListExtension.kt:81` (A01)
- §9.5 — modifier : `withTrackStats` n'a qu'un appelant, sans `userId` (`StatsRankingViewModel.kt:222`) ; `TrackStats.shockCount` n'est lu nulle part — `extension/ListExtension.kt:71,202` (A01)
- §9.5 — supprimer — `MKMapsRankingCell`, inexistant (A02)
- §9.7 — supprimer — `requestedSize`, `playerContribution`, `MKRecentFormCell`, rythme 1ʳᵉ/2ᵉ moitié ; `formStats` n'a qu'un paramètre — `model/local/Stats.kt:141`, `:281` (A02)
- §9.7 — modifier — `currentStreak` : préciser qu'un nul en tête est ignoré — `model/local/Stats.kt:80` (A02)
- §9.8 — modifier — `playerScoreList` n'existe plus ; `trackPlayed/Won/Tie/Loss` partent de `ranList` (course courue, pas « war contient userId ») — `model/local/Stats.kt:349-353` (A02)
- §9 (l. 707) — modifier — `displayableTopBottomRows` porte sur `List<Pair<Int, Int>>` et filtre `n == 6`, pas un libellé — `ui/stats/MKTopBottomStatsCard.kt:46-48` (A07)
- (l. 725) — modifier : « `CurrentWarScreen` son propre `ScoreCard` » est faux — `screen/currentWar/CurrentWarScreen.kt:98` (A04, A07)
- §9.9 Nav onOpponent — modifier — la route porte aussi `{kind}` : `Opponent/{id}/null/all/all` — `RootScreen.kt:473` (A06)
- §9 (l. 721) — supprimer — `WarDashboardCard`, `WarEyebrow`, `WarTeamCrest` n'existent plus : `StatCard`, `Eyebrow`, `TeamCrest` — `ui/cells/WarSummaryCells.kt:85,184,251` (A07)
- §9 (l. 727) — modifier — `CurrentWarScreen.TrackCard` n'existe plus : la grille passe par `WarTracksSection` — `ui/cells/WarSummaryCells.kt:260` (A07)
- §9.9 étape 1 — modifier : le repli `getUsers` associe aussi à Room ; un joueur absent de Room reste `null` — `usecase/WarPlayersUseCase.kt:53-58` (A08)
- §9.9 — ajouter : joueurs non résolus fondus en une seule ligne — `usecase/WarPlayersUseCase.kt:68-80` (A08)
- §9.10 — modifier : `InitStatsWorker` n'est pas enfilé par `DataStoreRepository` ; délai de synchro toujours < 24 h, pas « 18-28h » — `activity/MainViewModel.kt:64-67`, `worker/MKCoroutineWorker.kt:40` (A01, A08)
- §9.11 — modifier — `Factory.create(userId, showTabs, initialKindFilter)` ; route `Statsfull/{userId}/{season}/{kind}` — `StatsFullViewModel.kt:71-75` (A05)
- §9.11 — modifier — `contributors` : membres = non alliés (`isAlly`), part = points du joueur ÷ points de l'équipe sur ses seules wars entières — `StatsFullViewModel.kt:335-337,358-366` (A05)
- §9.11 — supprimer — « invaincu → Records » et « Saisons masquées » : pas d'« invaincu » dans le code, sélecteur de saison présent — `StatsFullScreen.kt:158-164,544-554` (A05)
- §9.12 — modifier : pilotes triés par position moyenne croissante, pas par score personnel — `extension/ListExtension.kt:239` (A01, A05)
- §9.12 (classements complets) — modifier — « même VM que la fiche, mêmes données / mode / tri » est faux : la clé porte un suffixe et le VM vit sur une autre entrée de navigation — `RootScreen.kt:185-215`, `:602-615` (A05)
- §9.12 — modifier — cellules des classements en blanc, pas en noir (idem §9.11 « Classements passent noir ») — `OpponentTracksRankingScreen.kt:42`, `StatsRankingScreen.kt:145` (A05, A07)
- §9.12 — modifier — pilotes et baggeurs utilisent `flopExcludingTop()`, pas `takeLast(3).reversed()` — `MapDetailScreen.kt:135,144`, `OpponentDetailScreen.kt:167,176` (A05)
- §9.12 — modifier — routes et Factory des fiches : ajouter `{kind}` / `kindFilter` — `OpponentDetailViewModel.kt:64-69`, `MapDetailViewModel.kt:59-64` (A05)
- §9.12 « Écarts documentés » — supprimer — `BaseScreen` a une flèche de retour, câblée ici — `MapDetailScreen.kt:60` (A05)
- §9.12 — ajouter — les fiches n'appliquent pas `forRoster` (si O42 n'est pas corrigé) — `MapDetailViewModel.kt:105-107` (A05)
- §9 (l. 823) — modifier — `PlayerMapsRankingScreen` et `PlayerOpponentsRankingScreen` n'utilisent que `RankingFrame`, comme `StatsRankingScreen` ; `RankingListScreen` sert aux 6 écrans `Map*` / `Opponent*` — `ui/stats/RankingListScreen.kt:25,40` (A07)
- §11 FirebaseRepository — ajouter — `updateUserRole` manque au tableau et à la liste des écritures attendues — `repository/FirebaseRepository.kt:210` (A03)
- §11 FirebaseRepository — ajouter — `getUsers` renvoie une liste vide sur échec, contrairement à `getWars`, `getAllies`, `getSeasons` — `repository/FirebaseRepository.kt:160` (A03)
- §11 SeasonRepository et `AllyRepository` — modifier — « `false` sans équipe courante » ne se produit pas : `mkcTeam` émet toujours une équipe (id 0 si le proto est vide) — `repository/AllyRepository.kt:35`, `DataStoreRepository.kt:198` (A03)
- §11 SeasonRepository — modifier — l'hydratation à la connexion passe par `fetchData`, pas par `SignupViewModel` ; seuls appelants : `usecase/FetchUseCase.kt:128`, `worker/InitStatsWorker.kt:46` (A03, A08)
- §11 WorkerRepository — ajouter — `launchUpdateDataNow()` (décrit seulement au § 14) — `repository/WorkerRepository.kt:64` (A03)
- §11 — ajouter — pas d'entrée pour `DatabaseRepository`, ni de renvoi vers `TournamentRepository`, `TranslationRepository` (§ 7) et `DiagnosticRepository` (§ 6, § 13) (A03)
- (l. 936) — modifier : la validation libère les joueurs par `releaseCurrentWar`, pas par `updatePlayerCurrentWar` — `screen/currentWar/CurrentWarViewModel.kt:177` (A04)
- §11, §13 — modifier — la chaîne de login est dans `LoginUseCase`, plus dans `SignupViewModel` — `SignupViewModel.kt:88` (A05)
- §11 SeasonRepository — modifier — `seasonFilterRepository.select` → `seasonRepository.select` — `TeamProfileViewModel.kt:217` (A06)
- §11 (l. 931) — supprimer — `log(message, type)` vers `debug/…` n'existe plus dans `FirebaseRepository` ; T§19 (l. 1190) : préciser que le nœud `debug` n'est plus utilisé par l'app — `database.rules.json:29-32` (A10, A03)
- §12 (HLorenzi) — supprimer « pas de data source dédiée » : elle existe — `datasource/network/LorenziDataSource.kt:27` (A01, A02, A03)
- §12 NetworkResponse — supprimer — `errorResponse` n'existe pas — `model/network/NetworkResponse.kt:8` (A02)
- §13 manageTransferts (l. 1062) — modifier — préciser qu'un partant garde son rôle dans `newAllies` et qu'il est aussi écrit dans `users/{nouvelle équipe}` — `repository/DiagnosticRepository.kt:447-454` (A03)
- §13 — supprimer « implémente `CoroutineScope` (audit C12) » : ce n'est plus le cas — `usecase/FetchUseCase.kt:64-70` (A08)
- §13 — supprimer « la chaîne de synchro est recopiée dans … (audit D26) » : tous les appelants passent par `fetchData` — `screen/playerProfile/PlayerProfileViewModel.kt:220`, `usecase/LoginUseCase.kt:54` (A08)
- §13 — supprimer « `manageTransferts()` reste un `Flow` (audit C9) » : contredit par le même §, la fonction est `suspend` — `repository/DiagnosticRepository.kt:439` (A08, A03)
- §13 « Garantie sur le cache local » — modifier : fausse pour les alliés et les saisons — `usecase/FetchUseCase.kt:180-183,210,230`, `repository/SeasonRepository.kt:58-64` (A08)
- §13 (extrait de code) — modifier « cache intact si lecture null » : `fetchTeam` a déjà vidé les alliés — `usecase/FetchUseCase.kt:181,210` (A08)
- §13 (`fetchTeams`) — ajouter : une page 2 à N en échec retire ses équipes du cache jusqu'à la synchro suivante — `usecase/FetchUseCase.kt:247-257` (A08)
- §14 — modifier « vise ~4 h » : l'heure peut dériver (O83) — `worker/MKCoroutineWorker.kt:40-58` (A08)
- §15 (l. 1088) — modifier — `write` est `suspend` et renvoie `Uri?`, pas `Flow<Uri?>` ; `PlayerScoreForTab` a aussi `trackPlayed` et `totalTracks` — `repository/PDFRepository.kt:62` (A03, A09)
- §15 (l. 1094) — modifier : le rang en texte est « Nth » dans les deux langues, et il s'applique aussi aux rangs 1 à 3 à partir de la 4ᵉ ligne d'une équipe — `repository/render/TabRenderer.kt:108-118`, `res/values-fr/strings.xml:573` (A09)
- (l. 1132-1136) — modifier : numéros de ligne périmés ; `ProfileScreen.kt:69`, `DebugScreen.kt:63` et `:77`, `PlayerProfileScreen.kt:100-101`. Retirer les numéros éviterait la dérive (A04)
- Gestion des States — modifier — `playerSearch` est ligne 82, pas 78 — `TeamProfileScreen.kt:82` (A06)
- §17 (l. 1147) — ajouter les outils réservés au build debug : vider l'équipe, armer le vidage au démarrage de war, supprimer un joueur de Room, invalider le token — `screen/debug/DebugScreen.kt:371-468`, `screen/debug/DebugViewModel.kt:163-194` (A04)
- §18 (l. 1157) — modifier : « sans règles de templates » est faux, il en reste — `app/proguard-rules.pro:18-28,64-76,92-99,152-164` (A09)
- §18 (l. 1162) — supprimer « Room » des éléments conservés : aucune règle Room dans le fichier — `app/proguard-rules.pro` (A09)
- §18 (l. 1160) — modifier : `IS_DEBUG` n'est lu nulle part, le code utilise `BuildConfig.DEBUG` — `app/build.gradle.kts:55,68` (A09)
- §18 (l. 1163) — ajouter : `WRITE_EXTERNAL_STORAGE` est déclarée mais jamais demandée à l'exécution — `app/src/main/AndroidManifest.xml:6` (A09)
- §18 « Prérequis de build » (l. 1167) — modifier — « build impossible sinon » est faux pour le script : fichier absent toléré, identifiants Discord vides par défaut. Seul `sdk.dir` peut bloquer, sauf SDK fourni par `ANDROID_HOME` ; sans identifiants, le build passe mais la connexion Discord ne peut pas marcher — `app/build.gradle.kts:15-18,32-33`. Déduit du script, non essayé (A10, A09)
- §18 « Protobuf » (l. 1164) — modifier — le choix de `protoc` est dans `app/build.gradle.kts`, pas dans le `build.gradle.kts` racine — `app/build.gradle.kts:160-168` (A10)
- §19 (l. 1192) — modifier — `client_id`, `redirect_uri` et scopes ne sont plus en dur dans `SignupScreen` — `SignupScreen.kt:96` (A05, A01, A09)
- §19 (l. 1190) — modifier — `firebase deploy --only database` ne suffit pas : aucun `.firebaserc` suivi, il faut `--project <id>` (base de test et production sont distinctes) — `firebase.json:1-5` (A10)
- Renvois morts vers l'audit — supprimer : B27 (l. 315), G5 (l. 331), B39 (l. 938), C9 (l. 1032) (docs)

### FUNCTIONAL.md (19)

- §5 Wars amicales et officielles — modifier — « voir tout » reprend le filtre : vrai en vue Moi, faux en vue Équipe — `screen/home/HomeScreen.kt:145` (A06)
- §5 Momentum — modifier — la couleur de la courbe suit l'écart de winrate à la moyenne, pas la pente du score — `screen/welcome/WelcomeScreen.kt:297` (A06)
- §5 Derniers résultats — modifier — en vue Moi, seules les wars jouées **en entier** apparaissent, pas toutes celles « auxquelles tu as participé » — `screen/welcome/WelcomeViewModel.kt:137`, `screen/warList/WarListViewModel.kt:128` (A06)
- §6 — ajouter — « + » réservé aux Admins et Leaders (dit seulement au §15) — `screen/warList/WarListScreen.kt:93` (A06)
- §6 Voir par période — ajouter — 12p seulement ; une war jouée en partie compte dans les wars et le score moyen — `screen/warList/period/PeriodViewModel.kt:114`, `:129` (A06)
- §6 (l. 219) — modifier le code ou la doc — éclairs annoncés « ×n » : le détail de course et le classement joueurs affichent « xn » — `screen/trackDetails/TrackDetailsScreen.kt:136`, `ui/cells/WarSummaryCells.kt:308` (A07)
- §7, §12 — modifier — l'évolution compare à toutes les wars **de la saison sélectionnée**, pas à la « moyenne de toujours » — `StatsFullViewModel.kt:183,244-250`, `Stats.kt:204` (A05)
- §7 — supprimer — « Mode 24 joueurs : quand tes wars mélangent… » : les wars 24p sont exclues — `StatsFullViewModel.kt:207` (A05)
- §8 — ajouter — tris winrate et score : entrées sous 3 occurrences masquées, comme en §7 ; filtre Amicaux / Officiels — `StatsRankingViewModel.kt:364` (A05)
- §9 et §15 — modifier « tes données locales sont conservées » en cas d'échec : faux pour les alliés tant que R14 n'est pas corrigé — `usecase/FetchUseCase.kt:181,210` (A08)
- §11 Étape 2 — modifier — « Retirer un joueur te ramène en arrière » : impossible, le Récap n'a pas de ligne joueur cliquable et « Précédent » vide la sélection — `screen/addWar/AddWarScreen.kt:369`, `AddWarViewModel.kt:207` (A03)
- §11 Étape 3 — modifier ou corriger le code — hors ligne, aucun message : le contrôle de rôle échoue avant celui du réseau — `screen/addWar/AddWarViewModel.kt:364` (A03)
- §12 Les séries — modifier — « Un match nul remet le compteur à zéro » : faux pour un nul en tête, ignoré — `model/local/Stats.kt:80` (A02)
- §12 Les séries — supprimer — « Invaincu depuis » : aucun calcul dans `Stats` ni libellé dans les écrans — `model/local/Stats.kt:45-58` (A02, A05)
- §12 Wars jouées — supprimer — l'« écart connu, audit B47 » : `MapStats` ne compte que les courses courues — `model/local/Stats.kt:349` ; B47 n'est plus décrit dans l'audit (A02)
- §12 (éclairs) — modifier — le pôle Stats n'affiche aucune évolution des éclairs — `StatsFullScreen.kt:442` (A05)
- Renvoi mort — supprimer : « audit B47 » (l. 419) (docs)
- §15 Fonctionnement sans connexion — modifier — le pôle Wars et l'onglet Équipe ne s'affichent pas depuis les données locales (R12 et O53) — `screen/warList/WarListViewModel.kt:102`, `screen/teamProfile/TeamProfileViewModel.kt:129-132` (A06)
- FAQ — ajouter : l'adversaire inconnu et « 6v6 Squad » sont absents de Classements › Adversaires (si le comportement est confirmé) — `extension/ListExtension.kt:158` (A01)

### AUDIT.md (16)

- En-tête — modifier : la review liste désormais R et O ; retirer les renvois à B43-B44 et B46-B48, non décrits dans l'audit (docs)
- A2 (l. 32) — modifier — distinguer les bases : sur la base de test, règles et auth anonyme sont constatées OK (cahier l. 3403-3404) ; l'état de la production reste à vérifier en console. Ajouter que des droits par équipe imposent de retirer l'accès à la racine — `database.rules.json:3-4` (A10)
- A2 (l. 32) et tableau de prévention (l. 127) — modifier — `build-release-securite.md` est cité comme prévention alors qu'il ne dit rien des règles RTDB et ne couvre pas ces fichiers — `.claude/rules/build-release-securite.md:4-18` (A10)
- §2 B29 — supprimer (et §8 lot 1, §9 « Branches d'état ») : le splash est relâché dans la branche `needUpdate` — `activity/MainActivity.kt:72` (A01)
- §2 B11 — modifier : l'item « niveau équipe » n'est plus émis depuis #412 — `extension/ListExtension.kt:156-161` (A01, A05)
- §2 B35 — modifier la référence de lignes (233-260 → 182-206) — `extension/ListExtension.kt:182` (A01)
- §4.2 D37 — modifier la référence (165 → 116) ; toujours sans appelant — `extension/ListExtension.kt:116` (A01)
- D15 — supprimer : `withPlayersList` utilise déjà `flatMap` / `groupBy` — `usecase/WarPlayersUseCase.kt:69-80` (A08)
- D38 — modifier — lignes périmées : copie privée en `StatsFullScreen.kt:709`, version publique en `MKStatCard.kt:166`. Doublon toujours présent (A07, A05)
- D34 — modifier : 366 lignes, pas 453 — `ui/WarScoreView.kt` (A08)
- D39 — supprimer : `winrate_placeholder` n'existe plus dans les deux fichiers (A09)
- D26 — supprimer (§ 4.4, §8 lot 1, §9) : tous les appelants passent par `fetchData` — `usecase/FetchUseCase.kt:37`, `screen/playerProfile/PlayerProfileViewModel.kt:220`. Seul le mapping étape → libellé reste recopié dans `DebugViewModel.kt:101-120,136-155` (🔵) (A08, A04, A05)
- C12 — supprimer : plus aucune classe n'implémente `CoroutineScope` — `usecase/FetchUseCase.kt:64` (A08, A05)
- Entrées D24 et G1 — supprimer : marquées `[x]`, alors que la convention supprime une entrée traitée ; G1 figure encore au lot 4 (docs)
- §8 et §9 — supprimer les renvois à des entrées absentes : B46-B49, P5, puis les entrées retirées ci-dessus (docs)
- Ajouter — aucune entrée ouverte ne couvre R1 à R16 hors R3 et R16, ni les 🟠 (P7 ne couvre qu'en partie O89) ; décision et issues à la main de l'utilisateur

### CLAUDE.md (2)

- `CLAUDE.md` § Build (l. 23) — modifier — même affirmation : « Échoue sans `local.properties` » — `app/build.gradle.kts:15-18` (A10)
- `CLAUDE.md` § Layout (l. 14-17) — ajouter — `activity/`, `api/`, `application/`, `serializers/` et `model/selectors/` existent et ne sont pas cités. Fichier au plafond de 40 lignes : compléter les lignes existantes (A10)

À ne pas modifier : FUNCTIONAL §9 (Alliés) annonce la remise à zéro de la recherche à chaque ouverture ; c'est le code qui est en tort (O31).

## Cahier de tests

`docs/recette/CAHIER_TESTS.md`. Aucun cas n'a été exécuté.

**Non vérifiés** : pôle 24 (parcours de bout en bout) lu par aucune zone ; annexes 28-32 consultées seulement pour quelques résultats ; pôle 0 lu pour l'inventaire seul ; `ATTENDUS.md` non lu, donc valeurs chiffrées non contrôlées. Lecture partielle (étapes et attendus) : pôles 18 et 26. Le cahier annonce 411 cas, 414 titres `### CT-` sont présents.

### Couverture manquante (63)

Pôle 2

- Mise à jour requise + ouverture du lien `?code=…` : le blocage doit tenir — `activity/MainActivity.kt:71-99` (A01)

Pôle 3

- Lien `?code=…` ouvert en étant déjà connecté : rester sur l'Accueil (CT-3.18 ne couvre que l'état déconnecté) — `activity/MainViewModel.kt:58-62` (A01)
- Recréation de l'activité (thème, langue) après un retour OAuth : pas de retour à l'inscription — `activity/MainActivity.kt:66` (A01)
- Déconnexion ou entrée en matrice moins de 5 s après avoir affiché des wars : pas de crash — `extension/MKCTeamExtension.kt:14` (A01)
- Inscription avec synchro en échec après identification du joueur — `SignupViewModel.kt:88` (A05)
- Après connexion : avatar et rôle Admin du joueur courant corrects dans les listes issues de Room, sans rafraîchir — `usecase/LoginUseCase.kt:63-66` (A08)
- Joueur inscrit dans deux rosters mkworld de la même équipe : nœud `users/` créé à la connexion — `usecase/LoginUseCase.kt:58` (A08)

Pôle 4

- Profil encore affiché après un rafraîchissement en échec ; CT-4.14 ne vérifie que la fermeture du dialogue — `screen/playerProfile/PlayerProfileViewModel.kt:240` (A04)
- Matrice avec un joueur sans roster mkworld : identité d'origine conservée ; CT-4.12 ne teste qu'un id inexistant — `screen/debug/DebugViewModel.kt:89-99` (A04)
- Sortie de matrice avec `debug_player_id` vide — `screen/debug/DebugViewModel.kt:134` (A04)
- MKCentral joignable mais RTDB refusée ou muette pendant la synchro : alliés, rôle Admin et engagements conservés. En mode avion (CT-4.8, 4.14, 4.17), la synchro s'arrête en général au joueur, avant toute purge — `usecase/FetchUseCase.kt:96-99,154,181,210` (A08)
- Un allié dont la fiche MKCentral échoue reste dans la liste — `usecase/FetchUseCase.kt:230` (A08)
- Deux synchros simultanées (« Lancer la synchro (worker) » puis « Rafraîchir ») : `newAllies/` inchangé — `usecase/FetchUseCase.kt:211-226` (A08)
- Worker en échec ou utilisateur déconnecté : pas de notification « Données mises à jour » — `worker/UpdateDataWorker.kt:27-32` (A08)
- App rouverte plusieurs fois avant la première synchro automatique : elle reste vers 4 h — `worker/MKCoroutineWorker.kt:40-58` (A08)
- Deux rosters avec chacun une war en cours, puis synchro : alliés engagés rétablis dans les deux — `usecase/FetchUseCase.kt:131-133` (A08)

Pôle 6

- War dont la **dernière** est un nul : bandeau de série de l'Accueil (seul CT-25.13 le décrit, en S3, sans relever l'Accueil) — `model/local/Stats.kt:80` (A02)
- Accueil le jour d'une nouvelle saison : pas de message de bienvenue — `WelcomeScreen.kt:178` (A06)
- « Voir tout » en vue Équipe avec « Officiels » seul — `HomeScreen.kt:145` (A06)

Pôle 7

- Changement d'équipe puis synchro interrompue avant les wars : liste des wars sans crash — `extension/MKCTeamExtension.kt:14` (A01)
- Pôle Wars après un démarrage à froid hors ligne : CT-2.4 ne vérifie que l'Accueil, CT-12.5 garde l'app ouverte — `screen/warList/WarListViewModel.kt:102` (A06)
- « Voir par période » le jour même d'une nouvelle saison — `PeriodViewModel.kt:93-97` (A06)
- Joueur remplacé dans « Voir par période » : score moyen et participation attendus (CT-7.24 renvoie la question en commentaire) — `PeriodViewModel.kt:129` (A06)
- Équipe sans logo ou hors ligne : fond de l'écusson de la carte de score (CT-20.7 ne parcourt pas le détail de war) — `ui/cells/TeamCrest.kt:23` (A07)

Pôle 8

- AddWar : mise en arrière-plan de plus de 5 s aux étapes Joueurs et Récap, puis retour — `screen/addWar/AddWarViewModel.kt:142` (A03)
- AddWar : synchro automatique (écriture Room) pendant l'assistant — `screen/addWar/AddWarViewModel.kt:125`. CT-8.4 ne la provoque pas (A03)

Pôle 9

- Fin de war reçue pendant que l'utilisateur est sur un écran enfant (course, Actions, saisie) ; CT-9.1 ne couvre que l'écran « WAR EN COURS » — `screen/currentWar/CurrentWarScreen.kt:75` (A04)

Pôle 10

- Annulation puis remplacement hors ligne : état Room / RTDB et délai de retour — `screen/currentWar/CurrentWarActionsViewModel.kt:137-183` (A04)

Pôle 11

- AddTrack : mise en arrière-plan de plus de 5 s après 3 positions sur 6, puis fin de saisie — `screen/addTrack/AddTrackViewModel.kt:118`. CT-11.11 ne couvre que le process tué (A03)
- AddTrack : double appui rapide sur une même place, et sur la dernière place — `screen/addTrack/AddTrackViewModel.kt:235` (A03)
- AddTrack : recherche sans accent (« ile choco ») — `screen/addTrack/AddTrackViewModel.kt:131` (A03)
- Édition de course ou sélection de pénalité conservée après plus de 5 s en arrière-plan ; CT-13.11 ne couvre que le Tab — `screen/editTrack/EditTrackViewModel.kt:69-89` (A04)
- Butées du résumé : bouton « − » grisé à 0 éclair — `ui/cells/PlayerShockCell.kt:82` (A07)

Pôle 13

- Tab classique sur Android 9 : enregistrement et partage. CT-2.7 prévoit cet appareil, mais le test de fumée ne contient que la génération HLorenzi (CT-13.6), qui n'écrit rien — `repository/PDFRepository.kt:95-99` (A09)
- Tab classique en français et en anglais : ordinal du rang, et 4 ex æquo dans une même équipe — `repository/render/TabRenderer.kt:118` (A09)
- Tab classique d'une war à égalité : couronne affichée d'un seul côté — `res/layout/tab_pdf.xml:73` (A09)
- Tab classique avec une grande police système — `res/layout/tab_pdf.xml:81` (A09)

Pôle 14

- Score moyen par manche proche de l'équilibre (41,x) : l'écart affiché « 0 » contredit l'écart moyen par war — `model/local/Stats.kt:159`, `:354` (A02)
- Re-sélectionner la saison déjà choisie (Stats, Classements) : le chargement doit se terminer — `StatsFullViewModel.kt:159`, `StatsRankingViewModel.kt:260` (A05)

Pôle 15

- Fiche Adversaire en « Joueur » › « Classement entier » : mode et tri conservés — `RootScreen.kt:178,185` (A05)
- Classement entier des circuits contre un adversaire, tris Winrate et Position : seuil de 3 courses (CT-15.24 ne couvre que le pôle Stats) — `OpponentDetailViewModel.kt:214` (A05)
- Curseur à 5, changer de saison, puis changer de tri : le curseur doit rester à 1 — `StatsRankingViewModel.kt:196-200,289` (A05)
- Multi-roster désactivé (équipe 2601) : totaux de la fiche = totaux du classement (CT-25.35 ne lit que Accueil et Stats) (A05)
- Fiche Adversaire « Joueur » avec une war partielle : éclairs / war — `OpponentDetailViewModel.kt:164-166` (A05)
- Recherche sans accent dans Classements › Circuits (« ile » pour « Île Choco 1 ») — `StatsRankingViewModel.kt:361` (A05)
- Cartes « Top / Bot équipe » et « adversaire » : ligne Top 6 absente, lignes à 0 masquées, carte absente en vue Joueur. Aucun cas trouvé par recherche — `ui/stats/MKTopBottomStatsCard.kt:46-52` (A07)

Pôle 16

- Annuaire : glisser d'un onglet à l'autre ; retour d'un profil joueur après plus de 5 s — `RegistryScreen.kt:70`, `RegistryViewModel.kt:70` (A05)

Pôle 17

- Profil › Joueur d'un joueur sans compte Discord relu du DataStore : pas de ligne Discord vide — `model/network/mkcentral/MKCPlayer.kt:24` (A02)
- Debug : transferts avec lecture RTDB en échec ; migration des wars officielles quand un roster est illisible ; war de test alors qu'une war est en cours — `repository/DiagnosticRepository.kt:439,333,363` (A03)
- Fiche d'un autre joueur ouverte hors ligne — `screen/playerProfile/PlayerProfileViewModel.kt:96` (A04)
- « Debug / Matrice » toujours visible après passage en arrière-plan ; à ajouter à CT-17.23 — `screen/playerProfile/PlayerProfileViewModel.kt:137-162,206` (A04)
- Bascule de rôle hors ligne — `screen/playerProfile/PlayerProfileViewModel.kt:188-190` (A04)
- Onglet Équipe hors ligne, et fiche équipe publique quand MKCentral ne répond pas — `screen/teamProfile/TeamProfileViewModel.kt:118-133` (A06)

Pôle 18

- War créée entre 23:59 et 00:01 au changement de saison : rattachée à une saison — `extension/ListExtension.kt:296` (A01)
- Saisons : deux « Démarrer la saison » le même jour — `repository/SeasonRepository.kt:83` (A03)

Pôle 19

- Accueil et fiche équipe rouverts après plus de 5 s ailleurs : contenu et défilement conservés (CT-19.7 ne teste que le détail de war) — `extension/FlowExtension.kt`, `WelcomeViewModel.kt:156` (A06)
- Retour à l'Accueil depuis la war en cours : vue et filtres conservés — `RootScreen.kt:406-411` (A06)
- Double appui rapide sur la flèche de retour — `RootScreen.kt:459` (A06)

Pôle 20

- Icône de l'app (dont icônes à thème, Android 13+) et icône de notification dans la barre d'état — `res/mipmap-anydpi/appicon.xml:5` (A09)
- Singulier dans les libellés comptés : 1 war, 1 course restante, série de 1 — `res/values-fr/strings.xml:187` (A09)

Pôle 22

- Pseudo dont un mot commence par un emoji : initiales du médaillon (CT-22.1 vérifie le pseudo, pas les initiales) — `ui/stats/MKPodiumCell.kt:149` (A07)

Pôle 23

- compte anonyme sans équipe qui lit puis écrit `wars/{autre équipe}`, `users/{équipe}/{id}/role` et `seasons/{équipe}`. Aujourd'hui **autorisé** ; à écrire avec le durcissement, attendu 401, sur la base de test — `database.rules.json:3-24` (A10)
- nœud inconnu en écriture authentifiée, accepté par la règle racine — `database.rules.json:4` (A10)

### Cas à modifier (79)

- CT-2.6 : attend une migration Room « sans perte », alors qu'elle est destructive (AUDIT C1) ; attendre plutôt une resynchronisation complète (A09)
- CT-3.5 : bloqué en recette, alors que le code fait échouer ce parcours (R4). Séparer « sans avatar » et « sans `global_name` », et ajouter une variante sans compte réel — `model/network/discord/DiscordUser.kt:11` (A02)
- CT-3.10 : exiger la sélection d'une position pour le joueur **reconnecté**, dès l'étape 5 et sans rafraîchir. Le « OK » (l. 3085) dit lui-même que la reconnexion réelle ne portait pas sur un joueur de la war ; le bug est encore listé (l. 3488) — `usecase/LoginUseCase.kt:63-66` (A08)
- CT-4.9 : l'étape 7 (mode avion) ne prouve pas « échec de lecture : listes intactes », la synchro s'arrêtant avant — `usecase/FetchUseCase.kt:96-99` (A08)
- CT-4.13 : ajouter le prérequis `debug_player_id` renseigné, sans quoi « Sortir de la matrice » est sans effet — `screen/debug/DebugViewModel.kt:134` (A04)
- CT-4.19 : ajouter la réouverture de l'app entre l'enfilage et l'exécution — `worker/MKCoroutineWorker.kt:57` (A08)
- CT-6.2 : A1 ne peut pas recevoir la war en 15 s sans action. Room n'est alimentée que par la synchro (`usecase/FetchUseCase.kt:274`) ou par l'appareil qui valide ; ajouter « Rafraîchir les données » (A06)
- CT-6.5 : l'Accueil n'affiche pas de position dans la forme, seulement l'écart de winrate — `WelcomeScreen.kt:326` (A06)
- CT-6.8, 6.11, 6.18, 6.19, 6.20 : le bilan V-N-D n'est pas affiché sur l'Accueil ; vérifier le winrate, ou lire le bilan dans Stats — `WelcomeScreen.kt:391-409` (A06)
- CT-6.10 : avec 3 wars, l'app affiche « ↗ +0 % » en vert — `WelcomeScreen.kt:326-332` (A06)
- CT-6.14 : « Un nul en tête de série masque le bandeau » est faux, la série précédente reste affichée ; le renvoi à CT-6.19 ne le montre pas — `model/local/Stats.kt:80`, `screen/welcome/WelcomeScreen.kt:172` (A02)
- CT-6.14 : libellé réel « Série de 1 défaites » — `res/values-fr/strings.xml:188` (A06)
- CT-6.17 : préciser l'état attendu (message de bienvenue, ou message dédié si corrigé) ; la valeur absente est « - », pas « — » — `WelcomeScreen.kt:396` (A06)
- CT-7.7 : l'annulation passe par Accueil › bannière › actions, pas par l'onglet Wars (A06)
- CT-7.12 : les noms sont en majuscules, « LARII (4) » — `ui/cells/WarSummaryCells.kt` (`WarPlayerRankingCard`) (A06)
- CT-7.14 — les tuiles ne portent pas « Course 1 » à « Course 12 » : elles montrent circuit, tag, score et écart. Compter par clic ; titre réel « Courses jouées · 12 », sans deux-points — `ui/cells/MKTrackCell.kt:107-155`, `ui/cells/WarSummaryCells.kt:251` (A07)
- CT-7.20 : bloquer `mkcentral.com`, pas `mkcentral.net` — `api/MKCentralApi.kt:16` (A06)
- CT-8.2 — un appareil hors ligne n'atteint pas le toast attendu ; garder l'attendu si le code est corrigé — `AddWarViewModel.kt:364` (A03)
- CT-8.3 — l'attendu (« équipe introuvable », aucune war) contredit le code actuel : la garde `team == null` n'est jamais vraie — `AddWarViewModel.kt:409` (A03)
- CT-8.4 — l'app n'écoute pas `users/` et ne filtre pas sur `currentWar` : un `PATCH` seul ne change rien. Provoquer une synchro, et décider si un joueur engagé doit être masqué — `AddWarViewModel.kt:135` (A03)
- CT-8.5 — pas de bouton « Suivant » dans AddWar : passage automatique — `AddWarViewModel.kt:297,341` (A03)
- CT-8.7 — attendus non tenus : recherche sensible aux accents, aucun message « Aucun résultat » — `AddWarViewModel.kt:229`, `AddWarScreen.kt:199` (A03)
- CT-8.8 et CT-8.13 — contradictoires sur la liste au retour (filtrée / complète) ; le code affiche un champ rempli et une liste complète — `AddWarViewModel.kt:185`, `AddWarScreen.kt:83` (A03)
- CT-8.9 — le libellé « roster unique » n'existe pas : la ligne affiche « roster · TAG » — `AddWarScreen.kt:210` (A03)
- CT-8.10 — étapes 4 et 5 infaisables : au 6ᵉ joueur, le Récap remplace la liste — `AddWarViewModel.kt:341` (A03)
- CT-8.11 — la section s'appelle « Alliés » en français, pas « Allies » — `AddWarScreen.kt:292` (A03)
- CT-8.22 — même limite que CT-8.4 : les joueurs engagés restent comptés comme disponibles — `AddWarViewModel.kt:294` (A03)
- CT-9.1, 9.5, 9.7, 9.8, 9.9, 10.9, 10.10, 10.14, 11.11, 11.12, 11.28, 11.29 (et 10.1, 10.2, 10.11, 10.12, 11.1 à 2 courses, 9.6 à 5) : la war de test non terminée tire 3 à 9 courses au hasard ; aucun nombre ne peut être choisi — `repository/DiagnosticRepository.kt:373`. Relever le nombre obtenu ; 2 courses est impossible (A04)
- CT-9.1 (étape 5) : « Valider la war » exige une war de test terminée — `screen/currentWar/CurrentWarScreen.kt:237-248` (A04)
- CT-9.8, CT-9.9 : retirer « Valider la war » des boutons attendus avant 12 courses — `screen/currentWar/CurrentWarScreen.kt:237-248` (A04)
- CT-9.8 : comme pour CT-3.10, le créateur doit figurer dans la composition — `screen/addTrack/AddTrackViewModel.kt:111` (A08)
- CT-10.1 à 10.8, 10.14 : pas de cible « pour <équipe> » ; une colonne par équipe, titrée par son nom — `screen/currentWar/CurrentWarActionsScreen.kt:117-136` (A04)
- CT-10.8, 12.1, 12.3, 12.5, 12.6, 12.7, 12.9 : pas de dialogue de confirmation à la validation — `screen/currentWar/CurrentWarScreen.kt:128` (A04)
- CT-11.3, CT-11.4, CT-11.11 — « Suivant · Positions » n'existe qu'en 24p ; en 12p le choix du circuit mène directement aux Positions — `AddTrackViewModel.kt:147` (A03)
- CT-11.3 — une place prise n'est pas `enabled=false` : elle est masquée (alpha 0) et le clic est ignoré — `ui/cells/PositionCell.kt` (A03)
- CT-11.6, CT-11.13 — à 0 éclair, le résumé affiche « ×0 » ; « aucun ×n » est donc faux — `ui/cells/PlayerShockCell.kt:111` (A07)
- CT-11.16 — comme pour CT-7.14, les tuiles ne portent pas de numéro : « Ouvrir Course 1 » = appuyer sur la 1ʳᵉ tuile — `ui/cells/MKTrackCell.kt:107` (A07)
- CT-11.17 : les positions se règlent par ± ; un doublon est permis à l'écran et désactive « Confirmer » — `screen/editTrack/EditTrackViewModel.kt:118-121` (A04)
- CT-11.18, CT-11.21 : « Confirmer » est inactif sans modification. Attendre le bouton grisé, ou faire une modification — `screen/editTrack/EditTrackViewModel.kt:64,139` (A04)
- CT-11.20 : l'outil « Supprimer un joueur de Room » existe ; retirer « à créer » et la mention « bloqué » — `screen/debug/DebugScreen.kt:426-449` (A04)
- CT-12.1, 12.2, 12.3 : la validation ramène à l'Accueil, pas au détail — `screen/RootScreen.kt:421`. Ouvrir la war depuis Wars (A04)
- CT-13.1 : le formulaire n'affiche ni équipe ni scores nets ; retirer cette partie de l'attendu — `screen/editTab/EditTabScreen.kt:84-199` (A04)
- CT-13.5 : à rejouer. L'annexe A le note OK « repris du cahier, non rejoué », mais le champ score ne filtre rien — `screen/editTab/EditTabScreen.kt:128` (A04)
- CT-13.8 : « si une permission de stockage est demandée » n'arrive jamais, le code ne la demande pas — `app/src/main/AndroidManifest.xml:6` (A09)
- CT-13.18 : préciser le texte attendu du rang (« 4 », « 4ᵉ » ou « 4th ») une fois le libellé tranché (A09)
- CT-14.2 : les classements entiers n'ont pas de sélecteur de saison ; vérifier les valeurs — `PlayerMapsRankingScreen.kt:62` (A05)
- CT-14.3 : étape 1, retirer « (ou classement Circuits) », les classements entiers n'ont pas de sélecteur de saison (A05)
- CT-14.8 : retirer l'exemple « Invaincu », tuile absente — `StatsFullScreen.kt:544-554` (A05)
- CT-14.9 : en période « Saison », aucune flèche ; dérouler le cas en « 5 dern. » / « 10 dern. » — `StatsFullScreen.kt:412` (A05)
- CT-14.12 : valeur absente = « - », pas « — » — `StatsFullScreen.kt:438` (A05)
- CT-14.13 : l'onglet Équipe affiche bien la série en cours ; retirer « invaincu depuis » — `StatsFullScreen.kt:353` (A05, A02)
- CT-14.17 : les parts d'éclairs ne somment pas non plus à 100 % (dénominateur = wars entières du joueur) — `StatsFullViewModel.kt:364` (A05)
- CT-14.18 : l'histogramme a un titre, « Distribution des positions » — `StatsFullScreen.kt:815` (A05)
- CT-14.20, CT-15.1, CT-15.24 : cellules = libellé « Joué » + valeur, pas « Joué n fois », « n wars » ni « n confrontations » — `StatsRankingScreen.kt:187,200,217` (A05)
- CT-14.22 : étape 2 à retirer, pas de lien « Résultats → » en Équipe — `StatsFullScreen.kt:349` (A05)
- CT-14.24 : les tuiles Score min / max sont présentes, avec le score de la war — `StatsFullScreen.kt:546-547`, `Stats.kt:184-185` (A05)
- CT-15.5, CT-15.6, CT-15.23 : le curseur va de 1 à max, jamais 0 ; il ne peut pas vider la liste seul — `StatsRankingScreen.kt:242` (A05)
- CT-15.7 : attendu contradictoire (« deux lignes Hades » et « aucune entrée équipe ») ; le code n'émet que le roster 3929 — `extension/ListExtension.kt:158` (A01, A05)
- CT-15.10 : « 6v6 Squad » n'est plus accessible depuis Classements ; dépend de R1 — `extension/ListExtension.kt:158` (A01, A05)
- CT-15.16 : pas de contributeurs sur la fiche joueur ; lire Stats › Équipe — `StatsFullScreen.kt:371` (A05)
- CT-15.19 : Contributeurs et baggeurs du pôle Stats sont des listes, sans bloc Top ; garder l'attendu pour la fiche circuit — `StatsFullScreen.kt:840` (A05)
- CT-16.2 : les 2 pages arrivent ensemble, pas au défilement — `RegistryViewModel.kt:49` (A05)
- CT-16.10 : une recherche stabilisée fait 1 ou 2 requêtes (une par page) — `RegistryViewModel.kt:49` (A05)
- CT-17.16 — « Ally » attendu ; en français l'app affiche « Allié », en majuscules dans la pastille — `res/values-fr/strings.xml:387`, `ui/cells/ProfileCells.kt:64`. Idem pour les autres rôles : « LEADER », « ADMIN », « MEMBRE » (A07, A06)
- CT-18.5 : le second bouton est « Retour », pas « Annuler » (`TeamProfileScreen.kt:160`) ; la saison 5 débute à 00:01, pas 00:00 (`repository/SeasonRepository.kt:75`) (A06, A03)
- CT-18.9 : étape 4, le toast est le même qu'à l'étape 3 (« … pendant une war »), pas un toast de lecture — `TeamProfileViewModel.kt:213` (A06)
- CT-20.1 : ajouter « Équipe inconnue » aux textes à surveiller en anglais : hors `strings.xml`, la recherche ne le voit pas — `database/entities/TeamEntity.kt:46` (A01)
- CT-20.1 : attend « 1-loss streak » et l'équivalent « 1 défaite » ; le code affiche « Série de 1 défaites » — `res/values-fr/strings.xml:187`. Y ajouter la recherche de libellés anglais ou « ally » dans l'interface française (A09)
- CT-20.5 — 48 dp exigés ; cotes du code 22 dp (±) et 23 dp (ⓘ) : KO attendu tant que O74 reste ouvert — `ui/cells/PlayerShockCell.kt:158`, `ui/stats/MKStatInfoButton.kt:41` (A07)
- CT-22.1 et CT-22.2 : ids fictifs (99901 à 99904) toujours écartés, et nom lu sur MKCentral et non en RTDB : utiliser des ids réels — `usecase/FetchUseCase.kt:230-232` (A08)
- CT-23.2, étape 4, ne vérifie que la racine ; comparer les règles déployées à `database.rules.json` entier. Ses écritures sur `debug/ct232` seront à déplacer si le nœud `debug` est retiré — `database.rules.json:29-32` (A10)
- CT-25.5 : la fiche Circuit affiche la position du **joueur courant** dans les deux modes — `MapDetailViewModel.kt:135` (A05)
- CT-25.13 : retirer « invaincu depuis » (non affiché, déjà noté « non vérifié » en recette) (A02, A05)
- CT-25.15 et CT-25.23 : les valeurs 42 et 41 figent la moyenne tronquée ; à recalculer si O7 est corrigé (A02)
- CT-25.20 : 40 adversaires attendus, dont Hades (3176), 99999 et 6v6 Squad, que le code n'émet pas — `extension/ListExtension.kt:158` (A01, A05)
- CT-25.21 : attendus 3176 et 123456789 dans Classements non tenus. Son « OK » en annexe A (l. 3438) est à rejouer si la passe précède #412 (A01, A05)
- CT-25.25 : les membres à 0 war sont absents de la liste — `StatsRankingViewModel.kt:232` (A05)
- CT-26.13 (24p, hors v1) — ajouter la couleur de bordure de la cellule à l'égalité — `ui/cells/WarCell.kt:99` (A07)
- Si les libellés sont corrigés : « Déconnection » (CT des l. 352, 403, 436, 442, 450), « Equipes » (CT-16.1, 16.7, 16.8, 16.12), « ally » (pôles 16 et 17) (A09)

### Cas obsolètes (4)

- CT-6.6 et CT-7.1 : aucune pénalité ne peut être ajoutée à une war validée, le détail n'a pas d'édition — `screen/warDetails/WarDetailsScreen.kt:75-94`. À réécrire avec une modification en RTDB suivie d'une synchro (A06)
- CT-15.20 : à réécrire sur la fiche Circuit ; il attend un Top 3 / Flop 3 dans « Contributeurs », qui n'en a pas — `StatsFullScreen.kt:830-843` (A05)
- CT-19.2 : le détail de war est sur le graphe racine, sans barre du bas ; « Statistiques » n'y est pas accessible — `RootScreen.kt:450`. À réécrire avec la position de défilement d'un pôle (A06, A04)
- CT-20.8 : déjà marqué N/A ; à supprimer si les paramètres inutilisés de `LottieAnimComposable` le sont (A08, A09)
