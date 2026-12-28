# A13 — Racine du dépôt (build Gradle, règles RTDB, config Firebase, `CLAUDE.md`)

Dossiers : fichiers de la racine du dépôt.
Code Kotlin relatif à `app/src/main/java/fr/harmoniamk/statsmkworld/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Configuration commune du build (plugins, dépôts, drapeaux AGP) et du déploiement Firebase (règles RTDB, source des Cloud Functions).
Frontière d'accès aux données partagées entre l'app et les lecteurs externes : `database.rules.json`.
Protection contre le suivi de secrets et d'artefacts (`.gitignore`), consignes de travail de Claude Code (`CLAUDE.md`).

## Fonctionnalités

- **Accès RTDB** : lecture de toute la base et écriture nœud par nœud, pour tout compte Firebase authentifié, anonyme compris.
- **Refus par défaut** : écriture à la racine, sur un nœud inconnu (dont l'ancien `debug`), ou sur `users/{teamId}`, `newAllies/{teamId}` et `wars/{rosterId}` en entier.
- **Déploiement** : `firebase deploy --only database` ou `--only functions`, projet toujours passé par `--project` (aucun `.firebaserc` suivi).
- **Build** : un module `:app`, neuf plugins déclarés sans être appliqués, dépôts Google et Maven Central.

## Éléments clés

- `database.rules.json` — `.read` racine (L3) ; `.write` sur `users/{teamId}/{playerId}` (L7), `newAllies/{teamId}/{playerId}` (L14), `wars/{rosterId}/{warId}` (L21), `currentWars/{rosterId}` (L27), `seasons/{teamId}` (L32), `tags` (réservé aux UID de `tagWriters/`). `.validate` de forme sur chaque nœud écrit.
- `firebase.json` — chemin des règles RTDB ; `functions/` et ses exclusions de déploiement.
- `build.gradle.kts` — plugins par `alias(libs.plugins.…) apply false`.
- `settings.gradle.kts` — dépôts des plugins (Google filtré par groupes) et des dépendances ; module `:app`.
- `gradle.properties` — JVM 2 Go, AndroidX, classe R non transitive, opt-out AGP 9 (`builtInKotlin`, `newDsl`).
- `.gitignore` — secrets, keystores, builds, journaux, `tmp/`, fichiers de recette générés.
- `CLAUDE.md` — projet, layout, build, règles transverses, tickets et git.

## Dépendances et flux

- `gradle/libs.versions.toml` (A12) → `build.gradle.kts` → `app/build.gradle.kts` (A10).
- App → RTDB : tous les accès passent par `repository/FirebaseRepository.kt`. Chaque chemin écrit (L151-338) a une règle qui l'autorise.
- Les lectures ciblées et l'écouteur de war s'authentifient d'abord en anonyme (`repository/FirebaseRepository.kt:131-135`, `:193`).
- WarOverlay lit `currentWars/{rosterId}` et `tags`, après auth anonyme (`data-war-overlay.md`).
- `firebase.json` → `functions/index.js` (A11), appelé par l'app pour l'échange et la révocation Discord.

## Données et intégrations

- RTDB : six nœuds, listés ci-dessus. Mêmes règles versionnées pour la base de test et la production.
- Firebase : Realtime Database, Auth anonyme, Cloud Functions. Aucun émulateur configuré.
- Emplacements de secrets ignorés par git : `local.properties`, `google-services.json`, `GoogleService-Info*.plist`, keystores et clés, `.env` et `.env.*` (dont `functions/.env.<projet>`), `secrets.properties`, `.secret.local`, `service-account*.json`, `docs/recette/sessions/`. Tous ont leur équivalent dans le deny de `.claude/settings.json`.
