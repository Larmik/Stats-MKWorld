# A05 — Profil, fiche joueur, annuaire, inscription

Dossiers : `screen/playerProfile/`, `screen/profile/`, `screen/registry/`, `screen/signup/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte l'entrée dans l'app (tutoriel, OAuth Discord, identification MKCentral), l'identité et les réglages du joueur, et l'annuaire MKCentral.
C'est aussi le point de sortie (déconnexion, effacement local) et le déclencheur manuel de la synchro.
Le pôle Profil assemble la fiche joueur de cette zone et la fiche équipe de `teamProfile/`.

## Fonctionnalités

- Onboarding en 7 pages pilotées par le VM : présentation, liens, notifications, Discord, recherche, bienvenue, erreur avec « Recommencer ».
- Connexion Discord : `state` et PKCE générés à chaque demande, reprise avec le token local, code jamais échangé deux fois.
- Fiche joueur : identité, informations, rôle (« Manager » compris) ; données locales d'abord, rôle ensuite ; erreur et nouvel essai pour un autre joueur.
- Actions sur un autre joueur : ajout en allié (Admin et Leader), bascule Admin / Membre (Leader).
- Réglages (soi) : rafraîchir, notifications, multi-roster (redémarrage), Debug / Matrice sous condition, déconnexion confirmée avec avertissement de war à envoyer.
- Pôle Profil : onglets Joueur / Équipe en état interne ; sheet « Ajouter un allié ».
- Annuaire : joueurs (MKCentral, dès 3 caractères, 2 pages au plus) et équipes (Room, nom ou tag d'équipe et de roster).
- Build debug : bouton « Debug » de l'inscription (session sans OAuth).

## Éléments clés

- `SignupViewModel` : login séquentiel dans `init`, `consumedCodes`, page courante, `requestAuth`, `onRetry`.
- `SignupScreen`, `TutorialItem`, `TutorialPage` : pager non glissable, permission de notification, ouverture du navigateur et des réglages.
- `PlayerProfileViewModel` : source à deux émissions (`transform` + `mergedStateIn`), bascule de rôle, allié, synchro, déconnexion, réglages.
- `PlayerProfileContent` : contenu partagé entre le pôle Profil et la route `Player/Profile/{id}`.
- `ProfileScreen` : assemble `PlayerProfileContent`, `TeamProfileContent` et `AddAllySheet`.
- `RegistryViewModel` / `RegistryScreen` : recherche avec debounce de 300 ms et annulation, filtre local normalisé, `TeamCell` privée.

## Dépendances et flux

- Utilise : `LoginUseCase`, `FetchUseCase` (`fetchData`, `closeSession`), `CurrentRoleUseCase`, `AllyRepository`, repositories DataStore, Database, Firebase, MKCentral, Discord, Notification, RemoteConfig, Season ; `MainActivity` pour la permission.
- Utilisé par : `RootScreen` (`Signup`, `Home/Registry`, `Player/Profile/{id}`), `HomeScreen` (pôle Profil).
- Connexion : navigateur → `MainViewModel.signupCode` → `SignupViewModel` (Cloud Function → `users/@me` → `findPlayer` → `getPlayer` → `LoginUseCase`) → `Home`.
- Fiche : DataStore (moi) ou MKCentral (autre) + équipe, joueurs Room et réglage → état local → rôle RTDB → boutons.
- Déconnexion : `closeSession` (hors synchro) efface Room et DataStore, remet la saison par défaut, révoque le token, puis navigue.

## Données et intégrations

- RTDB : lit `users/{teamId}/{id}` (rôle), écrit `role` et `newAllies/{teamId}/{id}`.
- Room : joueurs et équipes ; vidée à la déconnexion. DataStore : protos joueur / équipe, token Discord, `oauth_state`, `oauth_verifier`, `lastUpdate`, notifications, multi-roster, matrice, `pendingWars`.
- MKCentral (`registry/players`, `registry/players/{id}`), Discord (`users/@me`), Cloud Functions `exchangeDiscordCode` / `revokeDiscordToken`.
- Remote Config `debug_player_id` ; `BuildConfig.DISCORD_API_CLIENT` depuis `local.properties`. Aucun secret en dur dans la zone.
