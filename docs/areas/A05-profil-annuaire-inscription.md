# A05 — Profil joueur, pôle Profil, Annuaire, inscription

Dossiers : `screen/playerProfile/`, `screen/profile/`, `screen/registry/`, `screen/signup/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte l'identité de l'utilisateur : inscription par Discord, fiche joueur, réglages et déconnexion.
Le pôle Profil réunit la fiche du joueur courant et l'onglet Équipe ; la même fiche sert pour tout autre joueur MKCentral.
L'Annuaire cherche joueurs (MKCentral) et équipes (cache Room), et ouvre leurs fiches.

## Fonctionnalités

- **Inscription** en 7 pages : présentation, ouverture des liens, notifications, Discord, recherche du profil, bienvenue, erreur avec « Recommencer ». Reprise par le token local ; un refus des notifications ne bloque pas.
- **Fiche joueur** : photo ou initiales, pays, rôle (Manager distingué de Leader), bio, équipe, dates, code ami, Discord. Données locales d'abord, rôle ensuite ; message et « Recommencer » si MKCentral ne répond pas.
- **Fiche d'un autre joueur** : ajout en allié (Admin et Leader), bascule Admin ↔ Membre (Leader).
- **Réglages** (sa fiche du pôle Profil) : rafraîchir avec étapes, notifications, multi-roster (popup de redémarrage), Debug si autorisé ou en matrice, déconnexion confirmée avec avertissement si une war reste à envoyer ; version et dernière synchro.
- **Annuaire** : joueurs à partir de 3 caractères (chargement, aucun résultat, erreur), équipes par nom ou tag d'équipe et de roster, sans casse ni accents ; saisies conservées au retour.
- **Build debug** : bouton « Debug » sur l'inscription (session sans OAuth).

## Éléments clés

- `PlayerProfileViewModel` : état en deux émissions (local, puis rôle RTDB), allié, rôle, synchro, réglages, déconnexion ; Factory assistée par `id` (`Routes.ME_ID` ou id MKCentral).
- `PlayerProfileScreen` / `PlayerProfileContent` : fiche autonome et contenu partagé avec le pôle ; dialogues, permission de notification.
- `ProfileScreen` : segmenté Joueur / Équipe, sous `AddAllySheet` (fourni par `teamProfile`).
- `RegistryViewModel` : recherche joueurs (`debounce` 300 ms, `flatMapLatest`), filtre local des équipes, partage `Lazily`.
- `RegistryScreen` : pager à 2 onglets, `PlayerCell` partagée, `TeamCell` privée.
- `SignupViewModel` : page courante, échange du code (une fois par code, `consumedCodes`), `state` OAuth, connexion.
- `SignupScreen`, `TutorialPage`, `TutorialItem` : pager piloté par le VM, page générique, textes et animations (l'ordre de l'enum est l'ordre des pages).

## Dépendances et flux

- **Entrées** : `RootScreen` (`Signup`, `Home/Registry`, `Player/Profile/{id}`), `HomeScreen` (pôle Profil), loupe de l'Accueil et des Classements, membres de l'onglet Équipe.
- **Utilise** : `LoginUseCase`, `FetchUseCase`, `CurrentRoleUseCase` ; repositories DataStore, Database, Firebase, MKCentral, Discord, Notification, Ally, Season, RemoteConfig ; `MainActivity` pour la permission.
- **Inscription** : `requestAuth` persiste le `state` → navigateur → `MainViewModel` valide le retour et publie le code → `SignupViewModel` : token → utilisateur Discord → joueur MKCentral → `LoginUseCase.login` → Accueil 2 s après la page de bienvenue.
- **Fiche** : `mkcPlayer` ou `getPlayer(id)` → données locales → `getRole` et `currentRole` → boutons. Relancée par `_retry` (nouvel essai, rafraîchissement) et au retour après plus de 5 s.
- **Déconnexion** : token lu → Room → DataStore → saison par défaut → révocation du token → `Signup`, pile vidée.

## Données et intégrations

- **DataStore** : joueur et équipe (protos), token Discord, `state` OAuth, dernière synchro, notifications, multi-roster, matrice, wars à envoyer.
- **Room** : joueurs (rôle, allié), équipes ; les tables équipes, joueurs, wars et saisons sont vidées à la déconnexion.
- **RTDB** : `users/{teamId}/{id}` (lecture et bascule du rôle), `newAllies/{teamId}/{id}` (ajout, via `AllyRepository`).
- **Réseau** : MKCentral (`findPlayer`, `getPlayer`, recherche plafonnée à 2 pages) ; Discord (autorisation, `users/@me`) ; Cloud Functions pour l'échange et la révocation du token (60 s au plus).
- **Configuration** : Remote Config `debug_player_id` ; `DISCORD_API_CLIENT` dans `local.properties` ; secret Discord côté Secret Manager. Aucun secret dans la zone.
