# A11 — Racine du dépôt : build Gradle, règles RTDB, Cloud Functions, consignes

Dossiers : racine, `functions/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Configuration Gradle commune (plugins, dépôts Maven, drapeaux AGP) du module unique `:app`.
Règles d'accès de la Firebase Realtime Database, versionnées pour être déployées à la main.
Cloud Functions d'échange et de révocation du token Discord.
Consignes du projet pour Claude Code et liste des fichiers jamais versionnés.

## Fonctionnalités

- Build : déclaration des 9 plugins sans application, dépôts `google` / `mavenCentral`, module `:app`.
- Sécurité des données distantes : lecture de toute la base et écriture par nœud, réservées aux comptes authentifiés (anonymes compris).
- Protection des secrets : motifs ignorés par git, alignés sur le deny de `.claude/settings.json`.
- Aucune fonction directement visible par l'utilisateur ; une règle RTDB refusée se traduit par une synchro ou une saisie en échec.

## Éléments clés

- `build.gradle.kts` : plugins par `alias(libs.plugins.…) apply false`, pas de `buildscript`.
- `settings.gradle.kts` : dépôts des plugins (Google filtré par groupe) et des dépendances ; aucun dépôt tiers.
- `gradle.properties` : JVM 2 Go, AndroidX, 12 drapeaux AGP 9 / R8 qui gardent le comportement d'AGP 8 (l. 24-37).
- `database.rules.json` : `.read` à la racine ; `.write` sur `users/{teamId}/{playerId}`, `newAllies/{teamId}/{playerId}`, `wars/{rosterId}/{warId}`, `currentWars/{rosterId}`, `seasons/{teamId}`, `tags`.
- `firebase.json` : cibles `database` (`database.rules.json`) et `functions` (source `functions/`).
- `functions/index.js` : `exchangeDiscordCode`, `revokeDiscordToken` (callable, authentifiées, `europe-west1`) ; `functions/package.json` : Node 22.
- `gradlew`, `gradlew.bat` : wrapper standard ; Gradle 9.4.1, somme SHA-256 déclarée dans `gradle/wrapper/gradle-wrapper.properties:3`.
- `CLAUDE.md` : 40 lignes, au plafond de `.claude/rules/_rule-authoring.md`.

## Dépendances et flux

- `build.gradle.kts` → `gradle/libs.versions.toml` → `app/build.gradle.kts`.
- `database.rules.json` → déploiement manuel `firebase deploy --only database --project <id>` → base de test ou de production. Pas de `.firebaserc`, pas de CI.
- `functions/` → déploiement manuel `firebase deploy --only functions --project <id>` ; appelées par `datasource/network/DiscordDataSource.kt` ([TECHNICAL.md](../TECHNICAL.md) § 12).
- Clients soumis aux règles : l'app (`repository/FirebaseRepository.kt`, après `signInAnonymously`), l'overlay OBS WarOverlay (authentification anonyme), LariisBot. Un compte de service les contourne (`.claude/scripts/rtdb.py`).
- Compatibilité vérifiée : toutes les écritures du code actuel et du tag `4.1.1` tombent sur un chemin autorisé. L'écouteur racine de 4.1.1 exige le `.read` racine (tag `4.1.1`, `repository/FirebaseRepository.kt:159`).
- `CLAUDE.md` → `.claude/rules/`, `.claude/conventions/`, `.claude/project.json`, `docs/`.

## Données et intégrations

- RTDB : 7 nœuds listés ci-dessus. Pas de `.validate`, pas d'`.indexOn`.
- Dépôts Maven : Google, Maven Central, Gradle Plugin Portal (plugins).
- Emplacements de secrets, jamais les valeurs : `local.properties` (racine), `app/google-services.json`, `app/src/debug/google-services.json`, keystore au chemin configuré, compte de service désigné par `RTDB_SA_JSON`. Tous ignorés par git ; aucun n'est suivi.
- Secret Manager du projet Firebase : `DISCORD_API_SECRET` ; paramètre `DISCORD_API_CLIENT`.
