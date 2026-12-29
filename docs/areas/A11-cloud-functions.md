# A11 — Cloud Functions : échange OAuth Discord

Dossiers : `functions/`.
Code Kotlin relatif à `app/src/main/java/fr/harmoniamk/statsmkworld/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Garder le client secret Discord hors de l'APK : deux fonctions serveur font les seuls appels Discord qui l'exigent.
Elles échangent le code OAuth contre un token d'accès et révoquent ce token à la déconnexion.
Elles ne tiennent aucun état et ne lisent ni n'écrivent la RTDB.

## Fonctionnalités

- **Connexion via Discord** : `exchangeDiscordCode` rend le seul token d'accès ; le refresh token n'est pas transmis à l'app.
- **Déconnexion** : `revokeDiscordToken` invalide le token chez Discord ; un échec ne bloque pas la déconnexion.
- **Garde-fous** : session Firebase exigée (anonyme acceptée), paramètres contrôlés, `redirectUri` en liste blanche, 10 instances au plus par fonction, 10 appels par `uid` sur 10 minutes (en mémoire, par instance).

## Éléments clés

- `setGlobalOptions` (`functions/index.js:8`) — région `europe-west1`, `maxInstances: 10`.
- `clientId` / `clientSecret` (`:10-11`) — `defineString` et `defineSecret`.
- `REDIRECT_URIS` (`:14`) — liste blanche, à garder identique à `DiscordApi.REDIRECT_URI`.
- `requireAuth`, `requireString` — `unauthenticated`, `resource-exhausted` au-delà du quota ; `invalid-argument` si non-chaîne, vide ou plus de 512 caractères.
- `postDiscord` (`:28`) — POST en Basic, 30 s au plus ; `unavailable` si injoignable, si réponse en erreur : `internal` (401), `resource-exhausted` (429), `unavailable` (5xx), `failed-precondition` sinon.
- `exchangeDiscordCode` (`:46`), `revokeDiscordToken` (`:63`) — fonctions callable exportées.

## Dépendances et flux

- **Connexion** : `SignupViewModel.login` → `DiscordRepository.getToken` (attend l'auth anonyme) → `DiscordDataSource.callFunction` (60 s) → `exchangeDiscordCode` (`code_verifier` PKCE transmis s'il est fourni) → Discord `oauth2/token` → `access_token` → DataStore. L'app appelle ensuite elle-même `users/@me`.
- **Déconnexion** : `PlayerProfileViewModel.onLogout` vide les données locales, puis `DiscordRepository.revokeToken` → `revokeDiscordToken` → Discord `oauth2/token/revoke`.
- **Couplages manuels** : région (`functions/index.js:8` ↔ `datasource/network/DiscordDataSource.kt:44`), URI de retour (`:14` ↔ `api/DiscordApi.kt:13`), noms des fonctions et des champs (`datasource/network/DiscordDataSource.kt:53-56`, `:65`).
- **Anti-CSRF et interception** : le `code_verifier` (PKCE) est créé dans l'app ; le `state` est créé et vérifié dans l'app (`screen/signup/SignupViewModel.kt:102`, `activity/MainViewModel.kt:91`), pas par le serveur.
- **Dépendances npm** : `firebase-functions` 7.4.1 et `firebase-admin` 14.7.0 (dépendance paire obligatoire, non importée). Node 22.

## Données et intégrations

- **Stockage** : aucun côté serveur. Token d'accès en Preferences DataStore côté app.
- **API** : `https://discord.com/api/oauth2/token` et `/oauth2/token/revoke`.
- **Secret** : `DISCORD_API_SECRET` dans Secret Manager de chaque projet Firebase ; ni dans le dépôt, ni dans l'app.
- **Paramètre** : `DISCORD_API_CLIENT` (public), dans `functions/.env.<projet>` en local, ignoré par `.gitignore:43`.
- **Déploiement** : `firebase.json:5-8`, manuel, projet passé par `--project` (pas de `.firebaserc`).
- **Journaux** : chemin et statut, ou nom de l'erreur ; ni code ni token.
