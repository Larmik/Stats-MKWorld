# A03 — Repositories, création de war, saisie de course

Dossiers : `repository/`, `screen/addTrack/`, `screen/addWar/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

- Couche données de l'app : accès unique des ViewModels à RTDB, Room, DataStore, MKCentral, Discord, HLorenzi, ML Kit, Remote Config et WorkManager.
- Deux assistants de saisie du graphe racine : création d'une war (`AddWar`) et ajout d'une course à la war en cours (`AddTrack`).
- Outils de diagnostic et de réparation des données de production, réservés à l'écran Debug (`DiagnosticRepository`).

## Fonctionnalités

- **Créer une war** (Admin / Leader) : Adversaire (recherche nom, tag, roster ; sélecteur de roster inline) → 6 joueurs → Récap avec tournoi optionnel. Refus prévus : rôle insuffisant, pas de roster, war existante, hors ligne, équipe absente, saison illisible. 24p codé mais masqué.
- **Saisir une course** : Circuit (recherche par tag ou libellé) → Intermission (24p) → Positions joueur par joueur avec annulation unitaire → Résumé (score, éclairs 0 à 3) → Confirmer. Écriture réservée au créateur.
- **Saisons** : filtre global, clôture + ouverture, saison 1 automatique à la première war.
- **Alliés** : ajout RTDB puis Room.
- **Tournois officiels** : synchro MKCentral et traduction sur l'appareil, Markdown préservé.
- **Tab** : rendu HLorenzi (contraste adapté au fond) ou local (PDF → JPEG), écriture pour le partage (Pictures dès Android 10, cache avant).
- **Debug** : adversaires inconnus, joueurs manquants, migration des wars officielles, transferts, tags, war de test.

## Éléments clés

- `FirebaseRepository` : RTDB et auth anonyme ; ponts `awaitSnapshot` / `awaitWrite` bornés à 10 s ; `listenToCurrentWar` en temps réel.
- `DatabaseRepository` : façade Room ; `getTeam` (teamId, sinon rosterId) ; `opponentTeam(s)` avec repli « Équipe inconnue ».
- `DataStoreRepository` : préférences + protos joueur, équipe, war en cours ; `clearAll` à la déconnexion.
- `SeasonRepository` : saisons RTDB → Room, saison sélectionnée globale (`seasonFilter`).
- `DiagnosticRepository` (487 lignes) : outils Debug, table `opponentOverrides`, calendrier officiel en dur.
- `AllyRepository` : ajout d'allié partagé.
- `TournamentRepository` / `TranslationRepository` : données officielles et traduction ML Kit.
- `LorenziRepository` : requête du tab, échappement du texte, calcul de voile WCAG.
- `PDFRepository` / `render/TabRenderer` : écriture MediaStore ou FileProvider / rendu `View` du tab.
- `MKCentralRepository`, `DiscordRepository` : délégation aux data sources ; `getAvatars` en séquence.
- `RemoteConfigRepository`, `NotificationRepository`, `WorkerRepository` : version minimale et id debug, état des notifications, enfilage des workers.
- `AddWarViewModel` : wizard 3 étapes, `createWar` avec garde `isCreating`.
- `AddTrackViewModel` : wizard 3 ou 4 étapes, score de manche, écriture de la course.

## Dépendances et flux

- **Utilise** : `datasource/{local,network}` (A01), `extension/` (`mergedStateIn`, `withTracks`, `isCreator`, `mkWorldRosters`), `model/*` (A02), `CurrentRoleUseCase`, `MKWorkerBuilder` (A08), composants `ui/` (A07, A08).
- **Utilisé par** : tous les ViewModels, `FetchUseCase`, `LoginUseCase`, `WarPlayersUseCase`, workers, `MainViewModel` ; `DiagnosticRepository` par `DebugViewModel` seul.
- **Création de war** : à l'ouverture, `currentWar` de `users` / `newAllies` recopiés en Room ; au clic, saisie figée → équipe (proto) → rôle RTDB → roster (proto joueur) → war locale → `currentWars/{rosterId}` (5 s) → équipe relue → saison 1 → `currentWar` de chaque joueur (RTDB puis Room) → proto war → `currentWars/{rosterId}` → écran War en cours.
- **Ajout de course** : proto war + proto équipe + joueurs Room (`currentWar == war.id`) → `War.withTracks` → `currentWars/{rosterId}` → proto war → retour.
- **Contrat externe** : `currentWars/` et `tags/` sont lus par WarOverlay.

## Données et intégrations

- **RTDB** : `users`, `newAllies`, `wars`, `currentWars`, `seasons`, `tags`. Accès après auth anonyme.
- **Room** : joueurs, équipes, wars, saisons, tournois (via les `*LocalDataSource`).
- **DataStore** : préférences `datastore` (dont le token Discord), protos joueur, équipe et war.
- **Réseau** : MKCentral, Discord OAuth2, `gb2.hlorenzi.com` (pseudos, tags et date envoyés à un tiers).
- **SDK** : Firebase RTDB, Auth, Crashlytics, Remote Config (`minimumVersion`, `debug_player_id`, défauts dans `res/xml/remote_config_defaults.xml`) ; ML Kit Translate (modèle en Wi-Fi) ; WorkManager.
- **Fichiers** : `Pictures/` (MediaStore) ou, sous API 29, `cacheDir/tabs/` (FileProvider), `cacheDir/temp_doc.pdf`.
- **Secrets** : aucun en dur dans la zone ; ceux de Discord sont consommés par `DiscordDataSource` (`BuildConfig`).
