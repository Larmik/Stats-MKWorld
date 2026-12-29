# A03 — Repositories et saisie d'une course

Dossiers : `repository/`, `screen/addTrack/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

- `repository/` : seul accès des ViewModels et use cases à RTDB, Room, DataStore, MKCentral, Discord, HLorenzi, ML Kit, Remote Config et WorkManager.
- Il porte les règles d'écriture : lecture avant écriture, délais bornés, local d'abord, alignement de la war locale.
- `screen/addTrack/` : assistant de saisie d'une course de la war en cours (Circuit, Intermission en 24p, Positions, Résumé).

## Fonctionnalités

- Session Firebase anonyme, attendue avant chaque accès RTDB.
- Membres, alliés et rôles ; engagement (`currentWar`) et libération des joueurs.
- War en cours en temps réel, restauration pour son créateur, alignement entre appareils, wars validées hors ligne à renvoyer.
- Saisons : sélection commune à l'app, nouvelle saison, saison 1 à la première war.
- Tournois officiels MKCentral et leur traduction sur l'appareil.
- Tab d'une war 12p : PNG HLorenzi (fond, voile et texte lisibles) ou JPEG local ; enregistrement et partage.
- Outils Debug : adversaires et joueurs non résolus, ids orphelins, migration des wars officielles, transferts, tags de l'overlay, données LariisBot, war de test.
- Saisie d'une course : recherche de circuit, positions joueur par joueur avec annulation unitaire, éclairs (3 au plus), score calculé, envoi unique.

## Éléments clés

- `FirebaseRepository` : RTDB et auth anonyme ; `read()`, `awaitWrite()` (10 s), `listenToCurrentWar`, `syncLocalWar`, `updatePlayerCurrentWar`.
- `DataStoreRepository` : préférences (13 clés) et protos joueur, équipe, war ; marques `unsentCurrentWar`, `pendingWars`, `pendingWarEnds` ; `hostTeamId`.
- `DatabaseRepository` : façade Room ; `lineUpVersion` sous `Mutex`, `observedTeams`, `opponentTeams`.
- `DiagnosticRepository` : actions Debug, dont `manageTransferts` et `createTestWar`.
- `SeasonRepository` : saisons RTDB vers Room, `seasonFilter` global.
- `AllyRepository` : ajout d'un allié, RTDB puis Room.
- `MKCentralRepository` : joueurs, équipes, recherche (2 pages au plus), avatars en séquence.
- `DiscordRepository` : URL d'autorisation PKCE, échange et révocation du token par Cloud Functions.
- `TournamentRepository` / `TranslationRepository` : dernière saison de chaque tournoi, traduction Markdown ML Kit.
- `LorenziRepository` : texte `data`, échappement, style lisible (contraste 4,5).
- `PDFRepository` / `render/TabRenderer` : tab local, MediaStore ou FileProvider.
- `RemoteConfigRepository`, `NotificationRepository`, `WorkerRepository` : version minimale et id debug, permission, enfilage des workers.
- `AddTrackViewModel` / `AddTrackScreen` : état et étapes de l'assistant ; `State.trackMaps`, `positionsComplete`.

## Dépendances et flux

- Utilise : `datasource/{local,network}`, `serializers/`, `extension/`, `worker/UpdateDataWorker`. `DiagnosticRepository` et `TournamentRepository` injectent `MKCentralDataSource` directement (permis par `architecture.md`).
- Utilisé par : tous les ViewModels, `usecase/`, `worker/`.
- Entre repositories : `Firebase` → `DataStore` → `Database` ; `Season` et `Ally` → `Firebase` + `Database` ; `Diagnostic` → `Firebase`, `Database`, `DataStore`, `Ally`.
- Synchro : `FetchUseCase` lit MKCentral et RTDB, écrit Room et DataStore. **Elle écrit aussi les rôles en RTDB** : cf. [review-initiale.md](../review-initiale.md#cahier-de-tests).
- Saisie : war du DataStore + joueurs Room engagés → état → `setCurrentWar` puis `writeCurrentWar`, sous `NonCancellable`.

## Données et intégrations

- RTDB : `users/`, `newAllies/`, `seasons/` (clé = id d'équipe) ; `wars/`, `currentWars/` (clé = id de roster) ; `tags` (écrit seulement).
- Room `mk_db` : joueurs, équipes, wars, saisons, tournois. DataStore : `datastore` et trois protos.
- Services : MKCentral, Discord (via Cloud Functions), HLorenzi (reçoit pseudos, tags, scores, date), ML Kit, Remote Config (`minimumVersion`, `debug_player_id`), Crashlytics.
- Fichiers : `Pictures` par MediaStore (API 29 et plus), sinon `cacheDir/tabs` ; `temp_doc.pdf` supprimé après conversion.
- Aucun secret dans la zone ; le token Discord est gardé dans les préférences (`access_token`).
