# A03 — Repositories et saisie d'une course

Dossiers : `repository/`, `screen/addTrack/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

`repository/` est la couche de données de l'app : elle agrège RTDB, Room, DataStore, MKCentral, Discord, HLorenzi, ML Kit, Remote Config et WorkManager derrière des interfaces Hilt.
Elle porte aussi la logique métier à consommateur unique : saisons, ajout d'allié, diagnostics Debug, tournois, rendu et écriture du tab.
`screen/addTrack/` est l'assistant de saisie d'une course dans la war en cours (Circuit → Intermission en 24p → Positions → Résumé).

## Fonctionnalités

- **Saisie d'une course** : recherche de circuit (nom localisé ou tag, sans casse ni accents), positions joueur par joueur, passage automatique au résumé, éclairs 0 à 3 par joueur, score calculé, envoi unique. Le retour annule la dernière position ; « Précédent » et le stepper réinitialisent l'étape rejointe.
- **Intermission** (24p) : 2ᵉ circuit optionnel, limité aux circuits qui mènent au circuit choisi.
- **War en cours** : écriture, écoute temps réel, suppression, estampille du créateur, restauration de ses droits sur un appareil vidé.
- **Membres et alliés** : création / mise à jour au login sans perte de rôle, bascule de rôle, engagement et libération des joueurs, ajout d'allié RTDB puis Room.
- **Saisons** : sélection globale, synchro, nouvelle saison (clôture 23:59, début lendemain 00:01, heure locale), saison 1 à la première war.
- **Tab** : image HLorenzi (3 styles, texte et voile choisis selon le contraste) ou rendu local ; enregistrement pour partage (MediaStore, ou cache + FileProvider avant Android 10).
- **Tournois** : dernière saison mkworld de chaque tournoi, textes traduits sur l'appareil.
- **Annuaire** : recherche MKCentral, 2 pages au plus, dédoublonnée ; avatars en séquence.
- **Debug** : adversaires inconnus (diagnostic, réattribution, suppression), joueurs manquants, migration des wars officielles, war de test, tags, transferts.
- **Démarrage** : version minimale et id debug (Remote Config, fetch borné à 3 s), état des notifications, enfilage des workers.

## Éléments clés

- `FirebaseRepository` : seul accès RTDB + auth anonyme ; `awaitSnapshot` / `awaitWrite` bornés à 10 s ; `null` = échec, liste vide = nœud absent.
- `DataStoreRepository` : préférences (`PrefKeys`) + 3 protos (joueur, équipe, war) ; `hostTeamId`, `consumeOAuthState`, `clearAll`.
- `DatabaseRepository` : façade des 5 data sources Room ; `opponentTeam(s)`, `unknownTeamName`.
- `SeasonRepository` : filtre global `seasonFilter`, `fetchSeasons`, `startNewSeason`, `startFirstSeasonIfNone`.
- `DiagnosticRepository` : outils Debug (un seul consommateur, `DebugViewModel`) ; `opponentOverrides` et calendrier officiel figés.
- `AllyRepository` : ajout d'allié partagé par deux VM.
- `LorenziRepository` : texte `data`, échappement `lorenziSafe`, `readableStyle` (contraste WCAG).
- `PDFRepository` + `render/TabRenderer` : écriture de l'image / rendu du gabarit `tab_pdf`.
- `TournamentRepository`, `TranslationRepository` : MKCentral → Room, ML Kit.
- `MKCentralRepository`, `DiscordRepository` : accès des VM aux data sources réseau.
- `RemoteConfigRepository`, `NotificationRepository`, `WorkerRepository` : façades système.
- `AddTrackViewModel` : état de l'assistant, `onStepChange`, `onUndoLastPosition`, `onValidate`.
- `AddTrackScreen` : 4 étapes, `MKStepper`, `MKTrackCell`, `PositionCell`, `PlayerShockCell`.

## Dépendances et flux

- Repositories → `datasource/local` (Room), `datasource/network` (Retrofit), SDK Firebase / ML Kit / WorkManager, `extension/`, `serializers/`.
- Entre repositories : `Firebase` → `DataStore` ; `Season`, `Ally` → `Firebase` + `Database` ; `Diagnostic` → `Firebase`, `Database`, `DataStore`, `Ally` ; `Tournament` → `Database`, `Translation`.
- Consommateurs : tous les ViewModels, `FetchUseCase`, `LoginUseCase`, `CurrentRoleUseCase`, `WarPlayersUseCase`, les deux workers.
- Saisie : DataStore `war` + `mkcTeam` → état ; joueurs = Room où `currentWar` = id de la war ; confirmation → `War.withTracks` → `currentWars/{roster}` puis DataStore → `backToWar`.
- `currentWars` est lu par l'overlay OBS ; `tags/` n'est écrit que par l'action Debug.

## Données et intégrations

- **RTDB** : `users`, `newAllies`, `seasons` (par équipe) ; `wars`, `currentWars` (par roster) ; `tags`. Règles : `database.rules.json`.
- **DataStore** : préférences `datastore` (9 clés), protos joueur, équipe, war en cours. **Room** : 5 tables via `DatabaseRepository`.
- **Remote Config** : `minimumVersion`, `debug_player_id` ; défauts `res/xml/remote_config_defaults.xml`.
- **Réseau** : MKCentral, Discord (token en préférences), HLorenzi (pseudos, tags et scores envoyés à un tiers), ML Kit (modèle ~30 Mo, Wi-Fi).
- **Fichiers** : MediaStore Pictures, `cacheDir/tabs` + FileProvider, `cacheDir/temp_doc.pdf`.
- **Secrets** : aucun dans la zone ; identifiants Discord via `BuildConfig` côté data source.
