# A11 — Cloud Functions (`functions/`)

Dossiers : `functions/`.
Chemins depuis la racine du dépôt ; code Kotlin relatif à `app/src/main/java/fr/harmoniamk/statsmkworld/`, ressources à `app/src/main/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Backend minimal de la connexion Discord : échange du code OAuth2 et révocation du token.
Seul détenteur du client secret Discord, qui n'est donc plus embarqué dans l'APK.
Aucun accès à la RTDB, aucune donnée persistée.

## Fonctionnalités

- Connexion Discord : échange du code d'autorisation contre un token d'accès, avec PKCE facultatif (`functions/index.js:64`).
- Déconnexion et « Recommencer » : révocation du token côté Discord (`functions/index.js:86`).
- Protection : session Firebase exigée (anonyme acceptée), quota de 10 appels par uid sur 10 min, paramètres bornés à 512 caractères, URI de retour en liste blanche.

## Éléments clés

- `setGlobalOptions` (l.8) : région `europe-west1`, `maxInstances: 10` (par fonction).
- `requireAuth` (l.21) : refuse sans `request.auth`, puis applique le quota en mémoire `recentCalls` et purge les uid inactifs.
- `requireString` (l.34) : chaîne non vide, 512 caractères au plus.
- `postDiscord` (l.42) : POST en Basic auth, délai de 30 s, traduction du statut HTTP en `HttpsError`, journaux sans donnée sensible.
- `exchangeDiscordCode` (l.64) : `{code, redirectUri, codeVerifier?}` → `{access_token}` ; le refresh token n'est pas rendu.
- `revokeDiscordToken` (l.86) : `{token}` → `{}`.

## Dépendances et flux

- Connexion : `SignupViewModel` → `DiscordRepository.getToken` (attend `signInAnonymously()`) → `DiscordDataSource.callFunction` (60 s) → `exchangeDiscordCode` → `discord.com/api/oauth2/token`.
- Révocation : `PlayerProfileViewModel:361` et `SignupViewModel:137` → `DiscordRepository.revokeToken` → `revokeDiscordToken` → `discord.com/api/oauth2/token/revoke`.
- `users/@me` est appelé directement par l'app, sans passer par les fonctions.
- Valeurs partagées, alignées à ce jour : région (`index.js:8` / `DiscordDataSource.kt:44`), URI de retour (`index.js:14` / `DiscordApi.kt:13`), noms des fonctions et des champs.
- Aucun lien avec `database.rules.json` : les fonctions ne lisent ni n'écrivent la RTDB.

## Données et intégrations

- API : Discord OAuth2. SDK : `firebase-functions` 7.4.1, `firebase-admin` 14.7.0 (non importé par le code, mais dépendance pair requise de `firebase-functions`), Node 22.
- État : `Map` en mémoire, perdue à l'arrêt de l'instance.
- Configuration (emplacements) : secret `DISCORD_API_SECRET` dans Secret Manager ; paramètre `DISCORD_API_CLIENT` dans `functions/.env.<projet>`, ignoré par git (`.gitignore`), jamais commité, lecture refusée dans `.claude/settings.json`.
- Déploiement manuel, déclaré dans `firebase.json:5` ; pas de `.firebaserc` suivi.
