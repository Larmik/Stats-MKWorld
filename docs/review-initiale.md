# Review initiale — Stats MKWorld

Revue complète du projet, 13 zones, `master` au commit `74eea63` (28/12/2026). Elle remplace la version précédente, consultable dans git. **La numérotation repart de zéro** : les R / O / M cités par des issues ou PR antérieures renvoient à l'ancienne version.
**Lecture statique** : aucun build, aucun essai sur appareil. Tout constat est déduit du code sauf mention contraire ; à reproduire avant correction quand le scénario est étroit.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/` ; `res/` = `app/src/main/res/`, `proto/` = `app/src/main/proto/` ; `app/`, `docs/`, `functions/`, `gradle*`, `database.rules.json`, `CLAUDE.md` depuis la racine. Un nom de fichier sans dossier reprend le dossier du chemin qui précède. Zones : [areas/](areas/) ; vue d'ensemble : [overview.md](overview.md).
Identifiants : R = 🔴, O = 🟠, M = 🔵. Suivi : entrée d'[AUDIT.md](AUDIT.md) ou issue ouverte ; « — » = non suivi. T§ / F§ / A§ = [TECHNICAL.md](TECHNICAL.md) / [FUNCTIONAL.md](FUNCTIONAL.md) / AUDIT.md ; CT = cas du cahier ; `review 3a` = contrôle de correction du skill `review`.

## Synthèse

| | 🔴 | 🟠 | 🔵 | Total |
|---|---|---|---|---|
| Relevés par les zones | 2 | 44 | 88 | 134 |
| Doublons entre zones | 0 | −1 | −8 | −9 |
| Déjà suivi par l'audit (A2) | −1 | 0 | 0 | −1 |
| **Constats nouveaux** | **1** | **43** | **80** | **124** |

Par zone : relevés bruts, puis constats nouveaux (un constat commun compte dans la première zone citée).

| Zone | Brut 🔴 / 🟠 / 🔵 | Nouveaux 🔴 / 🟠 / 🔵 |
|---|---|---|
| A01 Socle | 0 / 2 / 6 | 0 / 2 / 6 |
| A02 Modèles | 0 / 0 / 8 | 0 / 0 / 8 |
| A03 Repositories, saisie d'une course | 0 / 8 / 7 | 0 / 8 / 6 |
| A04 Création, war en cours, Tab, Debug | 1 / 10 / 8 | 1 / 10 / 8 |
| A05 Profil, Annuaire, inscription | 0 / 4 / 6 | 0 / 4 / 4 |
| A06 Stats, fiche équipe, tournoi | 0 / 5 / 8 | 0 / 5 / 6 |
| A07 Accueil, Wars, détails, navigation | 0 / 1 / 8 | 0 / 1 / 7 |
| A08 Cellules et composants de stats | 0 / 1 / 12 | 0 / 1 / 10 |
| A09 UI transverse, use cases, workers | 0 / 6 / 10 | 0 / 5 / 10 |
| A10 Ressources et module `app` | 0 / 2 / 6 | 0 / 2 / 6 |
| A11 Cloud Functions | 0 / 3 / 3 | 0 / 3 / 3 |
| A12 Catalogue Gradle | 0 / 0 / 3 | 0 / 0 / 3 |
| A13 Racine du dépôt | 1 / 2 / 3 | 0 / 2 / 3 |

**Déjà suivis, à ne pas ticketer de nouveau** : A2 (#267 ; #129 fermée), A4 (#126), B35 (#31), C2 (#125), C5 (#127), P7 (#146), T1 à T3 (#110), D1. Les 24p latents de l'ancienne revue (#503) sont corrigés.

## 🔴 Bloquants

### Nouveau

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| R1 | **Corrigé** (`syncLocalWar` ; reste : écriture hors ligne puis app tuée, copie gardée jusqu'à la prochaine écriture). **Copie locale de la war jamais réalignée sur RTDB.** `restoreCurrentWarIfHost` n'écrit le DataStore que s'il est vide, et la fin de war reçue (`null`) ne le vide pas. Or saisie, édition et pénalités partent du DataStore et réécrivent tout `currentWars`. Créateur sur deux appareils : (a) les courses saisies sur B sont effacées à la première écriture de A ; (b) si la war est finie sur B, A garde une war fantôme qui bloque la création (« une war est déjà en cours »), et une écriture de A peut remplacer la nouvelle war. Relu dans le code à la consolidation ; non reproduit sur appareil. | `viewmodel-actions` | `screen/currentWar/CurrentWarViewModel.kt:91-97`, `screen/currentWar/CurrentWarActionsViewModel.kt:74`, `screen/addWar/AddWarViewModel.kt:403`, `repository/FirebaseRepository.kt:323` | A04 | — |

### Déjà connu, non recompté

Gravité tranchée : 🔴, dans l'audit comme dans la zone A13.

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| A2 | Les règles n'appliquent aucun rôle ni aucune équipe. Tout compte anonyme peut se donner le rôle Leader, modifier ou supprimer une par une les wars, les membres et les alliés de n'importe quelle équipe, et effacer ses saisons. Les droits Admin / Leader ne sont contrôlés que dans l'app (`screen/teamProfile/TeamProfileViewModel.kt:242,271`). Bloqué tant que l'auth anonyme n'est liée à aucune équipe | `build-release-securite.md` § Règles RTDB | `database.rules.json:7,14,21,27,32` | A13 | **A2**, #267 (#129 fermée) |

## 🟠 Importants

### A01 — Socle

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O1 | Un intent explicite portant une URI non hiérarchique (`mailto:x`) fait planter l'app : `getQueryParameter` lève `UnsupportedOperationException`, non interceptée. Activité exportée, donc déclenchable par une autre app, jamais par un parcours normal. Garde `isHierarchical` suffisante. Déduit du code, non reproduit. | `review 3a` | `activity/MainViewModel.kt:92` | A01 | — |
| O2 | Un pseudo qui commence par « / » s'affiche vide (`substringBefore("/")` renvoie une chaîne vide). Prendre le premier segment non vide. Déduit du code, aucun joueur réel connu. | `review 3a` | `extension/StringExtension.kt:11` | A01 | — |

### A03 — Repositories, saisie d'une course

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O3 | `upsertUser` ne complète pas un nœud existant sans `id` (`{currentWar:""}` laissé par `releaseCurrentWar`) : il écrit `name` et `discordId`, le nœud reste illisible par `toUser()`. Le joueur manque dans `getMembers` et `getRole` le rend Membre, même leader. `updateUserRole` et `updatePlayerCurrentWar` traitent ce cas. | data-firebase-users | `repository/FirebaseRepository.kt:157` | A03 | — |
| O4 | `startNewSeason` et `startFirstSeasonIfNone` réécrivent tout `seasons/{teamId}` à partir d'une liste dont les éléments illisibles ont été retirés (`mapNotNull`) : une saison malformée est effacée sans trace, et si toutes le sont, la saison 1 remplace l'historique. | data-repositories | `repository/SeasonRepository.kt:69`, `:97` ; `repository/FirebaseRepository.kt:185` | A03 | — |
| O5 | Même mécanisme sur les wars : réattribution, réparation et migration réécrivent par `setValue` une war lue par `toWar()`, qui a retiré courses, positions, pénalités et scores invalides. | data-repositories | `repository/DiagnosticRepository.kt:253`, `:290`, `:416` | A03 | — |
| O6 | `createTestWar` et `migrateOfficialWars` ne sont pas sous `NonCancellable` : quitter l'écran Debug peut laisser des joueurs engagés sans war, ou Room en retard sur RTDB. `repairOrphanTeamIds` et la création normale le sont. | viewmodel-actions | `repository/DiagnosticRepository.kt:485-494`, `:416-421` | A03 | — |
| O7 | Sans équipe en cache, `diagnoseUnknownOpponents`, `diagnoseMissingPlayers` et `findOfficialWarCandidates` rendent une liste vide : le Debug annonce « 0 » au lieu de l'échec. `repairOrphanTeamIds` rend `null`. | data-repositories | `repository/DiagnosticRepository.kt:124`, `:310`, `:371` | A03 | — |
| O8 | War de test : éclairs tirés sans plafond (champ à 3 chiffres dans l'écran), donc plus de `MAX_SHOCKS` par joueur et par course possibles, état impossible en saisie réelle. | constantes-metier | `repository/DiagnosticRepository.kt:475-478` | A03 | — |
| O9 | Les joueurs sont lus une seule fois par émission de la war (`getPlayers().firstOrNull()`) : une line-up complétée en Room pendant que l'écran est ouvert reste affichée « incomplète ». | viewmodel-actions | `screen/addTrack/AddTrackViewModel.kt:103` | A03 | — |
| O10 | Les écritures RTDB sans lecture préalable (`writeAlly`, `writeCurrentWar`, `writeWar`…) n'attendent pas l'auth anonyme, dont l'échec est toléré à la connexion : elles sont alors refusées par les règles, sans signal pour celles qui ne sont pas attendues. | — | `repository/FirebaseRepository.kt:279`, `:308`, `:332` | A03 | — |

### A04 — Création, war en cours, Tab, Debug

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O11 | Édition : un circuit choisi avant la première émission passe `edited` à vrai avec `selectedPositions` vide. La source ne remplit alors plus les positions, une liste vide est jugée « toutes distinctes » et « Confirmer » enregistre la course sans aucune position. Fenêtre très courte, mais perte de la course. | `viewmodel-actions` | `screen/editTrack/EditTrackViewModel.kt:58`, `:84`, `:103` | A04 | — |
| O12 | Retour après écriture émis par un `MutableSharedFlow` sans replay : perdu si l'activité est recréée à cet instant (rotation ≥ 600 dp). L'écran reste ouvert avec son verrou posé (`actionInProgress`, `isValidating`). `AddWarViewModel` utilise un `Channel` conflaté pour ce cas. | `viewmodel-actions` | `screen/currentWar/CurrentWarActionsViewModel.kt:44-45`, `:206`, `:238` ; `screen/editTrack/EditTrackViewModel.kt:67`, `:169` | A04 | — |
| O13 | « Confirmer » en édition sort sans message si la war ou la course n'existe plus dans le DataStore. | `viewmodel-actions` | `screen/editTrack/EditTrackViewModel.kt:151-154` | A04 | — |
| O14 | Récap : si un joueur choisi devient engagé, il est retiré, l'étape reste au Récap et « Démarrer la war » se grise sans explication ; « Précédent » efface toute la line-up. | — | `screen/addWar/AddWarViewModel.kt:154-162` | A04 | — |
| O15 | Étape Adversaire : cache d'équipes vide et recherche vide → liste blanche, ni loader ni message. | `viewmodel-actions`, `ui-components` | `screen/addWar/AddWarScreen.kt:200` | A04 | — |
| O16 | Lecture refusée : simple texte, écoute fermée, aucun moyen de réessayer sans quitter l'écran (attendu : `MKLoadError` + `onRetry`). | `ui-components` | `screen/currentWar/CurrentWarViewModel.kt:87`, `screen/currentWar/CurrentWarScreen.kt:83-96` | A04 | — |
| O17 | `onUpdateBotData` porte dans le VM une boucle MKCentral + écritures RTDB ; les autres outils Debug passent par `DiagnosticRepository`. | `architecture` | `screen/debug/DebugViewModel.kt:324-338` | A04 | — |
| O18 | Remplacement : sans titulaire ou sans entrant, la section est vide, sans `MKEmptyState`. | `ui-components` | `screen/currentWar/CurrentWarActionsScreen.kt:215-223` | A04 | — |
| O19 | `cancelWar` supprime la war en RTDB avant le DataStore, à l'inverse de la validation. App tuée entre les deux : war fantôme locale, effacée au prochain alignement (`syncLocalWar`) sauf écriture non confirmée. | `viewmodel-actions` | `screen/currentWar/CurrentWarActionsViewModel.kt:236-237` | A04 | — |
| O20 | Latent 24p : un score adverse laissé vide n'est pas exigé ; si le total tombe juste, la war est enregistrée sans l'entrée de cette équipe. | — | `screen/currentWar/CurrentWarViewModel.kt:148-164` | A04 | — |

### A05 — Profil, Annuaire, inscription

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O21 | Une synchro en cours (worker compris) peut réécrire Room, l'équipe et la date de synchro après la déconnexion : `onLogout` ne prend pas `syncMutex` et n'arrête pas le worker. Si l'effacement tombe pendant la lecture du joueur (première étape), le joueur est réécrit aussi et la session se rouvre au lancement suivant. Fenêtre étroite. Déduit du code, non reproduit. | `data-proto-datastore.md` § Déconnexion | `screen/playerProfile/PlayerProfileViewModel.kt:307`, `usecase/FetchUseCase.kt` (`syncMutex`, `fetchPlayer`) ; `usecase/FetchUseCase.kt:85`, `:158`, `:166` ; `screen/playerProfile/PlayerProfileViewModel.kt:307-315` | A05, A09 | — |
| O22 | `onSwitchRole` n'a ni garde ni indicateur d'attente : le nouveau rôle est déduit de l'état après une lecture réseau. Un second appui sur réseau lent peut annuler la première bascule. Déduit du code, non reproduit. | `review 3a` | `screen/playerProfile/PlayerProfileViewModel.kt:212` | A05 | — |
| O23 | Équipe, joueurs Room et réglages sont lus une seule fois (`firstOrNull`). Une synchro du worker, fiche ouverte, met à jour la date affichée mais pas forcément le rôle ni le multi-roster, jusqu'au retour sur l'écran ou à « Rafraîchir ». | `viewmodel-actions.md` | `screen/playerProfile/PlayerProfileViewModel.kt:112`, `:122`, `:248` | A05 | — |
| O24 | Interrupteurs Notifications et Multi-roster : ligne cliquable en rôle bouton, sans état, et `Switch` séparé sans libellé. TalkBack devrait lire deux commandes, dont une sans nom. Une ligne `toggleable` unique suffit. Non vérifié sur appareil. | `ui-components.md` § Accessibilité | `screen/playerProfile/PlayerProfileScreen.kt:275`, `:287`, `:341` | A05 | — |

### A06 — Stats, fiche équipe, tournoi

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O25 | Classements : tri winrate ou moyenne, toutes les entrées sous `MIN_RANKING_SAMPLE`, recherche vide, minimum à 1 → « Aucune war sur cette saison » alors que des wars existent. | `ui-components.md`, `stats-calculs.md` | `screen/stats/ranking/StatsRankingScreen.kt:137-141` (filtre `StatsRankingViewModel.kt:297`) | A06 | — |
| O26 | Pseudo brut, sans `displayName`, dans l'en-tête Stats, ses initiales et le sous-titre de la fiche joueur. | `ui-roster-player.md` | `screen/stats/full/StatsFullScreen.kt:145`, `:250` (source `StatsFullViewModel.kt:205`) | A06 | — |
| O27 | En-tête Stats › Équipe : nom de l'équipe et non du roster, même quand les stats ne couvrent qu'un roster. L'Accueil fait pareil (`screen/welcome/WelcomeViewModel.kt:150`). | `ui-roster-player.md` | `screen/stats/full/StatsFullViewModel.kt:220` | A06 | — |
| O28 | Recherche d'allié : le texte est en `rememberSaveable` mais n'est pas renvoyé au VM à la restauration ; texte sans résultats après mort du process. Déduit du code, non reproduit. | `ui-compose.md` | `screen/teamProfile/TeamProfileScreen.kt:94` | A06 | — |
| O29 | Rôle lisible mais insuffisant : l'ajout d'allié et la nouvelle saison s'arrêtent sans message. | `viewmodel-actions.md` | `screen/teamProfile/TeamProfileViewModel.kt:242`, `:271` | A06 | — |

### A07 — Accueil, Wars, détails, navigation

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O30 | Avec « Tout l'historique » et un filtre Amicaux / Officiels sans résultat, l'écran dit « Aucune war sur cette saison » alors qu'aucune saison n'est choisie. Accueil et Wars ; même texte dans Stats et Classements (hors zone). | `ui-strings.md` (texte conforme à la période affichée, par analogie avec `info_*`) | `screen/warList/WarListScreen.kt:139` ; `screen/welcome/WelcomeScreen.kt:183` | A07 | — |

### A08 — Cellules et composants de stats

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O31 | Pseudo long : le nom n'a pas de `weight`, il est mesuré en premier et prend toute la largeur ; la pastille de rôle est écrasée ou disparaît. Seuil estimé à une vingtaine de caractères sur 360 dp, moins en grande police ; à confirmer sur appareil. `weight(1f, fill = false)` sur le nom suffit. | — | `ui/cells/MKListRow.kt:90-93` ; appelant `ui/cells/ProfileCells.kt:206` | A08 | — |

### A09 — UI transverse, use cases, workers

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O32 | **Allié engagé devenu membre : engagement perdu.** `fetchTeam` écrit sa ligne avec le `currentWar` de `users/`, absent s'il n'y figure pas encore ; `fetchAllies` supprime ensuite son nœud `newAllies` sans reporter la valeur. La line-up du créateur tombe à 5 et la saisie est bloquée (`AddTrackViewModel` compte les joueurs engagés en Room). | `data-firebase-users` | `usecase/FetchUseCase.kt:208`, `:260-262` | A09 | — |
| O33 | **Allié absent de la line-up chez les coéquipiers.** Avant la première course, Room d'un autre appareil ignore l'engagement ; le repli ne lit que `getMembers`, pas `getAllies`. Dès la première course, il n'y a plus de repli : un remplaçant qui n'a pas encore couru manque aussi. | `data-firebase-users` | `usecase/WarPlayersUseCase.kt:63-70` | A09 | — |
| O34 | **Équipe lue sans joueur : membres purgés.** Si MKCentral renvoie l'équipe sans roster mkworld ou avec des rosters vides, `entities` est vide : tous les non-alliés sont supprimés de Room et la synchro est déclarée réussie. | `data-repositories` (liste MKCentral vide = échec) | `usecase/FetchUseCase.kt:198-217`, `:327` | A09 | — |
| O35 | **Échec des tournois jamais retenté.** `fetchTournaments` avale ses erreurs et ne renvoie rien : les deux workers se terminent en succès. Au premier démarrage, fiches et badges restent sans données jusqu'au lancement ou au passage de 4 h suivant. | `worker` (lire le résultat de la tâche) | `worker/InitStatsWorker.kt:41-44`, `worker/UpdateDataWorker.kt:33` | A09 | — |
| O36 | **Dialogue non défilant.** Hauteur plafonnée à 700 dp, sans défilement : en très grande police, un long message (`info_shocks_per_war`, environ 400 caractères) peut repousser les boutons hors du dialogue. Estimation par calcul, à vérifier sur appareil ; accessibilité hors recette v1. | `ui-components` | `ui/MKDialog.kt:72-85` | A09 | — |

### A10 — Ressources et module `app`

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O37 | Firebase Analytics ajoute à l'APK les permissions d'identifiant publicitaire (`AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`), vues dans le manifeste release fusionné du dernier build local. Rien ne les retire, alors que l'app n'a pas de publicité ; elles sont à déclarer sur le Play Store. Correction : `tools:node="remove"`, après avoir vérifié qu'Analytics n'en a pas besoin ici. | — | `app/build.gradle.kts:109`, `app/src/main/AndroidManifest.xml:5` | A10 | — |
| O38 | Téléphone ni en français ni en anglais : les textes de l'app sont en anglais, mais le calendrier Material3 embarque ses traductions et s'affiche dans la langue du téléphone. L'écran « Voir par période » mélange donc deux langues. Aucun `localeFilters` ne limite les langues des bibliothèques. | — | `app/build.gradle.kts:24`, `screen/warList/period/PeriodScreen.kt:217` | A10 | — |

### A11 — Cloud Functions

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O39 | **Fonctions ouvertes à tout compte anonyme.** Une session anonyme se crée hors de l'app avec la clé Web publique, et rien d'autre ne filtre (ni App Check, ni quota par `uid`). Un script peut occuper les 10 instances ou faire limiter le client par Discord : plus personne ne se connecte. Correction : App Check (`enforceAppCheck`) une fois l'app équipée, sinon un quota par `uid`. | — | `functions/index.js:8`, `:16-18` | A11 | — |
| O40 | **Échange sans PKCE.** Un code intercepté au retour (lien `https` non vérifié, ouvert dans le navigateur ou, sur les anciens Android, dans une autre app) peut être échangé par n'importe quel compte anonyme. Le `state` protège du CSRF, pas de l'interception. Portée limitée : scope `identify`, code bref et à usage unique. Correction : `code_challenge` dans l'URL, `code_verifier` transmis par la fonction. | `build-release-securite.md` (n'exige que `state`) | `functions/index.js:53-57`, `api/DiscordApi.kt:16-22` | A11 | — |
| O41 | **Lecture du corps hors gestion d'erreur.** `response.json()` n'est pas couvert par le `catch` de `postDiscord` : corps coupé ou non JSON → erreur `internal` au lieu de `unavailable`, et l'exception journalisée par le SDK peut citer un extrait du corps, contre l'engagement de la ligne 27. Un 200 sans `access_token` est rendu comme un succès vide. L'app affiche « Oups ! » dans tous les cas. | — | `functions/index.js:59-60` | A11 | — |

### A13 — Racine du dépôt

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O42 | `tags` est réinscriptible ou supprimable en entier par tout compte anonyme, alors que seul l'écran Debug l'écrit et que l'overlay public l'affiche. À la différence des autres nœuds, le fermer ne demande pas de lier l'auth à une équipe : une liste d'UID ou une écriture par compte de service suffirait (l'action Debug `writeTags`, `repository/FirebaseRepository.kt:338`, serait à adapter) | `build-release-securite.md` § Règles RTDB ; `data-war-overlay.md` | `database.rules.json:35-37` | A13 | voisin d'A2 (#267) |
| O43 | Aucun `.validate` : un nœud de forme invalide est accepté, puis ignoré à la lecture (`mapNotNull`) ou sans émission pour la war en cours (`repository/FirebaseRepository.kt:203-206`). Une validation minimale est possible sans lien d'équipe, à confronter aux builds 4.1.x et à `releaseCurrentWar` (`repository/FirebaseRepository.kt:267-271`), qui peut créer un nœud sans `id` | — | `database.rules.json:4-37` | A13 | voisin d'A2 (#267) |

## 🔵 Améliorations, par thème

### Navigation, composants uniques et rendu (1)

- **M2** [~] Restent des `MKText` d'état vide à l'intérieur d'une carte, admis par `ui-components.md`.

### Code mort, dépendances et build (1)

- **M27** `is24PEnabled` est lu, mais aucun écrivain trouvé dans l'app par grep : branches 24p des Classements inatteignables, sauf ancienne préférence restée sur l'appareil — `screen/stats/ranking/StatsRankingViewModel.kt:128` ; `StatsRankingScreen.kt:62` (A06 ; `scope.md` ; voisin de #37)

### État, lecture des sources et coût de calcul (1)

- **M42** Joueurs, équipes et `mkcTeam` lus une fois par `firstOrNull()` dans `mapLatest`, non observés. Effet limité : la synchro écrit les wars après eux — `screen/stats/full/StatsFullViewModel.kt:200-211` ; `screen/stats/ranking/StatsRankingViewModel.kt:127`, `:152-153` ; `screen/stats/opponent/OpponentDetailViewModel.kt:129-130` ; `screen/stats/map/MapDetailViewModel.kt:104-105` (A06 ; `viewmodel-actions.md`)

### À vérifier, hors décompte

- `MKCTeam.description` est non nullable (`model/network/mkcentral/MKCTeam.kt:12`) : un `null` de l'API ferait échouer toute la page d'équipes (A02).
- « Éditer la course » dépend de la seule présence d'une war locale (`screen/trackDetails/TrackDetailsViewModel.kt:57`), sans `isCreator` ; il faudrait une war locale différente de la war affichée, ce que ne permet plus qu'une écriture non confirmée (A07).
- Même événement sans replay que O12 dans `screen/addTrack/AddTrackViewModel.kt:90` et `screen/playerProfile/PlayerProfileViewModel.kt:94` : relevé par recherche à la consolidation, effet non analysé.

## Documentation

Écarts doc ↔ code, dédoublonnés (67, plus 9 limites). Le code fait foi ; rien n'est appliqué.

### TECHNICAL.md (T)

- T§1 (L37-42) — modifier : « Quatre services externes », HLorenzi manque — `api/LorenziApi.kt:12`. (A01, A03)
- T§2 (L68) — ajouter : Cloud Functions dans la ligne Firebase — `datasource/network/DiscordDataSource.kt:44`. (A01, A10, A11, A12)
- T§3 (L90) — modifier : le schéma relie les data sources locales au DataStore ; elles n'enveloppent que les DAO, le DataStore passe par `DataStoreRepository` — `datasource/local/WarLocalDataSource.kt:29`. (A01)
- T§3 (L91) — ajouter : les data sources réseau appellent aussi les Cloud Functions, hors Retrofit — `datasource/network/DiscordDataSource.kt:41-50`. (A01)
- T§3 (L109) — modifier : aucun libellé « Voir le classement en entier » dans l'app ; le lien est « Classement entier → », déjà cité dans la même liste — `res/values-fr/strings.xml:412`. (A10)
- T§3 État de chargement (L124) — modifier : sur l'Accueil, le spinner est un élément de la `LazyColumn`, il ne la remplace pas — `screen/welcome/WelcomeScreen.kt:142`. (A07)
- T§4 (L146) — modifier : « APIs » n'est pas `@Singleton` ; les interfaces Retrofit sont créées à chaque appel, seul `Retrofit` est en cache — `api/RetrofitUtils.kt:25,41`. (A01)
- T§5 — modifier : la remise à zéro de la recherche d'allié est portée par `AddAllySheet` — `screen/teamProfile/TeamProfileScreen.kt:86`, `:126-131` (`ProfileScreen`, aussi cité par la doc, non lu ici). (A06)
- T§5 « Flux de connexion Discord » (L179) — ajouter : sous Android 12, la page des liens s'affiche aussi, mais son bouton passe à la suite sans ouvrir de réglage — `screen/signup/SignupScreen.kt:94`. Même précision en F§3 étape 2. (A05)
- T§5 Routes de stats (L225) — modifier : `opponentViewModel(tag, owner)` ; seul le classement Circuits d'un adversaire réutilise le VM de la fiche, les classements pilotes, baggeurs et adversaires créent le leur — `screen/RootScreen.kt:188-195`, `:210-217`, `:594-597`. (A07)
- T§5 Pôle Wars (L237) — ajouter : le « + » apparaît aussi dans l'historique filtré sur un joueur, hors pôle Wars — `screen/RootScreen.kt:329`, `screen/warList/WarListScreen.kt:88`. (A07)
- T§5 « Fiche joueur — émission en deux temps » (L251) — modifier : la seconde émission calcule aussi `isManager`, en plus de `role`, `buttonVisible` et `adminButtonLabel` — `screen/playerProfile/PlayerProfileViewModel.kt:172`. (A05)
- T§5 (L253) — modifier : l'en-tête de `StatsFullScreen` n'utilise pas `PlayerMedallion` ; `StatHeaderCard` passe par `MKAsyncImage` et `MKTeamCrestPlaceholder` (L847 le dit bien) — `ui/stats/MKStatCard.kt:121-134`. (A08)
- T§6 — ajouter : `model/selectors/`, cité nulle part — `model/selectors/PlayerSelector.kt:5`, `PenaltySelector.kt:3`. (A02)
- T§6 (L269) — modifier : la couche réseau contient aussi `model/network/lorenzi/` (HLorenzi) — `model/network/lorenzi/LorenziTable.kt:10`. (A02)
- T§6 carte (L286) — modifier : « chaque MKC* porte son propre .proto » est faux pour `MKCTournament`, `MKCTournamentList`, `MKCPlayerResponse` et `MKCTeamResponse`, absents de la carte — `model/network/mkcentral/MKCTournament.kt:12`. (A02)
- T§6 (L327) — modifier : les VM ne posent plus `TeamEntity(host).copy(…)` ; `hostDisplayTeam` le fait, avec repli « Équipe inconnue » — `extension/MKCTeamExtension.kt:17`. (A01, A03)
- T§6 (L330) — supprimer : renvoi à « AUDIT §2 B11 », entrée absente de l'audit. (A01, A02, A03)
- T§6 (L342) — modifier : retirer `WarSummaryCells` des sites qui affichent un nom de joueur, il n'affiche que des équipes — `ui/cells/WarSummaryCells.kt:166-187`. (A08)
- T§8 (L417-427) — ajouter : `PENALTY_AMOUNTS` (10, 15, 20) au tableau des constantes — `model/ScoringConstants.kt:13`. (A01, A02)
- T§8 constantes (L426) — modifier : `LINEUP_SIZE` bloque aussi la saisie d'une course à line-up incomplète — `screen/addTrack/AddTrackViewModel.kt:208`, `AddTrackScreen.kt:282`. (A02)
- T§8 constantes (L427) — modifier : le seuil du « (n) » de `WarPlayerRankingCard` est le nombre de courses de la war, pas `TRACKS_PER_WAR` — `screen/warDetails/WarDetailsScreen.kt:85`, `:150`. (A07)
- T§9.1 (L555) — modifier : `diffScore` est public et lu par le détail de course (couleur de l'écart) — `model/local/WarDetails.kt:129`, `screen/trackDetails/TrackDetailsScreen.kt:162`. (A02)
- T§9.4 (baggeurs) — modifier : `computeContributors` utilise `percentOf`, pas `percentShares` — `screen/stats/full/StatsFullViewModel.kt:354-355`. (A06)
- T§9.4 (baggeurs) — modifier : « Meilleurs baggeurs » de Stats garde les joueurs à 0 shock ; seules les fiches les excluent — `screen/stats/full/StatsFullViewModel.kt:273`. (A06)
- T§9.4 (L622) — modifier : `teamScoreForTrack` n'est pas mémoïsé, c'est une variable locale — `extension/ListExtension.kt:58`. (A01)
- T§9.5 (L669) — modifier : les classements de circuits s'affichent par `PodiumCell`, pas par `MKTrackCell` — `ui/stats/MKPodiumCell.kt:83`. (A08)
- T§9.7 (L695) — modifier : `averagePoints` = `allTimeForm?.averageScore ?: 0.0`, plus `sumOf / sizeOrOne` (même valeur) — `model/local/Stats.kt:51`. (A02)
- T§9.7 (L697) — modifier : `averagePlayerPosition` n'est lu que par l'Accueil ; `StatsFullScreen` lit `FormStats.averagePosition`, affichée à 1 décimale et non 2 (F§12 et T§9.5 sont justes) — `screen/welcome/WelcomeScreen.kt:407`, `screen/stats/full/StatsFullScreen.kt:426`, `extension/DoubleExtension.kt:15`. (A01, A02, A06)
- T§9.7 (L703) et F§12 (L486) — modifier : « Score moy./map » est devenu « Score moy./course » — `res/values-fr/strings.xml:164`. (A06, A10)
- T§9.8 tableau `MapStats` — ajouter : `positionDistribution` — `model/local/Stats.kt:369`. (A02)
- T§9.8 `teamScore` — modifier : `MapStats.teamScore` n'est affiché que par la fiche Circuit ; Stats et Classements lisent `TrackStats.teamScore` — `screen/stats/map/MapDetailViewModel.kt:138`. (A06)
- T§9.8 `playerPosition` — modifier : libellé « Position moy. », pas « Position joueur » — `screen/stats/map/MapDetailScreen.kt:117`. (A06)
- T§9.9 (L767-776) — modifier : le bouton ⓘ est calé en haut à droite de la tuile, pas à côté du libellé ; `strings.xml` porte 18 clés `info_*`, pas 16 — `screen/stats/full/StatsFullScreen.kt:526`. (A08)
- T§9.9 (L798) — modifier : le suffixe « (n) » exige aussi au moins une course (`trackPlayed in 1 until trackCount`) — `screen/warDetails/WarDetailsScreen.kt:150`. (A07)
- T§10 (L906) — ajouter : `WarDao.delete(ids)`, purge ciblée de la synchro — `database/dao/WarDao.kt:22`. (A01)
- T§11 FirebaseRepository — ajouter au tableau la ligne `writeUser(teamId, user)` : `setValue` de `users/{teamId}/{id}`, écrase le rôle, transferts seulement — `repository/FirebaseRepository.kt:220`. (A03)
- T§11 SeasonRepository — modifier : `startNewSeason` clôt **toutes** les saisons sans fin, pas « la dernière » — `repository/SeasonRepository.kt:86-88`. (A03)
- T§11 (L980) — modifier : « Le login utilise désormais `upsertUser` (ticket #177) » raconte l'historique. Y préciser qu'un nœud existant sans `id` n'est pas complété — `repository/FirebaseRepository.kt:157-164`. (A03)
- T§12 (L1022) — modifier : clé de cache `url|timeout`, sans `factory` — `api/RetrofitUtils.kt:25`. (A01)
- T§12 (L1065) — modifier : « les journaux ne portent ni […] ni corps de réponse » n'est pas garanti si le corps est illisible ; ce cas donne `internal`, non documenté — `functions/index.js:59`. (A11)
- T§12 (L1067) — ajouter : la valeur de `DISCORD_API_CLIENT` est lue dans `functions/.env.<projet>`, non versionné — `functions/index.js:10`, `.gitignore:43`. (A11)
- T§12 (L1068) — modifier : `npm install` → `npm ci`, un lockfile étant versionné — `functions/package-lock.json`. (A11)
- T§13 (`fetchTeam`, « joueurs Room intacts ») — ajouter : l'équipe est écrite dans le DataStore avant la lecture de `users/`. En échec, le DataStore porte la nouvelle équipe et Room l'ancienne : `usecase/FetchUseCase.kt:174-177`. (A09)
- T§15 `TabMessage(@StringRes, count)` — modifier : `TabMessage(text: Int, count: Int?)`, sans annotation, id `R.plurals` si `count` est fourni : `screen/editTab/EditTabViewModel.kt:67`. (A04)
- T§18 (Manifest, L1238) — ajouter : les permissions apportées par les SDK, dont `AD_ID` — `app/build.gradle.kts:109`. (A10)
- T§18 « Prérequis de build » (L1243-1244) — modifier : la phrase « Seul l'emplacement du SDK est bloquant » ne vaut que pour `local.properties`. Le plugin `google-services` est appliqué (`app/build.gradle.kts:9`) et exige normalement un `google-services.json`, ignoré par git (`.gitignore:19`) : préciser qu'il est lui aussi requis (non reproduit). Même précision utile dans `CLAUDE.md:22-24`. (A13)
- T « Gestion des States Compose » (L1208) — supprimer la ligne `SignupScreen.kt` `selectedIndex` : cette variable n'existe plus, la page vient de `state.currentPage` — `screen/signup/SignupScreen.kt:46`. T§5 (L183) décrit déjà le bon fonctionnement. (A05)
- T L5 et L15 — modifier : ancres mortes ou douteuses, `(#FUNCTIONAL.md)` et `#7-le-domaine-war-en-détail` ; non testées dans un rendu (inventaire doc)
- T « Gestion des States Compose » (L1197) — modifier : section sans numéro entre § 16 et § 17 (inventaire doc)

### FUNCTIONAL.md (F)

- F§5 — ajouter : l'Accueil ne compte que les wars 12 joueurs, 3 derniers résultats compris (dit seulement dans `T`) — `screen/welcome/WelcomeViewModel.kt:130`. (A07)
- F§5 Momentum — ajouter : courbe et indicateur d'évolution n'apparaissent qu'à partir de 2 wars — `screen/welcome/WelcomeScreen.kt:293`. (A07)
- F§5 (L151) — ajouter : la bannière « En direct » affiche aussi l'écart et les courses restantes — `ui/cells/CurrentWarCell.kt:66-79`. (A08)
- F§6 détail d'une course — ajouter : « Éditer la course » s'ouvre depuis la war en cours, sur l'appareil du créateur, jamais depuis l'historique — `screen/RootScreen.kt:420`, `:452`, `screen/trackDetails/TrackDetailsViewModel.kt:57`, `:67`. (A07)
- F§6 (L190) — modifier : le nombre de wars est dans le sous-titre, pas dans le titre, et suit les filtres : ce n'est pas un total — `screen/warList/WarListScreen.kt:78-85`. (A07)
- F§11 « Qui peut modifier la war en cours ? » et T§9.2 (créateur) — modifier : une war sans créateur enregistré n'est pas « modifiable par tous ». Les boutons exigent aussi une war dans le DataStore, que `syncLocalWar` ne remplit, quand il est vide, que si `playerHostId` est l'id du joueur : `screen/currentWar/CurrentWarViewModel.kt:108`, `repository/FirebaseRepository.kt:325`. (A04)
- F§12 (L435) — modifier : le bilan anglais s'affiche « W · T · L », pas « W · D · L » — `res/values/strings.xml:629`. (A10)
- F§12 (L472) et F§16 (L604) — modifier : « d'shocks obtenus » et « Les shocks (shocks) », restes d'un remplacement automatique ; ce sont des éclairs obtenus — `model/firebase/Shock.kt:7`. (A02, A06)
- F (L583) — modifier : app déjà ouverte, la notification la ramène au premier plan sur l'écran courant ; l'Accueil ne s'ouvre que si l'app était fermée — `extension/ContextExtension.kt:59-66`, `activity/MainActivity.kt:60-63`. (A01)

### AUDIT.md (A)

- A§2 B35 — modifier : lignes de `trackStatsOf` 153-174, pas 160-183 — `extension/ListExtension.kt:153`. (A01)
- A§5 C2 — modifier : `toWar` est dans `DataSnapshotExtension.kt`, pas dans `FirebaseRepository.kt` — `extension/DataSnapshotExtension.kt:18`. (A01)
- A§8 — modifier : P7 y est suivi par #90, l'entrée du § 3 donne #146 (inventaire doc)

### Limites à documenter seulement si le constat n'est pas corrigé

- **O7** · T§6 / T§17 (diagnostics) — ajouter : sans équipe en cache, les diagnostics et l'aperçu des wars officielles rendent une liste vide, pas un échec — `repository/DiagnosticRepository.kt:124-126`, `310-312`, `371-373`. (A03)
- **O25** · F§8 — ajouter : un tri winrate ou moyenne sans aucune entrée à 3 occurrences affiche « Aucune war sur cette saison » — `screen/stats/ranking/StatsRankingScreen.kt:141`. (A06)
- **O33** · T§9.9 (étape 1) — ajouter la limite : le repli RTDB ne lit que les membres, un allié engagé manque (O33) : `usecase/WarPlayersUseCase.kt:66`. (A09)
- **O35** · T§9.10 et T§14 — ajouter : seul l'échec des saisons ou de la synchro est retenté, jamais celui des tournois (O35) : `worker/InitStatsWorker.kt:41-46`, `worker/UpdateDataWorker.kt:33`. (A09)
- **O32** · T§13 (`fetchAllies`) — ajouter : la synchro supprime le nœud `newAllies` d'un allié devenu membre, sans reporter son `currentWar` (O32) : `usecase/FetchUseCase.kt:260-262`. (A09)
- **O21** · T§13 (« Une synchro à la fois ») — ajouter : la déconnexion ne passe pas par ce verrou (O21) : `screen/playerProfile/PlayerProfileViewModel.kt:307-315`. (A09)
- **O8** · T§17 (war de test) — ajouter : les éclairs ne sont pas plafonnés à 3 par joueur et par course — `repository/DiagnosticRepository.kt:475-478`. (A03)

## Cahier de tests

### Couverture manquante (44)

- Pôle 4 ou 21 : MKCentral répond en erreur HTTP ou par un contenu illisible (page HTML). Attendu : message d'échec, cache conservé, aucun crash. Les cas lus couvrent la coupure, la lenteur et la page bloquée, pas ce contenu — `api/NetworkResponseCallAdapterFactory.kt:72-88`. (A01)
- Pôle 22 : pseudo commençant par « / » (nom affiché vide aujourd'hui, O2) — `extension/StringExtension.kt:9-13`. (A01)
- 24p (N/A v1), hôte 2ᵉ sans égalité : issue « Victoire » et bordure verte, mais écart négatif (hôte − meilleur adverse). CT-26.4 et CT-26.13 testent chacun un seul côté — `model/local/WarDetails.kt:77`, `:94`. (A02)
- Connexion d'un joueur dont le nœud `users/` vaut `{currentWar:""}` (CT-4.11 et CT-8.30, lus à part, portent sur le nœud sans `id` hors connexion) — `repository/FirebaseRepository.kt:157`. (A03)
- Nouvelle saison quand un élément de `seasons/{teamId}` est illisible : il ne doit pas disparaître — `repository/SeasonRepository.kt:69`. (A03)
- Diagnostics Debug sans équipe en cache (« Vider l'équipe ») : échec attendu, « 0 » affiché aujourd'hui — `repository/DiagnosticRepository.kt:124`. (A03)
- War de test avec beaucoup d'éclairs : 3 au plus par joueur et par course — `repository/DiagnosticRepository.kt:475`. (A03)
- 24p (pôle 26) : « Précédent » depuis Positions revient à Intermission, garde le circuit, efface intermission et positions — `screen/addTrack/AddTrackViewModel.kt:168`. (A03)
- « Course suivante » ouverte avant la fin de la restauration des joueurs : la line-up doit se compléter seule — `screen/addTrack/AddTrackViewModel.kt:103`. (A03)
- Récap ouvert, un des 6 joueurs devient engagé : bouton grisé — `screen/addWar/AddWarViewModel.kt:154-162`. (A04)
- Cache d'équipes vide à l'étape Adversaire — `screen/addWar/AddWarScreen.kt:200`. (A04)
- Choix d'un circuit dès l'ouverture de l'édition, avant l'affichage des positions — `screen/editTrack/EditTrackViewModel.kt:84`. (A04)
- Debug › « Mettre à jour les données LariisBot » (nominal, échec, rôle préservé) — `screen/debug/DebugViewModel.kt:324`. (A04)
- Debug › « Migrer les wars officielles », cas nominal (aperçu, décocher, confirmer) : seul l'échec est couvert par CT-17.25 — `screen/debug/DebugViewModel.kt:273-304`. (A04)
- Déconnexion pendant une synchro, puis relance : l'app reste déconnectée et la base vide (O21) ; CT-3.28 ne vérifie que l'absence de crash — `screen/playerProfile/PlayerProfileViewModel.kt:307`, `usecase/FetchUseCase.kt:158`, `:166`. (A05, A09)
- Second appui sur « Basculer… » avant la fin du premier (O22) — `screen/playerProfile/PlayerProfileViewModel.kt:212`. (A05)
- Page des liens sous Android 12 : « Réglage des liens » mène aux notifications sans ouvrir de réglage (CT-3.15 ne vise que Android 12+) — `screen/signup/SignupScreen.kt:95`. (A05)
- Sa propre fiche ouverte depuis l'Annuaire : ni réglages, ni bouton d'allié ou de rôle — `screen/playerProfile/PlayerProfileViewModel.kt:139`, `:155`. (A05)
- Classements triés par winrate ou moyenne quand aucune entrée n'atteint 3 occurrences (équipe 3266, session 62790 iKamZ, « Saison 2 » ou « Saison 3 ») — `screen/stats/ranking/StatsRankingScreen.kt:141`. (A06)
- En-tête Stats et fiche joueur avec un pseudo concaténé « A / B » (CT-7.37 ne couvre que Wars) — `screen/stats/full/StatsFullScreen.kt:145`, `:250`. (A06)
- Changement d'onglet dans Classements : recherche, tri et minimum remis à zéro — `screen/stats/ranking/StatsRankingViewModel.kt:214`. (A06)
- Recherche d'allié après mort du process — `screen/teamProfile/TeamProfileScreen.kt:94`. (A06)
- Rôle abaissé alors que le bouton est encore affiché (ajout d'allié, nouvelle saison) — `screen/teamProfile/TeamProfileViewModel.kt:242`, `:271`. (A06)
- « Résultats → » (Admin ou Leader, aucune war en cours) : « + » affiché, « Voir par période » absent — `screen/RootScreen.kt:319-331`, `screen/warList/WarListScreen.kt:98`. (A07)
- « Tout l'historique » et « Officiels » seul, équipe sans war officielle : texte de l'état vide (O30) — `screen/warList/WarListScreen.kt:139`. (A07)
- Période : filtre changé dans l'écran, puis retour ; le filtre du pôle Wars ne doit pas changer (CT-7.40 ne teste que l'héritage) — `screen/warList/period/PeriodViewModel.kt:184`. (A07)
- Période : « Annuler » dans le sélecteur de date laisse la plage inchangée — `screen/warList/period/PeriodScreen.kt:234`. (A07)
- `war.pb` ou `mkc_*.pb` corrompu : l'app démarre sur la valeur par défaut (CT-3.39 ne couvre que les préférences) — `serializers/WarSerializer.kt:14`. (A07)
- Accueil, vue Moi : une war jouée en partie n'est pas dans les 3 dernières, alors que ses courses comptent dans la position moyenne — `screen/welcome/WelcomeViewModel.kt:141`. (A07)
- Pseudo long dans Profil › Équipe : la pastille de rôle reste entière (O31) — `ui/cells/MKListRow.kt:90-93`. (A08)
- Cellule de war mise à jour quand la table des équipes change (nom ou logo après synchro) ; CT-6.6 et 7.1 ne testent que la pénalité — `ui/cells/WarCellViewModel.kt:48`. (A08)
- Allié engagé dans une war en cours qui devient membre sur MKCentral, puis synchro : il doit rester engagé et la saisie rester possible — `usecase/FetchUseCase.kt:260-262`. CT-4.9 ne couvre qu'un allié non engagé, d'où une variante à lui ajouter. (A09)
- War tout juste créée avec un allié, ouverte sur l'appareil d'un coéquipier avant la première course : 6 joueurs affichés — `usecase/WarPlayersUseCase.kt:63-70`. CT-9.2 ne vérifie pas la line-up : à y ajouter. (A09)
- Équipe MKCentral renvoyée sans joueur ou sans roster mkworld : membres conservés et message d'échec — `usecase/FetchUseCase.kt:212-217`. CT-4.37 couvre seulement la liste des équipes adverses. (A09)
- Premier démarrage avec MKCentral injoignable mais RTDB joignable : tournois récupérés sans relancer l'app — `worker/InitStatsWorker.kt:41-46`. (A09)
- Langue du téléphone autre que FR / EN : « Voir par période » et son calendrier (CT-20.2 ne les parcourt pas) — `screen/warList/period/PeriodScreen.kt:217`. (A10)
- Transfert d'appareil à appareil (Android 12+) : l'app repart déconnectée, sans jeton ni base — `res/xml/data_extraction_rules.xml:4`. (A10)
- Dialogues ⓘ : texte joueur en « Individuelles », texte équipe en « Équipe » (régularité, amplitude), à rapprocher du pôle 14 — `screen/stats/full/StatsFullScreen.kt:443,550`. (A10)
- Appels authentifiés mais invalides : `redirectUri` hors liste, `code` absent ou de plus de 512 caractères → `INVALID_ARGUMENT` ; faux code → `FAILED_PRECONDITION`, sans corps Discord — `functions/index.js:20-25`, `:39-42`, `:50-52`. (A11)
- `revokeDiscordToken` sans session Firebase → `UNAUTHENTICATED` : CT-3.42 ne teste que `exchangeDiscordCode` — `functions/index.js:64`. (A11)
- Rotation du secret : la version courante se connecte, une version antérieure est bloquée par `minimumVersion` (AUDIT A4) — `functions/index.js:11`. (A11)
- Écriture authentifiée acceptée sur chaque chemin prévu : CT-23.2 ne teste que `currentWars`, CT-23.8 est manuel. Ajouter un cas scripté pour `users`, `newAllies`, `wars`, `seasons` et `tags` (`database.rules.json:7,14,21,32,36`). (A13)
- Écriture ou suppression de `seasons/{teamId}` et de `tags` en entier par un compte sans équipe : acceptée aujourd'hui (`database.rules.json:32,36`). CT-23.6 ne couvre que `users`, `wars` et `newAllies` ; CT-23.4 réécrit les saisons à l'identique et ignore `tags`. (A13)
- Valeur mal formée sur un nœud autorisé (ex. `users/{teamId}/{playerId}` sans `id`) : acceptée, faute de `.validate`. (A13)

### Cas à modifier (39)

- § 0.6, « Créer une war de test » : « écrase sans confirmation une war en cours » est faux, la création est refusée — `repository/DiagnosticRepository.kt:436` (CT-17.25 est juste). (A03, A04)
- CT-3.3 : le KO du 20/12 précède le passage par la fonction ; à rejouer. L'attente de 60 s est trop courte : l'auth anonyme, si elle manque encore, s'ajoute aux 60 s de l'appel — `repository/DiscordRepository.kt:39-40`, `datasource/network/DiscordDataSource.kt:43`. (A11)
- CT-3.4 : l'attendu porte sur `REDIRECT_URIS`, mais aucune étape ne lit `functions/index.js` — `functions/index.js:14`. (A11)
- CT-3.17 : `invalid_token` peut ne pas provoquer d'échec (la RFC 7009 prévoit un 200 pour un token inconnu ; comportement de Discord à vérifier). Pour tester une révocation en échec, couper le réseau — `functions/index.js:66`. (A11)
- CT-3.42 : le `grep` porte sur les sources ; pour prouver l'absence du secret, chercher aussi dans l'APK release — `app/build.gradle.kts:32`. (A11)
- CT-5.8, étape 6 : préciser que l'app revient sur l'écran quitté (Profil), pas sur l'Accueil — `extension/ContextExtension.kt:63`. (A01)
- CT-6.1 : ajouter les courses restantes à l'attendu de la bannière — `ui/cells/CurrentWarCell.kt:66`. (A08)
- CT-6.2 : « le nombre de wars/victoires a augmenté de 1 » n'est pas lisible sur l'Accueil, qui n'affiche aucun nombre de wars ; vérifier le winrate, ou le bilan dans Stats — `screen/welcome/WelcomeScreen.kt:398-416`. (A07)
- CT-6.3 : un dump à 0,5 s peut tomber sur le chargement attendu par CT-6.24 ; comparer deux dumps pris après sa fin — `screen/welcome/WelcomeViewModel.kt:187`, `:194`. (A07)
- CT-6.15, étape 2 : « où Larii a couru » → « que Larii a jouées en entier » — `screen/welcome/WelcomeViewModel.kt:141`. (A07)
- CT-6.17 : « valeur absente : « - » » ne s'applique pas ; sans war, Momentum et chiffres clés ne sont pas affichés — `screen/welcome/WelcomeViewModel.kt:134-137`, `WelcomeScreen.kt:158`. (A07)
- CT-7.21 : les joueurs sont en tuiles, 3 par ligne, et non « une ligne par joueur » avec des colonnes ; seuls ceux ayant une war entière sont listés — `screen/warList/period/PeriodScreen.kt:153-158`. (A07)
- CT-9.4 : l'erreur « malformée » est écrite par `FirebaseCrashlytics.log`, pas par `Log` ; la lecture par `logcat` est à revoir — `repository/FirebaseRepository.kt:204`. (A04)
- Pôle 10, en-tête : cible « pour <équipe> » → une colonne par équipe — `screen/currentWar/CurrentWarActionsScreen.kt:127-149`. (A04)
- CT-11.7, CT-11.8 : « 11 course restante » → « 11 courses restantes » (pluriel) — `screen/currentWar/CurrentWarScreen.kt:105`. (A04)
- Pôle 12, en-tête : « confirmation « Valider » » n'existe pas, l'appui valide directement — `screen/currentWar/CurrentWarScreen.kt:247-251`. (A04)
- CT-14.3 : le « Constat recette 20/12 : KO » précède la saison globale, désormais dans le code ; à rejouer. (A06)
- CT-14.8 : les boutons ⓘ n'ont pas le `content-desc` « info » mais le libellé de l'indicateur ; la recherche décrite ne trouve rien — `ui/stats/MKStatInfoButton.kt:49`. (A08)
- CT-14.30 : « Score moy./map » → « Score moy./course » — `app/src/main/res/values-fr/strings.xml:164`. (A06, A10)
- CT-15.31 : préciser que chaque carte Top / Bot disparaît aussi en vue Équipe si toutes ses lignes valent 0 — `ui/stats/MKTopBottomStatsCard.kt:52`. (A08)
- CT-15.32 : ajouter « Joué 0 fois » et « - » dans le bilan en mode Joueur — `screen/stats/opponent/OpponentDetailScreen.kt` (`BalanceCard`). (A06)
- CT-16.5 : à l'étape 4, « Gohna » est déjà allié ; le bouton est donc absent pour tout le monde et le droit du Membre n'est pas testé. Retirer l'allié (étape 5) puis resynchroniser avant l'étape 4 — `screen/playerProfile/PlayerProfileViewModel.kt:123`, `:173`. (A05)
- CT-16.9 : l'étape 3 nomme « Fiche Dash Team » mais donne le chemin de sa propre équipe (874). La recherche d'allié n'est ouverte que depuis Profil › Équipe — `screen/profile/ProfileScreen.kt:50`. (A05)
- CT-17.34 : ligne « OK / KO » absente (cahier L3133-3136). (A05)
- CT-19.11 : « Accueil : son message habituel » → « Aucune war sur cette saison » (l'équipe 3266 a des wars) — `screen/welcome/WelcomeScreen.kt:183`. (A07)
- CT-20.1 : le constat du 20/12 « Tout n'est pas traduit » est à rejouer : les deux fichiers ont aujourd'hui les mêmes clés — `res/values-fr/strings.xml:3-643`. (A10)
- CT-20.5 : retirer « Voir le classement en entier » (étape 4 et attendu), garder « Classement entier → » — `res/values-fr/strings.xml:412`. (A10)
- CT-20.11 : « 1 course restante » vaut pour la carte de score ; la bannière affiche « Courses restantes: 1 » — `ui/cells/CurrentWarCell.kt:68`. (A08)
- CT-21.4 : l'attendu « `retour` : même ordre, aucune war supprimée » est faux sur la saison en cours. L'heure rétablie, la war datée du futur dépasse « maintenant » et sort du filtre ; elle n'est visible que dans « Tout l'historique ». Préciser la saison lue à l'étape 5 — `extension/ListExtension.kt:258`. (A01)
- CT-23.3 : connexion Discord réelle sur build release, `F-Discord` absent des prérequis — `datasource/network/DiscordDataSource.kt:54`. (A11)
- CT-23.5 : nommer aussi l'ancien nœud `debug`, dont le refus est annoncé en T§19. (A13)
- CT-25.3 et CT-25.34 : le libellé est « joué N fois », en minuscule ; un dump comparé avec la casse échoue — `res/values-fr/strings.xml:392`. (A10)
- CT-26.1 : le bouton final est « Confirmer », pas « Valider » — `screen/addTrack/AddTrackScreen.kt:377`. (A03)
- CT-26.5 : le bilan et les séries lisent `outcome()`, mais les marges de victoire / défaite lisent `scoreMargin()` ; préciser que les marges ne suivent pas la même règle — `model/local/Stats.kt:186`. (A02)
- CT-26.15 : l'ordre réel est circuit, **puis** intermission, puis positions ; bouton « Confirmer » — `screen/addTrack/AddTrackViewModel.kt:135`. L'attendu sur `index` reste juste. (A03)
- Intro et Synthèse (L4896-4930) : 566 cas hors N/A annoncés, 575 comptés par les titres ; écarts aux pôles 3, 4, 7, 10 et 14 (inventaire doc)
- Annexe B : rotation et paysage retirés car « verrouillée en portrait », alors que § 0.7 admet la rotation sur grand écran (CT-8.32, 20.4, 20.13) (inventaire doc)
- `docs/recette/test-data/IMPORT.md` (L46) : renvoie à « CT-3.x » pour la synchro, qui est au pôle 4 (inventaire doc)
- Annexe A : 189 des 595 cas n'ont aucune ligne de résultat, et les verdicts précèdent les tickets récents ; à rejouer plutôt qu'à réécrire (inventaire doc)

### Cas obsolètes

Aucun relevé dans les pôles lus.

### Pôles non vérifiés

- Tous les pôles (2 à 27) ont été ouverts par au moins une zone ; aucun n'est entièrement ignoré.
- Lus en partie seulement : pôle 4 (CT-4.1 à 4.3 vus par titres ou par extraits), pôle 24 (CT-24.1 non lu).
- Non vérifiés : § 1 Fumée (renvois aux pôles), § 0 hors § 0.6, annexes A à D (vues par le seul inventaire de la doc).
