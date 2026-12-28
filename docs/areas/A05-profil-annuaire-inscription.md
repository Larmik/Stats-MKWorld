# A05 — Profil joueur, pôle Profil, Annuaire, inscription

Dossiers : `screen/{playerProfile,profile,registry,signup}/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Entrée dans l'app (présentation, permissions, connexion Discord, ouverture de session) et identité du joueur (fiche, réglages, déconnexion).
Porte aussi le conteneur du pôle Profil (onglets Joueur / Équipe) et l'Annuaire MKCentral.
L'onglet Équipe (`screen/teamProfile/`) et l'écran Debug sont dans d'autres zones.

## Fonctionnalités

- **Inscription** : 7 pages (présentation, ouverture des liens, notifications, Discord, recherche du profil, bienvenue, erreur) ; reprise directe sur « Recherche du profil » avec un code OAuth ou un token local ; « Recommencer » vide le token et revient à la connexion ; bouton « Debug » en build debug.
- **Fiche joueur** (`me` ou id) : avatar ou initiales, pays, pastille de rôle (dont Manager), bio, équipe, dates, code ami Switch, Discord ; message et « Recommencer » si la fiche d'un autre joueur est illisible.
- **Actions sur un autre joueur** : ajout en allié (Admin et Leader), bascule Admin / Membre (Leader seul), mention « déjà allié ».
- **Réglages (`me`)** : rafraîchir (progression par étape), notifications, multi-roster (équipe à plusieurs rosters, popup de redémarrage), Debug / Matrice (`debug_player_id` ou mode matrice), déconnexion confirmée ; version et date de dernière synchro.
- **Annuaire** : joueurs MKCentral (≥ 3 caractères, debounce 300 ms, 2 pages au plus, chargement / erreur / aucun résultat) ; équipes en cache par nom ou tag, sans casse ni accents ; saisies conservées au retour d'un profil.

## Éléments clés

- `SignupViewModel` — `login()` séquentiel lancé dans `init`, `consumedCodes` (un échange par code), `state` OAuth persisté avant l'ouverture du navigateur.
- `SignupScreen` — pager non balayable, piloté par `State.currentPage` (`onPagePassed`).
- `TutorialItem` / `TutorialPage` — enum des pages (textes, Lottie, bouton) et leur rendu.
- `PlayerProfileViewModel` — état de la fiche, rôle, droits, synchro, déconnexion, notifications, multi-roster.
- `PlayerProfileScreen` / `PlayerProfileContent` — fiche autonome et contenu partagé avec le pôle Profil ; `ProfileSwitch` privé.
- `ProfileScreen` — onglets Joueur / Équipe en état local, VM à clés fixes sur `Routes.ME_ID`.
- `RegistryViewModel` / `RegistryScreen` — recherche (`flatMapLatest`), partage `Lazily` pour ne pas relancer au retour.

## Dépendances et flux

- **Utilise** : `LoginUseCase`, `FetchUseCase`, `CurrentRoleUseCase`, `AllyRepository`, `DataStoreRepository`, `DatabaseRepository`, `FirebaseRepository`, `MKCentralRepository`, `DiscordRepository`, `NotificationRepository`, `RemoteConfigRepository` ; `MainActivity` pour la permission ; `ui/cells/ProfileCells`, `PlayerCell`, `TeamCell`, `MKSearchStatus`, `MKLoadError` ; `screen/teamProfile/` (`TeamProfileContent`, `AddAllySheet`).
- **Utilisé par** : `RootScreen` (`Signup`, `Player/Profile/{id}`, `Home/Registry`) et `HomeScreen` (pôle Profil).
- **Connexion** : `requestAuth` → navigateur → lien `statsmkworld.com` → `MainViewModel` valide le `state` → `SignupViewModel(code)` → token → id Discord → `findPlayer` → `getPlayer` → `LoginUseCase.login` → Accueil après 2 s.
- **Fiche** : `mkcPlayer` (DataStore) ou `getPlayer(id)` → équipe en cache, rôle RTDB (repli Room), droits → `mergedStateIn`.
- **Déconnexion** : confirmation (avertissement si `pendingWars` non vide) → purge Room (4 tables) → révocation Discord → `clearAll` → `backToLogin` → pile vidée.

## Données et intégrations

- **DataStore** : `access_token`, `oauth_state`, `lastUpdate`, `matrixMode`, `notificationsEnabled`, `multiRosterEnabled`, `firstTimeAskingNotifications` ; protos joueur, équipe, war.
- **Room** : `Player`, `Team`, `War`, `Season` (lecture, purge à la déconnexion).
- **RTDB** : `users/{teamId}/{id}` (rôle), `newAllies/{teamId}/{id}`.
- **Réseau** : MKCentral (`findPlayer`, `getPlayer`, recherche), Discord OAuth2 (identité ; échange et révocation par les Cloud Functions), Remote Config (`debug_player_id`).
- **Secrets** : aucun client secret dans l'app ; identifiant client Discord lu par `BuildConfig` depuis `local.properties`, consommé hors zone (`api/DiscordApi.kt`) ; aucune valeur en dur dans la zone.
