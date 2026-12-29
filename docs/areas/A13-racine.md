# A13 — Racine du dépôt (build Gradle, règles RTDB, config Firebase, `CLAUDE.md`)

Dossiers : fichiers de la racine du dépôt.
Chemins depuis la racine du dépôt ; code Kotlin relatif à `app/src/main/java/fr/harmoniamk/statsmkworld/`, ressources à `app/src/main/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Configuration commune du build (plugins, dépôts, drapeaux AGP) et du déploiement Firebase (règles RTDB, source des Cloud Functions).
Frontière d'accès aux données partagées entre l'app et les lecteurs externes : `database.rules.json`.
Protection contre le suivi de secrets et d'artefacts (`.gitignore`), consignes de travail de Claude Code (`CLAUDE.md`).

## Fonctionnalités

- **Accès RTDB** : lecture de toute la base et écriture nœud par nœud pour tout compte Firebase authentifié, anonyme compris ; `tags` réservé aux UID de `tagWriters/`.
- **Refus par défaut** : écriture à la racine, sur un nœud inconnu (dont l'ancien `debug`), sur `users/{teamId}`, `newAllies/{teamId}` et `wars/{rosterId}` en entier.
- **Contrôle de forme** : champs minimaux exigés par `.validate` sur chaque nœud écrit (présence, pas type).
- **Déploiement** : `firebase deploy --only database` ou `--only functions`, projet passé par `--project` (aucun `.firebaserc` suivi).
- **Build** : un module `:app`, neuf plugins déclarés sans être appliqués, dépôts Google et Maven Central.

## Éléments clés

- `database.rules.json` — `.read` racine (L3) ; `.write` sur `users/{teamId}/{playerId}` (L7), `newAllies/{teamId}/{playerId}` (L15), `wars/{rosterId}/{warId}` (L23), `currentWars/{rosterId}` (L30), `seasons/{teamId}` (L36), `tags` (L43) ; `.validate` L8, 16, 24, 31, 38, 45.
- `firebase.json` — chemin des règles RTDB ; `functions/` et ses exclusions de déploiement.
- `build.gradle.kts` — plugins par `alias(libs.plugins.…) apply false`.
- `settings.gradle.kts` — dépôts des plugins (Google filtré par groupes) et des dépendances ; module `:app`.
- `gradle.properties` — JVM 2 Go, style Kotlin officiel, opt-out AGP 9 commenté (`builtInKotlin`, `newDsl`).
- `.gitignore` — secrets, keystores, builds, journaux, `tmp/`, fichiers de recette générés.
- `CLAUDE.md` — projet, layout, build, règles transverses, tickets et git (40 lignes).

## Dépendances et flux

- `gradle/libs.versions.toml` (A12) → `build.gradle.kts` → `app/build.gradle.kts` (A10).
- App → RTDB : accès par `repository/FirebaseRepository.kt` ; chaque chemin écrit a une règle qui l'autorise, et les formes écrites respectent les `.validate` (`{currentWar:""}` de `releaseCurrentWar` compris, L300-301).
- Version 4.1.1 (commit 5484616) : ses chemins d'écriture sont couverts, sauf `debug` et `tags` (refusés, voulu). Contrôlé par lecture, pas sur appareil.
- WarOverlay lit `currentWars/{rosterId}` et `tags` après auth anonyme (`data-war-overlay.md`).
- `firebase.json` → `functions/index.js` (A11), appelé par l'app pour l'échange et la révocation Discord.

## Données et intégrations

- RTDB : six nœuds écrits par l'app, plus `tagWriters/` (rempli en console, sans `.write`). Mêmes règles versionnées pour la base de test et la production ; l'état réellement déployé n'est pas visible depuis le dépôt.
- Firebase : Realtime Database, Auth anonyme, Cloud Functions. Aucun émulateur configuré.
- Emplacements de secrets ignorés par git : `local.properties`, `google-services.json`, `GoogleService-Info*.plist`, keystores et clés, `.env` et `.env.*` (dont `functions/.env.<projet>`), `secrets.properties`, `.secret.local`, `service-account*.json`, `docs/recette/sessions/`. Tous ont leur équivalent dans le deny de `.claude/settings.json`.
