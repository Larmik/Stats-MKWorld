# A07 — Profil joueur, pôle Profil, Annuaire, Onboarding (signup)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Porte l'entrée dans l'app (onboarding + login Discord → MKCentral → Firebase → premier fetch), le pôle
Profil (onglets Joueur / Équipe, réglages, déconnexion), la fiche joueur autonome (y compris d'un autre
joueur : ajout en allié, bascule de rôle) et l'Annuaire (recherche joueurs MKCentral / équipes locales).

## Fonctionnalités

- **Onboarding** (`TutorialItem`, 7 pages, pager non scrollable) : START → OPEN_APP (réglage « ouvrir
  par défaut », API ≥ 31) → NOTIFICATIONS → AUTH (ouvre l'URL OAuth Discord dans le navigateur) →
  FIND_PLAYER → WELCOME ; page ERROR (Réessayer = efface le token, retour AUTH).
- **Login** (`SignupViewModel.state`) : code OAuth → token Discord (DataStore) ou token local déjà
  présent → `users/@me` → recherche MKCentral par id Discord → joueur complet → Auth anonyme Firebase →
  `setMKCPlayer` → `fetchTeam`, `fetchAllies`, `fetchTeams`, `fetchSeasons` → écriture `users/{teamId}`
  (rôle 2 si leader MKCentral, sinon 0) → joueur Room → `fetchWars` par roster mkworld → `lastUpdate`
  → page WELCOME 2 s → Home.
- **Pôle Profil** (`ProfileScreen`) : segmented Joueur/Équipe (état local `rememberSaveable`), réutilise
  `PlayerProfileContent` / `TeamProfileContent` sur `"me"` ; héberge le bottom sheet « Ajouter un ally »
  (recherche portée par `TeamProfileViewModel`).
- **Fiche joueur** (`PlayerProfileContent`) : carte identité (avatar, drapeau, pays, pastille de rôle,
  bio, badge), carte Informations (équipe, membre depuis, code ami Switch, Discord, inscription, rôle).
  - Autre joueur : « Ajouter en tant qu'ally » si hors rosters mkworld de l'équipe et pas déjà allié ;
    « Basculer admin/membre » visible seulement si le joueur courant est Leader (Firebase role == 2),
    cible non Leader et membre d'un roster mkworld de l'équipe.
  - « Moi » : réglages — Rafraîchir (refetch complet avec loader par étape), Notifications (switch),
    Multi-roster (si l'équipe a > 1 roster mkworld), Debug (joueur `debug_player_id` (Remote Config) ou matrix mode),
    Déconnexion (confirmation) ; ligne version + date de dernière synchro.
- **Annuaire** (`RegistryScreen`) : onglets Joueurs (recherche MKCentral ≥ 3 caractères, toutes pages
  agrégées) / Équipes (filtre local nom/tag sur les équipes Room) ; clic → fiche joueur / équipe.

## Éléments clés

- `SignupViewModel` — VM assisté (`code` OAuth) ; tout le login est une chaîne de flow sous `stateIn`.
- `SignupScreen` — pager + effets (permission notif, avancée de page) ; construit l'URL OAuth Discord.
- `TutorialItem` — enum des pages (titres/textes/boutons `@StringRes`, Lottie, image).
- `TutorialPage` — carte d'une page (fond noir, bordure blanche, `MKButton`).
- `PlayerProfileViewModel` — VM assisté (`id` ou `"me"`) : état fiche, ally, rôle, refresh, logout, réglages.
- `PlayerProfileScreen` / `ColumnScope.PlayerProfileContent` — fiche autonome / contenu mutualisé avec le pôle.
- `ProfileScreen` — pôle Profil, crée les deux VM (`key = "me-player-profile"` / `"me-team-profile"`).
- `RegistryViewModel` / `RegistryScreen` — recherche joueurs MKCentral, filtre équipes locales.

## Dépendances et flux

- Utilise : `DataStoreRepository` (mkcPlayer, mkcTeam, accessToken, lastUpdate, matrixMode, notifEnabled,
  multiRosterEnabled), `FirebaseRepository` (getUser, writeUser, writeAlly, signInAnonymously),
  `DatabaseRepository` (players, teams, wars, seasons, clear*), `FetchUseCase` (fetchPlayer/Team/Allies/
  Teams/Wars), `SeasonRepository.fetchSeasons`, `NotificationRepository` (notificationsEnabled,
  requestAuthorization), **directement** `DiscordDataSource` et `MKCentralDataSource` ; UI : `BaseScreen`,
  `MKButton`, `MKDialog`, `MKLoaderDialog`, `MKSegmentedSelector`, `MKTextField`, `MKBottomSheet`,
  `ui/cells/Profile*`, `PlayerCell`, `TeamCell`, `StatCard`, `LottieAnimComposable`.
- Utilisé par : `RootScreen` (routes `Signup`, `Home/Registry`, `Player/Profile/{id}`) et `HomeScreen`
  (route `Home/Profile`, `onBack = backToWelcome`).
- Couplage Activity : les écrans lisent `MainActivity.notificationPermissionLauncher` et
  `sharedNotificationsGranted` ; la branche de `NotificationRepository.requestAuthorization` qui lance le
  launcher via `currentActivity` ne s'exécute jamais (TECHNICAL.md § 11, audit B28).
- Flux login : Discord (token, user) → MKCentral (findPlayer, getPlayer) → DataStore → MKCentral via
  FetchUseCase → Room + Firebase `users/{teamId}` → navigation `Home`.
- Flux logout : clear Room (teams, players, wars, seasons) → revoke Discord → clear DataStore player/team
  → navigation `Signup`.

## Données et intégrations

- Discord OAuth2 : URL d'autorisation construite en dur dans `SignupScreen.kt` (client_id, redirect
  `https://statsmkworld.com`, scopes `identify guilds email guilds.members.read openid`) ; échange du
  code et revoke via `DiscordDataSource` (secret client dans `BuildConfig`, issu de `local.properties`).
- MKCentral : `findPlayer` (par id Discord), `getPlayer`, `searchPlayers` paginé ; avatars préfixés à la
  main `https://mkcentral.com`.
- Firebase RTDB : `users/{teamId}/{playerId}` (lecture du rôle, écriture `setValue`), `newAllies/{teamId}`
  (ajout ally) ; Auth anonyme ; Crashlytics (log d'échec d'auth).
- Room : players (allié `rosterId = "-1"`), teams, wars, seasons.
- DataStore : token Discord, joueur/équipe MKC (proto), préférences (lastUpdate, notif, multi-roster, matrix).
- Système : permission `POST_NOTIFICATIONS`, `ACTION_APPLICATION_DETAILS_SETTINGS`,
  `ACTION_APP_OPEN_BY_DEFAULT_SETTINGS`.
