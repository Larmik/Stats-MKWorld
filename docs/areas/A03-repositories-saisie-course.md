# A03 — Repositories et saisie d'une course

Dossiers : `repository/`, `screen/addTrack/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

- Couche données : chaque repository est la façade d'une source (Room, DataStore, RTDB, MKCentral, Discord, HLorenzi, ML Kit, WorkManager) ou agrège plusieurs sources pour un domaine (saisons, alliés, tournois, diagnostics).
- `screen/addTrack/` : assistant de saisie d'une course de la war en cours, seul écran de la zone.
- Toute donnée de l'app, lue ou écrite, passe par cette zone.

## Fonctionnalités

- **Saisie d'une course** : Circuit → (Intermission en 24p) → Positions → Résumé. Recherche sans accent ni casse, par nom ou tag ; positions joueur par joueur ; retour = annule la dernière position ; éclairs 0 à 3 par joueur ; envoi unique ; line-up différente de 6 = saisie bloquée avec message.
- **Session et préférences** : joueur, équipe, war en cours, token Discord, `state` OAuth à usage unique, matrice, notifications, multi-roster, marques de wars à renvoyer ; effacement complet à la déconnexion.
- **War en cours partagée** : écoute temps réel, écriture, reprise des droits du créateur, engagement et libération des joueurs.
- **Saisons** : synchro, nouvelle saison (clôture le jour même à 23:59, début le lendemain à 00:01, heure locale), saison 1 automatique à la première war, saison sélectionnée commune à l'app.
- **Alliés** : ajout en RTDB puis en Room.
- **Tournois** : dernière saison mkworld de chaque tournoi, traduction sur l'appareil.
- **Tab** : image locale (PDF → JPEG), image HLorenzi (PNG), écriture pour le partage.
- **Debug** : adversaires inconnus, réattribution, suppression, ids orphelins, joueurs manquants, wars officielles, war de test, tags, transferts.
- **Démarrage** : version minimale et id de debug (Remote Config), synchro périodique et ponctuelle.

## Éléments clés

- `FirebaseRepository` : accès RTDB et auth anonyme ; lecture `null` = échec, écritures attendues 10 s, écritures live non attendues.
- `DataStoreRepository` : préférences (`PrefKeys`) et 3 protos ; `hostTeamId` (cache, Room, puis rosters du compte).
- `DatabaseRepository` : façade des 5 data sources Room ; `opponentTeams`, `unknownTeamName`, `observedTeams` (flux partagé).
- `SeasonRepository` : saisons RTDB → Room et `seasonFilter` global.
- `DiagnosticRepository` : outils Debug, table `opponentOverrides` et calendrier officiel en dur.
- `MKCentralRepository` : recherche de joueurs (2 pages max), avatars en séquence, délégation simple sinon.
- `DiscordRepository` : OAuth2 par les Cloud Functions, session Firebase attendue avant l'appel.
- `TournamentRepository` / `TranslationRepository` : synchro et traduction Markdown ligne à ligne.
- `LorenziRepository` : texte `data`, échappement, fond JPEG et voile de contraste WCAG.
- `PDFRepository` / `render/TabRenderer` : écriture du fichier / rendu des gabarits `tab_pdf` et `tab_player_row`.
- `RemoteConfigRepository`, `NotificationRepository`, `WorkerRepository`, `AllyRepository` : façades courtes.
- `AddTrackViewModel` : étapes, positions, éclairs, score, écriture ; `AddTrackScreen` : stepper et 4 étapes.

## Dépendances et flux

- Utilise : `datasource/local`, `datasource/network`, SDK Firebase, DataStore, WorkManager, ML Kit, `extension/`, `model/`.
- Utilisée par : tous les ViewModels, `FetchUseCase`, `LoginUseCase`, `WarPlayersUseCase`, `CurrentRoleUseCase`, les workers.
- Dépendances internes : Firebase → DataStore → Database ; Season et Ally → Firebase + Database ; Diagnostic → Firebase, Database, DataStore, Ally + data source MKCentral ; Discord → Firebase.
- Course saisie : `dataStoreRepository.war` + `mkcTeam` + joueurs Room (`currentWar == war.id`) → `State` ; « Confirmer » → `War.withTracks` → DataStore, puis `currentWars/{teamHost}`, sous `NonCancellable` → `backToWar`.
- War validée : `writeWar(war)` non attendue ; son accusé retire les marques `pendingWars` et `pendingWarEnds`.

## Données et intégrations

- **RTDB** : `users/{teamId}`, `newAllies/{teamId}`, `wars/{rosterId}`, `currentWars/{rosterId}`, `seasons/{teamId}`, `tags`. `currentWars` et `tags` sont lus par WarOverlay.
- **Room** (`mk_db`) : joueurs, équipes, wars, saisons, tournois. **DataStore** : `datastore` (11 clés), `mkc_player.pb`, `mkc_team.pb`, `war.pb`.
- **Remote Config** : `minimumVersion`, `debug_player_id` ; défauts dans `res/xml/remote_config_defaults.xml`.
- **Réseau** : MKCentral (séquentiel), Discord et Cloud Functions, `gb2.hlorenzi.com` (pseudos, tags, scores et date envoyés).
- **ML Kit Translate** : modèle d'environ 30 Mo, Wi-Fi, attente 60 s.
- **Fichiers** : MediaStore `Pictures` (API ≥ 29), sinon `cacheDir/tabs/` par FileProvider ; `cacheDir/temp_doc.pdf` temporaire.
- **Secrets** : aucun dans la zone ; le token Discord est en préférences (`access_token`).
